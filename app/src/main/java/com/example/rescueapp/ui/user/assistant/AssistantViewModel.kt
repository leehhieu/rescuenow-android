package com.example.rescueapp.ui.user.assistant

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.R
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.request.AssistantAction
import com.example.rescueapp.core.network.dto.request.ChatMessageDto
import com.example.rescueapp.core.network.dto.request.ChatRequest
import com.example.rescueapp.core.network.dto.request.ChatResponse
import com.example.rescueapp.core.network.dto.request.ChatRole
import com.example.rescueapp.core.network.dto.request.MatchDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.core.session.SelectedLocationStore
import com.example.rescueapp.data.repository.LocationRepository
import com.example.rescueapp.data.repository.RequestRepository
import com.example.rescueapp.ui.user.create.AssistantPrefill
import com.example.rescueapp.ui.user.create.CreateRequestViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * UC-17 — trò chuyện với trợ lý AI. Lịch sử chỉ nằm trên app (ViewModel + [SavedStateHandle], giữ qua xoay màn và
 * process death); mỗi lượt gửi tối đa [MAX_MESSAGES] tin gần nhất kèm loại xe và điểm mẫu đã chọn. Trợ lý không bao giờ
 * tự tạo yêu cầu: bấm "Gửi yêu cầu" trên thẻ công ty mở form điền sẵn để người dùng xác nhận (human-in-the-loop).
 */
