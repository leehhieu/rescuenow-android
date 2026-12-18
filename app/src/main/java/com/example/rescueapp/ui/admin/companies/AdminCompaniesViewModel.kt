package com.example.rescueapp.ui.admin.companies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.network.dto.admin.AdminCompanyDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.AdminRepository
import com.example.rescueapp.data.repository.CompanyAction
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Hành động đang chờ xác nhận: hộp thoại xác nhận, hoặc hộp nhập lý do nếu [action] cần lý do. */
data class PendingCompanyAction(
    val company: AdminCompanyDto,
    val action: CompanyAction,
    val note: String = "",
    val noteError: UiText? = null,
    val isSubmitting: Boolean = false,
)

data class AdminCompaniesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val all: List<AdminCompanyDto> = emptyList(),
    /** null = tất cả; mặc định Chờ duyệt — việc cần làm nhất của admin. */
    val filter: CompanyStatus? = CompanyStatus.PENDING,
    val selectedId: Long? = null,
    val pending: PendingCompanyAction? = null,
    val error: UiText? = null,
    val message: UiText? = null,
) {
    val items: List<AdminCompanyDto> get() = if (filter == null) all else all.filter { it.status == filter }
    fun count(status: CompanyStatus?): Int = if (status == null) all.size else all.count { it.status == status }
    val selected: AdminCompanyDto? get() = all.firstOrNull { it.id == selectedId }
}

/**
 * UC-40 xác minh công ty. Hành động hợp lệ theo trạng thái nguồn (BR-01, luật thật ở server): chờ duyệt → duyệt /
 * từ chối; đã duyệt → tạm khoá; tạm khoá → mở lại; bị từ chối là trạng thái cuối. Từ chối / tạm khoá bắt nhập lý do.
 */
@HiltViewModel
class AdminCompaniesViewModel @Inject constructor(
    private val repository: AdminRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminCompaniesUiState())
    val uiState: StateFlow<AdminCompaniesUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load(pullToRefresh: Boolean = false) {
        _uiState.update { it.copy(isRefreshing = pullToRefresh) }
        viewModelScope.launch {
            // Tải tất cả một lần rồi lọc trên máy → có luôn số đếm của từng trạng thái
            val result = repository.companies(null)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(isLoading = false, isRefreshing = false, all = result.data, error = null)
                    is AppResult.Failure -> it.copy(isLoading = false, isRefreshing = false, error = result.error.message)
                }
            }
        }
    }

    fun setFilter(status: CompanyStatus?) = _uiState.update { it.copy(filter = status) }
    fun open(company: AdminCompanyDto) = _uiState.update { it.copy(selectedId = company.id) }
    fun closeDetail() = _uiState.update { it.copy(selectedId = null) }

    fun requestAction(company: AdminCompanyDto, action: CompanyAction) =
        _uiState.update { it.copy(pending = PendingCompanyAction(company, action)) }

    fun setNote(text: String) = _uiState.update { it.copy(pending = it.pending?.copy(note = text, noteError = null)) }
    fun dismissAction() = _uiState.update { if (it.pending?.isSubmitting == true) it else it.copy(pending = null) }

    fun confirmAction() {
        val pending = _uiState.value.pending ?: return
        if (pending.isSubmitting) return
        val note = pending.note.trim()
        if (pending.action.needsNote && note.length !in NOTE_RANGE) {
            _uiState.update { it.copy(pending = pending.copy(noteError = UiText.Res(R.string.validation_admin_note))) }
            return
        }
        _uiState.update { it.copy(pending = pending.copy(isSubmitting = true)) }
        viewModelScope.launch {
            val result = repository.companyAction(pending.company.id, pending.action, note.takeIf { pending.action.needsNote })
            when (result) {
                is AppResult.Success -> _uiState.update { state ->
                    state.copy(
                        all = state.all.map { if (it.id == result.data.id) result.data else it },
                        pending = null, selectedId = null, message = UiText.Res(R.string.admin_company_done),
                    )
                }
                is AppResult.Failure -> {
                    val conflict = result.error.code == "INVALID_STATE_TRANSITION"
                    _uiState.update {
                        it.copy(pending = null, selectedId = null,
                            message = if (conflict) UiText.Res(R.string.admin_state_changed) else result.error.message)
                    }
                    if (conflict) load()
                }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        private val NOTE_RANGE = 5..255

        /** BR-01: hành động hợp lệ theo trạng thái hiện tại của công ty. */
        fun actionsFor(status: CompanyStatus): List<CompanyAction> = when (status) {
            CompanyStatus.PENDING -> listOf(CompanyAction.APPROVE, CompanyAction.REJECT)
            CompanyStatus.APPROVED -> listOf(CompanyAction.SUSPEND)
            CompanyStatus.SUSPENDED -> listOf(CompanyAction.REACTIVATE)
            CompanyStatus.REJECTED -> emptyList()
        }
    }
}
