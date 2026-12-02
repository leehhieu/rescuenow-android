package com.example.rescueapp.ui.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.network.dto.CompanyInfoRequest
import com.example.rescueapp.core.network.dto.CompanyRegistrationRequest
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.RegisterUserRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.validation.Validators
import com.example.rescueapp.data.repository.AuthRepository
import com.example.rescueapp.data.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Danh sách điểm mẫu cho ô chọn vị trí trụ sở. */
data class LocationsUiState(
    val items: List<LocationDto> = emptyList(),
    val isLoading: Boolean = false,
    val error: UiText? = null,
)

/**
 * UC-01 (COMPANY), BR-02: đăng ký tài khoản quản lý + hồ sơ công ty (mọi trường hồ sơ bắt buộc) → công ty ở trạng
 * thái chờ duyệt → đăng nhập luôn, khung COMPANY hiện băng "Hồ sơ đang chờ duyệt". Vị trí trụ sở chọn trong điểm mẫu.
 */
@HiltViewModel
class RegisterCompanyViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val locationRepository: LocationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FormUiState(values = mapOf(RADIUS to DEFAULT_RADIUS) + savedStateHandle.formValues()),
    )
    val uiState: StateFlow<FormUiState> = _uiState.asStateFlow()

    private val _locations = MutableStateFlow(LocationsUiState())
    val locations: StateFlow<LocationsUiState> = _locations.asStateFlow()

    init {
        loadLocations()
    }

    fun loadLocations() {
        if (_locations.value.isLoading) return
        _locations.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val result = locationRepository.locations()) {
                is AppResult.Success -> _locations.value = LocationsUiState(items = result.data)
                is AppResult.Failure -> _locations.update { it.copy(isLoading = false, error = result.error.message) }
            }
        }
    }

    fun onValueChange(key: String, value: String) {
        savedStateHandle.putFormValue(key, value)
        _uiState.update {
            it.copy(values = it.values + (key to value), errors = it.errors - key, generalError = null)
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val errors = validate(state)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors, generalError = null) }
            return
        }
        val location = _locations.value.items.firstOrNull { it.id == state.value(LOCATION) }
        if (location == null) {
            _uiState.update {
                it.copy(errors = mapOf(LOCATION to UiText.Res(R.string.validation_location_required)))
            }
            return
        }
        val request = CompanyRegistrationRequest(
            account = RegisterUserRequest(
                fullName = state.value(FULL_NAME).trim(),
                phone = state.value(PHONE).trim(),
                email = state.value(EMAIL).trim().ifEmpty { null },
                password = state.value(PASSWORD),
            ),
            company = CompanyInfoRequest(
                name = state.value(COMPANY_NAME).trim(),
                licenseNo = state.value(LICENSE_NO).trim(),
                address = state.value(ADDRESS).trim(),
                phone = state.value(COMPANY_PHONE).trim(),
                lat = location.lat,
                lng = location.lng,
                serviceRadiusKm = parseRadius(state.value(RADIUS)),
            ),
        )
        _uiState.update { it.copy(isSubmitting = true, errors = emptyMap(), generalError = null) }
        viewModelScope.launch {
            when (val result = authRepository.registerCompany(request)) {
                is AppResult.Success -> _uiState.update { it.copy(isSubmitting = false) }
                is AppResult.Failure -> {
                    val (fieldErrors, general) = result.error.toFormErrors(FIELDS, SERVER_ALIASES)
                    _uiState.update {
                        it.copy(isSubmitting = false, errors = fieldErrors, generalError = general)
                    }
                }
            }
        }
    }

    private fun validate(state: FormUiState): Map<String, UiText> = buildMap {
        fun check(key: String, error: Int?) = error?.let { put(key, UiText.Res(it)) }
        val password = state.value(PASSWORD)
        check(FULL_NAME, Validators.fullName(state.value(FULL_NAME)))
        check(PHONE, Validators.phone(state.value(PHONE)))
        check(EMAIL, Validators.email(state.value(EMAIL)))
        check(PASSWORD, Validators.password(password))
        check(CONFIRM, Validators.passwordConfirm(password, state.value(CONFIRM)))
        check(COMPANY_NAME, Validators.companyName(state.value(COMPANY_NAME)))
        check(LICENSE_NO, Validators.licenseNo(state.value(LICENSE_NO)))
        check(ADDRESS, Validators.address(state.value(ADDRESS)))
        check(COMPANY_PHONE, Validators.companyPhone(state.value(COMPANY_PHONE)))
        check(LOCATION, Validators.locationChosen(state.value(LOCATION)))
        check(RADIUS, Validators.serviceRadius(state.value(RADIUS)))
    }

    private fun parseRadius(text: String): Double = text.trim().replace(',', '.').toDouble()

    companion object {
        // Khoá ô = tên trường trong JSON gửi server, để lỗi `details` khớp thẳng
        const val FULL_NAME = "account.fullName"
        const val PHONE = "account.phone"
        const val EMAIL = "account.email"
        const val PASSWORD = "account.password"
        const val CONFIRM = "account.passwordConfirm"
        const val COMPANY_NAME = "company.name"
        const val LICENSE_NO = "company.licenseNo"
        const val ADDRESS = "company.address"
        const val COMPANY_PHONE = "company.phone"
        const val LOCATION = "company.location"
        const val RADIUS = "company.serviceRadiusKm"
        const val DEFAULT_RADIUS = "10"

        private val FIELDS = setOf(
            FULL_NAME, PHONE, EMAIL, PASSWORD, CONFIRM, COMPANY_NAME, LICENSE_NO, ADDRESS, COMPANY_PHONE, LOCATION,
            RADIUS,
        )

        /** Server báo lỗi toạ độ theo `company.lat` / `company.lng`; app chỉ có một ô chọn vị trí. */
        private val SERVER_ALIASES = mapOf("company.lat" to LOCATION, "company.lng" to LOCATION)
    }
}
