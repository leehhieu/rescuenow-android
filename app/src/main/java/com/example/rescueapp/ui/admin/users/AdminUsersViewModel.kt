package com.example.rescueapp.ui.admin.users

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.network.dto.admin.AdminUserDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.AdminRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUsersUiState(
    val query: String = "",
    val role: Role? = null,
    val isLoading: Boolean = true,
    /** Đang tải lại (tìm kiếm, đổi bộ lọc, kéo để làm mới) mà vẫn giữ danh sách cũ. */
    val isRefreshing: Boolean = false,
    val items: List<AdminUserDto> = emptyList(),
    val error: UiText? = null,
    val confirmTarget: AdminUserDto? = null,
    /** Đang gửi khoá / mở khoá: hộp thoại giữ mở, nút xác nhận quay. */
    val isSubmitting: Boolean = false,
    val message: UiText? = null,
)

/**
 * UC-41 tìm và khoá / mở khoá tài khoản. Ô tìm **debounce 400 ms**: gõ nhanh nhiều ký tự chỉ gọi API một lần. Tài khoản
 * ADMIN không khoá được (server cũng chặn). Khoá có hiệu lực ngay vì server tra trạng thái ở mọi request.
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class AdminUsersViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: AdminRepository,
) : ViewModel() {

    private val queryFlow = savedStateHandle.getStateFlow(KEY_QUERY, "")
    private val roleFlow = savedStateHandle.getStateFlow<String?>(KEY_ROLE, null)
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val _uiState = MutableStateFlow(
        AdminUsersUiState(query = queryFlow.value, role = roleFlow.value?.let { Role.valueOf(it) }),
    )
    val uiState: StateFlow<AdminUsersUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                queryFlow.map { it.trim() }.distinctUntilChanged().debounce(DEBOUNCE_MS),
                roleFlow.map { name -> name?.let { Role.valueOf(it) } },
                refreshes.onStart { emit(Unit) },
            ) { query, role, _ -> query to role }
                .collectLatest { (query, role) ->
                    _uiState.update { it.copy(isLoading = it.items.isEmpty(), isRefreshing = it.items.isNotEmpty()) }
                    val result = repository.users(role, query.ifEmpty { null })
                    _uiState.update {
                        when (result) {
                            is AppResult.Success -> it.copy(isLoading = false, isRefreshing = false, items = result.data,
                                error = null)
                            is AppResult.Failure -> it.copy(isLoading = false, isRefreshing = false,
                                error = result.error.message)
                        }
                    }
                }
        }
    }

    fun setQuery(text: String) {
        savedStateHandle[KEY_QUERY] = text
        _uiState.update { it.copy(query = text) }
    }

    fun setRole(role: Role?) {
        savedStateHandle[KEY_ROLE] = role?.name
        _uiState.update { it.copy(role = role) }
    }

    fun refresh() {
        refreshes.tryEmit(Unit)
    }

    fun askToggleLock(user: AdminUserDto) {
        if (!canLock(user)) return
        _uiState.update { it.copy(confirmTarget = user) }
    }

    fun dismissConfirm() = _uiState.update { if (it.isSubmitting) it else it.copy(confirmTarget = null) }

    /** Hộp thoại chỉ đóng khi server trả kết quả; bấm lại trong lúc chờ bị bỏ qua. */
    fun confirmToggleLock() {
        val state = _uiState.value
        val target = state.confirmTarget ?: return
        if (state.isSubmitting) return
        val lock = target.status == AccountStatus.ACTIVE
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val result = repository.setLocked(target.id, locked = lock)
            _uiState.update { s ->
                when (result) {
                    is AppResult.Success -> s.copy(
                        isSubmitting = false, confirmTarget = null,
                        items = s.items.map { if (it.id == result.data.id) result.data else it },
                        message = UiText.Res(if (lock) R.string.admin_user_locked_done else R.string.admin_user_unlocked_done),
                    )
                    is AppResult.Failure -> s.copy(isSubmitting = false, confirmTarget = null, message = result.error.message)
                }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        const val DEBOUNCE_MS = 400L
        private const val KEY_QUERY = "query"
        private const val KEY_ROLE = "role"

        fun canLock(user: AdminUserDto): Boolean = user.role != Role.ADMIN
    }
}
