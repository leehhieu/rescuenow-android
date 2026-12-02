package com.example.rescueapp.core.ui

import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.Urgency

/** Nhãn trạng thái yêu cầu; màu theo nhóm: đang chờ / đang làm / hoàn tất / kết thúc không thành. */
@Composable
fun StatusChip(status: RequestStatus, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        RequestStatus.PENDING -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        RequestStatus.ACCEPTED, RequestStatus.IN_PROGRESS -> scheme.primaryContainer to scheme.onPrimaryContainer
        RequestStatus.COMPLETED -> scheme.secondaryContainer to scheme.onSecondaryContainer
        RequestStatus.CANCELLED, RequestStatus.EXPIRED -> scheme.surfaceVariant to scheme.onSurfaceVariant
    }
    LabelChip(stringResource(status.label), container, content, modifier)
}

/** Nhãn mức khẩn cấp; CRITICAL / HIGH dùng màu cảnh báo (BR-09 phần hiển thị). */
@Composable
fun UrgencyChip(urgency: Urgency, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (urgency) {
        Urgency.CRITICAL -> scheme.error to scheme.onError
        Urgency.HIGH -> scheme.errorContainer to scheme.onErrorContainer
        Urgency.MEDIUM -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        Urgency.LOW -> scheme.surfaceVariant to scheme.onSurfaceVariant
    }
    LabelChip(stringResource(urgency.label), container, content, modifier)
}

@Composable
private fun LabelChip(text: String, container: Color, content: Color, modifier: Modifier) {
    AssistChip(
        onClick = {},
        label = { Text(text) },
        colors = AssistChipDefaults.assistChipColors(containerColor = container, labelColor = content),
        border = null,
        modifier = modifier,
    )
}

/** Số tiền VND kiểu "64.000 đ". */
@Composable
fun MoneyText(amount: Long, modifier: Modifier = Modifier) {
    Text(Formatters.money(amount), modifier = modifier, style = MaterialTheme.typography.titleMedium)
}
