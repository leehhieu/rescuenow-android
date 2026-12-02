package com.example.rescueapp.ui.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

/**
 * UC-02 Đăng nhập bằng SĐT + mật khẩu. Kiểm định dạng tại app trước (sai thì không gọi API); đăng nhập thành công thì
 * [AuthRepository] lưu phiên và cả app tự chuyển sang khung màn theo vai trò — ViewModel không tự điều hướng.
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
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
        val phone = state.value(PHONE).trim()
        val password = state.value(PASSWORD)
        val errors = buildMap<String, UiText> {
            Validators.phone(phone)?.let { put(PHONE, UiText.Res(it)) }
            Validators.loginPassword(password)?.let { put(PASSWORD, UiText.Res(it)) }
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors, generalError = null) }
            return
        }
        _uiState.update { it.copy(isSubmitting = true, errors = emptyMap(), generalError = null) }
        viewModelScope.launch {
            when (val result = authRepository.login(phone, password)) {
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
        const val PHONE = "phone"
        const val PASSWORD = "password"
        private val FIELDS = setOf(PHONE, PASSWORD)
    }
}
