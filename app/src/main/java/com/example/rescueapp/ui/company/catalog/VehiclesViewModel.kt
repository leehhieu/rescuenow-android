package com.example.rescueapp.ui.company.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.RescueVehicleKind
import com.example.rescueapp.core.network.dto.company.RescueVehicleStatus
import com.example.rescueapp.core.network.dto.company.VehicleDto
import com.example.rescueapp.core.network.dto.company.VehicleRequest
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

/**
 * Hộp thoại thêm / sửa xe. Người dùng chỉ chọn được Sẵn sàng / Bảo trì; xe đang làm nhiệm vụ ([readOnly]) chỉ xem —
 * BUSY do hệ thống đặt khi nhận yêu cầu và trả lại khi hoàn tất.
 */
data class VehicleEditor(
    val id: Long? = null,
    val plateNo: String = "",
    val vehicleKind: RescueVehicleKind? = null,
    val equipment: String = "",
    val status: RescueVehicleStatus = RescueVehicleStatus.AVAILABLE,
    val readOnly: Boolean = false,
    val errors: Map<String, UiText> = emptyMap(),
    val generalError: UiText? = null,
    val isSaving: Boolean = false,
)

data class VehiclesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val items: List<VehicleDto> = emptyList(),
    val error: UiText? = null,
    val editor: VehicleEditor? = null,
    val deleteTarget: VehicleDto? = null,
    val isDeleting: Boolean = false,
    val message: UiText? = null,
)

/** UC-31 đội xe cứu hộ. Có ≥ 1 xe Sẵn sàng thì công ty mới xuất hiện trong gợi ý (BR-03). */
@HiltViewModel
class VehiclesViewModel @Inject constructor(
    private val repository: CompanyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VehiclesUiState())
    val uiState: StateFlow<VehiclesUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /** Tải lại sau khi lưu / xoá thì im lặng (giữ danh sách); chỉ kéo để làm mới mới hiện vòng quay. */
    fun load(pullToRefresh: Boolean = false) {
        if (pullToRefresh) _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            val result = repository.vehicles()
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(isLoading = false, isRefreshing = false, items = result.data,
                        error = null)
                    is AppResult.Failure -> it.copy(isLoading = false, isRefreshing = false, error = result.error.message)
                }
            }
        }
    }

    fun openNew() = _uiState.update { it.copy(editor = VehicleEditor()) }

    fun openEdit(item: VehicleDto) = _uiState.update {
        it.copy(editor = VehicleEditor(item.id, item.plateNo, item.vehicleKind, item.equipment.orEmpty(), item.status,
            readOnly = item.status == RescueVehicleStatus.BUSY))
    }

    fun closeEditor() = _uiState.update { it.copy(editor = null) }

    fun editPlate(text: String) = edit { it.copy(plateNo = text, errors = it.errors - PLATE_NO) }
    fun editKind(kind: RescueVehicleKind) = edit { it.copy(vehicleKind = kind, errors = it.errors - VEHICLE_KIND) }
    fun editEquipment(text: String) = edit { it.copy(equipment = text, errors = it.errors - EQUIPMENT) }

    /** Chỉ Sẵn sàng / Bảo trì; xe đang làm nhiệm vụ không đổi được. */
    fun editStatus(status: RescueVehicleStatus) = edit {
        if (it.readOnly || status == RescueVehicleStatus.BUSY) it else it.copy(status = status)
    }

    fun save() {
        val editor = _uiState.value.editor ?: return
        if (editor.isSaving || editor.readOnly) return
        val plate = Validators.normalizePlate(editor.plateNo)
        val errors = buildMap<String, UiText> {
            Validators.plateNo(plate)?.let { put(PLATE_NO, UiText.Res(it)) }
            if (editor.vehicleKind == null) put(VEHICLE_KIND, UiText.Res(R.string.validation_vehicle_kind))
            Validators.equipment(editor.equipment)?.let { put(EQUIPMENT, UiText.Res(it)) }
        }
        if (errors.isNotEmpty()) {
            edit { it.copy(errors = errors) }
            return
        }
        val body = VehicleRequest(plate, editor.vehicleKind ?: return, editor.equipment.trim().ifEmpty { null },
            editor.status)
        edit { it.copy(plateNo = plate, isSaving = true, generalError = null) }
        viewModelScope.launch {
            when (val result = repository.saveVehicle(editor.id, body)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(editor = null, message = UiText.Res(R.string.saved)) }
                    load()
                }
                is AppResult.Failure -> edit {
                    val error = result.error
                    val fieldErrors = error.fieldErrors.filterKeys { k -> k in FIELDS }
                        .mapValues { (_, v) -> UiText.Plain(v) }
                    when {
                        error.code == "DUPLICATE" -> it.copy(isSaving = false, errors = mapOf(PLATE_NO to error.message))
                        fieldErrors.isNotEmpty() -> it.copy(isSaving = false, errors = fieldErrors)
                        else -> it.copy(isSaving = false, generalError = error.message)
                    }
                }
            }
        }
    }

    fun askDelete(item: VehicleDto) = _uiState.update { it.copy(deleteTarget = item) }
    fun dismissDelete() = _uiState.update { if (it.isDeleting) it else it.copy(deleteTarget = null) }

    /** Xe đã có lịch sử cứu hộ không xoá được (409 RESOURCE_IN_USE) → gợi ý chuyển sang Bảo trì. */
    fun confirmDelete() {
        val state = _uiState.value
        val target = state.deleteTarget ?: return
        if (state.isDeleting) return
        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val result = repository.deleteVehicle(target.id)
            _uiState.update { s ->
                when (result) {
                    is AppResult.Success -> s.copy(isDeleting = false, deleteTarget = null,
                        items = s.items.filterNot { it.id == target.id }, message = UiText.Res(R.string.deleted))
                    is AppResult.Failure -> s.copy(
                        isDeleting = false, deleteTarget = null,
                        message = if (result.error.code == "RESOURCE_IN_USE") UiText.Res(R.string.vehicle_in_use_hint)
                        else result.error.message,
                    )
                }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    private fun edit(transform: (VehicleEditor) -> VehicleEditor) =
        _uiState.update { state -> state.copy(editor = state.editor?.let(transform)) }

    companion object {
        const val PLATE_NO = "plateNo"
        const val VEHICLE_KIND = "vehicleKind"
        const val EQUIPMENT = "equipment"
        private val FIELDS = setOf(PLATE_NO, VEHICLE_KIND, EQUIPMENT)
    }
}
