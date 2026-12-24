package com.example.rescueapp.ui.auth

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.R
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeAuthRepository
import com.example.rescueapp.testing.FakeLocationRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.ADDRESS
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.COMPANY_NAME
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.COMPANY_PHONE
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.CONFIRM
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.FULL_NAME
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.LICENSE_NO
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.LOCATION
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.PASSWORD
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.PHONE
import com.example.rescueapp.ui.auth.RegisterCompanyViewModel.Companion.RADIUS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegisterCompanyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val vm by lazy { RegisterCompanyViewModel(SavedStateHandle(), authRepository, FakeLocationRepository()) }

    private fun fillValid(withLocation: Boolean = true) {
        mapOf(
            FULL_NAME to "Đỗ Văn Hùng", PHONE to "0922222209", PASSWORD to "Matkhau@123",
            CONFIRM to "Matkhau@123", COMPANY_NAME to "Cứu hộ Quảng An", LICENSE_NO to "0101000009",
            ADDRESS to "18 Quảng An, Q. Tây Hồ", COMPANY_PHONE to "0981000009", RADIUS to "12,5",
        ).forEach { (key, value) -> vm.onValueChange(key, value) }
        if (withLocation) vm.onValueChange(LOCATION, "BACH_KHOA")
    }

    @Test
    fun missingLocation_showsError_andDoesNotCallApi() {
        fillValid(withLocation = false)

        vm.submit()

        assertEquals(UiText.Res(R.string.validation_location_required), vm.uiState.value.error(LOCATION))
        assertTrue(authRepository.companyRequests.isEmpty())
    }

    @Test
    fun badLicenseNo_showsError() {
        fillValid()
        vm.onValueChange(LICENSE_NO, "12345")

        vm.submit()

        assertEquals(UiText.Res(R.string.validation_license_no), vm.uiState.value.error(LICENSE_NO))
        assertTrue(authRepository.companyRequests.isEmpty())
    }

    @Test
    fun validForm_sendsLocationCoordinates_andParsedRadius() {
        fillValid()

        vm.submit()

        val request = authRepository.companyRequests.single()
        assertEquals(21.0050, request.company.lat, 1e-9)
        assertEquals(105.8430, request.company.lng, 1e-9)
        assertEquals(12.5, request.company.serviceRadiusKm, 1e-9)
        assertEquals("0101000009", request.company.licenseNo)
        assertNull(request.account.email)
    }

    @Test
    fun serverFieldError_isShownUnderTheMatchingField() {
        authRepository.registerCompanyResult = AppResult.Failure(
            AppError(
                AppError.VALIDATION_ERROR, UiText.Plain("Dữ liệu không hợp lệ"),
                mapOf("company.licenseNo" to "Mã số doanh nghiệp gồm 10 chữ số (chi nhánh thêm -xxx)"),
            ),
        )
        fillValid()

        vm.submit()

        assertEquals(
            UiText.Plain("Mã số doanh nghiệp gồm 10 chữ số (chi nhánh thêm -xxx)"),
            vm.uiState.value.error(LICENSE_NO),
        )
        assertNull(vm.uiState.value.generalError)
    }

    @Test
    fun duplicateWithoutDetails_isShownAsGeneralError() {
        authRepository.registerCompanyResult = AppResult.Failure(
            AppError("DUPLICATE", UiText.Plain("Số điện thoại đã được đăng ký")),
        )
        fillValid()

        vm.submit()

        assertEquals(UiText.Plain("Số điện thoại đã được đăng ký"), vm.uiState.value.generalError)
    }

    /** QA-06: server chỉ rõ ô bị trùng → lỗi hiện dưới ô SĐT tài khoản, và cạnh nút gửi vì ô có thể đang khuất. */
    @Test
    fun duplicatePhone_isShownUnderPhoneField() {
        val message = "Số điện thoại đã được đăng ký"
        authRepository.registerCompanyResult = AppResult.Failure(
            AppError("DUPLICATE", UiText.Plain(message), mapOf("account.phone" to message)),
        )
        fillValid()

        vm.submit()

        assertEquals(UiText.Plain(message), vm.uiState.value.error(PHONE))
        assertEquals(UiText.Plain(message), vm.uiState.value.generalError)
    }

    @Test
    fun locationsLoadedOnStart() {
        assertEquals(1, vm.locations.value.items.size)
    }
}
