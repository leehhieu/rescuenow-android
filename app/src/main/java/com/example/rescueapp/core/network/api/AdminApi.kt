package com.example.rescueapp.core.network.api

import com.example.rescueapp.core.network.dto.admin.AdminCompanyDto
import com.example.rescueapp.core.network.dto.admin.AdminNoteRequest
import com.example.rescueapp.core.network.dto.admin.AdminReviewDto
import com.example.rescueapp.core.network.dto.admin.AdminStatsDto
import com.example.rescueapp.core.network.dto.admin.AdminUserDto
import com.example.rescueapp.core.network.dto.admin.AiMetricsDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoint của vai trò ADMIN (Plan/02-api.md mục 5.5). */
interface AdminApi {

    /** `status` = null → tất cả. */
    @GET("api/admin/companies")
    suspend fun companies(@Query("status") status: String?): List<AdminCompanyDto>

    @POST("api/admin/companies/{id}/approve")
    suspend fun approve(@Path("id") id: Long): AdminCompanyDto

    @POST("api/admin/companies/{id}/reject")
    suspend fun reject(@Path("id") id: Long, @Body body: AdminNoteRequest): AdminCompanyDto

    @POST("api/admin/companies/{id}/suspend")
    suspend fun suspend(@Path("id") id: Long, @Body body: AdminNoteRequest): AdminCompanyDto

    @POST("api/admin/companies/{id}/reactivate")
    suspend fun reactivate(@Path("id") id: Long): AdminCompanyDto

    @GET("api/admin/users")
    suspend fun users(@Query("role") role: String?, @Query("q") q: String?): List<AdminUserDto>

    @POST("api/admin/users/{id}/lock")
    suspend fun lock(@Path("id") id: Long): AdminUserDto

    @POST("api/admin/users/{id}/unlock")
    suspend fun unlock(@Path("id") id: Long): AdminUserDto

    @GET("api/admin/reviews")
    suspend fun reviews(@Query("hidden") hidden: Boolean?): List<AdminReviewDto>

    @POST("api/admin/reviews/{id}/hide")
    suspend fun hide(@Path("id") id: Long): AdminReviewDto

    @POST("api/admin/reviews/{id}/unhide")
    suspend fun unhide(@Path("id") id: Long): AdminReviewDto

    @GET("api/admin/stats")
    suspend fun stats(): AdminStatsDto

    @GET("api/admin/ai-metrics")
    suspend fun aiMetrics(): AiMetricsDto
}
