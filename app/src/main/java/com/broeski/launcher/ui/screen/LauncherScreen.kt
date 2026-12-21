package com.broeski.launcher.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.components.AlphabetWaveScrollbar
import com.broeski.launcher.ui.components.AppOverrideDialog
import com.broeski.launcher.ui.components.AppRowItem
import com.broeski.launcher.ui.components.BottomSearchBar
import com.broeski.launcher.ui.components.RightPanePlaceholder
import com.broeski.launcher.ui.components.rememberCurrentTimeMillis
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface DrawerItem {
    data class Header(val letter: Char) : DrawerItem
    data class App(val app: AppInfo) : DrawerItem
}

@Composable
fun LauncherScreen(
    windowSizeClass: WindowSizeClass,
    uiState: LauncherUiState,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onExpandDrawer: () -> Unit,
    onCollapseDrawer: () -> Unit,
    onAlphabetScrub: (Char) -> Unit,
    onAlphabetScrubEnd: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onSubmitSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateAppOverride: (
        appKey: String,
        customLabel: String?,
        isHidden: Boolean,
        isPinnedFavorite: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTheme = uiState.activeTheme
    var selectedAppForOverride by remember { mutableStateOf<AppInfo?>(null) }

    BackHandler(enabled = uiState.isDrawerExpanded || uiState.isSearching) {
        if (uiState.isSearching) {
            onClearSearch()
        } else {
            onCollapseDrawer()
        }
    }

    val scrimBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.20f),
                Color.Black.copy(alpha = 0.34f),
                Color.Black.copy(alpha = 0.48f),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(scrimBrush)
            .pointerInput(onOpenSettings) {
                detectTapGestures(onLongPress = { onOpenSettings() })
            }
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .imePadding(),
    ) {
        when (windowSizeClass.widthSizeClass) {
            WindowWidthSizeClass.Compact -> {
                LauncherMainPane(
                    uiState = uiState,
                    activeTheme = activeTheme,
                    showHeaderClock = true,
                    onSearchQueryChange = onSearchQueryChange,
                    onClearSearch = onClearSearch,
                    onExpandDrawer = onExpandDrawer,
                    onCollapseDrawer = onCollapseDrawer,
                    onAlphabetScrub = onAlphabetScrub,
                    onAlphabetScrubEnd = onAlphabetScrubEnd,
                    onLaunchApp = onLaunchApp,
                    onAppLongClick = { selectedAppForOverride = it },
                    onSubmitSearch = onSubmitSearch,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            WindowWidthSizeClass.Medium,
            WindowWidthSizeClass.Expanded,
            -> {
                val leftWeight = if (windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded) {
                    0.42f
                } else {
                    0.45f
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    LauncherMainPane(
                        uiState = uiState,
                        activeTheme = activeTheme,
                        showHeaderClock = false,
                        onSearchQueryChange = onSearchQueryChange,
                        onClearSearch = onClearSearch,
                        onExpandDrawer = onExpandDrawer,
                        onCollapseDrawer = onCollapseDrawer,
                        onAlphabetScrub = onAlphabetScrub,
                        onAlphabetScrubEnd = onAlphabetScrubEnd,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = { selectedAppForOverride = it },
                        onSubmitSearch = onSubmitSearch,
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier
                            .weight(leftWeight)
                            .fillMaxHeight(),
                    )
                    RightPanePlaceholder(
                        onWallpaperLongPress = onOpenSettings,
                        modifier = Modifier
                            .weight(1f - leftWeight)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }

    selectedAppForOverride?.let { app ->
        val override = activeTheme.appOverrides[app.appKey]
        AppOverrideDialog(
            app = app,
            initialCustomLabel = override?.customLabel,
            initialHidden = override?.isHidden ?: false,
            initialPinnedFavorite = override?.isPinnedFavorite ?: false,
            onDismiss = { selectedAppForOverride = null },
            onSave = { customLabel, isHidden, isPinnedFavorite ->
                onUpdateAppOverride(app.appKey, customLabel, isHidden, isPinnedFavorite)
            },
        )
    }
}

@Composable
private fun LauncherMainPane(
    uiState: LauncherUiState,
    activeTheme: LauncherTheme,
    showHeaderClock: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onExpandDrawer: () -> Unit,
    onCollapseDrawer: () -> Unit,
    onAlphabetScrub: (Char) -> Unit,
    onAlphabetScrubEnd: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onSubmitSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollbarOnLeft = activeTheme.scrollbarSide == ScrollbarSide.LEFT
    val listScrollbarPadding = if (scrollbarOnLeft) {
        Modifier.padding(start = 36.dp)
    } else {
        Modifier.padding(end = 36.dp)
    }

    Column(modifier = modifier) {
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
                        query = uiState.searchQuery,
                        activeTheme = activeTheme,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                uiState.isDrawerExpanded -> {
                    AllAppsDrawerList(
                        apps = uiState.allApps,
                        activeLetter = uiState.activeAlphabetLetter,
                        activeTheme = activeTheme,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                        onCollapseDrawer = onCollapseDrawer,
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(listScrollbarPadding),
                    )
                }

                else -> {
                    FavoritesHomeList(
                        favorites = uiState.favoriteApps,
                        showHeaderClock = showHeaderClock,
                        activeTheme = activeTheme,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                        onExpandDrawer = onExpandDrawer,
                        onOpenSettings = onOpenSettings,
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
                        .padding(vertical = 12.dp, horizontal = 2.dp),
                )
            }
        }

        BottomSearchBar(
            query = uiState.searchQuery,
            onQueryChange = onSearchQueryChange,
            onClear = onClearSearch,
            onSubmit = onSubmitSearch,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun FavoritesHomeList(
    favorites: List<AppInfo>,
    showHeaderClock: Boolean,
    activeTheme: LauncherTheme,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onExpandDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nowMillis = rememberCurrentTimeMillis()
    val timeText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("h:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    val horizontalAlignment = activeTheme.textAlignment.toHorizontalAlignment()
    val horizontalArrangement = activeTheme.textAlignment.toHorizontalArrangement()
    val textAlign = activeTheme.textAlignment.toTextAlign()

    LazyColumn(
        modifier = modifier.pointerInput(onOpenSettings) {
            detectTapGestures(onLongPress = { onOpenSettings() })
        },
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 32.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(activeTheme.rowSpacingDp.dp),
    ) {
        if (showHeaderClock) {
            item(key = "header_clock") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = horizontalAlignment,
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayMedium.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.5f),
                                offset = Offset(0f, 2f),
                                blurRadius = 8f,
                            ),
                        ),
                        textAlign = textAlign,
                        color = Color.White,
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.5f),
                                offset = Offset(0f, 1f),
                                blurRadius = 6f,
                            ),
                        ),
                        textAlign = textAlign,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        items(
            items = favorites,
            key = { "${it.appKey}:${it.userHandle.hashCode()}" },
        ) { app ->
            AppRowItem(
                app = app,
                iconStyle = activeTheme.iconStyle,
                textAlignment = activeTheme.textAlignment,
                onClick = { onLaunchApp(app) },
                onLongClick = { onAppLongClick(app) },
            )
        }

        item(key = "all_apps_button") {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onExpandDrawer)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = horizontalArrangement,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "All apps",
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "All apps",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun AllAppsDrawerList(
    apps: List<AppInfo>,
    activeLetter: Char?,
    activeTheme: LauncherTheme,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onCollapseDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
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
                indexMap[app.firstLetter] = items.size + 1 // +1 for header row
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
        modifier = modifier.pointerInput(onOpenSettings) {
            detectTapGestures(onLongPress = { onOpenSettings() })
        },
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(activeTheme.rowSpacingDp.dp),
    ) {
        item(key = "back_to_favorites") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onCollapseDrawer)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Favorites",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Favorites",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Launcher settings",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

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
                        style = MaterialTheme.typography.labelMedium,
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
                        onClick = { onLaunchApp(item.app) },
                        onLongClick = { onAppLongClick(item.app) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultsList(
    apps: List<AppInfo>,
    query: String,
    activeTheme: LauncherTheme,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (apps.isEmpty()) {
        Box(
            modifier = modifier.padding(24.dp),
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

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 24.dp, bottom = 16.dp),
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
                onClick = { onLaunchApp(app) },
                onLongClick = { onAppLongClick(app) },
            )
        }
    }
}

private fun LauncherTextAlignment.toHorizontalAlignment(): Alignment.Horizontal = when (this) {
    LauncherTextAlignment.LEFT -> Alignment.Start
    LauncherTextAlignment.CENTER -> Alignment.CenterHorizontally
    LauncherTextAlignment.RIGHT -> Alignment.End
}

private fun LauncherTextAlignment.toHorizontalArrangement(): Arrangement.Horizontal = when (this) {
    LauncherTextAlignment.LEFT -> Arrangement.Start
    LauncherTextAlignment.CENTER -> Arrangement.Center
    LauncherTextAlignment.RIGHT -> Arrangement.End
}

private fun LauncherTextAlignment.toTextAlign(): TextAlign = when (this) {
    LauncherTextAlignment.LEFT -> TextAlign.Start
    LauncherTextAlignment.CENTER -> TextAlign.Center
    LauncherTextAlignment.RIGHT -> TextAlign.End
}
