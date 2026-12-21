package com.broeski.launcher.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationShadeController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun expandNotificationShade(): Boolean {
        if (tryExpandViaStatusBarReflection()) {
            return true
        }
        if (LauncherAccessibilityService.expandNotifications()) {
            return true
        }
        return false
    }

    fun isAccessibilityFallbackEnabled(): Boolean = LauncherAccessibilityService.isEnabled()

    fun openAccessibilitySettings(): Boolean = runCatching {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    @SuppressLint("WrongConstant", "PrivateApi")
    private fun tryExpandViaStatusBarReflection(): Boolean = runCatching {
        val service = context.getSystemService("statusbar") ?: return@runCatching false
        val statusBarManagerClass = Class.forName("android.app.StatusBarManager")
        val expandMethod = statusBarManagerClass.getMethod("expandNotificationsPanel")
        expandMethod.isAccessible = true
        expandMethod.invoke(service)
        true
    }.getOrDefault(false)
}
