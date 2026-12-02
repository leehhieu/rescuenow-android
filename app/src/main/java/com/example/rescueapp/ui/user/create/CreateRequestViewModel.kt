package com.example.rescueapp.ui.user.create

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.request.ClassificationDto
import com.example.rescueapp.core.network.dto.request.CreateRescueRequest
import com.example.rescueapp.core.network.dto.request.MatchDto
import com.example.rescueapp.core.network.dto.request.MatchRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.LocationRepository
import com.example.rescueapp.data.repository.RequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * UC-10 + UC-11 + UC-12 — quy trình 4.1 trên app, 3 bước:
 * 1. mô tả sự cố, loại xe, vị trí mẫu → **AI phân tích** (`classify`);
 * 2. kết quả AI **sửa được** (human-in-the-loop): BR-10 — độ tin cậy thấp thì để trống loại sự cố, bắt người dùng tự
 *    chọn; BR-09 — mức `CRITICAL` thì hiện số 113/114/115 và bắt xác nhận an toàn mới đi tiếp;
 * 3. chọn đơn vị (`matching/search`, gọi lại khi đổi dịch vụ) → gửi đúng lựa chọn của người dùng + `classificationId`.
 *
 * Mọi dữ liệu đã nhập lưu trong [SavedStateHandle] (giữ qua xoay màn hình và process death); danh sách đơn vị không
 * lưu mà tải lại khi khôi phục bước 3.
 */
