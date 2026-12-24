package com.example.rescueapp.core.session

import com.example.rescueapp.core.result.ApiCaller
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.ErrorBodyParser
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.InMemorySelectedLocationStore
import com.example.rescueapp.testing.InMemorySessionStorage
import com.example.rescueapp.testing.session
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** NFR-02: gặp 401 `UNAUTHORIZED` hoặc 403 `ACCOUNT_LOCKED` ở bất kỳ API nào → xoá phiên, về đăng nhập kèm lý do. */
class SessionManagerTest {

    private val storage = InMemorySessionStorage()
    private val locationStore = InMemorySelectedLocationStore("BACH_KHOA")
    private val manager = SessionManager(storage, locationStore)
    private val apiCaller = ApiCaller(ErrorBodyParser(Json { ignoreUnknownKeys = true }), manager)

    private fun httpError(status: Int, code: String, message: String) = HttpException(
        Response.error<Any>(status, """{"code":"$code","message":"$message","details":null}"""
            .toResponseBody("application/json".toMediaType())),
    )

    @Test
    fun unauthorized_clearsToken_andLogsOutWithReason() = runTest {
        manager.save(session())

        val result = apiCaller.call<Unit> {
            throw httpError(401, "UNAUTHORIZED", "Phiên đăng nhập không hợp lệ hoặc đã hết hạn, vui lòng đăng nhập lại")
        }

        assertTrue(result is AppResult.Failure)
        assertNull(manager.currentToken())
        assertNull(storage.saved)
        assertEquals(
            SessionState.LoggedOut(UiText.Plain("Phiên đăng nhập không hợp lệ hoặc đã hết hạn, vui lòng đăng nhập lại")),
            manager.state.value,
        )
    }

    @Test
    fun accountLocked_logsOutWithReason() = runTest {
        manager.save(session())

        apiCaller.call<Unit> {
            throw httpError(403, "ACCOUNT_LOCKED", "Tài khoản đã bị khoá, vui lòng liên hệ quản trị viên")
        }

        assertEquals(
            SessionState.LoggedOut(UiText.Plain("Tài khoản đã bị khoá, vui lòng liên hệ quản trị viên")),
            manager.state.value,
        )
    }

    @Test
    fun otherErrors_keepTheSession() = runTest {
        manager.save(session())

        apiCaller.call<Unit> { throw httpError(403, "FORBIDDEN", "Bạn không có quyền thực hiện thao tác này") }
        val network = apiCaller.call<Unit> { throw IOException("mất mạng") }

        assertEquals(AppError.network, (network as AppResult.Failure).error)
        assertEquals("token-123", manager.currentToken())
        assertTrue(manager.state.value is SessionState.LoggedIn)
    }

    @Test
    fun wrongPasswordAtLogin_isNotTreatedAsSessionExpiry() = runTest {
        manager.restore()   // chưa có phiên

        apiCaller.call<Unit> { throw httpError(401, "BAD_CREDENTIALS", "Số điện thoại hoặc mật khẩu không đúng") }

        assertEquals(SessionState.LoggedOut(reason = null), manager.state.value)
    }

    @Test
    fun restore_readsSavedSession() = runTest {
        storage.saved = session()

        val restored = manager.restore()

        assertEquals("token-123", restored?.token)
        assertEquals("token-123", manager.currentToken())
        assertTrue(manager.state.value is SessionState.LoggedIn)
    }

    @Test
    fun manualLogout_hasNoReason() = runTest {
        manager.save(session())

        manager.logout()

        assertEquals(SessionState.LoggedOut(reason = null), manager.state.value)
    }

    /** QA-03: người đăng nhập sau trên cùng máy không thấy vị trí của người trước. */
    @Test
    fun manualLogout_forgetsSelectedLocation() = runTest {
        manager.save(session())
        assertEquals("BACH_KHOA", locationStore.selectedLocationId.value)   // đăng nhập không làm mất lựa chọn

        manager.logout()

        assertNull(locationStore.selectedLocationId.value)
    }

    @Test
    fun forcedLogout_forgetsSelectedLocation() = runTest {
        manager.save(session())

        apiCaller.call<Unit> { throw httpError(401, "UNAUTHORIZED", "Phiên đăng nhập đã hết hạn") }

        assertNull(locationStore.selectedLocationId.value)
    }
}
