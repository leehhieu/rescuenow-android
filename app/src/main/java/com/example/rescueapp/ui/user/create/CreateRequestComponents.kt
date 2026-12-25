package com.example.rescueapp.ui.user.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.request.MatchDto
import com.example.rescueapp.core.ui.EmergencyCallRow
import com.example.rescueapp.core.ui.PrimaryButton
import com.example.rescueapp.core.ui.RescueCard
import com.example.rescueapp.core.ui.TitleWithPrice
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueColors

/**
 * Gợi ý của trợ lý AI khi form mở từ thẻ công ty (UC-17): loại sự cố, dịch vụ, độ tin cậy, nguồn (AI hay luật dự
 * phòng). Các ô bên dưới đã điền theo gợi ý này và vẫn sửa được (human-in-the-loop).
 */
@Composable
fun AiSuggestionCard(suggestion: AssistantPrefill, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = RescueColors.status.info.container, contentColor = RescueColors.status.info.content,
        ),
        modifier = modifier
            .fillMaxWidth()
            .qaTag("create_card_ai_suggestion"),
    ) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            Text(
                stringResource(if (suggestion.source == AiSource.RULE) R.string.ai_source_rule else R.string.ai_source_llm),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.qaTag("create_text_ai_source"),
            )
            Text(
                stringResource(R.string.create_ai_suggestion, stringResource(suggestion.category.label),
                    stringResource(suggestion.serviceCode.label)),
                style = MaterialTheme.typography.bodyMedium,
            )
            val percent = (suggestion.confidence * 100).toInt().coerceIn(0, 100)
            Text(stringResource(R.string.ai_confidence, percent), style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(
                progress = { suggestion.confidence.toFloat().coerceIn(0f, 1f) },
                color = RescueColors.status.info.accent,
                trackColor = RescueColors.status.info.content.copy(alpha = TRACK_ALPHA),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.create_from_assistant), style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.qaTag("create_text_from_assistant"))
        }
    }
}

/** Băng vàng BR-10: AI không chắc chắn → người dùng phải tự chọn loại sự cố. */
@Composable
fun LowConfidenceBanner(modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        modifier = modifier
            .fillMaxWidth()
            .qaTag("create_banner_low_confidence"),
    ) {
        Text(stringResource(R.string.ai_low_confidence), modifier = Modifier.padding(Dimens.spaceM))
    }
}

/**
 * Hộp đỏ BR-09: mức khẩn cấp → khuyến nghị gọi 113 / 114 / 115 trước, và chỉ đi tiếp sau khi người dùng xác nhận đã
 * an toàn.
 */
@Composable
fun EmergencyBox(confirmed: Boolean, error: String?, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = modifier
            .fillMaxWidth()
            .qaTag("create_box_emergency"),
    ) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            Text(stringResource(R.string.emergency_box_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.emergency_box_message), style = MaterialTheme.typography.bodyMedium)
            EmergencyCallRow(tag = { "create_button_call_$it" }, onBanner = true)
            if (confirmed) {
                Text(stringResource(R.string.emergency_box_confirmed), style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.qaTag("create_text_safety_confirmed"))
            } else {
                PrimaryButton(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .qaTag("create_button_confirm_safe"),
                ) { Text(stringResource(R.string.emergency_box_confirm)) }
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

/** Một đơn vị gợi ý: tên, sao, khoảng cách, ETA, giá dự kiến, lý do xếp hạng. Bấm để chọn; [action] = nút cuối thẻ. */
@Composable
fun CompanyMatchCard(
    match: MatchDto,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    RescueCard(
        onClick = onSelect,
        border = if (selected) BorderStroke(Dimens.selectedBorder, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .fillMaxWidth()
            .qaTag("create_card_company_${match.companyId}"),
    ) {
        TitleWithPrice(match.companyName, Formatters.money(match.estimatedPrice))
        note?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Text(
            if (match.ratingCount > 0) {
                stringResource(R.string.company_rating, Formatters.rating(match.ratingAvg), match.ratingCount)
            } else {
                stringResource(R.string.company_no_rating)
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "${Formatters.km(match.distanceKm)} · ${stringResource(R.string.eta_minutes, match.etaMinutes)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (match.reasons.isNotEmpty()) {
            Text(match.reasons.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action?.invoke()
    }
}

private const val TRACK_ALPHA = 0.2f
