package com.example.rescueapp.ui.company.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.rescueapp.R
import com.example.rescueapp.core.model.RescueVehicleKind
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.company.RescueVehicleStatus
import com.example.rescueapp.core.ui.FormTextField
import com.example.rescueapp.core.ui.OptionDropdown
import com.example.rescueapp.core.ui.ProgressLabel
import com.example.rescueapp.ui.auth.FormErrorMessage
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.theme.Dimens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceEditDialog(editor: ServiceEditor, vm: ServicesViewModel) {
    AlertDialog(
        onDismissRequest = { if (!editor.isSaving) vm.closeEditor() },
        title = {
            Text(stringResource(if (editor.id == null) R.string.service_dialog_title_new else R.string.service_dialog_title_edit))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                OptionDropdown(
                    options = ServiceCode.entries, selected = editor.serviceCode,
                    optionLabel = { stringResource(it.label) }, optionTag = { "service_option_${it.name.lowercase()}" },
                    onSelect = vm::editServiceCode, label = stringResource(R.string.field_service),
                    error = editor.errors[ServicesViewModel.SERVICE_CODE]?.asString(), tag = "service_dropdown_code",
                )
                Text(stringResource(R.string.field_vehicle_type), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                    VehicleType.entries.forEach { type ->
                        FilterChip(selected = editor.vehicleType == type, onClick = { vm.editVehicleType(type) },
                            label = { Text(stringResource(type.label)) },
                            modifier = Modifier.qaTag("service_chip_vehicle_${type.name.lowercase()}"))
                    }
                }
                editor.errors[ServicesViewModel.VEHICLE_TYPE]?.let {
                    Text(it.asString(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                FormTextField(editor.basePrice, vm::editBasePrice, stringResource(R.string.field_base_price),
                    editor.errors[ServicesViewModel.BASE_PRICE]?.asString(), "service_input_base_price",
                    keyboardType = KeyboardType.Number)
                FormTextField(editor.pricePerKm, vm::editPricePerKm, stringResource(R.string.field_price_per_km),
                    editor.errors[ServicesViewModel.PRICE_PER_KM]?.asString(), "service_input_price_per_km",
                    keyboardType = KeyboardType.Number)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.field_active), modifier = Modifier.weight(1f))
                    Switch(checked = editor.active, onCheckedChange = vm::editActive,
                        modifier = Modifier.qaTag("service_switch_active"))
                }
                FormErrorMessage(editor.generalError?.asString(), tag = "service_text_error")
            }
        },
        confirmButton = {
            TextButton(onClick = vm::save, enabled = !editor.isSaving, modifier = Modifier.qaTag("service_button_save")) {
                ProgressLabel(stringResource(R.string.action_save), editor.isSaving, tag = "service_progress_save")
            }
        },
        dismissButton = { TextButton(onClick = vm::closeEditor, enabled = !editor.isSaving) { Text(stringResource(R.string.action_cancel)) } },
        modifier = Modifier
            .qaTagRoot()
            .qaTag("service_dialog"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleEditDialog(editor: VehicleEditor, vm: VehiclesViewModel) {
    AlertDialog(
        onDismissRequest = { if (!editor.isSaving) vm.closeEditor() },
        title = {
            Text(stringResource(if (editor.id == null) R.string.vehicle_dialog_title_new else R.string.vehicle_dialog_title_edit))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                if (editor.readOnly) {
                    Text(stringResource(R.string.vehicle_busy_read_only), style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.qaTag("vehicle_text_read_only"))
                }
                FormTextField(editor.plateNo, vm::editPlate, stringResource(R.string.field_plate_no),
                    editor.errors[VehiclesViewModel.PLATE_NO]?.asString(), "vehicle_input_plate", enabled = !editor.readOnly)
                OptionDropdown(
                    options = RescueVehicleKind.entries, selected = editor.vehicleKind,
                    optionLabel = { stringResource(it.label) }, optionTag = { "vehicle_option_kind_${it.name.lowercase()}" },
                    onSelect = vm::editKind, label = stringResource(R.string.field_vehicle_kind),
                    error = editor.errors[VehiclesViewModel.VEHICLE_KIND]?.asString(), tag = "vehicle_dropdown_kind",
                    enabled = !editor.readOnly,
                )
                FormTextField(editor.equipment, vm::editEquipment, stringResource(R.string.field_equipment),
                    editor.errors[VehiclesViewModel.EQUIPMENT]?.asString(), "vehicle_input_equipment",
                    enabled = !editor.readOnly)
                Text(stringResource(R.string.field_vehicle_status), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
                    listOf(RescueVehicleStatus.AVAILABLE, RescueVehicleStatus.MAINTENANCE).forEach { status ->
                        FilterChip(
                            selected = editor.status == status, onClick = { vm.editStatus(status) },
                            enabled = !editor.readOnly, label = { Text(stringResource(vehicleStatusLabel(status))) },
                            modifier = Modifier.qaTag("vehicle_chip_status_${status.name.lowercase()}"),
                        )
                    }
                }
                FormErrorMessage(editor.generalError?.asString(), tag = "vehicle_text_error")
            }
        },
        confirmButton = {
            if (!editor.readOnly) {
                TextButton(onClick = vm::save, enabled = !editor.isSaving, modifier = Modifier.qaTag("vehicle_button_save")) {
                    ProgressLabel(stringResource(R.string.action_save), editor.isSaving, tag = "vehicle_progress_save")
                }
            }
        },
        dismissButton = { TextButton(onClick = vm::closeEditor, enabled = !editor.isSaving) { Text(stringResource(R.string.action_cancel)) } },
        modifier = Modifier
            .qaTagRoot()
            .qaTag("vehicle_dialog"),
    )
}

fun vehicleStatusLabel(status: RescueVehicleStatus): Int = when (status) {
    RescueVehicleStatus.AVAILABLE -> R.string.vehicle_status_available
    RescueVehicleStatus.BUSY -> R.string.vehicle_status_busy
    RescueVehicleStatus.MAINTENANCE -> R.string.vehicle_status_maintenance
}
