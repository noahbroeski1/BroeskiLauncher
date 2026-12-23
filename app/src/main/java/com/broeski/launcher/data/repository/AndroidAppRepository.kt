package com.broeski.launcher.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.broeski.launcher.data.iconpack.IconComposer
import com.broeski.launcher.data.iconpack.IconPackManager
import com.broeski.launcher.data.iconpack.LoadedIconPack
import com.broeski.launcher.data.iconpack.ResolvedIconPackSpec
import com.broeski.launcher.data.model.AppIconOverrideMode
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

@Singleton
class AndroidAppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val iconPackManager: IconPackManager,
    private val iconComposer: IconComposer,
) : AppRepository {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager: UserManager? =
        context.getSystemService(Context.USER_SERVICE) as? UserManager
    private val packageManager: PackageManager = context.packageManager

    private val iconSizePx: Int =
        (48f * context.resources.displayMetrics.density).roundToInt().coerceIn(72, 192)

    override suspend fun getInstalledApps(
        forceRefresh: Boolean,
        iconPackPackageName: String?,
        customIconPackConfig: CustomIconPackConfig?,
        appIconOverrides: Map<String, AppIconOverrideMode>,
    ): List<AppInfo> =
        withContext(ioDispatcher) {
            if (forceRefresh) {
                iconCache.clear()
                iconPackManager.clearCache()
                iconComposer.clearCache()
            }

            val resolvedCustomSpec = customIconPackConfig
                ?.takeIf { it.isEnabled }
                ?.let { iconComposer.resolveSpec(it) }
            if (resolvedCustomSpec != null) {
                iconComposer.invalidateOtherConfigs(resolvedCustomSpec)
            } else {
                iconComposer.clearCache()
            }

            val iconPack = if (resolvedCustomSpec == null) {
                iconPackPackageName
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { iconPackManager.loadIconPack(it) }
            } else {
                null
            }

            val ownPackage = context.packageName
            val seenKeys = HashSet<Pair<ComponentName, UserHandle>>()
            val apps = ArrayList<AppInfo>()

            val loadedFromLauncherApps = loadViaLauncherApps(
                ownPackage = ownPackage,
                iconPack = iconPack,
                iconPackPackageName = iconPackPackageName,
                customSpec = resolvedCustomSpec,
                appIconOverrides = appIconOverrides,
                seenKeys = seenKeys,
                out = apps,
            )
            if (!loadedFromLauncherApps) {
                loadViaPackageManager(
                    ownPackage = ownPackage,
                    iconPack = iconPack,
                    iconPackPackageName = iconPackPackageName,
                    customSpec = resolvedCustomSpec,
                    appIconOverrides = appIconOverrides,
                    seenKeys = seenKeys,
                    out = apps,
                )
            }

            apps.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            apps
        }

    private fun loadViaLauncherApps(
        ownPackage: String,
        iconPack: LoadedIconPack?,
        iconPackPackageName: String?,
        customSpec: ResolvedIconPackSpec?,
        appIconOverrides: Map<String, AppIconOverrideMode>,
        seenKeys: MutableSet<Pair<ComponentName, UserHandle>>,
        out: MutableList<AppInfo>,
    ): Boolean {
        val la = launcherApps ?: return false
        val profiles = runCatching { userManager?.userProfiles }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(Process.myUserHandle())

        for (profile in profiles) {
            val activityInfos = runCatching { la.getActivityList(null, profile) }.getOrNull()
                ?: continue
            for (info in activityInfos) {
                val component = info.componentName
                val pkg = component.packageName
                if (pkg == ownPackage) continue

                val key = component to info.user
                if (!seenKeys.add(key)) continue

                val label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                val icon = if (customSpec != null) {
                    val overrideMode = appIconOverrides[component.flattenToShortString()]
                        ?: appIconOverrides[pkg]
                        ?: AppIconOverrideMode.AUTO
                    iconComposer.composeIconBlocking(
                        packageName = pkg,
                        spec = customSpec.withAppOverride(overrideMode),
                        componentName = component,
                        userHandle = info.user,
                        drawableProvider = { info.getIcon(0) },
                        sizePx = iconSizePx,
                    ) ?: rasterizeIcon { info.getBadgedIcon(0) }
                } else {
                    val cacheKey = iconCacheKey(iconPackPackageName, component, info.user)
                    iconCache[cacheKey] ?: (
                        iconPack?.let { iconPackManager.loadIcon(it, component, iconSizePx) }
                            ?: rasterizeIcon { info.getBadgedIcon(0) }
                        )?.also { iconCache[cacheKey] = it }
                }

                out.add(
                    AppInfo(
                        label = label,
                        packageName = pkg,
                        componentName = component,
                        userHandle = info.user,
                        icon = icon,
                        originalLabel = label,
                    ),
                )
            }
        }
        return out.isNotEmpty()
    }

    private fun loadViaPackageManager(
        ownPackage: String,
        iconPack: LoadedIconPack?,
        iconPackPackageName: String?,
        customSpec: ResolvedIconPackSpec?,
        appIconOverrides: Map<String, AppIconOverrideMode>,
        seenKeys: MutableSet<Pair<ComponentName, UserHandle>>,
        out: MutableList<AppInfo>,
    ) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        val currentUser = Process.myUserHandle()
        for (resolveInfo in resolveInfos) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val pkg = activityInfo.packageName
            if (pkg == ownPackage) continue

            val component = ComponentName(pkg, activityInfo.name)
            val key = component to currentUser
            if (!seenKeys.add(key)) continue

            val label = resolveInfo.loadLabel(packageManager)?.toString()?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: pkg
            val icon = if (customSpec != null) {
                val overrideMode = appIconOverrides[component.flattenToShortString()]
                    ?: appIconOverrides[pkg]
                    ?: AppIconOverrideMode.AUTO
                iconComposer.composeIconBlocking(
                    packageName = pkg,
                    spec = customSpec.withAppOverride(overrideMode),
                    componentName = component,
                    userHandle = currentUser,
                    drawableProvider = { resolveInfo.loadIcon(packageManager) },
                    sizePx = iconSizePx,
                ) ?: rasterizeIcon { resolveInfo.loadIcon(packageManager) }
            } else {
                val cacheKey = iconCacheKey(iconPackPackageName, component, currentUser)
                iconCache[cacheKey] ?: (
                    iconPack?.let { iconPackManager.loadIcon(it, component, iconSizePx) }
                        ?: rasterizeIcon { resolveInfo.loadIcon(packageManager) }
                    )?.also { iconCache[cacheKey] = it }
            }

            out.add(
                AppInfo(
                    label = label,
                    packageName = pkg,
                    componentName = component,
                    userHandle = currentUser,
                    icon = icon,
                    originalLabel = label,
                ),
            )
        }
    }

    private fun rasterizeIcon(drawableProvider: () -> Drawable?): ImageBitmap? = runCatching {
        drawableProvider()
            ?.toBitmap(width = iconSizePx, height = iconSizePx)
            ?.asImageBitmap()
    }.getOrNull()

    private fun iconCacheKey(
        iconPackPackageName: String?,
        componentName: ComponentName,
        userHandle: UserHandle,
    ): String = "${iconPackPackageName.orEmpty()}|${componentName.flattenToShortString()}:${userHandle.hashCode()}"

    private fun evictPackageIcons(packageName: String, userHandle: UserHandle) {
        val needle = "|$packageName/"
        val suffix = ":${userHandle.hashCode()}"
        iconCache.keys.removeAll { key -> key.contains(needle) && key.endsWith(suffix) }
    }

    override fun observeAppChanges(): Flow<Unit> = callbackFlow {
        val la = launcherApps
        if (la == null) {
            close()
            return@callbackFlow
        }

        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) {
                evictPackageIcons(packageName, user)
                iconPackManager.clearCache()
                iconComposer.invalidateForPackage(packageName)
                trySend(Unit)
            }

            override fun onPackageAdded(packageName: String, user: UserHandle) {
                evictPackageIcons(packageName, user)
                iconPackManager.clearCache()
                iconComposer.invalidateForPackage(packageName)
                trySend(Unit)
            }

            override fun onPackageChanged(packageName: String, user: UserHandle) {
                evictPackageIcons(packageName, user)
                iconPackManager.clearCache()
                iconComposer.invalidateForPackage(packageName)
                trySend(Unit)
            }

            override fun onPackagesAvailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) {
                packageNames.forEach {
                    evictPackageIcons(it, user)
                    iconComposer.invalidateForPackage(it)
                }
                iconPackManager.clearCache()
                trySend(Unit)
            }

            override fun onPackagesUnavailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) {
                packageNames.forEach {
                    evictPackageIcons(it, user)
                    iconComposer.invalidateForPackage(it)
                }
                iconPackManager.clearCache()
                trySend(Unit)
            }

            override fun onShortcutsChanged(
                packageName: String,
                shortcuts: MutableList<ShortcutInfo>,
                user: UserHandle,
            ) {
                if (shortcuts.any { it.isPinned }) {
                    evictPackageIcons(packageName, user)
                    trySend(Unit)
                }
            }
        }

        la.registerCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose {
            runCatching { la.unregisterCallback(callback) }
        }
    }

    override fun launchApp(app: AppInfo): Boolean {
        val shortcutId = app.shortcutId
        if (shortcutId != null) {
            return runCatching {
                val la = launcherApps ?: return@runCatching false
                la.startShortcut(app.packageName, shortcutId, null, null, app.userHandle)
                true
            }.getOrDefault(false)
        }

        val launchedViaLauncherApps = runCatching {
            val la = launcherApps ?: return@runCatching false
            la.startMainActivity(app.componentName, app.userHandle, null, null)
            true
        }.getOrDefault(false)

        if (launchedViaLauncherApps) return true

        return runCatching {
            val intent = packageManager.getLaunchIntentForPackage(app.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ?: return@runCatching false
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    override suspend fun getAppShortcuts(app: AppInfo): List<AppShortcutItem> =
        withContext(ioDispatcher) {
            if (app.isPinnedShortcut) return@withContext emptyList()
            val la = launcherApps ?: return@withContext emptyList()
            if (!la.hasShortcutHostPermission()) return@withContext emptyList()

            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(app.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            }

            val rawShortcuts = runCatching {
                la.getShortcuts(query, app.userHandle)
            }.getOrNull().orEmpty()

            val shortcutIconSizePx = (iconSizePx * 0.75f).roundToInt().coerceIn(48, 128)

            rawShortcuts
                .filter { it.isEnabled }
                .sortedWith(
                    compareBy<ShortcutInfo>(
                        { if (it.isDeclaredInManifest) 0 else if (it.isDynamic) 1 else 2 },
                        { it.rank },
                    ),
                )
                .distinctBy { it.id }
                .take(MAX_CONTEXT_SHORTCUTS)
                .map { info ->
                    val label = info.shortLabel?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                        ?: info.longLabel?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                        ?: info.id
                    val icon = runCatching {
                        val drawable = la.getShortcutBadgedIconDrawable(info, 0)
                            ?: la.getShortcutIconDrawable(info, 0)
                        drawable
                            ?.toBitmap(width = shortcutIconSizePx, height = shortcutIconSizePx)
                            ?.asImageBitmap()
                    }.getOrNull()

                    AppShortcutItem(
                        id = info.id,
                        packageName = info.`package`,
                        userHandle = info.userHandle ?: app.userHandle,
                        label = label,
                        icon = icon,
                        isPinned = info.isPinned,
                        isDynamic = info.isDynamic,
                        isDeclaredInManifest = info.isDeclaredInManifest,
                    )
                }
        }

    override fun launchShortcut(shortcut: AppShortcutItem): Boolean = runCatching {
        val la = launcherApps ?: return@runCatching false
        la.startShortcut(shortcut.packageName, shortcut.id, null, null, shortcut.userHandle)
        true
    }.getOrDefault(false)

    override fun openAppInfo(app: AppInfo): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", app.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    override fun requestUninstallApp(app: AppInfo): Boolean = runCatching {
        val intent = Intent(
            Intent.ACTION_DELETE,
            Uri.fromParts("package", app.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    override fun launchCalendarApp(overridePackage: String?): Boolean {
        val cleanedOverride = overridePackage?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanedOverride != null) {
            if (tryStartActivity(packageManager.getLaunchIntentForPackage(cleanedOverride))) {
                return true
            }
        }
        if (tryStartActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR))) {
            return true
        }
        if (tryStartActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))) {
            return true
        }
        val timeUri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(System.currentTimeMillis().toString())
            .build()
        if (tryStartActivity(Intent(Intent.ACTION_VIEW, timeUri))) {
            return true
        }
        return tryStartActivity(Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI))
    }

    override fun launchClockApp(overridePackage: String?): Boolean {
        val cleanedOverride = overridePackage?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanedOverride != null) {
            if (tryStartActivity(packageManager.getLaunchIntentForPackage(cleanedOverride))) {
                return true
            }
        }
        if (tryStartActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))) {
            return true
        }
        if (tryStartActivity(Intent(Intent.ACTION_MAIN).addCategory(CATEGORY_APP_CLOCK))) {
            return true
        }
        if (tryStartActivity(Intent(AlarmClock.ACTION_SHOW_TIMERS))) {
            return true
        }
        for (pkg in FALLBACK_CLOCK_PACKAGES) {
            if (tryStartActivity(packageManager.getLaunchIntentForPackage(pkg))) {
                return true
            }
        }
        return false
    }

    override fun openBatterySettings(): Boolean {
        if (tryStartActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY))) {
            return true
        }
        return tryStartActivity(Intent(Settings.ACTION_SETTINGS))
    }

    private fun tryStartActivity(intent: Intent?): Boolean {
        if (intent == null) return false
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    private companion object {
        const val MAX_CONTEXT_SHORTCUTS = 6
        const val CATEGORY_APP_CLOCK = "android.intent.category.APP_CLOCK"
        val FALLBACK_CLOCK_PACKAGES = listOf(
            "com.google.android.deskclock",
            "com.sec.android.app.clockpackage",
            "com.android.deskclock",
            "com.oneplus.deskclock",
        )
    }
}
