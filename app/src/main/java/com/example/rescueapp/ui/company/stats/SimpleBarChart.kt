package com.example.rescueapp.ui.company.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.rescueapp.ui.theme.Dimens

/** Một thanh: nhãn + giá trị; [color] bỏ trống thì dùng màu chính. */
data class Bar(val label: String, val value: Long, val color: Color = Color.Unspecified)

/**
 * Biểu đồ thanh ngang đơn giản tự vẽ bằng Compose (không thêm thư viện biểu đồ): nhãn · thanh tỉ lệ theo giá trị lớn
 * nhất · số. Mỗi dòng có mô tả cho trình đọc màn hình. Dùng ở thống kê công ty (P9) và admin (P10).
 */
@Composable
fun SimpleBarChart(bars: List<Bar>, modifier: Modifier = Modifier) {
    val max = bars.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        bars.forEach { bar ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { contentDescription = "${bar.label}: ${bar.value}" },
            ) {
                Text(bar.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(Dimens.barLabelWidth))
                Box(
                    Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(bar.value.toFloat() / max)
                            .height(Dimens.barHeight)
                            .clip(MaterialTheme.shapes.small)
                            .background(bar.color.takeOrElse { MaterialTheme.colorScheme.primary }),
                    )
                }
                Text(bar.value.toString(), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
