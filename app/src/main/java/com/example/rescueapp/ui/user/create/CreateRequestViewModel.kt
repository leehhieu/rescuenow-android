package com.example.rescueapp.ui.user.create

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.request.CompanyPublicDto
import com.example.rescueapp.core.network.dto.request.CreateRescueRequest
import com.example.rescueapp.core.network.dto.request.MatchDto
import com.example.rescueapp.core.network.dto.request.MatchRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.session.SelectedLocationStore
import com.example.rescueapp.data.repository.CompanyDirectoryRepository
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * UC-10 + UC-12 — form gửi yêu cầu cứu hộ **một màn** (P16, ADR-019): loại xe, mô tả, vị trí mẫu, loại sự cố, mức khẩn
 * cấp, dịch vụ, đơn vị cứu hộ. AI không còn nằm trong form: mở từ thẻ công ty của trợ lý AI (UC-17) thì các ô đã điền
 * sẵn theo gợi ý + `classificationId` (vẫn sửa được — human-in-the-loop; BR-10: tin cậy thấp thì để trống loại sự cố);
 * tự điền thì gửi không có `classificationId` (ADR-020). BR-09: chọn mức `CRITICAL` thì hiện số 113/114/115 và phải xác
 * nhận an toàn mới gửi được. Danh sách đơn vị (`matching/search`) tải lại mỗi khi đổi dịch vụ / loại xe / vị trí.
 *
 * Dữ liệu đã nhập lưu trong [SavedStateHandle] (giữ qua xoay màn và process death); danh sách đơn vị tải lại.
 */
