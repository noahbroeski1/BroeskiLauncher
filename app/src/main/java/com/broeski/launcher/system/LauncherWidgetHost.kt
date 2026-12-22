package com.broeski.launcher.system

import android.app.Activity
import android.app.ActivityOptions
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.UserHandle
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.hypot
import kotlin.math.roundToInt

@Singleton
class LauncherWidgetHost @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val appWidgetManager: AppWidgetManager? =
        AppWidgetManager.getInstance(context)
    private val appWidgetHost = LauncherAppWidgetHost(context, APPWIDGET_HOST_ID)
    private var isListening: Boolean = false

    fun startListening() {
        if (isListening) return
        runCatching {
            appWidgetHost.startListening()
            isListening = true
        }
    }

    fun stopListening() {
        if (!isListening) return
        runCatching {
            appWidgetHost.stopListening()
        }
        isListening = false
    }

    fun allocateAppWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteAppWidgetId(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        runCatching {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? = runCatching {
        appWidgetManager?.getAppWidgetInfo(appWidgetId)
    }.getOrNull()

    fun getInstalledProviders(): List<AppWidgetProviderInfo> = runCatching {
        appWidgetManager?.installedProviders.orEmpty()
    }.getOrDefault(emptyList())

    fun resolveWidgetLabel(appWidgetId: Int): String {
        val info = getAppWidgetInfo(appWidgetId) ?: return "Widget #$appWidgetId"
        return resolveProviderLabel(info) ?: "Widget #$appWidgetId"
    }

    fun resolveProviderLabel(info: AppWidgetProviderInfo): String? = runCatching {
        info.loadLabel(context.packageManager)?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun resolveProviderDescription(info: AppWidgetProviderInfo): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return runCatching {
            info.loadDescription(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun resolveAppLabel(packageName: String): String = runCatching {
        val pm = context.packageManager
        val appInfo = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(appInfo).toString().trim().takeIf { it.isNotEmpty() }
    }.getOrNull() ?: packageName

    fun loadAppIcon(packageName: String, sizePx: Int = 96): ImageBitmap? = runCatching {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        drawable.toBitmap(sizePx, sizePx).asImageBitmap()
    }.getOrNull()

    fun loadWidgetIcon(info: AppWidgetProviderInfo, sizePx: Int = 96): ImageBitmap? = runCatching {
        val drawable = info.loadIcon(context, 0)
            ?: info.loadIcon(context, context.resources.displayMetrics.densityDpi)
            ?: return@runCatching null
        drawable.toBitmap(sizePx, sizePx).asImageBitmap()
    }.getOrNull()

    fun loadWidgetPreviewImage(
        info: AppWidgetProviderInfo,
        maxWidthPx: Int = 360,
        maxHeightPx: Int = 220,
    ): ImageBitmap? = runCatching {
        val drawable = info.loadPreviewImage(context, 0)
            ?: info.loadPreviewImage(context, context.resources.displayMetrics.densityDpi)
            ?: return@runCatching null
        val intrinsicW = drawable.intrinsicWidth
        val intrinsicH = drawable.intrinsicHeight
        val (targetW, targetH) = if (intrinsicW > 0 && intrinsicH > 0) {
            val scale = minOf(
                maxWidthPx.toFloat() / intrinsicW.toFloat(),
                maxHeightPx.toFloat() / intrinsicH.toFloat(),
            ).coerceAtMost(1f)
            (intrinsicW * scale).roundToInt().coerceAtLeast(1) to
                (intrinsicH * scale).roundToInt().coerceAtLeast(1)
        } else {
            240.coerceAtMost(maxWidthPx) to 160.coerceAtMost(maxHeightPx)
        }
        drawable.toBitmap(targetW, targetH).asImageBitmap()
    }.getOrNull()

    fun getDefaultCellSizePx(): Pair<Float, Float> {
        val px = 88f * context.resources.displayMetrics.density
        return px to px
    }

    fun requiresInitialConfiguration(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val isOptional =
                (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0
            return !isOptional
        }
        return true
    }

    fun isReconfigurable(info: AppWidgetProviderInfo): Boolean {
        if (info.configure == null) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
        } else {
            false
        }
    }

    fun bindAppWidgetIdIfAllowed(
        appWidgetId: Int,
        provider: ComponentName,
        profile: UserHandle? = null,
    ): Boolean {
        val manager = appWidgetManager ?: return false
        return runCatching {
            if (profile != null) {
                manager.bindAppWidgetIdIfAllowed(appWidgetId, profile, provider, null)
            } else {
                manager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
            }
        }.getOrDefault(false)
    }

    fun buildPickIntent(appWidgetId: Int): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putParcelableArrayListExtra(
                AppWidgetManager.EXTRA_CUSTOM_INFO,
                ArrayList<AppWidgetProviderInfo>(),
            )
            putParcelableArrayListExtra(
                AppWidgetManager.EXTRA_CUSTOM_EXTRAS,
                ArrayList<Bundle>(),
            )
        }

    fun buildBindIntent(
        appWidgetId: Int,
        provider: ComponentName,
        profile: UserHandle? = null,
    ): Intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        if (profile != null) {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, profile)
        }
    }

    fun startConfigureActivity(
        activity: Activity,
        appWidgetId: Int,
        requestCode: Int,
    ): Boolean {
        val info = getAppWidgetInfo(appWidgetId) ?: return false
        val configureComponent = info.configure ?: return false

        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic().apply {
                pendingIntentBackgroundActivityStartMode =
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            }.toBundle()
        } else {
            null
        }

        val startedViaHost = runCatching {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                requestCode,
                options,
            )
            true
        }.getOrDefault(false)

        if (startedViaHost) return true

        return runCatching {
            val fallbackIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = configureComponent
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            @Suppress("DEPRECATION")
            activity.startActivityForResult(fallbackIntent, requestCode, options)
            true
        }.getOrDefault(false)
    }

    fun createHostView(
        hostContext: Context,
        appWidgetId: Int,
    ): LauncherAppWidgetHostView? {
        val info = getAppWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(hostContext, appWidgetId, info) as LauncherAppWidgetHostView
        }.getOrNull()
    }

    fun updateWidgetSize(
        hostView: AppWidgetHostView,
        widthDp: Int,
        heightDp: Int,
    ) {
        if (widthDp <= 0 || heightDp <= 0) return
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetSize(
                    options,
                    listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())),
                )
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(options, widthDp, heightDp, widthDp, heightDp)
            }
        }
    }

    companion object {
        const val APPWIDGET_HOST_ID = 1024
    }
}

