package com.example.rescueapp.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueAppTheme
import com.example.rescueapp.ui.theme.RescueColors

/**
 * Khối "mặt đường" — điểm nhấn của mỗi màn (trang chủ, trạng thái yêu cầu, số liệu chính): nền nhựa đường, chữ trắng.
 * [showLane] vẽ vạch kẻ đường xiên bên phải (chỉ trang trí), dài hết khối hoặc [laneLength] nếu bên dưới có nút; màn gọi
 * tự chừa [Dimens.laneInset] cho chữ dài.
 */
@Composable
fun RoadPanel(
    modifier: Modifier = Modifier,
    showLane: Boolean = true,
    laneLength: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val road = RescueColors.road
    Surface(
        color = road.asphalt,
        contentColor = road.onAsphalt,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier
                .then(if (showLane) Modifier.drawBehind { drawLane(road.lane, laneLength) } else Modifier)
                .fillMaxWidth()
                .padding(Dimens.spaceXl - Dimens.spaceXs),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
            content = content,
        )
    }
}

private fun DrawScope.drawLane(color: Color, length: Dp) {
    val bottom = if (length.isSpecified) minOf(length.toPx(), size.height) else size.height
    val x = size.width - Dimens.laneInset.toPx()
    val lean = bottom * LANE_LEAN
    drawLine(
        color = color,
        start = Offset(x + lean / 2, 0f),
        end = Offset(x - lean / 2, bottom),
        strokeWidth = Dimens.laneWidth.toPx(),
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(Dimens.laneDash.toPx(), Dimens.laneGap.toPx()), Dimens.laneDash.toPx() / 2,
        ),
    )
}

/**
 * Tiến trình yêu cầu vẽ như vạch kẻ đường: Chờ tiếp nhận → Đã tiếp nhận → Đang xử lý → Hoàn tất. Yêu cầu đã huỷ / hết
 * hạn không vẽ. Chỉ là hình minh hoạ của nhãn trạng thái đứng cạnh nên không có mô tả riêng cho trình đọc màn hình.
 */
@Composable
fun RoadProgress(status: RequestStatus, modifier: Modifier = Modifier) {
    val reached = PROGRESS_STEPS.indexOf(status)
    if (reached < 0) return
    val road = RescueColors.road
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        PROGRESS_STEPS.forEachIndexed { index, _ ->
            val color by animateColorAsState(if (index <= reached) road.lane else road.laneOff, label = "roadProgress")
            Box(
                Modifier
                    .weight(1f)
                    .height(Dimens.progressDash)
                    .background(color, RoundedCornerShape(Dimens.progressRadius)),
            )
        }
    }
}

private val PROGRESS_STEPS =
    listOf(RequestStatus.PENDING, RequestStatus.ACCEPTED, RequestStatus.IN_PROGRESS, RequestStatus.COMPLETED)
private const val LANE_LEAN = 0.25f

@Preview
@Composable
private fun RoadPanelPreview() {
    RescueAppTheme {
        RoadPanel {
            StatusChip(RequestStatus.ACCEPTED)
            RoadProgress(RequestStatus.ACCEPTED)
        }
    }
}
