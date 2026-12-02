package com.example.rescueapp.ui.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.network.dto.RegisterUserRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.validation.Validators
import com.example.rescueapp.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UC-01 (USER): đăng ký rồi đăng nhập luôn. Mật khẩu nhập lại chỉ kiểm ở app, không gửi lên server. */
@HiltViewModel
class RegisterUserViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FormUiState(values = savedStateHandle.formValues()))
    val uiState: StateFlow<FormUiState> = _uiState.asStateFlow()

    fun onValueChange(key: String, value: String) {
        savedStateHandle.putFormValue(key, value)
        _uiState.update {
            it.copy(values = it.values + (key to value), errors = it.errors - key, generalError = null)
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val password = state.value(PASSWORD)
        val errors = buildMap<String, UiText> {
            Validators.fullName(state.value(FULL_NAME))?.let { put(FULL_NAME, UiText.Res(it)) }
            Validators.phone(state.value(PHONE))?.let { put(PHONE, UiText.Res(it)) }
            Validators.email(state.value(EMAIL))?.let { put(EMAIL, UiText.Res(it)) }
            Validators.password(password)?.let { put(PASSWORD, UiText.Res(it)) }
            Validators.passwordConfirm(password, state.value(CONFIRM))?.let { put(CONFIRM, UiText.Res(it)) }
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors, generalError = null) }
            return
        }
        val request = RegisterUserRequest(
            fullName = state.value(FULL_NAME).trim(),
            phone = state.value(PHONE).trim(),
            email = state.value(EMAIL).trim().ifEmpty { null },
            password = password,
        )
        _uiState.update { it.copy(isSubmitting = true, errors = emptyMap(), generalError = null) }
        viewModelScope.launch {
            when (val result = authRepository.registerUser(request)) {
                is AppResult.Success -> _uiState.update { it.copy(isSubmitting = false) }
                is AppResult.Failure -> {
                    val (fieldErrors, general) = result.error.toFormErrors(FIELDS)
                    _uiState.update {
                        it.copy(isSubmitting = false, errors = fieldErrors, generalError = general)
                    }
                }
            }
        }
    }

    companion object {
        const val FULL_NAME = "fullName"
        const val PHONE = "phone"
        const val EMAIL = "email"
        const val PASSWORD = "password"
        const val CONFIRM = "passwordConfirm"
        private val FIELDS = setOf(FULL_NAME, PHONE, EMAIL, PASSWORD, CONFIRM)
    }
}
