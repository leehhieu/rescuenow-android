package com.example.rescueapp.data.repository

import com.example.rescueapp.core.network.dto.CompanyRegistrationRequest
import com.example.rescueapp.core.network.dto.RegisterUserRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.session.Session

/** Đăng nhập / đăng ký / phiên (UC-01, UC-02). ViewModel chỉ biết interface này — test dùng bản giả. */
interface AuthRepository {

    suspend fun login(phone: String, password: String): AppResult<Session>

    /** Đăng ký USER rồi đăng nhập luôn. */
    suspend fun registerUser(request: RegisterUserRequest): AppResult<Session>

    /** Đăng ký công ty (tạo tài khoản COMPANY + hồ sơ chờ duyệt) rồi đăng nhập luôn. */
    suspend fun registerCompany(request: CompanyRegistrationRequest): AppResult<Session>

    /** Đọc phiên đã lưu; có thì gọi `/api/me` làm mới vai trò, trạng thái công ty (401 → tự đăng xuất). */
    suspend fun restoreSession()

    /** Gọi lại `/api/me` để cập nhật vai trò / trạng thái công ty trong phiên (vd sau khi admin duyệt công ty). */
    suspend fun refreshCurrentUser(): AppResult<Session>

    suspend fun logout()
}
