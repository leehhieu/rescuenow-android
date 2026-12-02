package com.example.rescueapp.ui.user

import androidx.lifecycle.SavedStateHandle
import com.example.rescueapp.R
import com.example.rescueapp.core.model.RequestStatus
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeRequestRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.detail
import com.example.rescueapp.ui.user.tracking.RequestTrackingViewModel
import com.example.rescueapp.ui.user.tracking.TrackingEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-13/14 — polling 5 s bằng đồng hồ ảo của coroutine test (không phải chờ thật). */
@OptIn(ExperimentalCoroutinesApi::class)
class RequestTrackingViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val repository = FakeRequestRepository()

    private fun viewModel() = RequestTrackingViewModel(
        SavedStateHandle(mapOf(RequestTrackingViewModel.KEY_REQUEST_ID to 55L)), repository,
    )

    /** Màn hình đang hiện = có người thu uiState. */
    private fun TestScope.observe(vm: RequestTrackingViewModel) {
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
    }

    @Test
    fun polling_picksUpAcceptedAfterFiveSeconds() = runTest(dispatcher) {
        repository.detailResults += AppResult.Success(detail(status = RequestStatus.PENDING))
        repository.detailResults += AppResult.Success(detail(status = RequestStatus.ACCEPTED))
        val vm = viewModel()
        observe(vm)
        assertEquals(RequestStatus.PENDING, vm.uiState.value.detail?.status)

        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(RequestStatus.ACCEPTED, vm.uiState.value.detail?.status)
        assertEquals(2, repository.detailCalls)
    }

    @Test
    fun finishedStatus_stopsPolling() = runTest(dispatcher) {
        repository.detailResults += AppResult.Success(detail(status = RequestStatus.COMPLETED))
        val vm = viewModel()
        observe(vm)

        advanceTimeBy(60_000)
        runCurrent()

        assertEquals(1, repository.detailCalls)
    }

    @Test
    fun canCancel_onlyWhilePending() = runTest(dispatcher) {
        repository.detailResults += AppResult.Success(detail(status = RequestStatus.PENDING))
        repository.detailResults += AppResult.Success(detail(status = RequestStatus.ACCEPTED))
        val vm = viewModel()
        observe(vm)
        assertTrue(vm.uiState.value.canCancel)

        advanceTimeBy(5_000)
        runCurrent()

        assertFalse(vm.uiState.value.canCancel)
    }

    @Test
    fun cancelConflict_reloadsAndShowsMessage() = runTest(dispatcher) {
        repository.detailResults += AppResult.Success(detail(status = RequestStatus.PENDING))
        repository.detailResults += AppResult.Success(detail(status = RequestStatus.ACCEPTED))
        repository.cancelResult = AppResult.Failure(
            AppError("INVALID_STATE_TRANSITION", UiText.Plain("Không thể huỷ khi yêu cầu đang ở trạng thái \"Đã tiếp nhận\"")),
        )
        val vm = viewModel()
        observe(vm)

        vm.openCancelDialog()
        vm.confirmCancel()
        runCurrent()

        assertEquals(UiText.Res(R.string.request_changed_reloaded), vm.uiState.value.message)
        assertEquals(RequestStatus.ACCEPTED, vm.uiState.value.detail?.status)   // đã tải lại ngay, không chờ 5 s
        assertFalse(vm.uiState.value.showCancelDialog)
    }

    @Test
    fun expired_resendEmitsEventWithRequestId() = runTest(dispatcher) {
        repository.detailResults += AppResult.Success(detail(status = RequestStatus.EXPIRED))
        val vm = viewModel()
        observe(vm)
        assertTrue(vm.uiState.value.canResend)

        vm.resend()

        assertEquals(TrackingEvent.Resend(55), vm.events.first())
    }
}
