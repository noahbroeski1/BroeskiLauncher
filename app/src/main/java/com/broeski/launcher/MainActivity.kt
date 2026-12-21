package com.broeski.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.broeski.launcher.ui.LauncherViewModel
import com.broeski.launcher.ui.screen.LauncherScreen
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
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BroeskiLauncherTheme {
                LauncherScreen(
                    windowSizeClass = windowSizeClass,
                    uiState = uiState,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onClearSearch = viewModel::onClearSearch,
                    onExpandDrawer = viewModel::onExpandDrawer,
                    onCollapseDrawer = viewModel::onCollapseDrawer,
                    onAlphabetScrub = viewModel::onAlphabetScrub,
                    onAlphabetScrubEnd = viewModel::onAlphabetScrubEnd,
                    onLaunchApp = viewModel::onLaunchApp,
                    onSubmitSearch = viewModel::onSubmitSearch,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onCollapseDrawer()
            viewModel.onClearSearch()
        }
    }
}
