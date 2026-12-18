package com.example.rescueapp.ui.company.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.company.OfferedServiceDto
import com.example.rescueapp.core.network.dto.company.OfferedServiceRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.validation.Validators
import com.example.rescueapp.data.repository.CompanyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Hộp thoại thêm / sửa một dòng bảng giá. [id] = null khi thêm mới. */
data class ServiceEditor(
    val id: Long? = null,
    val serviceCode: ServiceCode? = null,
    val vehicleType: VehicleType? = null,
    val basePrice: String = "",
    val pricePerKm: String = "",
    val active: Boolean = true,
    val errors: Map<String, UiText> = emptyMap(),
    val generalError: UiText? = null,
    val isSaving: Boolean = false,
)

data class ServicesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val items: List<OfferedServiceDto> = emptyList(),
    val error: UiText? = null,
    val editor: ServiceEditor? = null,
    val deleteTarget: OfferedServiceDto? = null,
    val isDeleting: Boolean = false,
    /** Dịch vụ đang chờ server sau khi bật/tắt — công tắc khoá lại đến khi có kết quả. */
    val busyIds: Set<Long> = emptySet(),
    val message: UiText? = null,
)

/**
 * UC-30 bảng giá theo dịch vụ × loại xe: giá cơ bản + giá/km (BR-11). Công ty mọi trạng thái đều chuẩn bị được.
 * Trùng (dịch vụ, loại xe) → lỗi hiện dưới ô dịch vụ.
 */
