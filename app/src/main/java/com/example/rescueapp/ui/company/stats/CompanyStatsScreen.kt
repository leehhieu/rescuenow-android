package com.example.rescueapp.ui.company.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.network.dto.company.CompanyStatsDto
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.LoadingState
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import kotlin.math.roundToInt

@Composable
fun CompanyStatsScreen(viewModel: CompanyStatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    val stats = state.stats
    when {
        stats != null -> StatsContent(stats)
        state.isLoading -> LoadingState()
        else -> ErrorState(state.error?.asString().orEmpty(), onRetry = viewModel::load)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatsContent(stats: CompanyStatsDto) {
    val none = stringResource(R.string.stats_no_value)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.spaceL)
            .qaTag("company_stats_screen"),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
    ) {
        Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.headlineSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            StatCard(R.string.stats_total_requests, stats.totalRequests.toString(), "stats_card_total")
            StatCard(R.string.stats_acceptance_rate,
                stats.acceptanceRate?.let { stringResource(R.string.stats_percent, (it * 100).roundToInt()) } ?: none,
                "stats_card_acceptance")
            StatCard(R.string.stats_avg_response,
                stats.avgResponseMinutes?.let { stringResource(R.string.stats_minutes, Formatters.rating(it)) } ?: none,
                "stats_card_response")
            StatCard(R.string.stats_revenue, Formatters.money(stats.revenue), "stats_card_revenue")
            StatCard(R.string.stats_rating,
                stats.ratingAvg?.let { stringResource(R.string.company_rating, Formatters.rating(it), stats.ratingCount.toInt()) }
                    ?: none,
                "stats_card_rating")
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                Text(stringResource(R.string.stats_by_status), style = MaterialTheme.typography.titleSmall)
                SimpleBarChart(RequestStatus.entries.map { Bar(stringResource(it.label), stats.byStatus[it] ?: 0) })
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                Text(stringResource(R.string.stats_recent_reviews), style = MaterialTheme.typography.titleSmall)
                if (stats.recentReviews.isEmpty()) Text(stringResource(R.string.stats_no_reviews))
                stats.recentReviews.forEach { review ->
                    Text("${"★".repeat(review.rating)} · ${Formatters.time(review.createdAt)}",
                        style = MaterialTheme.typography.labelLarge)
                    review.comment?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowScope.StatCard(label: Int, value: String, tag: String) {
    Card(Modifier.weight(1f).widthIn(min = Dimens.statCardMinWidth).qaTag(tag)) {
        Column(Modifier.padding(Dimens.spaceL)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}
