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
import android.graphics.Rect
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
import com.broeski.launcher.data.model.AppIconOverrideMode
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconShape
import com.broeski.launcher.data.model.DynamicMaterialColorToken
import com.broeski.launcher.data.model.IconPriorityMode
import com.broeski.launcher.data.model.LegacyIconFallback
import com.broeski.launcher.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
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
    val extractionContrast: Float = CustomIconPackConfig.DEFAULT_EXTRACTION_CONTRAST,
    val iconPriorityMode: IconPriorityMode = IconPriorityMode.AUTO,
    val perAppOverride: AppIconOverrideMode = AppIconOverrideMode.AUTO,
) {
    val baseConfigHash: Int = run {
        var result = foregroundArgb
        result = 31 * result + backgroundArgb
        result = 31 * result + iconShape.ordinal
        result = 31 * result + (foregroundScale * 1000f).roundToInt()
        result = 31 * result + fallbackForLegacyIcons.ordinal
        result = 31 * result + (extractionContrast * 1000f).roundToInt()
        result = 31 * result + iconPriorityMode.ordinal
        result
    }

    val configHash: Int = 31 * baseConfigHash + perAppOverride.ordinal

    fun baseSpec(): ResolvedIconPackSpec =
        if (perAppOverride == AppIconOverrideMode.AUTO) this else copy(perAppOverride = AppIconOverrideMode.AUTO)

    fun withAppOverride(mode: AppIconOverrideMode): ResolvedIconPackSpec =
        if (perAppOverride == mode) this else copy(perAppOverride = mode)
}

