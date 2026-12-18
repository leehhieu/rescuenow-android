package com.example.rescueapp.ui.admin.companies

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.admin.AdminCompanyDto
import com.example.rescueapp.core.ui.CompanyStatusChip
import com.example.rescueapp.core.ui.ConfirmDialog
import com.example.rescueapp.core.ui.EmptyState
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.ListSkeleton
import com.example.rescueapp.data.repository.CompanyAction
import com.example.rescueapp.ui.admin.AdminFilterRow
import com.example.rescueapp.ui.admin.AdminScreenBox
import com.example.rescueapp.ui.admin.FilterOption
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/** UC-40: danh sách công ty theo trạng thái (mặc định Chờ duyệt) → sheet chi tiết → duyệt / từ chối / tạm khoá / mở lại. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCompaniesScreen(viewModel: AdminCompaniesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AdminScreenBox(state.message, viewModel::messageShown, tag = "admin_companies_screen") {
        Column(Modifier.fillMaxSize()) {
            val statuses = listOf(CompanyStatus.PENDING, CompanyStatus.APPROVED, CompanyStatus.SUSPENDED,
                CompanyStatus.REJECTED, null)
            AdminFilterRow(
                options = statuses.map { status ->
                    val label = status?.let { stringResource(it.label) } ?: stringResource(R.string.admin_filter_all)
                    FilterOption(
                        status,
                        if (state.isLoading) label else stringResource(R.string.admin_filter_count, label, state.count(status)),
                        "admin_companies_filter_${status?.name?.lowercase() ?: "all"}",
                    )
                },
                selected = state.filter,
                onSelect = viewModel::setFilter,
            )
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.load(pullToRefresh = true) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.isLoading -> ListSkeleton()
                    state.error != null && state.all.isEmpty() ->
                        ErrorState(state.error?.asString().orEmpty(), onRetry = { viewModel.load() })
                    state.items.isEmpty() -> EmptyState(stringResource(R.string.admin_companies_empty))
                    else -> LazyColumn(
                        contentPadding = PaddingValues(Dimens.spaceL),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
                        modifier = Modifier.fillMaxSize().qaTag("admin_companies_list"),
                    ) {
                        items(state.items, key = { it.id }) { company ->
                            Box(Modifier.animateItem()) { CompanyItem(company, onClick = { viewModel.open(company) }) }
                        }
                    }
                }
            }
        }
    }

    state.selected?.let { company ->
        CompanyDetailSheet(
            company = company,
            onAction = { viewModel.requestAction(company, it) },
            onDismiss = viewModel::closeDetail,
        )
    }
    state.pending?.let { pending ->
        val name = pending.company.name
        if (pending.action.needsNote) {
            ReasonDialog(
                title = stringResource(
                    if (pending.action == CompanyAction.REJECT) R.string.admin_reason_title_reject
                    else R.string.admin_reason_title_suspend,
                    name,
                ),
                confirmLabel = stringResource(actionLabel(pending.action)),
                note = pending.note,
                error = pending.noteError?.asString(),
                isSubmitting = pending.isSubmitting,
                onNoteChange = viewModel::setNote,
                onConfirm = viewModel::confirmAction,
                onDismiss = viewModel::dismissAction,
            )
        } else {
            ConfirmDialog(
                title = stringResource(actionLabel(pending.action)),
                message = stringResource(
                    if (pending.action == CompanyAction.APPROVE) R.string.admin_confirm_approve
                    else R.string.admin_confirm_reactivate,
                    name,
                ),
                confirmLabel = stringResource(actionLabel(pending.action)),
                onConfirm = viewModel::confirmAction,
                onDismiss = viewModel::dismissAction,
                tag = "admin_dialog_company",
                isSubmitting = pending.isSubmitting,
            )
        }
    }
}

@Composable
private fun CompanyItem(company: AdminCompanyDto, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().qaTag("admin_company_item_${company.id}")) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(company.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                CompanyStatusChip(company.status)
            }
            Text(stringResource(R.string.profile_license, company.licenseNo), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.admin_company_phone, company.phone), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.admin_registered_at, Formatters.time(company.createdAt)),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
