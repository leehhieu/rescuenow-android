package com.example.rescueapp.core.network.api

import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.UserDto
import retrofit2.http.GET

/** Endpoint dùng chung mọi vai trò. */
interface CommonApi {

    /** Kiểm token còn hợp lệ, lấy vai trò và trạng thái công ty mới nhất. */
    @GET("api/me")
    suspend fun me(): UserDto

    @GET("api/locations")
    suspend fun locations(): List<LocationDto>
}
