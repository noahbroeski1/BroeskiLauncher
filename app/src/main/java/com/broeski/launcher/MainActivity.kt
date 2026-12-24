package com.broeski.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.UserHandle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.broeski.launcher.data.model.HomeGridSpec
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.LauncherViewModel
import com.broeski.launcher.ui.challenge.ChallengeGateOverlay
import com.broeski.launcher.ui.components.GroupedWidgetPickerSheet
import com.broeski.launcher.ui.components.HomeCustomizationCallbacks
import com.broeski.launcher.ui.screen.LauncherScreen
import com.broeski.launcher.ui.screen.OnboardingScreen
import com.broeski.launcher.ui.screen.SettingsScreen
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var launcherWidgetHost: LauncherWidgetHost

    private val viewModel: LauncherViewModel by viewModels()

    private val requestDefaultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onRefreshDefaultLauncherStatus()
    }

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        val pending = viewModel.getPendingWidgetAdd()
        val appWidgetId = data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pending?.appWidgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: (pending?.appWidgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID)

        if (result.resultCode != Activity.RESULT_OK ||
            appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID
        ) {
            viewModel.onWidgetAddCancelled(
                appWidgetId.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }
                    ?: pending?.appWidgetId,
            )
            return@registerForActivityResult
        }

        val info = launcherWidgetHost.getAppWidgetInfo(appWidgetId)
        if (info != null) {
            proceedToConfigureOrCommit(appWidgetId, info)
        } else {
            viewModel.onWidgetAddCancelled(appWidgetId)
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val isExpandedLayout = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(isExpandedLayout) {
                viewModel.onWindowSizeClassChanged(isExpandedLayout)
            }

            BroeskiLauncherTheme(fontFamily = uiState.activeFontFamily) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        uiState.isOnboardingOpen -> {
                            OnboardingScreen(
                                uiState = uiState,
                                isExpandedLayout = isExpandedLayout,
                                canDismissBack = uiState.hasCompletedOnboarding,
                                onRequestDefaultLauncher = ::launchDefaultLauncherRequest,
                                onRefreshDefaultLauncher = viewModel::onRefreshDefaultLauncherStatus,
                                onOpenNotificationListenerSettings = viewModel::onOpenNotificationListenerSettings,
                                onRefreshNotificationListener = viewModel::onRefreshNotificationListenerStatus,
                                onOpenUsageAccessSettings = viewModel::onOpenUsageAccessSettings,
                                onRefreshUsageAccess = viewModel::onRefreshUsageStats,
                                onFinish = viewModel::onCompleteOnboarding,
                                onDismiss = viewModel::onDismissOnboarding,
                            )
                        }

                        uiState.isSettingsOpen -> {
                            SettingsScreen(
                                uiState = uiState,
                                onClose = viewModel::onCloseSettings,
                                onOpenOnboarding = viewModel::onOpenOnboarding,
                                onRequestDefaultLauncher = ::launchDefaultLauncherRequest,
                                onOpenUsageAccessSettings = viewModel::onOpenUsageAccessSettings,
                                onSelectEditingLayoutTarget = viewModel::onSelectEditingLayoutTarget,
                                onToggleIndependentLayouts = viewModel::onToggleIndependentLayouts,
                                onSelectSystemFont = viewModel::onSelectSystemFont,
                                onImportCustomFont = viewModel::onImportCustomFont,
                                onUpdateRowSpacing = viewModel::onUpdateRowSpacing,
                                onSelectTextAlignment = viewModel::onSelectTextAlignment,
                                onSelectScrollbarSide = viewModel::onSelectScrollbarSide,
                                onSelectAlphabetSliderPosition = viewModel::onSelectAlphabetSliderPosition,
                                onSelectHomeGridDensity = { density ->
                                    viewModel.onSelectHomeGridDensity(density, useActiveLayout = false)
                                },
                                onSelectIconStyle = viewModel::onSelectIconStyle,
                                onSelectIconPack = viewModel::onSelectIconPack,
                                onRefreshIconPacks = viewModel::refreshIconPacks,
                                onUpdateHeaderWidgetConfig = { transform ->
                                    viewModel.onUpdateHeaderWidgetConfig(
                                        useActiveLayout = false,
                                        transform = transform,
                                    )
                                },
                                onImportHeaderCustomFont = { uri ->
                                    viewModel.onImportHeaderCustomFont(
                                        uri = uri,
                                        useActiveLayout = false,
                                    )
                                },
                                onUpdateCustomIconPack = { transform ->
                                    viewModel.onUpdateCustomIconPack(
                                        useActiveLayout = false,
                                        transform = transform,
                                    )
                                },
                                onPullIconColorsFromWallpaper = {
                                    viewModel.onPullIconColorsFromWallpaper(
                                        useActiveLayout = false,
                                        enableCustomIconPack = false,
                                    )
                                },
                                onApplyCustomIconPackPreset = viewModel::onApplyCustomIconPackPreset,
                                onSaveCustomIconPackPreset = viewModel::onSaveCustomIconPackPreset,
                                onDeleteCustomIconPackPreset = viewModel::onDeleteCustomIconPackPreset,
                                composeCustomIconPreviews = viewModel::composeCustomIconPreviews,
                                resolveCustomColorArgb = viewModel::resolveCustomColorArgb,
                                onToggleShowHomeDock = viewModel::onToggleShowHomeDock,
                                onSelectDrawerSortMode = viewModel::onSelectDrawerSortMode,
                                onSaveCustomAppOrder = viewModel::onSaveCustomAppOrder,
                                onResetCustomAppOrder = viewModel::onResetCustomAppOrder,
                                onCreateDrawerFolder = { name, iconOverride ->
                                    viewModel.onCreateDrawerFolder(
                                        name = name,
                                        iconOverride = iconOverride,
                                        initialAppKey = null,
                                    )
                                },
                                onUpdateDrawerFolder = viewModel::onUpdateDrawerFolder,
                                onDeleteDrawerFolder = viewModel::onDeleteDrawerFolder,
                                onReorderDrawerFolders = viewModel::onReorderDrawerFolders,
                                onUpdateDockConfig = { transform ->
                                    viewModel.onUpdateDockConfig(
                                        useActiveLayout = false,
                                        transform = transform,
                                    )
                                },
                                onAddAppToDock = { app ->
                                    viewModel.onAddAppToDock(app, useActiveLayout = false)
                                },
                                onRemoveAppFromDock = { app ->
                                    viewModel.onRemoveAppFromDock(app, useActiveLayout = false)
                                },
                                onResetDockToDefaults = {
                                    viewModel.onResetDockToDefaults(useActiveLayout = false)
                                },
                                onMoveDockItem = { appKey, moveLeft ->
                                    viewModel.onMoveDockItem(
                                        appKey = appKey,
                                        moveLeft = moveLeft,
                                        useActiveLayout = false,
                                    )
                                },
                                onSetHomePage = viewModel::onSetHomePage,
                                onAddPage = viewModel::onAddPage,
                                onDeletePage = viewModel::onDeletePage,
                                onMovePage = viewModel::onMovePage,
                                onRenamePage = viewModel::onRenamePage,
                                onOpenAccessibilitySettings = viewModel::onOpenAccessibilitySettings,
                                onOpenNotificationListenerSettings = viewModel::onOpenNotificationListenerSettings,
                                onTurnOffPromoChannel = viewModel::onTurnOffPromoChannel,
                                onKeepPromoChannel = viewModel::onKeepPromoChannel,
                                onToggleDailyUsageBadges = viewModel::onToggleDailyUsageBadges,
                                onUpdateAppOverride = { appKey, customLabel, isHidden, isPinnedFavorite ->
                                    viewModel.onUpdateAppOverride(
                                        appKey = appKey,
                                        customLabel = customLabel,
                                        isHidden = isHidden,
                                        isPinnedFavorite = isPinnedFavorite,
                                        useActiveLayout = false,
                                    )
                                },
                                onSaveAppPolicy = viewModel::onSaveAppPolicy,
                                onResetAppPolicyCooldown = viewModel::onResetAppPolicyCooldown,
                                onResetCurrentTheme = viewModel::onResetCurrentTheme,
                                onExportThemeToUri = viewModel::onExportThemeToUri,
                                onImportThemeFromUri = viewModel::onImportThemeFromUri,
                                onClearStatusMessage = viewModel::onClearStatusMessage,
                                onSetCalendarPackageOverride = viewModel::onSetCalendarPackageOverride,
                                onSetClockPackageOverride = viewModel::onSetClockPackageOverride,
                            )
                        }

                        else -> {
                            LauncherScreen(
                            windowSizeClass = windowSizeClass,
                            uiState = uiState,
                            widgetHost = launcherWidgetHost,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onClearSearch = viewModel::onClearSearch,
                            onAlphabetScrub = viewModel::onAlphabetScrub,
                            onAlphabetScrubEnd = viewModel::onAlphabetScrubEnd,
                            onLaunchApp = viewModel::onLaunchApp,
                            onOpenAppContextMenu = { app, homeGridItemId, homeGridPageId, isFromDock, dockIndex ->
                                viewModel.onOpenAppContextMenu(
                                    app = app,
                                    homeGridItemId = homeGridItemId,
                                    homeGridPageId = homeGridPageId,
                                    isFromDock = isFromDock,
                                    dockIndex = dockIndex,
                                )
                            },
                            onOpenHomeFolderAppContextMenu = { folderId, folderName, app ->
                                viewModel.onOpenAppContextMenu(
                                    app = app,
                                    homeFolderId = folderId,
                                    homeFolderName = folderName,
                                )
                            },
                            onDismissAppContextMenu = viewModel::onDismissAppContextMenu,
                            onLaunchShortcut = viewModel::onLaunchShortcut,
                            onOpenAppInfo = viewModel::onOpenAppInfo,
                            onUninstallApp = viewModel::onUninstallApp,
                            onRemovePinnedShortcut = viewModel::onRemovePinnedShortcut,
                            onSubmitSearch = viewModel::onSubmitSearch,
                            onOpenSettings = viewModel::onOpenSettings,
                            onOpenPageManager = viewModel::onOpenPageManager,
                            onDateClick = viewModel::onDateClick,
                            onClockClick = viewModel::onClockClick,
                            onBatteryClick = viewModel::onBatteryClick,
                            onUpdateHeaderWidget = { transform ->
                                viewModel.onUpdateHeaderWidgetConfig(
                                    useActiveLayout = true,
                                    transform = transform,
                                )
                            },
                            onImportHeaderCustomFont = { uri ->
                                viewModel.onImportHeaderCustomFont(
                                    uri = uri,
                                    useActiveLayout = true,
                                )
                            },
                            onUpdateCustomIconPack = { transform ->
                                viewModel.onUpdateCustomIconPack(
                                    useActiveLayout = true,
                                    transform = transform,
                                )
                            },
                            onPullIconColorsFromWallpaper = {
                                viewModel.onPullIconColorsFromWallpaper(
                                    useActiveLayout = true,
                                    enableCustomIconPack = true,
                                )
                            },
                            onSelectGridDensity = { density ->
                                viewModel.onSelectHomeGridDensity(
                                    density = density,
                                    useActiveLayout = true,
                                )
                            },
                            onToggleDockEnabled = { enabled ->
                                viewModel.onUpdateDockConfig(useActiveLayout = true) { config ->
                                    config.copy(isEnabled = enabled)
                                }
                            },
                            resolveCustomColorArgb = viewModel::resolveCustomColorArgb,
                            onExpandNotificationShade = viewModel::onExpandNotificationShade,
                            onTurnOffPromoChannel = viewModel::onTurnOffPromoChannel,
                            onKeepPromoChannel = viewModel::onKeepPromoChannel,
                            onAddWidget = { stackId, pageId, promoteGridItemId ->
                                viewModel.prepareAddWidget(
                                    stackId = stackId,
                                    pageId = pageId,
                                    promoteGridItemId = promoteGridItemId,
                                )
                            },
                            onSetPendingAddPageId = viewModel::onSetPendingAddPageId,
                            onOpenWidgetContextMenu = viewModel::onOpenWidgetContextMenu,
                            onDismissWidgetContextMenu = viewModel::onDismissWidgetContextMenu,
                            onOpenFolderContextMenu = viewModel::onOpenFolderContextMenu,
                            onDismissFolderContextMenu = viewModel::onDismissFolderContextMenu,
                            onStartResizeGridItem = viewModel::onStartResizeGridItem,
                            onFinishResizeGridItem = viewModel::onFinishResizeGridItem,
                            onStartMoveGridItem = viewModel::onStartMoveGridItem,
                            onFinishMoveGridItem = viewModel::onFinishMoveGridItem,
                            onDismissMenusForDrag = viewModel::onDismissMenusForDrag,
                            onAddAppToHomePage = viewModel::onAddAppToHomePage,
                            onAddAppToHomeFolder = viewModel::onAddAppToHomeFolder,
                            onMergeExternalAppWithHomeGridItem = viewModel::onMergeExternalAppWithHomeGridItem,
                            onRemoveHomeGridItem = viewModel::onRemoveHomeGridItem,
                            onResizeHomeGridItem = viewModel::onResizeHomeGridItem,
                            onMoveHomeGridItem = viewModel::onMoveHomeGridItem,
                            onSwapHomeGridItems = viewModel::onSwapHomeGridItems,
                            onMergeHomeGridItems = viewModel::onMergeHomeGridItems,
                            onRenameHomeFolder = viewModel::onRenameHomeFolder,
                            onRemoveItemFromHomeFolder = viewModel::onRemoveItemFromHomeFolder,
                            onExtractItemFromHomeFolder = viewModel::onExtractItemFromHomeFolder,
                            onExtractItemFromHomeFolderToMergeTarget = viewModel::onExtractItemFromHomeFolderToMergeTarget,
                            onMoveHomeGridItemToPage = viewModel::onMoveHomeGridItemToPage,
                            onUpdateHomeGridItemDisplayTarget = viewModel::onUpdateHomeGridItemDisplayTarget,
                            onOpenEditWidgetStack = viewModel::onOpenEditWidgetStack,
                            onDismissEditWidgetStack = viewModel::onDismissEditWidgetStack,
                            onRemoveWidgetFromStack = viewModel::onRemoveWidgetFromStack,
                            onReorderWidgetsInStack = viewModel::onReorderWidgetsInStack,
                            onReconfigureWidget = { appWidgetId ->
                                reconfigureWidget(appWidgetId)
                            },
                            onUpdateWidgetStackDisplayTarget = viewModel::onUpdateWidgetStackDisplayTarget,
                            onUpdateWidgetStackPageId = viewModel::onUpdateWidgetStackPageId,
                            onDeleteWidgetStack = viewModel::onDeleteWidgetStack,
                            onUpdateAppOverride = { appKey, customLabel, isHidden, isPinnedFavorite ->
                                viewModel.onUpdateAppOverride(
                                    appKey = appKey,
                                    customLabel = customLabel,
                                    isHidden = isHidden,
                                    isPinnedFavorite = isPinnedFavorite,
                                    useActiveLayout = true,
                                )
                            },
                            onSetAppIconOverrideMode = { appKey, mode ->
                                viewModel.onSetAppIconOverrideMode(
                                    appKey = appKey,
                                    mode = mode,
                                    useActiveLayout = true,
                                )
                            },
                            onSaveAppPolicy = viewModel::onSaveAppPolicy,
                            onResetAppPolicyCooldown = viewModel::onResetAppPolicyCooldown,
                            onToggleFolderExpanded = viewModel::onToggleDrawerFolderExpanded,
                            onCreateDrawerFolder = viewModel::onCreateDrawerFolder,
                            onUpdateDrawerFolder = viewModel::onUpdateDrawerFolder,
                            onDeleteDrawerFolder = viewModel::onDeleteDrawerFolder,
                            onMoveAppToFolder = viewModel::onMoveAppToFolder,
                            onSaveCustomAppOrder = viewModel::onSaveCustomAppOrder,
                            onResetCustomAppOrder = viewModel::onResetCustomAppOrder,
                            onOpenUsageAccessSettings = viewModel::onOpenUsageAccessSettings,
                            onAddAppToDock = { app ->
                                viewModel.onAddAppToDock(app, useActiveLayout = true)
                            },
                            onRemoveAppFromDock = { app ->
                                viewModel.onRemoveAppFromDock(app, useActiveLayout = true)
                            },
                            onMoveDockItem = { appKey, moveLeft ->
                                viewModel.onMoveDockItem(
                                    appKey = appKey,
                                    moveLeft = moveLeft,
                                    useActiveLayout = true,
                                )
                            },
                            customizationCallbacks = HomeCustomizationCallbacks(
                                onSelectSystemFont = { font ->
                                    viewModel.onSelectSystemFont(font, useActiveLayout = true)
                                },
                                onImportCustomFont = { uri ->
                                    viewModel.onImportCustomFont(uri, useActiveLayout = true)
                                },
                                onUpdateRowSpacing = { spacing ->
                                    viewModel.onUpdateRowSpacing(spacing, useActiveLayout = true)
                                },
                                onSelectTextAlignment = { alignment ->
                                    viewModel.onSelectTextAlignment(alignment, useActiveLayout = true)
                                },
                                onSelectScrollbarSide = { side ->
                                    viewModel.onSelectScrollbarSide(side, useActiveLayout = true)
                                },
                                onSelectAlphabetSliderPosition = { pos ->
                                    viewModel.onSelectAlphabetSliderPosition(pos, useActiveLayout = true)
                                },
                                onSelectIconStyle = { style ->
                                    viewModel.onSelectIconStyle(style, useActiveLayout = true)
                                },
                                onSelectIconPack = { pack ->
                                    viewModel.onSelectIconPack(pack, useActiveLayout = true)
                                },
                                onRefreshIconPacks = viewModel::refreshIconPacks,
                                onUpdateDockConfig = { transform ->
                                    viewModel.onUpdateDockConfig(
                                        useActiveLayout = true,
                                        transform = transform,
                                    )
                                },
                                onResetDockToDefaults = {
                                    viewModel.onResetDockToDefaults(useActiveLayout = true)
                                },
                                onSelectDrawerSortMode = { mode ->
                                    viewModel.onSelectDrawerSortMode(mode, useActiveLayout = true)
                                },
                                onToggleIndependentLayouts = viewModel::onToggleIndependentLayouts,
                                onSelectEditingLayoutTarget = viewModel::onSelectEditingLayoutTarget,
                                onToggleDailyUsageBadges = { enabled ->
                                    viewModel.onToggleDailyUsageBadges(enabled, useActiveLayout = true)
                                },
                                onApplyCustomIconPackPreset = { preset ->
                                    viewModel.onApplyCustomIconPackPreset(preset, useActiveLayout = true)
                                },
                                onSaveCustomIconPackPreset = { name ->
                                    viewModel.onSaveCustomIconPackPreset(name, useActiveLayout = true)
                                },
                                onDeleteCustomIconPackPreset = viewModel::onDeleteCustomIconPackPreset,
                                composeCustomIconPreviews = { apps, config ->
                                    viewModel.composeCustomIconPreviews(
                                        apps = apps,
                                        config = config,
                                        useActiveLayout = true,
                                    )
                                },
                                onExportThemeToUri = viewModel::onExportThemeToUri,
                            ),
                        )
                        }
                    }

                    if (uiState.isWidgetPickerOpen) {
                        val pendingPageId = uiState.pendingAddPageId
                            ?: viewModel.getPendingWidgetAdd()?.pageId
                            ?: uiState.activeTheme.primaryHubPageId
                        val spec = HomeGridSpec.forPage(
                            isMainHub = pendingPageId == uiState.activeTheme.primaryHubPageId,
                            isWideLayout = isExpandedLayout,
                            density = uiState.activeTheme.homeGridDensity,
                        )
                        GroupedWidgetPickerSheet(
                            widgetHost = launcherWidgetHost,
                            gridColumns = spec.columns,
                            gridRows = spec.rows,
                            pageTitle = pendingPageId?.let { uiState.activeTheme.displayTitleForPageId(it) },
                            onSelectWidget = { info ->
                                val pending = viewModel.onSelectWidgetProvider(info)
                                    ?: return@GroupedWidgetPickerSheet
                                attemptBindWidget(
                                    appWidgetId = pending.appWidgetId,
                                    provider = info.provider,
                                    profile = info.profile,
                                )
                            },
                            onDismiss = {
                                viewModel.onWidgetAddCancelled()
                            },
                        )
                    }

                    uiState.activeChallenge?.let { session ->
                        ChallengeGateOverlay(
                            session = session,
                            isExpandedLayout = isExpandedLayout,
                            onSuccess = viewModel::onChallengePassed,
                            onCancel = viewModel::onChallengeCancelled,
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        launcherWidgetHost.startListening()
    }

    override fun onStop() {
        launcherWidgetHost.stopListening()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onRefreshAccessibilityStatus()
        viewModel.onRefreshNotificationListenerStatus()
        viewModel.onRefreshDefaultLauncherStatus()
        viewModel.onRefreshUsageStats()
    }

    private fun launchDefaultLauncherRequest() {
        val roleIntent = viewModel.createDefaultLauncherRoleIntent()
        if (roleIntent != null) {
            runCatching {
                requestDefaultLauncher.launch(roleIntent)
            }.onFailure {
                viewModel.onOpenFallbackHomeSettings()
            }
        } else {
            viewModel.onOpenFallbackHomeSettings()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomePressed()
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_CONFIGURE_WIDGET -> {
                val pending = viewModel.getPendingWidgetAdd()
                val appWidgetId = data?.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    pending?.appWidgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID,
                ) ?: (pending?.appWidgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID)

                if (resultCode == Activity.RESULT_OK &&
                    appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                ) {
                    viewModel.onWidgetAddCompleted(appWidgetId)
                } else {
                    viewModel.onWidgetAddCancelled(
                        appWidgetId.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }
                            ?: pending?.appWidgetId,
                    )
                }
            }

            REQUEST_RECONFIGURE_WIDGET -> {
                // AppWidgetHost receives updated RemoteViews automatically.
            }
        }
    }

    private fun attemptBindWidget(
        appWidgetId: Int,
        provider: ComponentName,
        profile: UserHandle?,
    ) {
        val bound = launcherWidgetHost.bindAppWidgetIdIfAllowed(appWidgetId, provider, profile)
        if (bound) {
            val info = launcherWidgetHost.getAppWidgetInfo(appWidgetId)
            if (info != null) {
                proceedToConfigureOrCommit(appWidgetId, info)
            } else {
                viewModel.onWidgetAddCancelled(appWidgetId)
            }
            return
        }

        val bindIntent = launcherWidgetHost.buildBindIntent(appWidgetId, provider, profile)
        runCatching {
            bindWidgetLauncher.launch(bindIntent)
        }.onFailure {
            viewModel.onWidgetAddCancelled(appWidgetId)
            Toast.makeText(this, "Unable to request widget bind permission", Toast.LENGTH_SHORT).show()
        }
    }

    private fun proceedToConfigureOrCommit(
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
    ) {
        if (launcherWidgetHost.requiresInitialConfiguration(info)) {
            val started = launcherWidgetHost.startConfigureActivity(
                activity = this,
                appWidgetId = appWidgetId,
                requestCode = REQUEST_CONFIGURE_WIDGET,
            )
            if (!started) {
                viewModel.onWidgetAddCancelled(appWidgetId)
                Toast.makeText(this, "Unable to open widget configuration", Toast.LENGTH_SHORT).show()
            }
        } else {
            viewModel.onWidgetAddCompleted(appWidgetId)
        }
    }

    private fun reconfigureWidget(appWidgetId: Int) {
        val started = launcherWidgetHost.startConfigureActivity(
            activity = this,
            appWidgetId = appWidgetId,
            requestCode = REQUEST_RECONFIGURE_WIDGET,
        )
        if (!started) {
            Toast.makeText(this, "Widget does not support reconfiguration", Toast.LENGTH_SHORT).show()
        }
    }

    private companion object {
        const val REQUEST_CONFIGURE_WIDGET = 1001
        const val REQUEST_RECONFIGURE_WIDGET = 1002
    }
}