@HiltViewModel
class ServicesViewModel @Inject constructor(
    private val repository: CompanyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ServicesUiState())
    val uiState: StateFlow<ServicesUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /** Tải lại sau khi lưu / xoá thì im lặng (giữ danh sách); chỉ kéo để làm mới mới hiện vòng quay. */
    fun load(pullToRefresh: Boolean = false) {
        if (pullToRefresh) _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            val result = repository.services()
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(isLoading = false, isRefreshing = false, items = result.data,
                        error = null)
                    is AppResult.Failure -> it.copy(isLoading = false, isRefreshing = false, error = result.error.message)
                }
            }
        }
    }

    fun openNew() = _uiState.update { it.copy(editor = ServiceEditor()) }

    fun openEdit(item: OfferedServiceDto) = _uiState.update {
        it.copy(editor = ServiceEditor(item.id, item.serviceCode, item.vehicleType, item.basePrice.toString(),
            item.pricePerKm.toString(), item.active))
    }

    fun closeEditor() = _uiState.update { it.copy(editor = null) }

    fun editServiceCode(code: ServiceCode) = edit { it.copy(serviceCode = code, errors = it.errors - SERVICE_CODE) }
    fun editVehicleType(type: VehicleType) = edit { it.copy(vehicleType = type, errors = it.errors - VEHICLE_TYPE) }
    fun editBasePrice(text: String) = edit { it.copy(basePrice = text.filter(Char::isDigit), errors = it.errors - BASE_PRICE) }
    fun editPricePerKm(text: String) =
        edit { it.copy(pricePerKm = text.filter(Char::isDigit), errors = it.errors - PRICE_PER_KM) }
    fun editActive(active: Boolean) = edit { it.copy(active = active) }

    fun save() {
        val editor = _uiState.value.editor ?: return
        if (editor.isSaving) return
        val errors = buildMap<String, UiText> {
            if (editor.serviceCode == null) put(SERVICE_CODE, UiText.Res(R.string.validation_service_required))
            if (editor.vehicleType == null) put(VEHICLE_TYPE, UiText.Res(R.string.validation_vehicle_type))
            Validators.basePrice(editor.basePrice)?.let { put(BASE_PRICE, UiText.Res(it)) }
            Validators.pricePerKm(editor.pricePerKm)?.let { put(PRICE_PER_KM, UiText.Res(it)) }
        }
        if (errors.isNotEmpty()) {
            edit { it.copy(errors = errors) }
            return
        }
        val body = OfferedServiceRequest(
            serviceCode = editor.serviceCode ?: return, vehicleType = editor.vehicleType ?: return,
            basePrice = editor.basePrice.toLong(), pricePerKm = editor.pricePerKm.toLong(), active = editor.active,
        )
        edit { it.copy(isSaving = true, generalError = null) }
        viewModelScope.launch {
            when (val result = repository.saveService(editor.id, body)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(editor = null, message = UiText.Res(R.string.saved)) }
                    load()
                }
                is AppResult.Failure -> edit {
                    val error = result.error
                    val fieldErrors = error.fieldErrors.filterKeys { k -> k in FIELDS }
                        .mapValues { (_, v) -> UiText.Plain(v) }
                    when {
                        error.code == "DUPLICATE" -> it.copy(isSaving = false, errors = mapOf(SERVICE_CODE to error.message))
                        fieldErrors.isNotEmpty() -> it.copy(isSaving = false, errors = fieldErrors)
                        else -> it.copy(isSaving = false, generalError = error.message)
                    }
                }
            }
        }
    }

    /** Bật / tắt "đang cung cấp" ngay trên danh sách (tắt thì không tham gia ghép nối). */
    /**
     * Cập nhật lạc quan: công tắc đổi ngay và khoá lại trong lúc chờ server; lỗi thì trả về trạng thái cũ + snackbar.
     * Không tải lại cả danh sách (tránh nháy màn).
     */
    fun toggleActive(item: OfferedServiceDto, active: Boolean) {
        if (item.id in _uiState.value.busyIds) return
        _uiState.update { s ->
            s.copy(busyIds = s.busyIds + item.id, items = s.items.replace(item.id) { it.copy(active = active) })
        }
        viewModelScope.launch {
            val result = repository.saveService(item.id,
                OfferedServiceRequest(item.serviceCode, item.vehicleType, item.basePrice, item.pricePerKm, active))
            _uiState.update { s ->
                when (result) {
                    is AppResult.Success -> s.copy(busyIds = s.busyIds - item.id,
                        items = s.items.replace(item.id) { result.data })
                    is AppResult.Failure -> s.copy(busyIds = s.busyIds - item.id,
                        items = s.items.replace(item.id) { it.copy(active = item.active) }, message = result.error.message)
                }
            }
        }
    }

    fun askDelete(item: OfferedServiceDto) = _uiState.update { it.copy(deleteTarget = item) }
    fun dismissDelete() = _uiState.update { if (it.isDeleting) it else it.copy(deleteTarget = null) }

    fun confirmDelete() {
        val state = _uiState.value
        val target = state.deleteTarget ?: return
        if (state.isDeleting) return
        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val result = repository.deleteService(target.id)
            _uiState.update { s ->
                when (result) {
                    is AppResult.Success -> s.copy(isDeleting = false, deleteTarget = null,
                        items = s.items.filterNot { it.id == target.id }, message = UiText.Res(R.string.deleted))
                    is AppResult.Failure -> s.copy(isDeleting = false, deleteTarget = null, message = result.error.message)
                }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    private fun edit(transform: (ServiceEditor) -> ServiceEditor) =
        _uiState.update { state -> state.copy(editor = state.editor?.let(transform)) }

    companion object {
        const val SERVICE_CODE = "serviceCode"
        const val VEHICLE_TYPE = "vehicleType"
        const val BASE_PRICE = "basePrice"
        const val PRICE_PER_KM = "pricePerKm"
        private val FIELDS = setOf(SERVICE_CODE, VEHICLE_TYPE, BASE_PRICE, PRICE_PER_KM)
    }
}

private inline fun List<OfferedServiceDto>.replace(id: Long, transform: (OfferedServiceDto) -> OfferedServiceDto) =
    map { if (it.id == id) transform(it) else it }
