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
 * Bảng màu trạng thái — tách khỏi color scheme vì các vai trò M3 (primary / secondary container) đều cùng
 * tông cam nhạt nên các trạng thái trông như nhau. Mỗi trạng thái nghiệp vụ ánh xạ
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
    waiting = StatusTone(Color(0xFFFFE2A8), Color(0xFF4A2F00), Color(0xFFB36B00)),
    info = StatusTone(Color(0xFFD5E4FF), Color(0xFF0B2F66), Color(0xFF2F6BC4)),
    working = StatusTone(Color(0xFFE6DDFF), Color(0xFF33186B), Color(0xFF7352C7)),
    success = StatusTone(Color(0xFFC5EED0), Color(0xFF0A3D1E), Color(0xFF23824A)),
    neutral = StatusTone(Color(0xFFDFE3E7), Color(0xFF38424B), Color(0xFF5F6B75)),
    danger = StatusTone(Color(0xFFFFDAD6), Color(0xFF7A0A0A), Color(0xFFC62828)),
)

internal val DarkStatusPalette = StatusPalette(
    waiting = StatusTone(Color(0xFF5A3D00), Color(0xFFFFE2A8), Color(0xFFFFC05A)),
    info = StatusTone(Color(0xFF173F7A), Color(0xFFD5E4FF), Color(0xFF9CC2FF)),
    working = StatusTone(Color(0xFF48307F), Color(0xFFE6DDFF), Color(0xFFC5B1FF)),
    success = StatusTone(Color(0xFF0F4D2A), Color(0xFFC5EED0), Color(0xFF7FD39A)),
    neutral = StatusTone(Color(0xFF39434D), Color(0xFFDFE3E7), Color(0xFFA5B0B9)),
    danger = StatusTone(Color(0xFF6E1512), Color(0xFFFFDAD6), Color(0xFFFF9A90)),
)

/**
 * Màu của khối "mặt đường" ([com.example.rescueapp.core.ui.RoadPanel]) — khối tối nổi bật nhất mỗi màn: nền nhựa
 * đường [asphalt], chữ [onAsphalt] / [onAsphaltMuted], vạch kẻ đường [lane] và vạch chưa đi tới [laneOff].
 */
@Immutable
data class RoadPalette(
    val asphalt: Color,
    val onAsphalt: Color,
    val onAsphaltMuted: Color,
    val lane: Color,
    val laneOff: Color,
)

internal val LightRoadPalette = RoadPalette(
    asphalt = Color(0xFF232B33), onAsphalt = Color(0xFFFFFFFF), onAsphaltMuted = Color(0xFFBFC8D0),
    lane = Color(0xFFFFC542), laneOff = Color(0xFF47525D),
)

internal val DarkRoadPalette = LightRoadPalette.copy(asphalt = Color(0xFF2A343E), laneOff = Color(0xFF4F5B67))

val LocalStatusPalette = staticCompositionLocalOf { LightStatusPalette }
val LocalRoadPalette = staticCompositionLocalOf { LightRoadPalette }

/** Lối vào các màu riêng của RescueNow ngoài `MaterialTheme.colorScheme`. */
object RescueColors {
    val status: StatusPalette
        @Composable @ReadOnlyComposable get() = LocalStatusPalette.current
    val road: RoadPalette
        @Composable @ReadOnlyComposable get() = LocalRoadPalette.current
}
