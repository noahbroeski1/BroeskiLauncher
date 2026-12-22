package com.broeski.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.broeski.launcher.ui.LauncherViewModel
import com.broeski.launcher.ui.challenge.ChallengeGateOverlay
import com.broeski.launcher.ui.screen.LauncherScreen
import com.broeski.launcher.ui.screen.SettingsScreen
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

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
                    if (uiState.isSettingsOpen) {
                        SettingsScreen(
                            uiState = uiState,
                            onClose = viewModel::onCloseSettings,
                            onSelectEditingLayoutTarget = viewModel::onSelectEditingLayoutTarget,
                            onToggleIndependentLayouts = viewModel::onToggleIndependentLayouts,
                            onSelectSystemFont = viewModel::onSelectSystemFont,
                            onImportCustomFont = viewModel::onImportCustomFont,
                            onUpdateRowSpacing = viewModel::onUpdateRowSpacing,
                            onSelectTextAlignment = viewModel::onSelectTextAlignment,
                            onSelectScrollbarSide = viewModel::onSelectScrollbarSide,
                            onSelectIconStyle = viewModel::onSelectIconStyle,
                            onSelectIconPack = viewModel::onSelectIconPack,
                            onRefreshIconPacks = viewModel::refreshIconPacks,
                            onToggleShowHomeDock = viewModel::onToggleShowHomeDock,
                            onAddWidgetPage = viewModel::onAddWidgetPage,
                            onRemoveWidgetPage = viewModel::onRemoveWidgetPage,
                            onMoveWidgetPage = viewModel::onMoveWidgetPage,
                            onSetExtraWidgetPageCount = viewModel::onSetExtraWidgetPageCount,
                            onOpenAccessibilitySettings = viewModel::onOpenAccessibilitySettings,
                            onOpenNotificationListenerSettings = viewModel::onOpenNotificationListenerSettings,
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
                        )
                    } else {
                        LauncherScreen(
                            windowSizeClass = windowSizeClass,
                            uiState = uiState,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onClearSearch = viewModel::onClearSearch,
                            onAlphabetScrub = viewModel::onAlphabetScrub,
                            onAlphabetScrubEnd = viewModel::onAlphabetScrubEnd,
                            onLaunchApp = viewModel::onLaunchApp,
                            onOpenAppContextMenu = viewModel::onOpenAppContextMenu,
                            onDismissAppContextMenu = viewModel::onDismissAppContextMenu,
                            onLaunchShortcut = viewModel::onLaunchShortcut,
                            onOpenAppInfo = viewModel::onOpenAppInfo,
                            onUninstallApp = viewModel::onUninstallApp,
                            onRemovePinnedShortcut = viewModel::onRemovePinnedShortcut,
                            onSubmitSearch = viewModel::onSubmitSearch,
                            onOpenSettings = viewModel::onOpenSettings,
                            onExpandNotificationShade = viewModel::onExpandNotificationShade,
                            onTurnOffPromoChannel = viewModel::onTurnOffPromoChannel,
                            onKeepPromoChannel = viewModel::onKeepPromoChannel,
                            onUpdateAppOverride = { appKey, customLabel, isHidden, isPinnedFavorite ->
                                viewModel.onUpdateAppOverride(
                                    appKey = appKey,
                                    customLabel = customLabel,
                                    isHidden = isHidden,
                                    isPinnedFavorite = isPinnedFavorite,
                                    useActiveLayout = true,
                                )
                            },
                            onSaveAppPolicy = viewModel::onSaveAppPolicy,
                            onResetAppPolicyCooldown = viewModel::onResetAppPolicyCooldown,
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

    override fun onResume() {
        super.onResume()
        viewModel.onRefreshAccessibilityStatus()
        viewModel.onRefreshNotificationListenerStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomePressed()
        }
    }
}
