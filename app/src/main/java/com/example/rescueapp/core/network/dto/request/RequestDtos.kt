package com.example.rescueapp.core.network.dto.request

import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.RescueVehicleKind
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import kotlinx.serialization.Serializable

// DTO phía người dùng — khớp Plan/02-api.md mục 5.3. Thời gian là chuỗi ISO-8601 UTC, tiền là VND.

@Serializable
data class ClassifyRequest(val description: String, val vehicleType: VehicleType)

/** Kết quả AI — chỉ là gợi ý; người dùng xác nhận / sửa trước khi gửi (human-in-the-loop). */
@Serializable
data class ClassificationDto(
    val classificationId: Long,
    val category: IncidentCategory,
    val urgency: Urgency,
    val suggestedServices: List<ServiceCode> = emptyList(),
    val confidence: Double,
    val lowConfidence: Boolean,
    val explanation: String = "",
    val source: AiSource,
)

@Serializable
data class MatchRequest(
    val serviceCode: ServiceCode,
    val vehicleType: VehicleType,
    val lat: Double,
    val lng: Double,
)

@Serializable
data class MatchDto(
    val companyId: Long,
    val companyName: String,
    val companyPhone: String,
    val distanceKm: Double,
    val etaMinutes: Int,
    val estimatedPrice: Long,
    val ratingAvg: Double,
    val ratingCount: Int,
    val score: Double,
    val reasons: List<String> = emptyList(),
)

/** Thân `POST /api/requests` — không có khoảng cách / giá / ETA (server tự tính). */
@Serializable
data class CreateRescueRequest(
    val classificationId: Long,
    val vehicleType: VehicleType,
    val description: String,
    val lat: Double,
    val lng: Double,
    val addressText: String,
    val category: IncidentCategory,
    val urgency: Urgency,
    val serviceCode: ServiceCode,
    val companyId: Long,
)

@Serializable
data class CancelRequest(val reason: String?)

@Serializable
data class ReviewRequest(val rating: Int, val comment: String?)

@Serializable
data class ReviewDto(val id: Long, val rating: Int, val comment: String? = null, val createdAt: String)

@Serializable
data class RequestSummaryDto(
    val id: Long,
    val status: RequestStatus,
    val createdAt: String,
    val serviceCode: ServiceCode,
    val category: IncidentCategory,
    val companyName: String,
    val addressText: String,
    val price: Long,
)

@Serializable
data class AiInfoDto(
    val category: IncidentCategory,
    val urgency: Urgency,
    val confidence: Double,
    val source: AiSource,
)

@Serializable
data class CompanyInfoDto(val id: Long, val name: String, val phone: String, val address: String)

@Serializable
data class AssignmentDto(
    val vehiclePlate: String,
    val vehicleKind: RescueVehicleKind,
    val staffName: String,
    val acceptedAt: String,
)

/** `actorRole` = USER / COMPANY / ADMIN / SYSTEM (job hết hạn). */
@Serializable
data class TimelineEntryDto(
    val fromStatus: RequestStatus? = null,
    val toStatus: RequestStatus,
    val at: String,
    val actorRole: String,
    val note: String? = null,
)

@Serializable
data class RequestDetailDto(
    val id: Long,
    val status: RequestStatus,
    val createdAt: String,
    val updatedAt: String,
    val vehicleType: VehicleType,
    val description: String,
    val addressText: String,
    val lat: Double,
    val lng: Double,
    val category: IncidentCategory,
    val urgency: Urgency,
    val serviceCode: ServiceCode,
    val ai: AiInfoDto? = null,
    val company: CompanyInfoDto,
    val assignment: AssignmentDto? = null,
    val distanceKm: Double,
    val etaMinutes: Int,
    val expectedArrivalAt: String? = null,
    val estimatedPrice: Long,
    val finalPrice: Long? = null,
    val timeline: List<TimelineEntryDto> = emptyList(),
    val review: ReviewDto? = null,
    val canCancel: Boolean = false,
    val canReview: Boolean = false,
)
