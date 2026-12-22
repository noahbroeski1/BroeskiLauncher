package com.broeski.launcher.data.repository

import com.broeski.launcher.data.model.NotificationStats
import kotlinx.coroutines.flow.Flow

interface NotificationStatsRepository {
    fun observePromoOffenders(): Flow<List<NotificationStats>>

    fun refreshOffenderWindow(nowMillis: Long = System.currentTimeMillis())

    suspend fun recordImportantNotification(
        packageName: String,
        channelId: String,
        timestampMillis: Long = System.currentTimeMillis(),
    )

    suspend fun recordPromoNotification(
        packageName: String,
        channelId: String,
        timestampMillis: Long = System.currentTimeMillis(),
    )

    suspend fun dismissChannelFor30Days(
        packageName: String,
        channelId: String,
        nowMillis: Long = System.currentTimeMillis(),
    )
}
