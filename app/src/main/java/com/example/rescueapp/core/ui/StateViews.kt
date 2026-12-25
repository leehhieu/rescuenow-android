package com.example.rescueapp.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.rescueapp.R
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueAppTheme

/** Đang tải — mọi màn tải dữ liệu dùng chung, không bao giờ để màn trống. */
@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    CenteredColumn(modifier.qaTag("state_loading")) {
        CircularProgressIndicator()
        Text(stringResource(R.string.state_loading), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Lỗi có nút Thử lại; [message] thường là thông báo tiếng Việt từ server hoặc lỗi mạng. */
@Composable
fun ErrorState(message: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    CenteredColumn(modifier.qaTag("state_error")) {
        IconBadge(Icons.Filled.Warning, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (onRetry != null) {
            PrimaryButton(onClick = onRetry, modifier = Modifier.qaTag("state_button_retry")) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

/** Không có dữ liệu / chức năng chưa làm. */
@Composable
fun EmptyState(title: String, modifier: Modifier = Modifier, detail: String? = null) {
    CenteredColumn(modifier.qaTag("state_empty")) {
        IconBadge(Icons.Filled.Info, MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (detail != null) {
            Text(
                detail, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Biểu tượng trong vòng tròn nền nhạt. */
@Composable
private fun IconBadge(icon: ImageVector, container: Color, content: Color) {
    Box(Modifier.size(Dimens.iconBadge).background(container, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(Dimens.spaceXxl))
    }
}

/**
 * Khung xám nhấp nháy (skeleton) cho danh sách đang tải lần đầu — người dùng thấy ngay bố cục sắp hiện thay vì
 * một vòng quay giữa màn trống. TalkBack vẫn đọc "Đang tải…".
 */
@Composable
fun ListSkeleton(modifier: Modifier = Modifier, count: Int = SKELETON_COUNT) {
    val loading = stringResource(R.string.state_loading)
    val brush = shimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimens.spaceL)
            .semantics { contentDescription = loading }
            .qaTag("state_loading"),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
    ) {
        repeat(count) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(Dimens.skeletonItemHeight)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(Dimens.spaceL),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
            ) {
                SkeletonLine(brush, SKELETON_WIDTHS[0])
                SkeletonLine(brush, SKELETON_WIDTHS[1])
                SkeletonLine(brush, SKELETON_WIDTHS[2])
            }
        }
    }
}

@Composable
private fun SkeletonLine(brush: Brush, widthFraction: Float) {
    Box(
        Modifier
            .fillMaxWidth(widthFraction)
            .height(Dimens.skeletonLineHeight)
            .clip(MaterialTheme.shapes.small)
            .background(brush),
    )
}

/** Dải sáng chạy ngang từ trái sang phải, lặp lại. */
@Composable
private fun shimmerBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surfaceContainerLow
    val transition = rememberInfiniteTransition(label = "shimmer")
    val offset by transition.animateFloat(
        initialValue = -SHIMMER_WIDTH, targetValue = SHIMMER_TRAVEL,
        animationSpec = infiniteRepeatable(tween(SHIMMER_MS, easing = LinearEasing)), label = "shimmerOffset",
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(offset, 0f),
        end = Offset(offset + SHIMMER_WIDTH, 0f),
    )
}

private const val SKELETON_COUNT = 4
private val SKELETON_WIDTHS = listOf(0.35f, 0.8f, 0.55f)
private const val SHIMMER_WIDTH = 400f
private const val SHIMMER_TRAVEL = 1400f
private const val SHIMMER_MS = 1200

@Composable
private fun CenteredColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimens.spaceXl),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceM, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Preview(showBackground = true)
@Composable
private fun StateViewsPreview() {
    RescueAppTheme { ErrorState(message = stringResource(R.string.error_network), onRetry = {}) }
}
