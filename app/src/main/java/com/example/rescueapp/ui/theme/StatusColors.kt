package com.example.rescueapp.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Một tông màu ngữ nghĩa cho nhãn trạng thái: [container] làm nền chip, [content] chữ/icon trên nền đó (tương phản
 * ≥ 4,5:1), [accent] màu đậm cho chấm dòng thời gian, viền, icon đứng riêng.
 */
@Immutable
data class StatusTone(val container: Color, val content: Color, val accent: Color)

/**
 * Bảng màu trạng thái — tách khỏi color scheme cam của thương hiệu vì các vai trò M3 (primary / secondary /
 * tertiary container) đều cùng tông cam nhạt nên các trạng thái trông như nhau. Mỗi trạng thái nghiệp vụ ánh xạ
 * về một tông ở `core/ui/Chips.kt`; Composable lấy qua [RescueColors.status], không dùng trực tiếp các hằng bên dưới.
 */
@Immutable
data class StatusPalette(
    /** Đang chờ (yêu cầu chờ nhận, công ty chờ duyệt, xe bảo trì). */
    val waiting: StatusTone,
    /** Đã được nhận / đang trên đường. */
    val info: StatusTone,
    /** Đang xử lý tại hiện trường / xe đang bận. */
    val working: StatusTone,
    /** Hoàn tất / hoạt động bình thường / xe sẵn sàng. */
    val success: StatusTone,
    /** Kết thúc không thành (huỷ, từ chối) — trung tính. */
    val neutral: StatusTone,
    /** Bị khoá / tạm khoá / hết hạn / ẩn. */
    val danger: StatusTone,
)

internal val LightStatusPalette = StatusPalette(
    waiting = StatusTone(Color(0xFFFFDEA8), Color(0xFF2A1800), Color(0xFF8B5000)),
    info = StatusTone(Color(0xFFD6E3FF), Color(0xFF001B3E), Color(0xFF2F5DA8)),
    working = StatusTone(Color(0xFFE9DDFF), Color(0xFF22005D), Color(0xFF6750A4)),
    success = StatusTone(Color(0xFFB7F1C1), Color(0xFF00210E), Color(0xFF1E6C3A)),
    neutral = StatusTone(Color(0xFFE8E1DE), Color(0xFF3A3431), Color(0xFF6F6763)),
    danger = StatusTone(Color(0xFFFFDAD6), Color(0xFF410002), Color(0xFFBA1A1A)),
)

internal val DarkStatusPalette = StatusPalette(
    waiting = StatusTone(Color(0xFF693C00), Color(0xFFFFDEA8), Color(0xFFFFB95C)),
    info = StatusTone(Color(0xFF0F448E), Color(0xFFD6E3FF), Color(0xFFAAC7FF)),
    working = StatusTone(Color(0xFF4F378B), Color(0xFFE9DDFF), Color(0xFFCFBCFF)),
    success = StatusTone(Color(0xFF005228), Color(0xFFB7F1C1), Color(0xFF8BD89B)),
    neutral = StatusTone(Color(0xFF4B4542), Color(0xFFE8E1DE), Color(0xFFB2AAA6)),
    danger = StatusTone(Color(0xFF93000A), Color(0xFFFFDAD6), Color(0xFFFFB4AB)),
)

val LocalStatusPalette = staticCompositionLocalOf { LightStatusPalette }

/** Lối vào các màu riêng của RescueNow ngoài `MaterialTheme.colorScheme`. */
object RescueColors {
    val status: StatusPalette
        @Composable @ReadOnlyComposable get() = LocalStatusPalette.current
}
