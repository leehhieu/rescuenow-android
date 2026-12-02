package com.example.rescueapp.core.result

import com.example.rescueapp.R

/**
 * Lỗi đã chuẩn hoá cho tầng giao diện. [code] trùng mã lỗi của server (Plan/02-api.md mục 2) hoặc một mã nội bộ của
 * app ([NETWORK], [UNKNOWN]); [fieldErrors] = `details` của server — khoá là tên trường (vd `phone`,
 * `company.licenseNo`) để hiện đúng dưới ô nhập.
 */
data class AppError(
    val code: String,
    val message: UiText,
    val fieldErrors: Map<String, String> = emptyMap(),
) {
    companion object {
        const val NETWORK = "NETWORK"
        const val UNKNOWN = "UNKNOWN"
        const val UNAUTHORIZED = "UNAUTHORIZED"
        const val ACCOUNT_LOCKED = "ACCOUNT_LOCKED"
        const val BAD_CREDENTIALS = "BAD_CREDENTIALS"
        const val VALIDATION_ERROR = "VALIDATION_ERROR"

        val network = AppError(NETWORK, UiText.Res(R.string.error_network))
        val unknown = AppError(UNKNOWN, UiText.Res(R.string.error_unknown))
    }
}

/** Kết quả một thao tác có thể lỗi — tầng repository trả về, ViewModel `when` trên nó. */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Failure -> this
}
