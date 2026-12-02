package com.example.rescueapp.core.network.api

import com.example.rescueapp.core.network.dto.CompanyRegistrationRequest
import com.example.rescueapp.core.network.dto.CompanyRegistrationResponse
import com.example.rescueapp.core.network.dto.LoginRequest
import com.example.rescueapp.core.network.dto.LoginResponse
import com.example.rescueapp.core.network.dto.RegisterUserRequest
import com.example.rescueapp.core.network.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.POST

/** Endpoint công khai: đăng nhập, đăng ký (UC-01, UC-02). */
interface AuthApi {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterUserRequest): UserDto

    @POST("api/companies/register")
    suspend fun registerCompany(@Body body: CompanyRegistrationRequest): CompanyRegistrationResponse
}
