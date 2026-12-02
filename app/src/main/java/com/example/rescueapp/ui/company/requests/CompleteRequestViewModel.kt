package com.example.rescueapp.ui.company.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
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

data class CompleteRequestUiState(
    val finalPrice: String = "",
    val note: String = "",
    val priceError: UiText? = null,
    val noteError: UiText? = null,
    val message: UiText? = null,
    val isSubmitting: Boolean = false,
)

/** UC-24 / quy trình 4.2 bước 6–7: ghi nhận giá cuối (tiền mặt, điền sẵn giá dự kiến — BR-11) và hoàn tất. */
@HiltViewModel
class CompleteRequestViewModel @Inject constructor(
    private val repository: CompanyRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompleteRequestUiState())
    val uiState: StateFlow<CompleteRequestUiState> = _uiState.asStateFlow()

    private val _events = Channel<SheetEvent>(Channel.BUFFERED)
    val events: Flow<SheetEvent> = _events.receiveAsFlow()

    private var requestId: Long? = null

    fun start(requestId: Long, estimatedPrice: Long) {
        if (this.requestId != null) return
        this.requestId = requestId
        _uiState.update { it.copy(finalPrice = estimatedPrice.toString()) }
    }

    fun setFinalPrice(text: String) = _uiState.update {
        it.copy(finalPrice = text.filter { c -> c.isDigit() || c == '-' }, priceError = null)
    }

    fun setNote(text: String) = _uiState.update { it.copy(note = text, noteError = null) }

    fun submit() {
        val state = _uiState.value
        val id = requestId ?: return
        if (state.isSubmitting) return
        val price = state.finalPrice.trim().toLongOrNull()
        val note = state.note.trim()
        val priceError = if (price == null || price !in 0..MAX_PRICE) UiText.Res(R.string.validation_final_price) else null
        val noteError = if (note.length > NOTE_MAX) UiText.Res(R.string.validation_note) else null
        if (priceError != null || noteError != null || price == null) {
            _uiState.update { it.copy(priceError = priceError, noteError = noteError) }
            return
        }
        _uiState.update { it.copy(isSubmitting = true, message = null) }
        viewModelScope.launch {
            when (val result = repository.complete(id, price, note.ifEmpty { null })) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _events.send(SheetEvent.Done)
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    when (result.error.code) {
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

    companion object {
        const val MAX_PRICE = 50_000_000L
        private const val NOTE_MAX = 255
    }
}
