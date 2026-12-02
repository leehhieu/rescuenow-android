package com.example.rescueapp.ui.company.requests

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.network.dto.company.CompanyRequestSummaryDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.result.pollingFlow
import com.example.rescueapp.core.session.SessionManager
import com.example.rescueapp.core.session.SessionState
import com.example.rescueapp.data.repository.AuthRepository
import com.example.rescueapp.data.repository.CompanyRepository
import com.example.rescueapp.data.repository.RequestGroup
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CompanyRequestsUiState(
    val companyStatus: CompanyStatus? = null,
    val companyStatusNote: String? = null,
    /** Nhóm được xem theo trạng thái công ty (Plan/02-api.md mục 4); rỗng khi bị khoá (chờ duyệt / bị từ chối). */
    val groups: List<RequestGroup> = emptyList(),
    val selected: RequestGroup = RequestGroup.PENDING,
    /** Số yêu cầu chờ nhận — "thông báo" yêu cầu mới; null khi công ty không được nhận việc. */
    val pendingCount: Int? = null,
    val items: List<CompanyRequestSummaryDto> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiText? = null,
) {
    val isLocked: Boolean get() = companyStatus == CompanyStatus.PENDING || companyStatus == CompanyStatus.REJECTED
}

/**
 * UC-21: yêu cầu gửi tới công ty theo 3 nhóm, làm mới 5 s khi màn đang hiện. Theo trạng thái công ty (BR-01):
 * chờ duyệt / bị từ chối → **không gọi API**, hiện giải thích; tạm khoá → chỉ còn "Đang xử lý", "Đã xong" (làm nốt
 * việc đã nhận, không nhận việc mới); đã duyệt → đủ 3 nhóm, nhóm "Chờ nhận" kèm số đếm.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CompanyRequestsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    sessionManager: SessionManager,
    private val repository: CompanyRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val selected = savedStateHandle.getStateFlow(KEY_GROUP, RequestGroup.PENDING.name)
        .map { RequestGroup.valueOf(it) }
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private data class Company(val status: CompanyStatus?, val note: String?)

    private val company: Flow<Company> = sessionManager.state
        .map { (it as? SessionState.LoggedIn)?.session.let { s -> Company(s?.companyStatus, s?.companyStatusNote) } }
        .distinctUntilChanged()

    val uiState: StateFlow<CompanyRequestsUiState> =
        combine(company, selected, refreshes.onStart { emit(Unit) }) { c, group, _ -> c to group }
            .flatMapLatest { (c, wanted) ->
                val groups = groupsFor(c.status)
                if (groups.isEmpty()) {
                    flowOf(CompanyRequestsUiState(c.status, c.note, isLoading = false))
                } else {
                    val group = if (wanted in groups) wanted else groups.first()
                    pollingFlow { fetch(group, canSeePending = RequestGroup.PENDING in groups) }
                        .runningFold(CompanyRequestsUiState(c.status, c.note, groups, group)) { state, fetched ->
                            fetched.applyTo(state)
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CompanyRequestsUiState())

    fun select(group: RequestGroup) {
        savedStateHandle[KEY_GROUP] = group.name
    }

    fun refresh() {
        refreshes.tryEmit(Unit)
    }

    /** Công ty đang bị khoá (chờ duyệt / bị từ chối): hỏi lại `/api/me` — admin vừa duyệt thì mở khoá ngay. */
    fun refreshCompanyStatus() {
        viewModelScope.launch { authRepository.refreshCurrentUser() }
    }

    /** Một lần làm mới: danh sách nhóm đang xem + số "Chờ nhận" (dùng lại kết quả khi đang xem chính nhóm đó). */
    private data class Fetched(
        val items: AppResult<List<CompanyRequestSummaryDto>>,
        val pending: AppResult<List<CompanyRequestSummaryDto>>?,
    ) {
        fun applyTo(state: CompanyRequestsUiState): CompanyRequestsUiState {
            val pendingCount = (pending as? AppResult.Success)?.data?.size ?: state.pendingCount
            return when (items) {
                is AppResult.Success -> state.copy(items = items.data, pendingCount = pendingCount, isLoading = false,
                    error = null)
                is AppResult.Failure -> state.copy(pendingCount = pendingCount, isLoading = false,
                    error = items.error.message)
            }
        }
    }

    private suspend fun fetch(group: RequestGroup, canSeePending: Boolean): Fetched {
        val pending = if (canSeePending) repository.requests(RequestGroup.PENDING) else null
        val items = if (group == RequestGroup.PENDING && pending != null) pending else repository.requests(group)
        return Fetched(items, pending)
    }

    companion object {
        private const val KEY_GROUP = "group"
        private const val STOP_TIMEOUT_MS = 1_000L

        fun groupsFor(status: CompanyStatus?): List<RequestGroup> = when (status) {
            CompanyStatus.APPROVED -> RequestGroup.entries
            CompanyStatus.SUSPENDED -> listOf(RequestGroup.ACTIVE, RequestGroup.DONE)
            CompanyStatus.PENDING, CompanyStatus.REJECTED, null -> emptyList()
        }
    }
}
