package com.example.lupa.core.config

object AppConfig {
    const val MAX_FREE_USER_BOOKS = 3
    const val MAX_FREE_WORDS = 50

    const val MIN_WORD_LENGTH = 1
    const val MAX_WORD_LENGTH = 60
    const val MAX_SENTENCE_LENGTH = 300
    const val SENTENCE_CONTEXT_PADDING = 120

    const val SM2_DEFAULT_EASE = 2.5f
    const val SM2_MIN_EASE = 1.3f

    const val TRANSLATION_TIMEOUT_MS = 5000L
    const val TRANSLATION_CACHE_CAPACITY = 200

    const val TODAY_CARDS_DEFAULT_LIMIT = 10

    const val KEY_MODELS_READY = "models_ready"
}
