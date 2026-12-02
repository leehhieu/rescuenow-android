package com.example.rescueapp.core.network.api

import com.example.rescueapp.core.network.dto.company.AcceptRequestBody
import com.example.rescueapp.core.network.dto.company.CompanyProfileDto
import com.example.rescueapp.core.network.dto.company.CompanyProfileUpdateRequest
import com.example.rescueapp.core.network.dto.company.CompanyRequestDetailDto
import com.example.rescueapp.core.network.dto.company.CompanyRequestSummaryDto
import com.example.rescueapp.core.network.dto.company.CompanyStatsDto
import com.example.rescueapp.core.network.dto.company.CompleteRequestBody
import com.example.rescueapp.core.network.dto.company.OfferedServiceDto
import com.example.rescueapp.core.network.dto.company.OfferedServiceRequest
import com.example.rescueapp.core.network.dto.company.VehicleDto
import com.example.rescueapp.core.network.dto.company.VehicleRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint của vai trò COMPANY (Plan/02-api.md mục 5.4). */
interface CompanyApi {

    @GET("api/company/profile")
    suspend fun profile(): CompanyProfileDto

    @PUT("api/company/profile")
    suspend fun updateProfile(@Body body: CompanyProfileUpdateRequest): CompanyProfileDto

    @GET("api/company/services")
    suspend fun services(): List<OfferedServiceDto>

    @POST("api/company/services")
    suspend fun createService(@Body body: OfferedServiceRequest): OfferedServiceDto

    @PUT("api/company/services/{id}")
    suspend fun updateService(@Path("id") id: Long, @Body body: OfferedServiceRequest): OfferedServiceDto

    @DELETE("api/company/services/{id}")
    suspend fun deleteService(@Path("id") id: Long): Response<Unit>

    @GET("api/company/vehicles")
    suspend fun vehicles(): List<VehicleDto>

    @POST("api/company/vehicles")
    suspend fun createVehicle(@Body body: VehicleRequest): VehicleDto

    @PUT("api/company/vehicles/{id}")
    suspend fun updateVehicle(@Path("id") id: Long, @Body body: VehicleRequest): VehicleDto

    @DELETE("api/company/vehicles/{id}")
    suspend fun deleteVehicle(@Path("id") id: Long): Response<Unit>

    /** `group` = PENDING | ACTIVE | DONE. */
    @GET("api/company/requests")
    suspend fun requests(@Query("group") group: String): List<CompanyRequestSummaryDto>

    @GET("api/company/requests/{id}")
    suspend fun request(@Path("id") id: Long): CompanyRequestDetailDto

    @POST("api/company/requests/{id}/accept")
    suspend fun accept(@Path("id") id: Long, @Body body: AcceptRequestBody): CompanyRequestDetailDto

    @POST("api/company/requests/{id}/start")
    suspend fun start(@Path("id") id: Long): CompanyRequestDetailDto

    @POST("api/company/requests/{id}/complete")
    suspend fun complete(@Path("id") id: Long, @Body body: CompleteRequestBody): CompanyRequestDetailDto

    @GET("api/company/stats")
    suspend fun stats(): CompanyStatsDto
}
