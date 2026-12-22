package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ChallengeType(
    val displayName: String,
    val description: String,
) {
    NONE(
        displayName = "None",
        description = "Launch immediately without a challenge.",
    ),
    DELAY_BREATHE(
        displayName = "Breathe",
        description = "Calm breathing countdown before opening.",
    ),
    MATH_QUIZ(
        displayName = "Math Quiz",
        description = "Solve two quick mental math problems.",
    ),
    TYPING_INTENTION(
        displayName = "Intention",
        description = "Type an intentional phrase to proceed.",
    ),
    PATTERN_MEMORY(
        displayName = "Pattern",
        description = "Repeat a flashed 4-cell grid sequence.",
    ),
}

enum class ChallengeDifficulty(
    val displayName: String,
    val description: String,
) {
    EASY(
        displayName = "Easy",
        description = "Quick single & two-digit addition or subtraction.",
    ),
    MEDIUM(
        displayName = "Medium",
        description = "Single-digit multiplication or two-digit addition/subtraction.",
    ),
    HARD(
        displayName = "Hard",
        description = "Two-digit multiplication and multi-step mental math.",
    ),
}

@Immutable
@Entity(tableName = "app_policies")
data class AppPolicy(
    @PrimaryKey
    val packageName: String,
    val isRestricted: Boolean = false,
    val challengeType: ChallengeType = ChallengeType.NONE,
    val difficulty: ChallengeDifficulty = ChallengeDifficulty.EASY,
    val delaySeconds: Int = DEFAULT_DELAY_SECONDS,
    val dailyLimitMinutes: Int = DEFAULT_DAILY_LIMIT_MINUTES,
    val cooldownMinutes: Int = DEFAULT_COOLDOWN_MINUTES,
    val lastPassedTimestamp: Long = 0L,
) {
    val isActivePolicy: Boolean
        get() = isRestricted && challengeType != ChallengeType.NONE

    fun isCooldownExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!isActivePolicy) return false
        if (cooldownMinutes <= 0 || lastPassedTimestamp <= 0L) return true
        val elapsedMillis = nowMillis - lastPassedTimestamp
        return elapsedMillis < 0L || elapsedMillis >= cooldownMinutes * MILLIS_PER_MINUTE
    }

    fun remainingCooldownMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        if (!isActivePolicy || cooldownMinutes <= 0 || lastPassedTimestamp <= 0L) return 0L
        val elapsedMillis = nowMillis - lastPassedTimestamp
        if (elapsedMillis < 0L) return 0L
        val cooldownMillis = cooldownMinutes * MILLIS_PER_MINUTE
        return (cooldownMillis - elapsedMillis).coerceAtLeast(0L)
    }

    companion object {
        const val DEFAULT_DELAY_SECONDS = 10
        const val DEFAULT_DAILY_LIMIT_MINUTES = 30
        const val DEFAULT_COOLDOWN_MINUTES = 15
        const val MIN_DELAY_SECONDS = 3
        const val MAX_DELAY_SECONDS = 60
        const val MAX_COOLDOWN_MINUTES = 120
        const val MAX_DAILY_LIMIT_MINUTES = 240
        private const val MILLIS_PER_MINUTE = 60_000L
    }
}
