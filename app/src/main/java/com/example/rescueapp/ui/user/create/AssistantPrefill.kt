package com.example.rescueapp.ui.user.create

import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.request.ClassificationDto
import kotlinx.serialization.Serializable

/**
 * Dữ liệu trợ lý AI chuyển sang form tạo yêu cầu khi bấm "Gửi yêu cầu" trên thẻ công ty (đi qua tham số route dạng
 * JSON nên giữ được qua process death). Form điền sẵn nhưng người dùng vẫn xác nhận / sửa (human-in-the-loop).
 */
@Serializable
data class AssistantPrefill(
    val classificationId: Long,
    val vehicleType: VehicleType,
    val description: String,
    val locationId: String?,
    val category: IncidentCategory,
    val urgency: Urgency,
    val serviceCode: ServiceCode,
    val confidence: Double,
    val lowConfidence: Boolean,
    val source: AiSource,
) {
    /** Dạng kết quả phân loại mà form đang dùng (bước "kết quả phân tích"). */
    fun toClassification() = ClassificationDto(
        classificationId = classificationId, category = category, urgency = urgency,
        suggestedServices = listOf(serviceCode), confidence = confidence, lowConfidence = lowConfidence,
        explanation = "", source = source,
    )
}
