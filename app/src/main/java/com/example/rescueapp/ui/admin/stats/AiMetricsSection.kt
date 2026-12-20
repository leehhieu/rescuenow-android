package com.example.rescueapp.ui.admin.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.network.dto.admin.AiMetricsDto
import com.example.rescueapp.ui.company.stats.Bar
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/**
 * UC-44 giám sát AI: mỗi chỉ số kèm một dòng giải thích — bằng chứng khi demo rằng AI được đo (nguồn, dự phòng, độ trễ,
 * độ tin cậy thấp, tỉ lệ người dùng sửa kết quả) — gồm cả trợ lý AI (lượt chat, tỉ lệ chat → yêu cầu, P16) và độ chính xác
 * đo offline.
 */
@Composable
fun AiMetricsSection(ai: AiMetricsDto) {
    val none = stringResource(R.string.stats_no_value)
    Text(stringResource(R.string.ai_metrics_title), style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.qaTag("admin_ai_title"))
    MetricCard(R.string.ai_metric_chat_turns, ai.chatTurns.toString(),
        stringResource(R.string.ai_metric_chat_turns_hint), "admin_ai_chat_turns")
    MetricCard(R.string.ai_metric_chat_to_request, percent(ai.chatToRequestRate) ?: none,
        stringResource(R.string.ai_metric_chat_to_request_hint, ai.requestsFromChat.toString()), "admin_ai_chat_to_request")
    MetricCard(R.string.ai_metric_total, ai.totalClassifications.toString(),
        stringResource(R.string.ai_metric_total_hint), "admin_ai_total")
    ChartCard(
        R.string.ai_metric_sources,
        AiSource.entries.map { Bar(stringResource(sourceLabel(it)), ai.bySource[it] ?: 0) },
        "admin_ai_sources",
        hint = stringResource(R.string.ai_metric_sources_hint),
    )
    Card(Modifier.fillMaxWidth().qaTag("admin_ai_fallback")) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
            Text(stringResource(R.string.ai_metric_fallback), style = MaterialTheme.typography.labelMedium)
            Value(percent(ai.fallbackRate) ?: none, "admin_ai_fallback_value")
            Text(stringResource(R.string.ai_metric_fallback_reasons), style = MaterialTheme.typography.titleSmall)
            if (ai.fallbackReasons.isEmpty()) {
                Text(stringResource(R.string.ai_no_fallback), style = MaterialTheme.typography.bodyMedium)
            } else {
                ai.fallbackReasons.entries.sortedByDescending { it.value }.forEach { (reason, count) ->
                    Text("$reason: $count", style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.qaTag("admin_ai_reason_${reason.lowercase()}"))
                }
            }
            Hint(stringResource(R.string.ai_metric_fallback_hint))
        }
    }
    MetricCard(
        R.string.ai_metric_latency,
        if (ai.avgLatencyMs != null && ai.p95LatencyMs != null) {
            stringResource(R.string.ai_metric_latency_value, ai.avgLatencyMs.toString(), ai.p95LatencyMs.toString())
        } else none,
        stringResource(R.string.ai_metric_latency_hint), "admin_ai_latency",
    )
    MetricCard(R.string.ai_metric_low_confidence, percent(ai.lowConfidenceRate) ?: none,
        stringResource(R.string.ai_metric_low_confidence_hint), "admin_ai_low_confidence")
    MetricCard(R.string.ai_metric_correction, percent(ai.correctionRate) ?: none,
        pluralStringResource(R.plurals.ai_metric_correction_hint, ai.requestsWithAi.toInt(), ai.requestsWithAi.toInt()), "admin_ai_correction")
    MetricCard(R.string.ai_metric_service_kept, percent(ai.serviceKeptRate) ?: none,
        stringResource(R.string.ai_metric_service_kept_hint), "admin_ai_service_kept")
    MetricCard(
        R.string.ai_metric_offline,
        if (ai.offlineCategoryAccuracy != null) {
            stringResource(R.string.ai_metric_offline_value, percent(ai.offlineCategoryAccuracy) ?: none,
                percent(ai.offlineCriticalRecall) ?: none)
        } else none,
        ai.offlineEvalNote ?: stringResource(R.string.ai_metric_offline_hint), "admin_ai_offline",
    )
}

@Composable
private fun MetricCard(@StringRes label: Int, value: String, hint: String, tag: String) {
    Card(Modifier.fillMaxWidth().qaTag(tag)) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
            Value(value, "${tag}_value")
            Hint(hint)
        }
    }
}

@Composable
private fun Value(text: String, tag: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.qaTag(tag))
}

private fun sourceLabel(source: AiSource) = when (source) {
    AiSource.LLM -> R.string.ai_source_llm_short
    AiSource.RULE -> R.string.ai_source_rule_short
    AiSource.CACHE -> R.string.ai_source_cache_short
}