@Singleton
class IconComposer @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private data class CacheKey(
        val packageName: String,
        val componentKey: String,
        val userHash: Int,
        val sizePx: Int,
        val spec: ResolvedIconPackSpec,
    )

    private val packageManager: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val wallpaperManager: WallpaperManager? =
        runCatching { WallpaperManager.getInstance(context) }.getOrNull()

    private val cacheLock = Any()
    private val bitmapCache = LruCache<CacheKey, ImageBitmap>(MAX_CACHE_ENTRIES)
    @Volatile
    private var lastCommittedBaseSpec: ResolvedIconPackSpec? = null

    fun resolveSpec(config: CustomIconPackConfig): ResolvedIconPackSpec {
        val sanitized = config.sanitized()
        return ResolvedIconPackSpec(
            foregroundArgb = resolveColorArgb(sanitized.foregroundColorHex, DEFAULT_FG_ARGB),
            backgroundArgb = resolveColorArgb(sanitized.backgroundColorHex, DEFAULT_BG_ARGB),
            iconShape = sanitized.iconShape,
            foregroundScale = sanitized.foregroundScale,
            fallbackForLegacyIcons = sanitized.fallbackForLegacyIcons,
            extractionContrast = sanitized.extractionContrast,
            iconPriorityMode = sanitized.iconPriorityMode,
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
        val cacheKey = CacheKey(
            packageName = packageName,
            componentKey = componentName?.flattenToShortString() ?: packageName,
            userHash = userHandle.hashCode(),
            sizePx = safeSize,
            spec = spec,
        )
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
        appIconOverrides: Map<String, AppIconOverrideMode> = emptyMap(),
        sizePx: Int = previewIconSizePx(),
    ): Map<String, ImageBitmap> = withContext(ioDispatcher) {
        val baseSpec = resolveSpec(config)
        val result = LinkedHashMap<String, ImageBitmap>(apps.size)
        for (app in apps) {
            val overrideMode = appIconOverrides[app.appKey]
                ?: appIconOverrides[app.packageName]
                ?: AppIconOverrideMode.AUTO
            val bitmap = composeIconBlocking(
                packageName = app.packageName,
                spec = baseSpec.withAppOverride(overrideMode),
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

    fun invalidateOtherConfigs(activeSpec: ResolvedIconPackSpec) {
        val normalizedBase = activeSpec.baseSpec()
        synchronized(cacheLock) {
            if (lastCommittedBaseSpec == normalizedBase) return
            lastCommittedBaseSpec = normalizedBase
            val snapshot = bitmapCache.snapshot()
            for (key in snapshot.keys) {
                if (key.spec.baseSpec() != normalizedBase) {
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
            lastCommittedBaseSpec = null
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

        // Per-app explicit override takes precedence
        when (spec.perAppOverride) {
            AppIconOverrideMode.ORIGINAL -> {
                renderKeepOriginal(canvas, rawDrawable, shapePath, sizePx, sizeF)
                return output
            }

            AppIconOverrideMode.SMART_EXTRACT -> {
                renderSmartExtract(canvas, rawDrawable, spec, shapePath, sizePx, sizeF)
                return output
            }

            AppIconOverrideMode.AUTO -> Unit
        }

        // Global priority mode can skip monochrome entirely
        if (spec.iconPriorityMode == IconPriorityMode.PREFER_SMART_EXTRACT) {
            renderSmartExtract(canvas, rawDrawable, spec, shapePath, sizePx, sizeF)
            return output
        }

        // Tier 1: Native Android 13+ adaptive monochrome layer (validated non-empty/non-solid)
        val monochromeLayer: Drawable? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                rawDrawable is AdaptiveIconDrawable
            ) {
                rawDrawable.monochrome
            } else {
                null
            }
        val validatedMonochrome = monochromeLayer?.let { layer ->
            renderValidatedMonochromeBitmap(layer, spec, sizePx, sizeF)
        }

        when {
            validatedMonochrome != null -> {
                try {
                    val layerCount = canvas.saveLayer(0f, 0f, sizeF, sizeF, null)
                    drawBackgroundFill(canvas, shapePath, spec.backgroundArgb)

                    canvas.save()
                    canvas.clipPath(shapePath)
                    val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(validatedMonochrome, 0f, 0f, monoPaint)
                    canvas.restore()

                    applyAntiAliasedShapeMask(canvas, shapePath)
                    canvas.restoreToCount(layerCount)
                } finally {
                    validatedMonochrome.recycle()
                }
            }

            monochromeLayer != null ||
                spec.fallbackForLegacyIcons == LegacyIconFallback.SMART_EXTRACT -> {
                // Tier 2 (Adaptive foreground only) / Tier 3 (Legacy flat bitmap extraction)
                renderSmartExtract(canvas, rawDrawable, spec, shapePath, sizePx, sizeF)
            }

            spec.fallbackForLegacyIcons == LegacyIconFallback.GRAYSCALE_TINT -> {
                renderGrayscaleTint(canvas, rawDrawable, spec, shapePath, sizePx, sizeF)
            }

            else -> {
                renderKeepOriginal(canvas, rawDrawable, shapePath, sizePx, sizeF)
            }
        }

        return output
    }

    private fun renderValidatedMonochromeBitmap(
        monochromeLayer: Drawable,
        spec: ResolvedIconPackSpec,
        sizePx: Int,
        sizeF: Float,
    ): Bitmap? {
        val monoBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val coverage = runCatching {
            val monoCanvas = Canvas(monoBitmap)
            val fgDrawable = cloneDrawable(monochromeLayer)
            fgDrawable.colorFilter = createSrcInColorFilter(spec.foregroundArgb)
            val layerSize =
                (sizeF * spec.foregroundScale * ADAPTIVE_BLEED_COMPENSATION).roundToInt()
            drawCenteredSquare(monoCanvas, fgDrawable, sizePx, layerSize)
            measureMonochromeVisibleCoverage(
                bitmap = monoBitmap,
                sizePx = sizePx,
                sizeF = sizeF,
                foregroundScale = spec.foregroundScale,
            )
        }.getOrElse {
            monoBitmap.recycle()
            return null
        }

        if (isMonochromeCoverageValid(coverage)) {
            return monoBitmap
        }
        monoBitmap.recycle()
        return null
    }

    internal fun isMonochromeCoverageValid(coverage: Float): Boolean =
        coverage in MONOCHROME_MIN_VISIBLE_COVERAGE..MONOCHROME_MAX_VISIBLE_COVERAGE

    internal fun measureMonochromeVisibleCoverage(
        bitmap: Bitmap,
        sizePx: Int,
        sizeF: Float,
        foregroundScale: Float,
    ): Float {
        val viewportSize = (sizeF * foregroundScale).roundToInt().coerceIn(1, sizePx)
        val viewportOffset = ((sizePx - viewportSize) / 2f).roundToInt()
            .coerceIn(0, sizePx - viewportSize)
        val pixels = IntArray(viewportSize * viewportSize)
        bitmap.getPixels(
            pixels,
            0,
            viewportSize,
            viewportOffset,
            viewportOffset,
            viewportSize,
            viewportSize,
        )

        val sampleGrid = min(MONOCHROME_VISIBILITY_SAMPLE_GRID, viewportSize)
        var visibleSamples = 0
        for (sy in 0 until sampleGrid) {
            val y = (((sy + 0.5f) * viewportSize) / sampleGrid).toInt()
                .coerceIn(0, viewportSize - 1)
            val rowOffset = y * viewportSize
            for (sx in 0 until sampleGrid) {
                val x = (((sx + 0.5f) * viewportSize) / sampleGrid).toInt()
                    .coerceIn(0, viewportSize - 1)
                val alpha = pixels[rowOffset + x] ushr 24
                if (alpha > MONOCHROME_VISIBLE_ALPHA_THRESHOLD) {
                    visibleSamples++
                }
            }
        }
        return visibleSamples.toFloat() / (sampleGrid * sampleGrid).toFloat()
    }

    private fun renderSmartExtract(
        canvas: Canvas,
        rawDrawable: Drawable,
        spec: ResolvedIconPackSpec,
        shapePath: Path,
        sizePx: Int,
        sizeF: Float,
    ) {
        val adaptiveForeground: Drawable? =
            if (rawDrawable is AdaptiveIconDrawable) rawDrawable.foreground else null
        val isTier2 = adaptiveForeground != null

        val workBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        try {
            val workCanvas = Canvas(workBitmap)
            if (isTier2) {
                // Tier 2: Render ONLY adaptiveIcon.foreground onto a transparent bitmap,
                // compensating for the 108dp/72dp adaptive bleed so the safe zone fills 0..sizePx.
                val fg = cloneDrawable(adaptiveForeground!!)
                val layerSize = (sizeF * ADAPTIVE_BLEED_COMPENSATION).roundToInt()
                drawCenteredSquare(workCanvas, fg, sizePx, layerSize)
            } else {
                // Tier 3: Render legacy flat icon onto a transparent bitmap.
                val legacy = cloneDrawable(rawDrawable)
                drawCenteredAspectFit(workCanvas, legacy, sizePx, sizePx)
            }

            val pixels = IntArray(sizePx * sizePx)
            workBitmap.getPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)

            val bgTolerance = computeBackgroundTolerance(spec.extractionContrast)
            val stripped = stripUniformSolidFill(
                pixels = pixels,
                width = sizePx,
                height = sizePx,
                tolerance = bgTolerance,
                checkInsetCorners = !isTier2,
            )
            val hasTransparentBorder = stripped || !hasOpaqueCorners(pixels, sizePx, sizePx)

            convertToHighContrastAlphaMask(
                pixels = pixels,
                width = sizePx,
                height = sizePx,
                contrast = spec.extractionContrast,
                hasTransparentBorder = hasTransparentBorder,
            )

            workBitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)

            val layerCount = canvas.saveLayer(0f, 0f, sizeF, sizeF, null)
            drawBackgroundFill(canvas, shapePath, spec.backgroundArgb)

            canvas.save()
            canvas.clipPath(shapePath)

            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = createSrcInColorFilter(spec.foregroundArgb)
            }

            if (stripped) {
                val contentBounds = findNonTransparentBounds(pixels, sizePx, sizePx)
                if (contentBounds != null) {
                    val targetBox = (sizeF * spec.foregroundScale * EXTRACTED_LOGO_FIT_RATIO).roundToInt()
                        .coerceAtLeast(1)
                    val bw = contentBounds.width().toFloat()
                    val bh = contentBounds.height().toFloat()
                    val scale = min(targetBox / bw, targetBox / bh)
                    val drawW = bw * scale
                    val drawH = bh * scale
                    val left = (sizeF - drawW) / 2f
                    val top = (sizeF - drawH) / 2f
                    val dstRect = RectF(left, top, left + drawW, top + drawH)
                    canvas.drawBitmap(workBitmap, contentBounds, dstRect, tintPaint)
                } else {
                    val targetBox = sizeF * spec.foregroundScale
                    val offset = (sizeF - targetBox) / 2f
                    val dstRect = RectF(offset, offset, offset + targetBox, offset + targetBox)
                    canvas.drawBitmap(workBitmap, null, dstRect, tintPaint)
                }
            } else {
                val targetBox = sizeF * spec.foregroundScale
                val offset = (sizeF - targetBox) / 2f
                val dstRect = RectF(offset, offset, offset + targetBox, offset + targetBox)
                canvas.drawBitmap(workBitmap, null, dstRect, tintPaint)
            }

            canvas.restore()
            applyAntiAliasedShapeMask(canvas, shapePath)
            canvas.restoreToCount(layerCount)
        } finally {
            workBitmap.recycle()
        }
    }

    private fun renderGrayscaleTint(
        canvas: Canvas,
        rawDrawable: Drawable,
        spec: ResolvedIconPackSpec,
        shapePath: Path,
        sizePx: Int,
        sizeF: Float,
    ) {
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

    private fun renderKeepOriginal(
        canvas: Canvas,
        rawDrawable: Drawable,
        shapePath: Path,
        sizePx: Int,
        sizeF: Float,
    ) {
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

    private fun createSrcInColorFilter(colorArgb: Int) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            BlendModeColorFilter(colorArgb, BlendMode.SRC_IN)
        } else {
            @Suppress("DEPRECATION")
            PorterDuffColorFilter(colorArgb, PorterDuff.Mode.SRC_IN)
        }

    private fun computeBackgroundTolerance(contrast: Float): Int =
        (28f + contrast.coerceIn(0f, 1f) * 34f).roundToInt()

    private fun hasOpaqueCorners(pixels: IntArray, width: Int, height: Int): Boolean {
        if (width < 4 || height < 4) return false
        val corners = intArrayOf(
            pixels[1 * width + 1],
            pixels[1 * width + (width - 2)],
            pixels[(height - 2) * width + 1],
            pixels[(height - 2) * width + (width - 2)],
        )
        var opaqueCount = 0
        for (c in corners) {
            if ((c ushr 24) >= OPAQUE_ALPHA_THRESHOLD) opaqueCount++
        }
        return opaqueCount >= 3
    }

    /**
     * Detects a uniform solid background color from the 4 corners (optionally checking inset
     * corners inside a rounded-square/circular legacy icon's opaque bounding box) and runs a
     * border-seeded 4-neighbor BFS flood-fill to strip matching background pixels with soft edge
     * feathering. Returns true if a background was detected and safely stripped.
     */
    private fun stripUniformSolidFill(
        pixels: IntArray,
        width: Int,
        height: Int,
        tolerance: Int,
        checkInsetCorners: Boolean,
    ): Boolean {
        if (width < 6 || height < 6) return false

        val total = width * height
        var opaqueCount = 0
        for (px in pixels) {
            if ((px ushr 24) >= ALPHA_LOW_THRESHOLD) opaqueCount++
        }
        if (opaqueCount == 0) return false

        val outerCorners = intArrayOf(
            pixels[1 * width + 1],
            pixels[1 * width + (width - 2)],
            pixels[(height - 2) * width + 1],
            pixels[(height - 2) * width + (width - 2)],
        )

        var bgColor = detectUniformCornerColor(outerCorners, CORNER_UNIFORMITY_TOLERANCE)
        if (bgColor == null && checkInsetCorners) {
            val bounds = findNonTransparentBounds(pixels, width, height)
            if (bounds != null && bounds.width() >= 10 && bounds.height() >= 10) {
                val insetX = (bounds.width() * 0.18f).roundToInt().coerceAtLeast(1)
                val insetY = (bounds.height() * 0.18f).roundToInt().coerceAtLeast(1)
                val x0 = (bounds.left + insetX).coerceIn(0, width - 1)
                val x1 = (bounds.right - 1 - insetX).coerceIn(0, width - 1)
                val y0 = (bounds.top + insetY).coerceIn(0, height - 1)
                val y1 = (bounds.bottom - 1 - insetY).coerceIn(0, height - 1)
                val insetCorners = intArrayOf(
                    pixels[y0 * width + x0],
                    pixels[y0 * width + x1],
                    pixels[y1 * width + x0],
                    pixels[y1 * width + x1],
                )
                bgColor = detectUniformCornerColor(insetCorners, CORNER_UNIFORMITY_TOLERANCE)
            }
        }
        if (bgColor == null) return false

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun enqueueIfSeed(idx: Int) {
            if (visited[idx]) return
            val c = pixels[idx]
            val a = c ushr 24
            if (a < ALPHA_LOW_THRESHOLD || colorDistance(c, bgColor) <= tolerance) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        // Seed all 4 border edges
        for (x in 0 until width) {
            enqueueIfSeed(x)
            enqueueIfSeed((height - 1) * width + x)
        }
        for (y in 1 until height - 1) {
            enqueueIfSeed(y * width)
            enqueueIfSeed(y * width + (width - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % width
            val y = idx / width

            if (x > 0) enqueueIfSeed(idx - 1)
            if (x < width - 1) enqueueIfSeed(idx + 1)
            if (y > 0) enqueueIfSeed(idx - width)
            if (y < height - 1) enqueueIfSeed(idx + width)
        }

        var removedOpaque = 0
        for (i in 0 until total) {
            if (visited[i] && (pixels[i] ushr 24) >= ALPHA_LOW_THRESHOLD) {
                removedOpaque++
            }
        }

        // Safety guard: never erase almost the entire icon (e.g., solid single-color tile)
        if (removedOpaque == 0 || removedOpaque.toFloat() / opaqueCount.toFloat() > MAX_REMOVAL_RATIO) {
            return false
        }

        val softLimit = (tolerance * SOFT_EDGE_MULTIPLIER).coerceAtLeast(tolerance + 1f)
        val tolF = tolerance.toFloat()

        for (i in 0 until total) {
            if (visited[i]) {
                pixels[i] = 0
            } else {
                val c = pixels[i]
                val a = c ushr 24
                if (a >= ALPHA_LOW_THRESHOLD) {
                    val x = i % width
                    val y = i / width
                    val touchesRemoved =
                        (x > 0 && visited[i - 1]) ||
                            (x < width - 1 && visited[i + 1]) ||
                            (y > 0 && visited[i - width]) ||
                            (y < height - 1 && visited[i + width])
                    if (touchesRemoved) {
                        val dist = colorDistance(c, bgColor).toFloat()
                        if (dist < softLimit) {
                            val feather = ((dist - tolF) / (softLimit - tolF)).coerceIn(0f, 1f)
                            val newAlpha = (a * feather).roundToInt().coerceIn(0, 255)
                            pixels[i] = (newAlpha shl 24) or (c and 0x00FFFFFF)
                        }
                    }
                }
            }
        }

        return true
    }

    private fun detectUniformCornerColor(corners: IntArray, maxSpread: Int): Int? {
        var rSum = 0
        var gSum = 0
        var bSum = 0
        val opaque = IntArray(4)
        var count = 0
        for (c in corners) {
            if ((c ushr 24) >= OPAQUE_ALPHA_THRESHOLD) {
                opaque[count++] = c
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }
        }
        if (count < 3) return null
        val avg = (0xFF shl 24) or
            ((rSum / count) shl 16) or
            ((gSum / count) shl 8) or
            (bSum / count)
        for (i in 0 until count) {
            if (colorDistance(opaque[i], avg) > maxSpread) return null
        }
        return avg
    }

    /**
     * Converts pixel RGB luminance and alpha into a clean high-contrast monochrome alpha mask
     * (white RGB + computed alpha) ready to be tinted with `SRC_IN`.
     */
    private fun convertToHighContrastAlphaMask(
        pixels: IntArray,
        width: Int,
        height: Int,
        contrast: Float,
        hasTransparentBorder: Boolean,
    ) {
        val c = contrast.coerceIn(0f, 1f)
        val total = width * height
        val histogram = IntArray(256)
        var visibleCount = 0

        for (px in pixels) {
            val a = px ushr 24
            if (a >= VISIBLE_ALPHA_THRESHOLD) {
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b).roundToInt().coerceIn(0, 255)
                histogram[lum]++
                visibleCount++
            }
        }
        if (visibleCount == 0) return

        val p05 = percentileFromHistogram(histogram, visibleCount, 0.05f) / 255f
        val p50 = percentileFromHistogram(histogram, visibleCount, 0.50f) / 255f
        val p95 = percentileFromHistogram(histogram, visibleCount, 0.95f) / 255f
        val spread = p95 - p05
        val coverage = visibleCount.toFloat() / total.toFloat()

        // Flat single-color/monochrome silhouette: preserve original alpha shape with subtle gamma.
        if (spread < FLAT_SILHOUETTE_SPREAD) {
            val gamma = 0.78f + c * 0.54f
            for (i in 0 until total) {
                val a = pixels[i] ushr 24
                if (a == 0) continue
                val normA = (a / 255f).pow(gamma)
                val outA = (normA * 255f).roundToInt().coerceIn(0, 255)
                pixels[i] = (outA shl 24) or 0x00FFFFFF
            }
            return
        }

        val invertLuminance =
            !hasTransparentBorder && coverage > 0.74f && p50 > 0.68f && p05 < 0.42f
        val k = 2.5f + c * 9.5f
        val pivot = 0.34f + c * 0.28f
        val sig0 = sigmoid(0f, k, pivot)
        val sig1 = sigmoid(1f, k, pivot)
        val sigRange = (sig1 - sig0).coerceAtLeast(1e-4f)
        val colorLogoFloor = (1f - c) * 0.28f

        val savedOrigAlpha = IntArray(total)
        var outAlphaSum = 0L

        for (i in 0 until total) {
            val px = pixels[i]
            val origA = px ushr 24
            savedOrigAlpha[i] = origA
            if (origA == 0) continue

            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val rawLum = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f

            val stretched = ((rawLum - p05) / spread).coerceIn(0f, 1f)
            val normLum = if (invertLuminance) 1f - stretched else stretched
            val blended = if (invertLuminance) normLum else 0.30f * rawLum + 0.70f * normLum
            var mapped = ((sigmoid(blended, k, pivot) - sig0) / sigRange).coerceIn(0f, 1f)

            // Keep dark colored segments of multi-color logos on transparent backgrounds,
            // while allowing near-black cutouts (< 0.16) to cut cleanly to 0.
            if (hasTransparentBorder && !invertLuminance && rawLum >= 0.16f && mapped < colorLogoFloor) {
                mapped = colorLogoFloor
            }

            val outA = ((origA / 255f) * mapped * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = (outA shl 24) or 0x00FFFFFF
            outAlphaSum += outA
        }

        // Safety net: if output ended up nearly blank, fall back to the original alpha silhouette.
        val avgOutAlpha = outAlphaSum.toFloat() / visibleCount.toFloat()
        if (avgOutAlpha < MIN_AVERAGE_OUTPUT_ALPHA) {
            for (i in 0 until total) {
                val origA = savedOrigAlpha[i]
                pixels[i] = if (origA == 0) 0 else (origA shl 24) or 0x00FFFFFF
            }
        }
    }

    private fun sigmoid(x: Float, k: Float, pivot: Float): Float =
        1f / (1f + exp(-k * (x - pivot)))

    private fun percentileFromHistogram(histogram: IntArray, total: Int, fraction: Float): Int {
        val target = (total * fraction).roundToInt().coerceIn(1, total)
        var acc = 0
        for (i in 0..255) {
            acc += histogram[i]
            if (acc >= target) return i
        }
        return 255
    }

    private fun findNonTransparentBounds(pixels: IntArray, width: Int, height: Int): Rect? {
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                val a = pixels[rowOffset + x] ushr 24
                if (a >= VISIBLE_ALPHA_THRESHOLD) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return null
        return Rect(minX, minY, maxX + 1, maxY + 1)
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
        private const val EXTRACTED_LOGO_FIT_RATIO = 0.82f
        private const val FALLBACK_TINT_ALPHA = 0xD4
        private const val OPAQUE_ALPHA_THRESHOLD = 200
        private const val ALPHA_LOW_THRESHOLD = 32
        private const val VISIBLE_ALPHA_THRESHOLD = 24
        private const val CORNER_UNIFORMITY_TOLERANCE = 32
        private const val SOFT_EDGE_MULTIPLIER = 1.45f
        private const val MAX_REMOVAL_RATIO = 0.93f
        private const val FLAT_SILHOUETTE_SPREAD = 0.14f
        private const val MIN_AVERAGE_OUTPUT_ALPHA = 14f
        private const val MONOCHROME_VISIBILITY_SAMPLE_GRID = 32
        private const val MONOCHROME_VISIBLE_ALPHA_THRESHOLD = 20
        private const val MONOCHROME_MIN_VISIBLE_COVERAGE = 0.01f
        private const val MONOCHROME_MAX_VISIBLE_COVERAGE = 0.95f
        private val DEFAULT_FG_ARGB = Color.WHITE
        private val DEFAULT_BG_ARGB = Color.parseColor(CustomIconPackConfig.DEFAULT_BACKGROUND_HEX)
    }
}
