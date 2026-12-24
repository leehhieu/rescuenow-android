package com.example.rescueapp.core.network.dto.request

import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import kotlinx.serialization.Serializable

/** Trợ lý AI (UC-17, `POST /api/assistant/chat`) — Plan/02-api.md. */
@Serializable
enum class ChatRole { USER, ASSISTANT }

@Serializable
data class ChatMessageDto(val role: ChatRole, val text: String)

/** Cả lịch sử (≤ 10 tin, tin cuối là của người dùng) gửi mỗi lượt — server không lưu nguyên văn. */
@Serializable
data class ChatRequest(
    val messages: List<ChatMessageDto>,
    val vehicleType: VehicleType,
    val lat: Double,
    val lng: Double,
)

@Serializable
enum class AssistantAction { SHOW_COMPANIES, CALL_EMERGENCY, ASK_MORE }

/** Gợi ý phân loại của lượt chat — chỉ là gợi ý, người dùng xác nhận / sửa ở form (human-in-the-loop). */
@Serializable
data class SuggestionDto(
    val category: IncidentCategory,
    val urgency: Urgency,
    val serviceCode: ServiceCode,
    val vehicleType: VehicleType,
    val confidence: Double,
    val lowConfidence: Boolean,
)

@Serializable
data class SourceDto(val id: String, val title: String, val source: String)

@Serializable
data class ChatResponse(
    val reply: String,
    val source: AiSource,
    /** LLM lỗi / chưa cấu hình → hiện nhãn "chế độ cơ bản". */
    val basicMode: Boolean = false,
    val emergency: Boolean = false,
    val actions: List<AssistantAction> = emptyList(),
    val suggestion: SuggestionDto? = null,
    val companies: List<MatchDto> = emptyList(),
    val sources: List<SourceDto> = emptyList(),
    val classificationId: Long? = null,
)
