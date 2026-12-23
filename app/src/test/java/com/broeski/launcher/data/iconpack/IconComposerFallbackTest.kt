package com.broeski.launcher.data.iconpack

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.test.core.app.ApplicationProvider
import com.broeski.launcher.data.model.AppIconOverrideMode
import com.broeski.launcher.data.model.CustomIconShape
import com.broeski.launcher.data.model.IconPriorityMode
import com.broeski.launcher.data.model.LegacyIconFallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconComposerFallbackTest {

    private lateinit var iconComposer: IconComposer

    private class TrackingBitmapDrawable(private val bitmap: Bitmap) : Drawable() {
        var drawCount = 0
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun draw(canvas: Canvas) {
            drawCount++
            canvas.drawBitmap(bitmap, null, bounds, paint)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        override fun getIntrinsicWidth(): Int = bitmap.width
        override fun getIntrinsicHeight(): Int = bitmap.height
        override fun getConstantState(): ConstantState? = null
    }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        iconComposer = IconComposer(
            context = context,
            ioDispatcher = Dispatchers.Unconfined,
        )
        iconComposer.clearCache()
    }

    private fun baseSpec(
        priorityMode: IconPriorityMode = IconPriorityMode.AUTO,
        appOverride: AppIconOverrideMode = AppIconOverrideMode.AUTO,
    ) = ResolvedIconPackSpec(
        foregroundArgb = Color.WHITE,
        backgroundArgb = Color.parseColor("#1E1F29"),
        iconShape = CustomIconShape.SQUIRCLE,
        foregroundScale = 0.68f,
        fallbackForLegacyIcons = LegacyIconFallback.SMART_EXTRACT,
        iconPriorityMode = priorityMode,
        perAppOverride = appOverride,
    )

    private fun createSolidBitmap(size: Int, color: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(color)
        return bitmap
    }

    private fun createLogoSilhouetteBitmap(
        size: Int = 108,
        logoSize: Int = 40,
        color: Int = Color.WHITE,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val left = (size - logoSize) / 2f
        val top = (size - logoSize) / 2f
        val paint = Paint().apply { this.color = color }
        canvas.drawRect(left, top, left + logoSize, top + logoSize, paint)
        return bitmap
    }

    @Test
    fun blankAndNearTransparentMonochrome_failsVisibilityCheckAndFallsThroughToTier2SmartExtract() {
        val sizePx = 108
        val fgBitmap = createLogoSilhouetteBitmap(size = sizePx, logoSize = 40, color = Color.CYAN)
        val bgDrawable = TrackingBitmapDrawable(createSolidBitmap(sizePx, Color.DKGRAY))

        // Case 1: completely transparent monochrome bitmap (0% visible pixels)
        val blankMonoBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val blankCoverage = iconComposer.measureMonochromeVisibleCoverage(
            bitmap = blankMonoBitmap,
            sizePx = sizePx,
            sizeF = sizePx.toFloat(),
            foregroundScale = 0.68f,
        )
        assertTrue("Expected < 1% coverage for blank bitmap, got $blankCoverage", blankCoverage < 0.01f)
        assertFalse(iconComposer.isMonochromeCoverageValid(blankCoverage))

        val fgBlank = TrackingBitmapDrawable(fgBitmap)
        val monoBlank = TrackingBitmapDrawable(blankMonoBitmap)
        val adaptiveBlank = AdaptiveIconDrawable(bgDrawable, fgBlank, monoBlank)

        val resultBlank = iconComposer.composeIconBlocking(
            packageName = "com.example.blank",
            spec = baseSpec(),
            drawableProvider = { adaptiveBlank },
            sizePx = sizePx,
        )
        assertNotNull(resultBlank)
        assertEquals(1, monoBlank.drawCount)
        assertEquals(1, fgBlank.drawCount)

        // Case 2: boundary alpha = 20 (strictly alpha > 20 counts as visible -> 0% coverage)
        val alpha20MonoBitmap = createSolidBitmap(sizePx, Color.argb(20, 255, 255, 255))
        val alpha20Coverage = iconComposer.measureMonochromeVisibleCoverage(
            bitmap = alpha20MonoBitmap,
            sizePx = sizePx,
            sizeF = sizePx.toFloat(),
            foregroundScale = 0.68f,
        )
        assertEquals(0f, alpha20Coverage, 0.0001f)
        assertFalse(iconComposer.isMonochromeCoverageValid(alpha20Coverage))

        val fgAlpha20 = TrackingBitmapDrawable(fgBitmap)
        val monoAlpha20 = TrackingBitmapDrawable(alpha20MonoBitmap)
        val adaptiveAlpha20 = AdaptiveIconDrawable(bgDrawable, fgAlpha20, monoAlpha20)

        val resultAlpha20 = iconComposer.composeIconBlocking(
            packageName = "com.example.alpha20",
            spec = baseSpec(),
            drawableProvider = { adaptiveAlpha20 },
            sizePx = sizePx,
        )
        assertNotNull(resultAlpha20)
        assertEquals(1, monoAlpha20.drawCount)
        assertEquals(1, fgAlpha20.drawCount)
    }

    @Test
    fun solidUnmaskedSquareMonochrome_failsVisibilityCheckAndFallsThroughToTier2SmartExtract() {
        val sizePx = 108
        val solidMonoBitmap = createSolidBitmap(sizePx, Color.WHITE)
        val coverage = iconComposer.measureMonochromeVisibleCoverage(
            bitmap = solidMonoBitmap,
            sizePx = sizePx,
            sizeF = sizePx.toFloat(),
            foregroundScale = 0.68f,
        )
        assertTrue("Expected > 95% coverage for solid square, got $coverage", coverage > 0.95f)
        assertFalse(iconComposer.isMonochromeCoverageValid(coverage))

        val bgDrawable = TrackingBitmapDrawable(createSolidBitmap(sizePx, Color.DKGRAY))
        val fgDrawable = TrackingBitmapDrawable(
            createLogoSilhouetteBitmap(size = sizePx, logoSize = 40, color = Color.MAGENTA),
        )
        val monoDrawable = TrackingBitmapDrawable(solidMonoBitmap)
        val adaptiveIcon = AdaptiveIconDrawable(bgDrawable, fgDrawable, monoDrawable)

        val result = iconComposer.composeIconBlocking(
            packageName = "com.example.solid",
            spec = baseSpec(),
            drawableProvider = { adaptiveIcon },
            sizePx = sizePx,
        )
        assertNotNull(result)
        assertEquals(1, monoDrawable.drawCount)
        assertEquals(1, fgDrawable.drawCount)
    }

    @Test
    fun normalLogoSilhouetteMonochrome_passesValidationAndUsesTier1WithoutTier2() {
        val sizePx = 108
        val silhouetteMonoBitmap = createLogoSilhouetteBitmap(size = sizePx, logoSize = 40, color = Color.WHITE)
        val coverage = iconComposer.measureMonochromeVisibleCoverage(
            bitmap = silhouetteMonoBitmap,
            sizePx = sizePx,
            sizeF = sizePx.toFloat(),
            foregroundScale = 0.68f,
        )
        assertTrue("Expected 15%-60% coverage for normal silhouette, got $coverage", coverage in 0.15f..0.60f)
        assertTrue(iconComposer.isMonochromeCoverageValid(coverage))

        val bgDrawable = TrackingBitmapDrawable(createSolidBitmap(sizePx, Color.DKGRAY))
        val fgDrawable = TrackingBitmapDrawable(
            createLogoSilhouetteBitmap(size = sizePx, logoSize = 40, color = Color.GREEN),
        )
        val monoDrawable = TrackingBitmapDrawable(silhouetteMonoBitmap)
        val adaptiveIcon = AdaptiveIconDrawable(bgDrawable, fgDrawable, monoDrawable)

        val result = iconComposer.composeIconBlocking(
            packageName = "com.example.normal",
            spec = baseSpec(),
            drawableProvider = { adaptiveIcon },
            sizePx = sizePx,
        )
        assertNotNull(result)
        assertEquals(1, monoDrawable.drawCount)
        assertEquals(0, fgDrawable.drawCount)
    }

    @Test
    fun preferSmartExtractAndPerAppSmartExtractOverride_skipTier1EvenWithValidMonochrome() {
        val sizePx = 108
        val validMonoBitmap = createLogoSilhouetteBitmap(size = sizePx, logoSize = 40, color = Color.WHITE)
        val fgBitmap = createLogoSilhouetteBitmap(size = sizePx, logoSize = 40, color = Color.YELLOW)
        val bgDrawable = TrackingBitmapDrawable(createSolidBitmap(sizePx, Color.DKGRAY))

        // Subcase A: per-app override SMART_EXTRACT
        val fgPerApp = TrackingBitmapDrawable(fgBitmap)
        val monoPerApp = TrackingBitmapDrawable(validMonoBitmap)
        val adaptivePerApp = AdaptiveIconDrawable(bgDrawable, fgPerApp, monoPerApp)

        val perAppResult = iconComposer.composeIconBlocking(
            packageName = "com.example.override.perapp",
            spec = baseSpec().withAppOverride(AppIconOverrideMode.SMART_EXTRACT),
            drawableProvider = { adaptivePerApp },
            sizePx = sizePx,
        )
        assertNotNull(perAppResult)
        assertEquals(0, monoPerApp.drawCount)
        assertEquals(1, fgPerApp.drawCount)

        // Subcase B: global priority PREFER_SMART_EXTRACT
        val fgGlobal = TrackingBitmapDrawable(fgBitmap)
        val monoGlobal = TrackingBitmapDrawable(validMonoBitmap)
        val adaptiveGlobal = AdaptiveIconDrawable(bgDrawable, fgGlobal, monoGlobal)

        val globalResult = iconComposer.composeIconBlocking(
            packageName = "com.example.override.global",
            spec = baseSpec(priorityMode = IconPriorityMode.PREFER_SMART_EXTRACT),
            drawableProvider = { adaptiveGlobal },
            sizePx = sizePx,
        )
        assertNotNull(globalResult)
        assertEquals(0, monoGlobal.drawCount)
        assertEquals(1, fgGlobal.drawCount)
    }
}
