package com.example.rescueapp.ui.user.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.network.dto.request.RequestDetailDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.result.pollingFlow
import com.example.rescueapp.data.repository.RequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn

data class UserHomeUiState(
    val isLoading: Boolean = true,
    /** Yêu cầu đang mở (BR-04: tối đa một); `null` = không có. */
    val active: RequestDetailDto? = null,
    val error: UiText? = null,
)

/**
 * Trang chủ USER: hỏi `GET /api/requests/me/active` mỗi 5 s khi màn đang hiện (polling dừng khi rời màn / app chạy
 * nền). Lỗi tạm thời giữ dữ liệu cũ và hiện thông báo; lần làm mới sau tự thử lại.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class UserHomeViewModel @Inject constructor(
    private val repository: RequestRepository,
) : ViewModel() {

    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val uiState: StateFlow<UserHomeUiState> = refreshes
        .onStart { emit(Unit) }
        .flatMapLatest { pollingFlow { repository.active() } }
        .runningFold(UserHomeUiState()) { state, result ->
            when (result) {
                is AppResult.Success -> UserHomeUiState(isLoading = false, active = result.data)
                is AppResult.Failure -> state.copy(isLoading = false, error = result.error.message)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserHomeUiState())

    fun refresh() {
        refreshes.tryEmit(Unit)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 1_000L
    }
}
