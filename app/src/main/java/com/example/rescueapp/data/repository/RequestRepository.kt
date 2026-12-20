package com.example.rescueapp.data.repository

import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.api.UserApi
import com.example.rescueapp.core.network.dto.request.CancelRequest
import com.example.rescueapp.core.network.dto.request.ChatRequest
import com.example.rescueapp.core.network.dto.request.ChatResponse
import com.example.rescueapp.core.network.dto.request.ClassificationDto
import com.example.rescueapp.core.network.dto.request.ClassifyRequest
import com.example.rescueapp.core.network.dto.request.CreateRescueRequest
import com.example.rescueapp.core.network.dto.request.MatchDto
import com.example.rescueapp.core.network.dto.request.MatchRequest
import com.example.rescueapp.core.network.dto.request.RequestDetailDto
import com.example.rescueapp.core.network.dto.request.RequestSummaryDto
import com.example.rescueapp.core.network.dto.request.ReviewDto
import com.example.rescueapp.core.network.dto.request.ReviewRequest
import com.example.rescueapp.core.result.ApiCaller
import com.example.rescueapp.core.result.AppResult
import javax.inject.Inject
import javax.inject.Singleton

/** Yêu cầu cứu hộ phía người dùng (UC-10…16) và trợ lý AI (UC-17). ViewModel chỉ biết interface — test dùng bản giả. */
interface RequestRepository {
    suspend fun classify(description: String, vehicleType: VehicleType): AppResult<ClassificationDto>
    suspend fun chat(request: ChatRequest): AppResult<ChatResponse>
    suspend fun search(query: MatchRequest): AppResult<List<MatchDto>>
    suspend fun create(request: CreateRescueRequest): AppResult<RequestDetailDto>
    suspend fun active(): AppResult<RequestDetailDto?>
    suspend fun mine(): AppResult<List<RequestSummaryDto>>
    suspend fun detail(id: Long): AppResult<RequestDetailDto>
    suspend fun cancel(id: Long, reason: String?): AppResult<RequestDetailDto>
    suspend fun review(id: Long, rating: Int, comment: String?): AppResult<ReviewDto>
}

@Singleton
class RequestRepositoryImpl @Inject constructor(
    private val api: UserApi,
    private val apiCaller: ApiCaller,
) : RequestRepository {

    override suspend fun classify(description: String, vehicleType: VehicleType) =
        apiCaller.call { api.classify(ClassifyRequest(description, vehicleType)) }

    override suspend fun chat(request: ChatRequest) = apiCaller.call { api.chat(request) }

    override suspend fun search(query: MatchRequest) = apiCaller.call { api.search(query) }

    override suspend fun create(request: CreateRescueRequest) = apiCaller.call { api.create(request) }

    override suspend fun active() = apiCaller.callNullable { api.active() }

    override suspend fun mine() = apiCaller.call { api.mine() }

    override suspend fun detail(id: Long) = apiCaller.call { api.detail(id) }

    override suspend fun cancel(id: Long, reason: String?) = apiCaller.call { api.cancel(id, CancelRequest(reason)) }

    override suspend fun review(id: Long, rating: Int, comment: String?) =
        apiCaller.call { api.review(id, ReviewRequest(rating, comment)) }
}
