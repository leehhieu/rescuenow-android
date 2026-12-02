package com.example.rescueapp.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
        Icon(
            Icons.Filled.Warning, contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Button(onClick = onRetry, modifier = Modifier.qaTag("state_button_retry")) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

/** Không có dữ liệu / chức năng chưa làm. */
@Composable
fun EmptyState(title: String, modifier: Modifier = Modifier, detail: String? = null) {
    CenteredColumn(modifier.qaTag("state_empty")) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (detail != null) {
            Text(
                detail, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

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
