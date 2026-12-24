package com.broeski.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.DrawerSortMode
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.ui.LauncherUiState

private val MIN_ALPHA_SCROLLBAR_VIEWPORT_HEIGHT = 200.dp

private sealed interface DrawerItem {
    data class Folder(val folder: DrawerFolderUi) : DrawerItem
    data class Header(val letter: Char) : DrawerItem
    data class App(val app: AppInfo) : DrawerItem
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppListPage(
    uiState: LauncherUiState,
    activeTheme: LauncherTheme,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSubmitSearch: () -> Unit,
    onAlphabetScrub: (Char) -> Unit,
    onAlphabetScrubEnd: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier,
    searchFocusNonce: Int = 0,
    isSearchFocusAllowed: Boolean = true,
    onRequestSearchFocus: () -> Unit = {},
    applyBottomNavBarPadding: Boolean = false,
    onToggleFolderExpanded: (folderId: String, isExpanded: Boolean) -> Unit = { _, _ -> },
    onOpenFolderSheet: (DrawerFolderUi) -> Unit = {},
    onOpenCustomOrder: () -> Unit = {},
    onOpenUsageAccessSettings: () -> Unit = {},
    onAppDragStart: ((AppInfo, Offset) -> Unit)? = null,
    onAppDragMove: ((Offset) -> Unit)? = null,
    onAppDragEnd: (() -> Unit)? = null,
    onAppDragCancel: (() -> Unit)? = null,
    draggedApp: AppInfo? = null,
    hoveredDrawerFolderId: String? = null,
    hasAnyFolders: Boolean = false,
    isHoveringQuickFolderDrop: Boolean = false,
    showDragToHomeEdgeHint: Boolean = false,
    onDrawerFolderBoundsChanged: (folderId: String, bounds: Rect, coords: LayoutCoordinates) -> Unit = { _, _, _ -> },
    onDrawerFolderBoundsRemoved: (folderId: String) -> Unit = {},
    onQuickFolderDropBoundsChanged: (Rect) -> Unit = {},
) {
    val sortMode = activeTheme.drawerSortMode
    val showAlphaScrollbar = sortMode == DrawerSortMode.ALPHABETICAL &&
        uiState.availableLetters.isNotEmpty()
    val sliderPosition = activeTheme.alphabetSliderPosition
    val effectiveScrollbarSide = activeTheme.effectiveScrollbarSide
    val scrollbarOnLeft = effectiveScrollbarSide == ScrollbarSide.LEFT
    val isImeVisible = WindowInsets.isImeVisible
    val needsUsageHint = (sortMode == DrawerSortMode.RECENTLY_USED || sortMode == DrawerSortMode.MOST_USED) &&
        !uiState.isUsageAccessGranted

    Column(modifier = modifier.fillMaxSize()) {
        // Minimal top header kept outside LazyColumn so gear icon never overlaps wave scrollbar;
        // quick-drop pill replaces the center of this header during drags so it never covers inline folders.
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .swipeDownNotificationGesture(onTrigger = onSwipeDown)
                    .pointerInput(onOpenSettings) {
                        detectTapGestures(onLongPress = { onOpenSettings() })
                    }
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Apps",
                        style = MaterialTheme.typography.titleMedium.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.5f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 6f,
                            ),
                        ),
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.94f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    ) {
                        Text(
                            text = uiState.allApps.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    if (sortMode != DrawerSortMode.ALPHABETICAL) {
                        Spacer(modifier = Modifier.width(6.dp))
                        val sortChipLabel = when (sortMode) {
                            DrawerSortMode.RECENTLY_USED -> "Recent"
                            DrawerSortMode.MOST_USED -> "Most Used"
                            DrawerSortMode.CUSTOM_ORDER -> "Custom"
                            DrawerSortMode.ALPHABETICAL -> ""
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable {
                                when (sortMode) {
                                    DrawerSortMode.CUSTOM_ORDER -> onOpenCustomOrder()
                                    DrawerSortMode.RECENTLY_USED,
                                    DrawerSortMode.MOST_USED,
                                    -> if (!uiState.isUsageAccessGranted) onOpenUsageAccessSettings() else onOpenSettings()
                                    DrawerSortMode.ALPHABETICAL -> Unit
                                }
                            },
                        ) {
                            Text(
                                text = sortChipLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRequestSearchFocus,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search apps",
                            tint = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Launcher settings",
                            tint = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Floating "Move to Folder" drop target pill inside the header bar so inline folders remain unobstructed
            androidx.compose.animation.AnimatedVisibility(
                visible = draggedApp != null && hasAnyFolders,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut() + scaleOut(targetScale = 0.9f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 8.dp)
                    .zIndex(20f),
            ) {
                DisposableEffect(Unit) {
                    onDispose {
                        onQuickFolderDropBoundsChanged(Rect.Zero)
                    }
                }
                val pillContainerColor by animateColorAsState(
                    targetValue = if (isHoveringQuickFolderDrop) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                    } else {
                        Color(0xE61A1C24)
                    },
                    label = "quickFolderDropBg",
                )
                val pillBorderColor by animateColorAsState(
                    targetValue = if (isHoveringQuickFolderDrop) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
                    },
                    label = "quickFolderDropBorder",
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pillContainerColor,
                    border = BorderStroke(if (isHoveringQuickFolderDrop) 2.dp else 1.25.dp, pillBorderColor),
                    shadowElevation = 8.dp,
                    modifier = Modifier.onGloballyPositioned { coords ->
                        onQuickFolderDropBoundsChanged(coords.boundsInRoot())
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isHoveringQuickFolderDrop) "Release to pick folder" else "Move to Folder",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(onOpenSettings) {
                    detectTapGestures(onLongPress = { onOpenSettings() })
                },
        ) {
            val viewportHeight = maxHeight
            val showScrollbarInViewport = showAlphaScrollbar &&
                !isImeVisible &&
                viewportHeight >= MIN_ALPHA_SCROLLBAR_VIEWPORT_HEIGHT
            val listScrollbarPadding = if (!showScrollbarInViewport) {
                Modifier
            } else if (scrollbarOnLeft) {
                Modifier.padding(start = 38.dp)
            } else {
                Modifier.padding(end = 38.dp)
            }
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                uiState.isSearching -> {
                    SearchResultsList(
                        apps = uiState.filteredApps,
                        appPolicies = uiState.appPolicies,
                        resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                        query = uiState.searchQuery,
                        activeTheme = activeTheme,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                        onSwipeDown = onSwipeDown,
                        onAppDragStart = onAppDragStart,
                        onAppDragMove = onAppDragMove,
                        onAppDragEnd = onAppDragEnd,
                        onAppDragCancel = onAppDragCancel,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (needsUsageHint) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black.copy(alpha = 0.34f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clickable(onClick = onOpenUsageAccessSettings),
                            ) {
                                Text(
                                    text = "Usage access needed for ${sortMode.displayName.lowercase()} — showing A–Z. Tap to enable.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }

                        DrawerAppList(
                            folders = uiState.drawerFolders,
                            apps = uiState.ungroupedDrawerApps,
                            appFolderIdByKey = uiState.appFolderIdByKey,
                            sortMode = sortMode,
                            appPolicies = uiState.appPolicies,
                            resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                            activeLetter = uiState.activeAlphabetLetter,
                            activeTheme = activeTheme,
                            onToggleFolderExpanded = onToggleFolderExpanded,
                            onOpenFolderSheet = onOpenFolderSheet,
                            onLaunchApp = onLaunchApp,
                            onAppLongClick = onAppLongClick,
                            onOpenSettings = onOpenSettings,
                            onSwipeDown = onSwipeDown,
                            onAppDragStart = onAppDragStart,
                            onAppDragMove = onAppDragMove,
                            onAppDragEnd = onAppDragEnd,
                            onAppDragCancel = onAppDragCancel,
                            draggedApp = draggedApp,
                            hoveredDrawerFolderId = hoveredDrawerFolderId,
                            onDrawerFolderBoundsChanged = onDrawerFolderBoundsChanged,
                            onDrawerFolderBoundsRemoved = onDrawerFolderBoundsRemoved,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .then(listScrollbarPadding),
                        )
                    }
                }
            }

            if (showDragToHomeEdgeHint && draggedApp != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC161822),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .zIndex(15f),
                ) {
                    Text(
                        text = "Drag to edge to drop on Home or a Home folder",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            if (!uiState.isLoading && !uiState.isSearching && showScrollbarInViewport) {
                val safeMaxHeight = (viewportHeight - 36.dp).coerceAtLeast(0.dp)
                val safeMinHeight = minOf(280.dp, safeMaxHeight)
                val compactHeight = (viewportHeight * 0.56f).coerceIn(safeMinHeight, safeMaxHeight)
                val sliderAlignment = when (sliderPosition) {
                    AlphabetSliderPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                    AlphabetSliderPosition.CENTER_RIGHT -> Alignment.CenterEnd
                    AlphabetSliderPosition.BOTTOM_LEFT -> Alignment.BottomStart
                    AlphabetSliderPosition.CENTER_LEFT -> Alignment.CenterStart
                    AlphabetSliderPosition.FULL_HEIGHT -> if (scrollbarOnLeft) {
                        Alignment.CenterStart
                    } else {
                        Alignment.CenterEnd
                    }
                }
                val sliderModifier = when (sliderPosition) {
                    AlphabetSliderPosition.BOTTOM_RIGHT -> Modifier
                        .align(sliderAlignment)
                        .height(compactHeight)
                        .padding(bottom = 24.dp, end = 2.dp)

                    AlphabetSliderPosition.BOTTOM_LEFT -> Modifier
                        .align(sliderAlignment)
                        .height(compactHeight)
                        .padding(bottom = 24.dp, start = 2.dp)

                    AlphabetSliderPosition.CENTER_RIGHT -> Modifier
                        .align(sliderAlignment)
                        .height(compactHeight)
                        .padding(end = 2.dp)

                    AlphabetSliderPosition.CENTER_LEFT -> Modifier
                        .align(sliderAlignment)
                        .height(compactHeight)
                        .padding(start = 2.dp)

                    AlphabetSliderPosition.FULL_HEIGHT -> Modifier
                        .align(sliderAlignment)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp, horizontal = 2.dp)
                }

                AlphabetWaveScrollbar(
                    letters = uiState.availableLetters,
                    activeLetter = uiState.activeAlphabetLetter,
                    isScrubbing = uiState.isScrubbingAlphabet,
                    onLetterSelected = onAlphabetScrub,
                    onScrubEnd = onAlphabetScrubEnd,
                    side = effectiveScrollbarSide,
                    position = sliderPosition,
                    modifier = sliderModifier,
                )
            }
        }

        val searchBarPaddingModifier = if (applyBottomNavBarPadding) {
            Modifier
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        } else {
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        }

        BottomSearchBar(
            query = uiState.searchQuery,
            onQueryChange = onSearchQueryChange,
            onClear = onClearSearch,
            onSubmit = onSubmitSearch,
            focusRequestNonce = searchFocusNonce,
            isFocusAllowed = isSearchFocusAllowed,
            modifier = searchBarPaddingModifier,
        )
    }
}

@Composable
private fun DrawerAppList(
    folders: List<DrawerFolderUi>,
    apps: List<AppInfo>,
    appFolderIdByKey: Map<String, String>,
    sortMode: DrawerSortMode,
    appPolicies: Map<String, AppPolicy>,
    resolveUsageBadge: (AppInfo) -> String?,
    activeLetter: Char?,
    activeTheme: LauncherTheme,
    onToggleFolderExpanded: (folderId: String, isExpanded: Boolean) -> Unit,
    onOpenFolderSheet: (DrawerFolderUi) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier,
    onAppDragStart: ((AppInfo, Offset) -> Unit)? = null,
    onAppDragMove: ((Offset) -> Unit)? = null,
    onAppDragEnd: (() -> Unit)? = null,
    onAppDragCancel: (() -> Unit)? = null,
    draggedApp: AppInfo? = null,
    hoveredDrawerFolderId: String? = null,
    onDrawerFolderBoundsChanged: (folderId: String, bounds: Rect, coords: LayoutCoordinates) -> Unit = { _, _, _ -> },
    onDrawerFolderBoundsRemoved: (folderId: String) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val textAlign = activeTheme.textAlignment.toTextAlign()

    val (drawerItems, letterIndexMap) = remember(folders, apps, sortMode) {
        val items = mutableListOf<DrawerItem>()
        val indexMap = mutableMapOf<Char, Int>()
        for (folder in folders) {
            items.add(DrawerItem.Folder(folder))
        }
        if (sortMode == DrawerSortMode.ALPHABETICAL) {
            var lastLetter: Char? = null
            for (app in apps) {
                if (app.firstLetter != lastLetter) {
                    lastLetter = app.firstLetter
                    indexMap[app.firstLetter] = items.size
                    items.add(DrawerItem.Header(app.firstLetter))
                }
                items.add(DrawerItem.App(app))
            }
        } else {
            for (app in apps) {
                items.add(DrawerItem.App(app))
            }
        }
        items to indexMap
    }

    LaunchedEffect(activeLetter, letterIndexMap) {
        if (activeLetter != null) {
            val targetIndex = letterIndexMap[activeLetter]
            if (targetIndex != null) {
                listState.scrollToItem(targetIndex)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .nestedSwipeDownNotificationGesture(
                canScrollUp = { listState.canScrollBackward },
                onTrigger = onSwipeDown,
            )
            .pointerInput(onOpenSettings) {
                detectTapGestures(onLongPress = { onOpenSettings() })
            },
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(activeTheme.rowSpacingDp.dp),
    ) {
        items(
            items = drawerItems,
            key = { item ->
                when (item) {
                    is DrawerItem.Folder -> "folder_${item.folder.folderId}"
                    is DrawerItem.Header -> "header_${item.letter}"
                    is DrawerItem.App -> "app_${item.app.appKey}:${item.app.userHandle.hashCode()}"
                }
            },
        ) { item ->
            when (item) {
                is DrawerItem.Folder -> {
                    val folderId = item.folder.folderId
                    DisposableEffect(folderId) {
                        onDispose {
                            onDrawerFolderBoundsRemoved(folderId)
                        }
                    }
                    val isDropTargetActive = draggedApp != null &&
                        appFolderIdByKey[draggedApp.appKey] != folderId
                    val isDropHovered = isDropTargetActive && hoveredDrawerFolderId == folderId
                    DrawerFolderCard(
                        folder = item.folder,
                        activeTheme = activeTheme,
                        appPolicies = appPolicies,
                        resolveUsageBadge = resolveUsageBadge,
                        onToggleExpanded = {
                            onToggleFolderExpanded(folderId, !item.folder.isExpanded)
                        },
                        onOpenSheet = { onOpenFolderSheet(item.folder) },
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                        onAppDragStart = onAppDragStart,
                        onAppDragMove = onAppDragMove,
                        onAppDragEnd = onAppDragEnd,
                        onAppDragCancel = onAppDragCancel,
                        isDropTargetActive = isDropTargetActive,
                        isDropHovered = isDropHovered,
                        onBoundsInRootChanged = { bounds, coords ->
                            onDrawerFolderBoundsChanged(folderId, bounds, coords)
                        },
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }

                is DrawerItem.Header -> {
                    Text(
                        text = item.letter.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.55f),
                                offset = Offset(0f, 1f),
                                blurRadius = 4f,
                            ),
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = textAlign,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = 10.dp,
                                bottom = 2.dp,
                            ),
                    )
                }

                is DrawerItem.App -> {
                    AppRowItem(
                        app = item.app,
                        iconStyle = activeTheme.iconStyle,
                        textAlignment = activeTheme.textAlignment,
                        isPolicyActive = appPolicies[item.app.policyKey]?.isActivePolicy == true,
                        usageBadge = resolveUsageBadge(item.app),
                        isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                        iconSizeDp = activeTheme.customIconPack.iconSizeDp.dp,
                        onClick = { onLaunchApp(item.app) },
                        onLongClick = { onAppLongClick(item.app) },
                        onDragStart = onAppDragStart,
                        onDragMove = onAppDragMove,
                        onDragEnd = onAppDragEnd,
                        onDragCancel = onAppDragCancel,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultsList(
    apps: List<AppInfo>,
    appPolicies: Map<String, AppPolicy>,
    resolveUsageBadge: (AppInfo) -> String?,
    query: String,
    activeTheme: LauncherTheme,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier,
    onAppDragStart: ((AppInfo, Offset) -> Unit)? = null,
    onAppDragMove: ((Offset) -> Unit)? = null,
    onAppDragEnd: (() -> Unit)? = null,
    onAppDragCancel: (() -> Unit)? = null,
) {
    if (apps.isEmpty()) {
        Box(
            modifier = modifier
                .swipeDownNotificationGesture(onTrigger = onSwipeDown)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "No apps match \"$query\"",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
        return
    }

    val searchListState = rememberLazyListState()
    LazyColumn(
        state = searchListState,
        modifier = modifier.nestedSwipeDownNotificationGesture(
            canScrollUp = { searchListState.canScrollBackward },
            onTrigger = onSwipeDown,
        ),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(activeTheme.rowSpacingDp.dp),
    ) {
        items(
            items = apps,
            key = { "search_${it.appKey}:${it.userHandle.hashCode()}" },
        ) { app ->
            AppRowItem(
                app = app,
                iconStyle = activeTheme.iconStyle,
                textAlignment = activeTheme.textAlignment,
                isPolicyActive = appPolicies[app.policyKey]?.isActivePolicy == true,
                usageBadge = resolveUsageBadge(app),
                isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                iconSizeDp = activeTheme.customIconPack.iconSizeDp.dp,
                onClick = { onLaunchApp(app) },
                onLongClick = { onAppLongClick(app) },
                onDragStart = onAppDragStart,
                onDragMove = onAppDragMove,
                onDragEnd = onAppDragEnd,
                onDragCancel = onAppDragCancel,
            )
        }
    }
}

private fun LauncherTextAlignment.toTextAlign(): TextAlign = when (this) {
    LauncherTextAlignment.LEFT -> TextAlign.Start
    LauncherTextAlignment.CENTER -> TextAlign.Center
    LauncherTextAlignment.RIGHT -> TextAlign.End
}
