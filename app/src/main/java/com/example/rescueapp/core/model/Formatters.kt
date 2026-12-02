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
    private val clockFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /** 64000 → "64.000 đ". */
    fun money(amount: Long): String = NumberFormat.getIntegerInstance(vietnamese).format(amount) + " đ"

    /** Chuỗi ISO-8601 UTC của server → "HH:mm dd/MM" giờ máy; chuỗi hỏng thì trả nguyên văn. */
    fun time(isoInstant: String, zone: ZoneId = ZoneId.systemDefault()): String =
        runCatching { timeFormatter.format(Instant.parse(isoInstant).atZone(zone)) }.getOrDefault(isoInstant)

    /** Chỉ giờ phút "HH:mm" theo giờ máy (vd giờ dự kiến đến); chuỗi hỏng thì trả nguyên văn. */
    fun clock(isoInstant: String, zone: ZoneId = ZoneId.systemDefault()): String =
        runCatching { clockFormatter.format(Instant.parse(isoInstant).atZone(zone)) }.getOrDefault(isoInstant)

    /** 3.7 → "3,7 km". */
    fun km(distance: Double): String = String.format(vietnamese, "%.1f km", distance)

    /** 4.6 → "4,6". */
    fun rating(value: Double): String = String.format(vietnamese, "%.1f", value)

    /** Khoảng thời gian đã qua tính bằng phút (âm → 0); chuỗi hỏng → null. Màn hình đổi sang "x phút trước". */
    fun minutesSince(isoInstant: String, now: Instant = Instant.now()): Long? =
        runCatching { java.time.Duration.between(Instant.parse(isoInstant), now).toMinutes().coerceAtLeast(0) }
            .getOrNull()
}
