package com.example.lupa.domain.service

import com.example.lupa.domain.model.SavedWordDto

interface WordService {
    suspend fun save(
        bookId: Long?,
        word: String,
        translation: String,
        sentence: String,
        sentenceTranslation: String
    ): SavedWordDto

    suspend fun listWords(): List<SavedWordDto>
    suspend fun deleteWord(wordId: Long)
}
