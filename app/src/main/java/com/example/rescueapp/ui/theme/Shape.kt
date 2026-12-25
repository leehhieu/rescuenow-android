package com.example.rescueapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Góc bo theo cấp: nhãn 10 · ô nhập 12 · nút 14 · thẻ 18 · khối "mặt đường", sheet, hộp thoại 26. Material 3 lấy
 * `extraSmall` cho ô nhập / menu, `small` cho chip, `medium` cho thẻ, `large` cho FAB, `extraLarge` cho hộp thoại.
 */
internal val RescueShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

/** Góc nút bấm: Material 3 không lấy từ `Shapes` nên phải truyền riêng (xem `core/ui/Buttons.kt`). */
val ButtonShape = RoundedCornerShape(14.dp)
