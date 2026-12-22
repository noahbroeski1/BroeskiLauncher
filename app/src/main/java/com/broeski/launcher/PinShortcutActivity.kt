package com.broeski.launcher

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.broeski.launcher.data.repository.PinnedShortcutRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PinShortcutActivity : ComponentActivity() {

    @Inject
    lateinit var pinnedShortcutRepository: PinnedShortcutRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val request = runCatching { launcherApps?.getPinItemRequest(intent) }.getOrNull()
        val shortcutInfo = request?.shortcutInfo

        val isValidShortcutRequest = request != null &&
            request.isValid &&
            request.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT &&
            shortcutInfo != null

        if (!isValidShortcutRequest) {
            finishSilently()
            return
        }

        val accepted = runCatching { request.accept() }.getOrDefault(false)
        if (!accepted) {
            finishSilently()
            return
        }

        lifecycleScope.launch {
            val savedLabel = runCatching {
                pinnedShortcutRepository.savePinnedShortcut(shortcutInfo)
            }.getOrNull()
            if (savedLabel != null) {
                Toast.makeText(
                    applicationContext,
                    "Added \"$savedLabel\" to Broeski Launcher",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            finishSilently()
        }
    }

    private fun finishSilently() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
