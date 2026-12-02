package com.example.rescueapp.core.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot

/** Hộp thoại xác nhận (đăng xuất, huỷ yêu cầu…). Dialog là cửa sổ riêng nên tự gắn [qaTagRoot]. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    tag: String,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.qaTag("${tag}_button_confirm")) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.qaTag("${tag}_button_cancel")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        modifier = Modifier.qaTagRoot().qaTag(tag),
    )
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
