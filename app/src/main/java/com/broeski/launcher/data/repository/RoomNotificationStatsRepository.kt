package com.broeski.launcher.data.repository

import com.broeski.launcher.data.local.NotificationStatsDao
import com.broeski.launcher.data.model.NotificationStats
import com.broeski.launcher.di.IoDispatcher
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

@Singleton
class RoomNotificationStatsRepository @Inject constructor(
    private val notificationStatsDao: NotificationStatsDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : NotificationStatsRepository {

    private val windowRefreshTime = MutableStateFlow(System.currentTimeMillis())

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observePromoOffenders(): Flow<List<NotificationStats>> =
        windowRefreshTime
            .flatMapLatest { now ->
                notificationStatsDao.observePromoOffenders(
                    minPromoCount = NotificationStats.MIN_OFFENDER_PROMO_COUNT,
                    windowStartTimestamp = now - NotificationStats.OFFENDER_WINDOW_MILLIS,
                    nowTimestamp = now,
                )
            }
            .flowOn(ioDispatcher)

    override fun refreshOffenderWindow(nowMillis: Long) {
        windowRefreshTime.value = nowMillis
    }

    override suspend fun recordImportantNotification(
        packageName: String,
        channelId: String,
        timestampMillis: Long,
    ) {
        withContext(ioDispatcher) {
            notificationStatsDao.incrementImportant(
                packageName = packageName,
                channelId = channelId,
                timestamp = timestampMillis,
            )
        }
    }

    override suspend fun recordPromoNotification(
        packageName: String,
        channelId: String,
        timestampMillis: Long,
    ) {
        withContext(ioDispatcher) {
            notificationStatsDao.incrementPromo(
                packageName = packageName,
                channelId = channelId,
                timestamp = timestampMillis,
                windowMillis = NotificationStats.OFFENDER_WINDOW_MILLIS,
            )
        }
    }

    override suspend fun dismissChannelFor30Days(
        packageName: String,
        channelId: String,
        nowMillis: Long,
    ) {
        withContext(ioDispatcher) {
            notificationStatsDao.updateDismissedUntil(
                packageName = packageName,
                channelId = channelId,
                dismissedUntilTimestamp = nowMillis + NotificationStats.KEEP_DISMISS_DURATION_MILLIS,
            )
        }
    }
}
