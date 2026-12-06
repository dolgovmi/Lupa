package com.example.lupa.domain.model

data class BookDto(
    val id: Long,
    val title: String,
    val authors: List<String>,
    val filePath: String,
    val isBuiltin: Boolean,
    val addedAt: Long,
    val lastLocator: String?
)
