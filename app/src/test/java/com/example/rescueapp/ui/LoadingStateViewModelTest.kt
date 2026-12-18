package com.example.rescueapp.ui

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.AccountStatus
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeAdminRepository
import com.example.rescueapp.testing.FakeCompanyRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.adminReview
import com.example.rescueapp.testing.adminUser
import com.example.rescueapp.testing.service
import com.example.rescueapp.testing.vehicle
import com.example.rescueapp.ui.admin.reviews.AdminReviewsViewModel
import com.example.rescueapp.ui.admin.users.AdminUsersViewModel
import com.example.rescueapp.ui.company.catalog.ServicesViewModel
import com.example.rescueapp.ui.company.catalog.VehiclesViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * P12 — hành động chờ server phải có trạng thái loading: hộp thoại giữ mở + cờ bật trong lúc chờ, bấm lại không gọi
 * API lần hai, có kết quả thì tắt cờ (thành công hay lỗi).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoadingStateViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val admin = FakeAdminRepository().apply {
        usersResult = AppResult.Success(listOf(adminUser(15)))
        reviewsResult = AppResult.Success(listOf(adminReview(3)))
    }
    private val company = FakeCompanyRepository().apply {
        servicesResult = AppResult.Success(listOf(service(5, active = true)))
        vehiclesResult = AppResult.Success(listOf(vehicle(8)))
    }

    private val failure = AppResult.Failure(AppError(AppError.NETWORK, UiText.Plain("Mất kết nối")))

    @Test
    fun lockUser_keepsDialogOpenWhileWaiting_andIgnoresDoubleTap() = runTest(dispatcher) {
        val vm = AdminUsersViewModel(SavedStateHandle(), admin)
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>().also { admin.gate = it }

        vm.askToggleLock(vm.uiState.value.items.single())
        vm.confirmToggleLock()
        runCurrent()
        vm.confirmToggleLock()   // bấm lần hai trong lúc chờ
        vm.dismissConfirm()      // bấm ra ngoài hộp thoại trong lúc chờ
        runCurrent()

        assertTrue(vm.uiState.value.isSubmitting)
        assertNotNull(vm.uiState.value.confirmTarget)
        assertEquals(1, admin.lockCalls.size)

        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSubmitting)
        assertNull(vm.uiState.value.confirmTarget)
        assertEquals(AccountStatus.LOCKED, vm.uiState.value.items.single().status)
        assertEquals(UiText.Res(R.string.admin_user_locked_done), vm.uiState.value.message)
    }

    @Test
    fun lockUserFailure_turnsLoadingOff_andShowsError() = runTest(dispatcher) {
        val vm = AdminUsersViewModel(SavedStateHandle(), admin)
        advanceUntilIdle()
        admin.actionFailure = failure

        vm.askToggleLock(vm.uiState.value.items.single())
        vm.confirmToggleLock()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSubmitting)
        assertNull(vm.uiState.value.confirmTarget)
        assertEquals(AccountStatus.ACTIVE, vm.uiState.value.items.single().status)
        assertEquals(UiText.Plain("Mất kết nối"), vm.uiState.value.message)
    }

    @Test
    fun hideReview_keepsDialogOpenWhileWaiting() = runTest(dispatcher) {
        val vm = AdminReviewsViewModel(admin)
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>().also { admin.gate = it }

        vm.askToggle(vm.uiState.value.items.single())
        vm.confirmToggle()
        vm.confirmToggle()
        runCurrent()

        assertTrue(vm.uiState.value.isSubmitting)
        assertNotNull(vm.uiState.value.confirmTarget)
        assertEquals(1, admin.hideCalls.size)

        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSubmitting)
        assertNull(vm.uiState.value.confirmTarget)
        assertTrue(vm.uiState.value.items.single().hidden)
        assertEquals(UiText.Res(R.string.admin_review_hidden_done), vm.uiState.value.message)
    }

    @Test
    fun toggleService_isOptimistic_locksSwitch_andDoesNotReloadList() = runTest(dispatcher) {
        val vm = ServicesViewModel(company)
        advanceUntilIdle()
        val loadsBefore = company.servicesCalls
        val gate = CompletableDeferred<Unit>().also { company.gate = it }
        val item = vm.uiState.value.items.single()

        vm.toggleActive(item, active = false)
        runCurrent()
        vm.toggleActive(item, active = true)   // công tắc đang khoá: bỏ qua
        runCurrent()

        assertFalse(vm.uiState.value.items.single().active)   // đổi ngay, không chờ server
        assertEquals(setOf(5L), vm.uiState.value.busyIds)
        assertEquals(1, company.savedServices.size)

        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.busyIds.isEmpty())
        assertFalse(vm.uiState.value.items.single().active)
        assertEquals(loadsBefore, company.servicesCalls)   // không tải lại cả danh sách
    }

    @Test
    fun toggleServiceFailure_revertsSwitch() = runTest(dispatcher) {
        val vm = ServicesViewModel(company)
        advanceUntilIdle()
        company.saveServiceFailure = failure

        vm.toggleActive(vm.uiState.value.items.single(), active = false)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.items.single().active)
        assertTrue(vm.uiState.value.busyIds.isEmpty())
        assertEquals(UiText.Plain("Mất kết nối"), vm.uiState.value.message)
    }

    @Test
    fun deleteVehicle_keepsDialogOpenWhileWaiting_thenRemovesItem() = runTest(dispatcher) {
        val vm = VehiclesViewModel(company)
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>().also { company.gate = it }

        vm.askDelete(vm.uiState.value.items.single())
        vm.confirmDelete()
        vm.confirmDelete()
        runCurrent()

        assertTrue(vm.uiState.value.isDeleting)
        assertNotNull(vm.uiState.value.deleteTarget)
        assertEquals(listOf(8L), company.deleteCalls)

        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isDeleting)
        assertNull(vm.uiState.value.deleteTarget)
        assertTrue(vm.uiState.value.items.isEmpty())
        assertEquals(UiText.Res(R.string.deleted), vm.uiState.value.message)
    }

    @Test
    fun pullToRefresh_keepsItems_andTurnsIndicatorOff() = runTest(dispatcher) {
        val vm = ServicesViewModel(company)
        advanceUntilIdle()

        vm.load(pullToRefresh = true)
        assertTrue(vm.uiState.value.isRefreshing)
        assertEquals(1, vm.uiState.value.items.size)   // danh sách cũ vẫn hiện trong lúc tải lại
        assertFalse(vm.uiState.value.isLoading)

        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRefreshing)
    }
}
