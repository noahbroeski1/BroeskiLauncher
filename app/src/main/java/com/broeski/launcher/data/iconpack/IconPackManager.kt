package com.broeski.launcher.data.iconpack

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.broeski.launcher.data.model.IconPackInfo
import com.broeski.launcher.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class LoadedIconPack(
    val packageName: String,
    val resources: Resources,
    val componentDrawables: Map<String, String>,
    val packageFallbackDrawables: Map<String, String>,
    val calendarPrefixes: Map<String, String>,
)

@Singleton
class IconPackManager @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val packageManager: PackageManager = context.packageManager
    private val packCache = ConcurrentHashMap<String, LoadedIconPack>()
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    private val previewIconSizePx: Int =
        (40f * context.resources.displayMetrics.density).roundToInt().coerceIn(64, 160)

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = withContext(ioDispatcher) {
        val intent = Intent(ACTION_ADW_THEMES)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        val ownPackage = context.packageName
        val seenPackages = HashSet<String>()
        val packs = ArrayList<IconPackInfo>()

        for (resolveInfo in resolveInfos) {
            val pkg = resolveInfo.activityInfo?.packageName ?: continue
            if (pkg == ownPackage || !seenPackages.add(pkg)) continue

            val label = resolveInfo.loadLabel(packageManager)?.toString()?.trim()
                .takeUnless { it.isNullOrEmpty() } ?: pkg
            val icon = runCatching {
                resolveInfo.loadIcon(packageManager)
                    ?.toBitmap(width = previewIconSizePx, height = previewIconSizePx)
                    ?.asImageBitmap()
            }.getOrNull()

            packs.add(
                IconPackInfo(
                    packageName = pkg,
                    label = label,
                    icon = icon,
                ),
            )
        }

        packs.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        packs
    }

    suspend fun loadIconPack(packageName: String): LoadedIconPack? = withContext(ioDispatcher) {
        packCache[packageName]?.let { return@withContext it }

        val resources = runCatching {
            packageManager.getResourcesForApplication(packageName)
        }.getOrNull() ?: return@withContext null

        val componentDrawables = HashMap<String, String>()
        val packageFallbackDrawables = HashMap<String, String>()
        val calendarPrefixes = HashMap<String, String>()

        val parsed = parseAppFilterXml(
            packageName = packageName,
            resources = resources,
            componentDrawables = componentDrawables,
            packageFallbackDrawables = packageFallbackDrawables,
            calendarPrefixes = calendarPrefixes,
        )
        if (!parsed && componentDrawables.isEmpty() && calendarPrefixes.isEmpty()) {
            return@withContext null
        }

        val loaded = LoadedIconPack(
            packageName = packageName,
            resources = resources,
            componentDrawables = componentDrawables,
            packageFallbackDrawables = packageFallbackDrawables,
            calendarPrefixes = calendarPrefixes,
        )
        packCache[packageName] = loaded
        loaded
    }

    fun loadIcon(
        pack: LoadedIconPack,
        componentName: ComponentName,
        iconSizePx: Int,
    ): ImageBitmap? {
        val componentKey = "${componentName.packageName}/${componentName.className}"
        val dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val cacheKey = "${pack.packageName}|$componentKey|$iconSizePx|$dayOfMonth"
        iconCache[cacheKey]?.let { return it }

        val calendarPrefix = pack.calendarPrefixes[componentKey]
        val drawableName = when {
            !calendarPrefix.isNullOrBlank() -> "$calendarPrefix$dayOfMonth"
            else -> pack.componentDrawables[componentKey]
                ?: pack.packageFallbackDrawables[componentName.packageName]
        } ?: return null

        val resId = resolveDrawableResId(pack.resources, pack.packageName, drawableName)
            .takeIf { it != 0 }
            ?: pack.componentDrawables[componentKey]
                ?.takeIf { it != drawableName }
                ?.let { fallback -> resolveDrawableResId(pack.resources, pack.packageName, fallback) }
            ?: 0

        if (resId == 0) return null

        val bitmap = runCatching {
            ResourcesCompat.getDrawable(pack.resources, resId, null)
                ?.toBitmap(width = iconSizePx, height = iconSizePx)
                ?.asImageBitmap()
        }.getOrNull() ?: return null

        iconCache[cacheKey] = bitmap
        return bitmap
    }

    fun clearCache() {
        packCache.clear()
        iconCache.clear()
    }

    private fun resolveDrawableResId(
        resources: Resources,
        packageName: String,
        drawableName: String,
    ): Int {
        val trimmed = drawableName.trim()
        if (trimmed.isEmpty()) return 0
        val drawableId = resources.getIdentifier(trimmed, "drawable", packageName)
        if (drawableId != 0) return drawableId
        return resources.getIdentifier(trimmed, "mipmap", packageName)
    }

    private fun parseAppFilterXml(
        packageName: String,
        resources: Resources,
        componentDrawables: MutableMap<String, String>,
        packageFallbackDrawables: MutableMap<String, String>,
        calendarPrefixes: MutableMap<String, String>,
    ): Boolean {
        // 1. res/xml/appfilter.xml
        val xmlResId = resources.getIdentifier("appfilter", "xml", packageName)
        if (xmlResId != 0) {
            val parsedFromXml = runCatching {
                resources.getXml(xmlResId).use { parser ->
                    parsePullParser(parser, componentDrawables, packageFallbackDrawables, calendarPrefixes)
                }
                true
            }.getOrDefault(false)
            if (parsedFromXml) return true
        }

        // 2. assets/appfilter.xml
        val parsedFromAssets = runCatching {
            resources.assets.open("appfilter.xml").use { input ->
                val parser = XmlPullParserFactory.newInstance().newPullParser().apply {
                    setInput(input, "UTF-8")
                }
                parsePullParser(parser, componentDrawables, packageFallbackDrawables, calendarPrefixes)
            }
            true
        }.getOrDefault(false)
        if (parsedFromAssets) return true

        // 3. res/raw/appfilter
        val rawResId = resources.getIdentifier("appfilter", "raw", packageName)
        if (rawResId != 0) {
            val parsedFromRaw = runCatching {
                resources.openRawResource(rawResId).use { input ->
                    val parser = XmlPullParserFactory.newInstance().newPullParser().apply {
                        setInput(input, "UTF-8")
                    }
                    parsePullParser(parser, componentDrawables, packageFallbackDrawables, calendarPrefixes)
                }
                true
            }.getOrDefault(false)
            if (parsedFromRaw) return true
        }

        return false
    }

    private fun parsePullParser(
        parser: XmlPullParser,
        componentDrawables: MutableMap<String, String>,
        packageFallbackDrawables: MutableMap<String, String>,
        calendarPrefixes: MutableMap<String, String>,
    ) {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "item" -> {
                        val rawComponent = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")
                        val normalized = normalizeComponent(rawComponent)
                        if (normalized != null && !drawable.isNullOrBlank()) {
                            val (pkg, fullKey) = normalized
                            componentDrawables[fullKey] = drawable.trim()
                            packageFallbackDrawables.putIfAbsent(pkg, drawable.trim())
                        }
                    }

                    "calendar" -> {
                        val rawComponent = parser.getAttributeValue(null, "component")
                        val prefix = parser.getAttributeValue(null, "prefix")
                        val normalized = normalizeComponent(rawComponent)
                        if (normalized != null && !prefix.isNullOrBlank()) {
                            calendarPrefixes[normalized.second] = prefix.trim()
                        }
                    }
                }
            }
            eventType = parser.next()
        }
    }

    private fun normalizeComponent(raw: String?): Pair<String, String>? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .removePrefix("ComponentInfo{")
            .removeSuffix("}")
        val slashIndex = cleaned.indexOf('/')
        if (slashIndex <= 0 || slashIndex >= cleaned.lastIndex) return null

        val pkg = cleaned.substring(0, slashIndex).trim()
        val rawClass = cleaned.substring(slashIndex + 1).trim()
        if (pkg.isEmpty() || rawClass.isEmpty()) return null

        val fullClass = if (rawClass.startsWith(".")) "$pkg$rawClass" else rawClass
        return pkg to "$pkg/$fullClass"
    }

    companion object {
        const val ACTION_ADW_THEMES = "org.adw.launcher.THEMES"
    }
}
