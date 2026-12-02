package com.example.rescueapp.ui.user

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeLocationRepository
import com.example.rescueapp.testing.FakeRequestRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.classification
import com.example.rescueapp.testing.detail
import com.example.rescueapp.ui.user.create.CreateRequestEvent
import com.example.rescueapp.ui.user.create.CreateRequestViewModel
import com.example.rescueapp.ui.user.create.CreateStep
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-10/11/12 trên app — BR-09, BR-10, human-in-the-loop. */
class CreateRequestViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRequestRepository()
    private val bachKhoa = LocationDto("BACH_KHOA", "ĐH Bách khoa Hà Nội, Q. Hai Bà Trưng", 21.0050, 105.8430)

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = CreateRequestViewModel(
        handle, repository, FakeLocationRepository(AppResult.Success(listOf(bachKhoa))), Json { ignoreUnknownKeys = true },
    )

    private fun CreateRequestViewModel.describe(text: String = "Xe máy bị thủng lốp trước cổng trường") {
        setVehicleType(VehicleType.MOTORBIKE)
        setDescription(text)
        setLocation(bachKhoa)
    }

    @Test
    fun shortDescription_showsFieldError_andDoesNotClassify() {
        val vm = viewModel()
        vm.describe("thủng lốp")   // 9 ký tự

        vm.analyze()

        assertEquals(UiText.Res(R.string.validation_description), vm.uiState.value.descriptionError)
        assertTrue(repository.classifyCalls.isEmpty())
        assertEquals(CreateStep.DESCRIBE, vm.uiState.value.step)
    }

    @Test
    fun confidentResult_prefillsCategoryUrgencyAndFirstService() {
        val vm = viewModel()
        vm.describe()

        vm.analyze()

        val state = vm.uiState.value
        assertEquals(CreateStep.ANALYZED, state.step)
        assertEquals(IncidentCategory.TIRE, state.category)
        assertEquals(Urgency.MEDIUM, state.urgency)
        assertEquals(ServiceCode.TIRE_REPAIR, state.service)
        assertFalse(state.isFallbackSource)
    }

    @Test
    fun lowConfidence_leavesCategoryEmpty_andBlocksNextStepUntilChosen_BR10() {
        repository.classifyResult = AppResult.Success(classification(confidence = 0.3, lowConfidence = true))
        val vm = viewModel()
        vm.describe()
        vm.analyze()
        assertNull(vm.uiState.value.category)
        assertTrue(vm.uiState.value.needsCategoryChoice)

        vm.findCompanies()

        assertEquals(CreateStep.ANALYZED, vm.uiState.value.step)
        assertEquals(UiText.Res(R.string.validation_category), vm.uiState.value.categoryError)
        assertTrue(repository.searchCalls.isEmpty())

        vm.setCategory(IncidentCategory.ENGINE)
        vm.findCompanies()

        assertEquals(CreateStep.CHOOSE, vm.uiState.value.step)
    }

    @Test
    fun criticalUrgency_requiresSafetyConfirmation_BR09() {
        repository.classifyResult = AppResult.Success(classification(IncidentCategory.ACCIDENT, Urgency.CRITICAL,
            services = listOf(ServiceCode.TOWING)))
        val vm = viewModel()
        vm.describe("Va chạm, có người bị thương chảy máu")
        vm.analyze()
        assertTrue(vm.uiState.value.showEmergencyBox)

        vm.findCompanies()
        assertEquals(CreateStep.ANALYZED, vm.uiState.value.step)
        assertEquals(UiText.Res(R.string.validation_safety_confirm), vm.uiState.value.safetyError)

        vm.confirmSafe()
        vm.findCompanies()
        assertEquals(CreateStep.CHOOSE, vm.uiState.value.step)
    }

    @Test
    fun lowerUrgencyFromCritical_hidesEmergencyBox_andReselectingCriticalNeedsConfirmAgain() {
        repository.classifyResult = AppResult.Success(classification(IncidentCategory.ACCIDENT, Urgency.CRITICAL))
        val vm = viewModel()
        vm.describe()
        vm.analyze()
        vm.confirmSafe()

        vm.setUrgency(Urgency.HIGH)
        assertFalse(vm.uiState.value.showEmergencyBox)

        vm.setUrgency(Urgency.CRITICAL)
        assertTrue(vm.uiState.value.needsSafetyConfirmation)
    }

    @Test
    fun ruleSource_setsFallbackFlag() {
        repository.classifyResult = AppResult.Success(classification(source = AiSource.RULE))
        val vm = viewModel()
        vm.describe()

        vm.analyze()

        assertTrue(vm.uiState.value.isFallbackSource)
    }

    @Test
    fun changingServiceOnChooseStep_searchesAgainWithNewService() {
        val vm = viewModel()
        vm.describe()
        vm.analyze()
        vm.findCompanies()
        assertEquals(ServiceCode.TIRE_REPAIR, repository.searchCalls.last().serviceCode)

        vm.setService(ServiceCode.TIRE_REPLACE)

        assertEquals(2, repository.searchCalls.size)
        assertEquals(ServiceCode.TIRE_REPLACE, repository.searchCalls.last().serviceCode)
        assertEquals(VehicleType.MOTORBIKE, repository.searchCalls.last().vehicleType)
        assertEquals(21.0050, repository.searchCalls.last().lat, 1e-9)
    }

    @Test
    fun submit_sendsUserChoices_notAiSuggestion_plusClassificationId() = runTest {
        val vm = viewModel()
        vm.describe()
        vm.analyze()
        vm.setCategory(IncidentCategory.ENGINE)   // người dùng sửa gợi ý TIRE
        vm.setUrgency(Urgency.HIGH)
        vm.findCompanies()
        vm.setService(ServiceCode.ONSITE_REPAIR)
        vm.selectCompany(3)

        vm.submit()

        val sent = repository.createCalls.single()
        assertEquals(101L, sent.classificationId)
        assertEquals(IncidentCategory.ENGINE, sent.category)
        assertEquals(Urgency.HIGH, sent.urgency)
        assertEquals(ServiceCode.ONSITE_REPAIR, sent.serviceCode)
        assertEquals(3L, sent.companyId)
        assertEquals("ĐH Bách khoa Hà Nội, Q. Hai Bà Trưng", sent.addressText)
        assertEquals(CreateRequestEvent.Submitted(55), vm.events.first())
    }

    @Test
    fun openRequestExists_showsDialog() {
        repository.createResult = AppResult.Failure(
            AppError(CreateRequestViewModel.OPEN_REQUEST_EXISTS, UiText.Plain("Bạn đang có một yêu cầu cứu hộ chưa kết thúc")),
        )
        val vm = viewModel()
        vm.describe()
        vm.analyze()
        vm.findCompanies()
        vm.selectCompany(3)

        vm.submit()

        assertTrue(vm.uiState.value.showOpenRequestDialog)
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test
    fun companyNotEligible_reloadsMatches_andClearsSelection() {
        repository.createResult = AppResult.Failure(
            AppError(CreateRequestViewModel.COMPANY_NOT_ELIGIBLE, UiText.Plain("Đơn vị này hiện không thể phục vụ")),
        )
        val vm = viewModel()
        vm.describe()
        vm.analyze()
        vm.findCompanies()
        vm.selectCompany(3)

        vm.submit()

        assertNull(vm.uiState.value.selectedCompanyId)
        assertEquals(2, repository.searchCalls.size)
    }

    @Test
    fun prefillFromExpiredRequest_fillsVehicleDescriptionLocation() {
        repository.detailResults += AppResult.Success(detail(id = 77, status = RequestStatus.EXPIRED))
        val vm = viewModel(SavedStateHandle(mapOf(CreateRequestViewModel.KEY_PREFILL_FROM to 77L)))

        val state = vm.uiState.value
        assertEquals(VehicleType.MOTORBIKE, state.vehicleType)
        assertEquals("Xe máy bị thủng lốp trước cổng trường", state.description)
        assertEquals("BACH_KHOA", state.locationId)
    }

    @Test
    fun enteredData_andStep_surviveProcessDeath() {
        val handle = SavedStateHandle()
        val first = viewModel(handle)
        first.describe()
        first.analyze()
        first.setCategory(IncidentCategory.ENGINE)

        val restored = viewModel(handle)

        assertEquals(CreateStep.ANALYZED, restored.uiState.value.step)
        assertEquals(IncidentCategory.ENGINE, restored.uiState.value.category)
        assertEquals(101L, restored.uiState.value.classification?.classificationId)
        assertEquals("BACH_KHOA", restored.uiState.value.locationId)
    }
}
