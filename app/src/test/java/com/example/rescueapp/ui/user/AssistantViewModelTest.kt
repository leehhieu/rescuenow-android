package com.example.rescueapp.ui.user

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.request.AssistantAction
import com.example.rescueapp.core.network.dto.request.ChatRole
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeLocationRepository
import com.example.rescueapp.testing.FakeRequestRepository
import com.example.rescueapp.testing.InMemorySelectedLocationStore
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.chatResponse
import com.example.rescueapp.testing.match
import com.example.rescueapp.ui.user.assistant.AssistantEvent
import com.example.rescueapp.ui.user.assistant.AssistantViewModel
import com.example.rescueapp.ui.user.create.AssistantPrefill
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-17 trên app — gửi, chặn gửi trùng, lỗi mạng + thử lại, cắt 10 tin, mở form điền sẵn, giữ qua xoay màn. */
class AssistantViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRequestRepository()
    private val bachKhoa = LocationDto("BACH_KHOA", "ĐH Bách khoa Hà Nội, Q. Hai Bà Trưng", 21.0050, 105.8430)
    private val hoanKiem = LocationDto("HOAN_KIEM", "Hồ Hoàn Kiếm", 21.0285, 105.8522)
    private val locationStore = InMemorySelectedLocationStore("HOAN_KIEM")
    private val json = Json { ignoreUnknownKeys = true }

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = AssistantViewModel(
        handle, repository, FakeLocationRepository(AppResult.Success(listOf(bachKhoa, hoanKiem))), locationStore, json,
    )

    @Test
    fun usesRememberedLocation_andMotorbikeByDefault() {
        val state = viewModel().uiState.value
        assertEquals("HOAN_KIEM", state.locationId)
        assertEquals(VehicleType.MOTORBIKE, state.vehicleType)
    }

    /** QA-04: chưa chọn vị trí thì để trống như trang chủ, bấm gửi mới nhắc; chọn xong thì hết lỗi và gửi được. */
    @Test
    fun noRememberedLocation_asksToPick_beforeSending() = runTest {
        locationStore.clear()
        val vm = viewModel()
        assertNull(vm.uiState.value.locationId)

        vm.sendSuggestion("Xe thủng lốp")
        assertEquals(UiText.Res(R.string.assistant_pick_location), vm.uiState.value.inputError)
        assertTrue(repository.chatCalls.isEmpty())

        vm.setLocation(bachKhoa)
        assertNull(vm.uiState.value.inputError)
        vm.sendSuggestion("Xe thủng lốp")
        assertEquals(bachKhoa.lat, repository.chatCalls.single().lat, 0.0)
    }

    @Test
    fun send_appendsUserAndAssistantBubbles_withVehicleAndLocation() {
        val vm = viewModel()
        vm.setVehicleType(VehicleType.CAR)
        vm.setInput("  Ô tô bị xịt lốp trên cao tốc  ")

        vm.send()

        val state = vm.uiState.value
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), state.messages.map { it.role })
        assertEquals("Ô tô bị xịt lốp trên cao tốc", state.messages.first().text)
        assertEquals("", state.input)
        val sent = repository.chatCalls.single()
        assertEquals(VehicleType.CAR, sent.vehicleType)
        assertEquals(hoanKiem.lat, sent.lat, 0.0)
        assertEquals(1, state.messages.last().companies.size)
    }

    @Test
    fun emptyInput_showsError_andDoesNotCall() {
        val vm = viewModel()
        vm.setInput("   ")
        vm.send()
        assertEquals(UiText.Res(R.string.assistant_input_empty), vm.uiState.value.inputError)
        assertTrue(repository.chatCalls.isEmpty())
    }

    @Test
    fun whileWaiting_secondSendIsBlocked() = runTest {
        val gate = CompletableDeferred<Unit>()
        val slowRepository = object : com.example.rescueapp.data.repository.RequestRepository by repository {
            override suspend fun chat(request: com.example.rescueapp.core.network.dto.request.ChatRequest) =
                gate.await().let { repository.chat(request) }
        }
        val vm = AssistantViewModel(SavedStateHandle(), slowRepository,
            FakeLocationRepository(AppResult.Success(listOf(bachKhoa))), InMemorySelectedLocationStore("BACH_KHOA"), json)

        vm.sendSuggestion("Xe thủng lốp")
        assertTrue(vm.uiState.value.isSending)
        vm.sendSuggestion("Hết xăng")
        vm.setInput("abc")
        assertFalse(vm.uiState.value.canSend)

        gate.complete(Unit)
        assertEquals(1, repository.chatCalls.size)
        assertEquals(2, vm.uiState.value.messages.size)
        assertFalse(vm.uiState.value.isSending)
    }

    @Test
    fun networkError_showsRetry_andRetryResendsWithoutDuplicatingMessage() {
        repository.chatResults += AppResult.Failure(AppError("NETWORK", UiText.Plain("Không kết nối được máy chủ")))
        val vm = viewModel()

        vm.sendSuggestion("Xe không nổ máy")

        assertEquals(UiText.Plain("Không kết nối được máy chủ"), vm.uiState.value.sendError)
        assertEquals(1, vm.uiState.value.messages.size)

        vm.retry()

        val state = vm.uiState.value
        assertNull(state.sendError)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), state.messages.map { it.role })
        assertEquals(2, repository.chatCalls.size)
        assertEquals(1, repository.chatCalls.last().messages.size)
    }

    @Test
    fun onlyTheLastTenMessagesAreSent_endingWithTheUser() {
        val vm = viewModel()
        repeat(7) { vm.sendSuggestion("tin $it") }   // 14 tin trong lịch sử

        val last = repository.chatCalls.last().messages
        // Lịch sử 13 tin trước khi gửi lượt 7 → gửi 10 tin gần nhất (tin đầu là lời đáp, server bỏ qua)
        assertEquals(AssistantViewModel.MAX_MESSAGES, last.size)
        assertEquals(ChatRole.USER, last.last().role)
        assertEquals("tin 6", last.last().text)
        assertEquals(14, vm.uiState.value.messages.size)
    }

    /** QA-08: server hỏi thêm vì tin quá ngắn (không gọi LLM) thì không hiện nhãn "AI không khả dụng". */
    @Test
    fun ruleAnswerWithoutBasicMode_hasNoBasicModeLabel() {
        repository.chatResults += AppResult.Success(chatResponse(source = AiSource.RULE, basicMode = false,
            actions = listOf(AssistantAction.ASK_MORE), companies = emptyList()))
        val vm = viewModel()
        vm.sendSuggestion("ab")
        assertFalse(vm.uiState.value.messages.last().isBasicMode)
    }

    @Test
    fun basicModeAndEmergencyFlags_comeFromTheResponse() {
        repository.chatResults += AppResult.Success(chatResponse(source = AiSource.RULE,
            actions = listOf(AssistantAction.CALL_EMERGENCY, AssistantAction.SHOW_COMPANIES)))
        val vm = viewModel()
        vm.sendSuggestion("Xe bốc khói")
        val answer = vm.uiState.value.messages.last()
        assertTrue(answer.isBasicMode)
        assertTrue(answer.showEmergency)
    }

    @Test
    fun requestCompany_opensFormWithPrefillFromThatAnswer() = runTest {
        val vm = viewModel()
        vm.sendSuggestion("Xe máy thủng lốp")
        vm.sendSuggestion("Ở cổng trường")
        val firstAnswer = vm.uiState.value.messages[1]

        vm.requestCompany(firstAnswer, match(3))

        val event = vm.events.first() as AssistantEvent.OpenForm
        assertEquals(3L, event.companyId)
        val prefill = json.decodeFromString(AssistantPrefill.serializer(), event.prefillJson)
        assertEquals(201L, prefill.classificationId)
        assertEquals(IncidentCategory.TIRE, prefill.category)
        assertEquals(ServiceCode.TIRE_REPAIR, prefill.serviceCode)
        assertEquals("Xe máy thủng lốp", prefill.description)   // chỉ tin tới lời đáp đã chọn
        assertEquals("HOAN_KIEM", prefill.locationId)
    }

    @Test
    fun history_survivesRecreation() {
        val handle = SavedStateHandle()
        val vm = viewModel(handle)
        vm.setVehicleType(VehicleType.CAR)
        vm.sendSuggestion("Hết xăng")

        val restored = viewModel(handle).uiState.value

        assertEquals(2, restored.messages.size)
        assertEquals(VehicleType.CAR, restored.vehicleType)
        assertEquals(1, restored.messages.last().companies.size)
    }

    @Test
    fun describe_joinsUserMessages_andCapsLength() {
        val vm = viewModel()
        vm.sendSuggestion("x".repeat(500))
        vm.sendSuggestion("y".repeat(500))
        vm.sendSuggestion("z".repeat(500))
        assertEquals(1000, AssistantViewModel.describe(vm.uiState.value.messages).length)
    }
}
