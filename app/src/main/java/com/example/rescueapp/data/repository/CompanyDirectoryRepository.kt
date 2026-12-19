package com.example.rescueapp.data.repository

import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.api.UserApi
import com.example.rescueapp.core.network.dto.request.CompanyPublicDto
import com.example.rescueapp.core.network.dto.request.NearbyCompanyDto
import com.example.rescueapp.core.result.ApiCaller
import com.example.rescueapp.core.result.AppResult
import javax.inject.Inject
import javax.inject.Singleton

/** Danh sách đội cứu hộ gần + hồ sơ công khai (UC-18, ADR-018). */
interface CompanyDirectoryRepository {
    suspend fun nearby(lat: Double, lng: Double, vehicleType: VehicleType?): AppResult<List<NearbyCompanyDto>>
    suspend fun profile(companyId: Long, lat: Double, lng: Double): AppResult<CompanyPublicDto>
}

@Singleton
class CompanyDirectoryRepositoryImpl @Inject constructor(
    private val api: UserApi,
    private val apiCaller: ApiCaller,
) : CompanyDirectoryRepository {

    override suspend fun nearby(lat: Double, lng: Double, vehicleType: VehicleType?) =
        apiCaller.call { api.nearby(lat, lng, vehicleType) }

    override suspend fun profile(companyId: Long, lat: Double, lng: Double) =
        apiCaller.call { api.companyProfile(companyId, lat, lng) }
}
