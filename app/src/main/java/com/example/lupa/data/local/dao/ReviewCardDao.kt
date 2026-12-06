package com.example.lupa.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lupa.data.local.entity.ReviewCardEntity

@Dao
interface ReviewCardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: ReviewCardEntity): Long

    @Query("SELECT * FROM review_cards WHERE due_at <= :now ORDER BY due_at ASC LIMIT :limit")
    suspend fun getTodayCards(now: Long, limit: Int): List<ReviewCardEntity>

    @Query("SELECT * FROM review_cards WHERE id = :cardId LIMIT 1")
    suspend fun getCardById(cardId: Long): ReviewCardEntity?

    @Query("UPDATE review_cards SET ease = :ease, interval_days = :intervalDays, repetitions = :repetitions, due_at = :dueAt, last_reviewed_at = :lastReviewedAt WHERE id = :cardId")
    suspend fun updateCardState(
        cardId: Long,
        ease: Float,
        intervalDays: Int,
        repetitions: Int,
        dueAt: Long,
        lastReviewedAt: Long
    )
}
