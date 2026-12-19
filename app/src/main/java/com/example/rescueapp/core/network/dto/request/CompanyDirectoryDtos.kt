package com.example.rescueapp.core.network.dto.request

import com.example.rescueapp.core.model.ServiceCode
import com.example.rescueapp.core.model.VehicleType
import kotlinx.serialization.Serializable

/** Một dòng `GET /api/matching/nearby` (UC-18). `inRange` / `hasAvailableVehicle` = vì sao chưa chọn được (BR-03). */
@Serializable
data class NearbyCompanyDto(
    val companyId: Long,
    val companyName: String,
    val companyPhone: String,
    val address: String,
    val distanceKm: Double,
    val etaMinutes: Int,
    val ratingAvg: Double,
    val ratingCount: Int,
    val services: List<ServiceCode> = emptyList(),
    val vehicleTypes: List<VehicleType> = emptyList(),
    val inRange: Boolean,
    val hasAvailableVehicle: Boolean,
) {
    val selectable: Boolean get() = inRange && hasAvailableVehicle
}

/** `GET /api/matching/companies/{id}` — hồ sơ công khai (UC-18). */
@Serializable
data class CompanyPublicDto(
    val companyId: Long,
    val companyName: String,
    val companyPhone: String,
    val address: String,
    val serviceRadiusKm: Double,
    val distanceKm: Double,
    val etaMinutes: Int,
    val ratingAvg: Double,
    val ratingCount: Int,
    val inRange: Boolean,
    val hasAvailableVehicle: Boolean,
    val prices: List<PriceDto> = emptyList(),
    val reviews: List<PublicReviewDto> = emptyList(),
) {
    val selectable: Boolean get() = inRange && hasAvailableVehicle

    fun priceFor(service: ServiceCode, vehicleType: VehicleType): PriceDto? =
        prices.firstOrNull { it.serviceCode == service && it.vehicleType == vehicleType }

    fun servicesFor(vehicleType: VehicleType): List<ServiceCode> =
        prices.filter { it.vehicleType == vehicleType }.map { it.serviceCode }.distinct()
}

@Serializable
data class PriceDto(
    val serviceCode: ServiceCode,
    val vehicleType: VehicleType,
    val basePrice: Long,
    val pricePerKm: Long,
    val estimatedPrice: Long,
)

@Serializable
data class PublicReviewDto(val rating: Int, val comment: String? = null, val createdAt: String)
