package com.broeski.launcher.system

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.broeski.launcher.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

data class AppUsageMetrics(
    val lastTimeUsed: Long,
    val totalTimeInForeground: Long,
)

@Singleton
class UsageStatsHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    fun hasUsageAccessPermission(): Boolean = runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return@runCatching false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }.getOrDefault(false)

    fun openUsageAccessSettings(): Boolean {
        val packageIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (packageIntent.resolveActivity(context.packageManager) != null) {
            val launched = runCatching {
                context.startActivity(packageIntent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }

        val fallbackIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
    }

    suspend fun queryTodayUsageMillis(): Map<String, Long> = withContext(ioDispatcher) {
        if (!hasUsageAccessPermission()) return@withContext emptyMap()

        val usageStatsManager = context.getSystemService(UsageStatsManager::class.java)
            ?: return@withContext emptyMap()

        val nowMillis = System.currentTimeMillis()
        val startOfDayMillis = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        if (nowMillis <= startOfDayMillis) return@withContext emptyMap()

        val eventTotals = runCatching {
            val events = usageStatsManager.queryEvents(startOfDayMillis, nowMillis)
                ?: return@runCatching emptyMap()
            val totals = HashMap<String, Long>()
            val activeStarts = HashMap<String, Long>()
            val event = UsageEvents.Event()

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                val ts = event.timeStamp
                when (event.eventType) {
                    EVENT_MOVE_TO_FOREGROUND -> {
                        if (!activeStarts.containsKey(pkg)) {
                            activeStarts[pkg] = ts
                        }
                    }

                    EVENT_MOVE_TO_BACKGROUND,
                    EVENT_ACTIVITY_STOPPED,
                    -> {
                        val started = activeStarts.remove(pkg)
                        if (started != null && ts > started) {
                            totals[pkg] = (totals[pkg] ?: 0L) + (ts - started)
                        }
                    }
                }
            }

            // Close any session still in the foreground up to now.
            for ((pkg, started) in activeStarts) {
                if (nowMillis > started) {
                    totals[pkg] = (totals[pkg] ?: 0L) + (nowMillis - started)
                }
            }

            totals
        }.getOrDefault(emptyMap())

        if (eventTotals.isNotEmpty()) return@withContext eventTotals

        runCatching {
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startOfDayMillis,
                nowMillis,
            ).orEmpty()
            val totals = HashMap<String, Long>()
            for (stat in stats) {
                val pkg = stat.packageName ?: continue
                if (stat.lastTimeUsed >= startOfDayMillis && stat.totalTimeInForeground > 0L) {
                    totals[pkg] = (totals[pkg] ?: 0L) + stat.totalTimeInForeground
                }
            }
            totals
        }.getOrDefault(emptyMap())
    }

    suspend fun queryAppUsageMetrics(lookbackDays: Int = 30): Map<String, AppUsageMetrics> =
        withContext(ioDispatcher) {
            if (!hasUsageAccessPermission()) return@withContext emptyMap()

            val usageStatsManager = context.getSystemService(UsageStatsManager::class.java)
                ?: return@withContext emptyMap()

            val nowMillis = System.currentTimeMillis()
            val startMillis = nowMillis - (lookbackDays.coerceAtLeast(1) * 24L * 60L * 60L * 1000L)

            runCatching {
                val stats = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    startMillis,
                    nowMillis,
                ).orEmpty()
                val metrics = HashMap<String, AppUsageMetrics>()
                for (stat in stats) {
                    val pkg = stat.packageName ?: continue
                    val prev = metrics[pkg]
                    val nextLastUsed = maxOf(prev?.lastTimeUsed ?: 0L, stat.lastTimeUsed)
                    val nextTotal = (prev?.totalTimeInForeground ?: 0L) +
                        stat.totalTimeInForeground.coerceAtLeast(0L)
                    if (nextLastUsed > 0L || nextTotal > 0L) {
                        metrics[pkg] = AppUsageMetrics(
                            lastTimeUsed = nextLastUsed,
                            totalTimeInForeground = nextTotal,
                        )
                    }
                }
                metrics
            }.getOrDefault(emptyMap())
        }

    companion object {
        private const val EVENT_MOVE_TO_FOREGROUND = 1
        private const val EVENT_MOVE_TO_BACKGROUND = 2
        private const val EVENT_ACTIVITY_STOPPED = 23

        fun formatDurationPill(durationMillis: Long): String? {
            if (durationMillis < 60_000L) return null
            val totalMinutes = (durationMillis / 60_000L).toInt()
            if (totalMinutes < 60) {
                return "${totalMinutes}m"
            }
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            return if (minutes == 0) "${hours}h" else "${hours}h ${minutes}m"
        }
    }
}
