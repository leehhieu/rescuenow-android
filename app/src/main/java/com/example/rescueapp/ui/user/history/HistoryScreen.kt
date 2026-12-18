package com.example.rescueapp.ui.user.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.request.RequestSummaryDto
import com.example.rescueapp.core.ui.AccentCard
import com.example.rescueapp.core.ui.EmptyState
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.ListSkeleton
import com.example.rescueapp.core.ui.StatusChip
import com.example.rescueapp.core.ui.tone
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onOpenRequest: (Long) -> Unit, viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Mỗi lần mở tab (kể cả quay lại từ màn theo dõi) tải lại danh sách mới nhất
    LaunchedEffect(Unit) { viewModel.load() }

    Column(Modifier.fillMaxSize().qaTag("history_screen")) {
        Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(Dimens.spaceL))
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.load(pullToRefresh = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.isLoading -> ListSkeleton()
                state.error != null && state.items.isEmpty() ->
                    ErrorState(state.error?.asString().orEmpty(), onRetry = { viewModel.load() })
                state.isEmpty -> EmptyState(stringResource(R.string.history_empty))
                else -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = Dimens.spaceL, vertical = Dimens.spaceS),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
                    modifier = Modifier.fillMaxSize().qaTag("history_list"),
                ) {
                    items(state.items, key = { it.id }) { item ->
                        Box(Modifier.animateItem()) { HistoryItem(item, onClick = { onOpenRequest(item.id) }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItem(item: RequestSummaryDto, onClick: () -> Unit) {
    AccentCard(item.status.tone().accent, onClick = onClick, modifier = Modifier
        .fillMaxWidth()
        .qaTag("history_item_${item.id}")) {
            StatusChip(item.status)
            Text(stringResource(item.serviceCode.label), style = MaterialTheme.typography.titleMedium)
            Text(item.companyName, style = MaterialTheme.typography.bodyMedium)
            Text("${Formatters.time(item.createdAt)} · ${item.addressText}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Formatters.money(item.price), style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary)
    }
}
