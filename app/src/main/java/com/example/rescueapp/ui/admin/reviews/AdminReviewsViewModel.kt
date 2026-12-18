package com.example.rescueapp.ui.admin.reviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.network.dto.admin.AdminReviewDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.AdminRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Bộ lọc đánh giá: tham số `hidden` gửi server. */
enum class ReviewFilter(val hidden: Boolean?) { ALL(null), VISIBLE(false), HIDDEN(true) }

data class AdminReviewsUiState(
    val filter: ReviewFilter = ReviewFilter.ALL,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val items: List<AdminReviewDto> = emptyList(),
    val error: UiText? = null,
    val confirmTarget: AdminReviewDto? = null,
    /** Đang gửi ẩn / hiện: hộp thoại giữ mở, nút xác nhận quay. */
    val isSubmitting: Boolean = false,
    val message: UiText? = null,
)

/** UC-42 kiểm duyệt đánh giá: ẩn / hiện lại — ẩn thì không tính vào điểm trung bình của công ty. */
@HiltViewModel
class AdminReviewsViewModel @Inject constructor(
    private val repository: AdminRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminReviewsUiState())
    val uiState: StateFlow<AdminReviewsUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun setFilter(filter: ReviewFilter) {
        _uiState.update { it.copy(filter = filter, isLoading = true) }
        load()
    }

    /** Đổi bộ lọc → skeleton (danh sách cũ không còn đúng); kéo để làm mới → giữ danh sách, vòng quay ở đầu. */
    fun load(pullToRefresh: Boolean = false) {
        loadJob?.cancel()
        val filter = _uiState.value.filter
        if (pullToRefresh) _uiState.update { it.copy(isRefreshing = true) }
        loadJob = viewModelScope.launch {
            val result = repository.reviews(filter.hidden)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(isLoading = false, isRefreshing = false, items = result.data,
                        error = null)
                    is AppResult.Failure -> it.copy(isLoading = false, isRefreshing = false, error = result.error.message)
                }
            }
        }
    }

    fun askToggle(review: AdminReviewDto) = _uiState.update { it.copy(confirmTarget = review) }
    fun dismissConfirm() = _uiState.update { if (it.isSubmitting) it else it.copy(confirmTarget = null) }

    /** Hộp thoại chỉ đóng khi server trả kết quả; bấm lại trong lúc chờ bị bỏ qua. */
    fun confirmToggle() {
        val current = _uiState.value
        val target = current.confirmTarget ?: return
        if (current.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val result = repository.setHidden(target.id, hidden = !target.hidden)
            _uiState.update { state ->
                when (result) {
                    is AppResult.Success -> {
                        val updated = result.data
                        // Mục không còn khớp bộ lọc (vd đang xem "Đang hiện" mà vừa ẩn) thì bỏ khỏi danh sách
                        val stillMatches = state.filter.hidden == null || state.filter.hidden == updated.hidden
                        state.copy(
                            isSubmitting = false, confirmTarget = null,
                            items = if (stillMatches) state.items.map { if (it.id == updated.id) updated else it }
                            else state.items.filterNot { it.id == updated.id },
                            message = UiText.Res(
                                if (updated.hidden) R.string.admin_review_hidden_done else R.string.admin_review_unhidden_done,
                            ),
                        )
                    }
                    is AppResult.Failure -> state.copy(isSubmitting = false, confirmTarget = null,
                        message = result.error.message)
                }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }
}
