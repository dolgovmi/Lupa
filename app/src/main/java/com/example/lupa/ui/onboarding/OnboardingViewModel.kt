package com.example.lupa.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lupa.domain.model.DownloadState
import com.example.lupa.domain.service.TranslationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val downloadState: DownloadState = DownloadState.Idle,
    val isReady: Boolean = false
)

class OnboardingViewModel(
    private val translationService: TranslationService
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        checkModelsReady()
    }

    private fun checkModelsReady() {
        viewModelScope.launch {
            val ready = translationService.isReady()
            _uiState.update { it.copy(isReady = ready) }
        }
    }

    fun downloadModels() {
        viewModelScope.launch {
            translationService.ensureModels().collect { state ->
                _uiState.update {
                    it.copy(
                        downloadState = state,
                        isReady = state is DownloadState.Ready
                    )
                }
            }
        }
    }
}
