package com.example.lupa.domain.model

enum class TranslationKind {
    WORD,
    SENTENCE
}

data class TranslationDto(
    val text: String,
    val translatedText: String,
    val alternativeTranslations: List<String> = emptyList(),
    val kind: TranslationKind
)
