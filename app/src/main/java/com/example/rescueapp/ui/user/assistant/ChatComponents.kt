package com.example.rescueapp.ui.user.assistant

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.rescueapp.R
import com.example.rescueapp.core.network.dto.request.MatchDto
import com.example.rescueapp.core.network.dto.request.SourceDto
import com.example.rescueapp.core.ui.CallButton
import com.example.rescueapp.core.ui.ToneChip
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueColors
import com.example.rescueapp.ui.user.create.CompanyMatchCard

private val BubbleMaxWidth = Dimens.bubbleMaxWidth
private val BubbleRadius = Dimens.bubbleRadius
private val BubbleTail = Dimens.bubbleTail
private val DotSize = Dimens.typingDot
private val DotJump = Dimens.typingJump
private const val DOT_COUNT = 3
private const val DOT_PERIOD_MS = 900
private const val DOT_DELAY_MS = 150

@Composable
fun UserBubble(text: String, tag: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(BubbleRadius, BubbleRadius, BubbleTail, BubbleRadius),
            modifier = Modifier
                .widthIn(max = BubbleMaxWidth)
                .qaTag(tag),
        ) {
            Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(Dimens.spaceM))
        }
    }
}

@Composable
fun AssistantBubble(text: String, tag: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(BubbleRadius, BubbleRadius, BubbleRadius, BubbleTail),
        modifier = modifier
            .widthIn(max = BubbleMaxWidth)
            .qaTag(tag),
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(Dimens.spaceM))
    }
}

/** Một lời đáp đầy đủ: nhãn chế độ cơ bản, băng khẩn cấp, lời đáp, nguồn, thẻ công ty. */
@Composable
fun AssistantAnswer(item: ChatItem, onRequestCompany: (MatchDto) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
        modifier = Modifier.qaTag("assistant_answer_${item.id}"),
    ) {
        if (item.showEmergency) EmergencyBanner(item.id)
        if (item.isBasicMode) {
            ToneChip(
                stringResource(R.string.assistant_basic_mode),
                tone = RescueColors.status.waiting,
                modifier = Modifier.qaTag("assistant_chip_basic_mode_${item.id}"),
            )
        }
        AssistantBubble(item.text, tag = "assistant_bubble_reply_${item.id}")
        item.response?.sources?.takeIf { it.isNotEmpty() }?.let { Sources(it, item.id) }
        item.companies.forEach { company ->
            CompanyOffer(company, itemId = item.id, onRequest = { onRequestCompany(company) })
        }
    }
}

/** Băng đỏ: tình huống nguy hiểm → gọi số khẩn cấp trước, cứu hộ xe sau. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmergencyBanner(itemId: Long) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .qaTag("assistant_banner_emergency_$itemId"),
    ) {
        Column(Modifier.padding(Dimens.spaceM), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            Text(stringResource(R.string.assistant_emergency_title), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                CallButton("113", tag = "assistant_button_call_113_$itemId", label = stringResource(R.string.emergency_113))
                CallButton("114", tag = "assistant_button_call_114_$itemId", label = stringResource(R.string.emergency_114))
                CallButton("115", tag = "assistant_button_call_115_$itemId", label = stringResource(R.string.emergency_115))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sources(sources: List<SourceDto>, itemId: Long) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
        modifier = Modifier.qaTag("assistant_row_sources_$itemId"),
    ) {
        sources.forEach { source ->
            AssistChip(
                onClick = {},
                label = {
                    Text(stringResource(R.string.assistant_source, source.title),
                        style = MaterialTheme.typography.labelSmall)
                },
                modifier = Modifier.semantics { contentDescription = source.source },
            )
        }
    }
}

/** Thẻ công ty lấy từ CSDL (BR-03, như bước chọn đơn vị của form) kèm nút mở form điền sẵn. */
@Composable
private fun CompanyOffer(company: MatchDto, itemId: Long, onRequest: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
        CompanyMatchCard(company, selected = false, onSelect = onRequest)
        Button(
            onClick = onRequest,
            modifier = Modifier
                .fillMaxWidth()
                .qaTag("assistant_button_request_${itemId}_${company.companyId}"),
        ) { Text(stringResource(R.string.action_send_request)) }
    }
}

/** Ba chấm nhảy trong lúc chờ trợ lý trả lời. */
@Composable
fun TypingIndicator() {
    val transition = rememberInfiniteTransition(label = "typing")
    val description = stringResource(R.string.assistant_typing)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(BubbleRadius, BubbleRadius, BubbleRadius, BubbleTail),
        modifier = Modifier
            .semantics { contentDescription = description }
            .qaTag("assistant_indicator_typing"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.spaceL, vertical = Dimens.spaceM),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
        ) {
            repeat(DOT_COUNT) { index ->
                val offset by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(DOT_PERIOD_MS / 2, delayMillis = index * DOT_DELAY_MS),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "dot$index",
                )
                Box(
                    Modifier
                        .offset(y = -DotJump * offset)
                        .size(DotSize)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f + 0.6f * offset), CircleShape),
                )
            }
        }
    }
}

@Composable
fun ErrorBubble(message: String, onRetry: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(BubbleRadius),
        modifier = Modifier
            .widthIn(max = BubbleMaxWidth)
            .qaTag("assistant_bubble_error"),
    ) {
        Column(Modifier.padding(Dimens.spaceM), horizontalAlignment = Alignment.Start) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onRetry, modifier = Modifier.qaTag("assistant_button_retry")) {
                Text(stringResource(R.string.action_retry), color = Color.Unspecified)
            }
        }
    }
}
