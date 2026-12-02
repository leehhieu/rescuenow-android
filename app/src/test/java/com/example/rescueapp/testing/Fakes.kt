package com.example.rescueapp.testing

import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.network.dto.CompanyRegistrationRequest
import com.example.rescueapp.core.network.dto.LocationDto
import com.example.rescueapp.core.network.dto.RegisterUserRequest
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.session.Session
import com.example.rescueapp.core.session.SessionStorage
import com.example.rescueapp.data.repository.AuthRepository
import com.example.rescueapp.data.repository.LocationRepository

fun session(role: Role = Role.USER, companyStatus: CompanyStatus? = null) = Session(
    token = "token-123", userId = 7, role = role, fullName = "Nguyễn Văn An", phone = "0911111111",
    companyStatus = companyStatus,
)

/** Repository giả: ghi lại lời gọi, trả kết quả cho trước. */
class FakeAuthRepository : AuthRepository {
    var loginResult: AppResult<Session> = AppResult.Success(session())
    var registerCompanyResult: AppResult<Session> = AppResult.Success(session(Role.COMPANY, CompanyStatus.PENDING))
    val loginCalls = mutableListOf<Pair<String, String>>()
    val companyRequests = mutableListOf<CompanyRegistrationRequest>()

    override suspend fun login(phone: String, password: String): AppResult<Session> {
        loginCalls += phone to password
        return loginResult
    }

    override suspend fun registerUser(request: RegisterUserRequest): AppResult<Session> = loginResult

    override suspend fun registerCompany(request: CompanyRegistrationRequest): AppResult<Session> {
        companyRequests += request
        return registerCompanyResult
    }

    var refreshCalls = 0
    var refreshResult: AppResult<Session> = AppResult.Success(session())

    override suspend fun restoreSession() = Unit

    override suspend fun refreshCurrentUser(): AppResult<Session> {
        refreshCalls++
        return refreshResult
    }
    override suspend fun logout() = Unit
}

class FakeLocationRepository(
    var result: AppResult<List<LocationDto>> = AppResult.Success(
        listOf(LocationDto("BACH_KHOA", "ĐH Bách khoa Hà Nội, Q. Hai Bà Trưng", 21.0050, 105.8430)),
    ),
) : LocationRepository {
    override suspend fun locations(): AppResult<List<LocationDto>> = result
}

/** Lưu phiên trong bộ nhớ thay DataStore. */
class InMemorySessionStorage(var saved: Session? = null) : SessionStorage {
    override suspend fun read(): Session? = saved
    override suspend fun write(session: Session) { saved = session }
    override suspend fun clear() { saved = null }
}
