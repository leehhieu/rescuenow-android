package com.example.rescueapp.core.session

import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.result.UiText

/** Phiên đăng nhập lưu trên máy (DataStore): đủ để mở thẳng màn theo vai trò khi khởi động lại app. */
data class Session(
    val token: String,
    val userId: Long,
    val role: Role,
    val fullName: String,
    val phone: String,
    val companyStatus: CompanyStatus? = null,
    val companyStatusNote: String? = null,
)

/** Trạng thái phiên mà toàn app quan sát để quyết định hiện màn nào. */
sealed interface SessionState {
    /** Đang đọc phiên từ đĩa lúc khởi động. */
    data object Loading : SessionState

    /** Chưa đăng nhập; [reason] khác null khi bị đẩy ra (token hết hạn, tài khoản bị khoá…). */
    data class LoggedOut(val reason: UiText? = null) : SessionState

    data class LoggedIn(val session: Session) : SessionState
}
