package com.example.rescueapp.core.network

import com.example.rescueapp.core.session.SessionManager
import javax.inject.Inject
import okhttp3.Interceptor
import okhttp3.Response

/** Gắn `Authorization: Bearer <JWT>` khi đang có phiên đăng nhập (token đọc từ bộ nhớ, không chặn luồng chờ đĩa). */
class AuthInterceptor @Inject constructor(
    private val sessionManager: SessionManager,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = sessionManager.currentToken()
        val request = if (token == null) {
            chain.request()
        } else {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        }
        return chain.proceed(request)
    }
}