@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val requestRepository: RequestRepository,
    private val locationRepository: LocationRepository,
    private val locationStore: SelectedLocationStore,
    private val json: Json,
) : ViewModel() {

    private val _uiState = MutableStateFlow(restore())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val _events = Channel<AssistantEvent>(Channel.BUFFERED)
    val events: Flow<AssistantEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            loadLocations()
            if (_uiState.value.locationId == null) {
                // Chưa chọn thì để trống, không tự lấy một điểm: đội cứu hộ có thể tới sai chỗ (QA-04)
                val saved = locationStore.selectedLocationId.first()
                val id = _uiState.value.locations.firstOrNull { it.id == saved }?.id
                if (id != null) edit { it.copy(locationId = id) }
            }
        }
    }

    fun setInput(text: String) = _uiState.update { it.copy(input = text.take(MAX_TEXT), inputError = null) }

    fun setVehicleType(type: VehicleType) = edit { it.copy(vehicleType = type) }

    fun setLocation(location: LocationDto) {
        edit { it.copy(locationId = location.id, inputError = null) }
        viewModelScope.launch { locationStore.select(location.id) }
    }

    fun retryLocations() {
        viewModelScope.launch { loadLocations() }
    }

    /** Gửi nội dung ô nhập. */
    fun send() {
        val text = _uiState.value.input.trim()
        if (text.isEmpty()) {
            _uiState.update { it.copy(inputError = UiText.Res(R.string.assistant_input_empty)) }
            return
        }
        sendText(text)
    }

    /** Bấm một gợi ý nhanh ("Xe thủng lốp"…). */
    fun sendSuggestion(text: String) = sendText(text)

    private fun sendText(text: String) {
        val state = _uiState.value
        if (state.isSending) return   // chặn gửi trùng khi đang chờ trả lời
        if (state.location == null) {
            _uiState.update { it.copy(inputError = UiText.Res(R.string.assistant_pick_location)) }
            return
        }
        val user = ChatItem(nextId(state), ChatRole.USER, text.take(MAX_TEXT))
        edit { it.copy(messages = it.messages + user, input = "", inputError = null, sendError = null) }
        request()
    }

    /** Gửi lại lượt vừa lỗi (tin của người dùng đã nằm cuối danh sách, không thêm lần nữa). */
    fun retry() {
        val state = _uiState.value
        if (state.isSending || state.sendError == null) return
        if (state.messages.lastOrNull()?.role != ChatRole.USER) return
        _uiState.update { it.copy(sendError = null) }
        request()
    }

    private fun request() {
        val state = _uiState.value
        val location = state.location ?: return
        val history = state.messages.takeLast(MAX_MESSAGES).map { ChatMessageDto(it.role, it.text) }
        _uiState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            when (val result = requestRepository.chat(
                ChatRequest(history, state.vehicleType, location.lat, location.lng),
            )) {
                is AppResult.Success -> edit {
                    val answer = ChatItem(nextId(it), ChatRole.ASSISTANT, result.data.reply, result.data)
                    it.copy(isSending = false, messages = it.messages + answer)
                }
                is AppResult.Failure -> _uiState.update { it.copy(isSending = false, sendError = result.error.message) }
            }
        }
    }

    /** "Gửi yêu cầu" trên thẻ công ty của một lời đáp → form điền sẵn theo gợi ý của lời đáp đó. */
    fun requestCompany(item: ChatItem, company: MatchDto) {
        val response = item.response ?: return
        val suggestion = response.suggestion ?: return
        val classificationId = response.classificationId ?: return
        val state = _uiState.value
        val prefill = AssistantPrefill(
            classificationId = classificationId,
            vehicleType = suggestion.vehicleType,
            description = describe(state.messages.takeWhile { it.id <= item.id }),
            locationId = state.locationId,
            category = suggestion.category,
            urgency = suggestion.urgency,
            serviceCode = suggestion.serviceCode,
            confidence = suggestion.confidence,
            lowConfidence = suggestion.lowConfidence,
            source = response.source,
        )
        viewModelScope.launch {
            _events.send(
                AssistantEvent.OpenForm(company.companyId, json.encodeToString(AssistantPrefill.serializer(), prefill)),
            )
        }
    }

    /** Bắt đầu cuộc trò chuyện mới. */
    fun clear() = edit { it.copy(messages = emptyList(), sendError = null, input = "") }

    // ---- Nội bộ ----

    private suspend fun loadLocations() {
        _uiState.update { it.copy(locationsLoading = true, locationsError = null) }
        when (val result = locationRepository.locations()) {
            is AppResult.Success -> _uiState.update { it.copy(locations = result.data, locationsLoading = false) }
            is AppResult.Failure -> _uiState.update {
                it.copy(locationsLoading = false, locationsError = result.error.message)
            }
        }
    }

    private fun edit(transform: (AssistantUiState) -> AssistantUiState) {
        _uiState.update(transform)
        val state = _uiState.value
        savedStateHandle[KEY_MESSAGES] = json.encodeToString(ListSerializer(ChatItem.serializer()), state.messages)
        savedStateHandle[KEY_VEHICLE] = state.vehicleType.name
        savedStateHandle[KEY_LOCATION] = state.locationId
    }

    private fun restore(): AssistantUiState {
        val messages = savedStateHandle.get<String>(KEY_MESSAGES)?.let {
            runCatching { json.decodeFromString(ListSerializer(ChatItem.serializer()), it) }.getOrNull()
        }.orEmpty()
        val vehicle = savedStateHandle.get<String>(KEY_VEHICLE)
            ?.let { runCatching { VehicleType.valueOf(it) }.getOrNull() } ?: VehicleType.MOTORBIKE
        return AssistantUiState(
            messages = messages,
            vehicleType = vehicle,
            locationId = savedStateHandle.get<String>(KEY_LOCATION),
        )
    }

    private fun nextId(state: AssistantUiState): Long = (state.messages.maxOfOrNull { it.id } ?: 0) + 1

    companion object {
        /** Bằng giới hạn của server (`ChatRequest.messages` ≤ 10). */
        const val MAX_MESSAGES = 10
        /** Bằng giới hạn của server (mỗi tin ≤ 500 ký tự). */
        const val MAX_TEXT = 500
        private const val KEY_MESSAGES = "messages"
        private const val KEY_VEHICLE = "vehicleType"
        private const val KEY_LOCATION = "locationId"

        /**
         * Mô tả sự cố điền sẵn cho form: nối các tin của người dùng (tới lời đáp đã chọn), cắt theo giới hạn mô tả
         * của form. Người dùng vẫn sửa được.
         */
        fun describe(messages: List<ChatItem>): String =
            messages.filter { it.role == ChatRole.USER }.joinToString(". ") { it.text.trim().trimEnd('.') }
                .take(CreateRequestViewModel.DESCRIPTION_MAX)
    }
}

/** Một bong bóng chat. Lời đáp của trợ lý giữ cả [response] để vẽ băng khẩn cấp, thẻ công ty, nguồn. */
@Serializable
data class ChatItem(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val response: ChatResponse? = null,
) {
    val isBasicMode: Boolean get() = response?.basicMode == true
    val showEmergency: Boolean get() = response?.actions?.contains(AssistantAction.CALL_EMERGENCY) == true
    val companies: List<MatchDto> get() = response?.companies.orEmpty()
}

sealed interface AssistantEvent {
    data class OpenForm(val companyId: Long, val prefillJson: String) : AssistantEvent
}

data class AssistantUiState(
    val messages: List<ChatItem> = emptyList(),
    val input: String = "",
    val inputError: UiText? = null,
    val vehicleType: VehicleType = VehicleType.MOTORBIKE,
    val locationId: String? = null,
    val locations: List<LocationDto> = emptyList(),
    val locationsLoading: Boolean = false,
    val locationsError: UiText? = null,
    val isSending: Boolean = false,
    /** Lượt cuối gửi lỗi (mất mạng…) — bong bóng lỗi có nút "Thử lại". */
    val sendError: UiText? = null,
) {
    val location: LocationDto? get() = locations.firstOrNull { it.id == locationId }
    val canSend: Boolean get() = !isSending && input.isNotBlank()
}
