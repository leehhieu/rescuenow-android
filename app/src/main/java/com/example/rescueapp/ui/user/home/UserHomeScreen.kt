package com.example.rescueapp.ui.user.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.request.RequestDetailDto
import com.example.rescueapp.core.ui.EmergencyCallRow
import com.example.rescueapp.core.ui.PrimaryButton
import com.example.rescueapp.core.ui.RoadPanel
import com.example.rescueapp.core.ui.RoadProgress
import com.example.rescueapp.core.ui.SecondaryButton
import com.example.rescueapp.core.ui.StatusChip
import com.example.rescueapp.ui.auth.FormErrorMessage
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueColors

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun UserHomeScreen(
    onOpenAssistant: () -> Unit,
    onCreateRequest: () -> Unit,
    onOpenRequest: (Long) -> Unit,
    onOpenCompany: (Long) -> Unit,
    viewModel: UserHomeViewModel = hiltViewModel(),
    nearbyViewModel: NearbyCompaniesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val nearby by nearbyViewModel.uiState.collectAsStateWithLifecycle()
    // Kéo xuống: làm mới cả yêu cầu đang mở lẫn danh sách công ty (danh sách không polling — ADR-018)
    PullToRefreshBox(
        isRefreshing = nearby.isRefreshing,
        onRefresh = {
            viewModel.refresh()
            nearbyViewModel.refresh()
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.spaceL)
                .qaTag("home_screen"),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceL),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Mờ dần giữa "đang tải" / thẻ yêu cầu đang mở / nút cần cứu hộ (vd khi yêu cầu vừa hoàn tất qua polling)
            AnimatedContent(
                targetState = when {
                    state.isLoading -> HomeContent.LOADING
                    state.active != null -> HomeContent.ACTIVE
                    else -> HomeContent.IDLE
                },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                contentAlignment = Alignment.Center,
                label = "homeContent",
            ) { content ->
                val active = state.active
                when {
                    content == HomeContent.LOADING -> CircularProgressIndicator()
                    content == HomeContent.ACTIVE && active != null ->
                        ActiveRequestCard(active, onOpen = { onOpenRequest(active.id) })
                    else -> NeedRescue(onOpenAssistant, onCreateRequest)
                }
            }
            state.error?.let { error ->
                FormErrorMessage(error.asString(), tag = "home_text_error")
                TextButton(onClick = viewModel::refresh, modifier = Modifier.qaTag("home_button_retry")) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            EmergencyNumbers()
            NearbyCompaniesSection(
                state = nearby,
                onSelectLocation = nearbyViewModel::selectLocation,
                onFilter = nearbyViewModel::setVehicleFilter,
                onRetry = nearbyViewModel::refresh,
                onOpenCompany = onOpenCompany,
            )
        }
    }
}

private enum class HomeContent { LOADING, ACTIVE, IDLE }

/**
 * Lối vào chính là **trợ lý AI** (ADR-019: AI phân loại + ghép nối nằm ở luồng chat → thẻ công ty → form điền sẵn);
 * "Tự điền yêu cầu" mở form trực tiếp.
 */
@Composable
private fun NeedRescue(onOpenAssistant: () -> Unit, onCreateRequest: () -> Unit) {
    val road = RescueColors.road
    RoadPanel(Modifier.widthIn(max = Dimens.formMaxWidth), laneLength = Dimens.homeLaneLength) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.home_assistant_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = road.onAsphaltMuted,
            modifier = Modifier.padding(end = Dimens.laneInset + Dimens.spaceS),
        )
        PrimaryButton(
            onClick = onOpenAssistant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Dimens.spaceS)
                .heightIn(min = Dimens.bigButtonHeight)
                .qaTag("home_button_assistant"),
        ) {
            Icon(painterResource(R.drawable.ic_chat), contentDescription = null, modifier = Modifier.size(Dimens.iconMedium))
            Text(stringResource(R.string.home_assistant), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = Dimens.spaceS))
        }
        SecondaryButton(
            onClick = onCreateRequest,
            colors = ButtonDefaults.outlinedButtonColors(containerColor = road.asphalt, contentColor = road.onAsphalt),
            modifier = Modifier
                .fillMaxWidth()
                .qaTag("home_button_need_rescue"),
        ) {
            Text(stringResource(R.string.home_self_fill))
        }
    }
}

@Composable
private fun ActiveRequestCard(request: RequestDetailDto, onOpen: () -> Unit) {
    val road = RescueColors.road
    RoadPanel(
        showLane = false,
        modifier = Modifier
            .widthIn(max = Dimens.formMaxWidth)
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(role = Role.Button, onClick = onOpen)
            .qaTag("home_card_active_request"),
    ) {
        Text(stringResource(R.string.home_active_title), style = MaterialTheme.typography.titleLarge)
        StatusChip(request.status)
        Text(stringResource(request.serviceCode.label), style = MaterialTheme.typography.bodyLarge)
        Text(request.company.name, style = MaterialTheme.typography.bodyMedium, color = road.onAsphaltMuted)
        request.expectedArrivalAt?.let {
            Text(stringResource(R.string.expected_arrival, Formatters.clock(it)),
                style = MaterialTheme.typography.titleSmall)
        }
        RoadProgress(request.status, Modifier.padding(vertical = Dimens.spaceXs))
        Text(stringResource(R.string.home_active_open), style = MaterialTheme.typography.labelLarge, color = road.lane)
    }
}

/** Số khẩn cấp luôn hiện — người gặp nạn có thể cần công an / cứu hoả / cấp cứu trước cả cứu hộ xe. */
@Composable
fun EmergencyNumbers(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.widthIn(max = Dimens.formMaxWidth),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
    ) {
        Text(stringResource(R.string.home_emergency_title), style = MaterialTheme.typography.titleMedium)
        EmergencyCallRow(tag = { "emergency_button_$it" })
    }
}
