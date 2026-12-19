package com.example.rescueapp.ui.user.company

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.network.dto.request.CompanyPublicDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.session.SelectedLocationStore
import com.example.rescueapp.data.repository.CompanyDirectoryRepository
import com.example.rescueapp.data.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompanyPublicUiState(
    val isLoading: Boolean = true,
    val company: CompanyPublicDto? = null,
    /** Tên điểm mẫu đang dùng để tính khoảng cách và giá dự kiến. */
    val locationName: String? = null,
    val error: UiText? = null,
)

/**
 * Hồ sơ công khai một công ty (UC-18): bảng giá kèm giá dự kiến theo vị trí đã chọn ở trang chủ, đánh giá gần đây.
 * Nút "Yêu cầu công ty này" mở form tạo yêu cầu với công ty chọn sẵn — server vẫn kiểm BR-03 khi gửi.
 */
@HiltViewModel
class CompanyPublicViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val directoryRepository: CompanyDirectoryRepository,
    private val locationRepository: LocationRepository,
    private val locationStore: SelectedLocationStore,
) : ViewModel() {

    private val companyId: Long = checkNotNull(savedStateHandle[KEY_COMPANY_ID])

    private val _uiState = MutableStateFlow(CompanyPublicUiState())
    val uiState: StateFlow<CompanyPublicUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val locations = when (val result = locationRepository.locations()) {
                is AppResult.Success -> result.data
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isLoading = false, error = result.error.message) }
                    return@launch
                }
            }
            val savedId = locationStore.selectedLocationId.first()
            val location = locations.firstOrNull { it.id == savedId } ?: run {
                _uiState.update { it.copy(isLoading = false, error = UiText.Res(R.string.nearby_pick_location)) }
                return@launch
            }
            when (val result = directoryRepository.profile(companyId, location.lat, location.lng)) {
                is AppResult.Success -> _uiState.update {
                    CompanyPublicUiState(isLoading = false, company = result.data, locationName = location.name)
                }
                is AppResult.Failure -> _uiState.update { it.copy(isLoading = false, error = result.error.message) }
            }
        }
    }

    companion object {
        /** Tên tham số route [com.example.rescueapp.ui.navigation.CompanyPublicRoute]. */
        const val KEY_COMPANY_ID = "companyId"
    }
}
