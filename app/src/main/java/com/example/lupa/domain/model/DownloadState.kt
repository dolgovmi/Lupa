package com.example.lupa.domain.model

sealed class DownloadState {
    object Idle : DownloadState()
    data class Downloading(val progress: Float) : DownloadState()
    object Ready : DownloadState()
    data class Failed(val reason: String) : DownloadState()
}
