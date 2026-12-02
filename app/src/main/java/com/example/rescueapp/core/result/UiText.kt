package com.example.rescueapp.core.result

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Văn bản hiển thị cho người dùng: hoặc lấy từ `strings.xml` (lỗi do app tự kiểm), hoặc nguyên văn từ server (thông
 * báo lỗi tiếng Việt trong `{code, message, details}`). ViewModel không cần `Context` để tạo chuỗi.
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int) : UiText
    data class Plain(val text: String) : UiText

    @Composable
    fun asString(): String = when (this) {
        is Res -> stringResource(id)
        is Plain -> text
    }

    fun asString(context: Context): String = when (this) {
        is Res -> context.getString(id)
        is Plain -> text
    }
}
