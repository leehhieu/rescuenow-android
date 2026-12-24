package com.example.rescueapp.ui.user.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.request.NearbyCompanyDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.session.SelectedLocationStore
import com.example.rescueapp.data.repository.CompanyDirectoryRepository
import com.example.rescueapp.data.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NearbyCompaniesUiState(
    val locations: List<LocationDto> = emptyList(),
    val locationsError: UiText? = null,
    val selectedLocationId: String? = null,
    val vehicleFilter: VehicleType? = null,
    val companies: List<NearbyCompanyDto> = emptyList(),
    /** Lần tải đầu sau khi đổi vị trí / bộ lọc (hiện khung xương). */
    val isLoading: Boolean = false,
    /** Kéo để làm mới: giữ danh sách cũ, chỉ hiện vòng quay ở trên. */
    val isRefreshing: Boolean = false,
    val error: UiText? = null,
) {
    val location: LocationDto? get() = locations.firstOrNull { it.id == selectedLocationId }
}

/**
 * Danh sách đội cứu hộ gần ở trang chủ USER (UC-18, ADR-018). Vị trí là điểm mẫu, nhớ bằng [SelectedLocationStore]
 * để form tạo yêu cầu dùng lại. **Không polling** (danh sách ít đổi): tải lại khi đổi vị trí, đổi bộ lọc hoặc kéo
 * xuống làm mới.
 */
@HiltViewModel
class NearbyCompaniesViewModel @Inject constructor(
    private val directoryRepository: CompanyDirectoryRepository,
    private val locationRepository: LocationRepository,
    private val locationStore: SelectedLocationStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NearbyCompaniesUiState())
    val uiState: StateFlow<NearbyCompaniesUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            val savedId = locationStore.selectedLocationId.first()
            _uiState.update { it.copy(selectedLocationId = savedId) }
            loadLocations()
            // Chọn vị trí ở trợ lý AI / form tạo yêu cầu thì trang chủ đổi theo (QA-04)
            locationStore.selectedLocationId.collect(::onStoredLocation)
        }
    }

    private fun onStoredLocation(id: String?) {
        val state = _uiState.value
        if (id == null || id == state.selectedLocationId) return
        if (state.locations.isNotEmpty() && state.locations.none { it.id == id }) return
        _uiState.update { it.copy(selectedLocationId = id, companies = emptyList()) }
        load(refreshing = false)
    }

    fun selectLocation(location: LocationDto) {
        if (location.id == _uiState.value.selectedLocationId) return
        _uiState.update { it.copy(selectedLocationId = location.id, companies = emptyList()) }
        viewModelScope.launch { locationStore.select(location.id) }
        load(refreshing = false)
    }

    fun setVehicleFilter(type: VehicleType?) {
        if (type == _uiState.value.vehicleFilter) return
        _uiState.update { it.copy(vehicleFilter = type) }
        load(refreshing = false)
    }

    fun refresh() {
        if (_uiState.value.locations.isEmpty()) {
            viewModelScope.launch { loadLocations() }
        } else {
            load(refreshing = true)
        }
    }

    private suspend fun loadLocations() {
        when (val result = locationRepository.locations()) {
            is AppResult.Success -> {
                // Điểm đã lưu không còn trong danh sách của server → coi như chưa chọn
                _uiState.update { state ->
                    state.copy(
                        locations = result.data,
                        locationsError = null,
                        selectedLocationId = state.selectedLocationId?.takeIf { id -> result.data.any { it.id == id } },
                    )
                }
                load(refreshing = false)
            }
            is AppResult.Failure -> _uiState.update { it.copy(locationsError = result.error.message, isRefreshing = false) }
        }
    }

    private fun load(refreshing: Boolean) {
        val state = _uiState.value
        val location = state.location ?: run {
            _uiState.update { it.copy(isRefreshing = false) }
            return
        }
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = !refreshing, isRefreshing = refreshing, error = null) }
        loadJob = viewModelScope.launch {
            val result = directoryRepository.nearby(location.lat, location.lng, state.vehicleFilter)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(isLoading = false, isRefreshing = false, companies = result.data)
                    is AppResult.Failure -> it.copy(isLoading = false, isRefreshing = false, error = result.error.message)
                }
            }
        }
    }
}
