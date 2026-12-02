package com.example.rescueapp.ui.admin.reviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val items: List<AdminReviewDto> = emptyList(),
    val error: UiText? = null,
    val confirmTarget: AdminReviewDto? = null,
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

    fun load() {
        loadJob?.cancel()
        val filter = _uiState.value.filter
        loadJob = viewModelScope.launch {
            val result = repository.reviews(filter.hidden)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(isLoading = false, items = result.data, error = null)
                    is AppResult.Failure -> it.copy(isLoading = false, error = result.error.message)
                }
            }
        }
    }

    fun askToggle(review: AdminReviewDto) = _uiState.update { it.copy(confirmTarget = review) }
    fun dismissConfirm() = _uiState.update { it.copy(confirmTarget = null) }

    fun confirmToggle() {
        val target = _uiState.value.confirmTarget ?: return
        _uiState.update { it.copy(confirmTarget = null) }
        viewModelScope.launch {
            when (val result = repository.setHidden(target.id, hidden = !target.hidden)) {
                is AppResult.Success -> _uiState.update { state ->
                    val updated = result.data
                    // Mục không còn khớp bộ lọc (vd đang xem "Đang hiện" mà vừa ẩn) thì bỏ khỏi danh sách
                    val stillMatches = state.filter.hidden == null || state.filter.hidden == updated.hidden
                    state.copy(items = if (stillMatches) state.items.map { if (it.id == updated.id) updated else it }
                    else state.items.filterNot { it.id == updated.id })
                }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.message) }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }
}
