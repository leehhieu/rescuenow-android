package com.example.rescueapp.core.network.dto.admin

import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.model.AiSource
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.model.ServiceCode
import kotlinx.serialization.Serializable

// DTO phía quản trị — khớp Plan/02-api.md mục 5.5.

@Serializable
data class AdminCompanyDto(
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
    val createdAt: String,
    val accountName: String? = null,
    val accountPhone: String? = null,
)

@Serializable
data class AdminUserDto(
    val id: Long,
    val fullName: String,
    val phone: String,
    val email: String? = null,
    val role: Role,
    val status: AccountStatus,
    val createdAt: String,
    val companyName: String? = null,
)

@Serializable
data class AdminReviewDto(
    val id: Long,
    val requestId: Long,
    val companyName: String,
    val userName: String,
    val rating: Int,
    val comment: String? = null,
    val hidden: Boolean,
    val createdAt: String,
)

@Serializable
data class AdminNoteRequest(val note: String)

/** Thống kê hệ thống (UC-43); tỉ lệ / trung bình là null khi chưa có dữ liệu. */
@Serializable
data class AdminStatsDto(
    val requestsByStatus: Map<RequestStatus, Long> = emptyMap(),
    val requestsByService: Map<ServiceCode, Long> = emptyMap(),
    val acceptanceRate: Double? = null,
    val expiredRate: Double? = null,
    val avgResponseMinutes: Double? = null,
    val avgRating: Double? = null,
    val reviewCount: Long = 0,
    val usersByRole: Map<Role, Long> = emptyMap(),
    val companiesByStatus: Map<CompanyStatus, Long> = emptyMap(),
)

/** Chỉ số vận hành của AI (UC-44). `fallbackReasons` chỉ có lý do đã xảy ra (tên enum FallbackReason). */
@Serializable
data class AiMetricsDto(
    val totalClassifications: Long = 0,
    val bySource: Map<AiSource, Long> = emptyMap(),
    val fallbackRate: Double? = null,
    val fallbackReasons: Map<String, Long> = emptyMap(),
    val avgLatencyMs: Long? = null,
    val p95LatencyMs: Long? = null,
    val lowConfidenceRate: Double? = null,
    val requestsWithAi: Long = 0,
    val correctionRate: Double? = null,
    // P16 — trợ lý AI (UC-17) và kết quả eval offline
    val chatTurns: Long = 0,
    val requestsFromChat: Long = 0,
    val chatToRequestRate: Double? = null,
    val serviceKeptRate: Double? = null,
    val offlineCategoryAccuracy: Double? = null,
    val offlineCriticalRecall: Double? = null,
    val offlineEvalNote: String? = null,
)
