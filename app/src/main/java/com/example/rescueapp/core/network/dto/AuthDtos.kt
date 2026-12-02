package com.example.rescueapp.core.network.dto

import com.example.rescueapp.core.model.CompanyStatus
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(val phone: String, val password: String)

@Serializable
data class LoginResponse(val token: String, val expiresAt: String, val user: UserDto)

/** `POST /api/auth/register` và phần `account` của đăng ký công ty. */
@Serializable
data class RegisterUserRequest(
    val fullName: String,
    val phone: String,
    val email: String?,
    val password: String,
)

@Serializable
data class CompanyInfoRequest(
    val name: String,
    val licenseNo: String,
    val address: String,
    val phone: String,
    val lat: Double,
    val lng: Double,
    val serviceRadiusKm: Double,
)

@Serializable
data class CompanyRegistrationRequest(
    val account: RegisterUserRequest,
    val company: CompanyInfoRequest,
)

@Serializable
data class CompanyRegistrationResponse(
    val userId: Long,
    val companyId: Long,
    val companyStatus: CompanyStatus,
)
