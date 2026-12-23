package com.broeski.launcher.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherPageType
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.LauncherThemeConfig
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "launcher_theme_prefs",
)

@Singleton
class DataStoreThemeRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ThemeRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        coerceInputValues = true
    }

    override val themeConfig: Flow<LauncherThemeConfig> = context.themeDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            LauncherThemeConfig(
                independentCoverAndInnerLayouts = prefs[KEY_INDEPENDENT_LAYOUTS] ?: false,
                compactTheme = decodeTheme(prefs[KEY_COMPACT_THEME]),
                expandedTheme = decodeTheme(prefs[KEY_EXPANDED_THEME]),
                savedIconPackPresets = decodePresets(prefs[KEY_SAVED_ICON_PRESETS]),
                calendarPackageOverride = prefs[KEY_CALENDAR_PACKAGE_OVERRIDE],
                clockPackageOverride = prefs[KEY_CLOCK_PACKAGE_OVERRIDE],
            ).sanitized()
        }

    override suspend fun setIndependentLayouts(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[KEY_INDEPENDENT_LAYOUTS] = enabled
            if (enabled && prefs[KEY_EXPANDED_THEME] == null) {
                val seedTheme = decodeTheme(prefs[KEY_COMPACT_THEME]).sanitized()
                prefs[KEY_EXPANDED_THEME] = json.encodeToString(seedTheme)
            }
        }
    }

    override suspend fun updateTheme(
        target: ThemeLayoutTarget,
        transform: (LauncherTheme) -> LauncherTheme,
    ) {
        context.themeDataStore.edit { prefs ->
            val useExpanded = target == ThemeLayoutTarget.EXPANDED &&
                (prefs[KEY_INDEPENDENT_LAYOUTS] == true)
            val key = if (useExpanded) KEY_EXPANDED_THEME else KEY_COMPACT_THEME
            val current = decodeTheme(prefs[key])
            val updated = transform(current).sanitized()
            prefs[key] = json.encodeToString(updated)
        }
    }

    override suspend fun resetTheme(target: ThemeLayoutTarget) {
        withContext(ioDispatcher) {
            val defaultPackages = resolveDefaultDockPackages()
            val seedTheme = LauncherTheme(
                dockConfig = DockConfig(
                    pinnedEntries = defaultPackages,
                    useCustomPinnedEntries = defaultPackages.isNotEmpty(),
                ),
            ).sanitized()
            context.themeDataStore.edit { prefs ->
                val useExpanded = target == ThemeLayoutTarget.EXPANDED &&
                    (prefs[KEY_INDEPENDENT_LAYOUTS] == true)
                val key = if (useExpanded) KEY_EXPANDED_THEME else KEY_COMPACT_THEME
                prefs[key] = json.encodeToString(seedTheme)
            }
        }
    }

    override suspend fun seedDefaultDockIfNeeded() {
        withContext(ioDispatcher) {
            context.themeDataStore.edit { prefs ->
                fun shouldSeed(raw: String?): Boolean {
                    if (raw.isNullOrBlank()) return true
                    val dock = decodeTheme(raw).dockConfig
                    return !dock.useCustomPinnedEntries && dock.pinnedEntries.isEmpty()
                }

                val seedCompact = shouldSeed(prefs[KEY_COMPACT_THEME])
                val seedExpanded = prefs[KEY_INDEPENDENT_LAYOUTS] == true &&
                    shouldSeed(prefs[KEY_EXPANDED_THEME])
                if (!seedCompact && !seedExpanded) return@edit

                val defaultPackages = resolveDefaultDockPackages()
                if (defaultPackages.isEmpty()) return@edit

                if (seedCompact) {
                    val current = decodeTheme(prefs[KEY_COMPACT_THEME])
                    val updatedDock = current.dockConfig.copy(
                        pinnedEntries = defaultPackages,
                        useCustomPinnedEntries = true,
                    ).sanitized()
                    val updated = current.copy(
                        dockConfig = updatedDock,
                        showHomeDock = updatedDock.isEnabled,
                    ).sanitized()
                    prefs[KEY_COMPACT_THEME] = json.encodeToString(updated)
                }

                if (seedExpanded) {
                    val current = decodeTheme(prefs[KEY_EXPANDED_THEME])
                    val updatedDock = current.dockConfig.copy(
                        pinnedEntries = defaultPackages,
                        useCustomPinnedEntries = true,
                    ).sanitized()
                    val updated = current.copy(
                        dockConfig = updatedDock,
                        showHomeDock = updatedDock.isEnabled,
                    ).sanitized()
                    prefs[KEY_EXPANDED_THEME] = json.encodeToString(updated)
                }
            }
        }
    }

    override suspend fun resetDockToDefaults(target: ThemeLayoutTarget): List<String> =
        withContext(ioDispatcher) {
            val defaultPackages = resolveDefaultDockPackages()
            context.themeDataStore.edit { prefs ->
                val useExpanded = target == ThemeLayoutTarget.EXPANDED &&
                    (prefs[KEY_INDEPENDENT_LAYOUTS] == true)
                val key = if (useExpanded) KEY_EXPANDED_THEME else KEY_COMPACT_THEME
                val current = decodeTheme(prefs[key])
                val updatedDock = current.dockConfig.copy(
                    pinnedEntries = defaultPackages,
                    useCustomPinnedEntries = defaultPackages.isNotEmpty(),
                ).sanitized()
                val updated = current.copy(
                    dockConfig = updatedDock,
                    showHomeDock = updatedDock.isEnabled,
                ).sanitized()
                prefs[key] = json.encodeToString(updated)
            }
            defaultPackages
        }

    private fun resolveDefaultDockPackages(): List<String> {
        val dialIntent = Intent(Intent.ACTION_DIAL)
        val phonePkg = resolveDefaultPackage(dialIntent)
            ?: firstLaunchablePackageFor(dialIntent)

        val smsPkg = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }
            .getOrNull()
            ?.takeIf { isValidLaunchablePackage(it) }

        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
        val browserCategoryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER)
        val browserPkg = resolveDefaultPackage(browserIntent)
            ?: resolveDefaultPackage(browserCategoryIntent)
            ?: firstLaunchablePackageFor(browserIntent)
            ?: firstLaunchablePackageFor(browserCategoryIntent)

        return listOfNotNull(phonePkg, smsPkg, browserPkg)
            .distinct()
    }

    private fun resolveDefaultPackage(intent: Intent): String? {
        val resolveInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrNull() ?: return null

        val packageName = resolveInfo.activityInfo?.packageName ?: return null
        return packageName.takeIf { isValidLaunchablePackage(it) }
    }

    private fun firstLaunchablePackageFor(intent: Intent): String? {
        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrNull().orEmpty()

        return resolveInfos
            .asSequence()
            .mapNotNull { it.activityInfo?.packageName }
            .firstOrNull { isValidLaunchablePackage(it) }
    }

    private fun isValidLaunchablePackage(packageName: String): Boolean {
        val trimmed = packageName.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed == ANDROID_CHOOSER_PACKAGE) return false
        if (trimmed == context.packageName) return false
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(trimmed) != null
        }.getOrDefault(false)
    }

    override suspend fun saveCustomIconPackPreset(
        name: String,
        config: CustomIconPackConfig,
    ): CustomIconPackPreset {
        val cleanedName = name.trim().ifEmpty { "Custom Preset" }
        val preset = CustomIconPackPreset(
            id = "preset_${System.currentTimeMillis()}",
            name = cleanedName,
            config = config.copy(isEnabled = true).sanitized(),
        )
        context.themeDataStore.edit { prefs ->
            val existing = decodePresets(prefs[KEY_SAVED_ICON_PRESETS])
            val updated = (existing + preset).distinctBy { it.id }
            prefs[KEY_SAVED_ICON_PRESETS] = json.encodeToString(updated)
        }
        return preset
    }

    override suspend fun deleteCustomIconPackPreset(presetId: String) {
        context.themeDataStore.edit { prefs ->
            val existing = decodePresets(prefs[KEY_SAVED_ICON_PRESETS])
            val updated = existing.filterNot { it.id == presetId }
            prefs[KEY_SAVED_ICON_PRESETS] = json.encodeToString(updated)
        }
    }

    override suspend fun setCalendarPackageOverride(packageName: String?) {
        val cleaned = packageName?.trim()?.takeIf { it.isNotEmpty() }
        context.themeDataStore.edit { prefs ->
            if (cleaned != null) {
                prefs[KEY_CALENDAR_PACKAGE_OVERRIDE] = cleaned
            } else {
                prefs.remove(KEY_CALENDAR_PACKAGE_OVERRIDE)
            }
        }
    }

    override suspend fun setClockPackageOverride(packageName: String?) {
        val cleaned = packageName?.trim()?.takeIf { it.isNotEmpty() }
        context.themeDataStore.edit { prefs ->
            if (cleaned != null) {
                prefs[KEY_CLOCK_PACKAGE_OVERRIDE] = cleaned
            } else {
                prefs.remove(KEY_CLOCK_PACKAGE_OVERRIDE)
            }
        }
    }

    override suspend fun exportThemeJson(): String = withContext(ioDispatcher) {
        val current = themeConfig.first().sanitized()
        json.encodeToString(current)
    }

    override suspend fun importThemeJson(jsonString: String): Result<LauncherThemeConfig> =
        withContext(ioDispatcher) {
            runCatching {
                val trimmed = jsonString.trim()
                require(trimmed.isNotEmpty()) { "Theme JSON file is empty." }

                val rootObject: JsonObject = json.parseToJsonElement(trimmed).jsonObject
                val configKeys = setOf(
                    "schemaVersion",
                    "independentCoverAndInnerLayouts",
                    "compactTheme",
                    "expandedTheme",
                    "savedIconPackPresets",
                    "calendarPackageOverride",
                    "clockPackageOverride",
                )
                val themeKeys = setOf(
                    "fontChoice",
                    "rowSpacingDp",
                    "textAlignment",
                    "scrollbarSide",
                    "alphabetSliderPosition",
                    "iconStyle",
                    "iconPackPackageName",
                    "appOverrides",
                    "pages",
                    "homePageId",
                    "homePages",
                    "showHomeDock",
                    "drawerSortMode",
                    "dockConfig",
                    "customIconPack",
                    "defaultHomePageIndex",
                    "showDailyUsageBadges",
                    "headerWidget",
                    "homeGridDensity",
                )

                val isConfigPayload = rootObject.keys.any { it in configKeys }
                val decoded = when {
                    isConfigPayload -> {
                        val rawConfig = json.decodeFromString<LauncherThemeConfig>(trimmed)
                        val compactObj = rootObject["compactTheme"]?.let { element ->
                            runCatching { element.jsonObject }.getOrNull()
                        }
                        val expandedObj = rootObject["expandedTheme"]?.let { element ->
                            runCatching { element.jsonObject }.getOrNull()
                        }
                        rawConfig.copy(
                            compactTheme = migrateLegacyThemeJson(compactObj, rawConfig.compactTheme),
                            expandedTheme = migrateLegacyThemeJson(expandedObj, rawConfig.expandedTheme),
                        )
                    }
                    rootObject.keys.any { it in themeKeys } -> {
                        val theme = migrateLegacyThemeJson(
                            rootObject = rootObject,
                            decoded = json.decodeFromString<LauncherTheme>(trimmed),
                        )
                        LauncherThemeConfig(
                            compactTheme = theme,
                            expandedTheme = theme,
                        )
                    }
                    else -> {
                        throw IllegalArgumentException("Unrecognized theme JSON format.")
                    }
                }.sanitized()

                context.themeDataStore.edit { prefs ->
                    prefs[KEY_INDEPENDENT_LAYOUTS] = decoded.independentCoverAndInnerLayouts
                    prefs[KEY_COMPACT_THEME] = json.encodeToString(decoded.compactTheme)
                    prefs[KEY_EXPANDED_THEME] = json.encodeToString(decoded.expandedTheme)
                    if (isConfigPayload) {
                        prefs[KEY_SAVED_ICON_PRESETS] = json.encodeToString(decoded.savedIconPackPresets)
                        val calendarOverride = decoded.calendarPackageOverride
                        if (calendarOverride != null) {
                            prefs[KEY_CALENDAR_PACKAGE_OVERRIDE] = calendarOverride
                        } else {
                            prefs.remove(KEY_CALENDAR_PACKAGE_OVERRIDE)
                        }
                        val clockOverride = decoded.clockPackageOverride
                        if (clockOverride != null) {
                            prefs[KEY_CLOCK_PACKAGE_OVERRIDE] = clockOverride
                        } else {
                            prefs.remove(KEY_CLOCK_PACKAGE_OVERRIDE)
                        }
                    }
                }

                decoded
            }
        }

    override suspend fun exportThemeToUri(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val payload = exportThemeJson()
            val output = context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Unable to open destination file for writing.")
            output.use { stream ->
                stream.write(payload.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
        }
    }

    override suspend fun importThemeFromUri(uri: Uri): Result<LauncherThemeConfig> =
        withContext(ioDispatcher) {
            runCatching {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Unable to open selected theme file.")
                val payload = input.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
                importThemeJson(payload).getOrThrow()
            }
        }

    private fun decodeTheme(raw: String?): LauncherTheme {
        if (raw.isNullOrBlank()) return LauncherTheme()
        return runCatching {
            val rootObject = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            val decoded = json.decodeFromString<LauncherTheme>(raw)
            migrateLegacyThemeJson(rootObject, decoded)
        }.getOrDefault(LauncherTheme())
    }

    private fun migrateLegacyThemeJson(
        rootObject: JsonObject?,
        decoded: LauncherTheme,
    ): LauncherTheme {
        var normalized = if (
            rootObject != null &&
            !rootObject.containsKey("dockConfig") &&
            !decoded.showHomeDock
        ) {
            decoded.copy(dockConfig = decoded.dockConfig.copy(isEnabled = false))
        } else {
            decoded
        }

        if (rootObject != null &&
            !rootObject.containsKey("pages") &&
            rootObject.containsKey("homePages")
        ) {
            val legacyArray = runCatching { rootObject["homePages"]?.jsonArray }.getOrNull()
            val legacyObjects = legacyArray?.mapNotNull { element ->
                runCatching { element.jsonObject }.getOrNull()
            }.orEmpty()

            val mainHubObj = legacyObjects.firstOrNull { obj ->
                obj["type"]?.jsonPrimitive?.contentOrNull == "MAIN_HUB"
            }
            val mainHubRawTitle = mainHubObj?.get("title")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val mainHubIsCustom = mainHubRawTitle.isNotEmpty() &&
                !LauncherPage.isDefaultRegularPageTitle(mainHubRawTitle)
            val normalizedMainHub = LauncherPage(
                pageId = mainHubObj?.get("id")?.jsonPrimitive?.contentOrNull
                    ?.trim()?.takeIf { it.isNotEmpty() }
                    ?: LauncherTheme.MAIN_HUB_PAGE_ID,
                pageType = LauncherPageType.WIDGET_HUB,
                title = if (mainHubIsCustom) mainHubRawTitle else "",
                isCustomTitle = mainHubIsCustom,
            )

            val orderedWidgetHubs = mutableListOf(normalizedMainHub)
            var widgetCounter = 1
            for (obj in legacyObjects) {
                val type = obj["type"]?.jsonPrimitive?.contentOrNull
                if (type != "WIDGET_PAGE") continue
                val id = obj["id"]?.jsonPrimitive?.contentOrNull
                    ?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "widget_$widgetCounter"
                val rawTitle = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val isCustom = rawTitle.isNotEmpty() &&
                    !LauncherPage.isDefaultRegularPageTitle(rawTitle)
                orderedWidgetHubs.add(
                    LauncherPage(
                        pageId = id,
                        pageType = LauncherPageType.WIDGET_HUB,
                        title = if (isCustom) rawTitle else "",
                        isCustomTitle = isCustom,
                    ),
                )
                widgetCounter++
            }

            val migratedPages = orderedWidgetHubs + LauncherPage(
                pageId = LauncherTheme.APP_LIST_PAGE_ID,
                pageType = LauncherPageType.APP_LIST,
                title = "App List",
                isCustomTitle = false,
            )

            val migratedHomePageId = if (rootObject.containsKey("homePageId")) {
                normalized.homePageId
            } else {
                val legacyDefaultIndex = rootObject["defaultHomePageIndex"]
                    ?.jsonPrimitive?.intOrNull ?: 0
                orderedWidgetHubs.getOrNull(legacyDefaultIndex)?.pageId ?: normalizedMainHub.pageId
            }

            normalized = normalized.copy(
                pages = migratedPages,
                homePageId = migratedHomePageId,
            )
        }

        if (rootObject != null &&
            !rootObject.containsKey("alphabetSliderPosition") &&
            rootObject.containsKey("scrollbarSide") &&
            normalized.scrollbarSide == ScrollbarSide.LEFT
        ) {
            normalized = normalized.copy(
                alphabetSliderPosition = AlphabetSliderPosition.BOTTOM_LEFT,
            )
        }

        return normalized.sanitized()
    }

    private fun decodePresets(raw: String?): List<CustomIconPackPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<CustomIconPackPreset>>(raw)
                .map { it.sanitized() }
                .filter { it.id.isNotEmpty() && it.name.isNotEmpty() }
                .distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val ANDROID_CHOOSER_PACKAGE = "android"
        val KEY_INDEPENDENT_LAYOUTS = booleanPreferencesKey("independent_cover_inner_layouts")
        val KEY_COMPACT_THEME = stringPreferencesKey("compact_theme_json")
        val KEY_EXPANDED_THEME = stringPreferencesKey("expanded_theme_json")
        val KEY_SAVED_ICON_PRESETS = stringPreferencesKey("saved_icon_pack_presets_json")
        val KEY_CALENDAR_PACKAGE_OVERRIDE = stringPreferencesKey("calendar_package_override")
        val KEY_CLOCK_PACKAGE_OVERRIDE = stringPreferencesKey("clock_package_override")
    }
}
