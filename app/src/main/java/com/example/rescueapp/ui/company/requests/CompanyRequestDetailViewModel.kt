package com.example.rescueapp.ui.company.requests

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.network.dto.company.CompanyRequestDetailDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.result.pollingFlow
import com.example.rescueapp.core.session.SessionManager
import com.example.rescueapp.core.session.SessionState
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.data.repository.AuthRepository
import com.example.rescueapp.data.repository.CompanyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class DetailLocal(
    val showAccept: Boolean = false,
    val showStartDialog: Boolean = false,
    val showComplete: Boolean = false,
    val isStarting: Boolean = false,
    val message: UiText? = null,
)

private data class DetailLoaded(
    val isLoading: Boolean = true,
    val detail: CompanyRequestDetailDto? = null,
    val error: UiText? = null,
)

data class CompanyRequestDetailUiState(
    val isLoading: Boolean = true,
    val detail: CompanyRequestDetailDto? = null,
    val error: UiText? = null,
    val companyStatus: CompanyStatus? = null,
    val showAccept: Boolean = false,
    val showStartDialog: Boolean = false,
    val showComplete: Boolean = false,
    val isStarting: Boolean = false,
    val message: UiText? = null,
) {
    /** Chỉ công ty đã duyệt mới nhận việc mới; tạm khoá vẫn bắt đầu / hoàn tất được việc đã nhận. */
    val canAccept: Boolean get() = detail?.status == RequestStatus.PENDING && companyStatus == CompanyStatus.APPROVED
    val canStart: Boolean get() = detail?.status == RequestStatus.ACCEPTED
    val canComplete: Boolean get() = detail?.status == RequestStatus.IN_PROGRESS
}

/**
 * UC-21…24 — chi tiết một yêu cầu phía công ty: làm mới 5 s cho tới khi yêu cầu kết thúc (người dùng có thể huỷ bất
 * cứ lúc nào khi còn chờ); hành động theo trạng thái: Nhận (sheet) → Bắt đầu (xác nhận) → Hoàn tất (sheet).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CompanyRequestDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    sessionManager: SessionManager,
    private val repository: CompanyRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val requestId: Long = checkNotNull(savedStateHandle.get<Long>(KEY_REQUEST_ID))

    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val local = MutableStateFlow(DetailLocal())

    private val companyStatus: Flow<CompanyStatus?> =
        sessionManager.state.map { (it as? SessionState.LoggedIn)?.session?.companyStatus }

    private val loaded: Flow<DetailLoaded> = refreshes
        .onStart { emit(Unit) }
        .flatMapLatest {
            pollingFlow(stopWhen = { it is AppResult.Success && it.data.status in FINISHED }) {
                repository.request(requestId)
            }
        }
        .runningFold(DetailLoaded()) { state, result ->
            when (result) {
                is AppResult.Success -> DetailLoaded(isLoading = false, detail = result.data)
                is AppResult.Failure -> state.copy(isLoading = false, error = result.error.message)
            }
        }

    val uiState: StateFlow<CompanyRequestDetailUiState> = combine(loaded, local, companyStatus) { data, ui, status ->
        CompanyRequestDetailUiState(
            isLoading = data.isLoading, detail = data.detail, error = data.error, companyStatus = status,
            showAccept = ui.showAccept, showStartDialog = ui.showStartDialog, showComplete = ui.showComplete,
            isStarting = ui.isStarting, message = ui.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CompanyRequestDetailUiState())

    fun refresh() {
        refreshes.tryEmit(Unit)
    }

    fun openAccept() = local.update { it.copy(showAccept = true) }
    fun openStartDialog() = local.update { it.copy(showStartDialog = true) }
    fun dismissStartDialog() = local.update { it.copy(showStartDialog = false) }
    fun openComplete() = local.update { it.copy(showComplete = true) }
    fun closeSheets() = local.update { it.copy(showAccept = false, showComplete = false) }
    fun messageShown() = local.update { it.copy(message = null) }

    /** Kết quả từ sheet Nhận / Hoàn tất. */
    fun onSheetEvent(event: SheetEvent) {
        local.update {
            it.copy(showAccept = false, showComplete = false,
                message = (event as? SheetEvent.Conflict)?.message)
        }
        refresh()
    }

    fun confirmStart() {
        if (local.value.isStarting) return
        local.update { it.copy(isStarting = true) }
        viewModelScope.launch {
            val result = repository.start(requestId)
            var message: UiText? = null
            if (result is AppResult.Failure) {
                message = when (result.error.code) {
                    in STALE_REQUEST_CODES -> result.error.message
                    COMPANY_NOT_APPROVED -> {
                        authRepository.refreshCurrentUser()
                        UiText.Res(R.string.company_not_approved_refreshed)
                    }
                    else -> result.error.message
                }
            }
            local.update { it.copy(isStarting = false, showStartDialog = false, message = message) }
            refresh()
        }
    }

    companion object {
        const val KEY_REQUEST_ID = "requestId"
        private const val STOP_TIMEOUT_MS = 1_000L
        private val FINISHED = setOf(RequestStatus.COMPLETED, RequestStatus.CANCELLED, RequestStatus.EXPIRED)
    }
}
