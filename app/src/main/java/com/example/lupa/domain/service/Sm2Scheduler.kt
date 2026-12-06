package com.example.lupa.domain.service

import com.example.lupa.core.config.AppConfig
import kotlin.math.max
import kotlin.math.roundToInt

data class Sm2Result(
    val ease: Float,
    val intervalDays: Int,
    val repetitions: Int,
    val dueAt: Long
)

object Sm2Scheduler {

    fun calculate(
        currentEase: Float,
        currentIntervalDays: Int,
        currentRepetitions: Int,
        quality: Int // 2 (forgot), 3 (hard), 5 (easy)
    ): Sm2Result {
        val ease = if (quality < 3) {
            currentEase
        } else {
            max(
                AppConfig.SM2_MIN_EASE,
                currentEase + 0.1f - (5 - quality) * (0.08f + (5 - quality) * 0.02f)
            )
        }

        val intervalDays: Int
        val repetitions: Int

        if (quality < 3) {
            repetitions = 0
            intervalDays = 1
        } else {
            repetitions = currentRepetitions + 1
            intervalDays = when (currentRepetitions) {
                0 -> 1
                1 -> 6
                else -> (currentIntervalDays * ease).roundToInt()
            }
        }

        val dueAt = System.currentTimeMillis() + intervalDays * 24L * 60L * 60L * 1000L

        return Sm2Result(
            ease = ease,
            intervalDays = intervalDays,
            repetitions = repetitions,
            dueAt = dueAt
        )
    }
}
