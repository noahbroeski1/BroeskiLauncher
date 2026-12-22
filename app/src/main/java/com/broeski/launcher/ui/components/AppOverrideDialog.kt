package com.broeski.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.ChallengeDifficulty
import com.broeski.launcher.data.model.ChallengeType
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppOverrideDialog(
    app: AppInfo,
    initialCustomLabel: String?,
    initialHidden: Boolean,
    initialPinnedFavorite: Boolean,
    initialPolicy: AppPolicy? = null,
    onDismiss: () -> Unit,
    onSave: (customLabel: String?, isHidden: Boolean, isPinnedFavorite: Boolean) -> Unit,
    onSavePolicy: ((AppPolicy) -> Unit)? = null,
    onResetPolicyCooldown: ((String) -> Unit)? = null,
) {
    var customLabel by remember(app.appKey, initialCustomLabel) {
        mutableStateOf(initialCustomLabel.orEmpty())
    }
    var isHidden by remember(app.appKey, initialHidden) {
        mutableStateOf(initialHidden)
    }
    var isPinnedFavorite by remember(app.appKey, initialPinnedFavorite) {
        mutableStateOf(initialPinnedFavorite)
    }

    val existingPolicy = initialPolicy ?: AppPolicy(packageName = app.policyKey)
    var isRestricted by remember(app.policyKey, initialPolicy) {
        mutableStateOf(existingPolicy.isRestricted)
    }
    var challengeType by remember(app.policyKey, initialPolicy) {
        mutableStateOf(existingPolicy.challengeType)
    }
    var difficulty by remember(app.policyKey, initialPolicy) {
        mutableStateOf(existingPolicy.difficulty)
    }
    var delaySeconds by remember(app.policyKey, initialPolicy) {
        mutableIntStateOf(
            existingPolicy.delaySeconds.coerceIn(
                AppPolicy.MIN_DELAY_SECONDS,
                AppPolicy.MAX_DELAY_SECONDS,
            ),
        )
    }
    var cooldownMinutes by remember(app.policyKey, initialPolicy) {
        mutableIntStateOf(
            existingPolicy.cooldownMinutes.coerceIn(0, AppPolicy.MAX_COOLDOWN_MINUTES),
        )
    }
    var dailyLimitMinutes by remember(app.policyKey, initialPolicy) {
        mutableIntStateOf(
            existingPolicy.dailyLimitMinutes.coerceIn(0, AppPolicy.MAX_DAILY_LIMIT_MINUTES),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(text = app.originalLabel)
                Text(
                    text = if (app.isPinnedShortcut) {
                        "Web Shortcut • ${app.packageName}"
                    } else {
                        app.packageName
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("Custom display label") },
                    placeholder = { Text(app.originalLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Pin as favorite",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(
                        checked = isPinnedFavorite,
                        onCheckedChange = { checked ->
                            isPinnedFavorite = checked
                            if (checked) isHidden = false
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Hide from launcher",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(
                        checked = isHidden,
                        onCheckedChange = { checked ->
                            isHidden = checked
                            if (checked) isPinnedFavorite = false
                        },
                    )
                }

                if (onSavePolicy != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Anti-Doom-Scrolling Policy",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    AppPolicyConfigSection(
                        isRestricted = isRestricted,
                        onIsRestrictedChange = { checked ->
                            isRestricted = checked
                            if (checked && challengeType == ChallengeType.NONE) {
                                challengeType = ChallengeType.DELAY_BREATHE
                            }
                        },
                        challengeType = challengeType,
                        onChallengeTypeChange = { challengeType = it },
                        difficulty = difficulty,
                        onDifficultyChange = { difficulty = it },
                        delaySeconds = delaySeconds,
                        onDelaySecondsChange = { delaySeconds = it },
                        cooldownMinutes = cooldownMinutes,
                        onCooldownMinutesChange = { cooldownMinutes = it },
                        dailyLimitMinutes = dailyLimitMinutes,
                        onDailyLimitMinutesChange = { dailyLimitMinutes = it },
                        remainingCooldownMillis = existingPolicy.remainingCooldownMillis(),
                        onResetCooldown = if (onResetPolicyCooldown != null) {
                            {
                                onResetPolicyCooldown(app.policyKey)
                                onDismiss()
                            }
                        } else {
                            null
                        },
                    )
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        onSave(null, false, false)
                        onSavePolicy?.invoke(
                            AppPolicy(
                                packageName = app.policyKey,
                                isRestricted = false,
                                challengeType = ChallengeType.NONE,
                            ),
                        )
                        onDismiss()
                    },
                ) {
                    Text("Reset")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val normalizedLabel = customLabel.trim().takeIf { it.isNotEmpty() }
                    onSave(normalizedLabel, isHidden, isPinnedFavorite)
                    if (onSavePolicy != null) {
                        val effectiveChallenge = if (isRestricted) {
                            challengeType.takeIf { it != ChallengeType.NONE }
                                ?: ChallengeType.DELAY_BREATHE
                        } else {
                            ChallengeType.NONE
                        }
                        val preserveTimestamp = existingPolicy.isRestricted &&
                            isRestricted &&
                            existingPolicy.challengeType == effectiveChallenge
                        onSavePolicy(
                            AppPolicy(
                                packageName = app.policyKey,
                                isRestricted = isRestricted,
                                challengeType = effectiveChallenge,
                                difficulty = difficulty,
                                delaySeconds = delaySeconds,
                                dailyLimitMinutes = dailyLimitMinutes,
                                cooldownMinutes = cooldownMinutes,
                                lastPassedTimestamp = if (preserveTimestamp) {
                                    existingPolicy.lastPassedTimestamp
                                } else {
                                    0L
                                },
                            ),
                        )
                    }
                    onDismiss()
                },
            ) {
                Text("Save")
            }
        },
    )
}

