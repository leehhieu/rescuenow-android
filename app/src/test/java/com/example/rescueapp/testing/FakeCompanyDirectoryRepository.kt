package com.example.rescueapp.testing

import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.VehicleType
import com.example.rescueapp.core.network.dto.request.CompanyPublicDto
import com.example.rescueapp.core.network.dto.request.NearbyCompanyDto
import com.example.rescueapp.core.network.dto.request.PriceDto
import com.example.rescueapp.core.network.dto.request.PublicReviewDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.session.SelectedLocationStore
import com.example.rescueapp.data.repository.CompanyDirectoryRepository
import kotlinx.coroutines.flow.MutableStateFlow

fun nearbyCompany(id: Long, inRange: Boolean = true, hasAvailableVehicle: Boolean = true) = NearbyCompanyDto(
    companyId = id, companyName = "Cứu hộ $id", companyPhone = "0981000003", address = "235 Nguyễn Trãi",
    distanceKm = 1.2, etaMinutes = 8, ratingAvg = 4.5, ratingCount = 2,
    services = listOf(ServiceCode.TIRE_REPAIR), vehicleTypes = listOf(VehicleType.MOTORBIKE),
    inRange = inRange, hasAvailableVehicle = hasAvailableVehicle,
)

fun companyProfile(
    id: Long = 7,
    inRange: Boolean = true,
    hasAvailableVehicle: Boolean = true,
    prices: List<PriceDto> = listOf(PriceDto(ServiceCode.TIRE_REPLACE, VehicleType.MOTORBIKE, 120_000, 5_000, 139_000)),
) = CompanyPublicDto(
    companyId = id, companyName = "Cứu hộ $id", companyPhone = "0981000007", address = "1 Láng Hạ",
    serviceRadiusKm = 10.0, distanceKm = 3.7, etaMinutes = 14, ratingAvg = 5.0, ratingCount = 1,
    inRange = inRange, hasAvailableVehicle = hasAvailableVehicle, prices = prices,
    reviews = listOf(PublicReviewDto(5, "Đến nhanh", "2026-12-01T05:00:00Z")),
)

/** Repository giả cho danh sách / hồ sơ công ty (UC-18). */
class FakeCompanyDirectoryRepository : CompanyDirectoryRepository {
    var nearbyResult: AppResult<List<NearbyCompanyDto>> = AppResult.Success(listOf(nearbyCompany(1)))
    var profileResult: AppResult<CompanyPublicDto> = AppResult.Success(companyProfile())
    val nearbyCalls = mutableListOf<Triple<Double, Double, VehicleType?>>()
    val profileCalls = mutableListOf<Long>()

    override suspend fun nearby(lat: Double, lng: Double, vehicleType: VehicleType?): AppResult<List<NearbyCompanyDto>> {
        nearbyCalls += Triple(lat, lng, vehicleType)
        return nearbyResult
    }

    override suspend fun profile(companyId: Long, lat: Double, lng: Double): AppResult<CompanyPublicDto> {
        profileCalls += companyId
        return profileResult
    }
}

/** Lưu điểm mẫu đã chọn trong bộ nhớ thay DataStore. */
class InMemorySelectedLocationStore(initial: String? = null) : SelectedLocationStore {
    override val selectedLocationId = MutableStateFlow(initial)
    override suspend fun select(locationId: String) {
        selectedLocationId.value = locationId
    }
    override suspend fun clear() {
        selectedLocationId.value = null
    }
}
