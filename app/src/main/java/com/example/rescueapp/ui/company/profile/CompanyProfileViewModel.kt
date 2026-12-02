package com.example.rescueapp.ui.company.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.company.CompanyProfileDto
import com.example.rescueapp.core.network.dto.company.CompanyProfileUpdateRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.validation.Validators
import com.example.rescueapp.data.repository.CompanyRepository
import com.example.rescueapp.data.repository.LocationRepository
import com.example.rescueapp.ui.auth.FormUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompanyProfileUiState(
    val isLoading: Boolean = true,
    val profile: CompanyProfileDto? = null,
    val locations: List<LocationDto> = emptyList(),
    val error: UiText? = null,
    val editing: Boolean = false,
    val form: FormUiState = FormUiState(),
    val message: UiText? = null,
) {
    /** Điểm mẫu trùng toạ độ trụ sở hiện tại (null nếu trụ sở không nằm đúng một điểm mẫu). */
    val currentLocation: LocationDto? get() = profile?.let { p -> locations.firstOrNull { it.lat == p.lat && it.lng == p.lng } }
}

/**
 * UC-34 hồ sơ công ty: xem và sửa tên, địa chỉ, hotline, vị trí trụ sở (điểm mẫu), bán kính; mã số DN và trạng thái chỉ
 * xem. Công ty mọi trạng thái đều sửa được (chuẩn bị trong lúc chờ duyệt).
 */
@HiltViewModel
class CompanyProfileViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: CompanyRepository,
    private val locationRepository: LocationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompanyProfileUiState(
        editing = savedStateHandle.get<Boolean>(KEY_EDITING) ?: false,
        form = FormUiState(values = savedStateHandle.get<HashMap<String, String>>(KEY_FORM) ?: hashMapOf()),
    ))
    val uiState: StateFlow<CompanyProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val locations = (locationRepository.locations() as? AppResult.Success)?.data.orEmpty()
            val result = repository.profile()
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(isLoading = false, profile = result.data, locations = locations,
                        error = null)
                    is AppResult.Failure -> it.copy(isLoading = false, locations = locations, error = result.error.message)
                }
            }
        }
    }

    fun startEditing() {
        val state = _uiState.value
        val profile = state.profile ?: return
        val values = hashMapOf(
            NAME to profile.name, ADDRESS to profile.address, PHONE to profile.phone,
            LOCATION to (state.currentLocation?.id ?: ""), RADIUS to formatRadius(profile.serviceRadiusKm),
        )
        savedStateHandle[KEY_FORM] = values
        savedStateHandle[KEY_EDITING] = true
        _uiState.update { it.copy(editing = true, form = FormUiState(values = values)) }
    }

    fun cancelEditing() {
        savedStateHandle[KEY_EDITING] = false
        _uiState.update { it.copy(editing = false) }
    }

    fun onValueChange(key: String, value: String) {
        val values = HashMap(_uiState.value.form.values).apply { put(key, value) }
        savedStateHandle[KEY_FORM] = values
        _uiState.update { it.copy(form = it.form.copy(values = values, errors = it.form.errors - key, generalError = null)) }
    }

    fun save() {
        val state = _uiState.value
        val form = state.form
        if (form.isSubmitting) return
        val errors = buildMap<String, UiText> {
            Validators.companyName(form.value(NAME))?.let { put(NAME, UiText.Res(it)) }
            Validators.address(form.value(ADDRESS))?.let { put(ADDRESS, UiText.Res(it)) }
            Validators.companyPhone(form.value(PHONE))?.let { put(PHONE, UiText.Res(it)) }
            Validators.locationChosen(form.value(LOCATION))?.let { put(LOCATION, UiText.Res(it)) }
            Validators.serviceRadius(form.value(RADIUS))?.let { put(RADIUS, UiText.Res(it)) }
        }
        val location = state.locations.firstOrNull { it.id == form.value(LOCATION) }
        if (errors.isNotEmpty() || location == null) {
            _uiState.update {
                it.copy(form = form.copy(errors = errors.ifEmpty {
                    mapOf(LOCATION to UiText.Res(R.string.validation_location_required))
                }))
            }
            return
        }
        val body = CompanyProfileUpdateRequest(
            name = form.value(NAME).trim(), address = form.value(ADDRESS).trim(), phone = form.value(PHONE).trim(),
            lat = location.lat, lng = location.lng,
            serviceRadiusKm = form.value(RADIUS).trim().replace(',', '.').toDouble(),
        )
        _uiState.update { it.copy(form = form.copy(isSubmitting = true, generalError = null)) }
        viewModelScope.launch {
            when (val result = repository.updateProfile(body)) {
                is AppResult.Success -> {
                    savedStateHandle[KEY_EDITING] = false
                    _uiState.update {
                        it.copy(profile = result.data, editing = false, form = FormUiState(),
                            message = UiText.Res(R.string.profile_saved))
                    }
                }
                is AppResult.Failure -> {
                    val fieldErrors = result.error.fieldErrors.mapNotNull { (field, text) ->
                        val key = SERVER_ALIASES[field] ?: field
                        if (key in FIELDS) key to UiText.Plain(text) else null
                    }.toMap()
                    _uiState.update {
                        it.copy(form = it.form.copy(isSubmitting = false, errors = fieldErrors,
                            generalError = if (fieldErrors.isEmpty()) result.error.message else null))
                    }
                }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    private fun formatRadius(km: Double): String = if (km % 1.0 == 0.0) km.toLong().toString() else km.toString()

    companion object {
        const val NAME = "name"
        const val ADDRESS = "address"
        const val PHONE = "phone"
        const val LOCATION = "location"
        const val RADIUS = "serviceRadiusKm"
        private const val KEY_FORM = "profileForm"
        private const val KEY_EDITING = "profileEditing"
        private val FIELDS = setOf(NAME, ADDRESS, PHONE, LOCATION, RADIUS)
        private val SERVER_ALIASES = mapOf("lat" to LOCATION, "lng" to LOCATION)
    }
}
