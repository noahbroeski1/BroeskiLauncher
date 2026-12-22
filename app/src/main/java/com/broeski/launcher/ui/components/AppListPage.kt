package com.broeski.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.ui.LauncherUiState

private sealed interface DrawerItem {
    data class Header(val letter: Char) : DrawerItem
    data class App(val app: AppInfo) : DrawerItem
}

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
    onAppDragStart: ((AppInfo, Offset) -> Unit)? = null,
    onAppDragMove: ((Offset) -> Unit)? = null,
    onAppDragEnd: (() -> Unit)? = null,
    onAppDragCancel: (() -> Unit)? = null,
) {
    val scrollbarOnLeft = activeTheme.scrollbarSide == ScrollbarSide.LEFT
    val listScrollbarPadding = if (scrollbarOnLeft) {
        Modifier.padding(start = 36.dp)
    } else {
        Modifier.padding(end = 36.dp)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Minimal top header kept outside LazyColumn so gear icon never overlaps wave scrollbar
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

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(onOpenSettings) {
                    detectTapGestures(onLongPress = { onOpenSettings() })
                },
        ) {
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
                    AlphabeticalAppList(
                        apps = uiState.allApps,
                        appPolicies = uiState.appPolicies,
                        resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                        activeLetter = uiState.activeAlphabetLetter,
                        activeTheme = activeTheme,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                        onOpenSettings = onOpenSettings,
                        onSwipeDown = onSwipeDown,
                        onAppDragStart = onAppDragStart,
                        onAppDragMove = onAppDragMove,
                        onAppDragEnd = onAppDragEnd,
                        onAppDragCancel = onAppDragCancel,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(listScrollbarPadding),
                    )
                }
            }

            if (!uiState.isLoading && !uiState.isSearching) {
                AlphabetWaveScrollbar(
                    letters = uiState.availableLetters,
                    activeLetter = uiState.activeAlphabetLetter,
                    isScrubbing = uiState.isScrubbingAlphabet,
                    onLetterSelected = onAlphabetScrub,
                    onScrubEnd = onAlphabetScrubEnd,
                    side = activeTheme.scrollbarSide,
                    modifier = Modifier
                        .align(
                            if (scrollbarOnLeft) Alignment.CenterStart else Alignment.CenterEnd,
                        )
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                )
            }
        }

        BottomSearchBar(
            query = uiState.searchQuery,
            onQueryChange = onSearchQueryChange,
            onClear = onClearSearch,
            onSubmit = onSubmitSearch,
            focusRequestNonce = searchFocusNonce,
            isFocusAllowed = isSearchFocusAllowed,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun AlphabeticalAppList(
    apps: List<AppInfo>,
    appPolicies: Map<String, AppPolicy>,
    resolveUsageBadge: (AppInfo) -> String?,
    activeLetter: Char?,
    activeTheme: LauncherTheme,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier,
    searchFocusNonce: Int = 0,
    isSearchFocusAllowed: Boolean = true,
    onRequestSearchFocus: () -> Unit = {},
    onAppDragStart: ((AppInfo, Offset) -> Unit)? = null,
    onAppDragMove: ((Offset) -> Unit)? = null,
    onAppDragEnd: (() -> Unit)? = null,
    onAppDragCancel: (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val textAlign = activeTheme.textAlignment.toTextAlign()

    val (drawerItems, letterIndexMap) = remember(apps) {
        val items = mutableListOf<DrawerItem>()
        val indexMap = mutableMapOf<Char, Int>()
        var lastLetter: Char? = null
        for (app in apps) {
            if (app.firstLetter != lastLetter) {
                lastLetter = app.firstLetter
                indexMap[app.firstLetter] = items.size
                items.add(DrawerItem.Header(app.firstLetter))
            }
            items.add(DrawerItem.App(app))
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
                    is DrawerItem.Header -> "header_${item.letter}"
                    is DrawerItem.App -> "app_${item.app.appKey}:${item.app.userHandle.hashCode()}"
                }
            },
        ) { item ->
            when (item) {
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
