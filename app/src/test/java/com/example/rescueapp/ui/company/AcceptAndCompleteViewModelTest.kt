package com.example.rescueapp.ui.company

import com.example.rescueapp.R
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeAuthRepository
import com.example.rescueapp.testing.FakeCompanyRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.ui.company.requests.AcceptRequestViewModel
import com.example.rescueapp.ui.company.requests.CompleteRequestViewModel
import com.example.rescueapp.ui.company.requests.SheetEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** `AcceptRequestViewModelTest` + `CompleteRequestViewModelTest` của Plan/11 mục 6 (UC-22, UC-24, BR-07). */
class AcceptAndCompleteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCompanyRepository()
    private val authRepository = FakeAuthRepository()

    private fun acceptVm() = AcceptRequestViewModel(repository, authRepository).apply { start(55, suggestedEta = 14) }

    @Test
    fun accept_prefillsSuggestedEta_andListsOnlyAvailableVehicles() {
        val vm = acceptVm()

        assertEquals("14", vm.uiState.value.eta)
        assertEquals(listOf(1L), vm.uiState.value.vehicles.map { it.id })   // bỏ xe BUSY và MAINTENANCE
    }

    @Test
    fun accept_missingVehicle_shortStaff_badEta_showFieldErrors_andDoNotCallApi() {
        val vm = acceptVm()
        vm.setStaffName("B")
        vm.setEta("181")

        vm.submit()

        val state = vm.uiState.value
        assertEquals(UiText.Res(R.string.validation_vehicle_select), state.vehicleError)
        assertEquals(UiText.Res(R.string.validation_staff_name), state.staffError)
        assertEquals(UiText.Res(R.string.validation_eta), state.etaError)
        assertTrue(repository.acceptCalls.isEmpty())

        vm.setEta("0")
        vm.submit()
        assertEquals(UiText.Res(R.string.validation_eta), vm.uiState.value.etaError)
    }

    @Test
    fun accept_success_sendsChoices_andEmitsDone() = runTest {
        val vm = acceptVm()
        vm.selectVehicle(1)
        vm.setStaffName("  Trần Văn Bình ")
        vm.setEta("20")

        vm.submit()

        assertEquals(Triple(1L, "Trần Văn Bình", 20), repository.acceptCalls.single())
        assertEquals(SheetEvent.Done, vm.events.first())
    }

    @Test
    fun accept_vehicleNotAvailable_reloadsVehicles_andClearsSelection() {
        repository.acceptResult = AppResult.Failure(AppError("VEHICLE_NOT_AVAILABLE", UiText.Plain("Xe đã chọn không sẵn sàng")))
        val vm = acceptVm()
        vm.selectVehicle(1)
        vm.setStaffName("Trần Văn Bình")

        vm.submit()

        assertEquals(2, repository.vehiclesCalls)
        assertNull(vm.uiState.value.vehicleId)
        assertEquals(UiText.Res(R.string.vehicle_not_available_reloaded), vm.uiState.value.message)
    }

    @Test
    fun accept_companyNotApproved_refreshesMe_andEmitsConflict() = runTest {
        repository.acceptResult = AppResult.Failure(AppError("COMPANY_NOT_APPROVED", UiText.Plain("Công ty chưa được duyệt")))
        val vm = acceptVm()
        vm.selectVehicle(1)
        vm.setStaffName("Trần Văn Bình")

        vm.submit()

        assertEquals(1, authRepository.refreshCalls)
        assertEquals(SheetEvent.Conflict(UiText.Res(R.string.company_not_approved_refreshed)), vm.events.first())
    }

    @Test
    fun complete_prefillsEstimatedPrice_andRejectsOutOfRange() {
        val vm = CompleteRequestViewModel(repository, authRepository).apply { start(55, estimatedPrice = 64_000) }
        assertEquals("64000", vm.uiState.value.finalPrice)

        vm.setFinalPrice("-1")
        vm.submit()
        assertEquals(UiText.Res(R.string.validation_final_price), vm.uiState.value.priceError)

        vm.setFinalPrice("50000001")
        vm.submit()
        assertEquals(UiText.Res(R.string.validation_final_price), vm.uiState.value.priceError)
        assertTrue(repository.completeCalls.isEmpty())
    }

    @Test
    fun complete_success_sendsPriceAndNote_andEmitsDone() = runTest {
        val vm = CompleteRequestViewModel(repository, authRepository).apply { start(55, estimatedPrice = 64_000) }
        vm.setFinalPrice("60000")
        vm.setNote(" Thu tiền mặt ")

        vm.submit()

        assertEquals(60_000L to "Thu tiền mặt", repository.completeCalls.single())
        assertEquals(SheetEvent.Done, vm.events.first())
    }
}
