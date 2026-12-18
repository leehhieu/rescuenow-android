package com.example.rescueapp.ui.admin.reviews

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.admin.AdminReviewDto
import com.example.rescueapp.core.ui.ConfirmDialog
import com.example.rescueapp.core.ui.EmptyState
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.ListSkeleton
import com.example.rescueapp.core.ui.ToneChip
import com.example.rescueapp.ui.admin.AdminFilterRow
import com.example.rescueapp.ui.admin.AdminScreenBox
import com.example.rescueapp.ui.admin.FilterOption
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueColors

/** UC-42: kiểm duyệt đánh giá — lọc Tất cả / Đang hiện / Đã ẩn, ẩn / hiện lại có xác nhận. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminReviewsScreen(viewModel: AdminReviewsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AdminScreenBox(state.message, viewModel::messageShown, tag = "admin_reviews_screen") {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            AdminFilterRow(
                options = ReviewFilter.entries.map { filter ->
                    FilterOption(filter, stringResource(filterLabel(filter)),
                        "admin_reviews_filter_${filter.name.lowercase()}")
                },
                selected = state.filter,
                onSelect = viewModel::setFilter,
            )
            Text(
                stringResource(R.string.admin_reviews_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.spaceL).qaTag("admin_reviews_text_note"),
            )
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.load(pullToRefresh = true) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.isLoading -> ListSkeleton()
                    state.error != null && state.items.isEmpty() ->
                        ErrorState(state.error?.asString().orEmpty(), onRetry = { viewModel.load() })
                    state.items.isEmpty() -> EmptyState(stringResource(R.string.admin_reviews_empty))
                    else -> LazyColumn(
                        contentPadding = PaddingValues(start = Dimens.spaceL, end = Dimens.spaceL, bottom = Dimens.spaceL),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
                        modifier = Modifier.fillMaxSize().qaTag("admin_reviews_list"),
                    ) {
                        items(state.items, key = { it.id }) { review ->
                            Box(Modifier.animateItem()) { ReviewItem(review, onToggle = { viewModel.askToggle(review) }) }
                        }
                    }
                }
            }
        }
    }

    state.confirmTarget?.let { review ->
        val hide = !review.hidden
        ConfirmDialog(
            title = stringResource(if (hide) R.string.action_hide else R.string.action_unhide),
            message = stringResource(if (hide) R.string.admin_confirm_hide else R.string.admin_confirm_unhide,
                review.companyName),
            confirmLabel = stringResource(if (hide) R.string.action_hide else R.string.action_unhide),
            onConfirm = viewModel::confirmToggle,
            onDismiss = viewModel::dismissConfirm,
            tag = "admin_dialog_review",
            isSubmitting = state.isSubmitting,
        )
    }
}

private fun filterLabel(filter: ReviewFilter) = when (filter) {
    ReviewFilter.ALL -> R.string.admin_filter_all
    ReviewFilter.VISIBLE -> R.string.admin_reviews_visible
    ReviewFilter.HIDDEN -> R.string.admin_reviews_hidden
}

@Composable
private fun ReviewItem(review: AdminReviewDto, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = if (review.hidden) CardDefaults.cardColors(containerColor = scheme.surfaceVariant)
        else CardDefaults.cardColors(),
        modifier = Modifier.fillMaxWidth().qaTag("admin_review_item_${review.id}"),
    ) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("★".repeat(review.rating) + "☆".repeat(MAX_STARS - review.rating),
                    style = MaterialTheme.typography.titleMedium, color = scheme.primary, modifier = Modifier.weight(1f))
                if (review.hidden) {
                    ToneChip(stringResource(R.string.admin_reviews_hidden), RescueColors.status.danger,
                        rememberVectorPainter(Icons.Filled.Lock), Modifier.qaTag("admin_review_hidden_${review.id}"))
                }
            }
            review.comment?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                stringResource(R.string.admin_review_meta, review.companyName, review.userName,
                    Formatters.time(review.createdAt)),
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onToggle,
                colors = if (review.hidden) ButtonDefaults.outlinedButtonColors()
                else ButtonDefaults.outlinedButtonColors(contentColor = scheme.error),
                modifier = Modifier.align(Alignment.End).qaTag("admin_review_button_toggle_${review.id}"),
            ) { Text(stringResource(if (review.hidden) R.string.action_unhide else R.string.action_hide)) }
        }
    }
}

private const val MAX_STARS = 5
