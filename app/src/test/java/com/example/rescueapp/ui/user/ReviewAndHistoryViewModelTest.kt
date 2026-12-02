package com.example.rescueapp.ui.user

import com.example.rescueapp.R
import com.example.rescueapp.core.result.AppError
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.testing.FakeRequestRepository
import com.example.rescueapp.testing.MainDispatcherRule
import com.example.rescueapp.ui.user.history.HistoryViewModel
import com.example.rescueapp.ui.user.review.ReviewViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** `ReviewViewModelTest` + `HistoryViewModelTest` của Plan/10 mục 6. */
class ReviewAndHistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeRequestRepository()

    @Test
    fun review_withoutStars_isNotSent() {
        val vm = ReviewViewModel(repository)

        vm.submit(55)

        assertEquals(UiText.Res(R.string.validation_rating), vm.uiState.value.ratingError)
        assertTrue(repository.reviewCalls.isEmpty())
    }

    @Test
    fun review_commentOver500_isBlocked() {
        val vm = ReviewViewModel(repository)
        vm.setRating(4)
        vm.setComment("a".repeat(501))

        vm.submit(55)

        assertEquals(UiText.Res(R.string.validation_comment), vm.uiState.value.commentError)
        assertTrue(repository.reviewCalls.isEmpty())
    }

    @Test
    fun review_success_sendsTrimmedComment_andEmitsDone() = runTest {
        val vm = ReviewViewModel(repository)
        vm.setRating(5)
        vm.setComment("  Đến nhanh  ")

        vm.submit(55)

        assertEquals(Triple(55L, 5, "Đến nhanh"), repository.reviewCalls.single())
        assertEquals(Unit, vm.done.first())
    }

    @Test
    fun history_empty_showsEmptyState() {
        val vm = HistoryViewModel(repository)

        vm.load()

        assertTrue(vm.uiState.value.isEmpty)
    }

    @Test
    fun history_networkError_showsErrorWithRetry() {
        repository.mineResult = AppResult.Failure(AppError.network)
        val vm = HistoryViewModel(repository)

        vm.load()
        assertEquals(UiText.Res(R.string.error_network), vm.uiState.value.error)

        repository.mineResult = AppResult.Success(emptyList())
        vm.load()
        assertEquals(2, repository.mineCalls)
        assertTrue(vm.uiState.value.isEmpty)
    }
}