@HiltViewModel
class CreateRequestViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val requestRepository: RequestRepository,
    private val locationRepository: LocationRepository,
    private val json: Json,
) : ViewModel() {

    private val _uiState = MutableStateFlow(restore())
    val uiState: StateFlow<CreateRequestUiState> = _uiState.asStateFlow()

    private val _events = Channel<CreateRequestEvent>(Channel.BUFFERED)
    val events: Flow<CreateRequestEvent> = _events.receiveAsFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            loadLocations()
            prefillIfNeeded()
            if (_uiState.value.step == CreateStep.CHOOSE) search()
        }
    }

    // ---- Bước 1: mô tả ----

    fun setVehicleType(type: VehicleType) = edit { it.copy(vehicleType = type, vehicleTypeError = null) }

    fun setDescription(text: String) = edit { it.copy(description = text, descriptionError = null) }

    fun setLocation(location: LocationDto) = edit { it.copy(locationId = location.id, locationError = null) }

    fun retryLocations() {
        viewModelScope.launch { loadLocations() }
    }

    fun analyze() {
        val state = _uiState.value
        if (state.isAnalyzing) return
        val description = state.description.trim()
        val errors = state.copy(
            vehicleTypeError = if (state.vehicleType == null) UiText.Res(R.string.validation_vehicle_type) else null,
            descriptionError = if (description.length !in DESCRIPTION_RANGE) UiText.Res(R.string.validation_description)
            else null,
            locationError = if (state.location == null) UiText.Res(R.string.validation_location_incident) else null,
        )
        if (errors.vehicleTypeError != null || errors.descriptionError != null || errors.locationError != null) {
            _uiState.value = errors
            return
        }
        val vehicleType = state.vehicleType ?: return
        _uiState.update { it.copy(isAnalyzing = true, generalError = null) }
        viewModelScope.launch {
            when (val result = requestRepository.classify(description, vehicleType)) {
                is AppResult.Success -> {
                    val ai = result.data
                    edit {
                        it.copy(
                            isAnalyzing = false,
                            step = CreateStep.ANALYZED,
                            classification = ai,
                            // BR-10: AI không chắc chắn → để trống, người dùng bắt buộc tự chọn
                            category = if (ai.lowConfidence) null else ai.category,
                            urgency = ai.urgency,
                            service = ai.suggestedServices.firstOrNull() ?: ai.category.defaultService(),
                            criticalConfirmed = false,
                            showAllServices = false,
                            categoryError = null,
                            safetyError = null,
                            selectedCompanyId = null,
                        )
                    }
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isAnalyzing = false, generalError = result.error.message)
                }
            }
        }
    }

    // ---- Bước 2: kết quả AI, người dùng xác nhận / sửa ----

    fun setCategory(category: IncidentCategory) = edit { it.copy(category = category, categoryError = null) }

    /** Chọn lại mức `CRITICAL` thì phải xác nhận an toàn lại; hạ xuống mức khác thì hộp đỏ biến mất. */
    fun setUrgency(urgency: Urgency) = edit {
        it.copy(
            urgency = urgency,
            criticalConfirmed = if (urgency == Urgency.CRITICAL) it.criticalConfirmed && it.urgency == urgency else false,
            safetyError = null,
        )
    }

    fun confirmSafe() = edit { it.copy(criticalConfirmed = true, safetyError = null) }

    fun showAllServices() = edit { it.copy(showAllServices = true) }

    /** Đổi dịch vụ ở bước 3 → tìm lại đơn vị với dịch vụ mới. */
    fun setService(service: ServiceCode) {
        edit { it.copy(service = service, selectedCompanyId = null) }
        if (_uiState.value.step == CreateStep.CHOOSE) search()
    }

    fun findCompanies() {
        val state = _uiState.value
        val categoryError = if (state.category == null) UiText.Res(R.string.validation_category) else null
        val safetyError = if (state.needsSafetyConfirmation) UiText.Res(R.string.validation_safety_confirm) else null
        if (categoryError != null || safetyError != null || state.service == null) {
            _uiState.update { it.copy(categoryError = categoryError, safetyError = safetyError) }
            return
        }
        edit { it.copy(step = CreateStep.CHOOSE, selectedCompanyId = null) }
        search()
    }

    // ---- Bước 3: chọn đơn vị, gửi ----

    fun search() {
        val state = _uiState.value
        val location = state.location ?: return
        val service = state.service ?: return
        val vehicleType = state.vehicleType ?: return
        searchJob?.cancel()
        _uiState.update { it.copy(isSearching = true, searchError = null, matches = emptyList()) }
        searchJob = viewModelScope.launch {
            val result = requestRepository.search(MatchRequest(service, vehicleType, location.lat, location.lng))
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(isSearching = false, matches = result.data)
                    is AppResult.Failure -> it.copy(isSearching = false, searchError = result.error.message)
                }
            }
        }
    }

    fun selectCompany(companyId: Long) = edit { it.copy(selectedCompanyId = companyId) }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val ai = state.classification ?: return
        val location = state.location ?: return
        val request = CreateRescueRequest(
            classificationId = ai.classificationId,
            vehicleType = state.vehicleType ?: return,
            description = state.description.trim(),
            lat = location.lat,
            lng = location.lng,
            addressText = location.name,
            // Gửi lựa chọn của NGƯỜI DÙNG (có thể khác gợi ý AI) — server so với log để đo tỉ lệ sửa
            category = state.category ?: return,
            urgency = state.urgency ?: return,
            serviceCode = state.service ?: return,
            companyId = state.selectedCompanyId ?: return,
        )
        _uiState.update { it.copy(isSubmitting = true, generalError = null) }
        viewModelScope.launch {
            when (val result = requestRepository.create(request)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _events.send(CreateRequestEvent.Submitted(result.data.id))
                }
                is AppResult.Failure -> handleSubmitError(result.error.code, result.error.message)
            }
        }
    }

    private fun handleSubmitError(code: String, message: UiText) {
        when (code) {
            OPEN_REQUEST_EXISTS -> _uiState.update { it.copy(isSubmitting = false, showOpenRequestDialog = true) }
            COMPANY_NOT_ELIGIBLE -> {
                edit {
                    it.copy(isSubmitting = false, selectedCompanyId = null,
                        generalError = UiText.Res(R.string.company_not_eligible_reload))
                }
                search()
            }
            CLASSIFICATION_INVALID -> edit {
                it.copy(isSubmitting = false, step = CreateStep.DESCRIBE, classification = null,
                    selectedCompanyId = null, generalError = UiText.Res(R.string.classification_invalid_back))
            }
            else -> _uiState.update { it.copy(isSubmitting = false, generalError = message) }
        }
    }

    fun dismissOpenRequestDialog() = _uiState.update { it.copy(showOpenRequestDialog = false) }

    fun viewOpenRequest() {
        _uiState.update { it.copy(showOpenRequestDialog = false) }
        viewModelScope.launch { _events.send(CreateRequestEvent.ViewOpenRequest) }
    }

    /** Quay lại bước trước; ở bước 1 thì trả `false` để màn hình tự đóng. */
    fun back(): Boolean {
        val step = _uiState.value.step
        if (step == CreateStep.DESCRIBE) return false
        edit {
            it.copy(
                step = if (step == CreateStep.CHOOSE) CreateStep.ANALYZED else CreateStep.DESCRIBE,
                selectedCompanyId = null, generalError = null,
            )
        }
        return true
    }

    // ---- Nội bộ ----

    private suspend fun loadLocations() {
        _uiState.update { it.copy(locationsLoading = true, locationsError = null) }
        when (val result = locationRepository.locations()) {
            is AppResult.Success -> _uiState.update { it.copy(locations = result.data, locationsLoading = false) }
            is AppResult.Failure -> _uiState.update {
                it.copy(locationsLoading = false, locationsError = result.error.message)
            }
        }
    }

    /** "Gửi lại" yêu cầu đã hết hạn: điền sẵn loại xe, mô tả, vị trí — một lần duy nhất (không ghi đè khi xoay màn). */
    private suspend fun prefillIfNeeded() {
        val sourceId = savedStateHandle.get<Long>(KEY_PREFILL_FROM) ?: return
        if (savedStateHandle.get<Boolean>(KEY_PREFILLED) == true) return
        val result = requestRepository.detail(sourceId)
        if (result !is AppResult.Success) return
        val old = result.data
        val location = _uiState.value.locations.firstOrNull { it.lat == old.lat && it.lng == old.lng }
            ?: _uiState.value.locations.firstOrNull { it.name == old.addressText }
        savedStateHandle[KEY_PREFILLED] = true
        edit { it.copy(vehicleType = old.vehicleType, description = old.description, locationId = location?.id) }
    }

    /** Cập nhật trạng thái và ghi các trường cần giữ vào [SavedStateHandle]. */
    private fun edit(transform: (CreateRequestUiState) -> CreateRequestUiState) {
        _uiState.update(transform)
        persist(_uiState.value)
    }

    private fun persist(state: CreateRequestUiState) {
        savedStateHandle[KEY_STEP] = state.step.name
        savedStateHandle[KEY_VEHICLE] = state.vehicleType?.name
        savedStateHandle[KEY_DESCRIPTION] = state.description
        savedStateHandle[KEY_LOCATION] = state.locationId
        savedStateHandle[KEY_CLASSIFICATION] = state.classification?.let { json.encodeToString(ClassificationDto.serializer(), it) }
        savedStateHandle[KEY_CATEGORY] = state.category?.name
        savedStateHandle[KEY_URGENCY] = state.urgency?.name
        savedStateHandle[KEY_SERVICE] = state.service?.name
        savedStateHandle[KEY_CRITICAL_CONFIRMED] = state.criticalConfirmed
        savedStateHandle[KEY_SHOW_ALL] = state.showAllServices
        savedStateHandle[KEY_COMPANY] = state.selectedCompanyId
    }

    private fun restore(): CreateRequestUiState {
        val classification = savedStateHandle.get<String>(KEY_CLASSIFICATION)?.let {
            runCatching { json.decodeFromString(ClassificationDto.serializer(), it) }.getOrNull()
        }
        val step = savedStateHandle.get<String>(KEY_STEP)?.let { runCatching { CreateStep.valueOf(it) }.getOrNull() }
        return CreateRequestUiState(
            // Không có kết quả phân tích thì không thể ở bước 2–3
            step = if (classification == null) CreateStep.DESCRIBE else step ?: CreateStep.DESCRIBE,
            vehicleType = savedStateHandle.get<String>(KEY_VEHICLE)?.let { enumOrNull<VehicleType>(it) },
            description = savedStateHandle.get<String>(KEY_DESCRIPTION).orEmpty(),
            locationId = savedStateHandle.get<String>(KEY_LOCATION),
            classification = classification,
            category = savedStateHandle.get<String>(KEY_CATEGORY)?.let { enumOrNull<IncidentCategory>(it) },
            urgency = savedStateHandle.get<String>(KEY_URGENCY)?.let { enumOrNull<Urgency>(it) },
            service = savedStateHandle.get<String>(KEY_SERVICE)?.let { enumOrNull<ServiceCode>(it) },
            criticalConfirmed = savedStateHandle.get<Boolean>(KEY_CRITICAL_CONFIRMED) ?: false,
            showAllServices = savedStateHandle.get<Boolean>(KEY_SHOW_ALL) ?: false,
            selectedCompanyId = savedStateHandle.get<Long>(KEY_COMPANY),
        )
    }

    private inline fun <reified E : Enum<E>> enumOrNull(name: String): E? =
        runCatching { enumValueOf<E>(name) }.getOrNull()

    private fun IncidentCategory.defaultService(): ServiceCode = when (this) {
        IncidentCategory.TIRE -> ServiceCode.TIRE_REPAIR
        IncidentCategory.BATTERY -> ServiceCode.JUMP_START
        IncidentCategory.FUEL -> ServiceCode.FUEL_DELIVERY
        IncidentCategory.ACCIDENT -> ServiceCode.TOWING
        IncidentCategory.LOCKOUT -> ServiceCode.LOCKOUT_SERVICE
        IncidentCategory.ENGINE, IncidentCategory.OTHER -> ServiceCode.ONSITE_REPAIR
    }

    companion object {
        /** Tên tham số route [com.example.rescueapp.ui.navigation.CreateRequestRoute]. */
        const val KEY_PREFILL_FROM = "prefillFromRequestId"
        private const val KEY_PREFILLED = "prefilled"
        private const val KEY_STEP = "step"
        private const val KEY_VEHICLE = "vehicleType"
        private const val KEY_DESCRIPTION = "description"
        private const val KEY_LOCATION = "locationId"
        private const val KEY_CLASSIFICATION = "classification"
        private const val KEY_CATEGORY = "category"
        private const val KEY_URGENCY = "urgency"
        private const val KEY_SERVICE = "service"
        private const val KEY_CRITICAL_CONFIRMED = "criticalConfirmed"
        private const val KEY_SHOW_ALL = "showAllServices"
        private const val KEY_COMPANY = "companyId"

        const val DESCRIPTION_MAX = 1000
        private val DESCRIPTION_RANGE = 10..DESCRIPTION_MAX

        const val OPEN_REQUEST_EXISTS = "OPEN_REQUEST_EXISTS"
        const val COMPANY_NOT_ELIGIBLE = "COMPANY_NOT_ELIGIBLE"
        const val CLASSIFICATION_INVALID = "CLASSIFICATION_INVALID"
    }
}