@HiltViewModel
class CreateRequestViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val requestRepository: RequestRepository,
    private val locationRepository: LocationRepository,
    private val directoryRepository: CompanyDirectoryRepository,
    private val locationStore: SelectedLocationStore,
    private val json: Json,
) : ViewModel() {

    /** Công ty chọn từ hồ sơ (UC-18) hoặc thẻ của trợ lý — chọn sẵn nếu thoả BR-03 cho lựa chọn hiện tại. */
    private val preferredCompanyId: Long? = savedStateHandle[KEY_PREFERRED_COMPANY]

    /** Gợi ý của trợ lý AI khi mở từ thẻ công ty (UC-17). */
    private val assistantPrefill: AssistantPrefill? = savedStateHandle.get<String>(KEY_ASSISTANT_PREFILL)?.let {
        runCatching { json.decodeFromString(AssistantPrefill.serializer(), it) }.getOrNull()
    }

    private val _uiState = MutableStateFlow(restore())
    val uiState: StateFlow<CreateRequestUiState> = _uiState.asStateFlow()

    private val _events = Channel<CreateRequestEvent>(Channel.BUFFERED)
    val events: Flow<CreateRequestEvent> = _events.receiveAsFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            loadLocations()
            prefillFromExpiredRequest()
            applyAssistantPrefill()
            applySavedLocation()
            loadPreferredCompany()
            search()
        }
        viewModelScope.launch { checkOpenRequest() }
    }

    // ---- Nhập liệu ----

    fun setVehicleType(type: VehicleType) {
        edit { it.copy(vehicleType = type, vehicleTypeError = null, selectedCompanyId = null) }
        search()
    }

    fun setDescription(text: String) = edit { it.copy(description = text, descriptionError = null) }

    fun setLocation(location: LocationDto) {
        edit { it.copy(locationId = location.id, locationError = null, selectedCompanyId = null) }
        // Nhớ cho trang chủ và lần tạo yêu cầu sau (ADR-018)
        viewModelScope.launch { locationStore.select(location.id) }
        search()
    }

    fun retryLocations() {
        viewModelScope.launch {
            loadLocations()
            search()
        }
    }

    /** Chọn loại sự cố; chưa chọn dịch vụ thì chọn sẵn dịch vụ thường gặp của loại đó. */
    fun setCategory(category: IncidentCategory) {
        val needService = _uiState.value.service == null
        edit {
            it.copy(category = category, categoryError = null,
                service = it.service ?: category.defaultService(), serviceError = null)
        }
        if (needService) search()
    }

    /** Chọn lại mức `CRITICAL` thì phải xác nhận an toàn lại; hạ xuống mức khác thì hộp đỏ biến mất. */
    fun setUrgency(urgency: Urgency) = edit {
        it.copy(
            urgency = urgency,
            criticalConfirmed = if (urgency == Urgency.CRITICAL) it.criticalConfirmed && it.urgency == urgency else false,
            safetyError = null,
        )
    }

    fun confirmSafe() = edit { it.copy(criticalConfirmed = true, safetyError = null) }

    fun setService(service: ServiceCode) {
        edit { it.copy(service = service, serviceError = null, selectedCompanyId = null) }
        search()
    }

    fun selectCompany(companyId: Long) = edit { it.copy(selectedCompanyId = companyId, companyError = null) }

    // ---- Tìm đơn vị ----

    fun search() {
        val state = _uiState.value
        val location = state.location ?: return
        val service = state.service ?: return
        val vehicleType = state.vehicleType ?: return
        searchJob?.cancel()
        _uiState.update {
            it.copy(isSearching = true, searchError = null, matches = emptyList(), preferredNotice = null)
        }
        searchJob = viewModelScope.launch {
            val result = requestRepository.search(MatchRequest(service, vehicleType, location.lat, location.lng))
            // Giá / khoảng cách của công ty đã chọn phụ thuộc vị trí → tải lại hồ sơ theo đúng vị trí này
            val preferred = preferredCompanyId?.let {
                (directoryRepository.profile(it, location.lat, location.lng) as? AppResult.Success)?.data
            }
            when (result) {
                is AppResult.Success -> edit { current ->
                    val merged = mergePreferred(result.data, preferred ?: current.preferredCompany, service,
                        vehicleType)
                    val selectedId = current.selectedCompanyId
                        ?.takeIf { id -> merged.matches.any { m -> m.companyId == id } }
                        ?: merged.autoSelectId
                    current.copy(
                        isSearching = false,
                        matches = merged.matches,
                        preferredCompany = preferred ?: current.preferredCompany,
                        preferredNotice = merged.notice,
                        selectedCompanyId = selectedId,
                        // QA-02: đã có công ty được chọn (kể cả tự chọn sẵn) thì bỏ lỗi "chọn đơn vị" như selectCompany
                        companyError = if (selectedId != null) null else current.companyError,
                    )
                }
                is AppResult.Failure -> _uiState.update { it.copy(isSearching = false, searchError = result.error.message) }
            }
        }
    }

    private data class Merged(val matches: List<MatchDto>, val notice: UiText?, val autoSelectId: Long?)

    /**
     * Đặt công ty người dùng chọn từ hồ sơ / thẻ trợ lý lên đầu danh sách và chọn sẵn nếu nó thoả BR-03 cho (dịch vụ,
     * loại xe, vị trí); không thì để danh sách gợi ý như thường kèm thông báo lý do. Server vẫn kiểm lại khi gửi.
     */
    private fun mergePreferred(
        matches: List<MatchDto>, preferred: CompanyPublicDto?, service: ServiceCode, vehicleType: VehicleType,
    ): Merged {
        val id = preferredCompanyId ?: return Merged(matches, null, null)
        if (preferred == null) return Merged(matches, null, matches.firstOrNull { it.companyId == id }?.companyId)
        val price = preferred.priceFor(service, vehicleType)
        if (price == null) {
            return Merged(matches, UiText.Res(R.string.create_preferred_not_offered, listOf(preferred.companyName)), null)
        }
        if (!preferred.selectable) {
            return Merged(matches, UiText.Res(R.string.create_preferred_unavailable, listOf(preferred.companyName)), null)
        }
        val match = matches.firstOrNull { it.companyId == id } ?: MatchDto(
            companyId = preferred.companyId, companyName = preferred.companyName, companyPhone = preferred.companyPhone,
            distanceKm = preferred.distanceKm, etaMinutes = preferred.etaMinutes, estimatedPrice = price.estimatedPrice,
            ratingAvg = preferred.ratingAvg, ratingCount = preferred.ratingCount, score = 0.0,
        )
        return Merged(listOf(match) + matches.filter { it.companyId != id }, null, id)
    }

    // ---- Gửi ----

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val description = state.description.trim()
        val checked = state.copy(
            vehicleTypeError = if (state.vehicleType == null) UiText.Res(R.string.validation_vehicle_type) else null,
            descriptionError = if (description.length !in DESCRIPTION_RANGE) UiText.Res(R.string.validation_description)
            else null,
            locationError = if (state.location == null) UiText.Res(R.string.validation_location_incident) else null,
            categoryError = if (state.category == null) UiText.Res(R.string.validation_category) else null,
            serviceError = if (state.service == null) UiText.Res(R.string.validation_service) else null,
            safetyError = if (state.needsSafetyConfirmation) UiText.Res(R.string.validation_safety_confirm) else null,
            companyError = if (state.selectedMatch == null) UiText.Res(R.string.validation_company) else null,
        )
        if (checked.hasErrors) {
            // Lỗi nằm ở các ô phía trên, khuất khỏi nút Gửi → báo thêm một dòng ngay trên nút
            _uiState.value = checked.copy(generalError = FIX_ERRORS)
            return
        }
        val location = state.location ?: return
        val request = CreateRescueRequest(
            classificationId = state.aiSuggestion?.classificationId,
            vehicleType = state.vehicleType ?: return,
            description = description,
            lat = location.lat,
            lng = location.lng,
            addressText = location.name,
            // Gửi lựa chọn của NGƯỜI DÙNG (có thể khác gợi ý AI) — server so với log để đo tỉ lệ sửa
            category = state.category ?: return,
            urgency = state.urgency,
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
            // Gợi ý AI không còn hợp lệ: bỏ tham chiếu, người dùng kiểm lại rồi gửi (các ô vẫn giữ nguyên)
            CLASSIFICATION_INVALID -> edit {
                it.copy(isSubmitting = false, aiSuggestion = null,
                    generalError = UiText.Res(R.string.classification_invalid_back))
            }
            else -> _uiState.update { it.copy(isSubmitting = false, generalError = message) }
        }
    }

    fun dismissOpenRequestDialog() = _uiState.update { it.copy(showOpenRequestDialog = false) }

    fun viewOpenRequest() {
        _uiState.update { it.copy(showOpenRequestDialog = false) }
        viewModelScope.launch {
            val active = (requestRepository.active() as? AppResult.Success)?.data
            _events.send(CreateRequestEvent.ViewOpenRequest(active?.id))
        }
    }

    // ---- Nội bộ ----

    /**
     * QA-05: đang có yêu cầu mở (BR-04) thì báo ngay khi mở form, không để người dùng điền hết rồi mới biết. Áp dụng cho
     * mọi lối vào (hồ sơ công ty, thẻ của trợ lý, "Gửi lại"). Hỏi lỗi thì bỏ qua — server vẫn kiểm khi gửi.
     */
    private suspend fun checkOpenRequest() {
        val hasOpenRequest = (requestRepository.active() as? AppResult.Success)?.data != null
        // Vừa gửi xong trong lúc chờ trả lời thì yêu cầu mở chính là yêu cầu này
        if (hasOpenRequest && !_uiState.value.isSubmitting) {
            _uiState.update { it.copy(showOpenRequestDialog = true) }
        }
    }

    private suspend fun loadLocations() {
        _uiState.update { it.copy(locationsLoading = true, locationsError = null) }
        when (val result = locationRepository.locations()) {
            is AppResult.Success -> _uiState.update { it.copy(locations = result.data, locationsLoading = false) }
            is AppResult.Failure -> _uiState.update {
                it.copy(locationsLoading = false, locationsError = result.error.message)
            }
        }
    }

    /** Chưa có vị trí (form mới, không "gửi lại") → dùng điểm mẫu đã chọn ở trang chủ / lần trước. */
    private suspend fun applySavedLocation() {
        if (_uiState.value.locationId != null) return
        val savedId = locationStore.selectedLocationId.first() ?: return
        if (_uiState.value.locations.any { it.id == savedId }) edit { it.copy(locationId = savedId) }
    }

    /** Tải hồ sơ công ty đã chọn để hiện tên ở đầu form. */
    private suspend fun loadPreferredCompany() {
        val id = preferredCompanyId ?: return
        val location = _uiState.value.location ?: _uiState.value.locations.firstOrNull() ?: return
        val result = directoryRepository.profile(id, location.lat, location.lng)
        if (result is AppResult.Success) _uiState.update { it.copy(preferredCompany = result.data) }
    }

    /**
     * Mở từ trợ lý AI: điền loại xe, mô tả, vị trí và gợi ý phân loại của lượt chat. BR-10: tin cậy thấp thì để trống
     * loại sự cố. Chỉ một lần — không ghi đè khi xoay màn / khôi phục.
     */
    private fun applyAssistantPrefill() {
        val prefill = assistantPrefill ?: return
        if (savedStateHandle.get<Boolean>(KEY_PREFILLED) == true) return
        savedStateHandle[KEY_PREFILLED] = true
        val locationId = prefill.locationId?.takeIf { id -> _uiState.value.locations.any { it.id == id } }
        edit {
            it.copy(
                vehicleType = prefill.vehicleType,
                description = prefill.description,
                locationId = locationId ?: it.locationId,
                aiSuggestion = prefill,
                category = if (prefill.lowConfidence) null else prefill.category,
                urgency = prefill.urgency,
                service = prefill.serviceCode,
                criticalConfirmed = false,
            )
        }
    }

    /** "Gửi lại" yêu cầu đã hết hạn: điền sẵn loại xe, mô tả, vị trí — một lần duy nhất (không ghi đè khi xoay màn). */
    private suspend fun prefillFromExpiredRequest() {
        val sourceId = savedStateHandle.get<Long>(KEY_PREFILL_FROM) ?: return
        if (savedStateHandle.get<Boolean>(KEY_PREFILLED) == true) return
        val result = requestRepository.detail(sourceId)
        if (result !is AppResult.Success) return
        val old = result.data
        val location = _uiState.value.locations.firstOrNull { it.lat == old.lat && it.lng == old.lng }
            ?: _uiState.value.locations.firstOrNull { it.name == old.addressText }
        savedStateHandle[KEY_PREFILLED] = true
        edit {
            it.copy(vehicleType = old.vehicleType, description = old.description, locationId = location?.id,
                category = old.category, urgency = old.urgency, service = old.serviceCode)
        }
    }

    /** Cập nhật trạng thái và ghi các trường cần giữ vào [SavedStateHandle]. */
    private fun edit(transform: (CreateRequestUiState) -> CreateRequestUiState) {
        _uiState.update { transform(it).withoutStaleFixErrors() }
        persist(_uiState.value)
    }

    /**
     * QA-02: dòng "Vui lòng kiểm tra các ô báo lỗi phía trên" chỉ đúng khi còn ô báo lỗi — sửa hết thì bỏ. Các thông
     * báo chung khác (công ty không còn phục vụ, gợi ý AI không hợp lệ, lỗi server) vẫn giữ tới lần Gửi sau.
     */
    private fun CreateRequestUiState.withoutStaleFixErrors() =
        if (generalError == FIX_ERRORS && !hasErrors) copy(generalError = null) else this

    private fun persist(state: CreateRequestUiState) {
        savedStateHandle[KEY_VEHICLE] = state.vehicleType?.name
        savedStateHandle[KEY_DESCRIPTION] = state.description
        savedStateHandle[KEY_LOCATION] = state.locationId
        savedStateHandle[KEY_SUGGESTION_DROPPED] = assistantPrefill != null && state.aiSuggestion == null
        savedStateHandle[KEY_CATEGORY] = state.category?.name
        savedStateHandle[KEY_URGENCY] = state.urgency.name
        savedStateHandle[KEY_SERVICE] = state.service?.name
        savedStateHandle[KEY_CRITICAL_CONFIRMED] = state.criticalConfirmed
        savedStateHandle[KEY_COMPANY] = state.selectedCompanyId
    }

    private fun restore(): CreateRequestUiState {
        val dropped = savedStateHandle.get<Boolean>(KEY_SUGGESTION_DROPPED) == true
        return CreateRequestUiState(
            vehicleType = savedStateHandle.get<String>(KEY_VEHICLE)?.let { enumOrNull<VehicleType>(it) },
            description = savedStateHandle.get<String>(KEY_DESCRIPTION).orEmpty(),
            locationId = savedStateHandle.get<String>(KEY_LOCATION),
            aiSuggestion = assistantPrefill.takeIf { !dropped },
            category = savedStateHandle.get<String>(KEY_CATEGORY)?.let { enumOrNull<IncidentCategory>(it) },
            urgency = savedStateHandle.get<String>(KEY_URGENCY)?.let { enumOrNull<Urgency>(it) } ?: Urgency.MEDIUM,
            service = savedStateHandle.get<String>(KEY_SERVICE)?.let { enumOrNull<ServiceCode>(it) },
            criticalConfirmed = savedStateHandle.get<Boolean>(KEY_CRITICAL_CONFIRMED) ?: false,
            selectedCompanyId = savedStateHandle.get<Long>(KEY_COMPANY),
        )
    }

    private inline fun <reified E : Enum<E>> enumOrNull(name: String): E? =
        runCatching { enumValueOf<E>(name) }.getOrNull()

    companion object {
        /** Tên tham số route [com.example.rescueapp.ui.navigation.CreateRequestRoute]. */
        const val KEY_PREFILL_FROM = "prefillFromRequestId"
        /** Tên tham số route `CreateRequestRoute.preferredCompanyId`. */
        const val KEY_PREFERRED_COMPANY = "preferredCompanyId"
        /** Tên tham số route `CreateRequestRoute.assistantPrefill`. */
        const val KEY_ASSISTANT_PREFILL = "assistantPrefill"
        private const val KEY_PREFILLED = "prefilled"
        private const val KEY_SUGGESTION_DROPPED = "aiSuggestionDropped"
        private const val KEY_VEHICLE = "vehicleType"
        private const val KEY_DESCRIPTION = "description"
        private const val KEY_LOCATION = "locationId"
        private const val KEY_CATEGORY = "category"
        private const val KEY_URGENCY = "urgency"
        private const val KEY_SERVICE = "service"
        private const val KEY_CRITICAL_CONFIRMED = "criticalConfirmed"
        private const val KEY_COMPANY = "companyId"

        const val DESCRIPTION_MAX = 1000
        private val DESCRIPTION_RANGE = 10..DESCRIPTION_MAX
        private val FIX_ERRORS = UiText.Res(R.string.create_fix_errors)

        const val OPEN_REQUEST_EXISTS = "OPEN_REQUEST_EXISTS"
        const val COMPANY_NOT_ELIGIBLE = "COMPANY_NOT_ELIGIBLE"
        const val CLASSIFICATION_INVALID = "CLASSIFICATION_INVALID"
    }
}

