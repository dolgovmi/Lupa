package com.example.lupa.domain.service

import com.example.lupa.domain.model.CardDto

interface ReviewService {
    suspend fun getTodayCards(limit: Int = 10): List<CardDto>
    suspend fun gradeCard(cardId: Long, quality: Int)
}
