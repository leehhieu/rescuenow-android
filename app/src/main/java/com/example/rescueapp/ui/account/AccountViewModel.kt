package com.example.rescueapp.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.session.Session
import com.example.rescueapp.core.session.SessionManager
import com.example.rescueapp.core.session.SessionState
import com.example.rescueapp.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tab Tài khoản: thông tin người đang đăng nhập (đọc từ phiên) + đăng xuất. */
@HiltViewModel
class AccountViewModel @Inject constructor(
    sessionManager: SessionManager,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val session: StateFlow<Session?> = sessionManager.state
        .map { (it as? SessionState.LoggedIn)?.session }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), sessionManager.currentSession())

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}
