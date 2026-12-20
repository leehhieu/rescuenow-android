package com.example.rescueapp.ui.user.create

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.ui.LocationPicker
import com.example.rescueapp.core.ui.OptionDropdown
import com.example.rescueapp.ui.auth.FormErrorMessage
import com.example.rescueapp.ui.auth.SubmitButton
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.theme.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRequestScreen(
    onClose: () -> Unit,
    onSubmitted: (Long) -> Unit,
    onViewOpenRequest: () -> Unit,
    viewModel: CreateRequestViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CreateRequestEvent.Submitted -> onSubmitted(event.requestId)
                CreateRequestEvent.ViewOpenRequest -> onViewOpenRequest()
            }
        }
    }
    // Back hệ thống (kể cả predictive back) lùi từng bước trước khi đóng màn
    BackHandler(enabled = state.step != CreateStep.DESCRIBE) { viewModel.back() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = { if (!viewModel.back()) onClose() },
                        modifier = Modifier.qaTag("create_button_back"),
                    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) }
                },
            )
        },
        modifier = Modifier.qaTag("create_screen"),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimens.formMaxWidth)
                    .fillMaxWidth()
                    .padding(Dimens.spaceL),
                verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
            ) {
                state.preferredCompany?.let {
                    Text(stringResource(R.string.create_preferred_company, it.companyName),
                        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.qaTag("create_text_preferred_company"))
                }
                if (state.fromAssistant && state.step == CreateStep.ANALYZED) {
                    Text(stringResource(R.string.create_from_assistant),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.qaTag("create_text_from_assistant"))
                }
                when (state.step) {
                    CreateStep.DESCRIBE -> DescribeStep(state, viewModel)
                    CreateStep.ANALYZED -> AnalysisStep(state, viewModel)
                    CreateStep.CHOOSE -> ChooseStep(state, viewModel)
                }
            }
        }
    }

    if (state.showOpenRequestDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissOpenRequestDialog,
            title = { Text(stringResource(R.string.open_request_title)) },
            text = { Text(stringResource(R.string.open_request_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::viewOpenRequest, modifier = Modifier.qaTag("create_button_view_open")) {
                    Text(stringResource(R.string.action_view_request))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissOpenRequestDialog) { Text(stringResource(R.string.action_cancel)) }
            },
            modifier = Modifier
                .qaTagRoot()
                .qaTag("create_dialog_open_request"),
        )
    }
}

