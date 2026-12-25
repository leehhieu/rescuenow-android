package com.example.rescueapp.ui.account

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.ui.ConfirmDialog
import com.example.rescueapp.core.ui.LoadingState
import com.example.rescueapp.core.ui.RescueCard
import com.example.rescueapp.core.ui.RoadPanel
import com.example.rescueapp.core.ui.SecondaryButton
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueColors

@Composable
fun AccountScreen(viewModel: AccountViewModel = hiltViewModel()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.spaceL)
            .qaTag("account_screen"),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceL),
    ) {
        AccountSection(viewModel)
    }
}

/**
 * Thông tin tài khoản + Đăng xuất (có xác nhận). Không tự cuộn — đặt trong cột cuộn của màn chứa nó (tab Tài khoản
 * của USER, cuối hồ sơ công ty của COMPANY).
 */
@Composable
fun AccountSection(viewModel: AccountViewModel = hiltViewModel()) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    val current = session ?: return LoadingState()

    Text(stringResource(R.string.account_title), style = MaterialTheme.typography.headlineSmall)
    RoadPanel(Modifier.widthIn(max = Dimens.formMaxWidth)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spaceM),
            modifier = Modifier.padding(end = Dimens.laneInset),
        ) {
            Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = RescueColors.road.lane,
                modifier = Modifier.size(Dimens.avatar))
            Column {
                Text(current.fullName, style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.qaTag("account_text_name"))
                Text(current.phone, style = MaterialTheme.typography.bodyMedium, color = RescueColors.road.onAsphaltMuted)
            }
        }
    }
    RescueCard(Modifier.widthIn(max = Dimens.formMaxWidth).fillMaxWidth()) {
        LabeledValue(R.string.account_role, stringResource(current.role.label), Modifier.qaTag("account_text_role"))
        current.companyStatus?.let { status ->
            LabeledValue(R.string.company_status_label, stringResource(status.label))
        }
    }
    SecondaryButton(
        onClick = { confirmLogout = true },
        modifier = Modifier
            .widthIn(max = Dimens.formMaxWidth)
            .fillMaxWidth()
            .qaTag("account_button_logout"),
    ) {
        Text(stringResource(R.string.action_logout))
    }

    if (confirmLogout) {
        ConfirmDialog(
            title = stringResource(R.string.logout_confirm_title),
            message = stringResource(R.string.logout_confirm_message),
            confirmLabel = stringResource(R.string.action_logout),
            onConfirm = {
                confirmLogout = false
                viewModel.logout()
            },
            onDismiss = { confirmLogout = false },
            tag = "account_dialog_logout",
        )
    }
}

/** Một dòng "nhãn — giá trị" trong thẻ thông tin; [modifier] gắn vào phần giá trị (thẻ kiểm thử). */
@Composable
private fun LabeledValue(@StringRes label: Int, value: String, modifier: Modifier = Modifier) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.spaceL)) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, modifier = modifier)
    }
}
