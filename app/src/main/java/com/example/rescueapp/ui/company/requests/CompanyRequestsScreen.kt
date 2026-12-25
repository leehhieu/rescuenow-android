package com.example.rescueapp.ui.company.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.company.CompanyRequestSummaryDto
import com.example.rescueapp.core.ui.EmptyState
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.ListSkeleton
import com.example.rescueapp.core.ui.RescueCard
import com.example.rescueapp.core.ui.SegmentOption
import com.example.rescueapp.core.ui.SegmentRow
import com.example.rescueapp.core.ui.StatusChip
import com.example.rescueapp.core.ui.TitleWithPrice
import com.example.rescueapp.core.ui.UrgencyChip
import com.example.rescueapp.data.repository.RequestGroup
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyRequestsScreen(onOpenRequest: (Long) -> Unit, viewModel: CompanyRequestsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().qaTag("company_requests_screen")) {
        if (state.isLocked) {
            EmptyState(
                title = stringResource(
                    if (state.companyStatus == CompanyStatus.REJECTED) R.string.company_requests_locked_rejected
                    else R.string.company_requests_locked_pending,
                ),
                detail = state.companyStatusNote,
                modifier = Modifier
                    .weight(1f)
                    .qaTag("company_requests_locked"),
            )
            TextButton(
                onClick = viewModel::refreshCompanyStatus,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(Dimens.spaceL)
                    .qaTag("company_requests_button_refresh_status"),
            ) { Text(stringResource(R.string.action_refresh)) }
            return@Column
        }
        if (state.groups.isEmpty()) {
            ListSkeleton()
            return@Column
        }
        SegmentRow(
            options = state.groups.map {
                SegmentOption(groupLabel(it, state.pendingCount), "company_tab_${it.name.lowercase()}")
            },
            selectedIndex = state.groups.indexOf(state.selected).coerceAtLeast(0),
            onSelect = { viewModel.select(state.groups[it]) },
            role = Role.Tab,
            modifier = Modifier.padding(start = Dimens.spaceL, end = Dimens.spaceL, top = Dimens.spaceS),
        )
        when {
            state.isLoading -> ListSkeleton()
            state.error != null && state.items.isEmpty() ->
                ErrorState(state.error?.asString().orEmpty(), onRetry = viewModel::refresh)
            state.items.isEmpty() -> EmptyState(stringResource(emptyText(state.selected)))
            else -> LazyColumn(
                contentPadding = PaddingValues(Dimens.spaceL),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
                modifier = Modifier.qaTag("company_list_requests"),
            ) {
                items(state.items, key = { it.id }) { item ->
                    Box(Modifier.animateItem()) { RequestItem(item, onClick = { onOpenRequest(item.id) }) }
                }
            }
        }
    }
}

@Composable
private fun groupLabel(group: RequestGroup, pendingCount: Int?): String = when (group) {
    RequestGroup.PENDING -> if (pendingCount != null && pendingCount > 0) {
        stringResource(R.string.group_pending_count, pendingCount)
    } else {
        stringResource(R.string.group_pending)
    }
    RequestGroup.ACTIVE -> stringResource(R.string.group_active)
    RequestGroup.DONE -> stringResource(R.string.group_done)
}

private fun emptyText(group: RequestGroup) = when (group) {
    RequestGroup.PENDING -> R.string.company_requests_empty_pending
    RequestGroup.ACTIVE -> R.string.company_requests_empty_active
    RequestGroup.DONE -> R.string.company_requests_empty_done
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RequestItem(item: CompanyRequestSummaryDto, onClick: () -> Unit) {
    RescueCard(onClick = onClick, modifier = Modifier
        .fillMaxWidth()
        .qaTag("company_item_request_${item.id}")) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
            UrgencyChip(item.urgency)
            StatusChip(item.status)
        }
        TitleWithPrice("${stringResource(item.serviceCode.label)} · ${stringResource(item.vehicleType.label)}",
            Formatters.money(item.estimatedPrice))
        Text(stringResource(item.category.label), style = MaterialTheme.typography.bodyMedium)
        Text("${Formatters.km(item.distanceKm)} · ${timeAgo(item.createdAt)}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(item.addressText, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "vừa xong" / "x phút trước" / "x giờ trước" — đủ để công ty thấy yêu cầu đã chờ bao lâu. */
@Composable
fun timeAgo(isoInstant: String): String {
    val minutes = Formatters.minutesSince(isoInstant) ?: return Formatters.time(isoInstant)
    return when {
        minutes < 1 -> stringResource(R.string.just_now)
        minutes < 60 -> pluralStringResource(R.plurals.minutes_ago, minutes.toInt(), minutes.toInt())
        minutes < 24 * 60 -> pluralStringResource(R.plurals.hours_ago, (minutes / 60).toInt(), (minutes / 60).toInt())
        else -> Formatters.time(isoInstant)
    }
}