/** Dịch vụ thường gặp của mỗi loại sự cố — chọn sẵn khi người dùng chọn loại (vẫn đổi được). */
fun IncidentCategory.defaultService(): ServiceCode = when (this) {
    IncidentCategory.TIRE -> ServiceCode.TIRE_REPAIR
    IncidentCategory.BATTERY -> ServiceCode.JUMP_START
    IncidentCategory.FUEL -> ServiceCode.FUEL_DELIVERY
    IncidentCategory.ACCIDENT -> ServiceCode.TOWING
    IncidentCategory.LOCKOUT -> ServiceCode.LOCKOUT_SERVICE
    IncidentCategory.ENGINE, IncidentCategory.OTHER -> ServiceCode.ONSITE_REPAIR
}

sealed interface CreateRequestEvent {
    data class Submitted(val requestId: Long) : CreateRequestEvent
    /** Mở yêu cầu đang mở; [requestId] null (không hỏi được / vừa kết thúc) thì về trang chủ. */
    data class ViewOpenRequest(val requestId: Long?) : CreateRequestEvent
}

data class CreateRequestUiState(
    val vehicleType: VehicleType? = null,
    val description: String = "",
    val locationId: String? = null,
    val locations: List<LocationDto> = emptyList(),
    val locationsLoading: Boolean = false,
    val locationsError: UiText? = null,
    /** Gợi ý của trợ lý AI (mở từ thẻ công ty) — `null` khi tự điền. */
    val aiSuggestion: AssistantPrefill? = null,
    val category: IncidentCategory? = null,
    val urgency: Urgency = Urgency.MEDIUM,
    val service: ServiceCode? = null,
    val criticalConfirmed: Boolean = false,
    val matches: List<MatchDto> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: UiText? = null,
    val selectedCompanyId: Long? = null,
    /** Công ty mở form từ hồ sơ / thẻ trợ lý; không lưu vào SavedStateHandle, tải lại khi khôi phục. */
    val preferredCompany: CompanyPublicDto? = null,
    /** Vì sao công ty chọn sẵn không chọn được với dịch vụ / vị trí hiện tại. */
    val preferredNotice: UiText? = null,
    val isSubmitting: Boolean = false,
    val showOpenRequestDialog: Boolean = false,
    val vehicleTypeError: UiText? = null,
    val descriptionError: UiText? = null,
    val locationError: UiText? = null,
    val categoryError: UiText? = null,
    val serviceError: UiText? = null,
    val safetyError: UiText? = null,
    val companyError: UiText? = null,
    val generalError: UiText? = null,
) {
    val location: LocationDto? get() = locations.firstOrNull { it.id == locationId }

    val fromAssistant: Boolean get() = aiSuggestion != null

    /** BR-10: gợi ý AI không chắc chắn và người dùng chưa tự chọn loại sự cố. */
    val needsCategoryChoice: Boolean get() = aiSuggestion?.lowConfidence == true && category == null

    /** BR-09: đang chọn mức khẩn cấp → hiện hộp đỏ 113/114/115. */
    val showEmergencyBox: Boolean get() = urgency == Urgency.CRITICAL

    val needsSafetyConfirmation: Boolean get() = showEmergencyBox && !criticalConfirmed

    /** Đủ loại xe + vị trí + dịch vụ thì mới tìm được đơn vị. */
    val canSearch: Boolean get() = vehicleType != null && location != null && service != null

    val selectedMatch: MatchDto? get() = matches.firstOrNull { it.companyId == selectedCompanyId }

    val hasErrors: Boolean
        get() = listOf(vehicleTypeError, descriptionError, locationError, categoryError, serviceError, safetyError,
            companyError).any { it != null }
}
