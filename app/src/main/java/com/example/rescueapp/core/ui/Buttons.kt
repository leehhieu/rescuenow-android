package com.example.rescueapp.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.rescueapp.ui.theme.ButtonShape
import com.example.rescueapp.ui.theme.Dimens

/** Nút hành động chính: nền cam, góc 14 dp, cao tối thiểu 48 dp. */
@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = Dimens.buttonHeight), enabled = enabled,
        shape = ButtonShape, colors = colors, content = content)
}

/** Nút hành động phụ: chỉ có viền, viền cùng màu chữ nhạt hơn. */
@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    val border = if (enabled) colors.contentColor.copy(alpha = BORDER_ALPHA) else MaterialTheme.colorScheme.outlineVariant
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = Dimens.buttonHeight), enabled = enabled,
        shape = ButtonShape, colors = colors, border = BorderStroke(Dimens.normalBorder, border), content = content)
}

private const val BORDER_ALPHA = 0.6f
