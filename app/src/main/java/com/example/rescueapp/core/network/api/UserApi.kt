package com.example.rescueapp.core.network.api

import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.request.CancelRequest
import com.example.rescueapp.core.network.dto.request.ChatRequest
import com.example.rescueapp.core.network.dto.request.ChatResponse
import com.example.rescueapp.core.network.dto.request.CompanyPublicDto
import com.example.rescueapp.core.network.dto.request.ClassificationDto
import com.example.rescueapp.core.network.dto.request.ClassifyRequest
import com.example.rescueapp.core.network.dto.request.CreateRescueRequest
import com.example.rescueapp.core.network.dto.request.MatchDto
import com.example.rescueapp.core.network.dto.request.MatchRequest
import com.example.rescueapp.core.network.dto.request.NearbyCompanyDto
import com.example.rescueapp.core.network.dto.request.RequestDetailDto
import com.example.rescueapp.core.network.dto.request.RequestSummaryDto
import com.example.rescueapp.core.network.dto.request.ReviewDto
import com.example.rescueapp.core.network.dto.request.ReviewRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint của vai trò USER (Plan/02-api.md mục 5.3). */
interface UserApi {

    @POST("api/requests/classify")
    suspend fun classify(@Body body: ClassifyRequest): ClassificationDto

    /** UC-17: một lượt trò chuyện với trợ lý AI. */
    @POST("api/assistant/chat")
    suspend fun chat(@Body body: ChatRequest): ChatResponse

    @POST("api/matching/search")
    suspend fun search(@Body body: MatchRequest): List<MatchDto>

    /** UC-18: công ty đã duyệt quanh vị trí; lọc tuỳ chọn (null = không gửi tham số). */
    @GET("api/matching/nearby")
    suspend fun nearby(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("vehicleType") vehicleType: VehicleType? = null,
        @Query("serviceCode") serviceCode: ServiceCode? = null,
    ): List<NearbyCompanyDto>

    @GET("api/matching/companies/{id}")
    suspend fun companyProfile(
        @Path("id") id: Long,
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
    ): CompanyPublicDto

    @POST("api/requests")
    suspend fun create(@Body body: CreateRescueRequest): RequestDetailDto

    @GET("api/requests/me")
    suspend fun mine(): List<RequestSummaryDto>

    /** 200 + chi tiết, hoặc 204 khi không có yêu cầu đang mở. */
    @GET("api/requests/me/active")
    suspend fun active(): Response<RequestDetailDto>

    @GET("api/requests/{id}")
    suspend fun detail(@Path("id") id: Long): RequestDetailDto

    @POST("api/requests/{id}/cancel")
    suspend fun cancel(@Path("id") id: Long, @Body body: CancelRequest): RequestDetailDto

    @POST("api/requests/{id}/review")
    suspend fun review(@Path("id") id: Long, @Body body: ReviewRequest): ReviewDto
}
