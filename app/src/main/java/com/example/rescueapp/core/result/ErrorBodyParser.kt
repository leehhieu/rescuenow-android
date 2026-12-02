package com.example.rescueapp.core.result

import com.example.rescueapp.core.network.dto.ErrorBody
import kotlinx.serialization.json.Json

/**
 * Đọc thân lỗi `{code, message, details}` của server thành [AppError]. Thân rỗng, HTML (vd trang lỗi của proxy) hay
 * JSON sai dạng → lỗi chung, không bao giờ ném ra ngoài.
 */
class ErrorBodyParser(private val json: Json) {

    fun parse(body: String?): AppError {
        if (body.isNullOrBlank()) return AppError.unknown
        val parsed = runCatching { json.decodeFromString(ErrorBody.serializer(), body) }.getOrNull()
        if (parsed == null || parsed.code.isBlank() || parsed.message.isBlank()) return AppError.unknown
        return AppError(parsed.code, UiText.Plain(parsed.message), parsed.details.orEmpty())
    }
}
