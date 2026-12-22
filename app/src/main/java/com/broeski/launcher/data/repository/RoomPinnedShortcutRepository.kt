package com.broeski.launcher.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.broeski.launcher.data.local.PinnedShortcutDao
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.PinnedShortcutEntity
import com.broeski.launcher.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class RoomPinnedShortcutRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pinnedShortcutDao: PinnedShortcutDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PinnedShortcutRepository {

    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager: UserManager? =
        context.getSystemService(Context.USER_SERVICE) as? UserManager

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val iconSizePx: Int =
        (48f * context.resources.displayMetrics.density).roundToInt().coerceIn(72, 192)

    override fun observePinnedShortcuts(): Flow<List<AppInfo>> =
        pinnedShortcutDao.observeAllPinnedShortcuts()
            .map { entities -> entities.map { it.toAppInfo() } }
            .flowOn(ioDispatcher)

    override suspend fun savePinnedShortcut(shortcutInfo: ShortcutInfo): String =
        withContext(ioDispatcher) {
            val userHandle = shortcutInfo.userHandle ?: Process.myUserHandle()
            val userSerialNumber = runCatching {
                userManager?.getSerialNumberForUser(userHandle)
            }.getOrNull() ?: 0L
            val packageName = shortcutInfo.`package`
            val shortcutId = shortcutInfo.id
            val label = shortcutInfo.shortLabel?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                ?: shortcutInfo.longLabel?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                ?: shortcutId
            val shortcutKey = PinnedShortcutEntity.buildKey(
                packageName = packageName,
                shortcutId = shortcutId,
                userSerialNumber = userSerialNumber,
            )
            val iconPng = rasterizeShortcutIconPng(shortcutInfo)

            val entity = PinnedShortcutEntity(
                shortcutKey = shortcutKey,
                packageName = packageName,
                shortcutId = shortcutId,
                label = label,
                activityComponent = shortcutInfo.activity?.flattenToShortString(),
                userSerialNumber = userSerialNumber,
                iconPng = iconPng,
            )
            pinnedShortcutDao.upsertPinnedShortcut(entity)
            iconCache.remove(shortcutKey)
            label
        }

    override suspend fun deletePinnedShortcut(shortcutKey: String) {
        withContext(ioDispatcher) {
            iconCache.remove(shortcutKey)
            pinnedShortcutDao.deletePinnedShortcut(shortcutKey)
        }
    }

    private fun PinnedShortcutEntity.toAppInfo(): AppInfo {
        val userHandle = resolveUserHandle(userSerialNumber)
        val component = activityComponent
            ?.let { ComponentName.unflattenFromString(it) }
            ?: ComponentName(packageName, "shortcut.$shortcutId")
        val icon = iconCache[shortcutKey] ?: (
            decodeIconPng(iconPng) ?: loadShortcutIconFromSystem(packageName, shortcutId, userHandle)
            )?.also { iconCache[shortcutKey] = it }

        return AppInfo(
            label = label,
            packageName = packageName,
            componentName = component,
            userHandle = userHandle,
            icon = icon,
            originalLabel = label,
            shortcutId = shortcutId,
            pinnedShortcutKey = shortcutKey,
        )
    }

    private fun resolveUserHandle(userSerialNumber: Long): UserHandle =
        runCatching { userManager?.getUserForSerialNumber(userSerialNumber) }.getOrNull()
            ?: Process.myUserHandle()

    private fun rasterizeShortcutIconPng(shortcutInfo: ShortcutInfo): ByteArray? = runCatching {
        val la = launcherApps ?: return@runCatching null
        val drawable = la.getShortcutBadgedIconDrawable(shortcutInfo, 0)
            ?: la.getShortcutIconDrawable(shortcutInfo, 0)
            ?: return@runCatching null
        val bitmap = drawable.toBitmap(width = iconSizePx, height = iconSizePx)
        ByteArrayOutputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.toByteArray()
        }
    }.getOrNull()

    private fun decodeIconPng(bytes: ByteArray?): ImageBitmap? {
        if (bytes == null || bytes.isEmpty()) return null
        return runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    private fun loadShortcutIconFromSystem(
        packageName: String,
        shortcutId: String,
        userHandle: UserHandle,
    ): ImageBitmap? = runCatching {
        val la = launcherApps ?: return@runCatching null
        if (!la.hasShortcutHostPermission()) return@runCatching null
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setShortcutIds(listOf(shortcutId))
            setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        }
        val info = la.getShortcuts(query, userHandle)?.firstOrNull() ?: return@runCatching null
        val drawable = la.getShortcutBadgedIconDrawable(info, 0)
            ?: la.getShortcutIconDrawable(info, 0)
            ?: return@runCatching null
        drawable.toBitmap(width = iconSizePx, height = iconSizePx).asImageBitmap()
    }.getOrNull()
}
