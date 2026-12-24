package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
enum class CustomIconShape(val displayName: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded Square"),
    TEARDROP("Teardrop"),
}

@Serializable
enum class LegacyIconFallback(val displayName: String) {
    SMART_EXTRACT("Smart Extract"),
    GRAYSCALE_TINT("Grayscale Tint"),
    KEEP_ORIGINAL("Keep Original"),
}

@Serializable
enum class IconPriorityMode(val displayName: String) {
    AUTO("Auto"),
    PREFER_SMART_EXTRACT("Force Smart Extract"),
}

@Serializable
enum class AppIconOverrideMode(val displayName: String) {
    AUTO("Auto"),
    SMART_EXTRACT("Force Smart Extract"),
    ORIGINAL("Original"),
}

@Serializable
enum class DynamicMaterialColorToken(
    val token: String,
    val displayName: String,
) {
    PRIMARY("@dynamic/primary", "Dynamic Primary"),
    ON_PRIMARY("@dynamic/on_primary", "Dynamic On Primary"),
    PRIMARY_CONTAINER("@dynamic/primary_container", "Dynamic Container"),
    ON_PRIMARY_CONTAINER("@dynamic/on_primary_container", "Dynamic On Container"),
    SECONDARY("@dynamic/secondary", "Dynamic Secondary"),
    SECONDARY_CONTAINER("@dynamic/secondary_container", "Dynamic Secondary Container"),
    TERTIARY("@dynamic/tertiary", "Dynamic Tertiary"),
    TERTIARY_CONTAINER("@dynamic/tertiary_container", "Dynamic Tertiary Container"),
    SURFACE("@dynamic/surface", "Dynamic Surface"),
    ON_SURFACE("@dynamic/on_surface", "Dynamic On Surface");

    companion object {
        fun fromToken(raw: String): DynamicMaterialColorToken? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            return entries.firstOrNull { it.token.equals(trimmed, ignoreCase = true) }
        }
    }
}

@Immutable
@Serializable
data class CustomIconPackConfig(
    val isEnabled: Boolean = false,
    val foregroundColorHex: String = DEFAULT_FOREGROUND_HEX,
    val backgroundColorHex: String = DEFAULT_BACKGROUND_HEX,
    val iconShape: CustomIconShape = CustomIconShape.SQUIRCLE,
    val foregroundScale: Float = DEFAULT_FOREGROUND_SCALE,
    val iconSizeDp: Float = DEFAULT_ICON_SIZE_DP,
    val iconPriorityMode: IconPriorityMode = IconPriorityMode.AUTO,
    val fallbackForLegacyIcons: LegacyIconFallback = LegacyIconFallback.SMART_EXTRACT,
    val extractionContrast: Float = DEFAULT_EXTRACTION_CONTRAST,
) {
    val iconSizePercent: Int
        get() = ((iconSizeDp / DEFAULT_ICON_SIZE_DP) * 100f).roundToInt()

    fun sanitized(): CustomIconPackConfig = copy(
        foregroundColorHex = normalizeColorSpec(foregroundColorHex, DEFAULT_FOREGROUND_HEX),
        backgroundColorHex = normalizeColorSpec(backgroundColorHex, DEFAULT_BACKGROUND_HEX),
        foregroundScale = foregroundScale.coerceIn(MIN_FOREGROUND_SCALE, MAX_FOREGROUND_SCALE),
        iconSizeDp = iconSizeDp.coerceIn(MIN_ICON_SIZE_DP, MAX_ICON_SIZE_DP),
        extractionContrast = extractionContrast.coerceIn(
            MIN_EXTRACTION_CONTRAST,
            MAX_EXTRACTION_CONTRAST,
        ),
    )

    companion object {
        const val MIN_FOREGROUND_SCALE = 0.56f
        const val MAX_FOREGROUND_SCALE = 0.84f
        const val DEFAULT_FOREGROUND_SCALE = 0.68f
        const val MIN_ICON_SIZE_DP = 44f
        const val MAX_ICON_SIZE_DP = 68f
        const val DEFAULT_ICON_SIZE_DP = 56f
        const val MIN_EXTRACTION_CONTRAST = 0.0f
        const val MAX_EXTRACTION_CONTRAST = 1.0f
        const val DEFAULT_EXTRACTION_CONTRAST = 0.5f
        const val DEFAULT_FOREGROUND_HEX = "#FFFFFF"
        const val DEFAULT_BACKGROUND_HEX = "#1E1F29"

        private val HEX_6_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
        private val HEX_8_REGEX = Regex("^#[0-9A-Fa-f]{8}$")

        fun normalizeColorSpec(raw: String, fallback: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return fallback
            val token = DynamicMaterialColorToken.fromToken(trimmed)
            if (token != null) return token.token
            val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
            return when {
                HEX_6_REGEX.matches(withHash) || HEX_8_REGEX.matches(withHash) -> {
                    withHash.uppercase(Locale.US)
                }
                else -> fallback
            }
        }

        fun formatHexColor(argb: Int): String {
            val alpha = (argb ushr 24) and 0xFF
            return if (alpha == 0xFF) {
                String.format(Locale.US, "#%06X", argb and 0xFFFFFF)
            } else {
                String.format(Locale.US, "#%08X", argb)
            }
        }

        fun displayLabelForColorSpec(colorSpec: String): String {
            val token = DynamicMaterialColorToken.fromToken(colorSpec)
            return token?.displayName ?: normalizeColorSpec(colorSpec, colorSpec)
        }
    }
}

@Immutable
@Serializable
data class CustomIconPackPreset(
    val id: String,
    val name: String,
    val config: CustomIconPackConfig,
) {
    fun sanitized(): CustomIconPackPreset = copy(
        id = id.trim(),
        name = name.trim(),
        config = config.sanitized(),
    )
}

@Immutable
data class QuickIconPalette(
    val name: String,
    val foregroundHex: String,
    val backgroundHex: String,
)

val BUILT_IN_ICON_PALETTES: List<QuickIconPalette> = listOf(
    QuickIconPalette(
        name = "Material You",
        foregroundHex = DynamicMaterialColorToken.ON_PRIMARY_CONTAINER.token,
        backgroundHex = DynamicMaterialColorToken.PRIMARY_CONTAINER.token,
    ),
    QuickIconPalette(
        name = "Material Accent",
        foregroundHex = DynamicMaterialColorToken.PRIMARY.token,
        backgroundHex = DynamicMaterialColorToken.SURFACE.token,
    ),
    QuickIconPalette(
        name = "Midnight Ink",
        foregroundHex = "#FFFFFF",
        backgroundHex = "#181A22",
    ),
    QuickIconPalette(
        name = "Minimal Light",
        foregroundHex = "#181A22",
        backgroundHex = "#F1F3F7",
    ),
    QuickIconPalette(
        name = "Lavender Mist",
        foregroundHex = "#EADDFF",
        backgroundHex = "#2B2046",
    ),
    QuickIconPalette(
        name = "Sage Moss",
        foregroundHex = "#D8F3DC",
        backgroundHex = "#1B3A2B",
    ),
    QuickIconPalette(
        name = "Terracotta",
        foregroundHex = "#FFDCC2",
        backgroundHex = "#4A2511",
    ),
    QuickIconPalette(
        name = "Ocean Slate",
        foregroundHex = "#CAE6FF",
        backgroundHex = "#102A43",
    ),
    QuickIconPalette(
        name = "AMOLED Mono",
        foregroundHex = "#FFFFFF",
        backgroundHex = "#000000",
    ),
)
