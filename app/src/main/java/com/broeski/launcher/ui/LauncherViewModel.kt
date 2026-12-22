package com.broeski.launcher.ui

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.broeski.launcher.data.font.FontLoader
import com.broeski.launcher.data.iconpack.IconPackManager
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppOverride
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.FontChoice
import com.broeski.launcher.data.model.HomePageConfig
import com.broeski.launcher.data.model.HomePageType
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.LauncherThemeConfig
import com.broeski.launcher.data.model.NotificationStats
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.data.model.WidgetStackEntity
import com.broeski.launcher.data.repository.AppPolicyRepository
import com.broeski.launcher.data.repository.AppRepository
import com.broeski.launcher.data.repository.LaunchDecision
import com.broeski.launcher.data.repository.NotificationStatsRepository
import com.broeski.launcher.data.repository.OnboardingRepository
import com.broeski.launcher.data.repository.PinnedShortcutRepository
import com.broeski.launcher.data.repository.ThemeRepository
import com.broeski.launcher.data.repository.WidgetStackRepository
import com.broeski.launcher.system.DefaultLauncherController
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.system.NotificationShadeController
import com.broeski.launcher.system.PromoNotificationController
import com.broeski.launcher.system.UsageStatsHelper
import com.broeski.launcher.ui.challenge.ActiveChallengeSession
import com.broeski.launcher.ui.challenge.LaunchChallengeRegistry
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LauncherViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val pinnedShortcutRepository: PinnedShortcutRepository,
    private val themeRepository: ThemeRepository,
    private val appPolicyRepository: AppPolicyRepository,
    private val widgetStackRepository: WidgetStackRepository,
    private val launcherWidgetHost: LauncherWidgetHost,
    private val challengeRegistry: LaunchChallengeRegistry,
    private val iconPackManager: IconPackManager,
    private val fontLoader: FontLoader,
    private val notificationShadeController: NotificationShadeController,
    private val notificationStatsRepository: NotificationStatsRepository,
    private val promoNotificationController: PromoNotificationController,
    private val onboardingRepository: OnboardingRepository,
    private val defaultLauncherController: DefaultLauncherController,
    private val usageStatsHelper: UsageStatsHelper,
) : ViewModel() {

    data class PendingWidgetAddRequest(
        val stackId: String?,
        val pageIndex: Int,
        val displayTarget: WidgetDisplayTarget,
        val heightDp: Int,
        val appWidgetId: Int,
    )

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var cachedRawSystemApps: List<AppInfo> = emptyList()
    private var cachedPinnedShortcuts: List<AppInfo> = emptyList()
    private var cachedPromoOffenderStats: List<NotificationStats> = emptyList()
    private var loadedIconPackPackage: String? = null
    private var hasLoadedAppsOnce: Boolean = false
    private var nextChallengeSessionId: Long = 1L
    private var pendingWidgetAdd: PendingWidgetAddRequest? = null

    init {
        viewModelScope.launch {
            themeRepository.themeConfig.collect { config ->
                applyThemeConfig(config)
            }
        }
        viewModelScope.launch {
            appPolicyRepository.observePolicies().collect { policies ->
                _uiState.update { state ->
                    state.copy(appPolicies = policies)
                }
            }
        }
        viewModelScope.launch {
            pinnedShortcutRepository.observePinnedShortcuts().collect { shortcuts ->
                cachedPinnedShortcuts = shortcuts
                if (hasLoadedAppsOnce) {
                    reapplyOverrides(_uiState.value.activeTheme)
                }
            }
        }
        viewModelScope.launch {
            appRepository.observeAppChanges().collect {
                loadApps(
                    forceRefresh = true,
                    iconPackPackageName = _uiState.value.activeTheme.iconPackPackageName,
                )
                refreshIconPacks()
            }
        }
        viewModelScope.launch {
            notificationStatsRepository.observePromoOffenders().collect { offenders ->
                cachedPromoOffenderStats = offenders
                val resolved = resolvePromoOffenders(offenders, _uiState.value.rawApps)
                _uiState.update { state ->
                    state.copy(promoOffenders = resolved)
                }
            }
        }
        viewModelScope.launch {
            widgetStackRepository.observeWidgetStacks().collect { stacks ->
                _uiState.update { state ->
                    val nextEditingId = state.editingWidgetStackId?.takeIf { id ->
                        stacks.any { it.stackId == id }
                    }
                    state.copy(
                        widgetStacks = stacks,
                        editingWidgetStackId = nextEditingId,
                    )
                }
            }
        }
        viewModelScope.launch {
            onboardingRepository.hasCompletedOnboarding.collect { completed ->
                _uiState.update { state ->
                    if (!state.isOnboardingChecked) {
                        state.copy(
                            isOnboardingChecked = true,
                            hasCompletedOnboarding = completed,
                            isOnboardingOpen = !completed,
                        )
                    } else {
                        state.copy(hasCompletedOnboarding = completed)
                    }
                }
            }
        }
        refreshIconPacks()
        onRefreshAccessibilityStatus()
        onRefreshNotificationListenerStatus()
        onRefreshDefaultLauncherStatus()
        onRefreshUsageStats()
    }

    private suspend fun applyThemeConfig(config: LauncherThemeConfig) {
        val state = _uiState.value
        val activeTheme = config.themeFor(state.isExpandedLayout)
        val effectiveEditingTarget = if (config.independentCoverAndInnerLayouts) {
            state.editingLayoutTarget
        } else {
            ThemeLayoutTarget.COMPACT
        }
        val editingTheme = if (
            config.independentCoverAndInnerLayouts &&
            effectiveEditingTarget == ThemeLayoutTarget.EXPANDED
        ) {
            config.expandedTheme
        } else {
            config.compactTheme
        }

        val activeFontFamily = fontLoader.resolveFontFamily(activeTheme.fontChoice)
        val editingFontFamily = if (editingTheme.fontChoice == activeTheme.fontChoice) {
            activeFontFamily
        } else {
            fontLoader.resolveFontFamily(editingTheme.fontChoice)
        }

        _uiState.update { current ->
            current.copy(
                themeConfig = config,
                editingLayoutTarget = effectiveEditingTarget,
                activeFontFamily = activeFontFamily,
                editingFontFamily = editingFontFamily,
            )
        }

        val targetIconPack = activeTheme.iconPackPackageName
        if (!hasLoadedAppsOnce || targetIconPack != loadedIconPackPackage) {
            loadApps(
                forceRefresh = false,
                iconPackPackageName = targetIconPack,
            )
        } else {
            reapplyOverrides(activeTheme)
        }
    }

    private fun loadApps(
        forceRefresh: Boolean,
        iconPackPackageName: String?,
    ) {
        viewModelScope.launch {
            val apps = appRepository.getInstalledApps(
                forceRefresh = forceRefresh,
                iconPackPackageName = iconPackPackageName,
            )
            cachedRawSystemApps = apps
            loadedIconPackPackage = iconPackPackageName
            hasLoadedAppsOnce = true
            reapplyOverrides(_uiState.value.activeTheme)
        }
    }

    private fun reapplyOverrides(activeTheme: LauncherTheme) {
        val overrides = activeTheme.appOverrides
        val transformed = (cachedRawSystemApps + cachedPinnedShortcuts).map { app ->
            val override = overrides[app.appKey]
            val effectiveLabel = override?.customLabel?.trim()?.takeIf { it.isNotEmpty() }
                ?: app.originalLabel
            app.copy(
                label = effectiveLabel,
                firstLetter = AppInfo.computeFirstLetter(effectiveLabel),
                isHidden = override?.isHidden ?: false,
                isPinnedFavorite = override?.isPinnedFavorite ?: false,
            )
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })

        val visibleApps = transformed.filterNot { it.isHidden }
        val pinnedFavorites = visibleApps.filter { it.isPinnedFavorite }
        val favorites = if (pinnedFavorites.isNotEmpty()) {
            pinnedFavorites
        } else {
            visibleApps.take(DEFAULT_FAVORITES_COUNT)
        }
        val letters = visibleApps
            .map { it.firstLetter }
            .distinct()
            .sortedWith(
                compareBy<Char> { if (it == '#') 1 else 0 }.thenBy { it },
            )

        _uiState.update { state ->
            state.copy(
                isLoading = false,
                rawApps = transformed,
                allApps = visibleApps,
                favoriteApps = favorites,
                availableLetters = letters,
                promoOffenders = resolvePromoOffenders(cachedPromoOffenderStats, transformed),
            )
        }
    }

    private fun resolvePromoOffenders(
        stats: List<NotificationStats>,
        rawApps: List<AppInfo>,
    ): List<PromoOffenderItem> = stats.map { stat ->
        val appName = rawApps.firstOrNull {
            it.packageName == stat.packageName && !it.isPinnedShortcut
        }?.label ?: promoNotificationController.resolveAppLabel(stat.packageName)
        PromoOffenderItem(
            packageName = stat.packageName,
            channelId = stat.channelId,
            appName = appName,
            promoCount = stat.promoCount,
            lastSeenTimestamp = stat.lastSeenTimestamp,
        )
    }

    fun onWindowSizeClassChanged(isExpandedLayout: Boolean) {
        if (_uiState.value.isExpandedLayout == isExpandedLayout) return
        val config = _uiState.value.themeConfig
        _uiState.update { state ->
            state.copy(isExpandedLayout = isExpandedLayout)
        }
        viewModelScope.launch {
            applyThemeConfig(config)
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
            )
        }
    }

    fun onClearSearch() {
        _uiState.update { state ->
            state.copy(searchQuery = "")
        }
    }

    fun onHomePressed() {
        _uiState.update { state ->
            state.copy(
                isSettingsOpen = false,
                activeChallenge = null,
                contextMenu = null,
                editingWidgetStackId = null,
                searchQuery = "",
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
                homeResetNonce = state.homeResetNonce + 1,
            )
        }
    }

    fun onExpandNotificationShade() {
        notificationShadeController.expandNotificationShade()
    }

    fun onRefreshAccessibilityStatus() {
        val enabled = notificationShadeController.isAccessibilityFallbackEnabled()
        _uiState.update { state ->
            if (state.isAccessibilityFallbackEnabled == enabled) {
                state
            } else {
                state.copy(isAccessibilityFallbackEnabled = enabled)
            }
        }
    }

    fun onOpenAccessibilitySettings() {
        notificationShadeController.openAccessibilitySettings()
    }

    fun onRefreshNotificationListenerStatus() {
        val enabled = promoNotificationController.isNotificationListenerEnabled()
        notificationStatsRepository.refreshOffenderWindow()
        _uiState.update { state ->
            if (state.isNotificationListenerEnabled == enabled) {
                state
            } else {
                state.copy(isNotificationListenerEnabled = enabled)
            }
        }
    }

    fun onOpenNotificationListenerSettings() {
        promoNotificationController.openNotificationListenerSettings()
    }

    fun onOpenOnboarding() {
        onRefreshDefaultLauncherStatus()
        onRefreshNotificationListenerStatus()
        onRefreshUsageStats()
        _uiState.update { state ->
            state.copy(
                isSettingsOpen = false,
                isOnboardingOpen = true,
            )
        }
    }

    fun onCompleteOnboarding() {
        _uiState.update { state ->
            state.copy(
                isOnboardingOpen = false,
                hasCompletedOnboarding = true,
                isOnboardingChecked = true,
            )
        }
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted(true)
        }
        onRefreshUsageStats()
    }

    fun onDismissOnboarding() {
        if (_uiState.value.hasCompletedOnboarding) {
            _uiState.update { state ->
                state.copy(isOnboardingOpen = false)
            }
        } else {
            onCompleteOnboarding()
        }
    }

    fun onRefreshDefaultLauncherStatus() {
        val isDefault = defaultLauncherController.isDefaultLauncher()
        _uiState.update { state ->
            if (state.isDefaultLauncher == isDefault) {
                state
            } else {
                state.copy(isDefaultLauncher = isDefault)
            }
        }
    }

    fun createDefaultLauncherRoleIntent(): Intent? =
        defaultLauncherController.createRoleRequestIntent()

    fun onOpenFallbackHomeSettings() {
        defaultLauncherController.openFallbackHomeSettings()
    }

    fun onRefreshUsageStats() {
        val granted = usageStatsHelper.hasUsageAccessPermission()
        if (!granted) {
            _uiState.update { state ->
                if (!state.isUsageAccessGranted && state.todayUsageMillisByPackage.isEmpty()) {
                    state
                } else {
                    state.copy(
                        isUsageAccessGranted = false,
                        todayUsageMillisByPackage = emptyMap(),
                    )
                }
            }
            return
        }
        _uiState.update { state ->
            if (state.isUsageAccessGranted) state else state.copy(isUsageAccessGranted = true)
        }
        viewModelScope.launch {
            val totals = usageStatsHelper.queryTodayUsageMillis()
            _uiState.update { state ->
                if (!state.isUsageAccessGranted) {
                    state
                } else {
                    state.copy(todayUsageMillisByPackage = totals)
                }
            }
        }
    }

    fun onOpenUsageAccessSettings() {
        usageStatsHelper.openUsageAccessSettings()
    }

    fun onTurnOffPromoChannel(offender: PromoOffenderItem) {
        promoNotificationController.openChannelNotificationSettings(
            packageName = offender.packageName,
            channelId = offender.channelId,
        )
    }

    fun onKeepPromoChannel(offender: PromoOffenderItem) {
        viewModelScope.launch {
            notificationStatsRepository.dismissChannelFor30Days(
                packageName = offender.packageName,
                channelId = offender.channelId,
            )
        }
    }

    fun onAlphabetScrub(letter: Char) {
        _uiState.update { state ->
            state.copy(
                searchQuery = "",
                activeAlphabetLetter = letter,
                isScrubbingAlphabet = true,
            )
        }
    }

    fun onAlphabetScrubEnd() {
        _uiState.update { state ->
            state.copy(isScrubbingAlphabet = false)
        }
    }

    fun onLaunchApp(app: AppInfo) {
        if (_uiState.value.activeChallenge != null) return
        viewModelScope.launch {
            when (val decision = appPolicyRepository.evaluateLaunch(app.policyKey)) {
                LaunchDecision.AllowImmediate -> {
                    appRepository.launchApp(app)
                    _uiState.update { state ->
                        state.copy(
                            contextMenu = null,
                            searchQuery = "",
                            activeAlphabetLetter = null,
                            isScrubbingAlphabet = false,
                        )
                    }
                }

                is LaunchDecision.RequireChallenge -> {
                    val challenge = challengeRegistry.createChallenge(decision.policy)
                    if (challenge == null) {
                        appRepository.launchApp(app)
                        _uiState.update { state ->
                            state.copy(
                                contextMenu = null,
                                searchQuery = "",
                                activeAlphabetLetter = null,
                                isScrubbingAlphabet = false,
                            )
                        }
                    } else {
                        val session = ActiveChallengeSession(
                            sessionId = nextChallengeSessionId++,
                            app = app,
                            policy = decision.policy,
                            challenge = challenge,
                        )
                        _uiState.update { state ->
                            state.copy(
                                contextMenu = null,
                                activeChallenge = session,
                            )
                        }
                    }
                }
            }
        }
    }

    fun onOpenAppContextMenu(app: AppInfo) {
        if (_uiState.value.activeChallenge != null) return
        val shouldLoadShortcuts = !app.isPinnedShortcut
        _uiState.update { state ->
            state.copy(
                contextMenu = AppContextMenuState(
                    app = app,
                    shortcuts = emptyList(),
                    isLoadingShortcuts = shouldLoadShortcuts,
                ),
            )
        }
        if (!shouldLoadShortcuts) return

        viewModelScope.launch {
            val shortcuts = appRepository.getAppShortcuts(app)
            _uiState.update { state ->
                val current = state.contextMenu ?: return@update state
                if (current.app.appKey == app.appKey &&
                    current.app.userHandle == app.userHandle
                ) {
                    state.copy(
                        contextMenu = current.copy(
                            shortcuts = shortcuts,
                            isLoadingShortcuts = false,
                        ),
                    )
                } else {
                    state
                }
            }
        }
    }

    fun onDismissAppContextMenu() {
        _uiState.update { state ->
            if (state.contextMenu == null) state else state.copy(contextMenu = null)
        }
    }

    fun onLaunchShortcut(app: AppInfo, shortcut: AppShortcutItem) {
        if (_uiState.value.activeChallenge != null) return
        _uiState.update { state -> state.copy(contextMenu = null) }
        viewModelScope.launch {
            when (val decision = appPolicyRepository.evaluateLaunch(app.policyKey)) {
                LaunchDecision.AllowImmediate -> {
                    appRepository.launchShortcut(shortcut)
                    _uiState.update { state ->
                        state.copy(
                            searchQuery = "",
                            activeAlphabetLetter = null,
                            isScrubbingAlphabet = false,
                        )
                    }
                }

                is LaunchDecision.RequireChallenge -> {
                    val challenge = challengeRegistry.createChallenge(decision.policy)
                    if (challenge == null) {
                        appRepository.launchShortcut(shortcut)
                        _uiState.update { state ->
                            state.copy(
                                searchQuery = "",
                                activeAlphabetLetter = null,
                                isScrubbingAlphabet = false,
                            )
                        }
                    } else {
                        val session = ActiveChallengeSession(
                            sessionId = nextChallengeSessionId++,
                            app = app,
                            policy = decision.policy,
                            challenge = challenge,
                            shortcut = shortcut,
                        )
                        _uiState.update { state ->
                            state.copy(activeChallenge = session)
                        }
                    }
                }
            }
        }
    }

    fun onOpenAppInfo(app: AppInfo) {
        _uiState.update { state -> state.copy(contextMenu = null) }
        appRepository.openAppInfo(app)
    }

    fun onUninstallApp(app: AppInfo) {
        _uiState.update { state -> state.copy(contextMenu = null) }
        appRepository.requestUninstallApp(app)
    }

    fun onRemovePinnedShortcut(app: AppInfo) {
        val shortcutKey = app.pinnedShortcutKey ?: return
        _uiState.update { state -> state.copy(contextMenu = null) }
        val activeTarget = currentActiveTarget()
        viewModelScope.launch {
            pinnedShortcutRepository.deletePinnedShortcut(shortcutKey)
            appPolicyRepository.deletePolicy(app.policyKey)
            themeRepository.updateTheme(activeTarget) { theme ->
                val updatedOverrides = theme.appOverrides.toMutableMap()
                updatedOverrides.remove(app.appKey)
                theme.copy(appOverrides = updatedOverrides)
            }
            postStatus("Removed \"${app.label}\"")
        }
    }

    fun onChallengePassed() {
        val session = _uiState.value.activeChallenge ?: return
        _uiState.update { state ->
            state.copy(
                activeChallenge = null,
                searchQuery = "",
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
            )
        }
        viewModelScope.launch {
            appPolicyRepository.recordChallengePassed(session.app.policyKey)
            val shortcut = session.shortcut
            if (shortcut != null) {
                appRepository.launchShortcut(shortcut)
            } else {
                appRepository.launchApp(session.app)
            }
        }
    }

    fun onChallengeCancelled() {
        _uiState.update { state ->
            state.copy(activeChallenge = null)
        }
    }

    fun onSaveAppPolicy(policy: AppPolicy) {
        viewModelScope.launch {
            if (!policy.isRestricted) {
                appPolicyRepository.deletePolicy(policy.packageName)
            } else {
                appPolicyRepository.savePolicy(policy)
            }
        }
    }

    fun onResetAppPolicyCooldown(packageName: String) {
        viewModelScope.launch {
            appPolicyRepository.resetCooldown(packageName)
        }
    }

    fun onSubmitSearch() {
        val firstMatch = _uiState.value.filteredApps.firstOrNull() ?: return
        onLaunchApp(firstMatch)
    }

    fun onOpenSettings() {
        val state = _uiState.value
        val initialTarget = if (
            state.themeConfig.independentCoverAndInnerLayouts &&
            state.isExpandedLayout
        ) {
            ThemeLayoutTarget.EXPANDED
        } else {
            ThemeLayoutTarget.COMPACT
        }
        _uiState.update { current ->
            current.copy(
                isSettingsOpen = true,
                editingLayoutTarget = initialTarget,
            )
        }
        refreshIconPacks()
        viewModelScope.launch {
            applyThemeConfig(_uiState.value.themeConfig)
        }
    }

    fun onCloseSettings() {
        _uiState.update { state ->
            state.copy(isSettingsOpen = false)
        }
    }

    fun onSelectEditingLayoutTarget(target: ThemeLayoutTarget) {
        val config = _uiState.value.themeConfig
        val resolvedTarget = if (config.independentCoverAndInnerLayouts) {
            target
        } else {
            ThemeLayoutTarget.COMPACT
        }
        _uiState.update { state ->
            state.copy(editingLayoutTarget = resolvedTarget)
        }
        viewModelScope.launch {
            applyThemeConfig(config)
        }
    }

    fun onToggleIndependentLayouts(enabled: Boolean) {
        viewModelScope.launch {
            themeRepository.setIndependentLayouts(enabled)
            if (!enabled) {
                _uiState.update { it.copy(editingLayoutTarget = ThemeLayoutTarget.COMPACT) }
            }
        }
    }

    fun onSelectSystemFont(systemFont: SystemFont) {
        updateEditingTheme { theme ->
            theme.copy(fontChoice = FontChoice.System(systemFont))
        }
    }

    fun onImportCustomFont(uri: Uri) {
        viewModelScope.launch {
            fontLoader.importFontFromUri(uri)
                .onSuccess { customFont ->
                    themeRepository.updateTheme(currentEditingTarget()) { theme ->
                        theme.copy(fontChoice = customFont)
                    }
                    postStatus("Imported font: ${customFont.displayName}")
                }
                .onFailure { error ->
                    postStatus(error.message ?: "Failed to import font.")
                }
        }
    }

    fun onUpdateRowSpacing(spacingDp: Float) {
        updateEditingTheme { theme ->
            theme.copy(rowSpacingDp = spacingDp)
        }
    }

    fun onSelectTextAlignment(alignment: LauncherTextAlignment) {
        updateEditingTheme { theme ->
            theme.copy(textAlignment = alignment)
        }
    }

    fun onSelectScrollbarSide(side: ScrollbarSide) {
        updateEditingTheme { theme ->
            theme.copy(scrollbarSide = side)
        }
    }

    fun onSelectIconStyle(iconStyle: IconStyle) {
        updateEditingTheme { theme ->
            theme.copy(iconStyle = iconStyle)
        }
    }

    fun onSelectIconPack(packageName: String?) {
        updateEditingTheme { theme ->
            theme.copy(iconPackPackageName = packageName)
        }
    }

    fun onToggleShowHomeDock(enabled: Boolean) {
        updateEditingTheme { theme ->
            theme.copy(showHomeDock = enabled)
        }
    }

    fun onAddWidgetPage() {
        updateEditingTheme { theme ->
            if (theme.homePages.size >= LauncherTheme.MAX_HOME_PAGES) {
                return@updateEditingTheme theme
            }
            val existingCount = theme.homePages.count { it.type == HomePageType.WIDGET_PAGE }
            val nextNumber = existingCount + 1
            val newPage = HomePageConfig(
                id = "widget_${System.currentTimeMillis()}_$nextNumber",
                title = "Widget Page $nextNumber",
                type = HomePageType.WIDGET_PAGE,
            )
            theme.copy(homePages = theme.homePages + newPage)
        }
    }

    fun onRemoveWidgetPage(pageId: String) {
        updateEditingTheme { theme ->
            val updated = theme.homePages.filterNot {
                it.type == HomePageType.WIDGET_PAGE && it.id == pageId
            }
            theme.copy(homePages = updated)
        }
    }

    fun onMoveWidgetPage(pageId: String, moveEarlier: Boolean) {
        updateEditingTheme { theme ->
            val pages = theme.homePages.toMutableList()
            val index = pages.indexOfFirst {
                it.type == HomePageType.WIDGET_PAGE && it.id == pageId
            }
            if (index <= 0) return@updateEditingTheme theme
            val targetIndex = if (moveEarlier) index - 1 else index + 1
            if (targetIndex < 1 || targetIndex > pages.lastIndex) return@updateEditingTheme theme
            val temp = pages[index]
            pages[index] = pages[targetIndex]
            pages[targetIndex] = temp
            theme.copy(homePages = pages)
        }
    }

    fun onSetExtraWidgetPageCount(targetExtraCount: Int) {
        val clamped = targetExtraCount.coerceIn(0, LauncherTheme.MAX_HOME_PAGES - 1)
        updateEditingTheme { theme ->
            val mainHub = theme.homePages.firstOrNull { it.type == HomePageType.MAIN_HUB }
                ?: LauncherTheme.defaultHomePages().first()
            val existingWidgets = theme.homePages
                .filter { it.type == HomePageType.WIDGET_PAGE }
                .toMutableList()

            when {
                existingWidgets.size > clamped -> {
                    val trimmed = existingWidgets.take(clamped)
                    theme.copy(homePages = listOf(mainHub) + trimmed)
                }

                existingWidgets.size < clamped -> {
                    var nextNumber = existingWidgets.size + 1
                    val now = System.currentTimeMillis()
                    while (existingWidgets.size < clamped) {
                        existingWidgets.add(
                            HomePageConfig(
                                id = "widget_${now}_$nextNumber",
                                title = "Widget Page $nextNumber",
                                type = HomePageType.WIDGET_PAGE,
                            ),
                        )
                        nextNumber++
                    }
                    theme.copy(homePages = listOf(mainHub) + existingWidgets)
                }

                else -> theme
            }
        }
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            val packs = iconPackManager.getInstalledIconPacks()
            _uiState.update { state ->
                state.copy(installedIconPacks = packs)
            }
        }
    }

    fun onUpdateAppOverride(
        appKey: String,
        customLabel: String?,
        isHidden: Boolean,
        isPinnedFavorite: Boolean,
        useActiveLayout: Boolean = false,
    ) {
        val target = if (useActiveLayout) {
            currentActiveTarget()
        } else {
            currentEditingTarget()
        }
        viewModelScope.launch {
            themeRepository.updateTheme(target) { theme ->
                val updatedOverrides = theme.appOverrides.toMutableMap()
                val override = AppOverride(
                    customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
                    isHidden = isHidden,
                    isPinnedFavorite = isPinnedFavorite,
                )
                if (override.isDefault) {
                    updatedOverrides.remove(appKey)
                } else {
                    updatedOverrides[appKey] = override
                }
                theme.copy(appOverrides = updatedOverrides)
            }
        }
    }

    fun onResetCurrentTheme() {
        viewModelScope.launch {
            val target = currentEditingTarget()
            themeRepository.resetTheme(target)
            postStatus("Reset ${target.displayName} theme to defaults")
        }
    }

    fun onExportThemeToUri(uri: Uri) {
        viewModelScope.launch {
            themeRepository.exportThemeToUri(uri)
                .onSuccess { postStatus("Theme exported as JSON") }
                .onFailure { error -> postStatus(error.message ?: "Failed to export theme.") }
        }
    }

    fun onImportThemeFromUri(uri: Uri) {
        viewModelScope.launch {
            themeRepository.importThemeFromUri(uri)
                .onSuccess { postStatus("Theme imported successfully") }
                .onFailure { error -> postStatus(error.message ?: "Failed to import theme JSON.") }
        }
    }

    fun onClearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun onOpenEditWidgetStack(stackId: String) {
        if (_uiState.value.activeChallenge != null) return
        _uiState.update { it.copy(editingWidgetStackId = stackId) }
    }

    fun onDismissEditWidgetStack() {
        _uiState.update { it.copy(editingWidgetStackId = null) }
    }

    fun prepareAddWidget(
        stackId: String?,
        pageIndex: Int,
    ): PendingWidgetAddRequest {
        pendingWidgetAdd?.let { stale ->
            launcherWidgetHost.deleteAppWidgetId(stale.appWidgetId)
        }
        val existingStack = stackId?.let { id ->
            _uiState.value.widgetStacks.firstOrNull { it.stackId == id }
        }
        val appWidgetId = launcherWidgetHost.allocateAppWidgetId()
        val request = PendingWidgetAddRequest(
            stackId = existingStack?.stackId,
            pageIndex = existingStack?.pageIndex ?: pageIndex.coerceAtLeast(0),
            displayTarget = existingStack?.displayTarget ?: WidgetDisplayTarget.BOTH,
            heightDp = existingStack?.heightDp ?: WidgetStackEntity.DEFAULT_HEIGHT_DP,
            appWidgetId = appWidgetId,
        )
        pendingWidgetAdd = request
        return request
    }

    fun getPendingWidgetAdd(): PendingWidgetAddRequest? = pendingWidgetAdd

    fun onWidgetAddCancelled(appWidgetId: Int? = null) {
        val pending = pendingWidgetAdd
        val idToDelete = appWidgetId ?: pending?.appWidgetId
        if (idToDelete != null) {
            launcherWidgetHost.deleteAppWidgetId(idToDelete)
        }
        if (pending != null && (appWidgetId == null || pending.appWidgetId == appWidgetId)) {
            pendingWidgetAdd = null
        }
    }

    fun onWidgetAddCompleted(appWidgetId: Int) {
        val pending = pendingWidgetAdd
        val resolvedStackId = pending?.stackId
        val resolvedPageIndex = pending?.pageIndex ?: 0
        val resolvedDisplayTarget = pending?.displayTarget ?: WidgetDisplayTarget.BOTH
        val resolvedHeightDp = pending?.heightDp ?: WidgetStackEntity.DEFAULT_HEIGHT_DP
        pendingWidgetAdd = null
        viewModelScope.launch {
            widgetStackRepository.addWidgetToStack(
                stackId = resolvedStackId,
                pageIndex = resolvedPageIndex,
                displayTarget = resolvedDisplayTarget,
                heightDp = resolvedHeightDp,
                appWidgetId = appWidgetId,
            )
        }
    }

    fun onRemoveWidgetFromStack(stackId: String, appWidgetId: Int) {
        viewModelScope.launch {
            widgetStackRepository.removeWidget(stackId, appWidgetId)
        }
    }

    fun onDeleteWidgetStack(stackId: String) {
        _uiState.update { state ->
            if (state.editingWidgetStackId == stackId) {
                state.copy(editingWidgetStackId = null)
            } else {
                state
            }
        }
        viewModelScope.launch {
            widgetStackRepository.deleteStack(stackId)
        }
    }

    fun onReorderWidgetsInStack(stackId: String, orderedWidgetIds: List<Int>) {
        viewModelScope.launch {
            widgetStackRepository.reorderWidgetsInStack(stackId, orderedWidgetIds)
        }
    }

    fun onUpdateWidgetStackHeight(stackId: String, heightDp: Int) {
        viewModelScope.launch {
            widgetStackRepository.updateStackHeight(stackId, heightDp)
        }
    }

    fun onUpdateWidgetStackDisplayTarget(
        stackId: String,
        displayTarget: WidgetDisplayTarget,
    ) {
        viewModelScope.launch {
            widgetStackRepository.updateStackDisplayTarget(stackId, displayTarget)
        }
    }

    fun onUpdateWidgetStackPageIndex(stackId: String, pageIndex: Int) {
        viewModelScope.launch {
            widgetStackRepository.updateStackPageIndex(stackId, pageIndex)
        }
    }

    private fun updateEditingTheme(transform: (LauncherTheme) -> LauncherTheme) {
        val target = currentEditingTarget()
        viewModelScope.launch {
            themeRepository.updateTheme(target, transform)
        }
    }

    private fun currentEditingTarget(): ThemeLayoutTarget {
        val state = _uiState.value
        return if (state.themeConfig.independentCoverAndInnerLayouts) {
            state.editingLayoutTarget
        } else {
            ThemeLayoutTarget.COMPACT
        }
    }

    private fun currentActiveTarget(): ThemeLayoutTarget {
        val state = _uiState.value
        return if (state.themeConfig.independentCoverAndInnerLayouts && state.isExpandedLayout) {
            ThemeLayoutTarget.EXPANDED
        } else {
            ThemeLayoutTarget.COMPACT
        }
    }

    private fun postStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    private companion object {
        const val DEFAULT_FAVORITES_COUNT = 6
    }
}
