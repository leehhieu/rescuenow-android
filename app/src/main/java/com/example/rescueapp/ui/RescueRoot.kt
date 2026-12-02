package com.example.rescueapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.core.session.SessionState
import com.example.rescueapp.core.ui.LoadingState
import com.example.rescueapp.ui.navigation.AuthNavHost
import com.example.rescueapp.ui.navigation.RoleShell

/**
 * Gốc giao diện, chọn theo trạng thái phiên: đang đọc phiên → màn chờ; chưa đăng nhập → nhóm màn đăng nhập/đăng ký
 * (kèm lý do nếu vừa bị đẩy ra); đã đăng nhập → khung theo vai trò. Khoá theo userId + vai trò để đăng nhập tài khoản
 * khác thì dựng khung mới (không giữ tab của người trước).
 */
@Composable
fun RescueRoot(viewModel: AppViewModel = hiltViewModel()) {
    val state by viewModel.sessionState.collectAsStateWithLifecycle()
    when (val current = state) {
        SessionState.Loading -> LoadingState()
        is SessionState.LoggedOut -> AuthNavHost(logoutReason = current.reason)
        is SessionState.LoggedIn -> key(current.session.userId, current.session.role) {
            RoleShell(session = current.session, onLogout = viewModel::logout)
        }
    }
}
