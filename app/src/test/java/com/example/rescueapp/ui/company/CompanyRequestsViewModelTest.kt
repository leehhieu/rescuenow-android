package com.example.rescueapp.ui.company

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.model.Urgency
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.session.SessionManager
import com.example.rescueapp.data.repository.RequestGroup
import com.example.rescueapp.testing.FakeAuthRepository
import com.example.rescueapp.testing.FakeCompanyRepository
import com.example.rescueapp.testing.InMemorySelectedLocationStore
import com.example.rescueapp.testing.InMemorySessionStorage
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.session
import com.example.rescueapp.testing.summary
import com.example.rescueapp.ui.company.requests.CompanyRequestsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-21 + BR-01 phía app: nhóm yêu cầu theo trạng thái công ty, số "Chờ nhận" tự cập nhật. */
@OptIn(ExperimentalCoroutinesApi::class)
class CompanyRequestsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val repository = FakeCompanyRepository()

    private suspend fun viewModel(status: CompanyStatus): CompanyRequestsViewModel {
        val manager = SessionManager(InMemorySessionStorage(), InMemorySelectedLocationStore())
        manager.save(session(Role.COMPANY, status))
        return CompanyRequestsViewModel(SavedStateHandle(), manager, repository, FakeAuthRepository())
    }

    private fun TestScope.observe(vm: CompanyRequestsViewModel) {
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
    }

    @Test
    fun approved_pollingUpdatesPendingCount() = runTest(dispatcher) {
        repository.pendingResults += AppResult.Success(listOf(summary(1)))
        repository.pendingResults += AppResult.Success(listOf(summary(2, Urgency.CRITICAL), summary(1)))
        val vm = viewModel(CompanyStatus.APPROVED)
        observe(vm)
        assertEquals(RequestGroup.entries, vm.uiState.value.groups)
        assertEquals(1, vm.uiState.value.pendingCount)

        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(2, vm.uiState.value.pendingCount)
        assertEquals(listOf(2L, 1L), vm.uiState.value.items.map { it.id })   // giữ đúng thứ tự server (khẩn cấp trước)
    }

    @Test
    fun pendingCompany_doesNotCallRequestApi_andShowsLockedState() = runTest(dispatcher) {
        val vm = viewModel(CompanyStatus.PENDING)
        observe(vm)
        advanceTimeBy(20_000)
        runCurrent()

        assertTrue(vm.uiState.value.isLocked)
        assertTrue(repository.requestCalls.isEmpty())
        assertTrue(vm.uiState.value.groups.isEmpty())
    }

    @Test
    fun suspendedCompany_hasNoPendingGroup_andNeverAsksForPending() = runTest(dispatcher) {
        val vm = viewModel(CompanyStatus.SUSPENDED)
        observe(vm)

        assertEquals(listOf(RequestGroup.ACTIVE, RequestGroup.DONE), vm.uiState.value.groups)
        assertEquals(RequestGroup.ACTIVE, vm.uiState.value.selected)
        assertNull(vm.uiState.value.pendingCount)
        assertFalse(RequestGroup.PENDING in repository.requestCalls)
    }
}
