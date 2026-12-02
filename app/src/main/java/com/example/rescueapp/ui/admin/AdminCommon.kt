package com.example.rescueapp.ui.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/** Một lựa chọn trong hàng bộ lọc. */
data class FilterOption<T>(val value: T, val label: String, val tag: String)

/** Hàng chip lọc cuộn ngang (trạng thái công ty, vai trò, đánh giá ẩn/hiện). */
@Composable
fun <T> AdminFilterRow(options: List<FilterOption<T>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spaceL),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option.value == selected,
                onClick = { onSelect(option.value) },
                label = { Text(option.label) },
                modifier = Modifier.qaTag(option.tag),
            )
        }
    }
}

/** Khung màn admin: nội dung + snackbar báo kết quả thao tác ([message] hiện một lần rồi [onMessageShown]). */
@Composable
fun AdminScreenBox(
    message: UiText?,
    onMessageShown: () -> Unit,
    tag: String,
    content: @Composable BoxScope.() -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it.asString(context))
            onMessageShown()
        }
    }
    Box(Modifier.fillMaxSize().qaTag(tag)) {
        content()
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun CompanyStatusChip(status: CompanyStatus, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        CompanyStatus.PENDING -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        CompanyStatus.APPROVED -> scheme.secondaryContainer to scheme.onSecondaryContainer
        CompanyStatus.SUSPENDED -> scheme.errorContainer to scheme.onErrorContainer
        CompanyStatus.REJECTED -> scheme.surfaceVariant to scheme.onSurfaceVariant
    }
    SmallLabel(stringResource(status.label), container, content, modifier)
}

@Composable
fun AccountStatusChip(status: AccountStatus, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        AccountStatus.ACTIVE -> scheme.secondaryContainer to scheme.onSecondaryContainer
        AccountStatus.LOCKED -> scheme.errorContainer to scheme.onErrorContainer
    }
    SmallLabel(stringResource(status.label), container, content, modifier)
}

@Composable
fun SmallLabel(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    AssistChip(
        onClick = {},
        label = { Text(text) },
        colors = AssistChipDefaults.assistChipColors(containerColor = container, labelColor = content),
        border = null,
        modifier = modifier,
    )
}
