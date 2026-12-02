package com.example.rescueapp.ui.company.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rescueapp.core.network.dto.company.CompanyStatsDto
import com.example.rescueapp.core.result.AppResult
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.data.repository.CompanyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompanyStatsUiState(val isLoading: Boolean = true, val stats: CompanyStatsDto? = null, val error: UiText? = null)

/** UC-33 thống kê của công ty — tải mỗi lần mở tab. */
@HiltViewModel
class CompanyStatsViewModel @Inject constructor(
    private val repository: CompanyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompanyStatsUiState())
    val uiState: StateFlow<CompanyStatsUiState> = _uiState.asStateFlow()

    fun load() {
        _uiState.update { it.copy(isLoading = it.stats == null, error = null) }
        viewModelScope.launch {
            val result = repository.stats()
            _uiState.update {
                when (result) {
                    is AppResult.Success -> CompanyStatsUiState(isLoading = false, stats = result.data)
                    is AppResult.Failure -> it.copy(isLoading = false, error = result.error.message)
                }
            }
        }
    }
}
