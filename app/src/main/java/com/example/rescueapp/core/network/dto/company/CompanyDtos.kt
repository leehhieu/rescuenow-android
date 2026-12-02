package com.example.rescueapp.core.network.dto.company

import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.RescueVehicleKind
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.request.AiInfoDto
import com.example.rescueapp.core.network.dto.request.AssignmentDto
import com.example.rescueapp.core.network.dto.request.ReviewDto
import com.example.rescueapp.core.network.dto.request.TimelineEntryDto
import kotlinx.serialization.Serializable

// DTO phía công ty — khớp Plan/02-api.md mục 5.4.

@Serializable
data class CompanyProfileDto(
    val id: Long,
    val name: String,
    val licenseNo: String,
    val address: String,
    val phone: String,
    val lat: Double,
    val lng: Double,
    val serviceRadiusKm: Double,
    val status: CompanyStatus,
    val statusNote: String? = null,
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
)

@Serializable
data class CompanyProfileUpdateRequest(
    val name: String,
    val address: String,
    val phone: String,
    val lat: Double,
    val lng: Double,
    val serviceRadiusKm: Double,
)

@Serializable
data class OfferedServiceDto(
    val id: Long,
    val serviceCode: ServiceCode,
    val vehicleType: VehicleType,
    val basePrice: Long,
    val pricePerKm: Long,
    val active: Boolean,
)

@Serializable
data class OfferedServiceRequest(
    val serviceCode: ServiceCode,
    val vehicleType: VehicleType,
    val basePrice: Long,
    val pricePerKm: Long,
    val active: Boolean,
)

/** Trạng thái xe: người dùng chỉ đặt được AVAILABLE / MAINTENANCE; BUSY do hệ thống đặt khi nhận yêu cầu. */
@Serializable
enum class RescueVehicleStatus { AVAILABLE, BUSY, MAINTENANCE }

@Serializable
data class VehicleDto(
    val id: Long,
    val plateNo: String,
    val vehicleKind: RescueVehicleKind,
    val equipment: String? = null,
    val status: RescueVehicleStatus,
)

@Serializable
data class VehicleRequest(
    val plateNo: String,
    val vehicleKind: RescueVehicleKind,
    val equipment: String?,
    val status: RescueVehicleStatus,
)

@Serializable
data class CompanyRequestSummaryDto(
    val id: Long,
    val status: RequestStatus,
    val createdAt: String,
    val serviceCode: ServiceCode,
    val vehicleType: VehicleType,
    val category: IncidentCategory,
    val urgency: Urgency,
    val addressText: String,
    val distanceKm: Double,
    val estimatedPrice: Long,
)

@Serializable
data class CustomerDto(val fullName: String, val phone: String)

/** Chi tiết yêu cầu cho công ty — `customer` là null khi công ty chưa từng nhận (tối thiểu hoá dữ liệu cá nhân). */
@Serializable
data class CompanyRequestDetailDto(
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
    val customer: CustomerDto? = null,
    val assignment: AssignmentDto? = null,
    val distanceKm: Double,
    val etaMinutes: Int,
    val expectedArrivalAt: String? = null,
    val estimatedPrice: Long,
    val finalPrice: Long? = null,
    val timeline: List<TimelineEntryDto> = emptyList(),
    val review: ReviewDto? = null,
)

@Serializable
data class AcceptRequestBody(val vehicleId: Long, val staffName: String, val etaMinutes: Int?)

@Serializable
data class CompleteRequestBody(val finalPrice: Long, val note: String?)

/** Thống kê công ty (UC-33). Tỉ lệ / trung bình là null khi chưa có dữ liệu. */
@Serializable
data class CompanyStatsDto(
    val totalRequests: Long,
    val byStatus: Map<RequestStatus, Long> = emptyMap(),
    val acceptanceRate: Double? = null,
    val avgResponseMinutes: Double? = null,
    val revenue: Long = 0,
    val ratingAvg: Double? = null,
    val ratingCount: Long = 0,
    val recentReviews: List<ReviewDto> = emptyList(),
)
