package com.example.rescueapp.ui.admin.stats

import androidx.annotation.StringRes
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
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.network.dto.admin.AdminStatsDto
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.LoadingState
import com.example.rescueapp.ui.company.stats.Bar
import com.example.rescueapp.ui.company.stats.SimpleBarChart
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import kotlin.math.roundToInt

/** UC-43 + UC-44: thống kê toàn hệ thống và chỉ số giám sát AI; kéo xuống để làm mới. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStatsScreen(viewModel: AdminStatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    val stats = state.stats
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.load(pullToRefresh = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            stats != null -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.spaceL)
                    .qaTag("admin_stats_screen"),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
            ) {
                SystemSection(stats)
                state.ai?.let { AiMetricsSection(it) }
            }
            state.isLoading -> LoadingState()
            else -> ErrorState(state.error?.asString().orEmpty(), onRetry = { viewModel.load() })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SystemSection(stats: AdminStatsDto) {
    val none = stringResource(R.string.stats_no_value)
    Text(stringResource(R.string.admin_stats_system), style = MaterialTheme.typography.headlineSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        StatCard(R.string.stats_total_requests, stats.requestsByStatus.values.sum().toString(), "admin_stats_card_total")
        StatCard(R.string.stats_acceptance_rate, percent(stats.acceptanceRate) ?: none, "admin_stats_card_acceptance")
        StatCard(R.string.admin_stats_expired_rate, percent(stats.expiredRate) ?: none, "admin_stats_card_expired")
        StatCard(R.string.stats_avg_response,
            stats.avgResponseMinutes?.let { stringResource(R.string.stats_minutes, Formatters.rating(it)) } ?: none,
            "admin_stats_card_response")
        StatCard(R.string.stats_rating,
            stats.avgRating?.let { stringResource(R.string.company_rating, Formatters.rating(it), stats.reviewCount.toInt()) }
                ?: none,
            "admin_stats_card_rating")
    }
    ChartCard(R.string.stats_by_status,
        RequestStatus.entries.map { Bar(stringResource(it.label), stats.requestsByStatus[it] ?: 0) }, "admin_stats_chart_status")
    ChartCard(R.string.admin_stats_by_service,
        ServiceCode.entries.map { Bar(stringResource(it.label), stats.requestsByService[it] ?: 0) }, "admin_stats_chart_service")
    ChartCard(R.string.admin_stats_users_by_role,
        Role.entries.map { Bar(stringResource(it.label), stats.usersByRole[it] ?: 0) }, "admin_stats_chart_roles")
    ChartCard(R.string.admin_stats_companies_by_status,
        CompanyStatus.entries.map { Bar(stringResource(it.label), stats.companiesByStatus[it] ?: 0) },
        "admin_stats_chart_companies")
}

@Composable
internal fun ChartCard(@StringRes title: Int, bars: List<Bar>, tag: String, hint: String? = null) {
    Card(Modifier.fillMaxWidth().qaTag(tag)) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            SimpleBarChart(bars)
            hint?.let { Hint(it) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowScope.StatCard(@StringRes label: Int, value: String, tag: String) {
    Card(Modifier.weight(1f).widthIn(min = Dimens.statCardMinWidth).qaTag(tag)) {
        Column(Modifier.padding(Dimens.spaceL)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.qaTag("${tag}_value"))
        }
    }
}

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Tỉ lệ 0..1 → "85%" (làm tròn, cùng cách với thống kê công ty); null = chưa có dữ liệu. */
@Composable
internal fun percent(rate: Double?): String? = rate?.let { stringResource(R.string.stats_percent, (it * 100).roundToInt()) }
