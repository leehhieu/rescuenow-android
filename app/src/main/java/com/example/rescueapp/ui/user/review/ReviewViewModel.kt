package com.example.rescueapp.ui.user.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.RequestRepository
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

data class ReviewUiState(
    val rating: Int = 0,
    val comment: String = "",
    val ratingError: UiText? = null,
    val commentError: UiText? = null,
    val generalError: UiText? = null,
    val isSubmitting: Boolean = false,
)

/** UC-15, BR-08: 1–5 sao bắt buộc, bình luận ≤ 500 ký tự; gửi thành công → sự kiện đóng bottom sheet. */
@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val repository: RequestRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    private val _done = Channel<Unit>(Channel.BUFFERED)
    val done: Flow<Unit> = _done.receiveAsFlow()

    fun setRating(stars: Int) = _uiState.update { it.copy(rating = stars, ratingError = null) }

    fun setComment(text: String) = _uiState.update { it.copy(comment = text, commentError = null) }

    fun submit(requestId: Long) {
        val state = _uiState.value
        if (state.isSubmitting) return
        val comment = state.comment.trim()
        val ratingError = if (state.rating !in 1..5) UiText.Res(R.string.validation_rating) else null
        val commentError = if (comment.length > COMMENT_MAX) UiText.Res(R.string.validation_comment) else null
        if (ratingError != null || commentError != null) {
            _uiState.update { it.copy(ratingError = ratingError, commentError = commentError) }
            return
        }
        _uiState.update { it.copy(isSubmitting = true, generalError = null) }
        viewModelScope.launch {
            when (val result = repository.review(requestId, state.rating, comment.ifEmpty { null })) {
                is AppResult.Success -> {
                    _uiState.value = ReviewUiState()
                    _done.send(Unit)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isSubmitting = false, generalError = result.error.message)
                }
            }
        }
    }

    companion object {
        const val COMMENT_MAX = 500
    }
}
