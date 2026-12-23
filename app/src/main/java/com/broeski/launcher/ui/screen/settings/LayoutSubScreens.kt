package com.broeski.launcher.ui.screen.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.DrawerSortMode
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HeaderWidgetFont
import com.broeski.launcher.data.model.HeaderWidgetStyle
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherPageType
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.components.DogEaredPageIcon
import com.broeski.launcher.ui.components.HomeHeaderWidget

@Composable
fun PageManagerSubScreen(
    uiState: LauncherUiState,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onSetHomePage: (String) -> Unit,
    onAddPage: () -> Unit,
    onDeletePage: (String) -> Unit,
    onMovePage: (pageId: String, moveEarlier: Boolean) -> Unit,
    onRenamePage: (pageId: String, newTitle: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editingTheme = uiState.editingTheme
    val pages = editingTheme.pages
    val homePageId = editingTheme.homePageId
    val homePage = pages.firstOrNull { it.pageId == homePageId } ?: pages.firstOrNull()
    val homePageLabel = homePage?.let { editingTheme.displayTitleFor(it) } ?: "Page 1"
    val regularPageCount = pages.count { it.pageType == LauncherPageType.WIDGET_HUB }
    var renamingPage by remember { mutableStateOf<LauncherPage?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.themeConfig.independentCoverAndInnerLayouts) {
            item(key = "layout_target_bar") {
                EditingLayoutTargetBar(
                    editingLayoutTarget = uiState.editingLayoutTarget,
                    isExpandedLayout = uiState.isExpandedLayout,
                    onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                )
            }
        }

        item(key = "section_home_pages") {
            SettingsSectionCard(title = "Pages & Home Screen") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Total Pages: ${pages.size} / ${LauncherTheme.MAX_PAGES}",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "Home: $homePageLabel • $regularPageCount ${if (regularPageCount == 1) "Page" else "Pages"} + 1 App List",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap a page to rename it, use the arrows to reorder, or tap the star to set your Home page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Spacer(modifier = Modifier.height(10.dp))

                pages.forEachIndexed { index, page ->
                    val isHomePage = page.pageId == homePageId
                    val isAppList = page.pageType == LauncherPageType.APP_LIST
                    val displayTitle = editingTheme.displayTitleFor(page)
                    val regularNumber = editingTheme.regularPageNumberFor(page.pageId)
                    val canMoveUp = index > 0
                    val canMoveDown = index < pages.lastIndex
                    val canDelete = editingTheme.canDeletePage(page.pageId)
                    val subtitleText = buildString {
                        when {
                            isAppList -> append("Position ${index + 1} • App List")
                            page.isCustomTitle && displayTitle != "Page $regularNumber" -> {
                                append("Page $regularNumber • Position ${index + 1}")
                            }
                            else -> append("Position ${index + 1}")
                        }
                        if (isHomePage) {
                            append(" • Home")
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isHomePage) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            Color.White.copy(alpha = 0.05f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isHomePage) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                            } else {
                                Color.White.copy(alpha = 0.10f)
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("page_row_${page.pageId}")
                            .clickable { renamingPage = page },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val iconContainerColor = when {
                                isHomePage -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                isAppList -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                else -> Color.White.copy(alpha = 0.08f)
                            }
                            val iconTint = when {
                                isHomePage -> MaterialTheme.colorScheme.primary
                                isAppList -> MaterialTheme.colorScheme.secondary
                                else -> Color.White.copy(alpha = 0.82f)
                            }
                            val iconVector = when {
                                isHomePage -> Icons.Rounded.Home
                                isAppList -> Icons.Rounded.List
                                else -> DogEaredPageIcon
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(iconContainerColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isHomePage) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.58f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onSetHomePage(page.pageId) },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("page_set_home_${page.pageId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = if (isHomePage) {
                                        "Current Home page"
                                    } else {
                                        "Set as Home"
                                    },
                                    tint = if (isHomePage) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.40f)
                                    },
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(
                                onClick = { onMovePage(page.pageId, true) },
                                enabled = canMoveUp,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("page_move_up_${page.pageId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Move page up",
                                    tint = if (canMoveUp) Color.White else Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onMovePage(page.pageId, false) },
                                enabled = canMoveDown,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("page_move_down_${page.pageId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Move page down",
                                    tint = if (canMoveDown) Color.White else Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDeletePage(page.pageId) },
                                enabled = canDelete,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("page_delete_${page.pageId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete page",
                                    tint = if (canDelete) {
                                        Color.White.copy(alpha = 0.78f)
                                    } else {
                                        Color.White.copy(alpha = 0.20f)
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onAddPage,
                    enabled = pages.size < LauncherTheme.MAX_PAGES,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Page")
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    renamingPage?.let { page ->
        val defaultLabel = if (page.pageType == LauncherPageType.APP_LIST) {
            "App List"
        } else {
            "Page ${editingTheme.regularPageNumberFor(page.pageId)}"
        }
        var draftTitle by remember(page.pageId) {
            mutableStateOf(if (page.isCustomTitle) page.title else "")
        }
        AlertDialog(
            onDismissRequest = { renamingPage = null },
            title = { Text("Rename $defaultLabel") },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    singleLine = true,
                    placeholder = { Text(defaultLabel) },
                    label = { Text("Page title") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenamePage(page.pageId, draftTitle.trim().takeIf { it.isNotEmpty() })
                        renamingPage = null
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (page.isCustomTitle) {
                        TextButton(
                            onClick = {
                                onRenamePage(page.pageId, null)
                                renamingPage = null
                            },
                        ) {
                            Text("Use Default")
                        }
                    }
                    TextButton(onClick = { renamingPage = null }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrawerSortFoldersSubScreen(
    uiState: LauncherUiState,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onSelectDrawerSortMode: (DrawerSortMode) -> Unit,
    onSelectAlphabetSliderPosition: (AlphabetSliderPosition) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenCustomOrderDialog: () -> Unit,
    onReorderDrawerFolders: (orderedFolderIds: List<String>) -> Unit,
    onEditFolder: (DrawerFolderUi) -> Unit,
    onDeleteDrawerFolder: (String) -> Unit,
    onOpenCreateFolderDialog: () -> Unit,
    onEditApp: (AppInfo) -> Unit,
    onOpenAllAppsRules: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val editingTheme = uiState.editingTheme
    val sortMode = editingTheme.drawerSortMode
    val customizedApps = uiState.rawApps.filter { app ->
        editingTheme.appOverrides[app.appKey]?.isDefault == false
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.themeConfig.independentCoverAndInnerLayouts) {
            item(key = "layout_target_bar") {
                EditingLayoutTargetBar(
                    editingLayoutTarget = uiState.editingLayoutTarget,
                    isExpandedLayout = uiState.isExpandedLayout,
                    onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                )
            }
        }

        item(key = "section_drawer_sort_folders") {
            SettingsSectionCard(title = "App Drawer & Folders") {
                Text(
                    text = "Sort order",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DrawerSortMode.entries.forEach { mode ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { onSelectDrawerSortMode(mode) },
                            label = { Text(mode.displayName) },
                        )
                    }
                }

                if ((sortMode == DrawerSortMode.RECENTLY_USED || sortMode == DrawerSortMode.MOST_USED) &&
                    !uiState.isUsageAccessGranted
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Usage Access permission is required for ${sortMode.displayName}. Falling back to alphabetical order.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onOpenUsageAccessSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Enable Usage Access")
                    }
                }

                if (sortMode == DrawerSortMode.CUSTOM_ORDER) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenCustomOrderDialog,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reorder Apps")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Slider Position",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Compact thumb-zone slider for one-handed reach, or full height.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AlphabetSliderPosition.entries.forEach { position ->
                        FilterChip(
                            selected = editingTheme.alphabetSliderPosition == position,
                            onClick = { onSelectAlphabetSliderPosition(position) },
                            label = { Text(position.displayName) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Folders (${uiState.drawerFolders.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Folders appear at the top of the App Drawer. Long-press any app to move it into a folder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Spacer(modifier = Modifier.height(8.dp))

                uiState.drawerFolders.forEachIndexed { idx, folder ->
                    val folderIds = uiState.drawerFolders.map { it.folderId }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = folder.iconOverride?.takeIf { it.isNotBlank() } ?: "📁",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(end = 10.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${folder.apps.size} ${if (folder.apps.size == 1) "app" else "apps"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.58f),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val next = folderIds.toMutableList()
                                        val moved = next.removeAt(idx)
                                        next.add(idx - 1, moved)
                                        onReorderDrawerFolders(next)
                                    }
                                },
                                enabled = idx > 0,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Move folder up",
                                    tint = if (idx > 0) Color.White else Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (idx < uiState.drawerFolders.lastIndex) {
                                        val next = folderIds.toMutableList()
                                        val moved = next.removeAt(idx)
                                        next.add(idx + 1, moved)
                                        onReorderDrawerFolders(next)
                                    }
                                },
                                enabled = idx < uiState.drawerFolders.lastIndex,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Move folder down",
                                    tint = if (idx < uiState.drawerFolders.lastIndex) {
                                        Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.25f)
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onEditFolder(folder) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit folder",
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDeleteDrawerFolder(folder.folderId) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete folder",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.88f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenCreateFolderDialog,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("New Folder")
                }
            }
        }

        item(key = "section_overrides_summary") {
            SettingsSectionCard(title = "Customized Apps (${customizedApps.size})") {
                if (customizedApps.isEmpty()) {
                    Text(
                        text = "No apps have custom names, hidden flags, or pinned favorites yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                } else {
                    customizedApps.forEach { app ->
                        val override = editingTheme.appOverrides[app.appKey]
                        val label = override?.customLabel?.trim()?.takeIf { it.isNotEmpty() }
                            ?: app.originalLabel
                        val badges = buildList {
                            if (override?.isPinnedFavorite == true) add("Pinned")
                            if (override?.isHidden == true) add("Hidden")
                            if (!override?.customLabel.isNullOrBlank()) add("Renamed")
                        }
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
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = badges.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit override",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenAllAppsRules,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Browse All Apps & Overrides")
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private enum class HeaderTapTarget {
    DATE,
    CLOCK,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeaderWidgetSubScreen(
    uiState: LauncherUiState,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onUpdateHeaderWidgetConfig: ((HeaderWidgetConfig) -> HeaderWidgetConfig) -> Unit,
    onLaunchHeaderFontPicker: () -> Unit,
    onSetCalendarPackageOverride: (String?) -> Unit,
    onSetClockPackageOverride: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editingTheme = uiState.editingTheme
    val headerConfig = editingTheme.headerWidget
    val installedApps = remember(uiState.rawApps) {
        uiState.rawApps
            .filterNot { it.isPinnedShortcut }
            .distinctBy { it.packageName }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }
    var pickingTarget by remember { mutableStateOf<HeaderTapTarget?>(null) }

    val calendarPackage = uiState.themeConfig.calendarPackageOverride
    val calendarApp = remember(installedApps, calendarPackage) {
        calendarPackage?.let { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
    }
    val clockPackage = uiState.themeConfig.clockPackageOverride
    val clockApp = remember(installedApps, clockPackage) {
        clockPackage?.let { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.themeConfig.independentCoverAndInnerLayouts) {
            item(key = "header_layout_target_bar") {
                EditingLayoutTargetBar(
                    editingLayoutTarget = uiState.editingLayoutTarget,
                    isExpandedLayout = uiState.isExpandedLayout,
                    onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                )
            }
        }

        item(key = "section_header_preview") {
            SettingsSectionCard(title = "Live Preview") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(Color(0xFF1D2234), Color(0xFF2B2244), Color(0xFF151822)),
                            ),
                        )
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                ) {
                    if (headerConfig.isEnabled) {
                        HomeHeaderWidget(
                            config = headerConfig,
                            fontFamily = uiState.editingHeaderFontFamily,
                            interactive = false,
                        )
                    } else {
                        Text(
                            text = "Built-in header widget is hidden.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.62f),
                        )
                    }
                }
            }
        }

        item(key = "section_header_controls") {
            SettingsSectionCard(title = "Header Widget Options") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Show Built-In Header Widget",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Turn off for a blank Home canvas or a third-party clock widget.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f),
                        )
                    }
                    Switch(
                        checked = headerConfig.isEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateHeaderWidgetConfig { it.copy(isEnabled = enabled) }
                        },
                    )
                }

                if (headerConfig.isEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Show Live Battery",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                            Text(
                                text = "Displays live percentage and charging indicator.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.68f),
                            )
                        }
                        Switch(
                            checked = headerConfig.showBattery,
                            onCheckedChange = { show ->
                                onUpdateHeaderWidgetConfig { it.copy(showBattery = show) }
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Design Preset",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HeaderWidgetStyle.entries.forEach { preset ->
                            FilterChip(
                                selected = headerConfig.style == preset,
                                onClick = {
                                    onUpdateHeaderWidgetConfig { current ->
                                        if (preset == HeaderWidgetStyle.EDITORIAL_SERIF) {
                                            current.copy(
                                                style = preset,
                                                font = HeaderWidgetFont.SERIF,
                                            )
                                        } else {
                                            current.copy(style = preset)
                                        }
                                    }
                                },
                                label = { Text(preset.displayName) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Font Family",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HeaderWidgetFont.entries.forEach { fontOption ->
                            val label = if (fontOption == HeaderWidgetFont.CUSTOM &&
                                !headerConfig.customFontDisplayName.isNullOrBlank()
                            ) {
                                headerConfig.customFontDisplayName
                            } else {
                                fontOption.displayName
                            }
                            FilterChip(
                                selected = headerConfig.font == fontOption,
                                onClick = {
                                    if (fontOption == HeaderWidgetFont.CUSTOM &&
                                        headerConfig.customFontUri.isNullOrBlank()
                                    ) {
                                        onLaunchHeaderFontPicker()
                                    } else {
                                        onUpdateHeaderWidgetConfig { it.copy(font = fontOption) }
                                    }
                                },
                                label = { Text(label) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onLaunchHeaderFontPicker,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import .ttf / .otf Header Font")
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Alignment",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LauncherTextAlignment.entries.forEach { alignment ->
                            FilterChip(
                                selected = headerConfig.alignment == alignment,
                                onClick = {
                                    onUpdateHeaderWidgetConfig { it.copy(alignment = alignment) }
                                },
                                label = { Text(alignment.displayName) },
                            )
                        }
                    }
                }
            }
        }

        item(key = "section_date_clock_targets") {
            SettingsSectionCard(title = "Tap Actions") {
                Text(
                    text = "Choose which apps open when you tap the date, clock, or battery on the Home header.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Spacer(modifier = Modifier.height(12.dp))

                HeaderTapTargetRow(
                    title = "Date tap app",
                    selectedPackage = calendarPackage,
                    matchedApp = calendarApp,
                    onClick = { pickingTarget = HeaderTapTarget.DATE },
                    onClear = { onSetCalendarPackageOverride(null) },
                )

                Spacer(modifier = Modifier.height(8.dp))

                HeaderTapTargetRow(
                    title = "Clock tap app",
                    selectedPackage = clockPackage,
                    matchedApp = clockApp,
                    onClick = { pickingTarget = HeaderTapTarget.CLOCK },
                    onClear = { onSetClockPackageOverride(null) },
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.04f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = "Battery tap action",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "Opens System Battery Usage",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.62f),
                        )
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    pickingTarget?.let { target ->
        val isDate = target == HeaderTapTarget.DATE
        TargetAppPickerDialog(
            title = if (isDate) "Date tap app" else "Clock tap app",
            apps = installedApps,
            selectedPackage = if (isDate) calendarPackage else clockPackage,
            onSelectPackage = { pkg ->
                if (isDate) {
                    onSetCalendarPackageOverride(pkg)
                } else {
                    onSetClockPackageOverride(pkg)
                }
                pickingTarget = null
            },
            onDismiss = { pickingTarget = null },
        )
    }
}

@Composable
private fun HeaderTapTargetRow(
    title: String,
    selectedPackage: String?,
    matchedApp: AppInfo?,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    val subtitle = when {
        matchedApp != null -> matchedApp.label
        !selectedPackage.isNullOrBlank() -> selectedPackage
        else -> "System Default"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (matchedApp?.icon != null) {
                Image(
                    bitmap = matchedApp.icon,
                    contentDescription = matchedApp.label,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedPackage != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.White.copy(alpha = 0.65f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selectedPackage != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Reset to System Default",
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetAppPickerDialog(
    title: String,
    apps: List<AppInfo>,
    selectedPackage: String?,
    onSelectPackage: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search apps...") },
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item(key = "target_system_default") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPackage(null) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DateRange,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "System Default",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            if (selectedPackage == null) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    items(
                        items = filtered,
                        key = { "targetpick_${it.packageName}" },
                    ) { app ->
                        val isSelected = app.packageName == selectedPackage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPackage(app.packageName) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = app.firstLetter.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.55f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
