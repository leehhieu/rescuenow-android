package com.example.rescueapp.core.result

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorBodyParserTest {

    private val parser = ErrorBodyParser(Json { ignoreUnknownKeys = true })

    @Test
    fun standardErrorBody_isParsedWithAllFields() {
        val error = parser.parse(
            """{"code":"VALIDATION_ERROR","message":"Dữ liệu không hợp lệ",
               "details":{"phone":"Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0"}}""",
        )

        assertEquals("VALIDATION_ERROR", error.code)
        assertEquals(UiText.Plain("Dữ liệu không hợp lệ"), error.message)
        assertEquals("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0", error.fieldErrors["phone"])
    }

    @Test
    fun nullDetails_giveEmptyFieldErrors() {
        val error = parser.parse("""{"code":"BAD_CREDENTIALS","message":"Sai","details":null}""")

        assertEquals("BAD_CREDENTIALS", error.code)
        assertEquals(emptyMap<String, String>(), error.fieldErrors)
    }

    @Test
    fun emptyBody_htmlBody_orWrongShape_giveGenericError() {
        assertEquals(AppError.unknown, parser.parse(null))
        assertEquals(AppError.unknown, parser.parse(""))
        assertEquals(AppError.unknown, parser.parse("<html><body>502 Bad Gateway</body></html>"))
        assertEquals(AppError.unknown, parser.parse("""{"error":"x"}"""))
    }
}
