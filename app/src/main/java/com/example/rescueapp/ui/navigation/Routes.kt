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
@Serializable data object CompanyFleetRoute
@Serializable data object CompanyStatsRoute
@Serializable data object AdminCompaniesRoute
@Serializable data object AdminUsersRoute
@Serializable data object AdminReviewsRoute
@Serializable data object AdminStatsRoute
@Serializable data object AccountRoute
