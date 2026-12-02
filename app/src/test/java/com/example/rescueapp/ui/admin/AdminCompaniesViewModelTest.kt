package com.example.rescueapp.ui.admin

import com.example.rescueapp.R
import com.example.rescueapp.core.model.CompanyStatus
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.CompanyAction
import com.example.rescueapp.testing.FakeAdminRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.adminCompany
import com.example.rescueapp.ui.admin.companies.AdminCompaniesViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-40 + BR-01 phía app: hành động theo trạng thái, bắt lý do, xử lý 409. */
class AdminCompaniesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAdminRepository().apply {
        companiesResult = AppResult.Success(
            listOf(
                adminCompany(1, CompanyStatus.PENDING), adminCompany(2, CompanyStatus.APPROVED),
                adminCompany(3, CompanyStatus.APPROVED), adminCompany(4, CompanyStatus.SUSPENDED),
            ),
        )
    }

    @Test
    fun actionsFollowCompanyStatus() {
        assertEquals(listOf(CompanyAction.APPROVE, CompanyAction.REJECT),
            AdminCompaniesViewModel.actionsFor(CompanyStatus.PENDING))
        assertEquals(listOf(CompanyAction.SUSPEND), AdminCompaniesViewModel.actionsFor(CompanyStatus.APPROVED))
        assertEquals(listOf(CompanyAction.REACTIVATE), AdminCompaniesViewModel.actionsFor(CompanyStatus.SUSPENDED))
        assertTrue(AdminCompaniesViewModel.actionsFor(CompanyStatus.REJECTED).isEmpty())
    }

    @Test
    fun defaultFilterIsPending_withCountsPerStatus() {
        val vm = AdminCompaniesViewModel(repository)
        val state = vm.uiState.value

        assertEquals(CompanyStatus.PENDING, state.filter)
        assertEquals(listOf(1L), state.items.map { it.id })
        assertEquals(2, state.count(CompanyStatus.APPROVED))
        assertEquals(4, state.count(null))
    }

    @Test
    fun rejectWithoutReason_showsError_andDoesNotCallApi() {
        val vm = AdminCompaniesViewModel(repository)
        vm.requestAction(adminCompany(1, CompanyStatus.PENDING), CompanyAction.REJECT)

        vm.confirmAction()
        assertEquals(UiText.Res(R.string.validation_admin_note), vm.uiState.value.pending?.noteError)

        vm.setNote("   abc  ")   // < 5 ký tự sau khi bỏ khoảng trắng
        vm.confirmAction()
        assertNotNull(vm.uiState.value.pending?.noteError)
        assertTrue(repository.actionCalls.isEmpty())
    }

    @Test
    fun suspendWithReason_callsApi_andUpdatesItem() {
        repository.actionResult = AppResult.Success(adminCompany(2, CompanyStatus.SUSPENDED))
        val vm = AdminCompaniesViewModel(repository)
        vm.requestAction(adminCompany(2, CompanyStatus.APPROVED), CompanyAction.SUSPEND)
        vm.setNote("Giấy phép hết hạn")

        vm.confirmAction()

        assertEquals(listOf(Triple(2L, CompanyAction.SUSPEND, "Giấy phép hết hạn")), repository.actionCalls)
        assertNull(vm.uiState.value.pending)
        assertEquals(2, vm.uiState.value.count(CompanyStatus.SUSPENDED))
    }

    @Test
    fun approve_needsNoReason() {
        repository.actionResult = AppResult.Success(adminCompany(1, CompanyStatus.APPROVED))
        val vm = AdminCompaniesViewModel(repository)
        vm.requestAction(adminCompany(1, CompanyStatus.PENDING), CompanyAction.APPROVE)

        vm.confirmAction()

        assertEquals(listOf(Triple(1L, CompanyAction.APPROVE, null)), repository.actionCalls)
        assertTrue(vm.uiState.value.items.isEmpty())   // rời khỏi bộ lọc Chờ duyệt
    }

    @Test
    fun conflict409_showsMessage_andReloads() {
        repository.actionResult = AppResult.Failure(
            AppError("INVALID_STATE_TRANSITION", UiText.Plain("Không thể duyệt công ty ở trạng thái hiện tại")),
        )
        val vm = AdminCompaniesViewModel(repository)
        assertEquals(1, repository.companiesCalls)
        vm.requestAction(adminCompany(1, CompanyStatus.PENDING), CompanyAction.APPROVE)

        vm.confirmAction()

        assertEquals(UiText.Res(R.string.admin_state_changed), vm.uiState.value.message)
        assertEquals(2, repository.companiesCalls)
        assertNull(vm.uiState.value.pending)
    }
}
