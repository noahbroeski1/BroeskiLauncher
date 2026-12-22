package com.broeski.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.broeski.launcher.data.model.AppIconOverrideMode
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.ChallengeType
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.ui.AppContextMenuState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppContextMenuDialog(
    menuState: AppContextMenuState,
    iconStyle: IconStyle,
    isCustomIconPackEnabled: Boolean = false,
    iconOverrideMode: AppIconOverrideMode = AppIconOverrideMode.AUTO,
    isPinnedFavorite: Boolean,
    isHidden: Boolean,
    activePolicy: AppPolicy?,
    widgetHubPageCount: Int = 1,
    currentPageLabel: String? = null,
    currentFolderName: String? = null,
    isInDock: Boolean = false,
    canMoveDockLeft: Boolean = false,
    canMoveDockRight: Boolean = false,
    onDismiss: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstallApp: () -> Unit,
    onRemovePinnedShortcut: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onToggleHide: () -> Unit,
    onSetChallenge: () -> Unit,
    onSelectIconOverrideMode: ((AppIconOverrideMode) -> Unit)? = null,
    onMoveToFolder: (() -> Unit)? = null,
    onToggleDock: (() -> Unit)? = null,
    onMoveDockLeft: (() -> Unit)? = null,
    onMoveDockRight: (() -> Unit)? = null,
    onAddToHomePage: (() -> Unit)? = null,
    onRemoveFromHomePage: (() -> Unit)? = null,
    onRemoveFromHomeFolder: (() -> Unit)? = null,
    onMoveHomePage: (() -> Unit)? = null,
    onStartMove: (() -> Unit)? = null,
) {
    val app = menuState.app
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val iconFilter = if (iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) monochromeFilter else null

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF51A1C24),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            contentScale = ContentScale.Fit,
                            colorFilter = iconFilter,
                            modifier = Modifier
                                .size(40.dp)
                                .then(
                                    if (isCustomIconPackEnabled) {
                                        Modifier
                                    } else {
                                        Modifier.clip(RoundedCornerShape(10.dp))
                                    },
                                ),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = app.firstLetter.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle = if (app.isPinnedShortcut) {
                            "Web Shortcut • ${app.packageName}"
                        } else {
                            app.packageName
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (activePolicy?.isActivePolicy == true) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Protected by Challenge Gate",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                // 1. Native app shortcuts at the top
                if (menuState.isLoadingShortcuts) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Loading shortcuts…",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                } else if (menuState.shortcuts.isNotEmpty()) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(
                            text = "Shortcuts",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        menuState.shortcuts.forEach { shortcut ->
                            ShortcutMenuRow(
                                shortcut = shortcut,
                                colorFilter = iconFilter,
                                onClick = { onLaunchShortcut(shortcut) },
                            )
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                }

                // 2. Prominent Move action for items placed on a Home grid
                if (menuState.homeGridItemId != null && onStartMove != null) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        ContextMenuActionRow(
                            icon = MoveGridIcon,
                            label = "Move",
                            subtitle = "Drag freely or tap any open cell",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onStartMove,
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                }

                // 3. Standard system actions
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    ContextMenuActionRow(
                        icon = Icons.Rounded.Info,
                        label = "App Info",
                        onClick = onOpenAppInfo,
                    )
                    if (app.isPinnedShortcut) {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.Delete,
                            label = "Remove Shortcut",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = onRemovePinnedShortcut,
                        )
                    } else {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.Delete,
                            label = "Uninstall",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = onUninstallApp,
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                // 3. Custom launcher controls
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    if (menuState.homeFolderId != null && onRemoveFromHomeFolder != null) {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.Close,
                            label = "Remove from Folder",
                            subtitle = menuState.homeFolderName?.let { "Remove from $it" },
                            tint = MaterialTheme.colorScheme.error,
                            onClick = onRemoveFromHomeFolder,
                        )
                    }
                    if (menuState.homeGridItemId == null && onAddToHomePage != null) {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.Home,
                            label = "Add to Home Page",
                            onClick = onAddToHomePage,
                        )
                    } else if (menuState.homeGridItemId != null) {
                        if (widgetHubPageCount > 1 && onMoveHomePage != null) {
                            ContextMenuActionRow(
                                icon = Icons.Rounded.Home,
                                label = "Move to Page",
                                subtitle = currentPageLabel?.let { "Currently on $it" },
                                onClick = onMoveHomePage,
                            )
                        }
                        if (onRemoveFromHomePage != null) {
                            ContextMenuActionRow(
                                icon = Icons.Rounded.Delete,
                                label = "Remove from Home Page",
                                tint = MaterialTheme.colorScheme.error,
                                onClick = onRemoveFromHomePage,
                            )
                        }
                    }
                    ContextMenuActionRow(
                        icon = Icons.Rounded.Star,
                        label = if (isPinnedFavorite) "Unpin from favorites" else "Pin to favorites",
                        tint = if (isPinnedFavorite) MaterialTheme.colorScheme.primary else Color.White,
                        onClick = onTogglePin,
                    )
                    if (onMoveToFolder != null) {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.List,
                            label = "Move to Folder",
                            subtitle = currentFolderName?.let { "In: $it" },
                            tint = if (currentFolderName != null) MaterialTheme.colorScheme.primary else Color.White,
                            onClick = onMoveToFolder,
                        )
                    }
                    if (onToggleDock != null) {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.Home,
                            label = if (isInDock) "Remove from Dock" else "Add to Dock",
                            tint = if (isInDock) MaterialTheme.colorScheme.primary else Color.White,
                            onClick = onToggleDock,
                        )
                    }
                    if (isInDock && canMoveDockLeft && onMoveDockLeft != null) {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.KeyboardArrowLeft,
                            label = "Move Left in Dock",
                            onClick = onMoveDockLeft,
                        )
                    }
                    if (isInDock && canMoveDockRight && onMoveDockRight != null) {
                        ContextMenuActionRow(
                            icon = Icons.Rounded.KeyboardArrowRight,
                            label = "Move Right in Dock",
                            onClick = onMoveDockRight,
                        )
                    }
                    ContextMenuActionRow(
                        icon = Icons.Rounded.Edit,
                        label = "Rename",
                        onClick = onRename,
                    )
                    ContextMenuActionRow(
                        icon = Icons.Rounded.Close,
                        label = if (isHidden) "Unhide" else "Hide",
                        onClick = onToggleHide,
                    )
                    val challengeSubtitle = activePolicy
                        ?.takeIf { it.isActivePolicy }
                        ?.let { policy ->
                            val label = if (policy.challengeType == ChallengeType.MATH_QUIZ) {
                                "${policy.challengeType.displayName} (${policy.difficulty.displayName})"
                            } else {
                                policy.challengeType.displayName
                            }
                            if (policy.cooldownMinutes == 0) {
                                "$label • Every launch"
                            } else {
                                "$label • ${policy.cooldownMinutes}m cooldown"
                            }
                        }
                    ContextMenuActionRow(
                        icon = Icons.Rounded.Lock,
                        label = "Set Challenge",
                        subtitle = challengeSubtitle,
                        tint = if (activePolicy?.isActivePolicy == true) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White
                        },
                        onClick = onSetChallenge,
                    )
                    if (isCustomIconPackEnabled &&
                        !app.isPinnedShortcut &&
                        onSelectIconOverrideMode != null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Icon: ${iconOverrideMode.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (iconOverrideMode != AppIconOverrideMode.AUTO) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.78f)
                                },
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AppIconOverrideMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = iconOverrideMode == mode,
                                        onClick = { onSelectIconOverrideMode(mode) },
                                        label = {
                                            Text(
                                                text = mode.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutMenuRow(
    shortcut: AppShortcutItem,
    colorFilter: ColorFilter?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (shortcut.icon != null) {
            Image(
                bitmap = shortcut.icon,
                contentDescription = shortcut.label,
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = shortcut.label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ContextMenuActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = 0.9f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun RenameAppDialog(
    app: AppInfo,
    initialCustomLabel: String?,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    var text by remember(app.appKey, initialCustomLabel) {
        mutableStateOf(initialCustomLabel.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(text = "Rename ${app.originalLabel}")
                Text(
                    text = if (app.isPinnedShortcut) "Web Shortcut" else app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Custom display label") },
                placeholder = { Text(app.originalLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = {
            Row {
                if (!initialCustomLabel.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            onSave(null)
                            onDismiss()
                        },
                    ) {
                        Text("Reset")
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
                    val normalized = text.trim().takeIf { it.isNotEmpty() }
                    onSave(normalized)
                    onDismiss()
                },
            ) {
                Text("Save")
            }
        },
    )
}

@Composable
fun SelectHomePageDialog(
    title: String,
    pages: List<LauncherPage>,
    currentPageId: String? = null,
    homePageId: String? = null,
    onSelectPage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF51A1C24),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    pages.forEachIndexed { index, page ->
                        val isCurrent = currentPageId == page.pageId
                        val isHome = homePageId != null && page.pageId == homePageId
                        ContextMenuActionRow(
                            icon = if (isHome) Icons.Rounded.Home else DogEaredPageIcon,
                            label = page.formattedSequentialLabel(index),
                            subtitle = if (isCurrent) "Current page" else null,
                            tint = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White,
                            onClick = { onSelectPage(page.pageId) },
                        )
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}
