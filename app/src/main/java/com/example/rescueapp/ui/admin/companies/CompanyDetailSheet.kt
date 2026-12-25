package com.example.rescueapp.ui.admin.companies

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.admin.AdminCompanyDto
import com.example.rescueapp.core.ui.CompanyStatusChip
import com.example.rescueapp.core.ui.PrimaryButton
import com.example.rescueapp.core.ui.SecondaryButton
import com.example.rescueapp.data.repository.CompanyAction
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.theme.Dimens

/** Sheet chi tiết công ty + nút hành động hợp lệ theo trạng thái (BR-01). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompanyDetailSheet(
    company: AdminCompanyDto,
    onAction: (CompanyAction) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .qaTagRoot()
                .qaTag("admin_company_sheet")
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.spaceL)
                .padding(bottom = Dimens.spaceL)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
        ) {
            Text(company.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.qaTag("admin_company_sheet_name"))
            CompanyStatusChip(company.status)
            Text(stringResource(R.string.profile_license, company.licenseNo))
            Text(company.address)
            Text(stringResource(R.string.admin_company_phone, company.phone))
            Text(stringResource(R.string.admin_company_coords, coord(company.lat), coord(company.lng),
                Formatters.rating(company.serviceRadiusKm)))
            if (company.accountName != null) {
                Text(stringResource(R.string.admin_company_account, company.accountName, company.accountPhone.orEmpty()))
            }
            Text(stringResource(R.string.admin_company_rating,
                if (company.ratingCount > 0) stringResource(R.string.company_rating, Formatters.rating(company.ratingAvg),
                    company.ratingCount) else stringResource(R.string.stats_no_value)))
            Text(stringResource(R.string.admin_registered_at, Formatters.time(company.createdAt)),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            company.statusNote?.let {
                Text(stringResource(R.string.admin_company_note, it), color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.qaTag("admin_company_sheet_note"))
            }
            val actions = AdminCompaniesViewModel.actionsFor(company.status)
            if (actions.isEmpty()) {
                Text(stringResource(R.string.admin_rejected_read_only), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.qaTag("admin_company_read_only"))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                actions.forEach { action ->
                    val tag = "admin_company_button_${action.name.lowercase()}"
                    if (action.needsNote) {
                        SecondaryButton(onClick = { onAction(action) }, modifier = Modifier.qaTag(tag),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                            Text(stringResource(actionLabel(action)))
                        }
                    } else {
                        PrimaryButton(onClick = { onAction(action) }, modifier = Modifier.qaTag(tag)) {
                            Text(stringResource(actionLabel(action)))
                        }
                    }
                }
            }
        }
    }
}

fun actionLabel(action: CompanyAction): Int = when (action) {
    CompanyAction.APPROVE -> R.string.action_approve
    CompanyAction.REJECT -> R.string.action_reject
    CompanyAction.SUSPEND -> R.string.action_suspend
    CompanyAction.REACTIVATE -> R.string.action_reactivate
}

private fun coord(value: Double): String = String.format(java.util.Locale.US, "%.4f", value)
