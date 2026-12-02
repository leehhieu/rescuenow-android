package com.example.rescueapp.ui.company.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.network.dto.company.RescueVehicleStatus
import com.example.rescueapp.core.network.dto.company.VehicleDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.AuthRepository
import com.example.rescueapp.data.repository.CompanyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AcceptRequestUiState(
    val vehicles: List<VehicleDto> = emptyList(),
    val vehiclesLoading: Boolean = true,
    val vehicleId: Long? = null,
    val staffName: String = "",
    val eta: String = "",
    val vehicleError: UiText? = null,
    val staffError: UiText? = null,
    val etaError: UiText? = null,
    val message: UiText? = null,
    val isSubmitting: Boolean = false,
) {
    /** Đã tải xong mà không có xe sẵn sàng → hiện hướng dẫn + lối tắt sang quản lý xe (BR-03). */
    val noAvailableVehicle: Boolean get() = !vehiclesLoading && vehicles.isEmpty()
}

/**
 * UC-22 / quy trình 4.2 bước 2–4: chọn xe **đang sẵn sàng** của công ty, nhập nhân viên đi cứu, phản hồi ETA (điền sẵn
 * gợi ý của hệ thống, sửa được 1–180 phút). Kiểm tại app trước khi gọi API; BR-07 server kiểm lại.
 */
@HiltViewModel
class AcceptRequestViewModel @Inject constructor(
    private val repository: CompanyRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AcceptRequestUiState())
    val uiState: StateFlow<AcceptRequestUiState> = _uiState.asStateFlow()

    private val _events = Channel<SheetEvent>(Channel.BUFFERED)
    val events: Flow<SheetEvent> = _events.receiveAsFlow()

    private var requestId: Long? = null

    /** Gọi khi mở sheet; chỉ có tác dụng lần đầu (xoay màn hình không ghi đè dữ liệu đang nhập). */
    fun start(requestId: Long, suggestedEta: Int) {
        if (this.requestId != null) return
        this.requestId = requestId
        _uiState.update { it.copy(eta = suggestedEta.toString()) }
        loadVehicles()
    }

    fun loadVehicles() {
        _uiState.update { it.copy(vehiclesLoading = true) }
        viewModelScope.launch {
            val result = repository.vehicles()
            _uiState.update { state ->
                when (result) {
                    is AppResult.Success -> {
                        val available = result.data.filter { it.status == RescueVehicleStatus.AVAILABLE }
                        state.copy(
                            vehicles = available,
                            vehiclesLoading = false,
                            vehicleId = state.vehicleId?.takeIf { id -> available.any { it.id == id } },
                        )
                    }
                    is AppResult.Failure -> state.copy(vehiclesLoading = false, message = result.error.message)
                }
            }
        }
    }

    fun selectVehicle(id: Long) = _uiState.update { it.copy(vehicleId = id, vehicleError = null) }

    fun setStaffName(text: String) = _uiState.update { it.copy(staffName = text, staffError = null) }

    fun setEta(text: String) = _uiState.update { it.copy(eta = text.filter(Char::isDigit), etaError = null) }

    fun submit() {
        val state = _uiState.value
        val id = requestId ?: return
        if (state.isSubmitting) return
        val staff = state.staffName.trim()
        val eta = state.eta.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val errors = state.copy(
            vehicleError = if (state.vehicleId == null) UiText.Res(R.string.validation_vehicle_select) else null,
            staffError = if (staff.length !in 2..100) UiText.Res(R.string.validation_staff_name) else null,
            etaError = if (state.eta.isNotBlank() && (eta == null || eta !in 1..180)) {
                UiText.Res(R.string.validation_eta)
            } else null,
        )
        if (errors.vehicleError != null || errors.staffError != null || errors.etaError != null) {
            _uiState.value = errors
            return
        }
        val vehicleId = state.vehicleId ?: return
        _uiState.update { it.copy(isSubmitting = true, message = null) }
        viewModelScope.launch {
            when (val result = repository.accept(id, vehicleId, staff, eta)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _events.send(SheetEvent.Done)
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    when (result.error.code) {
                        VEHICLE_NOT_AVAILABLE -> {
                            _uiState.update {
                                it.copy(vehicleId = null, message = UiText.Res(R.string.vehicle_not_available_reloaded))
                            }
                            loadVehicles()
                        }
                        in STALE_REQUEST_CODES -> _events.send(SheetEvent.Conflict(result.error.message))
                        COMPANY_NOT_APPROVED -> {
                            authRepository.refreshCurrentUser()
                            _events.send(SheetEvent.Conflict(UiText.Res(R.string.company_not_approved_refreshed)))
                        }
                        else -> _uiState.update { it.copy(message = result.error.message) }
                    }
                }
            }
        }
    }
}
