package com.broeski.launcher.ui.screen.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.ChallengeType
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.PromoOffenderItem
import com.broeski.launcher.ui.components.PromoOffenderCard
import com.broeski.launcher.ui.components.ScreenTimeBadge

@Composable
fun AppRulesChallengesSubScreen(
    uiState: LauncherUiState,
    filteredApps: List<AppInfo>,
    appFilterQuery: String,
    onAppFilterQueryChange: (String) -> Unit,
    onEditApp: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editingTheme = uiState.editingTheme
    val activePolicies = uiState.appPolicies.values.filter { it.isActivePolicy }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "section_active_gates") {
            SettingsSectionCard(title = "Active Challenge Gates") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (activePolicies.isEmpty()) {
                            "No apps restricted yet"
                        } else {
                            "${activePolicies.size} app${if (activePolicies.size == 1) "" else "s"} guarded by Challenge Gate"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap any app below (or long-press an app on the launcher) to configure a breathing delay, math quiz, typing intention, or pattern memory gate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )

                if (activePolicies.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    activePolicies.forEach { policy ->
                        val matchingApp = uiState.rawApps.firstOrNull {
                            it.policyKey == policy.packageName
                        }
                        val usageBadge = matchingApp?.let { uiState.restrictedUsageBadgeFor(it) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = matchingApp != null) {
                                    if (matchingApp != null) {
                                        onEditApp(matchingApp)
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = matchingApp?.label ?: policy.packageName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val policyLabel = if (policy.challengeType == ChallengeType.MATH_QUIZ) {
                                        "${policy.challengeType.displayName} (${policy.difficulty.displayName})"
                                    } else {
                                        policy.challengeType.displayName
                                    }
                                    Text(
                                        text = "$policyLabel • ${policy.cooldownMinutes}m cooldown",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (usageBadge != null) {
                                    ScreenTimeBadge(
                                        label = usageBadge,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit policy",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "section_all_apps_filter") {
            SettingsSectionCard(title = "All Apps & Overrides") {
                Text(
                    text = "Tap an app to configure its challenge gate, custom name, hidden status, or favorite pin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = appFilterQuery,
                    onValueChange = onAppFilterQueryChange,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = if (appFilterQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onAppFilterQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear filter",
                                )
                            }
                        }
                    } else {
                        null
                    },
                    placeholder = { Text("Filter apps...") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        items(
            items = filteredApps,
            key = { "rule_app_${it.appKey}:${it.userHandle.hashCode()}" },
        ) { app ->
            val override = editingTheme.appOverrides[app.appKey]
            val policy = uiState.appPolicies[app.policyKey]
            val effectiveLabel = override?.customLabel?.trim()?.takeIf { it.isNotEmpty() }
                ?: app.originalLabel
            val badges = buildList {
                if (app.isPinnedShortcut) add("Web Shortcut")
                if (policy?.isActivePolicy == true) add("Gate: ${policy.challengeType.displayName}")
                if (override?.isPinnedFavorite == true) add("Pinned")
                if (override?.isHidden == true) add("Hidden")
                if (!override?.customLabel.isNullOrBlank()) add("Renamed")
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.06f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onEditApp(app) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = effectiveLabel,
                            modifier = Modifier
                                .size(36.dp)
                                .then(
                                    if (editingTheme.customIconPack.isEnabled) {
                                        Modifier
                                    } else {
                                        Modifier.clip(RoundedCornerShape(8.dp))
                                    },
                                ),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = app.firstLetter.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = effectiveLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (badges.isEmpty()) {
                                app.packageName
                            } else {
                                "${badges.joinToString(" • ")} • ${app.originalLabel}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (badges.isEmpty()) {
                                Color.White.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit app rule",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PromoDetectorSubScreen(
    uiState: LauncherUiState,
    onOpenNotificationListenerSettings: () -> Unit,
    onTurnOffPromoChannel: (PromoOffenderItem) -> Unit,
    onKeepPromoChannel: (PromoOffenderItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listenerActive = uiState.isNotificationListenerEnabled

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "section_promo_detector") {
            SettingsSectionCard(title = "On-Device Promo Detection (Option A)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Privacy-First Local Classifier",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Monitors notification categories and promotional keywords locally on-device. Messages, calls, alarms, and navigation are never flagged. When a channel sends 5+ promo alerts in 7 days with zero important ones, a prompt card appears on Page 0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                PermissionStatusPill(
                    label = "Notification Access",
                    enabled = listenerActive,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenNotificationListenerSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (listenerActive) {
                            "Manage Notification Access"
                        } else {
                            "Enable Notification Access"
                        },
                    )
                }
            }
        }

        item(key = "section_promo_flagged") {
            SettingsSectionCard(title = "Flagged Promo Channels (${uiState.promoOffenders.size})") {
                if (uiState.promoOffenders.isEmpty()) {
                    Text(
                        text = if (listenerActive) {
                            "No noisy promotional channels flagged right now. Keep using your device and we'll surface repeat offenders here and on Home."
                        } else {
                            "Enable Notification Access above to detect noisy promotional notification channels locally."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                } else {
                    PromoOffenderCard(
                        offenders = uiState.promoOffenders,
                        onTurnOff = onTurnOffPromoChannel,
                        onKeep = onKeepPromoChannel,
                    )
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun DailyUsageBadgesSubScreen(
    uiState: LauncherUiState,
    onToggleDailyUsageBadges: (Boolean) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onEditApp: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgesEnabled = uiState.editingTheme.showDailyUsageBadges
    val restrictedApps = uiState.rawApps.filter { app ->
        uiState.appPolicies[app.policyKey]?.isRestricted == true
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "section_usage_badges_toggle") {
            SettingsSectionCard(title = "Daily Usage Badges") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Show screen-time pills",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Display today's usage time next to restricted apps on the Home screen, Dock, and App List.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                    Switch(
                        checked = badgesEnabled,
                        onCheckedChange = onToggleDailyUsageBadges,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Badge preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    ScreenTimeBadge(label = "24m")
                }

                Spacer(modifier = Modifier.height(12.dp))
                PermissionStatusPill(
                    label = "Usage Access",
                    enabled = uiState.isUsageAccessGranted,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenUsageAccessSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (uiState.isUsageAccessGranted) {
                            "Manage Usage Access Settings"
                        } else {
                            "Open Usage Access Settings"
                        },
                    )
                }
            }
        }

        item(key = "section_usage_guarded_apps") {
            SettingsSectionCard(title = "Guarded Apps Today (${restrictedApps.size})") {
                if (restrictedApps.isEmpty()) {
                    Text(
                        text = "No restricted apps yet. Badges appear automatically for apps with a Challenge Gate or restriction enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                } else {
                    restrictedApps.forEach { app ->
                        val badge = uiState.restrictedUsageBadgeFor(app)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onEditApp(app) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (badge != null) {
                                    ScreenTimeBadge(label = badge)
                                } else {
                                    Text(
                                        text = when {
                                            !badgesEnabled -> "Hidden"
                                            !uiState.isUsageAccessGranted -> "No access"
                                            else -> "0m"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.55f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
