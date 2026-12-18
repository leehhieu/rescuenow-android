package com.example.rescueapp.ui.user.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.network.dto.request.RequestSummaryDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.RequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = true,
    /** Kéo để làm mới — dữ liệu cũ vẫn hiện. */
    val isRefreshing: Boolean = false,
    val items: List<RequestSummaryDto> = emptyList(),
    val error: UiText? = null,
) {
    val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty()
}

/** UC-16 lịch sử yêu cầu: tải mỗi lần mở tab (`GET /api/requests/me`, mới nhất trước, tối đa 50). */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: RequestRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    /** Lần đầu: skeleton; lần sau giữ danh sách cũ, chỉ [pullToRefresh] mới hiện vòng quay đầu danh sách. */
    fun load(pullToRefresh: Boolean = false) {
        _uiState.update { it.copy(isLoading = it.items.isEmpty(), isRefreshing = pullToRefresh, error = null) }
        viewModelScope.launch {
            _uiState.value = when (val result = repository.mine()) {
                is AppResult.Success -> HistoryUiState(isLoading = false, items = result.data)
                is AppResult.Failure -> _uiState.value.copy(isLoading = false, isRefreshing = false,
                    error = result.error.message)
            }
        }
    }
}
