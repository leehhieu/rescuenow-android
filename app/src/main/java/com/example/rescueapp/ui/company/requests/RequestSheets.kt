package com.example.rescueapp.ui.company.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.ui.FormTextField
import com.example.rescueapp.core.ui.OptionDropdown
import com.example.rescueapp.ui.auth.FormErrorMessage
import com.example.rescueapp.ui.auth.SubmitButton
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.theme.Dimens

/** Sheet "Nhận yêu cầu": chọn xe sẵn sàng, nhân viên, ETA (UC-22). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcceptRequestSheet(
    requestId: Long,
    suggestedEta: Int,
    onEvent: (SheetEvent) -> Unit,
    onDismiss: () -> Unit,
    onManageVehicles: () -> Unit,
    viewModel: AcceptRequestViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(requestId) { viewModel.start(requestId, suggestedEta) }
    LaunchedEffect(viewModel) { viewModel.events.collect(onEvent) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetColumn(tag = "accept_sheet") {
            Text(stringResource(R.string.accept_sheet_title), style = MaterialTheme.typography.titleLarge)
            when {
                state.vehiclesLoading -> CircularProgressIndicator()
                state.noAvailableVehicle -> {
                    Text(stringResource(R.string.no_available_vehicle), modifier = Modifier.qaTag("accept_text_no_vehicle"))
                    TextButton(onClick = onManageVehicles, modifier = Modifier.qaTag("accept_button_manage_vehicles")) {
                        Text(stringResource(R.string.action_manage_vehicles))
                    }
                }
                else -> OptionDropdown(
                    options = state.vehicles,
                    selected = state.vehicles.firstOrNull { it.id == state.vehicleId },
                    optionLabel = { "${it.plateNo} · ${stringResource(it.vehicleKind.label)}" },
                    optionTag = { "accept_option_vehicle_${it.id}" },
                    onSelect = { viewModel.selectVehicle(it.id) },
                    label = stringResource(R.string.field_vehicle_select),
                    error = state.vehicleError?.asString(),
                    tag = "accept_dropdown_vehicle",
                )
            }
            FormTextField(
                value = state.staffName, onValueChange = viewModel::setStaffName,
                label = stringResource(R.string.field_staff_name), error = state.staffError?.asString(),
                tag = "accept_input_staff",
            )
            FormTextField(
                value = state.eta, onValueChange = viewModel::setEta,
                label = stringResource(R.string.field_eta), error = state.etaError?.asString(),
                tag = "accept_input_eta", keyboardType = KeyboardType.Number,
            )
            FormErrorMessage(state.message?.asString(), tag = "accept_text_error")
            SubmitButton(stringResource(R.string.action_confirm_accept), state.isSubmitting, viewModel::submit,
                tag = "accept_button_submit")
        }
    }
}

/** Sheet "Hoàn tất": giá cuối (điền sẵn giá dự kiến) + ghi chú (UC-24). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompleteRequestSheet(
    requestId: Long,
    estimatedPrice: Long,
    onEvent: (SheetEvent) -> Unit,
    onDismiss: () -> Unit,
    viewModel: CompleteRequestViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(requestId) { viewModel.start(requestId, estimatedPrice) }
    LaunchedEffect(viewModel) { viewModel.events.collect(onEvent) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetColumn(tag = "complete_sheet") {
            Text(stringResource(R.string.complete_sheet_title), style = MaterialTheme.typography.titleLarge)
            FormTextField(
                value = state.finalPrice, onValueChange = viewModel::setFinalPrice,
                label = stringResource(R.string.field_final_price), error = state.priceError?.asString(),
                tag = "complete_input_price", keyboardType = KeyboardType.Number,
            )
            FormTextField(
                value = state.note, onValueChange = viewModel::setNote,
                label = stringResource(R.string.field_note_optional), error = state.noteError?.asString(),
                tag = "complete_input_note",
            )
            Text(stringResource(R.string.complete_note_hint), style = MaterialTheme.typography.bodySmall)
            FormErrorMessage(state.message?.asString(), tag = "complete_text_error")
            SubmitButton(stringResource(R.string.action_confirm_complete), state.isSubmitting, viewModel::submit,
                tag = "complete_button_submit")
        }
    }
}

/** Nội dung sheet: cửa sổ riêng nên tự gắn qaTagRoot; cuộn được khi bàn phím mở. */
@Composable
private fun SheetColumn(tag: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .qaTagRoot()
            .qaTag(tag)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spaceL)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceM),
    ) { content() }
}
