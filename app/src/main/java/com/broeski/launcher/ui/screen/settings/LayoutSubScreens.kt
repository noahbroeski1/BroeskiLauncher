package com.broeski.launcher.ui.screen.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.List
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.DrawerSortMode
import com.broeski.launcher.data.model.HomePageType
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.LauncherUiState

@Composable
fun PageManagerSubScreen(
    uiState: LauncherUiState,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onSetDefaultHomePage: (Int) -> Unit,
    onAddWidgetPage: () -> Unit,
    onRemoveWidgetPage: (String) -> Unit,
    onMoveWidgetPage: (pageId: String, moveEarlier: Boolean) -> Unit,
    onSetExtraWidgetPageCount: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editingTheme = uiState.editingTheme
    val homePages = editingTheme.homePages
    val extraCount = homePages.count { it.type == HomePageType.WIDGET_PAGE }
    val totalPages = homePages.size + 1
    val defaultHomeIndex = editingTheme.defaultHomePageIndex.coerceIn(
        0,
        (homePages.size - 1).coerceAtLeast(0),
    )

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
            SettingsSectionCard(title = "Home Pages") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Total Pages: $totalPages",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Home: Page ${defaultHomeIndex + 1} • 1 Hub + $extraCount Widget + 1 App List",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSetExtraWidgetPageCount(extraCount - 1) },
                            enabled = extraCount > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowLeft,
                                contentDescription = "Decrease page count",
                                tint = if (extraCount > 0) Color.White else Color.White.copy(alpha = 0.3f),
                            )
                        }
                        Text(
                            text = totalPages.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        IconButton(
                            onClick = { onSetExtraWidgetPageCount(extraCount + 1) },
                            enabled = homePages.size < LauncherTheme.MAX_HOME_PAGES,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowRight,
                                contentDescription = "Increase page count",
                                tint = if (homePages.size < LauncherTheme.MAX_HOME_PAGES) {
                                    Color.White
                                } else {
                                    Color.White.copy(alpha = 0.3f)
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap the Home icon on any page to choose which screen opens when you press Home.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Page 1: Main Hub
                val mainHub = homePages.firstOrNull { it.type == HomePageType.MAIN_HUB }
                val isMainHubHome = defaultHomeIndex == 0
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isMainHubHome) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        Color.White.copy(alpha = 0.03f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isMainHubHome) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mainHub?.title ?: "Home Hub",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                            Text(
                                text = if (isMainHubHome) {
                                    "Page 1 • Main Hub • Home Page"
                                } else {
                                    "Page 1 • Main Hub"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMainHubHome) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.55f)
                                },
                            )
                        }
                        IconButton(
                            onClick = { onSetDefaultHomePage(0) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = if (isMainHubHome) {
                                    "Current Home page"
                                } else {
                                    "Set as Home page"
                                },
                                tint = if (isMainHubHome) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.45f)
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Customizable widget pages
                val widgetPages = homePages.filter { it.type == HomePageType.WIDGET_PAGE }
                widgetPages.forEachIndexed { idx, page ->
                    val pageIndex = idx + 1
                    val pageNumber = pageIndex + 1
                    val isHomePage = defaultHomeIndex == pageIndex
                    val canMoveUp = idx > 0
                    val canMoveDown = idx < widgetPages.lastIndex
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
                            .padding(vertical = 3.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = page.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isHomePage) {
                                        "Page $pageNumber • Widget Canvas • Home Page"
                                    } else {
                                        "Page $pageNumber • Widget Canvas"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isHomePage) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.58f)
                                    },
                                )
                            }
                            IconButton(
                                onClick = { onSetDefaultHomePage(pageIndex) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Home,
                                    contentDescription = if (isHomePage) {
                                        "Current Home page"
                                    } else {
                                        "Set as Home page"
                                    },
                                    tint = if (isHomePage) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.45f)
                                    },
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(
                                onClick = { onMoveWidgetPage(page.id, true) },
                                enabled = canMoveUp,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Move page up",
                                    tint = if (canMoveUp) Color.White else Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onMoveWidgetPage(page.id, false) },
                                enabled = canMoveDown,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Move page down",
                                    tint = if (canMoveDown) Color.White else Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onRemoveWidgetPage(page.id) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Remove page",
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Locked Rightmost Page: App List
                LockedPageRow(
                    icon = Icons.Rounded.List,
                    title = "App List",
                    badge = "Rightmost • Drawer",
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onAddWidgetPage,
                    enabled = homePages.size < LauncherTheme.MAX_HOME_PAGES,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Widget Page")
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrawerSortFoldersSubScreen(
    uiState: LauncherUiState,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onSelectDrawerSortMode: (DrawerSortMode) -> Unit,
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
