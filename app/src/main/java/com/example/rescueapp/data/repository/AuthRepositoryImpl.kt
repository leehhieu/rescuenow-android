package com.example.rescueapp.data.repository

import com.example.rescueapp.core.network.api.AuthApi
import com.example.rescueapp.core.network.api.CommonApi
import com.example.rescueapp.core.network.dto.CompanyRegistrationRequest
import com.example.rescueapp.core.network.dto.LoginRequest
import com.example.rescueapp.core.network.dto.RegisterUserRequest
import com.example.rescueapp.core.network.dto.UserDto
import com.example.rescueapp.core.result.ApiCaller
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.session.Session
import com.example.rescueapp.core.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val commonApi: CommonApi,
    private val apiCaller: ApiCaller,
    private val sessionManager: SessionManager,
) : AuthRepository {

    override suspend fun login(phone: String, password: String): AppResult<Session> =
        when (val result = apiCaller.call { authApi.login(LoginRequest(phone, password)) }) {
            is AppResult.Success -> {
                val session = result.data.user.toSession(result.data.token)
                sessionManager.save(session)
                AppResult.Success(session)
            }
            is AppResult.Failure -> result
        }

    override suspend fun registerUser(request: RegisterUserRequest): AppResult<Session> =
        when (val result = apiCaller.call { authApi.register(request) }) {
            is AppResult.Success -> login(request.phone, request.password)
            is AppResult.Failure -> result
        }

    override suspend fun registerCompany(request: CompanyRegistrationRequest): AppResult<Session> =
        when (val result = apiCaller.call { authApi.registerCompany(request) }) {
            is AppResult.Success -> login(request.account.phone, request.account.password)
            is AppResult.Failure -> result
        }

    /**
     * Mất mạng lúc mở app vẫn vào được bằng phiên đã lưu (màn sau sẽ báo lỗi khi gọi API); chỉ khi server trả
     * 401 / tài khoản bị khoá thì [ApiCaller] mới đăng xuất.
     */
    override suspend fun restoreSession() {
        val saved = sessionManager.restore() ?: return
        val result = apiCaller.call { commonApi.me() }
        if (result is AppResult.Success && sessionManager.currentToken() == saved.token) {
            sessionManager.save(result.data.toSession(saved.token))
        }
    }

    override suspend fun refreshCurrentUser(): AppResult<Session> {
        val token = sessionManager.currentToken() ?: return AppResult.Failure(AppError.unknown)
        return when (val result = apiCaller.call { commonApi.me() }) {
            is AppResult.Success -> {
                val session = result.data.toSession(token)
                if (sessionManager.currentToken() == token) sessionManager.save(session)
                AppResult.Success(session)
            }
            is AppResult.Failure -> result
        }
    }

    override suspend fun logout() = sessionManager.logout()

    private fun UserDto.toSession(token: String) = Session(
        token = token,
        userId = id,
        role = role,
        fullName = fullName,
        phone = phone,
        companyStatus = companyStatus,
        companyStatusNote = companyStatusNote,
    )
}