@Composable
private fun ColumnScope.DescribeStep(state: CreateRequestUiState, vm: CreateRequestViewModel) {
    Text(stringResource(R.string.create_step_describe), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.field_vehicle_type), style = MaterialTheme.typography.labelLarge)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        VehicleType.entries.forEachIndexed { index, type ->
            SegmentedButton(
                selected = state.vehicleType == type,
                onClick = { vm.setVehicleType(type) },
                shape = SegmentedButtonDefaults.itemShape(index, VehicleType.entries.size),
                enabled = !state.isAnalyzing,
                modifier = Modifier.qaTag("create_segment_vehicle_${type.name.lowercase()}"),
            ) { Text(stringResource(type.label)) }
        }
    }
    state.vehicleTypeError?.let {
        Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.qaTag("create_segment_vehicle_error"))
    }
    OutlinedTextField(
        value = state.description,
        onValueChange = vm::setDescription,
        label = { Text(stringResource(R.string.field_description)) },
        placeholder = { Text(stringResource(R.string.field_description_hint)) },
        isError = state.descriptionError != null,
        supportingText = {
            Text(state.descriptionError?.asString()
                ?: stringResource(R.string.char_counter, state.description.trim().length,
                    CreateRequestViewModel.DESCRIPTION_MAX))
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        enabled = !state.isAnalyzing,
        minLines = 3,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.descriptionMinHeight)
            .qaTag("create_input_description"),
    )
    LocationPicker(
        locations = state.locations,
        selectedId = state.locationId,
        onSelect = vm::setLocation,
        label = stringResource(R.string.field_location_incident),
        error = (state.locationError ?: state.locationsError)?.asString(),
        tag = "create_picker_location",
        enabled = !state.isAnalyzing,
    )
    if (state.locationsError != null) {
        TextButton(onClick = vm::retryLocations, modifier = Modifier.qaTag("create_button_retry_locations")) {
            Text(stringResource(R.string.action_retry))
        }
    }
    FormErrorMessage(state.generalError?.asString(), tag = "create_text_error")
    SubmitButton(
        text = stringResource(if (state.isAnalyzing) R.string.analyzing else R.string.action_analyze),
        isSubmitting = state.isAnalyzing,
        onClick = vm::analyze,
        tag = "create_button_analyze",
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.AnalysisStep(state: CreateRequestUiState, vm: CreateRequestViewModel) {
    val ai = state.classification ?: return
    Text(stringResource(R.string.create_step_analysis), style = MaterialTheme.typography.titleMedium)
    AiResultCard(ai, isFallback = state.isFallbackSource)
    if (ai.lowConfidence) LowConfidenceBanner()
    OptionDropdown(
        options = IncidentCategory.entries,
        selected = state.category,
        optionLabel = { stringResource(it.label) },
        optionTag = { "create_option_category_${it.name.lowercase()}" },
        onSelect = vm::setCategory,
        label = stringResource(R.string.field_category),
        error = state.categoryError?.asString(),
        tag = "create_dropdown_category",
    )
    Text(stringResource(R.string.field_urgency), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        Urgency.entries.forEach { urgency ->
            FilterChip(
                selected = state.urgency == urgency,
                onClick = { vm.setUrgency(urgency) },
                label = { Text(stringResource(urgency.label)) },
                modifier = Modifier.qaTag("create_chip_urgency_${urgency.name.lowercase()}"),
            )
        }
    }
    if (state.showEmergencyBox) {
        EmergencyBox(state.criticalConfirmed, state.safetyError?.asString(), onConfirm = vm::confirmSafe)
    }
    ServiceChips(state, vm)
    SubmitButton(
        text = stringResource(R.string.action_find_companies),
        isSubmitting = false,
        onClick = vm::findCompanies,
        tag = "create_button_find_companies",
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceChips(state: CreateRequestUiState, vm: CreateRequestViewModel) {
    Text(stringResource(R.string.field_service), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        state.serviceOptions.forEach { service ->
            FilterChip(
                selected = state.service == service,
                onClick = { vm.setService(service) },
                label = { Text(stringResource(service.label)) },
                modifier = Modifier.qaTag("create_chip_service_${service.name.lowercase()}"),
            )
        }
    }
    if (!state.showAllServices && state.serviceOptions.size < ServiceCode.entries.size) {
        TextButton(onClick = vm::showAllServices, modifier = Modifier.qaTag("create_button_other_services")) {
            Text(stringResource(R.string.action_other_services))
        }
    }
}

@Composable
private fun ColumnScope.ChooseStep(state: CreateRequestUiState, vm: CreateRequestViewModel) {
    Text(stringResource(R.string.create_step_choose), style = MaterialTheme.typography.titleMedium)
    ServiceChips(state, vm)
    state.preferredNotice?.let {
        Text(it.asString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
            modifier = Modifier.qaTag("create_text_preferred_notice"))
    }
    when {
        state.isSearching -> Column(
            Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceS),
        ) {
            CircularProgressIndicator()
            Text(stringResource(R.string.searching_companies))
        }
        state.searchError != null -> {
            FormErrorMessage(state.searchError.asString(), tag = "create_text_search_error")
            TextButton(onClick = vm::search, modifier = Modifier.qaTag("create_button_retry_search")) {
                Text(stringResource(R.string.action_retry))
            }
        }
        state.matches.isEmpty() -> Text(
            stringResource(R.string.no_companies),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.qaTag("create_text_no_companies"),
        )
        else -> state.matches.forEach { match ->
            CompanyMatchCard(match, selected = match.companyId == state.selectedCompanyId,
                onSelect = { vm.selectCompany(match.companyId) },
                note = if (match.companyId == state.preferredCompany?.companyId) {
                    stringResource(R.string.create_preferred_reason)
                } else null)
        }
    }
    state.selectedMatch?.let { match ->
        Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.titleMedium)
        state.service?.let { Text(stringResource(it.label)) }
        Text(stringResource(R.string.summary_price, Formatters.money(match.estimatedPrice)),
            modifier = Modifier.qaTag("create_text_summary_price"))
        Text(stringResource(R.string.summary_cash), style = MaterialTheme.typography.bodySmall)
    }
    FormErrorMessage(state.generalError?.asString(), tag = "create_text_error")
    if (state.selectedMatch != null) {
        SubmitButton(
            text = stringResource(R.string.action_send_request),
            isSubmitting = state.isSubmitting,
            onClick = vm::submit,
            tag = "create_button_submit",
        )
    }
}
