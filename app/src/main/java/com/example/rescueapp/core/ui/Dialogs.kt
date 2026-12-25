package com.example.rescueapp.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.core.net.toUri
import com.example.rescueapp.R
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.theme.Dimens

/**
 * Hộp thoại xác nhận (đăng xuất, duyệt công ty, khoá tài khoản…). Dialog là cửa sổ riêng nên tự gắn [qaTagRoot].
 * [isSubmitting] = đang chờ server: nút xác nhận hiện vòng quay, hai nút bị khoá và không đóng được hộp thoại (tránh
 * bấm trùng / tưởng app bị đơ).
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    tag: String,
    isSubmitting: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isSubmitting, modifier = Modifier.qaTag("${tag}_button_confirm")) {
                ProgressLabel(confirmLabel, isSubmitting, tag = "${tag}_progress")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting, modifier = Modifier.qaTag("${tag}_button_cancel")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        modifier = Modifier.qaTagRoot().qaTag(tag),
    )
}

/** Chữ của nút hành động; khi [isLoading] thì có vòng quay nhỏ đứng trước (chữ vẫn giữ để nút không đổi cỡ). */
@Composable
fun ProgressLabel(text: String, isLoading: Boolean, tag: String = "button_progress") {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        AnimatedVisibility(isLoading) {
            CircularProgressIndicator(
                strokeWidth = Dimens.progressStroke,
                modifier = Modifier.size(Dimens.progressSize).qaTag(tag),
            )
        }
        Text(text)
    }
}

/** Mở trình gọi điện có sẵn số (`ACTION_DIAL`) — không cần quyền CALL_PHONE, người dùng tự bấm gọi. */
@Composable
fun CallButton(phone: String, tag: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SecondaryButton(
        onClick = { context.dial(phone) },
        modifier = modifier.qaTag(tag),
    ) {
        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(Dimens.iconSmall))
        Text(stringResource(R.string.action_call, phone), modifier = Modifier.padding(start = Dimens.spaceS))
    }
}

private fun Context.dial(phone: String) {
    try {
        startActivity(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
    } catch (_: ActivityNotFoundException) {
        // Máy không có ứng dụng gọi điện (vd máy tính bảng chỉ Wi-Fi): bỏ qua, số vẫn hiện trên nút
    }
}

/** Ba nút gọi 113 / 114 / 115 chia đều một hàng; [tag] tạo thẻ kiểm thử từ số gọi. [onBanner] = đặt trên băng đỏ nhạt. */
@Composable
fun EmergencyCallRow(tag: (String) -> String, modifier: Modifier = Modifier, onBanner: Boolean = false) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val container = if (onBanner) scheme.error else scheme.errorContainer
    val content = if (onBanner) scheme.onError else scheme.onErrorContainer
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        EMERGENCY_NUMBERS.forEach { (phone, label) ->
            Surface(
                onClick = { context.dial(phone) },
                color = container,
                contentColor = content,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f).fillMaxHeight().qaTag(tag(phone)),
            ) {
                Column(
                    Modifier.padding(horizontal = Dimens.spaceXs, vertical = Dimens.spaceM),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs, Alignment.CenterVertically),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(Dimens.iconMedium))
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

private val EMERGENCY_NUMBERS = listOf(
    "113" to R.string.emergency_113, "114" to R.string.emergency_114, "115" to R.string.emergency_115,
)
