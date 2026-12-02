package com.example.rescueapp.core.result

import com.example.rescueapp.core.session.SessionManager
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

/**
 * Bọc mọi lời gọi Retrofit: thành công → [AppResult.Success]; HTTP lỗi → đọc `{code, message, details}`; mất mạng /
 * máy chủ chưa chạy → [AppError.network]. Gặp `UNAUTHORIZED` (token hết hạn / sai) hoặc `ACCOUNT_LOCKED` ở bất kỳ
 * API nào → đăng xuất kèm lý do (NFR-02). Lỗi đăng nhập sai mật khẩu là `BAD_CREDENTIALS`, không kích hoạt đăng xuất.
 */
@Singleton
class ApiCaller @Inject constructor(
    private val parser: ErrorBodyParser,
    private val sessionManager: SessionManager,
) {

    suspend fun <T> call(block: suspend () -> T): AppResult<T> {
        val result = try {
            AppResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            AppResult.Failure(parser.parse(e.response()?.errorBody()?.string()))
        } catch (e: IOException) {
            AppResult.Failure(AppError.network)
        } catch (e: Exception) {
            AppResult.Failure(AppError.unknown)
        }
        if (result is AppResult.Failure && result.error.code in SESSION_ENDING) {
            sessionManager.forceLogout(result.error.message)
        }
        return result
    }

    /**
     * Cho endpoint có thể trả `204 No Content` (vd `GET /api/requests/me/active`): khai báo Retrofit trả `Response<T>`,
     * 2xx → thân (null khi 204), lỗi → xử lý như [call].
     */
    suspend fun <T : Any> callNullable(block: suspend () -> Response<T>): AppResult<T?> = call {
        val response = block()
        if (!response.isSuccessful) throw HttpException(response)
        response.body()
    }

    private companion object {
        val SESSION_ENDING = setOf(AppError.UNAUTHORIZED, AppError.ACCOUNT_LOCKED)
    }
}
