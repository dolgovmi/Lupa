package com.example.lupa.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.lupa.core.config.AppConfig

@Entity(
    tableName = "review_cards",
    foreignKeys = [
        ForeignKey(
            entity = WordContextEntity::class,
            parentColumns = ["id"],
            childColumns = ["context_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["context_id"], unique = true)
    ]
)
data class ReviewCardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "context_id")
    val contextId: Long,
    @ColumnInfo(name = "ease")
    val ease: Float = AppConfig.SM2_DEFAULT_EASE,
    @ColumnInfo(name = "interval_days")
    val intervalDays: Int = 0,
    @ColumnInfo(name = "repetitions")
    val repetitions: Int = 0,
    @ColumnInfo(name = "due_at")
    val dueAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "last_reviewed_at")
    val lastReviewedAt: Long? = null
)
