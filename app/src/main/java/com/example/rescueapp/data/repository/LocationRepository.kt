package com.example.rescueapp.data.repository

import com.example.rescueapp.core.network.api.CommonApi
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.result.ApiCaller
import com.example.rescueapp.core.result.AppResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 10 điểm mẫu ở Hà Nội — vị trí giả lập (ADR-006). */
interface LocationRepository {
    suspend fun locations(): AppResult<List<LocationDto>>
}

/** Danh sách cố định phía server nên chỉ tải một lần rồi giữ trong bộ nhớ; lỗi thì lần sau tải lại. */
@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val commonApi: CommonApi,
    private val apiCaller: ApiCaller,
) : LocationRepository {

    private val mutex = Mutex()
    private var cache: List<LocationDto>? = null

    override suspend fun locations(): AppResult<List<LocationDto>> = mutex.withLock {
        cache?.let { return@withLock AppResult.Success(it) }
        val result = apiCaller.call { commonApi.locations() }
        if (result is AppResult.Success) cache = result.data
        result
    }
}
