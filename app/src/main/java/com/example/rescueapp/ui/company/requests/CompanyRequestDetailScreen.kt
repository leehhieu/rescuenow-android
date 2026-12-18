package com.example.rescueapp.ui.company.requests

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.example.rescueapp.core.network.dto.company.CompanyRequestDetailDto
import com.example.rescueapp.core.ui.CallButton
import com.example.rescueapp.core.ui.ConfirmDialog
import com.example.rescueapp.core.ui.ErrorState
import com.example.rescueapp.core.ui.LoadingState
import com.example.rescueapp.core.ui.StatusChip
import com.example.rescueapp.core.ui.UrgencyChip
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.user.tracking.StatusTimeline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyRequestDetailScreen(
    onBack: () -> Unit,
    onManageVehicles: () -> Unit,
    viewModel: CompanyRequestDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it.asString(context))
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.request_detail_title, viewModel.requestId)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.qaTag("company_detail_button_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = Modifier.qaTag("company_detail_screen"),
    ) { padding ->
        val detail = state.detail
        Box(
            Modifier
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
                ) { DetailContent(detail, state, viewModel) }
                state.isLoading -> LoadingState()
                else -> ErrorState(state.error?.asString().orEmpty(), onRetry = viewModel::refresh)
            }
        }
    }

    val detail = state.detail
    if (state.showAccept && detail != null) {
        AcceptRequestSheet(
            requestId = detail.id, suggestedEta = detail.etaMinutes, onEvent = viewModel::onSheetEvent,
            onDismiss = viewModel::closeSheets,
            onManageVehicles = {
                viewModel.closeSheets()
                onManageVehicles()
            },
        )
    }
    if (state.showComplete && detail != null) {
        CompleteRequestSheet(
            requestId = detail.id, estimatedPrice = detail.estimatedPrice, onEvent = viewModel::onSheetEvent,
            onDismiss = viewModel::closeSheets,
        )
    }
    if (state.showStartDialog) {
        ConfirmDialog(
            title = stringResource(R.string.start_dialog_title),
            message = stringResource(R.string.start_dialog_message),
            confirmLabel = stringResource(R.string.action_start),
            onConfirm = viewModel::confirmStart,
            onDismiss = viewModel::dismissStartDialog,
            tag = "company_dialog_start",
            isSubmitting = state.isStarting,
        )
    }
}

@Composable
private fun ColumnScope.DetailContent(
    detail: CompanyRequestDetailDto,
    state: CompanyRequestDetailUiState,
    vm: CompanyRequestDetailViewModel,
) {
    StatusChip(detail.status, modifier = Modifier.qaTag("company_detail_chip_status"))
    if (state.canAccept) {
        Button(onClick = vm::openAccept, modifier = Modifier
            .fillMaxWidth()
            .qaTag("company_detail_button_accept")) { Text(stringResource(R.string.action_accept)) }
    }
    if (state.canStart) {
        Button(onClick = vm::openStartDialog, modifier = Modifier
            .fillMaxWidth()
            .qaTag("company_detail_button_start")) { Text(stringResource(R.string.action_start)) }
    }
    if (state.canComplete) {
        Button(onClick = vm::openComplete, modifier = Modifier
            .fillMaxWidth()
            .qaTag("company_detail_button_complete")) { Text(stringResource(R.string.action_complete)) }
    }

    Section(R.string.section_customer) {
        val customer = detail.customer
        if (customer == null) {
            Text(stringResource(R.string.customer_hidden), style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.qaTag("company_detail_text_customer_hidden"))
        } else {
            Text(customer.fullName, style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.qaTag("company_detail_text_customer"))
            CallButton(customer.phone, tag = "company_detail_button_call_customer")
        }
    }
    Section(R.string.section_incident) {
        Text("${stringResource(detail.serviceCode.label)} · ${stringResource(detail.vehicleType.label)}",
            style = MaterialTheme.typography.titleSmall)
        Text(stringResource(detail.category.label))
        UrgencyChip(detail.urgency)
        detail.ai?.takeIf { it.category != detail.category || it.urgency != detail.urgency }?.let { ai ->
            Text(stringResource(R.string.ai_suggested,
                "${stringResource(ai.category.label)} · ${stringResource(ai.urgency.label)}"),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(detail.description, style = MaterialTheme.typography.bodyMedium)
        Text(detail.addressText, style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.distance_label, Formatters.km(detail.distanceKm)))
        Text(stringResource(R.string.price_estimated, Formatters.money(detail.estimatedPrice)))
        detail.finalPrice?.let {
            Text(stringResource(R.string.price_final, Formatters.money(it)), style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.qaTag("company_detail_text_final_price"))
        }
    }
    detail.assignment?.let { assignment ->
        Section(R.string.section_assignment) {
            Text(stringResource(R.string.field_vehicle_plate, assignment.vehiclePlate,
                stringResource(assignment.vehicleKind.label)))
            Text(stringResource(R.string.field_staff, assignment.staffName))
            detail.expectedArrivalAt?.let {
                Text(stringResource(R.string.expected_arrival, Formatters.clock(it)),
                    style = MaterialTheme.typography.titleSmall)
            }
        }
    }
    detail.review?.let {
        Text(stringResource(R.string.your_review, it.rating), style = MaterialTheme.typography.titleSmall)
    }
    Section(R.string.section_timeline) { StatusTimeline(detail.timeline, viewerRole = "COMPANY") }
}

@Composable
private fun Section(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            Text(stringResource(title), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            HorizontalDivider()
            content()
        }
    }
}
