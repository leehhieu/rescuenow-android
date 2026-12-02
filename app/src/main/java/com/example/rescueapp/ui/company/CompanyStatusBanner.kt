package com.example.rescueapp.ui.company

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/**
 * Băng thông báo trạng thái công ty cho tài khoản COMPANY: chờ duyệt / bị từ chối (kèm lý do) / tạm khoá (kèm lý do).
 * Công ty đã duyệt thì không hiện gì.
 */
@Composable
fun CompanyStatusBanner(status: CompanyStatus?, note: String?, modifier: Modifier = Modifier) {
    val reason = note?.takeIf { it.isNotBlank() } ?: stringResource(R.string.company_banner_no_reason)
    val (text, isWarning) = when (status) {
        CompanyStatus.PENDING -> stringResource(R.string.company_banner_pending) to false
        CompanyStatus.REJECTED -> stringResource(R.string.company_banner_rejected, reason) to true
        CompanyStatus.SUSPENDED -> stringResource(R.string.company_banner_suspended, reason) to true
        CompanyStatus.APPROVED, null -> return
    }
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = if (isWarning) scheme.errorContainer else scheme.tertiaryContainer,
        contentColor = if (isWarning) scheme.onErrorContainer else scheme.onTertiaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .qaTag("company_banner_status"),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(Dimens.spaceM))
    }
}
