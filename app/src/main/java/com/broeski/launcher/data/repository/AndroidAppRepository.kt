package com.broeski.launcher.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.DisplayMetrics
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.broeski.launcher.data.iconpack.IconPackManager
import com.broeski.launcher.data.iconpack.LoadedIconPack
import com.broeski.launcher.data.model.AppInfo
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
    ): List<AppInfo> =
        withContext(ioDispatcher) {
            if (forceRefresh) {
                iconCache.clear()
                iconPackManager.clearCache()
            }

            val iconPack = iconPackPackageName
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { iconPackManager.loadIconPack(it) }

            val ownPackage = context.packageName
            val seenKeys = HashSet<Pair<ComponentName, UserHandle>>()
            val apps = ArrayList<AppInfo>()

            val loadedFromLauncherApps = loadViaLauncherApps(
                ownPackage = ownPackage,
                iconPack = iconPack,
                iconPackPackageName = iconPackPackageName,
                seenKeys = seenKeys,
                out = apps,
            )
            if (!loadedFromLauncherApps) {
                loadViaPackageManager(
                    ownPackage = ownPackage,
                    iconPack = iconPack,
                    iconPackPackageName = iconPackPackageName,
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
                val cacheKey = iconCacheKey(iconPackPackageName, component, info.user)
                val icon = iconCache[cacheKey] ?: (
                    iconPack?.let { iconPackManager.loadIcon(it, component, iconSizePx) }
                        ?: rasterizeIcon { info.getBadgedIcon(DisplayMetrics.DENSITY_DEFAULT) }
                    )?.also { iconCache[cacheKey] = it }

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
            val cacheKey = iconCacheKey(iconPackPackageName, component, currentUser)
            val icon = iconCache[cacheKey] ?: (
                iconPack?.let { iconPackManager.loadIcon(it, component, iconSizePx) }
                    ?: rasterizeIcon { resolveInfo.loadIcon(packageManager) }
                )?.also { iconCache[cacheKey] = it }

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
                trySend(Unit)
            }

            override fun onPackageAdded(packageName: String, user: UserHandle) {
                evictPackageIcons(packageName, user)
                iconPackManager.clearCache()
                trySend(Unit)
            }

            override fun onPackageChanged(packageName: String, user: UserHandle) {
                evictPackageIcons(packageName, user)
                iconPackManager.clearCache()
                trySend(Unit)
            }

            override fun onPackagesAvailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) {
                packageNames.forEach { evictPackageIcons(it, user) }
                iconPackManager.clearCache()
                trySend(Unit)
            }

            override fun onPackagesUnavailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) {
                packageNames.forEach { evictPackageIcons(it, user) }
                iconPackManager.clearCache()
                trySend(Unit)
            }
        }

        la.registerCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose {
            runCatching { la.unregisterCallback(callback) }
        }
    }

    override fun launchApp(app: AppInfo): Boolean {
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
}
