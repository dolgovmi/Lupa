package com.example.lupa.domain.model

data class SavedWordDto(
    val id: Long,
    val word: String,
    val translation: String,
    val sentence: String,
    val sentenceTranslation: String,
    val bookId: Long?,
    val createdAt: Long
)