private class LauncherAppWidgetHost(
    context: Context,
    hostId: Int,
) : AppWidgetHost(context, hostId) {
    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?,
    ): AppWidgetHostView = LauncherAppWidgetHostView(context)
}

class LauncherAppWidgetHostView(context: Context) : AppWidgetHostView(context) {
    var onLongPress: (() -> Unit)? = null
    var onLongPressDragStart: ((startRawX: Float, startRawY: Float, currentRawX: Float, currentRawY: Float) -> Unit)? = null
    var onLongPressDragMove: ((rawX: Float, rawY: Float) -> Unit)? = null
    var onLongPressDragEnd: (() -> Unit)? = null
    var onLongPressDragCancel: (() -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()
    private var downX = 0f
    private var downY = 0f
    private var downRawX = 0f
    private var downRawY = 0f
    private var hasPerformedLongPress = false
    private var isDraggingAfterLongPress = false
    private var pendingLongPress = false

    private val longPressRunnable = Runnable {
        if (!pendingLongPress) return@Runnable
        pendingLongPress = false
        hasPerformedLongPress = true
        parent?.requestDisallowInterceptTouchEvent(true)
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        if (onLongPressDragStart == null) {
            onLongPress?.invoke()
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (onLongPress == null && onLongPressDragStart == null) {
            return super.onInterceptTouchEvent(ev)
        }

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                downRawX = ev.rawX
                downRawY = ev.rawY
                hasPerformedLongPress = false
                isDraggingAfterLongPress = false
                scheduleLongPress()
            }

            MotionEvent.ACTION_MOVE -> {
                if (pendingLongPress) {
                    val distance = hypot(ev.x - downX, ev.y - downY)
                    if (distance > touchSlop) {
                        clearPendingLongPress()
                    }
                } else if (hasPerformedLongPress) {
                    handlePostLongPressMove(ev)
                    return true
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL,
            -> {
                if (hasPerformedLongPress) {
                    finishPostLongPress(cancelled = ev.actionMasked == MotionEvent.ACTION_CANCEL)
                    return true
                }
                clearPendingLongPress()
            }
        }

        return hasPerformedLongPress || super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (hasPerformedLongPress) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> handlePostLongPressMove(ev)
                MotionEvent.ACTION_UP -> finishPostLongPress(cancelled = false)
                MotionEvent.ACTION_CANCEL -> finishPostLongPress(cancelled = true)
            }
            return true
        }
        val handled = super.onTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_DOWN && !handled) {
            clearPendingLongPress()
        }
        return handled
    }

    private fun handlePostLongPressMove(ev: MotionEvent) {
        if (!isDraggingAfterLongPress) {
            val distance = hypot(ev.rawX - downRawX, ev.rawY - downRawY)
            if (distance > touchSlop) {
                isDraggingAfterLongPress = true
                onLongPressDragStart?.invoke(downRawX, downRawY, ev.rawX, ev.rawY)
            }
        } else {
            onLongPressDragMove?.invoke(ev.rawX, ev.rawY)
        }
    }

    private fun finishPostLongPress(cancelled: Boolean) {
        val wasDragging = isDraggingAfterLongPress
        val hadLongPress = hasPerformedLongPress
        clearPendingLongPress()
        hasPerformedLongPress = false
        isDraggingAfterLongPress = false
        parent?.requestDisallowInterceptTouchEvent(false)
        when {
            wasDragging && cancelled -> onLongPressDragCancel?.invoke()
            wasDragging -> onLongPressDragEnd?.invoke()
            hadLongPress && !cancelled && onLongPressDragStart != null -> onLongPress?.invoke()
        }
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        clearPendingLongPress()
    }

    override fun onDetachedFromWindow() {
        clearPendingLongPress()
        if (isDraggingAfterLongPress) {
            isDraggingAfterLongPress = false
            hasPerformedLongPress = false
            onLongPressDragCancel?.invoke()
        }
        super.onDetachedFromWindow()
    }

    private fun scheduleLongPress() {
        clearPendingLongPress()
        pendingLongPress = true
        postDelayed(longPressRunnable, longPressTimeoutMs)
    }

    private fun clearPendingLongPress() {
        if (pendingLongPress) {
            pendingLongPress = false
            removeCallbacks(longPressRunnable)
        }
    }
}
