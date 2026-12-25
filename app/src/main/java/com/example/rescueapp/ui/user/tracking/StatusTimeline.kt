package com.example.rescueapp.ui.user.tracking

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.network.dto.request.TimelineEntryDto
import com.example.rescueapp.core.ui.tone
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/**
 * Dòng thời gian trạng thái: chấm màu theo trạng thái · giờ · trạng thái · ai thực hiện · ghi chú (lý do huỷ, ghi chú
 * hoàn tất…). Mục cuối là trạng thái hiện tại; nếu yêu cầu còn mở thì chấm của nó nhấp nháy.
 * [viewerRole] = vai trò người đang xem ("USER" / "COMPANY"): mục của chính họ hiện là "Bạn".
 */
@Composable
fun StatusTimeline(entries: List<TimelineEntryDto>, modifier: Modifier = Modifier, viewerRole: String = "USER") {
    Column(modifier.qaTag("tracking_list_timeline")) {
        entries.forEachIndexed { index, entry ->
            val isLast = index == entries.lastIndex
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spaceM),
            ) {
                TimelineRail(
                    color = entry.toStatus.tone().accent,
                    pulsing = isLast && entry.toStatus in OPEN_STATUSES,
                    showLine = !isLast,
                )
                Text(Formatters.time(entry.at), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.padding(bottom = if (isLast) Dimens.spaceXs else Dimens.spaceL)) {
                    Text(stringResource(entry.toStatus.label), style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isLast) FontWeight.SemiBold else null)
                    Text(stringResource(actorLabel(entry.actorRole, viewerRole)), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    entry.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

/** Cột trái: chấm tròn màu trạng thái + đường nối xuống mục sau. */
@Composable
private fun TimelineRail(color: Color, pulsing: Boolean, showLine: Boolean) {
    val alpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "timelinePulse")
        transition.animateFloat(
            initialValue = 1f, targetValue = PULSE_MIN_ALPHA,
            animationSpec = infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse), label = "pulseAlpha",
        ).value
    } else 1f
    val line = MaterialTheme.colorScheme.outline
    Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .padding(top = Dimens.spaceXs)
                .size(Dimens.timelineDot)
                .graphicsLayer { this.alpha = alpha }
                .background(color, CircleShape),
        )
        if (showLine) {
            Box(
                Modifier
                    .weight(1f)
                    .width(Dimens.timelineLine)
                    .drawBehind {
                        // Nét đứt như vạch kẻ đường
                        drawLine(
                            line, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), size.width,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(Dimens.timelineDash.toPx(), Dimens.timelineGap.toPx()),
                            ),
                        )
                    },
            )
        }
    }
}

private val OPEN_STATUSES = setOf(RequestStatus.PENDING, RequestStatus.ACCEPTED, RequestStatus.IN_PROGRESS)
private const val PULSE_MS = 800
private const val PULSE_MIN_ALPHA = 0.3f

private fun actorLabel(role: String, viewerRole: String): Int = when (role) {
    viewerRole -> R.string.actor_user
    "USER" -> R.string.actor_customer
    "COMPANY" -> R.string.actor_company
    "ADMIN" -> R.string.actor_admin
    else -> R.string.actor_system
}
