package com.example.rescueapp.ui.admin.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.network.dto.admin.AdminStatsDto
import com.example.rescueapp.core.network.dto.admin.AiMetricsDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.AdminRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminStatsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val stats: AdminStatsDto? = null,
    val ai: AiMetricsDto? = null,
    val error: UiText? = null,
)

/** UC-43 thống kê hệ thống + UC-44 chỉ số AI — tải song song, kéo xuống để làm mới. */
@HiltViewModel
class AdminStatsViewModel @Inject constructor(
    private val repository: AdminRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminStatsUiState())
    val uiState: StateFlow<AdminStatsUiState> = _uiState.asStateFlow()

    fun load(pullToRefresh: Boolean = false) {
        _uiState.update { it.copy(isRefreshing = pullToRefresh, error = null) }
        viewModelScope.launch {
            val stats = async { repository.stats() }
            val ai = async { repository.aiMetrics() }
            val statsResult = stats.await()
            val aiResult = ai.await()
            _uiState.update {
                it.copy(
                    isLoading = false, isRefreshing = false,
                    stats = (statsResult as? AppResult.Success)?.data ?: it.stats,
                    ai = (aiResult as? AppResult.Success)?.data ?: it.ai,
                    error = (statsResult as? AppResult.Failure)?.error?.message
                        ?: (aiResult as? AppResult.Failure)?.error?.message,
                )
            }
        }
    }
}
