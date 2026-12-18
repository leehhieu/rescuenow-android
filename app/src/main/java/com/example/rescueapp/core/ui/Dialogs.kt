package com.example.rescueapp.core.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
fun CallButton(phone: String, tag: String, modifier: Modifier = Modifier, label: String? = null) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
            } catch (_: ActivityNotFoundException) {
                // Máy không có ứng dụng gọi điện (vd máy tính bảng chỉ Wi-Fi): bỏ qua, số vẫn hiện trên nút
            }
        },
        modifier = modifier.qaTag(tag),
    ) {
        Icon(Icons.Filled.Call, contentDescription = null)
        Text(label ?: stringResource(R.string.action_call, phone))
    }
}
