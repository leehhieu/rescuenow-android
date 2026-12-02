package com.example.rescueapp.ui.admin

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.testing.FakeAdminRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.adminUser
import com.example.rescueapp.ui.admin.users.AdminUsersViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-41: debounce ô tìm, không khoá được ADMIN, khoá cập nhật mục trong danh sách. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminUsersViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val repository = FakeAdminRepository().apply {
        usersResult = AppResult.Success(listOf(adminUser(15), adminUser(1, Role.ADMIN)))
    }

    private fun viewModel() = AdminUsersViewModel(SavedStateHandle(), repository)

    @Test
    fun typingFast_callsApiOnceAfterDebounce() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(listOf<Pair<Role?, String?>>(null to null), repository.userCalls)   // lần tải đầu

        "0911".forEach { char ->
            vm.setQuery(vm.uiState.value.query + char)
            advanceTimeBy(100)   // gõ cách nhau 100 ms < 400 ms
        }
        runCurrent()
        assertEquals(1, repository.userCalls.size)   // chưa gọi khi đang gõ

        advanceTimeBy(AdminUsersViewModel.DEBOUNCE_MS)
        runCurrent()
        assertEquals(listOf<Pair<Role?, String?>>(null to null, null to "0911"), repository.userCalls)
    }

    @Test
    fun roleFilter_reloadsWithRole() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.setRole(Role.COMPANY)
        advanceUntilIdle()

        assertEquals(Role.COMPANY to null, repository.userCalls.last())
        assertEquals(Role.COMPANY, vm.uiState.value.role)
    }

    @Test
    fun adminAccount_cannotBeLocked() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val admin = adminUser(1, Role.ADMIN)

        assertFalse(AdminUsersViewModel.canLock(admin))
        assertTrue(AdminUsersViewModel.canLock(adminUser(15)))
        vm.askToggleLock(admin)
        assertNull(vm.uiState.value.confirmTarget)
    }

    @Test
    fun lockSuccess_updatesStatusInList() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.askToggleLock(vm.uiState.value.items.first { it.id == 15L })
        vm.confirmToggleLock()
        advanceUntilIdle()

        assertEquals(listOf(15L to true), repository.lockCalls)
        assertEquals(AccountStatus.LOCKED, vm.uiState.value.items.first { it.id == 15L }.status)
        assertNull(vm.uiState.value.confirmTarget)
    }
}
