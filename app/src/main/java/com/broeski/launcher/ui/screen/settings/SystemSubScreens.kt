package com.broeski.launcher.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.broeski.launcher.ui.LauncherUiState

@Composable
fun BackupRestoreSubScreen(
    presetCount: Int,
    onExportThemeJson: () -> Unit,
    onImportThemeJson: () -> Unit,
    onRequestResetTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "section_json") {
            SettingsSectionCard(title = "Backup & Restore (JSON)") {
                Text(
                    text = "Export or import your full launcher configuration as a JSON file, including fonts, dock, pages, custom icon pack settings, $presetCount saved icon preset${if (presetCount == 1) "" else "s"}, and app overrides.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onExportThemeJson,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON")
                    }

                    OutlinedButton(
                        onClick = onImportThemeJson,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON")
                    }
                }
            }
        }

        item(key = "section_reset_theme") {
            SettingsSectionCard(title = "Reset Theme") {
                Text(
                    text = "Restore the currently selected layout theme to default typography, spacing, dock, pages, and icons. App rules and folders stored in Room are preserved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRequestResetTheme,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Current Theme")
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PermissionsStatusSubScreen(
    uiState: LauncherUiState,
    onRequestDefaultLauncher: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "perm_default_launcher") {
            SettingsSectionCard(title = "Default Launcher") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    PermissionStatusPill(
                        label = "Default Launcher",
                        enabled = uiState.isDefaultLauncher,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Set Broeski Launcher as your system Home app so pressing Home returns straight to your configured pages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRequestDefaultLauncher,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (uiState.isDefaultLauncher) {
                            "Change Default Launcher"
                        } else {
                            "Set as Default Launcher"
                        },
                    )
                }
            }
        }

        item(key = "perm_notification_access") {
            SettingsSectionCard(title = "Notification Access") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    PermissionStatusPill(
                        label = "Notification Access",
                        enabled = uiState.isNotificationListenerEnabled,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Used locally on-device to detect repeat promotional notification channels without reading private messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenNotificationListenerSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Notification Access Settings")
                }
            }
        }

        item(key = "perm_usage_access") {
            SettingsSectionCard(title = "Usage Access") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    PermissionStatusPill(
                        label = "Usage Access",
                        enabled = uiState.isUsageAccessGranted,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Enables daily screen-time badges on restricted apps and Recently Used / Most Used sorting in the App List.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenUsageAccessSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Usage Access Settings")
                }
            }
        }

        item(key = "perm_accessibility_fallback") {
            SettingsSectionCard(title = "Gestures (Accessibility Fallback)") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    PermissionStatusPill(
                        label = "Swipe-Down Fallback",
                        enabled = uiState.isAccessibilityFallbackEnabled,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Swiping down on any page expands the notification shade via StatusBarManager reflection. Enable AccessibilityService only if your device blocks reflection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Accessibility Settings")
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
