package com.example.rescueapp.core.network.dto

import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Role
import kotlinx.serialization.Serializable

/** Thân lỗi chung của server (Plan/02-api.md mục 2). */
@Serializable
data class ErrorBody(
    val code: String = "",
    val message: String = "",
    val details: Map<String, String>? = null,
)

/** `UserDto` (Plan/02-api.md mục 5.2) — ba trường `company*` là `null` với USER / ADMIN. */
@Serializable
data class UserDto(
    val id: Long,
    val fullName: String,
    val phone: String,
    val email: String? = null,
    val role: Role,
    val status: AccountStatus,
    val companyId: Long? = null,
    val companyName: String? = null,
    val companyStatus: CompanyStatus? = null,
    val companyStatusNote: String? = null,
)

/** Điểm mẫu — vị trí giả lập (ADR-006). */
@Serializable
data class LocationDto(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
)
