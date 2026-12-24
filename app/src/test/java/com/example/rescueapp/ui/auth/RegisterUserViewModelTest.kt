package com.example.rescueapp.ui.auth

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeAuthRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.CONFIRM
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.FULL_NAME
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.PASSWORD
import com.example.rescueapp.ui.auth.RegisterUserViewModel.Companion.PHONE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class RegisterUserViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val vm by lazy { RegisterUserViewModel(SavedStateHandle(), authRepository) }

    /** QA-06: trùng SĐT hiện dưới ô SĐT; sửa ô thì lỗi mất. */
    @Test
    fun duplicatePhone_isShownUnderPhoneField_untilEdited() {
        val message = "Số điện thoại đã được đăng ký"
        authRepository.loginResult = AppResult.Failure(
            AppError("DUPLICATE", UiText.Plain(message), mapOf("phone" to message)),
        )
        mapOf(FULL_NAME to "Nguyễn Văn An", PHONE to "0911111111", PASSWORD to "Matkhau@123", CONFIRM to "Matkhau@123")
            .forEach { (key, value) -> vm.onValueChange(key, value) }

        vm.submit()

        assertEquals(UiText.Plain(message), vm.uiState.value.error(PHONE))

        vm.onValueChange(PHONE, "0911111112")

        assertNull(vm.uiState.value.error(PHONE))
        assertNull(vm.uiState.value.generalError)
    }
}
