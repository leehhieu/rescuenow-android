package com.example.rescueapp.ui.company.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Formatters
import com.example.rescueapp.core.network.dto.company.CompanyProfileDto
import com.example.rescueapp.core.ui.FormTextField
import com.example.rescueapp.core.ui.LoadingState
import com.example.rescueapp.core.ui.LocationPicker
import com.example.rescueapp.ui.account.AccountSection
import com.example.rescueapp.ui.auth.FormErrorMessage
import com.example.rescueapp.ui.auth.SubmitButton
import com.example.rescueapp.ui.company.profile.CompanyProfileViewModel.Companion.ADDRESS
import com.example.rescueapp.ui.company.profile.CompanyProfileViewModel.Companion.LOCATION
import com.example.rescueapp.ui.company.profile.CompanyProfileViewModel.Companion.NAME
import com.example.rescueapp.ui.company.profile.CompanyProfileViewModel.Companion.PHONE
import com.example.rescueapp.ui.company.profile.CompanyProfileViewModel.Companion.RADIUS
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.theme.Dimens

/** Tab Tài khoản của COMPANY: hồ sơ công ty (UC-34) + tài khoản quản lý và đăng xuất. */
@Composable
fun CompanyProfileScreen(viewModel: CompanyProfileViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it.asString(context))
            viewModel.messageShown()
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.spaceL)
                .qaTag("company_profile_screen"),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceL),
        ) {
            Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineSmall)
            val profile = state.profile
            when {
                profile == null && state.isLoading -> LoadingState()
                profile == null -> {
                    FormErrorMessage(state.error?.asString(), tag = "profile_text_error")
                    TextButton(onClick = viewModel::load) { Text(stringResource(R.string.action_retry)) }
                }
                state.editing -> EditForm(state, viewModel)
                else -> ProfileCard(profile, onEdit = viewModel::startEditing)
            }
            AccountSection()
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun ProfileCard(profile: CompanyProfileDto, onEdit: () -> Unit) {
    Card(Modifier
        .widthIn(max = Dimens.formMaxWidth)
        .fillMaxWidth()
        .qaTag("profile_card")) {
        Column(Modifier.padding(Dimens.spaceL), verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
            Text(profile.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.qaTag("profile_text_name"))
            Text(stringResource(R.string.profile_license, profile.licenseNo))
            Text(stringResource(R.string.profile_status, stringResource(profile.status.label)))
            Text(profile.address)
            Text(profile.phone)
            Text(stringResource(R.string.profile_radius, Formatters.rating(profile.serviceRadiusKm)))
            if (profile.ratingCount > 0) {
                Text(stringResource(R.string.company_rating, Formatters.rating(profile.ratingAvg), profile.ratingCount))
            }
            OutlinedButton(onClick = onEdit, modifier = Modifier.qaTag("profile_button_edit")) {
                Text(stringResource(R.string.action_edit_profile))
            }
        }
    }
}

@Composable
private fun EditForm(state: CompanyProfileUiState, vm: CompanyProfileViewModel) {
    val form = state.form
    Column(Modifier.widthIn(max = Dimens.formMaxWidth), verticalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
        FormTextField(form.value(NAME), { vm.onValueChange(NAME, it) }, stringResource(R.string.field_company_name),
            form.error(NAME)?.asString(), "profile_input_name")
        FormTextField(form.value(ADDRESS), { vm.onValueChange(ADDRESS, it) }, stringResource(R.string.field_address),
            form.error(ADDRESS)?.asString(), "profile_input_address")
        FormTextField(form.value(PHONE), { vm.onValueChange(PHONE, it) }, stringResource(R.string.field_company_phone),
            form.error(PHONE)?.asString(), "profile_input_phone", keyboardType = KeyboardType.Phone)
        LocationPicker(
            locations = state.locations, selectedId = form.value(LOCATION).ifEmpty { null },
            onSelect = { vm.onValueChange(LOCATION, it.id) }, label = stringResource(R.string.field_location),
            error = form.error(LOCATION)?.asString(), tag = "profile_picker_location",
        )
        FormTextField(form.value(RADIUS), { vm.onValueChange(RADIUS, it) }, stringResource(R.string.field_service_radius),
            form.error(RADIUS)?.asString(), "profile_input_radius", keyboardType = KeyboardType.Decimal)
        FormErrorMessage(form.generalError?.asString(), tag = "profile_text_form_error")
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceS)) {
            TextButton(onClick = vm::cancelEditing, modifier = Modifier.qaTag("profile_button_cancel")) {
                Text(stringResource(R.string.action_cancel))
            }
        }
        SubmitButton(stringResource(R.string.action_save), form.isSubmitting, vm::save, tag = "profile_button_save")
    }
}
