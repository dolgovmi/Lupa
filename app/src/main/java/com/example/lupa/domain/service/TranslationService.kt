package com.example.lupa.domain.service

import com.example.lupa.domain.model.DownloadState
import com.example.lupa.domain.model.TranslationDto
import com.example.lupa.domain.model.TranslationKind
import kotlinx.coroutines.flow.Flow

interface TranslationService {
    suspend fun isReady(): Boolean
    fun ensureModels(): Flow<DownloadState>
    suspend fun translate(text: String, kind: TranslationKind): TranslationDto
    fun clearCache()
}
