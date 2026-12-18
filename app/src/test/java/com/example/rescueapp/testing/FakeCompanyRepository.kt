package com.example.rescueapp.testing

import com.example.rescueapp.core.model.IncidentCategory
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.model.RescueVehicleKind
import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.company.CompanyProfileDto
import com.example.rescueapp.core.network.dto.company.CompanyProfileUpdateRequest
import com.example.rescueapp.core.network.dto.company.CompanyRequestDetailDto
import com.example.rescueapp.core.network.dto.company.CompanyRequestSummaryDto
import com.example.rescueapp.core.network.dto.company.CompanyStatsDto
import com.example.rescueapp.core.network.dto.company.OfferedServiceDto
import com.example.rescueapp.core.network.dto.company.OfferedServiceRequest
import com.example.rescueapp.core.network.dto.company.RescueVehicleStatus
import com.example.rescueapp.core.network.dto.company.VehicleDto
import com.example.rescueapp.core.network.dto.company.VehicleRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.data.repository.CompanyRepository
import com.example.rescueapp.data.repository.RequestGroup
import kotlinx.coroutines.CompletableDeferred

fun service(id: Long, active: Boolean = true) =
    OfferedServiceDto(id, ServiceCode.TIRE_REPAIR, VehicleType.MOTORBIKE, 50_000, 5_000, active)

fun vehicle(id: Long, status: RescueVehicleStatus = RescueVehicleStatus.AVAILABLE) =
    VehicleDto(id, "30C-333.3$id", RescueVehicleKind.SERVICE_VAN, null, status)

fun summary(id: Long, urgency: Urgency = Urgency.MEDIUM) = CompanyRequestSummaryDto(
    id, RequestStatus.PENDING, "2026-12-01T03:00:00Z", ServiceCode.TIRE_REPAIR, VehicleType.MOTORBIKE,
    IncidentCategory.TIRE, urgency, "ĐH Bách khoa Hà Nội", 3.7, 64_000,
)

fun companyDetail(status: RequestStatus = RequestStatus.PENDING) = CompanyRequestDetailDto(
    id = 55, status = status, createdAt = "2026-12-01T03:00:00Z", updatedAt = "2026-12-01T03:00:00Z",
    vehicleType = VehicleType.MOTORBIKE, description = "Xe máy bị thủng lốp", addressText = "ĐH Bách khoa",
    lat = 21.005, lng = 105.843, category = IncidentCategory.TIRE, urgency = Urgency.MEDIUM,
    serviceCode = ServiceCode.TIRE_REPAIR, distanceKm = 3.7, etaMinutes = 14, estimatedPrice = 64_000,
)

/** Repository giả cho các màn công ty: ghi lại lời gọi, trả kết quả cho trước. */
class FakeCompanyRepository : CompanyRepository {
    var vehiclesResult: AppResult<List<VehicleDto>> = AppResult.Success(
        listOf(vehicle(1), vehicle(2, RescueVehicleStatus.BUSY), vehicle(3, RescueVehicleStatus.MAINTENANCE)),
    )
    var acceptResult: AppResult<CompanyRequestDetailDto> = AppResult.Success(companyDetail(RequestStatus.ACCEPTED))
    var completeResult: AppResult<CompanyRequestDetailDto> = AppResult.Success(companyDetail(RequestStatus.COMPLETED))
    var saveVehicleResult: AppResult<VehicleDto> = AppResult.Success(vehicle(9))
    /** Hàng đợi kết quả "Chờ nhận" cho mỗi lần làm mới; còn một phần tử thì lặp lại. */
    val pendingResults = ArrayDeque<AppResult<List<CompanyRequestSummaryDto>>>()

    val requestCalls = mutableListOf<RequestGroup>()
    val acceptCalls = mutableListOf<Triple<Long, String, Int?>>()
    val completeCalls = mutableListOf<Pair<Long, String?>>()
    val savedVehicles = mutableListOf<Pair<Long?, VehicleRequest>>()
    var vehiclesCalls = 0

    override suspend fun requests(group: RequestGroup): AppResult<List<CompanyRequestSummaryDto>> {
        requestCalls += group
        return if (group == RequestGroup.PENDING) {
            if (pendingResults.size > 1) pendingResults.removeFirst() else pendingResults.firstOrNull()
                ?: AppResult.Success(emptyList())
        } else {
            AppResult.Success(emptyList())
        }
    }

    override suspend fun vehicles(): AppResult<List<VehicleDto>> {
        vehiclesCalls++
        return vehiclesResult
    }

    override suspend fun accept(id: Long, vehicleId: Long, staffName: String, etaMinutes: Int?): AppResult<CompanyRequestDetailDto> {
        acceptCalls += Triple(vehicleId, staffName, etaMinutes)
        return acceptResult
    }

    override suspend fun complete(id: Long, finalPrice: Long, note: String?): AppResult<CompanyRequestDetailDto> {
        completeCalls += finalPrice to note
        return completeResult
    }

    override suspend fun saveVehicle(id: Long?, body: VehicleRequest): AppResult<VehicleDto> {
        savedVehicles += id to body
        return saveVehicleResult
    }

    override suspend fun profile(): AppResult<CompanyProfileDto> = throw NotImplementedError()
    override suspend fun updateProfile(body: CompanyProfileUpdateRequest): AppResult<CompanyProfileDto> =
        throw NotImplementedError()
    var servicesResult: AppResult<List<OfferedServiceDto>> = AppResult.Success(emptyList())
    /** `null` = lưu thành công, trả lại đúng dữ liệu đã gửi. */
    var saveServiceFailure: AppResult.Failure? = null
    var deleteResult: AppResult<Unit> = AppResult.Success(Unit)
    /** Đặt để giữ lời gọi lưu dịch vụ / xoá "đang chờ server" cho tới khi test `complete()`. */
    var gate: CompletableDeferred<Unit>? = null
    val savedServices = mutableListOf<Pair<Long?, OfferedServiceRequest>>()
    val deleteCalls = mutableListOf<Long>()
    var servicesCalls = 0

    override suspend fun services(): AppResult<List<OfferedServiceDto>> {
        servicesCalls++
        return servicesResult
    }

    override suspend fun saveService(id: Long?, body: OfferedServiceRequest): AppResult<OfferedServiceDto> {
        savedServices += id to body
        gate?.await()
        saveServiceFailure?.let { return it }
        return AppResult.Success(OfferedServiceDto(id ?: 99, body.serviceCode, body.vehicleType, body.basePrice,
            body.pricePerKm, body.active))
    }

    override suspend fun deleteService(id: Long): AppResult<Unit> {
        deleteCalls += id
        gate?.await()
        return deleteResult
    }

    override suspend fun deleteVehicle(id: Long): AppResult<Unit> {
        deleteCalls += id
        gate?.await()
        return deleteResult
    }
    override suspend fun request(id: Long): AppResult<CompanyRequestDetailDto> = AppResult.Success(companyDetail())
    override suspend fun start(id: Long): AppResult<CompanyRequestDetailDto> =
        AppResult.Success(companyDetail(RequestStatus.IN_PROGRESS))
    override suspend fun stats(): AppResult<CompanyStatsDto> = AppResult.Success(CompanyStatsDto(totalRequests = 0))
}
