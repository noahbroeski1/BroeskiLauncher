package com.broeski.launcher.data.local

import androidx.room.TypeConverter
import com.broeski.launcher.data.model.ChallengeDifficulty
import com.broeski.launcher.data.model.ChallengeType

class PolicyTypeConverters {
    @TypeConverter
    fun fromChallengeType(type: ChallengeType): String = type.name

    @TypeConverter
    fun toChallengeType(value: String): ChallengeType =
        runCatching { ChallengeType.valueOf(value) }.getOrDefault(ChallengeType.NONE)

    @TypeConverter
    fun fromChallengeDifficulty(difficulty: ChallengeDifficulty): String = difficulty.name

    @TypeConverter
    fun toChallengeDifficulty(value: String): ChallengeDifficulty =
        runCatching { ChallengeDifficulty.valueOf(value) }.getOrDefault(ChallengeDifficulty.EASY)
}
