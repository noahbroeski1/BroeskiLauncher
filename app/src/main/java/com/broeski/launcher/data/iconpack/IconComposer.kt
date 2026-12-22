package com.broeski.launcher.data.iconpack

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconShape
import com.broeski.launcher.data.model.DynamicMaterialColorToken
import com.broeski.launcher.data.model.LegacyIconFallback
import com.broeski.launcher.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Immutable
data class WallpaperColorSwatch(
    val label: String,
    val argb: Int,
    val colorSpec: String,
    val isDynamicToken: Boolean = false,
)

@Immutable
data class WallpaperIconPalette(
    val dynamicTokens: List<WallpaperColorSwatch>,
    val extractedSeeds: List<WallpaperColorSwatch>,
    val suggestedForegroundHex: String,
    val suggestedBackgroundHex: String,
)

data class ResolvedIconPackSpec(
    val foregroundArgb: Int,
    val backgroundArgb: Int,
    val iconShape: CustomIconShape,
    val foregroundScale: Float,
    val fallbackForLegacyIcons: LegacyIconFallback,
) {
    val configHash: Int = run {
        var result = foregroundArgb
        result = 31 * result + backgroundArgb
        result = 31 * result + iconShape.ordinal
        result = 31 * result + (foregroundScale * 1000f).roundToInt()
        result = 31 * result + fallbackForLegacyIcons.ordinal
        result
    }
}

