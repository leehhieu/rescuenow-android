package com.example.rescueapp.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.ui.FormTextField
import com.example.rescueapp.core.ui.PasswordField
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.CONFIRM
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.EMAIL
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.FULL_NAME
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.PASSWORD
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.PHONE

@Composable
fun RegisterUserScreen(onBack: () -> Unit, viewModel: RegisterUserViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val enabled = !state.isSubmitting
    AuthScaffold(stringResource(R.string.register_user_title), onBack, screenTag = "register_user_screen") {
        FormTextField(
            value = state.value(FULL_NAME), onValueChange = { viewModel.onValueChange(FULL_NAME, it) },
            label = stringResource(R.string.field_full_name), error = state.error(FULL_NAME)?.asString(),
            tag = "register_user_input_full_name", enabled = enabled,
        )
        FormTextField(
            value = state.value(PHONE), onValueChange = { viewModel.onValueChange(PHONE, it) },
            label = stringResource(R.string.field_phone), error = state.error(PHONE)?.asString(),
            tag = "register_user_input_phone", keyboardType = KeyboardType.Phone, enabled = enabled,
        )
        FormTextField(
            value = state.value(EMAIL), onValueChange = { viewModel.onValueChange(EMAIL, it) },
            label = stringResource(R.string.field_email_optional), error = state.error(EMAIL)?.asString(),
            tag = "register_user_input_email", keyboardType = KeyboardType.Email, enabled = enabled,
        )
        PasswordField(
            value = state.value(PASSWORD), onValueChange = { viewModel.onValueChange(PASSWORD, it) },
            label = stringResource(R.string.field_password), error = state.error(PASSWORD)?.asString(),
            tag = "register_user_input_password", enabled = enabled,
        )
        PasswordField(
            value = state.value(CONFIRM), onValueChange = { viewModel.onValueChange(CONFIRM, it) },
            label = stringResource(R.string.field_password_confirm), error = state.error(CONFIRM)?.asString(),
            tag = "register_user_input_password_confirm", imeAction = ImeAction.Done,
            onImeAction = viewModel::submit, enabled = enabled,
        )
        FormErrorMessage(state.generalError?.asString(), tag = "register_user_text_error")
        SubmitButton(
            text = stringResource(R.string.action_register), isSubmitting = state.isSubmitting,
            onClick = viewModel::submit, tag = "register_user_button_submit",
        )
    }
}
