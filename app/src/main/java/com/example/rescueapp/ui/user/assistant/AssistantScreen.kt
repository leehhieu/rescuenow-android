package com.example.rescueapp.ui.user.assistant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.ui.LocationPicker
import com.example.rescueapp.ui.auth.FormErrorMessage
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/**
 * UC-17 — màn trợ lý AI: chọn loại xe + điểm mẫu ở đầu, bong bóng chat, gợi ý nhanh, chỉ báo "đang soạn…", ô nhập
 * ≤ 500 ký tự. Lời đáp có thể kèm băng khẩn cấp 113/114/115, thẻ công ty ("Gửi yêu cầu" → form điền sẵn), nguồn.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    onClose: () -> Unit,
    onOpenForm: (companyId: Long, prefillJson: String) -> Unit,
    viewModel: AssistantViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AssistantEvent.OpenForm -> onOpenForm(event.companyId, event.prefillJson)
            }
        }
    }
    // Tin mới / chỉ báo đang soạn / bong bóng lỗi → cuộn xuống cuối
    val itemCount = 1 + state.messages.size + (if (state.isSending || state.sendError != null) 1 else 0)
    LaunchedEffect(itemCount) {
        if (itemCount > 1) listState.animateScrollToItem(itemCount - 1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.assistant_title)) },
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.qaTag("assistant_button_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (state.messages.isNotEmpty()) {
                        IconButton(
                            onClick = viewModel::clear,
                            enabled = !state.isSending,
                            modifier = Modifier.qaTag("assistant_button_new_chat"),
                        ) { Icon(Icons.Filled.Refresh, stringResource(R.string.assistant_new_chat)) }
                    }
                },
            )
        },
        modifier = Modifier.qaTag("assistant_screen"),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ContextBar(state, viewModel)
            HorizontalDivider()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = Dimens.formMaxWidth)
                    .fillMaxWidth()
                    .qaTag("assistant_list_messages"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.spaceL),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
            ) {
                item(key = "greeting") {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                        AssistantBubble(text = stringResource(R.string.assistant_greeting), tag = "assistant_bubble_greeting")
                        if (state.messages.isEmpty()) {
                            QuickSuggestions(enabled = !state.isSending, onPick = viewModel::sendSuggestion)
                        }
                    }
                }
                items(state.messages, key = { it.id }) { item ->
                    if (item.role == com.example.rescueapp.core.network.dto.request.ChatRole.USER) {
                        UserBubble(item.text, tag = "assistant_bubble_user_${item.id}")
                    } else {
                        AssistantAnswer(item, onRequestCompany = { viewModel.requestCompany(item, it) })
                    }
                }
                when {
                    state.isSending -> item(key = "typing") { TypingIndicator() }
                    state.sendError != null -> item(key = "error") {
                        ErrorBubble(state.sendError?.asString().orEmpty(), onRetry = viewModel::retry)
                    }
                }
            }
            HorizontalDivider()
            InputBar(state, viewModel)
        }
    }
}

/** Loại xe + điểm mẫu gửi kèm mỗi lượt (ghép nối công ty cần cả hai). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContextBar(state: AssistantUiState, vm: AssistantViewModel) {
    Column(
        modifier = Modifier
            .widthIn(max = Dimens.formMaxWidth)
            .fillMaxWidth()
            .padding(horizontal = Dimens.spaceL, vertical = Dimens.spaceS),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
    ) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            VehicleType.entries.forEachIndexed { index, type ->
                SegmentedButton(
                    selected = state.vehicleType == type,
                    onClick = { vm.setVehicleType(type) },
                    shape = SegmentedButtonDefaults.itemShape(index, VehicleType.entries.size),
                    modifier = Modifier.qaTag("assistant_segment_vehicle_${type.name.lowercase()}"),
                ) { Text(stringResource(type.label)) }
            }
        }
        LocationPicker(
            locations = state.locations,
            selectedId = state.locationId,
            onSelect = vm::setLocation,
            label = stringResource(R.string.assistant_location_label),
            error = state.locationsError?.asString(),
            tag = "assistant_picker_location",
        )
        if (state.locationsError != null) {
            TextButton(onClick = vm::retryLocations, modifier = Modifier.qaTag("assistant_button_retry_locations")) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickSuggestions(enabled: Boolean, onPick: (String) -> Unit) {
    val suggestions = stringArrayResource(R.array.assistant_quick_suggestions)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
        modifier = Modifier.qaTag("assistant_row_suggestions"),
    ) {
        suggestions.forEachIndexed { index, text ->
            SuggestionChip(
                onClick = { onPick(text) },
                enabled = enabled,
                label = { Text(text) },
                modifier = Modifier.qaTag("assistant_chip_suggestion_$index"),
            )
        }
    }
}

@Composable
private fun InputBar(state: AssistantUiState, vm: AssistantViewModel) {
    Row(
        modifier = Modifier
            .widthIn(max = Dimens.formMaxWidth)
            .fillMaxWidth()
            .padding(horizontal = Dimens.spaceL, vertical = Dimens.spaceS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS),
    ) {
        OutlinedTextField(
            value = state.input,
            onValueChange = vm::setInput,
            placeholder = { Text(stringResource(R.string.assistant_input_hint)) },
            isError = state.inputError != null,
            supportingText = {
                val error = state.inputError
                if (error != null) {
                    FormErrorMessage(error.asString(), tag = "assistant_text_input_error")
                } else if (state.input.length > COUNTER_FROM) {
                    Text(stringResource(R.string.assistant_counter, state.input.length, AssistantViewModel.MAX_TEXT))
                }
            },
            maxLines = 4,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(onSend = { if (state.canSend) vm.send() }),
            modifier = Modifier
                .weight(1f)
                .qaTag("assistant_input_message"),
        )
        IconButton(
            onClick = vm::send,
            enabled = state.canSend,
            modifier = Modifier.qaTag("assistant_button_send"),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(R.string.assistant_send),
                tint = if (state.canSend) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Bộ đếm ký tự chỉ hiện khi gần chạm giới hạn 500. */
private const val COUNTER_FROM = 400
