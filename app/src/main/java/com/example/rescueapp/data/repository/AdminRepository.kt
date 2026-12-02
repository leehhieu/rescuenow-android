package com.example.rescueapp.data.repository

import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.network.api.AdminApi
import com.example.rescueapp.core.network.dto.admin.AdminCompanyDto
import com.example.rescueapp.core.network.dto.admin.AdminNoteRequest
import com.example.rescueapp.core.network.dto.admin.AdminReviewDto
import com.example.rescueapp.core.network.dto.admin.AdminStatsDto
import com.example.rescueapp.core.network.dto.admin.AdminUserDto
import com.example.rescueapp.core.network.dto.admin.AiMetricsDto
import com.example.rescueapp.core.result.ApiCaller
import com.example.rescueapp.core.result.AppResult
import javax.inject.Inject
import javax.inject.Singleton

/** Hành động admin trên công ty (UC-40, BR-01); [needsNote] = phải nhập lý do. */
enum class CompanyAction(val needsNote: Boolean) {
    APPROVE(false), REJECT(true), SUSPEND(true), REACTIVATE(false)
}

/** Dữ liệu của vai trò ADMIN (UC-40…44). Test ViewModel dùng bản giả. */
interface AdminRepository {
    suspend fun companies(status: CompanyStatus? = null): AppResult<List<AdminCompanyDto>>
    suspend fun companyAction(id: Long, action: CompanyAction, note: String?): AppResult<AdminCompanyDto>
    suspend fun users(role: Role?, query: String?): AppResult<List<AdminUserDto>>
    suspend fun setLocked(id: Long, locked: Boolean): AppResult<AdminUserDto>
    suspend fun reviews(hidden: Boolean?): AppResult<List<AdminReviewDto>>
    suspend fun setHidden(id: Long, hidden: Boolean): AppResult<AdminReviewDto>
    suspend fun stats(): AppResult<AdminStatsDto>
    suspend fun aiMetrics(): AppResult<AiMetricsDto>
}

@Singleton
class AdminRepositoryImpl @Inject constructor(
    private val api: AdminApi,
    private val apiCaller: ApiCaller,
) : AdminRepository {

    override suspend fun companies(status: CompanyStatus?) = apiCaller.call { api.companies(status?.name) }

    override suspend fun companyAction(id: Long, action: CompanyAction, note: String?) = apiCaller.call {
        when (action) {
            CompanyAction.APPROVE -> api.approve(id)
            CompanyAction.REJECT -> api.reject(id, AdminNoteRequest(note.orEmpty()))
            CompanyAction.SUSPEND -> api.suspend(id, AdminNoteRequest(note.orEmpty()))
            CompanyAction.REACTIVATE -> api.reactivate(id)
        }
    }

    override suspend fun users(role: Role?, query: String?) = apiCaller.call { api.users(role?.name, query) }

    override suspend fun setLocked(id: Long, locked: Boolean) =
        apiCaller.call { if (locked) api.lock(id) else api.unlock(id) }

    override suspend fun reviews(hidden: Boolean?) = apiCaller.call { api.reviews(hidden) }

    override suspend fun setHidden(id: Long, hidden: Boolean) =
        apiCaller.call { if (hidden) api.hide(id) else api.unhide(id) }

    override suspend fun stats() = apiCaller.call { api.stats() }

    override suspend fun aiMetrics() = apiCaller.call { api.aiMetrics() }
}
