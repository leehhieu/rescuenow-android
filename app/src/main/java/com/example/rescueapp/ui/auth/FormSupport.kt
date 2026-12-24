package com.example.rescueapp.ui.auth

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.UiText

/**
 * Trạng thái chung của một form: giá trị các ô (lưu trong [SavedStateHandle] nên giữ qua xoay màn hình và process
 * death), lỗi từng ô, lỗi chung, đang gửi. Khoá ô trùng tên trường của server (vd `phone`, `company.licenseNo`) để lỗi
 * `details` trả về hiện đúng dưới ô tương ứng.
 */
data class FormUiState(
    val values: Map<String, String> = emptyMap(),
    val errors: Map<String, UiText> = emptyMap(),
    val generalError: UiText? = null,
    val isSubmitting: Boolean = false,
) {
    fun value(key: String): String = values[key].orEmpty()
    fun error(key: String): UiText? = errors[key]
}

internal const val FORM_KEY = "form"

/** Đọc các ô đã lưu trong [SavedStateHandle] (HashMap là kiểu Bundle hỗ trợ). */
internal fun SavedStateHandle.formValues(): Map<String, String> =
    get<HashMap<String, String>>(FORM_KEY) ?: hashMapOf()

internal fun SavedStateHandle.putFormValue(key: String, value: String) {
    val updated = HashMap(formValues())
    updated[key] = value
    set(FORM_KEY, updated)
}

/**
 * Lỗi từ server → lỗi từng ô (theo `details`, qua [fieldAlias] nếu tên trường server khác khoá ô) + lỗi chung. Lỗi
 * 409 `DUPLICATE` (vd "Số điện thoại đã được đăng ký") hiện **cả hai chỗ**: dưới ô bị trùng và ở lỗi chung cạnh nút gửi,
 * vì form dài nên ô đó có thể đang khuất (QA-06).
 */
internal fun AppError.toFormErrors(
    knownFields: Set<String>,
    fieldAlias: Map<String, String> = emptyMap(),
): Pair<Map<String, UiText>, UiText?> {
    val fieldErrors = fieldErrors.entries
        .mapNotNull { (field, text) ->
            val key = fieldAlias[field] ?: field
            if (key in knownFields) key to UiText.Plain(text) else null
        }
        .toMap()
    val general = if (fieldErrors.isEmpty() || code != AppError.VALIDATION_ERROR) message else null
    return fieldErrors to general
}
