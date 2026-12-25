package com.example.rescueapp.ui.auth

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.ui.FormTextField
import com.example.rescueapp.core.ui.LocationPicker
import com.example.rescueapp.core.ui.PasswordField
import com.example.rescueapp.core.ui.SectionCard
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.ADDRESS
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.COMPANY_NAME
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.COMPANY_PHONE
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.CONFIRM
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.EMAIL
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.FULL_NAME
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.LICENSE_NO
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.LOCATION
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.PASSWORD
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.PHONE
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.RADIUS
import com.example.rescueapp.ui.qaTag

@Composable
fun RegisterCompanyScreen(onBack: () -> Unit, viewModel: RegisterCompanyViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locations by viewModel.locations.collectAsStateWithLifecycle()
    val enabled = !state.isSubmitting

    @Composable
    fun field(key: String, label: Int, tag: String, keyboard: KeyboardType = KeyboardType.Text) = FormTextField(
        value = state.value(key), onValueChange = { viewModel.onValueChange(key, it) },
        label = stringResource(label), error = state.error(key)?.asString(),
        tag = tag, keyboardType = keyboard, enabled = enabled,
    )

    AuthScaffold(stringResource(R.string.register_company_title), onBack, screenTag = "register_company_screen") {
        Text(stringResource(R.string.register_company_hint), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        SectionCard(R.string.register_company_account_section) {
            field(FULL_NAME, R.string.field_manager_name, "register_company_input_manager_name")
            field(PHONE, R.string.field_phone, "register_company_input_phone", KeyboardType.Phone)
            field(EMAIL, R.string.field_email_optional, "register_company_input_email", KeyboardType.Email)
            PasswordField(
                value = state.value(PASSWORD), onValueChange = { viewModel.onValueChange(PASSWORD, it) },
                label = stringResource(R.string.field_password), error = state.error(PASSWORD)?.asString(),
                tag = "register_company_input_password", enabled = enabled,
            )
            PasswordField(
                value = state.value(CONFIRM), onValueChange = { viewModel.onValueChange(CONFIRM, it) },
                label = stringResource(R.string.field_password_confirm), error = state.error(CONFIRM)?.asString(),
                tag = "register_company_input_password_confirm", enabled = enabled,
            )
        }
        SectionCard(R.string.register_company_info_section) {
            field(COMPANY_NAME, R.string.field_company_name, "register_company_input_company_name")
            field(LICENSE_NO, R.string.field_license_no, "register_company_input_license_no", KeyboardType.Number)
            field(ADDRESS, R.string.field_address, "register_company_input_address")
            field(COMPANY_PHONE, R.string.field_company_phone, "register_company_input_company_phone", KeyboardType.Phone)
            LocationPicker(
                locations = locations.items,
                selectedId = state.value(LOCATION).ifEmpty { null },
                onSelect = { viewModel.onValueChange(LOCATION, it.id) },
                label = stringResource(R.string.field_location),
                error = (state.error(LOCATION) ?: locations.error)?.asString(),
                tag = "register_company_picker_location",
                enabled = enabled,
            )
            if (locations.error != null) {
                TextButton(onClick = viewModel::loadLocations, modifier = Modifier.qaTag("register_company_button_retry_locations")) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            FormTextField(
                value = state.value(RADIUS), onValueChange = { viewModel.onValueChange(RADIUS, it) },
                label = stringResource(R.string.field_service_radius), error = state.error(RADIUS)?.asString(),
                tag = "register_company_input_radius", keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done, onImeAction = viewModel::submit, enabled = enabled,
            )
        }
        FormErrorMessage(state.generalError?.asString(), tag = "register_company_text_error")
        SubmitButton(
            text = stringResource(R.string.action_register), isSubmitting = state.isSubmitting,
            onClick = viewModel::submit, tag = "register_company_button_submit",
        )
    }
}
