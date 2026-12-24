package com.example.rescueapp.core.session

import com.example.rescueapp.core.result.UiText
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Nguồn sự thật duy nhất về phiên đăng nhập. Toàn app quan sát [state]: `LoggedOut` → màn đăng nhập (kèm lý do nếu
 * bị đẩy ra), `LoggedIn` → khung màn hình theo vai trò. Token giữ thêm trong bộ nhớ để [currentToken] trả ngay cho
 * interceptor mà không phải đọc đĩa.
 */
@Singleton
class SessionManager @Inject constructor(
    private val storage: SessionStorage,
    private val selectedLocationStore: SelectedLocationStore,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    @Volatile
    private var token: String? = null

    fun currentToken(): String? = token

    fun currentSession(): Session? = (state.value as? SessionState.LoggedIn)?.session

    /** Đọc phiên đã lưu lúc mở app. */
    suspend fun restore(): Session? = mutex.withLock {
        val saved = storage.read()
        token = saved?.token
        _state.value = if (saved == null) SessionState.LoggedOut() else SessionState.LoggedIn(saved)
        saved
    }

    suspend fun save(session: Session) = mutex.withLock {
        storage.write(session)
        token = session.token
        _state.value = SessionState.LoggedIn(session)
    }

    /** Người dùng tự đăng xuất. */
    suspend fun logout() = clear(reason = null)

    /**
     * Bị buộc đăng xuất (token hết hạn / không hợp lệ, tài khoản bị khoá). Chỉ tác dụng khi đang có phiên — lỗi
     * `ACCOUNT_LOCKED` lúc đăng nhập không phát sinh sự kiện thừa.
     */
    suspend fun forceLogout(reason: UiText) {
        if (token != null || state.value is SessionState.LoggedIn) {
            clear(reason)
        }
    }

    private suspend fun clear(reason: UiText?) = mutex.withLock {
        storage.clear()
        selectedLocationStore.clear()
        token = null
        _state.value = SessionState.LoggedOut(reason)
    }
}