@Singleton
class IconComposer @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private data class CacheKey(
        val packageName: String,
        val configHash: Int,
    )

    private val packageManager: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val wallpaperManager: WallpaperManager? =
        runCatching { WallpaperManager.getInstance(context) }.getOrNull()

    private val cacheLock = Any()
    private val bitmapCache = LruCache<CacheKey, ImageBitmap>(MAX_CACHE_ENTRIES)
    @Volatile
    private var lastCommittedConfigHash: Int? = null

    fun resolveSpec(config: CustomIconPackConfig): ResolvedIconPackSpec {
        val sanitized = config.sanitized()
        return ResolvedIconPackSpec(
            foregroundArgb = resolveColorArgb(sanitized.foregroundColorHex, DEFAULT_FG_ARGB),
            backgroundArgb = resolveColorArgb(sanitized.backgroundColorHex, DEFAULT_BG_ARGB),
            iconShape = sanitized.iconShape,
            foregroundScale = sanitized.foregroundScale,
            fallbackForLegacyIcons = sanitized.fallbackForLegacyIcons,
        )
    }

    fun resolveColorArgb(colorSpec: String, fallbackArgb: Int): Int {
        val token = DynamicMaterialColorToken.fromToken(colorSpec)
        if (token != null) {
            return resolveDynamicTokenArgb(token)
        }
        return runCatching {
            val normalized = CustomIconPackConfig.normalizeColorSpec(
                colorSpec,
                CustomIconPackConfig.formatHexColor(fallbackArgb),
            )
            Color.parseColor(normalized)
        }.getOrDefault(fallbackArgb)
    }

    private fun resolveDynamicTokenArgb(token: DynamicMaterialColorToken): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val resId = when (token) {
                DynamicMaterialColorToken.PRIMARY -> android.R.color.system_accent1_200
                DynamicMaterialColorToken.ON_PRIMARY -> android.R.color.system_accent1_800
                DynamicMaterialColorToken.PRIMARY_CONTAINER -> android.R.color.system_accent1_700
                DynamicMaterialColorToken.ON_PRIMARY_CONTAINER -> android.R.color.system_accent1_100
                DynamicMaterialColorToken.SECONDARY -> android.R.color.system_accent2_200
                DynamicMaterialColorToken.SECONDARY_CONTAINER -> android.R.color.system_accent2_700
                DynamicMaterialColorToken.TERTIARY -> android.R.color.system_accent3_200
                DynamicMaterialColorToken.TERTIARY_CONTAINER -> android.R.color.system_accent3_700
                DynamicMaterialColorToken.SURFACE -> android.R.color.system_neutral1_900
                DynamicMaterialColorToken.ON_SURFACE -> android.R.color.system_neutral1_100
            }
            val color = runCatching { ContextCompat.getColor(context, resId) }.getOrNull()
            if (color != null) return color
        }

        val wallPrimary = getWallpaperSeedArgb(0) ?: 0xFFD0BCFF.toInt()
        val wallSecondary = getWallpaperSeedArgb(1) ?: 0xFFCCC2DC.toInt()
        val wallTertiary = getWallpaperSeedArgb(2) ?: 0xFFEFB8C8.toInt()
        return when (token) {
            DynamicMaterialColorToken.PRIMARY -> ColorUtils.blendARGB(wallPrimary, Color.WHITE, 0.35f)
            DynamicMaterialColorToken.ON_PRIMARY -> ColorUtils.blendARGB(wallPrimary, Color.BLACK, 0.72f)
            DynamicMaterialColorToken.PRIMARY_CONTAINER -> ColorUtils.blendARGB(wallPrimary, Color.BLACK, 0.58f)
            DynamicMaterialColorToken.ON_PRIMARY_CONTAINER -> ColorUtils.blendARGB(wallPrimary, Color.WHITE, 0.76f)
            DynamicMaterialColorToken.SECONDARY -> ColorUtils.blendARGB(wallSecondary, Color.WHITE, 0.35f)
            DynamicMaterialColorToken.SECONDARY_CONTAINER -> ColorUtils.blendARGB(wallSecondary, Color.BLACK, 0.58f)
            DynamicMaterialColorToken.TERTIARY -> ColorUtils.blendARGB(wallTertiary, Color.WHITE, 0.35f)
            DynamicMaterialColorToken.TERTIARY_CONTAINER -> ColorUtils.blendARGB(wallTertiary, Color.BLACK, 0.58f)
            DynamicMaterialColorToken.SURFACE -> 0xFF1A1B22.toInt()
            DynamicMaterialColorToken.ON_SURFACE -> 0xFFE6E1E5.toInt()
        }
    }

    private fun getWallpaperSeedArgb(index: Int): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        val colors = runCatching {
            wallpaperManager?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull() ?: return null
        return when (index) {
            0 -> colors.primaryColor.toArgb()
            1 -> colors.secondaryColor?.toArgb()
            2 -> colors.tertiaryColor?.toArgb()
            else -> null
        }
    }

    fun extractWallpaperPalette(): WallpaperIconPalette {
        val dynamicTokens = DynamicMaterialColorToken.entries.map { token ->
            WallpaperColorSwatch(
                label = token.displayName,
                argb = resolveDynamicTokenArgb(token),
                colorSpec = token.token,
                isDynamicToken = true,
            )
        }

        val candidates = ArrayList<Pair<String, Int>>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching {
                wallpaperManager?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            }.getOrNull()?.let { wallColors ->
                val p = wallColors.primaryColor.toArgb()
                candidates.add("Seed 1" to p)
                candidates.add("Seed 1 Light" to ColorUtils.blendARGB(p, Color.WHITE, 0.72f))
                candidates.add("Seed 1 Dark" to ColorUtils.blendARGB(p, Color.BLACK, 0.62f))
                wallColors.secondaryColor?.toArgb()?.let { s ->
                    candidates.add("Seed 2" to s)
                    candidates.add("Seed 2 Light" to ColorUtils.blendARGB(s, Color.WHITE, 0.70f))
                    candidates.add("Seed 2 Dark" to ColorUtils.blendARGB(s, Color.BLACK, 0.62f))
                }
                wallColors.tertiaryColor?.toArgb()?.let { t ->
                    candidates.add("Seed 3" to t)
                    candidates.add("Seed 3 Dark" to ColorUtils.blendARGB(t, Color.BLACK, 0.60f))
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sysResources = listOf(
                "Accent 100" to android.R.color.system_accent1_100,
                "Accent 200" to android.R.color.system_accent1_200,
                "Accent 700" to android.R.color.system_accent1_700,
                "Accent 900" to android.R.color.system_accent1_900,
                "Accent2 200" to android.R.color.system_accent2_200,
                "Accent2 700" to android.R.color.system_accent2_700,
                "Accent3 200" to android.R.color.system_accent3_200,
                "Accent3 700" to android.R.color.system_accent3_700,
            )
            for ((label, resId) in sysResources) {
                runCatching { ContextCompat.getColor(context, resId) }
                    .getOrNull()
                    ?.let { candidates.add(label to it) }
            }
        }

        val extractedSeeds = ArrayList<WallpaperColorSwatch>()
        val seenColors = ArrayList<Int>()
        for ((label, argb) in candidates) {
            val opaque = argb or 0xFF000000.toInt()
            val isDuplicate = seenColors.any { existing -> colorDistance(existing, opaque) < 26 }
            if (!isDuplicate) {
                seenColors.add(opaque)
                extractedSeeds.add(
                    WallpaperColorSwatch(
                        label = label,
                        argb = opaque,
                        colorSpec = CustomIconPackConfig.formatHexColor(opaque),
                        isDynamicToken = false,
                    ),
                )
            }
            if (extractedSeeds.size >= MAX_EXTRACTED_SEEDS) break
        }

        return WallpaperIconPalette(
            dynamicTokens = dynamicTokens,
            extractedSeeds = extractedSeeds,
            suggestedForegroundHex = DynamicMaterialColorToken.ON_PRIMARY_CONTAINER.token,
            suggestedBackgroundHex = DynamicMaterialColorToken.PRIMARY_CONTAINER.token,
        )
    }

    suspend fun composeIcon(
        packageName: String,
        config: CustomIconPackConfig,
        componentName: ComponentName? = null,
        userHandle: UserHandle = Process.myUserHandle(),
        drawableProvider: (() -> Drawable?)? = null,
        sizePx: Int = defaultIconSizePx(),
    ): ImageBitmap? = withContext(ioDispatcher) {
        val spec = resolveSpec(config)
        composeIconBlocking(
            packageName = packageName,
            spec = spec,
            componentName = componentName,
            userHandle = userHandle,
            drawableProvider = drawableProvider,
            sizePx = sizePx,
        )
    }

    fun composeIconBlocking(
        packageName: String,
        spec: ResolvedIconPackSpec,
        componentName: ComponentName? = null,
        userHandle: UserHandle = Process.myUserHandle(),
        drawableProvider: (() -> Drawable?)? = null,
        sizePx: Int = defaultIconSizePx(),
    ): ImageBitmap? {
        val safeSize = sizePx.coerceIn(48, 256)
        val cacheKey = CacheKey(packageName = packageName, configHash = spec.configHash)
        synchronized(cacheLock) {
            bitmapCache.get(cacheKey)?.let { return it }
        }

        val rawDrawable = loadDrawable(
            packageName = packageName,
            componentName = componentName,
            userHandle = userHandle,
            drawableProvider = drawableProvider,
        ) ?: return null

        val rendered = runCatching {
            renderIconBitmap(
                rawDrawable = rawDrawable,
                spec = spec,
                sizePx = safeSize,
            ).asImageBitmap()
        }.getOrNull() ?: return null

        synchronized(cacheLock) {
            bitmapCache.put(cacheKey, rendered)
        }
        return rendered
    }

    suspend fun composePreviewIcons(
        apps: List<AppInfo>,
        config: CustomIconPackConfig,
        sizePx: Int = previewIconSizePx(),
    ): Map<String, ImageBitmap> = withContext(ioDispatcher) {
        val spec = resolveSpec(config)
        val result = LinkedHashMap<String, ImageBitmap>(apps.size)
        for (app in apps) {
            val bitmap = composeIconBlocking(
                packageName = app.packageName,
                spec = spec,
                componentName = app.componentName,
                userHandle = app.userHandle,
                sizePx = sizePx,
            )
            if (bitmap != null) {
                result[app.appKey] = bitmap
            }
        }
        result
    }

    fun invalidateOtherConfigs(activeConfigHash: Int) {
        if (lastCommittedConfigHash == activeConfigHash) return
        synchronized(cacheLock) {
            lastCommittedConfigHash = activeConfigHash
            val snapshot = bitmapCache.snapshot()
            for (key in snapshot.keys) {
                if (key.configHash != activeConfigHash) {
                    bitmapCache.remove(key)
                }
            }
        }
    }

    fun invalidateForPackage(packageName: String) {
        synchronized(cacheLock) {
            val snapshot = bitmapCache.snapshot()
            for (key in snapshot.keys) {
                if (key.packageName == packageName) {
                    bitmapCache.remove(key)
                }
            }
        }
    }

    fun clearCache() {
        synchronized(cacheLock) {
            lastCommittedConfigHash = null
            bitmapCache.evictAll()
        }
    }

    private fun loadDrawable(
        packageName: String,
        componentName: ComponentName?,
        userHandle: UserHandle,
        drawableProvider: (() -> Drawable?)?,
    ): Drawable? {
        drawableProvider?.invoke()?.let { return it }

        val fromLauncherApps = runCatching {
            val la = launcherApps ?: return@runCatching null
            val list = la.getActivityList(packageName, userHandle)
            val matched = if (componentName != null) {
                list.firstOrNull { it.componentName == componentName } ?: list.firstOrNull()
            } else {
                list.firstOrNull()
            }
            matched?.getIcon(0)
        }.getOrNull()
        if (fromLauncherApps != null) return fromLauncherApps

        if (componentName != null) {
            runCatching { packageManager.getActivityIcon(componentName) }
                .getOrNull()
                ?.let { return it }
        }

        return runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
    }

    private fun renderIconBitmap(
        rawDrawable: Drawable,
        spec: ResolvedIconPackSpec,
        sizePx: Int,
    ): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val sizeF = sizePx.toFloat()
        val shapePath = buildShapePath(spec.iconShape, sizeF)

        val monochromeLayer: Drawable? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                rawDrawable is AdaptiveIconDrawable
            ) {
                rawDrawable.monochrome
            } else {
                null
            }

        when {
            monochromeLayer != null -> {
                // Branch 1: Native Android 13+ adaptive monochrome layer
                val layerCount = canvas.saveLayer(0f, 0f, sizeF, sizeF, null)
                drawBackgroundFill(canvas, shapePath, spec.backgroundArgb)

                canvas.save()
                canvas.clipPath(shapePath)
                val fgDrawable = cloneDrawable(monochromeLayer)
                fgDrawable.colorFilter = BlendModeColorFilter(spec.foregroundArgb, BlendMode.SRC_IN)
                val layerSize = (sizeF * spec.foregroundScale * ADAPTIVE_BLEED_COMPENSATION).roundToInt()
                drawCenteredSquare(canvas, fgDrawable, sizePx, layerSize)
                canvas.restore()

                applyAntiAliasedShapeMask(canvas, shapePath)
                canvas.restoreToCount(layerCount)
            }

            spec.fallbackForLegacyIcons == LegacyIconFallback.GRAYSCALE_TINT -> {
                // Branch 2: Fallback desaturate + clean foreground tint
                val layerCount = canvas.saveLayer(0f, 0f, sizeF, sizeF, null)
                drawBackgroundFill(canvas, shapePath, spec.backgroundArgb)

                canvas.save()
                canvas.clipPath(shapePath)
                val isAdaptiveForeground =
                    rawDrawable is AdaptiveIconDrawable && rawDrawable.foreground != null
                val sourceDrawable = cloneDrawable(
                    if (rawDrawable is AdaptiveIconDrawable && rawDrawable.foreground != null) {
                        rawDrawable.foreground
                    } else {
                        rawDrawable
                    },
                )

                val grayscalePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(
                        ColorMatrix().apply { setSaturation(0f) },
                    )
                }
                val fgLayer = canvas.saveLayer(0f, 0f, sizeF, sizeF, grayscalePaint)
                if (isAdaptiveForeground) {
                    val layerSize =
                        (sizeF * spec.foregroundScale * ADAPTIVE_BLEED_COMPENSATION).roundToInt()
                    drawCenteredSquare(canvas, sourceDrawable, sizePx, layerSize)
                } else {
                    val boxSize = (sizeF * spec.foregroundScale).roundToInt()
                    drawCenteredAspectFit(canvas, sourceDrawable, sizePx, boxSize)
                }

                val tintedArgb = ColorUtils.setAlphaComponent(spec.foregroundArgb, FALLBACK_TINT_ALPHA)
                val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        BlendModeColorFilter(tintedArgb, BlendMode.SRC_ATOP)
                    } else {
                        @Suppress("DEPRECATION")
                        PorterDuffColorFilter(tintedArgb, PorterDuff.Mode.SRC_ATOP)
                    }
                    color = tintedArgb
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
                canvas.drawRect(0f, 0f, sizeF, sizeF, tintPaint)
                canvas.restoreToCount(fgLayer)
                canvas.restore()

                applyAntiAliasedShapeMask(canvas, shapePath)
                canvas.restoreToCount(layerCount)
            }

            else -> {
                // Branch 3: Keep original icon colors
                if (rawDrawable is AdaptiveIconDrawable) {
                    val layerCount = canvas.saveLayer(0f, 0f, sizeF, sizeF, null)
                    canvas.save()
                    canvas.clipPath(shapePath)
                    val layerSize = (sizeF * ADAPTIVE_BLEED_COMPENSATION).roundToInt()
                    rawDrawable.background?.let { bg ->
                        drawCenteredSquare(canvas, cloneDrawable(bg), sizePx, layerSize)
                    }
                    rawDrawable.foreground?.let { fg ->
                        drawCenteredSquare(canvas, cloneDrawable(fg), sizePx, layerSize)
                    }
                    canvas.restore()

                    applyAntiAliasedShapeMask(canvas, shapePath)
                    canvas.restoreToCount(layerCount)
                } else {
                    val cloned = cloneDrawable(rawDrawable)
                    drawCenteredAspectFit(canvas, cloned, sizePx, sizePx)
                }
            }
        }

        return output
    }

    private fun drawBackgroundFill(canvas: Canvas, shapePath: Path, backgroundArgb: Int) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = backgroundArgb
        }
        canvas.drawPath(shapePath, bgPaint)
    }

    private fun applyAntiAliasedShapeMask(canvas: Canvas, shapePath: Path) {
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        canvas.drawPath(shapePath, maskPaint)
    }

    private fun cloneDrawable(drawable: Drawable): Drawable =
        drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()

    private fun drawCenteredSquare(
        canvas: Canvas,
        drawable: Drawable,
        canvasSizePx: Int,
        drawSizePx: Int,
    ) {
        val offset = ((canvasSizePx - drawSizePx) / 2f).roundToInt()
        drawable.setBounds(offset, offset, offset + drawSizePx, offset + drawSizePx)
        drawable.draw(canvas)
    }

    private fun drawCenteredAspectFit(
        canvas: Canvas,
        drawable: Drawable,
        canvasSizePx: Int,
        targetBoxPx: Int,
    ) {
        val iw = drawable.intrinsicWidth
        val ih = drawable.intrinsicHeight
        val (w, h) = if (iw > 0 && ih > 0) {
            val scale = min(targetBoxPx.toFloat() / iw, targetBoxPx.toFloat() / ih)
            (iw * scale).roundToInt().coerceAtLeast(1) to
                (ih * scale).roundToInt().coerceAtLeast(1)
        } else {
            targetBoxPx to targetBoxPx
        }
        val left = ((canvasSizePx - w) / 2f).roundToInt()
        val top = ((canvasSizePx - h) / 2f).roundToInt()
        drawable.setBounds(left, top, left + w, top + h)
        drawable.draw(canvas)
    }

    private fun buildShapePath(shape: CustomIconShape, size: Float): Path {
        val path = Path()
        val half = size / 2f
        when (shape) {
            CustomIconShape.CIRCLE -> {
                path.addCircle(half, half, half, Path.Direction.CW)
            }

            CustomIconShape.ROUNDED_SQUARE -> {
                val radius = size * 0.24f
                path.addRoundRect(RectF(0f, 0f, size, size), radius, radius, Path.Direction.CW)
            }

            CustomIconShape.SQUIRCLE -> {
                val ctrl = size * 0.08f
                path.moveTo(half, 0f)
                path.cubicTo(size - ctrl, 0f, size, ctrl, size, half)
                path.cubicTo(size, size - ctrl, size - ctrl, size, half, size)
                path.cubicTo(ctrl, size, 0f, size - ctrl, 0f, half)
                path.cubicTo(0f, ctrl, ctrl, 0f, half, 0f)
                path.close()
            }

            CustomIconShape.TEARDROP -> {
                val tip = size * 0.10f
                val radii = floatArrayOf(
                    half, half, // top-left
                    half, half, // top-right
                    tip, tip,   // bottom-right
                    half, half, // bottom-left
                )
                path.addRoundRect(RectF(0f, 0f, size, size), radii, Path.Direction.CW)
            }
        }
        return path
    }

    private fun colorDistance(c1: Int, c2: Int): Int {
        val dr = Color.red(c1) - Color.red(c2)
        val dg = Color.green(c1) - Color.green(c2)
        val db = Color.blue(c1) - Color.blue(c2)
        return kotlin.math.sqrt((dr * dr + dg * dg + db * db).toDouble()).roundToInt()
    }

    private fun defaultIconSizePx(): Int =
        (48f * context.resources.displayMetrics.density).roundToInt().coerceIn(72, 192)

    private fun previewIconSizePx(): Int =
        (52f * context.resources.displayMetrics.density).roundToInt().coerceIn(96, 192)

    companion object {
        private const val MAX_CACHE_ENTRIES = 256
        private const val MAX_EXTRACTED_SEEDS = 12
        private const val ADAPTIVE_BLEED_COMPENSATION = 108f / 72f
        private const val FALLBACK_TINT_ALPHA = 0xD4
        private val DEFAULT_FG_ARGB = Color.WHITE
        private val DEFAULT_BG_ARGB = Color.parseColor(CustomIconPackConfig.DEFAULT_BACKGROUND_HEX)
    }
}
