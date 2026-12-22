package com.broeski.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.LauncherViewModel
import com.broeski.launcher.ui.challenge.ChallengeGateOverlay
import com.broeski.launcher.ui.components.FallbackWidgetPickerDialog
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

    private var fallbackPickerProviders by mutableStateOf<List<AppWidgetProviderInfo>?>(null)

    private val requestDefaultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onRefreshDefaultLauncherStatus()
    }

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = viewModel.getPendingWidgetAdd()
        if (result.resultCode != Activity.RESULT_OK) {
            viewModel.onWidgetAddCancelled(pending?.appWidgetId)
            return@registerForActivityResult
        }

        val data = result.data
        val appWidgetId = data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pending?.appWidgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: (pending?.appWidgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.onWidgetAddCancelled()
            return@registerForActivityResult
        }

        val info = launcherWidgetHost.getAppWidgetInfo(appWidgetId)
        if (info != null) {
            proceedToConfigureOrCommit(appWidgetId, info)
            return@registerForActivityResult
        }

        val provider = data?.let {
            IntentCompat.getParcelableExtra(
                it,
                AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,
                ComponentName::class.java,
            )
        }
        val profile = data?.let {
            IntentCompat.getParcelableExtra(
                it,
                AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE,
                UserHandle::class.java,
            )
        }

        if (provider == null) {
            viewModel.onWidgetAddCancelled(appWidgetId)
            return@registerForActivityResult
        }

        attemptBindWidget(appWidgetId, provider, profile)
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
                            onAddWidgetToStack = { stackId, pageIndex ->
                                startAddWidgetFlow(stackId = stackId, pageIndex = pageIndex)
                            },
                            onOpenEditWidgetStack = { stack ->
                                viewModel.onOpenEditWidgetStack(stack.stackId)
                            },
                            onDismissEditWidgetStack = viewModel::onDismissEditWidgetStack,
                            onRemoveWidgetFromStack = viewModel::onRemoveWidgetFromStack,
                            onReorderWidgetsInStack = viewModel::onReorderWidgetsInStack,
                            onReconfigureWidget = { appWidgetId ->
                                reconfigureWidget(appWidgetId)
                            },
                            onUpdateWidgetStackHeight = viewModel::onUpdateWidgetStackHeight,
                            onUpdateWidgetStackDisplayTarget = viewModel::onUpdateWidgetStackDisplayTarget,
                            onUpdateWidgetStackPageIndex = viewModel::onUpdateWidgetStackPageIndex,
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
                            onSaveAppPolicy = viewModel::onSaveAppPolicy,
                            onResetAppPolicyCooldown = viewModel::onResetAppPolicyCooldown,
                        )
                        }
                    }

                    fallbackPickerProviders?.let { providers ->
                        FallbackWidgetPickerDialog(
                            providers = providers,
                            resolveLabel = { info ->
                                launcherWidgetHost.resolveProviderLabel(info)
                                    ?: info.provider.shortClassName
                            },
                            onSelect = { info ->
                                fallbackPickerProviders = null
                                val pending = viewModel.getPendingWidgetAdd() ?: return@FallbackWidgetPickerDialog
                                attemptBindWidget(
                                    appWidgetId = pending.appWidgetId,
                                    provider = info.provider,
                                    profile = info.profile,
                                )
                            },
                            onDismiss = {
                                fallbackPickerProviders = null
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

    private fun startAddWidgetFlow(stackId: String?, pageIndex: Int) {
        val request = viewModel.prepareAddWidget(stackId = stackId, pageIndex = pageIndex)
        val pickIntent = launcherWidgetHost.buildPickIntent(request.appWidgetId)
        try {
            pickWidgetLauncher.launch(pickIntent)
        } catch (_: ActivityNotFoundException) {
            val providers = launcherWidgetHost.getInstalledProviders()
                .sortedBy { launcherWidgetHost.resolveProviderLabel(it)?.lowercase().orEmpty() }
            if (providers.isEmpty()) {
                viewModel.onWidgetAddCancelled(request.appWidgetId)
                Toast.makeText(this, "No widgets available on this device", Toast.LENGTH_SHORT).show()
            } else {
                fallbackPickerProviders = providers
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