@Composable
fun AppPolicyConfigDialog(
    app: AppInfo,
    initialPolicy: AppPolicy?,
    onDismiss: () -> Unit,
    onSavePolicy: (AppPolicy) -> Unit,
    onResetPolicyCooldown: ((String) -> Unit)? = null,
) {
    val existingPolicy = initialPolicy ?: AppPolicy(packageName = app.policyKey)
    var isRestricted by remember(app.policyKey, initialPolicy) {
        mutableStateOf(existingPolicy.isRestricted)
    }
    var challengeType by remember(app.policyKey, initialPolicy) {
        mutableStateOf(existingPolicy.challengeType)
    }
    var difficulty by remember(app.policyKey, initialPolicy) {
        mutableStateOf(existingPolicy.difficulty)
    }
    var delaySeconds by remember(app.policyKey, initialPolicy) {
        mutableIntStateOf(
            existingPolicy.delaySeconds.coerceIn(
                AppPolicy.MIN_DELAY_SECONDS,
                AppPolicy.MAX_DELAY_SECONDS,
            ),
        )
    }
    var cooldownMinutes by remember(app.policyKey, initialPolicy) {
        mutableIntStateOf(
            existingPolicy.cooldownMinutes.coerceIn(0, AppPolicy.MAX_COOLDOWN_MINUTES),
        )
    }
    var dailyLimitMinutes by remember(app.policyKey, initialPolicy) {
        mutableIntStateOf(
            existingPolicy.dailyLimitMinutes.coerceIn(0, AppPolicy.MAX_DAILY_LIMIT_MINUTES),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(text = "Challenge Gate • ${app.label}")
                Text(
                    text = if (app.isPinnedShortcut) {
                        "Web Shortcut • ${app.packageName}"
                    } else {
                        app.packageName
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppPolicyConfigSection(
                    isRestricted = isRestricted,
                    onIsRestrictedChange = { checked ->
                        isRestricted = checked
                        if (checked && challengeType == ChallengeType.NONE) {
                            challengeType = ChallengeType.DELAY_BREATHE
                        }
                    },
                    challengeType = challengeType,
                    onChallengeTypeChange = { challengeType = it },
                    difficulty = difficulty,
                    onDifficultyChange = { difficulty = it },
                    delaySeconds = delaySeconds,
                    onDelaySecondsChange = { delaySeconds = it },
                    cooldownMinutes = cooldownMinutes,
                    onCooldownMinutesChange = { cooldownMinutes = it },
                    dailyLimitMinutes = dailyLimitMinutes,
                    onDailyLimitMinutesChange = { dailyLimitMinutes = it },
                    remainingCooldownMillis = existingPolicy.remainingCooldownMillis(),
                    onResetCooldown = if (onResetPolicyCooldown != null) {
                        {
                            onResetPolicyCooldown(app.policyKey)
                            onDismiss()
                        }
                    } else {
                        null
                    },
                )
            }
        },
        dismissButton = {
            Row {
                if (existingPolicy.isRestricted) {
                    TextButton(
                        onClick = {
                            onSavePolicy(
                                AppPolicy(
                                    packageName = app.policyKey,
                                    isRestricted = false,
                                    challengeType = ChallengeType.NONE,
                                ),
                            )
                            onDismiss()
                        },
                    ) {
                        Text("Disable")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val effectiveChallenge = if (isRestricted) {
                        challengeType.takeIf { it != ChallengeType.NONE }
                            ?: ChallengeType.DELAY_BREATHE
                    } else {
                        ChallengeType.NONE
                    }
                    val preserveTimestamp = existingPolicy.isRestricted &&
                        isRestricted &&
                        existingPolicy.challengeType == effectiveChallenge
                    onSavePolicy(
                        AppPolicy(
                            packageName = app.policyKey,
                            isRestricted = isRestricted,
                            challengeType = effectiveChallenge,
                            difficulty = difficulty,
                            delaySeconds = delaySeconds,
                            dailyLimitMinutes = dailyLimitMinutes,
                            cooldownMinutes = cooldownMinutes,
                            lastPassedTimestamp = if (preserveTimestamp) {
                                existingPolicy.lastPassedTimestamp
                            } else {
                                0L
                            },
                        ),
                    )
                    onDismiss()
                },
            ) {
                Text("Save")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppPolicyConfigSection(
    isRestricted: Boolean,
    onIsRestrictedChange: (Boolean) -> Unit,
    challengeType: ChallengeType,
    onChallengeTypeChange: (ChallengeType) -> Unit,
    difficulty: ChallengeDifficulty,
    onDifficultyChange: (ChallengeDifficulty) -> Unit,
    delaySeconds: Int,
    onDelaySecondsChange: (Int) -> Unit,
    cooldownMinutes: Int,
    onCooldownMinutesChange: (Int) -> Unit,
    dailyLimitMinutes: Int,
    onDailyLimitMinutesChange: (Int) -> Unit,
    remainingCooldownMillis: Long,
    onResetCooldown: (() -> Unit)?,
) {
    val selectableChallenges = remember {
        ChallengeType.entries.filter { it != ChallengeType.NONE }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Require Challenge Gate",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "Pause before opening when cooldown expires.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = isRestricted,
            onCheckedChange = onIsRestrictedChange,
        )
    }

    if (isRestricted) {
        Text(
            text = "Challenge type",
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            selectableChallenges.forEach { type ->
                FilterChip(
                    selected = challengeType == type,
                    onClick = { onChallengeTypeChange(type) },
                    label = { Text(type.displayName) },
                )
            }
        }

        if (challengeType == ChallengeType.DELAY_BREATHE) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Breathing delay",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "${delaySeconds}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = delaySeconds.toFloat(),
                    onValueChange = { onDelaySecondsChange(it.roundToInt()) },
                    valueRange = AppPolicy.MIN_DELAY_SECONDS.toFloat()..
                        AppPolicy.MAX_DELAY_SECONDS.toFloat(),
                )
            }
        }

        if (challengeType == ChallengeType.MATH_QUIZ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Math difficulty",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ChallengeDifficulty.entries.forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { onDifficultyChange(level) },
                            label = { Text(level.displayName) },
                        )
                    }
                }
                Text(
                    text = difficulty.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Cooldown after passing",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = if (cooldownMinutes == 0) {
                        "Every launch"
                    } else {
                        "$cooldownMinutes min"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = cooldownMinutes.toFloat(),
                onValueChange = { onCooldownMinutesChange(it.roundToInt()) },
                valueRange = 0f..AppPolicy.MAX_COOLDOWN_MINUTES.toFloat(),
            )
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Daily limit target",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = if (dailyLimitMinutes == 0) {
                        "No limit"
                    } else {
                        "$dailyLimitMinutes min"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = dailyLimitMinutes.toFloat(),
                onValueChange = { onDailyLimitMinutesChange(it.roundToInt()) },
                valueRange = 0f..AppPolicy.MAX_DAILY_LIMIT_MINUTES.toFloat(),
            )
        }

        if (onResetCooldown != null && remainingCooldownMillis > 0L) {
            val remainingMinutes =
                ceil(remainingCooldownMillis / 60_000.0).toInt().coerceAtLeast(1)
            OutlinedButton(
                onClick = onResetCooldown,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Reset active cooldown (${remainingMinutes}m left)")
            }
        }
    }
}