enum class CreateStep { DESCRIBE, ANALYZED, CHOOSE }

sealed interface CreateRequestEvent {
    data class Submitted(val requestId: Long) : CreateRequestEvent
    data object ViewOpenRequest : CreateRequestEvent
}

data class CreateRequestUiState(
    val step: CreateStep = CreateStep.DESCRIBE,
    // Bước 1
    val vehicleType: VehicleType? = null,
    val description: String = "",
    val locationId: String? = null,
    val locations: List<LocationDto> = emptyList(),
    val locationsLoading: Boolean = false,
    val locationsError: UiText? = null,
    val vehicleTypeError: UiText? = null,
    val descriptionError: UiText? = null,
    val locationError: UiText? = null,
    val isAnalyzing: Boolean = false,
    // Bước 2
    val classification: ClassificationDto? = null,
    val category: IncidentCategory? = null,
    val urgency: Urgency? = null,
    val service: ServiceCode? = null,
    val criticalConfirmed: Boolean = false,
    val showAllServices: Boolean = false,
    val categoryError: UiText? = null,
    val safetyError: UiText? = null,
    // Bước 3
    val matches: List<MatchDto> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: UiText? = null,
    val selectedCompanyId: Long? = null,
    val isSubmitting: Boolean = false,
    val showOpenRequestDialog: Boolean = false,
    val generalError: UiText? = null,
) {
    val location: LocationDto? get() = locations.firstOrNull { it.id == locationId }

    /** Nhãn nguồn: RULE → "theo từ khoá (AI tạm thời không khả dụng)". */
    val isFallbackSource: Boolean get() = classification?.source == AiSource.RULE

    /** BR-10: AI không chắc chắn và người dùng chưa tự chọn loại sự cố. */
    val needsCategoryChoice: Boolean get() = classification?.lowConfidence == true && category == null

    /** BR-09: đang chọn mức khẩn cấp → hiện hộp đỏ 113/114/115. */
    val showEmergencyBox: Boolean get() = urgency == Urgency.CRITICAL

    val needsSafetyConfirmation: Boolean get() = showEmergencyBox && !criticalConfirmed

    /** Dịch vụ hiện trong danh sách chọn: gợi ý của AI, hoặc đủ 8 dịch vụ khi bấm "Dịch vụ khác…". */
    val serviceOptions: List<ServiceCode>
        get() {
            val suggested = classification?.suggestedServices.orEmpty()
            return if (showAllServices || suggested.isEmpty()) ServiceCode.entries
            else (suggested + listOfNotNull(service)).distinct()
        }

    val selectedMatch: MatchDto? get() = matches.firstOrNull { it.companyId == selectedCompanyId }
}
