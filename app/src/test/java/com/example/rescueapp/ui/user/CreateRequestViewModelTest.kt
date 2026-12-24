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
import com.example.rescueapp.testing.FakeCompanyDirectoryRepository
import com.example.rescueapp.testing.FakeLocationRepository
import com.example.rescueapp.testing.InMemorySelectedLocationStore
import com.example.rescueapp.testing.companyProfile
import com.example.rescueapp.testing.match
import com.example.rescueapp.testing.FakeRequestRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.detail
import com.example.rescueapp.ui.user.create.CreateRequestEvent
import com.example.rescueapp.ui.user.create.CreateRequestViewModel
import com.example.rescueapp.ui.user.create.AssistantPrefill
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-10/12 trên app — form một màn (P16), điền sẵn từ trợ lý AI, BR-09, BR-10, human-in-the-loop. */
class CreateRequestViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRequestRepository()
    private val bachKhoa = LocationDto("BACH_KHOA", "ĐH Bách khoa Hà Nội, Q. Hai Bà Trưng", 21.0050, 105.8430)

    private val directory = FakeCompanyDirectoryRepository()
    private val locationStore = InMemorySelectedLocationStore()

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = CreateRequestViewModel(
        handle, repository, FakeLocationRepository(AppResult.Success(listOf(bachKhoa))), directory, locationStore,
        Json { ignoreUnknownKeys = true },
    )

    private fun CreateRequestViewModel.describe(text: String = "Xe máy bị thủng lốp trước cổng trường") {
        setVehicleType(VehicleType.MOTORBIKE)
        setDescription(text)
        setLocation(bachKhoa)
    }

    /** Điền đủ form tự điền (không qua trợ lý): mô tả + loại sự cố TIRE → dịch vụ vá lốp chọn sẵn → tìm đơn vị. */
    private fun CreateRequestViewModel.fill(text: String = "Xe máy bị thủng lốp trước cổng trường") {
        describe(text)
        setCategory(IncidentCategory.TIRE)
    }

    private fun prefill(lowConfidence: Boolean = false, urgency: Urgency = Urgency.MEDIUM) = AssistantPrefill(
        classificationId = 201, vehicleType = VehicleType.MOTORBIKE, description = "Xe máy thủng lốp ở cổng trường",
        locationId = "BACH_KHOA", category = IncidentCategory.TIRE, urgency = urgency,
        serviceCode = ServiceCode.TIRE_REPAIR, confidence = if (lowConfidence) 0.4 else 0.9,
        lowConfidence = lowConfidence, source = AiSource.LLM,
    )

    private fun handleWith(prefill: AssistantPrefill, preferredCompany: Long? = null) = SavedStateHandle(buildMap {
        put(CreateRequestViewModel.KEY_ASSISTANT_PREFILL, Json.encodeToString(AssistantPrefill.serializer(), prefill))
        preferredCompany?.let { put(CreateRequestViewModel.KEY_PREFERRED_COMPANY, it) }
    })

    @Test
    fun emptyForm_submit_showsEveryFieldError_andSendsNothing() {
        val vm = viewModel()
        vm.setDescription("thủng lốp")   // 9 ký tự

        vm.submit()

        val state = vm.uiState.value
        assertEquals(UiText.Res(R.string.validation_vehicle_type), state.vehicleTypeError)
        assertEquals(UiText.Res(R.string.validation_description), state.descriptionError)
        assertEquals(UiText.Res(R.string.validation_location_incident), state.locationError)
        assertEquals(UiText.Res(R.string.validation_category), state.categoryError)
        assertEquals(UiText.Res(R.string.validation_service), state.serviceError)
        assertEquals(UiText.Res(R.string.validation_company), state.companyError)
        assertEquals(UiText.Res(R.string.create_fix_errors), state.generalError)
        assertTrue(repository.createCalls.isEmpty())
    }

    @Test
    fun choosingCategory_preselectsDefaultService_andSearchesCompanies() {
        val vm = viewModel()
        vm.describe()
        assertTrue(repository.searchCalls.isEmpty())   // chưa có dịch vụ → chưa tìm

        vm.setCategory(IncidentCategory.BATTERY)

        assertEquals(ServiceCode.JUMP_START, vm.uiState.value.service)
        assertEquals(ServiceCode.JUMP_START, repository.searchCalls.single().serviceCode)
        assertEquals(listOf(3L, 1L), vm.uiState.value.matches.map { it.companyId })
        // Đổi loại sau khi đã có dịch vụ thì không ghi đè lựa chọn dịch vụ
        vm.setCategory(IncidentCategory.ENGINE)
        assertEquals(ServiceCode.JUMP_START, vm.uiState.value.service)
    }

    @Test
    fun criticalUrgency_requiresSafetyConfirmation_BR09() {
        val vm = viewModel()
        vm.fill("Va chạm, có người bị thương chảy máu")
        vm.setUrgency(Urgency.CRITICAL)
        vm.selectCompany(3)
        assertTrue(vm.uiState.value.showEmergencyBox)

        vm.submit()
        assertEquals(UiText.Res(R.string.validation_safety_confirm), vm.uiState.value.safetyError)
        assertTrue(repository.createCalls.isEmpty())

        vm.confirmSafe()
        vm.submit()
        assertEquals(Urgency.CRITICAL, repository.createCalls.single().urgency)
    }

    @Test
    fun lowerUrgencyFromCritical_hidesEmergencyBox_andReselectingCriticalNeedsConfirmAgain() {
        val vm = viewModel()
        vm.setUrgency(Urgency.CRITICAL)
        vm.confirmSafe()

        vm.setUrgency(Urgency.HIGH)
        assertFalse(vm.uiState.value.showEmergencyBox)

        vm.setUrgency(Urgency.CRITICAL)
        assertTrue(vm.uiState.value.needsSafetyConfirmation)
    }

    @Test
    fun changingService_searchesAgainWithNewService() {
        val vm = viewModel()
        vm.fill()
        assertEquals(ServiceCode.TIRE_REPAIR, repository.searchCalls.last().serviceCode)

        vm.setService(ServiceCode.TIRE_REPLACE)

        assertEquals(2, repository.searchCalls.size)
        assertEquals(ServiceCode.TIRE_REPLACE, repository.searchCalls.last().serviceCode)
        assertEquals(VehicleType.MOTORBIKE, repository.searchCalls.last().vehicleType)
        assertEquals(21.0050, repository.searchCalls.last().lat, 1e-9)
    }

    @Test
    fun selfFilled_submit_sendsUserChoices_withoutClassificationId() = runTest {
        val vm = viewModel()
        vm.fill()
        vm.setCategory(IncidentCategory.ENGINE)
        vm.setUrgency(Urgency.HIGH)
        vm.setService(ServiceCode.ONSITE_REPAIR)
        vm.selectCompany(3)

        vm.submit()

        val sent = repository.createCalls.single()
        assertNull(sent.classificationId)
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
        vm.fill()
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
        vm.fill()
        vm.selectCompany(3)

        vm.submit()

        assertNull(vm.uiState.value.selectedCompanyId)
        assertEquals(2, repository.searchCalls.size)
        // Không có ô nào báo lỗi nhưng thông báo này vẫn phải giữ (chỉ "kiểm tra các ô" mới tự mất)
        assertEquals(UiText.Res(R.string.company_not_eligible_reload), vm.uiState.value.generalError)
    }

    @Test
    fun classificationInvalid_dropsAiReference_keepsFields() {
        repository.createResult = AppResult.Failure(
            AppError(CreateRequestViewModel.CLASSIFICATION_INVALID, UiText.Plain("Kết quả phân loại không hợp lệ")),
        )
        val vm = viewModel(handleWith(prefill()))
        vm.selectCompany(3)

        vm.submit()

        val state = vm.uiState.value
        assertNull(state.aiSuggestion)
        assertEquals(IncidentCategory.TIRE, state.category)
        assertEquals(UiText.Res(R.string.classification_invalid_back), state.generalError)
        repository.createResult = AppResult.Success(detail())
        vm.submit()
        assertNull(repository.createCalls.last().classificationId)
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
    fun enteredData_surviveProcessDeath() {
        val handle = SavedStateHandle()
        val first = viewModel(handle)
        first.fill()
        first.setCategory(IncidentCategory.ENGINE)
        first.selectCompany(3)

        val restored = viewModel(handle)

        assertEquals(IncidentCategory.ENGINE, restored.uiState.value.category)
        assertEquals(ServiceCode.TIRE_REPAIR, restored.uiState.value.service)
        assertEquals("BACH_KHOA", restored.uiState.value.locationId)
        assertEquals(3L, restored.uiState.value.selectedCompanyId)
    }

    // ---- UC-18: vị trí nhớ từ trang chủ, công ty chọn sẵn từ hồ sơ ----

    @Test
    fun savedLocation_prefillsForm_andChangingLocationIsRemembered() = runTest {
        locationStore.select("BACH_KHOA")
        val vm = viewModel()
        assertEquals("BACH_KHOA", vm.uiState.value.locationId)

        val other = InMemorySelectedLocationStore()
        val fresh = CreateRequestViewModel(SavedStateHandle(), repository,
            FakeLocationRepository(AppResult.Success(listOf(bachKhoa))), directory, other, Json)
        assertNull(fresh.uiState.value.locationId)
        fresh.setLocation(bachKhoa)
        assertEquals("BACH_KHOA", other.selectedLocationId.first())
    }

    @Test
    fun preferredCompany_offeredAndSelectable_isPinnedFirstAndPreselected() {
        // Công ty 7 chỉ bán thay lốp xe máy
        val vm = viewModel(SavedStateHandle(mapOf(CreateRequestViewModel.KEY_PREFERRED_COMPANY to 7L)))
        vm.describe()
        vm.setService(ServiceCode.TIRE_REPLACE)

        val state = vm.uiState.value
        assertEquals(listOf(7L, 3L, 1L), state.matches.map { it.companyId })
        assertEquals(7L, state.selectedCompanyId)
        assertEquals(139_000L, state.selectedMatch?.estimatedPrice)
        assertNull(state.preferredNotice)
    }

    /** QA-02: lỗi "chọn đơn vị" từ lần Gửi trước phải mất khi app tự chọn sẵn công ty sau lần tìm mới. */
    @Test
    fun preferredCompany_autoSelectedAfterFailedSubmit_clearsCompanyAndGeneralError() {
        val vm = viewModel(SavedStateHandle(mapOf(CreateRequestViewModel.KEY_PREFERRED_COMPANY to 7L)))
        vm.submit()
        assertEquals(UiText.Res(R.string.validation_company), vm.uiState.value.companyError)

        vm.describe()
        vm.setCategory(IncidentCategory.TIRE)       // dịch vụ vá lốp: công ty 7 không có → chưa chọn được
        assertEquals(UiText.Res(R.string.validation_company), vm.uiState.value.companyError)
        vm.setService(ServiceCode.TIRE_REPLACE)     // công ty 7 có thay lốp xe máy → chọn sẵn

        val state = vm.uiState.value
        assertEquals(7L, state.selectedCompanyId)
        assertNull(state.companyError)
        assertNull(state.generalError)
        assertFalse(state.hasErrors)
    }

    /** QA-02: dòng "kiểm tra các ô báo lỗi phía trên" chỉ còn khi vẫn còn ô báo lỗi. */
    @Test
    fun fixingEveryFieldAfterFailedSubmit_clearsFixErrorsMessage() {
        val vm = viewModel()
        vm.submit()

        vm.fill()
        assertEquals(UiText.Res(R.string.create_fix_errors), vm.uiState.value.generalError)   // còn lỗi công ty
        vm.selectCompany(3)

        assertNull(vm.uiState.value.companyError)
        assertNull(vm.uiState.value.generalError)
    }

    @Test
    fun preferredCompany_alreadyInSearchResults_keepsServerQuote() {
        directory.profileResult = AppResult.Success(companyProfile(id = 3, prices = listOf(
            com.example.rescueapp.core.network.dto.request.PriceDto(ServiceCode.TIRE_REPAIR, VehicleType.MOTORBIKE,
                45_000, 5_000, 64_000))))
        val vm = viewModel(SavedStateHandle(mapOf(CreateRequestViewModel.KEY_PREFERRED_COMPANY to 3L)))
        vm.fill()

        val state = vm.uiState.value
        assertEquals(listOf(3L, 1L), state.matches.map { it.companyId })
        assertEquals(match(3), state.matches.first())
        assertEquals(3L, state.selectedCompanyId)
    }

    @Test
    fun preferredCompany_withoutService_orUnavailable_showsNotice_andSelectsNothing() {
        directory.profileResult = AppResult.Success(companyProfile(hasAvailableVehicle = false))
        val vm = viewModel(SavedStateHandle(mapOf(CreateRequestViewModel.KEY_PREFERRED_COMPANY to 7L)))
        vm.describe()
        vm.setService(ServiceCode.TIRE_REPLACE)

        assertEquals(UiText.Res(R.string.create_preferred_unavailable, listOf("Cứu hộ 7")),
            vm.uiState.value.preferredNotice)
        assertNull(vm.uiState.value.selectedCompanyId)
        assertEquals(listOf(3L, 1L), vm.uiState.value.matches.map { it.companyId })

        directory.profileResult = AppResult.Success(companyProfile())
        vm.setService(ServiceCode.TIRE_REPAIR)   // công ty 7 không có vá lốp
        assertEquals(UiText.Res(R.string.create_preferred_not_offered, listOf("Cứu hộ 7")),
            vm.uiState.value.preferredNotice)
        assertNull(vm.uiState.value.selectedCompanyId)
    }

    @Test
    fun openedFromAssistant_prefillsForm_andSubmitsWithChatClassificationId() {
        directory.profileResult = AppResult.Success(companyProfile(id = 3, prices = listOf(
            com.example.rescueapp.core.network.dto.request.PriceDto(ServiceCode.TIRE_REPAIR, VehicleType.MOTORBIKE,
                45_000, 5_000, 64_000))))
        val handle = handleWith(prefill(), preferredCompany = 3L)
        val vm = viewModel(handle)

        val state = vm.uiState.value
        assertTrue(state.fromAssistant)
        assertEquals("Xe máy thủng lốp ở cổng trường", state.description)
        assertEquals(VehicleType.MOTORBIKE, state.vehicleType)
        assertEquals("BACH_KHOA", state.locationId)
        assertEquals(IncidentCategory.TIRE, state.category)
        assertEquals(ServiceCode.TIRE_REPAIR, state.service)
        assertEquals(3L, state.selectedCompanyId)   // công ty trên thẻ được chọn sẵn
        assertTrue(repository.chatCalls.isEmpty())

        vm.submit()

        assertEquals(201L, repository.createCalls.single().classificationId)
        // Khôi phục (xoay màn): không điền lại đè lên lựa chọn người dùng đã sửa
        vm.setUrgency(Urgency.HIGH)
        assertEquals(Urgency.HIGH, viewModel(handle).uiState.value.urgency)
    }

    @Test
    fun openedFromAssistant_lowConfidence_leavesCategoryEmpty_BR10() {
        val vm = viewModel(handleWith(prefill(lowConfidence = true)))

        assertNull(vm.uiState.value.category)
        assertTrue(vm.uiState.value.needsCategoryChoice)
        vm.selectCompany(3)
        vm.submit()
        assertEquals(UiText.Res(R.string.validation_category), vm.uiState.value.categoryError)
        assertTrue(repository.createCalls.isEmpty())
    }

    @Test
    fun openedFromAssistant_critical_stillNeedsSafetyConfirmation_BR09() {
        val vm = viewModel(handleWith(prefill(urgency = Urgency.CRITICAL)))
        vm.selectCompany(3)

        vm.submit()

        assertTrue(vm.uiState.value.needsSafetyConfirmation)
        assertTrue(repository.createCalls.isEmpty())
    }

    /** QA-05: báo BR-04 ngay khi mở form, trước khi người dùng điền. */
    @Test
    fun openRequestExists_isReportedWhenFormOpens() {
        repository.activeResult = AppResult.Success(detail())

        val vm = viewModel(SavedStateHandle(mapOf(CreateRequestViewModel.KEY_PREFERRED_COMPANY to 7L)))

        assertTrue(vm.uiState.value.showOpenRequestDialog)
        assertTrue(repository.createCalls.isEmpty())
    }

    @Test
    fun openRequestCheckFails_formStillUsable() {
        repository.activeResult = AppResult.Failure(AppError.network)

        val vm = viewModel()

        assertFalse(vm.uiState.value.showOpenRequestDialog)
        assertNull(vm.uiState.value.generalError)
    }

    /** "Xem yêu cầu" mở thẳng yêu cầu đang mở, không chỉ về trang chủ. */
    @Test
    fun viewOpenRequest_opensThatRequest() = runTest {
        repository.activeResult = AppResult.Success(detail(id = 42))
        val vm = viewModel()

        vm.viewOpenRequest()

        assertEquals(CreateRequestEvent.ViewOpenRequest(42), vm.events.first())
        assertFalse(vm.uiState.value.showOpenRequestDialog)
    }
}
