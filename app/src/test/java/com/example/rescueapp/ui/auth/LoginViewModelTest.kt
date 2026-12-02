package com.example.rescueapp.ui.auth

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.R
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeAuthRepository
import com.example.rescueapp.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAuthRepository()

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = LoginViewModel(handle, repository)

    private fun LoginViewModel.fill(phone: String, password: String) {
        onValueChange(LoginViewModel.PHONE, phone)
        onValueChange(LoginViewModel.PASSWORD, password)
    }

    @Test
    fun invalidPhone_showsFieldError_andDoesNotCallApi() {
        val vm = viewModel()
        vm.fill("12345", "Demo@123")

        vm.submit()

        assertEquals(UiText.Res(R.string.validation_phone), vm.uiState.value.error(LoginViewModel.PHONE))
        assertTrue(repository.loginCalls.isEmpty())
    }

    @Test
    fun emptyPassword_showsRequiredError() {
        val vm = viewModel()
        vm.fill("0911111111", "")

        vm.submit()

        assertEquals(UiText.Res(R.string.validation_password_required), vm.uiState.value.error(LoginViewModel.PASSWORD))
        assertTrue(repository.loginCalls.isEmpty())
    }

    @Test
    fun validInput_callsRepositoryWithTrimmedPhone_andFinishesWithoutError() {
        val vm = viewModel()
        vm.fill("  0911111111 ", "Demo@123")

        vm.submit()

        assertEquals(listOf("0911111111" to "Demo@123"), repository.loginCalls)
        assertFalse(vm.uiState.value.isSubmitting)
        assertNull(vm.uiState.value.generalError)
    }

    @Test
    fun badCredentials_showsServerMessage() {
        repository.loginResult = AppResult.Failure(
            AppError(AppError.BAD_CREDENTIALS, UiText.Plain("Số điện thoại hoặc mật khẩu không đúng")),
        )
        val vm = viewModel()
        vm.fill("0911111111", "sai-mat-khau")

        vm.submit()

        assertEquals(UiText.Plain("Số điện thoại hoặc mật khẩu không đúng"), vm.uiState.value.generalError)
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test
    fun networkFailure_showsConnectionMessage() {
        repository.loginResult = AppResult.Failure(AppError.network)
        val vm = viewModel()
        vm.fill("0911111111", "Demo@123")

        vm.submit()

        assertEquals(UiText.Res(R.string.error_network), vm.uiState.value.generalError)
    }

    @Test
    fun typedValues_surviveProcessDeath_viaSavedStateHandle() {
        val handle = SavedStateHandle()
        viewModel(handle).fill("0911111111", "abc")

        val restored = viewModel(handle)   // ViewModel mới, cùng SavedStateHandle đã khôi phục

        assertEquals("0911111111", restored.uiState.value.value(LoginViewModel.PHONE))
    }

    @Test
    fun editingAField_clearsItsError() {
        val vm = viewModel()
        vm.fill("12", "x")
        vm.submit()

        vm.onValueChange(LoginViewModel.PHONE, "0911111111")

        assertNull(vm.uiState.value.error(LoginViewModel.PHONE))
    }
}
