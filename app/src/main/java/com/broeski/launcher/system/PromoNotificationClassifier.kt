package com.broeski.launcher.system

import android.app.Notification

enum class NotificationClassification {
    IMPORTANT,
    PROMO,
    OTHER,
}

object PromoNotificationClassifier {

    private val IMPORTANT_CATEGORIES: Set<String> = setOf(
        Notification.CATEGORY_MESSAGE,
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_ALARM,
        Notification.CATEGORY_NAVIGATION,
    )

    private val PROMO_KEYWORDS: List<String> = listOf(
        "promo",
        "marketing",
        "deals",
        "offers",
        "sale",
        "discount",
        "% off",
        "limited time",
        "free shipping",
        "flash sale",
    )

    fun classify(
        category: String?,
        channelId: String?,
        title: String?,
        text: String?,
    ): NotificationClassification {
        if (category != null && category in IMPORTANT_CATEGORIES) {
            return NotificationClassification.IMPORTANT
        }

        if (category == Notification.CATEGORY_PROMO) {
            return NotificationClassification.PROMO
        }

        val normalizedChannelId = channelId?.replace('_', ' ')?.replace('-', ' ')
        val candidates = listOf(channelId, normalizedChannelId, title, text)
        val hasPromoKeyword = candidates.any { candidate ->
            !candidate.isNullOrEmpty() &&
                PROMO_KEYWORDS.any { keyword -> candidate.contains(keyword, ignoreCase = true) }
        }

        return if (hasPromoKeyword) {
            NotificationClassification.PROMO
        } else {
            NotificationClassification.OTHER
        }
    }
}
