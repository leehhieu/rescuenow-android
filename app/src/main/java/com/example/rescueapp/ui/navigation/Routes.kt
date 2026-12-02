package com.example.rescueapp.ui.navigation

import kotlinx.serialization.Serializable

// Route type-safe (Navigation Compose 2.8+). Nhóm xác thực:
@Serializable data object LoginRoute
@Serializable data object RegisterUserRoute
@Serializable data object RegisterCompanyRoute

// Tab của khung theo vai trò — P8–P10 thay nội dung "Đang xây dựng":
@Serializable data object UserHomeRoute
@Serializable data object UserHistoryRoute
@Serializable data object CompanyRequestsRoute
/** [showVehicles] = mở thẳng mục "Xe cứu hộ" (lối tắt từ sheet nhận yêu cầu khi không có xe sẵn sàng). */
@Serializable data class CompanyFleetRoute(val showVehicles: Boolean = false)
@Serializable data object CompanyStatsRoute
@Serializable data object AdminCompaniesRoute
@Serializable data object AdminUsersRoute
@Serializable data object AdminReviewsRoute
@Serializable data object AdminStatsRoute
@Serializable data object AccountRoute

// Màn con của khung USER (không phải tab — ẩn thanh tab dưới):
/** [prefillFromRequestId] khác null khi "gửi lại" một yêu cầu đã hết hạn: điền sẵn loại xe, mô tả, vị trí. */
@Serializable data class CreateRequestRoute(val prefillFromRequestId: Long? = null)
@Serializable data class RequestTrackingRoute(val requestId: Long)

// Màn con của khung COMPANY:
@Serializable data class CompanyRequestDetailRoute(val requestId: Long)
