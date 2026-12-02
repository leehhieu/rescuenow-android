package com.example.rescueapp.core.model

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Định dạng hiển thị dùng chung: tiền VND kiểu Việt Nam, thời gian theo múi giờ của máy. */
object Formatters {

    private val vietnamese: Locale = Locale.forLanguageTag("vi-VN")
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm dd/MM")

    /** 64000 → "64.000 đ". */
    fun money(amount: Long): String = NumberFormat.getIntegerInstance(vietnamese).format(amount) + " đ"

    /** Chuỗi ISO-8601 UTC của server → "HH:mm dd/MM" giờ máy; chuỗi hỏng thì trả nguyên văn. */
    fun time(isoInstant: String, zone: ZoneId = ZoneId.systemDefault()): String =
        runCatching { timeFormatter.format(Instant.parse(isoInstant).atZone(zone)) }.getOrDefault(isoInstant)
}
