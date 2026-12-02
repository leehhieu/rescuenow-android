package com.example.rescueapp.ui.admin

import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.testing.FakeAdminRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.testing.adminReview
import com.example.rescueapp.ui.admin.reviews.AdminReviewsViewModel
import com.example.rescueapp.ui.admin.reviews.ReviewFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UC-42: lọc gửi đúng tham số `hidden`, ẩn / hiện cập nhật danh sách. */
class AdminReviewsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAdminRepository().apply {
        reviewsResult = AppResult.Success(listOf(adminReview(1), adminReview(2)))
    }

    @Test
    fun filters_sendHiddenParam() {
        val vm = AdminReviewsViewModel(repository)
        vm.setFilter(ReviewFilter.HIDDEN)
        vm.setFilter(ReviewFilter.VISIBLE)

        assertEquals(listOf(null, true, false), repository.reviewCalls)
    }

    @Test
    fun hideSuccess_updatesItem() {
        val vm = AdminReviewsViewModel(repository)

        vm.askToggle(vm.uiState.value.items.first { it.id == 1L })
        vm.confirmToggle()

        assertEquals(listOf(1L to true), repository.hideCalls)
        assertTrue(vm.uiState.value.items.first { it.id == 1L }.hidden)
    }

    @Test
    fun hideWhileShowingVisibleOnly_removesItem() {
        val vm = AdminReviewsViewModel(repository)
        vm.setFilter(ReviewFilter.VISIBLE)

        vm.askToggle(vm.uiState.value.items.first { it.id == 2L })
        vm.confirmToggle()

        assertEquals(listOf(1L), vm.uiState.value.items.map { it.id })
    }
}
