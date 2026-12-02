package com.example.rescueapp.data.repository

import com.example.rescueapp.core.network.api.CompanyApi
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
import com.example.rescueapp.core.result.ApiCaller
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.map
import javax.inject.Inject
import javax.inject.Singleton

/** Nhóm danh sách yêu cầu của công ty (UC-21). */
enum class RequestGroup { PENDING, ACTIVE, DONE }

/** Dữ liệu của vai trò COMPANY (UC-21…24, UC-30, UC-31, UC-33, UC-34). Test ViewModel dùng bản giả. */
interface CompanyRepository {
    suspend fun profile(): AppResult<CompanyProfileDto>
    suspend fun updateProfile(body: CompanyProfileUpdateRequest): AppResult<CompanyProfileDto>
    suspend fun services(): AppResult<List<OfferedServiceDto>>
    suspend fun saveService(id: Long?, body: OfferedServiceRequest): AppResult<OfferedServiceDto>
    suspend fun deleteService(id: Long): AppResult<Unit>
    suspend fun vehicles(): AppResult<List<VehicleDto>>
    suspend fun saveVehicle(id: Long?, body: VehicleRequest): AppResult<VehicleDto>
    suspend fun deleteVehicle(id: Long): AppResult<Unit>
    suspend fun requests(group: RequestGroup): AppResult<List<CompanyRequestSummaryDto>>
    suspend fun request(id: Long): AppResult<CompanyRequestDetailDto>
    suspend fun accept(id: Long, vehicleId: Long, staffName: String, etaMinutes: Int?): AppResult<CompanyRequestDetailDto>
    suspend fun start(id: Long): AppResult<CompanyRequestDetailDto>
    suspend fun complete(id: Long, finalPrice: Long, note: String?): AppResult<CompanyRequestDetailDto>
    suspend fun stats(): AppResult<CompanyStatsDto>
}

@Singleton
class CompanyRepositoryImpl @Inject constructor(
    private val api: CompanyApi,
    private val apiCaller: ApiCaller,
) : CompanyRepository {

    override suspend fun profile() = apiCaller.call { api.profile() }

    override suspend fun updateProfile(body: CompanyProfileUpdateRequest) = apiCaller.call { api.updateProfile(body) }

    override suspend fun services() = apiCaller.call { api.services() }

    override suspend fun saveService(id: Long?, body: OfferedServiceRequest) =
        apiCaller.call { if (id == null) api.createService(body) else api.updateService(id, body) }

    override suspend fun deleteService(id: Long) = apiCaller.callNullable { api.deleteService(id) }.map { }

    override suspend fun vehicles() = apiCaller.call { api.vehicles() }

    override suspend fun saveVehicle(id: Long?, body: VehicleRequest) =
        apiCaller.call { if (id == null) api.createVehicle(body) else api.updateVehicle(id, body) }

    override suspend fun deleteVehicle(id: Long) = apiCaller.callNullable { api.deleteVehicle(id) }.map { }

    override suspend fun requests(group: RequestGroup) = apiCaller.call { api.requests(group.name) }

    override suspend fun request(id: Long) = apiCaller.call { api.request(id) }

    override suspend fun accept(id: Long, vehicleId: Long, staffName: String, etaMinutes: Int?) =
        apiCaller.call { api.accept(id, AcceptRequestBody(vehicleId, staffName, etaMinutes)) }

    override suspend fun start(id: Long) = apiCaller.call { api.start(id) }

    override suspend fun complete(id: Long, finalPrice: Long, note: String?) =
        apiCaller.call { api.complete(id, CompleteRequestBody(finalPrice, note)) }

    override suspend fun stats() = apiCaller.call { api.stats() }
}
