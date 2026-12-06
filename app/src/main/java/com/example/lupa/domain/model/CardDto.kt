package com.example.lupa.domain.model

data class CardDto(
    val cardId: Long,
    val contextId: Long,
    val word: String,
    val translation: String,
    val sentence: String,
    val sentenceTranslation: String,
    val ease: Float,
    val intervalDays: Int,
    val repetitions: Int,
    val dueAt: Long
)
