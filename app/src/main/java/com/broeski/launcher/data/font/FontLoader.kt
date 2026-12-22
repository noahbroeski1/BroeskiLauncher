package com.broeski.launcher.data.font

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.broeski.launcher.data.model.FontChoice
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HeaderWidgetFont
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class FontLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val cache = ConcurrentHashMap<String, FontFamily>()
    private val fontsDir: File
        get() = File(context.filesDir, "custom_fonts").apply {
            if (!exists()) mkdirs()
        }

    suspend fun importFontFromUri(uri: Uri): Result<FontChoice.Custom> =
        withContext(ioDispatcher) {
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }

                val displayName = queryDisplayName(uri)
                val targetFile = fontFileForUri(uri.toString())
                val tempFile = File.createTempFile("font_import_", ".tmp", fontsDir)

                try {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("Unable to open selected font file.")
                    val bytesCopied = input.use { stream ->
                        tempFile.outputStream().use { out -> stream.copyTo(out) }
                    }
                    if (bytesCopied <= 0L) {
                        throw IllegalArgumentException("Selected font file is empty.")
                    }

                    val typeface = runCatching { Typeface.createFromFile(tempFile) }.getOrNull()
                        ?: throw IllegalArgumentException("Invalid .ttf or .otf font file.")

                    if (targetFile.exists()) {
                        targetFile.delete()
                    }
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }

                    val finalTypeface = runCatching { Typeface.createFromFile(targetFile) }
                        .getOrDefault(typeface)
                    val fontFamily = FontFamily(finalTypeface)
                    cache[uri.toString()] = fontFamily

                    FontChoice.Custom(
                        uri = uri.toString(),
                        displayName = displayName,
                    )
                } catch (throwable: Throwable) {
                    if (tempFile.exists()) tempFile.delete()
                    throw throwable
                }
            }
        }

    suspend fun resolveFontFamily(fontChoice: FontChoice): FontFamily =
        withContext(ioDispatcher) {
            when (fontChoice) {
                is FontChoice.System -> fontChoice.family.toComposeFontFamily()
                is FontChoice.Custom -> resolveCustomFont(fontChoice.uri)
            }
        }

    suspend fun resolveHeaderFontFamily(
        headerConfig: HeaderWidgetConfig,
        themeFontChoice: FontChoice,
    ): FontFamily = withContext(ioDispatcher) {
        when (headerConfig.font) {
            HeaderWidgetFont.SYSTEM_SANS -> FontFamily.SansSerif
            HeaderWidgetFont.SERIF -> FontFamily.Serif
            HeaderWidgetFont.MONOSPACE -> FontFamily.Monospace
            HeaderWidgetFont.ROUNDED -> resolveRoundedFontFamily()
            HeaderWidgetFont.CUSTOM -> {
                val uri = headerConfig.customFontUri
                    ?: (themeFontChoice as? FontChoice.Custom)?.uri
                if (uri != null) resolveCustomFont(uri) else FontFamily.Default
            }
        }
    }

    private fun resolveRoundedFontFamily(): FontFamily = runCatching {
        val roundedName = DeviceFontFamilyName("sans-serif-rounded")
        FontFamily(
            Font(familyName = roundedName, weight = FontWeight.Light),
            Font(familyName = roundedName, weight = FontWeight.Normal),
            Font(familyName = roundedName, weight = FontWeight.Medium),
            Font(familyName = roundedName, weight = FontWeight.SemiBold),
            Font(familyName = roundedName, weight = FontWeight.Bold),
        )
    }.getOrDefault(FontFamily.SansSerif)

    private fun resolveCustomFont(uriString: String): FontFamily {
        cache[uriString]?.let { return it }

        val targetFile = fontFileForUri(uriString)
        if (targetFile.exists() && targetFile.length() > 0L) {
            val loaded = runCatching {
                FontFamily(Typeface.createFromFile(targetFile))
            }.getOrNull()
            if (loaded != null) {
                cache[uriString] = loaded
                return loaded
            }
        }

        val reimported = runCatching {
            val uri = Uri.parse(uriString)
            val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
            input.use { stream ->
                targetFile.outputStream().use { out -> stream.copyTo(out) }
            }
            if (targetFile.length() <= 0L) return@runCatching null
            FontFamily(Typeface.createFromFile(targetFile))
        }.getOrNull()

        return if (reimported != null) {
            cache[uriString] = reimported
            reimported
        } else {
            FontFamily.Default
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()

        return queried?.trim()?.takeIf { it.isNotEmpty() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotEmpty() }
            ?: "Custom Font"
    }

    private fun fontFileForUri(uriString: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uriString.toByteArray(Charsets.UTF_8))
        val hex = digest.take(16).joinToString("") { byte -> "%02x".format(byte) }
        return File(fontsDir, "$hex.font")
    }

    private fun SystemFont.toComposeFontFamily(): FontFamily = when (this) {
        SystemFont.DEFAULT -> FontFamily.Default
        SystemFont.SANS_SERIF -> FontFamily.SansSerif
        SystemFont.SERIF -> FontFamily.Serif
        SystemFont.MONOSPACE -> FontFamily.Monospace
        SystemFont.CURSIVE -> FontFamily.Cursive
    }
}
