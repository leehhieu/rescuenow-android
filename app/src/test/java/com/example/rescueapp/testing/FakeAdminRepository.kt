package com.example.rescueapp.testing

import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.network.dto.admin.AdminCompanyDto
import com.example.rescueapp.core.network.dto.admin.AdminReviewDto
import com.example.rescueapp.core.network.dto.admin.AdminStatsDto
import com.example.rescueapp.core.network.dto.admin.AdminUserDto
import com.example.rescueapp.core.network.dto.admin.AiMetricsDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.data.repository.AdminRepository
import com.example.rescueapp.data.repository.CompanyAction
import kotlinx.coroutines.CompletableDeferred

fun adminCompany(id: Long, status: CompanyStatus) = AdminCompanyDto(
    id = id, name = "Cứu hộ $id", licenseNo = "010000000$id", address = "Hà Nội", phone = "024000000$id",
    lat = 21.0, lng = 105.8, serviceRadiusKm = 15.0, status = status, createdAt = "2026-12-01T03:00:00Z",
)

fun adminUser(id: Long, role: Role = Role.USER, status: AccountStatus = AccountStatus.ACTIVE) = AdminUserDto(
    id = id, fullName = "Người dùng $id", phone = "09111111%02d".format(id), role = role, status = status,
    createdAt = "2026-12-01T03:00:00Z",
)

fun adminReview(id: Long, hidden: Boolean = false) = AdminReviewDto(
    id = id, requestId = id, companyName = "Cứu hộ A", userName = "An", rating = 1, comment = "Tệ",
    hidden = hidden, createdAt = "2026-12-01T03:00:00Z",
)

/** Repository giả cho các màn quản trị: ghi lại lời gọi, trả kết quả cho trước. */
class FakeAdminRepository : AdminRepository {
    var companiesResult: AppResult<List<AdminCompanyDto>> = AppResult.Success(emptyList())
    var companiesCalls = 0
    var actionResult: AppResult<AdminCompanyDto>? = null
    val actionCalls = mutableListOf<Triple<Long, CompanyAction, String?>>()

    var usersResult: AppResult<List<AdminUserDto>> = AppResult.Success(emptyList())
    val userCalls = mutableListOf<Pair<Role?, String?>>()
    val lockCalls = mutableListOf<Pair<Long, Boolean>>()

    var reviewsResult: AppResult<List<AdminReviewDto>> = AppResult.Success(emptyList())
    val reviewCalls = mutableListOf<Boolean?>()
    val hideCalls = mutableListOf<Pair<Long, Boolean>>()

    /** Đặt để giữ lời gọi khoá / ẩn "đang chờ server" cho tới khi test `complete()` — kiểm trạng thái loading. */
    var gate: CompletableDeferred<Unit>? = null
    /** Đặt để lời gọi khoá / ẩn thất bại. */
    var actionFailure: AppResult.Failure? = null

    override suspend fun companies(status: CompanyStatus?): AppResult<List<AdminCompanyDto>> {
        companiesCalls++
        return companiesResult
    }

    override suspend fun companyAction(id: Long, action: CompanyAction, note: String?): AppResult<AdminCompanyDto> {
        actionCalls += Triple(id, action, note)
        return actionResult ?: error("actionResult chưa đặt")
    }

    override suspend fun users(role: Role?, query: String?): AppResult<List<AdminUserDto>> {
        userCalls += role to query
        return usersResult
    }

    override suspend fun setLocked(id: Long, locked: Boolean): AppResult<AdminUserDto> {
        lockCalls += id to locked
        gate?.await()
        actionFailure?.let { return it }
        val user = (usersResult as AppResult.Success).data.first { it.id == id }
        return AppResult.Success(user.copy(status = if (locked) AccountStatus.LOCKED else AccountStatus.ACTIVE))
    }

    override suspend fun reviews(hidden: Boolean?): AppResult<List<AdminReviewDto>> {
        reviewCalls += hidden
        return reviewsResult
    }

    override suspend fun setHidden(id: Long, hidden: Boolean): AppResult<AdminReviewDto> {
        hideCalls += id to hidden
        gate?.await()
        actionFailure?.let { return it }
        val review = (reviewsResult as AppResult.Success).data.first { it.id == id }
        return AppResult.Success(review.copy(hidden = hidden))
    }

    override suspend fun stats(): AppResult<AdminStatsDto> = AppResult.Success(AdminStatsDto())
    override suspend fun aiMetrics(): AppResult<AiMetricsDto> = AppResult.Success(AiMetricsDto())
}
