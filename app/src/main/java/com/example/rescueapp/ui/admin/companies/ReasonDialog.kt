package com.example.rescueapp.ui.admin.companies

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.ui.ProgressLabel
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot

/** Hộp nhập lý do từ chối / tạm khoá (5–255 ký tự — kiểm ở ViewModel, trùng luật server). */
@Composable
fun ReasonDialog(
    title: String,
    confirmLabel: String,
    note: String,
    error: String?,
    isSubmitting: Boolean,
    onNoteChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                label = { Text(stringResource(R.string.field_reason)) },
                isError = error != null,
                supportingText = error?.let { { Text(it, modifier = Modifier.qaTag("reason_input_note_error")) } },
                enabled = !isSubmitting,
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.qaTag("reason_input_note"),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isSubmitting, modifier = Modifier.qaTag("reason_button_confirm")) {
                ProgressLabel(confirmLabel, isSubmitting, tag = "reason_progress")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting, modifier = Modifier.qaTag("reason_button_cancel")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        modifier = Modifier.qaTagRoot().qaTag("reason_dialog"),
    )
}
