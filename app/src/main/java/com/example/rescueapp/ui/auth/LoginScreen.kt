package com.example.rescueapp.ui.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.ui.FormTextField
import com.example.rescueapp.core.ui.PasswordField
import com.example.rescueapp.core.ui.RoadPanel
import com.example.rescueapp.core.ui.SecondaryButton
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens
import com.example.rescueapp.ui.theme.RescueAppTheme
import com.example.rescueapp.ui.theme.RescueColors

@Composable
fun LoginScreen(
    logoutReason: UiText?,
    onRegisterUser: () -> Unit,
    onRegisterCompany: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        logoutReason = logoutReason?.asString(),
        onValueChange = viewModel::onValueChange,
        onSubmit = viewModel::submit,
        onRegisterUser = onRegisterUser,
        onRegisterCompany = onRegisterCompany,
    )
}

@Composable
private fun LoginContent(
    state: FormUiState,
    logoutReason: String?,
    onValueChange: (String, String) -> Unit,
    onSubmit: () -> Unit,
    onRegisterUser: () -> Unit,
    onRegisterCompany: () -> Unit,
) {
    AuthScaffold(title = null, onBack = null, screenTag = "login_screen") {
        RoadPanel {
            Spacer(Modifier.height(Dimens.spaceXxl))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
            Text(
                stringResource(R.string.login_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = RescueColors.road.onAsphaltMuted,
                modifier = Modifier.padding(end = Dimens.laneInset),
            )
        }
        Spacer(Modifier.height(Dimens.spaceS))
        if (logoutReason != null) {
            Text(stringResource(R.string.logged_out_title), style = MaterialTheme.typography.titleSmall)
            FormErrorMessage(logoutReason, tag = "login_text_logout_reason")
        }
        FormTextField(
            value = state.value(LoginViewModel.PHONE),
            onValueChange = { onValueChange(LoginViewModel.PHONE, it) },
            label = stringResource(R.string.field_phone),
            error = state.error(LoginViewModel.PHONE)?.asString(),
            tag = "login_input_phone",
            keyboardType = KeyboardType.Phone,
            enabled = !state.isSubmitting,
        )
        PasswordField(
            value = state.value(LoginViewModel.PASSWORD),
            onValueChange = { onValueChange(LoginViewModel.PASSWORD, it) },
            label = stringResource(R.string.field_password),
            error = state.error(LoginViewModel.PASSWORD)?.asString(),
            tag = "login_input_password",
            imeAction = ImeAction.Done,
            onImeAction = onSubmit,
            enabled = !state.isSubmitting,
        )
        FormErrorMessage(state.generalError?.asString(), tag = "login_text_error")
        SubmitButton(
            text = stringResource(R.string.action_login),
            isSubmitting = state.isSubmitting,
            onClick = onSubmit,
            tag = "login_button_submit",
        )
        SecondaryButton(onClick = onRegisterUser, modifier = Modifier
            .fillMaxWidth()
            .qaTag("login_link_register_user")) {
            Text(stringResource(R.string.link_register_user))
        }
        SecondaryButton(onClick = onRegisterCompany, modifier = Modifier
            .fillMaxWidth()
            .qaTag("login_link_register_company")) {
            Text(stringResource(R.string.link_register_company))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    RescueAppTheme {
        LoginContent(FormUiState(), logoutReason = null, onValueChange = { _, _ -> }, onSubmit = {},
            onRegisterUser = {}, onRegisterCompany = {})
    }
}
