package com.broeski.launcher.system

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.broeski.launcher.data.repository.NotificationStatsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PromoDetectorService : NotificationListenerService() {

    @Inject
    lateinit var notificationStatsRepository: NotificationStatsRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
    }

    override fun onListenerDisconnected() {
        isConnected = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val sourcePackage = statusBarNotification.packageName ?: return
        if (sourcePackage == packageName) return

        val notification = statusBarNotification.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val channelId = notification.channelId.orEmpty()
        val category = notification.category
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = listOfNotNull(
            extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
        ).joinToString(" ").ifBlank { null }

        val classification = PromoNotificationClassifier.classify(
            category = category,
            channelId = channelId,
            title = title,
            text = text,
        )

        if (classification == NotificationClassification.OTHER) return

        val timestamp = System.currentTimeMillis()
        serviceScope.launch {
            runCatching {
                when (classification) {
                    NotificationClassification.IMPORTANT -> {
                        notificationStatsRepository.recordImportantNotification(
                            packageName = sourcePackage,
                            channelId = channelId,
                            timestampMillis = timestamp,
                        )
                    }

                    NotificationClassification.PROMO -> {
                        notificationStatsRepository.recordPromoNotification(
                            packageName = sourcePackage,
                            channelId = channelId,
                            timestampMillis = timestamp,
                        )
                    }

                    NotificationClassification.OTHER -> Unit
                }
            }
        }
    }

    override fun onDestroy() {
        isConnected = false
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set
    }
}
