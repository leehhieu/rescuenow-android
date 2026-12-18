package com.example.rescueapp.ui.user.tracking

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.network.dto.request.RequestDetailDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.result.pollingFlow
import com.example.rescueapp.data.repository.RequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Phần trạng thái do người dùng tạo ra trên màn (hộp thoại huỷ, thông báo…), tách khỏi dữ liệu polling. */
private data class TrackingLocal(
    val showCancelDialog: Boolean = false,
    val cancelReason: String = "",
    val cancelReasonError: UiText? = null,
    val isCancelling: Boolean = false,
    val showReview: Boolean = false,
    val message: UiText? = null,
)

private data class Loaded(val isLoading: Boolean = true, val detail: RequestDetailDto? = null, val error: UiText? = null)

data class RequestTrackingUiState(
    val isLoading: Boolean = true,
    val detail: RequestDetailDto? = null,
    val error: UiText? = null,
    val showCancelDialog: Boolean = false,
    val cancelReason: String = "",
    val cancelReasonError: UiText? = null,
    val isCancelling: Boolean = false,
    val showReview: Boolean = false,
    val message: UiText? = null,
) {
    val canCancel: Boolean get() = detail?.canCancel == true && detail.status == RequestStatus.PENDING
    val canReview: Boolean get() = detail?.canReview == true
    val canResend: Boolean get() = detail?.status == RequestStatus.EXPIRED
}

sealed interface TrackingEvent {
    /** Mở màn tạo yêu cầu, điền sẵn dữ liệu của yêu cầu đã hết hạn. */
    data class Resend(val fromRequestId: Long) : TrackingEvent
}

/**
 * UC-13 theo dõi yêu cầu: hỏi `GET /api/requests/{id}` mỗi 5 s khi màn đang hiện, **dừng hẳn** khi trạng thái đã
 * kết thúc (hoàn tất / huỷ / hết hạn). UC-14 huỷ khi còn chờ (BR-05); gặp 409 (công ty vừa nhận) → tải lại + báo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RequestTrackingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RequestRepository,
) : ViewModel() {

    /** Tên tham số route [com.example.rescueapp.ui.navigation.RequestTrackingRoute]. */
    val requestId: Long = checkNotNull(savedStateHandle.get<Long>(KEY_REQUEST_ID))

    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val local = MutableStateFlow(TrackingLocal())
    private val _events = Channel<TrackingEvent>(Channel.BUFFERED)
    val events: Flow<TrackingEvent> = _events.receiveAsFlow()

    private val loaded: Flow<Loaded> = refreshes
        .onStart { emit(Unit) }
        .flatMapLatest {
            pollingFlow(stopWhen = { it is AppResult.Success && it.data.status in FINISHED }) {
                repository.detail(requestId)
            }
        }
        .runningFold(Loaded()) { state, result ->
            when (result) {
                is AppResult.Success -> Loaded(isLoading = false, detail = result.data)
                is AppResult.Failure -> state.copy(isLoading = false, error = result.error.message)
            }
        }

    val uiState: StateFlow<RequestTrackingUiState> = combine(loaded, local) { data, ui ->
        RequestTrackingUiState(
            isLoading = data.isLoading, detail = data.detail, error = data.error,
            showCancelDialog = ui.showCancelDialog, cancelReason = ui.cancelReason,
            cancelReasonError = ui.cancelReasonError, isCancelling = ui.isCancelling,
            showReview = ui.showReview, message = ui.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), RequestTrackingUiState())

    fun refresh() {
        refreshes.tryEmit(Unit)
    }

    fun openCancelDialog() = local.update { it.copy(showCancelDialog = true, cancelReason = "", cancelReasonError = null) }

    fun dismissCancelDialog() = local.update { it.copy(showCancelDialog = false) }

    fun setCancelReason(text: String) = local.update { it.copy(cancelReason = text, cancelReasonError = null) }

    fun confirmCancel() {
        if (local.value.isCancelling) return
        val reason = local.value.cancelReason.trim()
        if (reason.length > NOTE_MAX) {
            local.update { it.copy(cancelReasonError = UiText.Res(R.string.validation_note)) }
            return
        }
        local.update { it.copy(isCancelling = true) }
        viewModelScope.launch {
            val result = repository.cancel(requestId, reason.ifEmpty { null })
            local.update {
                it.copy(
                    isCancelling = false,
                    showCancelDialog = false,
                    message = when {
                        result is AppResult.Success -> null
                        (result as AppResult.Failure).error.code in CONFLICT_CODES ->
                            UiText.Res(R.string.request_changed_reloaded)
                        else -> result.error.message
                    },
                )
            }
            refresh()
        }
    }

    fun resend() {
        viewModelScope.launch { _events.send(TrackingEvent.Resend(requestId)) }
    }

    fun openReview() = local.update { it.copy(showReview = true) }

    fun dismissReview() = local.update { it.copy(showReview = false) }

    fun onReviewSubmitted() {
        local.update { it.copy(showReview = false, message = UiText.Res(R.string.review_thanks)) }
        refresh()
    }

    fun messageShown() = local.update { it.copy(message = null) }

    companion object {
        const val KEY_REQUEST_ID = "requestId"
        private const val NOTE_MAX = 255
        private const val STOP_TIMEOUT_MS = 1_000L
        val FINISHED = setOf(RequestStatus.COMPLETED, RequestStatus.CANCELLED, RequestStatus.EXPIRED)
        /** 409: không còn ở trạng thái chờ (INVALID_STATE_TRANSITION) hoặc hai bên cùng sửa (CONCURRENT_UPDATE). */
        private val CONFLICT_CODES = setOf("INVALID_STATE_TRANSITION", "CONCURRENT_UPDATE")
    }
}
