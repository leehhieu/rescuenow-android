package com.example.rescueapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.session.SessionManager
import com.example.rescueapp.core.session.SessionState
import com.example.rescueapp.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** ViewModel cấp Activity: đọc phiên đã lưu + làm mới qua `/api/me` một lần khi mở app. */
@HiltViewModel
class AppViewModel @Inject constructor(
    sessionManager: SessionManager,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionManager.state

    init {
        viewModelScope.launch { authRepository.restoreSession() }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}
