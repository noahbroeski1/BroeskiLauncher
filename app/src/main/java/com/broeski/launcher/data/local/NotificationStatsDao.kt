package com.broeski.launcher.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.broeski.launcher.data.model.NotificationStats
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationStatsDao {
    @Query(
        "SELECT * FROM NotificationStats WHERE packageName = :packageName AND channelId = :channelId LIMIT 1",
    )
    suspend fun getStats(packageName: String, channelId: String): NotificationStats?

    @Upsert
    suspend fun upsert(stats: NotificationStats)

    @Transaction
    suspend fun incrementImportant(
        packageName: String,
        channelId: String,
        timestamp: Long,
    ) {
        val existing = getStats(packageName, channelId)
        val updated = if (existing == null) {
            NotificationStats(
                packageName = packageName,
                channelId = channelId,
                promoCount = 0,
                importantCount = 1,
                lastSeenTimestamp = timestamp,
                dismissedUntilTimestamp = 0L,
            )
        } else {
            existing.copy(
                importantCount = existing.importantCount + 1,
                lastSeenTimestamp = maxOf(existing.lastSeenTimestamp, timestamp),
            )
        }
        upsert(updated)
    }

    @Transaction
    suspend fun incrementPromo(
        packageName: String,
        channelId: String,
        timestamp: Long,
        windowMillis: Long,
    ) {
        val existing = getStats(packageName, channelId)
        val updated = if (existing == null) {
            NotificationStats(
                packageName = packageName,
                channelId = channelId,
                promoCount = 1,
                importantCount = 0,
                lastSeenTimestamp = timestamp,
                dismissedUntilTimestamp = 0L,
            )
        } else {
            val isWindowExpired =
                existing.lastSeenTimestamp > 0L && (timestamp - existing.lastSeenTimestamp) > windowMillis
            val nextPromoCount = if (isWindowExpired) 1 else existing.promoCount + 1
            existing.copy(
                promoCount = nextPromoCount,
                lastSeenTimestamp = maxOf(existing.lastSeenTimestamp, timestamp),
            )
        }
        upsert(updated)
    }

    @Query(
        "UPDATE NotificationStats SET dismissedUntilTimestamp = :dismissedUntilTimestamp " +
            "WHERE packageName = :packageName AND channelId = :channelId",
    )
    suspend fun updateDismissedUntil(
        packageName: String,
        channelId: String,
        dismissedUntilTimestamp: Long,
    )

    @Query(
        "SELECT * FROM NotificationStats " +
            "WHERE promoCount >= :minPromoCount " +
            "AND importantCount = 0 " +
            "AND lastSeenTimestamp >= :windowStartTimestamp " +
            "AND :nowTimestamp > dismissedUntilTimestamp " +
            "ORDER BY promoCount DESC, lastSeenTimestamp DESC",
    )
    fun observePromoOffenders(
        minPromoCount: Int,
        windowStartTimestamp: Long,
        nowTimestamp: Long,
    ): Flow<List<NotificationStats>>
}
