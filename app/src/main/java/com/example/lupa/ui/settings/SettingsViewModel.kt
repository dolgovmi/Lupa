package com.example.lupa.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lupa.data.service.MlKitTranslationService
import com.example.lupa.domain.model.DownloadState
import com.example.lupa.domain.model.TranslationMode
import com.example.lupa.domain.service.TranslationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val translationMode: TranslationMode = TranslationMode.ONLINE,
    val isModelDownloaded: Boolean = false,
    val isOpusDownloaded: Boolean = false,
    val downloadState: DownloadState = DownloadState.Idle,
    val opusDownloadState: DownloadState = DownloadState.Idle,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val translationService: TranslationService
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        checkModelStatus()
        initMode()
    }

    private fun initMode() {
        val current = (translationService as? MlKitTranslationService)?.getTranslationMode() ?: TranslationMode.ONLINE
        _uiState.update { it.copy(translationMode = current) }
    }

    fun setTranslationMode(mode: TranslationMode) {
        (translationService as? MlKitTranslationService)?.setTranslationMode(mode)
        val modeName = when (mode) {
            TranslationMode.ONLINE -> "Онлайн (Высокое качество)"
            TranslationMode.OFFLINE_MEDIUM -> "Офлайн Opus-MT (~180 МБ)"
            TranslationMode.OFFLINE_LIGHT -> "Офлайн ML Kit (~30 МБ)"
        }
        _uiState.update {
            it.copy(
                translationMode = mode,
                statusMessage = "Включен режим: $modeName"
            )
        }
    }

    fun checkModelStatus() {
        viewModelScope.launch {
            val ready = translationService.isReady()
            val opusReady = (translationService as? MlKitTranslationService)?.isOpusModelDownloaded() ?: false
            _uiState.update {
                it.copy(
                    isModelDownloaded = ready,
                    isOpusDownloaded = opusReady,
                    downloadState = if (ready) DownloadState.Ready else DownloadState.Idle,
                    opusDownloadState = if (opusReady) DownloadState.Ready else DownloadState.Idle
                )
            }
        }
    }

    fun downloadModel() {
        viewModelScope.launch {
            if (translationService.isReady()) {
                _uiState.update {
                    it.copy(
                        isModelDownloaded = true,
                        downloadState = DownloadState.Ready,
                        statusMessage = "Модель ML Kit уже загружена!"
                    )
                }
                return@launch
            }

            translationService.ensureModels().collect { state ->
                _uiState.update {
                    it.copy(
                        downloadState = state,
                        isModelDownloaded = state is DownloadState.Ready,
                        statusMessage = if (state is DownloadState.Ready) "Модель ML Kit успешно загружена!" else null
                    )
                }
            }
        }
    }

    fun downloadOpusModel() {
        viewModelScope.launch {
            val mlService = translationService as? MlKitTranslationService
            if (mlService == null) return@launch

            mlService.downloadOpusModel().collect { state ->
                _uiState.update {
                    it.copy(
                        opusDownloadState = state,
                        isOpusDownloaded = state is DownloadState.Ready,
                        statusMessage = if (state is DownloadState.Ready) "Модель Opus-MT (~180 МБ) успешно загружена!" else null
                    )
                }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
