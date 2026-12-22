package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity

@Immutable
@Entity(
    tableName = "NotificationStats",
    primaryKeys = ["packageName", "channelId"],
)
data class NotificationStats(
    val packageName: String,
    val channelId: String,
    val promoCount: Int = 0,
    val importantCount: Int = 0,
    val lastSeenTimestamp: Long = 0L,
    val dismissedUntilTimestamp: Long = 0L,
) {
    companion object {
        const val MIN_OFFENDER_PROMO_COUNT = 5
        const val OFFENDER_WINDOW_MILLIS = 7L * 24 * 60 * 60 * 1000
        const val KEEP_DISMISS_DURATION_MILLIS = 30L * 24 * 60 * 60 * 1000
    }
}
