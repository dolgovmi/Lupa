package com.example.lupa.data.service

import com.example.lupa.core.error.AppError
import com.example.lupa.core.error.ErrorCode
import com.example.lupa.data.local.AppDatabase
import com.example.lupa.domain.model.CardDto
import com.example.lupa.domain.service.ReviewService
import com.example.lupa.domain.service.Sm2Scheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ReviewServiceImpl(
    private val database: AppDatabase
) : ReviewService {

    private val reviewCardDao = database.reviewCardDao()
    private val wordDao = database.wordDao()

    override suspend fun getTodayCards(limit: Int): List<CardDto> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cardEntities = reviewCardDao.getTodayCards(now, limit)
        val result = mutableListOf<CardDto>()

        for (card in cardEntities) {
            // Fetch context and word
            val context = database.openHelper.readableDatabase.let { db ->
                val cursor = db.query("SELECT * FROM word_contexts WHERE id = ?", arrayOf(card.contextId))
                if (cursor.moveToFirst()) {
                    val wordId = cursor.getLong(cursor.getColumnIndexOrThrow("word_id"))
                    val sentence = cursor.getString(cursor.getColumnIndexOrThrow("sentence"))
                    val sentenceTranslation = cursor.getString(cursor.getColumnIndexOrThrow("sentence_translation"))
                    cursor.close()

                    val wordCursor = db.query("SELECT * FROM words WHERE id = ?", arrayOf(wordId))
                    var wordText = ""
                    var wordTranslation = ""
                    if (wordCursor.moveToFirst()) {
                        wordText = wordCursor.getString(wordCursor.getColumnIndexOrThrow("text"))
                        wordTranslation = wordCursor.getString(wordCursor.getColumnIndexOrThrow("translation"))
                    }
                    wordCursor.close()

                    Triple(wordText, wordTranslation, Pair(sentence, sentenceTranslation))
                } else {
                    cursor.close()
                    null
                }
            }

            if (context != null) {
                result.add(
                    CardDto(
                        cardId = card.id,
                        contextId = card.contextId,
                        word = context.first,
                        translation = context.second,
                        sentence = context.third.first,
                        sentenceTranslation = context.third.second,
                        ease = card.ease,
                        intervalDays = card.intervalDays,
                        repetitions = card.repetitions,
                        dueAt = card.dueAt
                    )
                )
            }
        }
        result
    }

    override suspend fun gradeCard(cardId: Long, quality: Int) = withContext(Dispatchers.IO) {
        val card = reviewCardDao.getCardById(cardId) ?: throw AppError(ErrorCode.E_NOTFOUND)
        val sm2 = Sm2Scheduler.calculate(
            currentEase = card.ease,
            currentIntervalDays = card.intervalDays,
            currentRepetitions = card.repetitions,
            quality = quality
        )

        reviewCardDao.updateCardState(
            cardId = cardId,
            ease = sm2.ease,
            intervalDays = sm2.intervalDays,
            repetitions = sm2.repetitions,
            dueAt = sm2.dueAt,
            lastReviewedAt = System.currentTimeMillis()
        )
    }
}
