package com.example.rescueapp.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.network.dto.company.RescueVehicleStatus
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueAppTheme
import com.example.rescueapp.ui.theme.RescueColors
import com.example.rescueapp.ui.theme.StatusTone

/** Biểu tượng của từng trạng thái: không chỉ dựa vào màu để phân biệt (người mù màu, màn hình đen trắng). */
@Composable
fun RequestStatus.icon(): Painter = when (this) {
    RequestStatus.PENDING -> painterResource(R.drawable.ic_schedule)
    RequestStatus.ACCEPTED -> rememberVectorPainter(Icons.Filled.Check)
    RequestStatus.IN_PROGRESS -> rememberVectorPainter(Icons.Filled.Build)
    RequestStatus.COMPLETED -> rememberVectorPainter(Icons.Filled.CheckCircle)
    RequestStatus.CANCELLED -> rememberVectorPainter(Icons.Filled.Close)
    RequestStatus.EXPIRED -> rememberVectorPainter(Icons.Filled.DateRange)
}

/**
 * Tông màu theo vòng đời yêu cầu: chờ nhận = hổ phách, đã nhận = xanh dương, đang xử lý = tím, hoàn tất = xanh lá,
 * đã huỷ = xám, hết hạn = đỏ nhạt.
 */
@Composable
fun RequestStatus.tone(): StatusTone {
    val palette = RescueColors.status
    return when (this) {
        RequestStatus.PENDING -> palette.waiting
        RequestStatus.ACCEPTED -> palette.info
        RequestStatus.IN_PROGRESS -> palette.working
        RequestStatus.COMPLETED -> palette.success
        RequestStatus.CANCELLED -> palette.neutral
        RequestStatus.EXPIRED -> palette.danger
    }
}

/** Nhãn trạng thái yêu cầu; đổi trạng thái (polling) thì màu chuyển dần và nội dung hiện mờ dần. */
@Composable
fun StatusChip(status: RequestStatus, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = status,
        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
        label = "statusChip",
        modifier = modifier,
    ) { target ->
        ToneChip(stringResource(target.label), target.tone(), icon = target.icon())
    }
}

/** Nhãn mức khẩn cấp; CRITICAL / HIGH dùng màu cảnh báo (BR-09 phần hiển thị). */
@Composable
fun UrgencyChip(urgency: Urgency, modifier: Modifier = Modifier) {
    val palette = RescueColors.status
    val scheme = MaterialTheme.colorScheme
    val tone = when (urgency) {
        Urgency.CRITICAL -> StatusTone(scheme.error, scheme.onError, scheme.error)
        Urgency.HIGH -> palette.danger
        Urgency.MEDIUM -> palette.waiting
        Urgency.LOW -> palette.neutral
    }
    val icon = if (urgency == Urgency.CRITICAL || urgency == Urgency.HIGH) rememberVectorPainter(Icons.Filled.Warning)
    else null
    ToneChip(stringResource(urgency.label), tone, modifier, icon)
}

@Composable
fun CompanyStatusChip(status: CompanyStatus, modifier: Modifier = Modifier) {
    val palette = RescueColors.status
    val (tone, icon) = when (status) {
        CompanyStatus.PENDING -> palette.waiting to painterResource(R.drawable.ic_schedule)
        CompanyStatus.APPROVED -> palette.success to rememberVectorPainter(Icons.Filled.CheckCircle)
        CompanyStatus.SUSPENDED -> palette.danger to rememberVectorPainter(Icons.Filled.Lock)
        CompanyStatus.REJECTED -> palette.neutral to rememberVectorPainter(Icons.Filled.Close)
    }
    ToneChip(stringResource(status.label), tone, modifier, icon)
}

@Composable
fun AccountStatusChip(status: AccountStatus, modifier: Modifier = Modifier) {
    val palette = RescueColors.status
    val (tone, icon) = when (status) {
        AccountStatus.ACTIVE -> palette.success to rememberVectorPainter(Icons.Filled.CheckCircle)
        AccountStatus.LOCKED -> palette.danger to rememberVectorPainter(Icons.Filled.Lock)
    }
    ToneChip(stringResource(status.label), tone, modifier, icon)
}

/** Trạng thái xe cứu hộ: sẵn sàng = xanh lá, đang đi cứu hộ = tím, bảo trì = hổ phách. */
@Composable
fun VehicleStatusChip(status: RescueVehicleStatus, modifier: Modifier = Modifier) {
    val palette = RescueColors.status
    val (tone, icon, label) = when (status) {
        RescueVehicleStatus.AVAILABLE ->
            Triple(palette.success, rememberVectorPainter(Icons.Filled.CheckCircle), R.string.vehicle_status_available)
        RescueVehicleStatus.BUSY ->
            Triple(palette.working, rememberVectorPainter(Icons.Filled.Build), R.string.vehicle_status_busy)
        RescueVehicleStatus.MAINTENANCE ->
            Triple(palette.waiting, rememberVectorPainter(Icons.Filled.Settings), R.string.vehicle_status_maintenance)
    }
    ToneChip(stringResource(label), tone, modifier, icon)
}

/**
 * Nhãn chỉ để đọc (không bấm được — trước đây dùng `AssistChip` nên TalkBack đọc nhầm là nút). Màu chuyển dần khi
 * tông đổi.
 */
@Composable
fun ToneChip(text: String, tone: StatusTone, modifier: Modifier = Modifier, icon: Painter? = null) {
    val container by animateColorAsState(tone.container, label = "chipContainer")
    val content by animateColorAsState(tone.content, label = "chipContent")
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.chipPaddingHorizontal, vertical = Dimens.chipPaddingVertical),
            horizontalArrangement = Arrangement.spacedBy(Dimens.chipPaddingVertical),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(Dimens.chipIcon))
            Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

/** Số tiền VND kiểu "64.000 đ". */
@Composable
fun MoneyText(amount: Long, modifier: Modifier = Modifier) {
    Text(Formatters.money(amount), modifier = modifier, style = MaterialTheme.typography.titleMedium)
}

@Preview(showBackground = true)
@Composable
private fun StatusChipsPreview() {
    RescueAppTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            RequestStatus.entries.forEach { StatusChip(it) }
        }
    }
}
