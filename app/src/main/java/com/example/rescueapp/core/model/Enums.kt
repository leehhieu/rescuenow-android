package com.example.rescueapp.core.model

import androidx.annotation.StringRes
import com.example.rescueapp.R
import kotlinx.serialization.Serializable

/**
 * Enum giống hệt server (Plan/01-du-lieu.md mục 2), mỗi giá trị kèm nhãn tiếng Việt trong `strings.xml`. Tên hằng
 * chính là chuỗi JSON nên không cần `@SerialName`.
 */
@Serializable
enum class Role(@StringRes val label: Int) {
    USER(R.string.role_user), COMPANY(R.string.role_company), ADMIN(R.string.role_admin)
}

@Serializable
enum class AccountStatus(@StringRes val label: Int) {
    ACTIVE(R.string.account_active), LOCKED(R.string.account_locked)
}

@Serializable
enum class CompanyStatus(@StringRes val label: Int) {
    PENDING(R.string.company_pending),
    APPROVED(R.string.company_approved),
    REJECTED(R.string.company_rejected),
    SUSPENDED(R.string.company_suspended),
}

@Serializable
enum class VehicleType(@StringRes val label: Int) {
    MOTORBIKE(R.string.vehicle_motorbike), CAR(R.string.vehicle_car)
}

@Serializable
enum class ServiceCode(@StringRes val label: Int) {
    TIRE_REPAIR(R.string.service_tire_repair),
    TIRE_REPLACE(R.string.service_tire_replace),
    JUMP_START(R.string.service_jump_start),
    BATTERY_REPLACE(R.string.service_battery_replace),
    FUEL_DELIVERY(R.string.service_fuel_delivery),
    ONSITE_REPAIR(R.string.service_onsite_repair),
    TOWING(R.string.service_towing),
    LOCKOUT_SERVICE(R.string.service_lockout),
}

@Serializable
enum class IncidentCategory(@StringRes val label: Int) {
    TIRE(R.string.category_tire),
    BATTERY(R.string.category_battery),
    FUEL(R.string.category_fuel),
    ENGINE(R.string.category_engine),
    ACCIDENT(R.string.category_accident),
    LOCKOUT(R.string.category_lockout),
    OTHER(R.string.category_other),
}

@Serializable
enum class Urgency(@StringRes val label: Int) {
    LOW(R.string.urgency_low), MEDIUM(R.string.urgency_medium), HIGH(R.string.urgency_high),
    CRITICAL(R.string.urgency_critical)
}

@Serializable
enum class RequestStatus(@StringRes val label: Int) {
    PENDING(R.string.request_pending),
    ACCEPTED(R.string.request_accepted),
    IN_PROGRESS(R.string.request_in_progress),
    COMPLETED(R.string.request_completed),
    CANCELLED(R.string.request_cancelled),
    EXPIRED(R.string.request_expired),
}

/** Nguồn kết quả phân loại: LLM, luật dự phòng (RULE), hoặc lấy lại kết quả LLM đã có (CACHE). */
@Serializable
enum class AiSource { LLM, RULE, CACHE }

/** Loại xe cứu hộ của công ty. */
@Serializable
enum class RescueVehicleKind(@StringRes val label: Int) {
    TOW_TRUCK(R.string.rescue_vehicle_tow_truck),
    SERVICE_VAN(R.string.rescue_vehicle_service_van),
    MOTORBIKE(R.string.rescue_vehicle_motorbike),
}
