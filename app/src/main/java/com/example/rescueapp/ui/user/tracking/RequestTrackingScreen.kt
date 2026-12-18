package com.example.rescueapp.ui.user.tracking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.network.dto.request.RequestDetailDto
import com.example.rescueapp.core.ui.CallButton
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.LoadingState
import com.example.rescueapp.core.ui.ProgressLabel
import com.example.rescueapp.core.ui.StatusChip
import com.example.rescueapp.core.ui.UrgencyChip
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.user.review.ReviewSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestTrackingScreen(
    onBack: () -> Unit,
    onResend: (Long) -> Unit,
    viewModel: RequestTrackingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TrackingEvent.Resend -> onResend(event.fromRequestId)
            }
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it.asString(context))
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tracking_title, viewModel.requestId)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.qaTag("tracking_button_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = Modifier.qaTag("tracking_screen"),
    ) { padding ->
        val detail = state.detail
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                detail != null -> Column(
                    modifier = Modifier
                        .widthIn(max = Dimens.formMaxWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Dimens.spaceL),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
                ) { TrackingContent(detail, state, viewModel) }
                state.isLoading -> LoadingState()
                else -> ErrorState(state.error?.asString().orEmpty(), onRetry = viewModel::refresh)
            }
        }
    }

    if (state.showCancelDialog) CancelDialog(state, viewModel)
    if (state.showReview) {
        ReviewSheet(
            requestId = viewModel.requestId,
            onDismiss = viewModel::dismissReview,
            onSubmitted = viewModel::onReviewSubmitted,
        )
    }
}

@Composable
private fun ColumnScope.TrackingContent(
    detail: RequestDetailDto,
    state: RequestTrackingUiState,
    vm: RequestTrackingViewModel,
) {
    StatusChip(detail.status, modifier = Modifier.qaTag("tracking_chip_status"))
    Text(stringResource(statusHint(detail.status)), style = MaterialTheme.typography.bodyMedium)
    state.error?.let {
        Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    // Hành động theo trạng thái
    if (state.canCancel) {
        OutlinedButton(onClick = vm::openCancelDialog, modifier = Modifier
            .fillMaxWidth()
            .qaTag("tracking_button_cancel")) { Text(stringResource(R.string.action_cancel_request)) }
    }
    if (state.canReview) {
        Button(onClick = vm::openReview, modifier = Modifier
            .fillMaxWidth()
            .qaTag("tracking_button_review")) { Text(stringResource(R.string.action_review)) }
    }
    if (state.canResend) {
        Button(onClick = vm::resend, modifier = Modifier
            .fillMaxWidth()
            .qaTag("tracking_button_resend")) { Text(stringResource(R.string.action_resend)) }
    }
    detail.review?.let {
        Text(stringResource(R.string.your_review, it.rating), style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.qaTag("tracking_text_review"))
    }

    SectionCard(R.string.section_company) {
        Text(detail.company.name, style = MaterialTheme.typography.titleMedium)
        CallButton(detail.company.phone, tag = "tracking_button_call_company")
    }
    detail.assignment?.let { assignment ->
        SectionCard(R.string.section_assignment) {
            Text(stringResource(R.string.field_vehicle_plate, assignment.vehiclePlate,
                stringResource(assignment.vehicleKind.label)), modifier = Modifier.qaTag("tracking_text_vehicle"))
            Text(stringResource(R.string.field_staff, assignment.staffName))
            detail.expectedArrivalAt?.let {
                Text(stringResource(R.string.expected_arrival, Formatters.clock(it)),
                    style = MaterialTheme.typography.titleSmall, modifier = Modifier.qaTag("tracking_text_eta"))
            }
        }
    }
    SectionCard(R.string.section_incident) {
        Text(stringResource(detail.serviceCode.label), style = MaterialTheme.typography.titleSmall)
        Text("${stringResource(detail.category.label)} · ${stringResource(detail.vehicleType.label)}")
        UrgencyChip(detail.urgency)
        // Người dùng đã sửa gợi ý của AI → hiện lại gợi ý gốc để minh bạch
        detail.ai?.takeIf { it.category != detail.category || it.urgency != detail.urgency }?.let { ai ->
            Text(stringResource(R.string.ai_suggested,
                "${stringResource(ai.category.label)} · ${stringResource(ai.urgency.label)}"),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.qaTag("tracking_text_ai_suggested"))
        }
        Text(detail.description, style = MaterialTheme.typography.bodyMedium)
        Text(detail.addressText, style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.price_estimated, Formatters.money(detail.estimatedPrice)))
        detail.finalPrice?.let {
            Text(stringResource(R.string.price_final, Formatters.money(it)), style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.qaTag("tracking_text_final_price"))
        }
    }
    SectionCard(R.string.section_timeline) { StatusTimeline(detail.timeline) }
}

@Composable
private fun SectionCard(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            Text(stringResource(title), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun CancelDialog(state: RequestTrackingUiState, vm: RequestTrackingViewModel) {
    AlertDialog(
        onDismissRequest = { if (!state.isCancelling) vm.dismissCancelDialog() },
        title = { Text(stringResource(R.string.cancel_dialog_title)) },
        text = {
            OutlinedTextField(
                value = state.cancelReason,
                onValueChange = vm::setCancelReason,
                label = { Text(stringResource(R.string.cancel_reason_optional)) },
                isError = state.cancelReasonError != null,
                supportingText = state.cancelReasonError?.let { { Text(it.asString()) } },
                enabled = !state.isCancelling,
                modifier = Modifier.qaTag("tracking_input_cancel_reason"),
            )
        },
        confirmButton = {
            TextButton(onClick = vm::confirmCancel, enabled = !state.isCancelling,
                modifier = Modifier.qaTag("tracking_button_confirm_cancel")) {
                ProgressLabel(stringResource(R.string.action_cancel_request), state.isCancelling,
                    tag = "tracking_progress_cancel")
            }
        },
        dismissButton = {
            TextButton(onClick = vm::dismissCancelDialog, enabled = !state.isCancelling) {
                Text(stringResource(R.string.action_keep_request))
            }
        },
        modifier = Modifier
            .qaTagRoot()
            .qaTag("tracking_dialog_cancel"),
    )
}

private fun statusHint(status: RequestStatus): Int = when (status) {
    RequestStatus.PENDING -> R.string.tracking_hint_pending
    RequestStatus.ACCEPTED -> R.string.tracking_hint_accepted
    RequestStatus.IN_PROGRESS -> R.string.tracking_hint_in_progress
    RequestStatus.COMPLETED -> R.string.tracking_hint_completed
    RequestStatus.CANCELLED -> R.string.tracking_hint_cancelled
    RequestStatus.EXPIRED -> R.string.tracking_hint_expired
}
