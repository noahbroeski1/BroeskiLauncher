package com.broeski.launcher.ui

import android.app.Application
import android.content.ComponentName
import android.os.Process
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.broeski.launcher.data.local.LauncherDatabase
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.HomeFolderItemUi
import com.broeski.launcher.data.model.HomeFolderUi
import com.broeski.launcher.data.model.HomeFolderWithItems
import com.broeski.launcher.data.model.HomeGridItem
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherPageType
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.LauncherThemeConfig
import com.broeski.launcher.data.repository.RoomHomeGridRepository
import com.broeski.launcher.data.repository.RoomWidgetStackRepository
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.screen.LauncherScreen
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h915dp-xxhdpi")
class IconSizeAndHomeEditorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: LauncherDatabase
    private lateinit var widgetHost: LauncherWidgetHost
    private lateinit var homeGridRepository: RoomHomeGridRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        widgetHost = LauncherWidgetHost(context)
        val widgetStackRepository = RoomWidgetStackRepository(
            widgetStackDao = database.widgetStackDao(),
            launcherWidgetHost = widgetHost,
            ioDispatcher = Dispatchers.Unconfined,
        )
        homeGridRepository = RoomHomeGridRepository(
            launcherDatabase = database,
            homeGridDao = database.homeGridDao(),
            homeFolderDao = database.homeFolderDao(),
            widgetStackDao = database.widgetStackDao(),
            widgetStackRepository = widgetStackRepository,
            launcherWidgetHost = widgetHost,
            ioDispatcher = Dispatchers.Unconfined,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun fakeApp(label: String, packageName: String): AppInfo = AppInfo(
        label = label,
        packageName = packageName,
        componentName = ComponentName(packageName, "$packageName.MainActivity"),
        userHandle = Process.myUserHandle(),
        icon = null,
    )

    private fun defaultTestApps(): List<AppInfo> = listOf(
        fakeApp("Browser", "com.example.browser"),
        fakeApp("Camera", "com.example.camera"),
        fakeApp("Music", "com.example.music"),
        fakeApp("Notes", "com.example.notes"),
    )

    @Test
    fun customIconPackConfig_defaultsToPixelSize_clampsRange_andDecodesLegacyJson() {
        val defaultConfig = CustomIconPackConfig()
        assertEquals(56f, defaultConfig.iconSizeDp, 0.01f)
        assertEquals(100, defaultConfig.iconSizePercent)

        assertEquals(
            CustomIconPackConfig.MIN_ICON_SIZE_DP,
            defaultConfig.copy(iconSizeDp = 24f).sanitized().iconSizeDp,
            0.01f,
        )
        assertEquals(
            CustomIconPackConfig.MAX_ICON_SIZE_DP,
            defaultConfig.copy(iconSizeDp = 96f).sanitized().iconSizeDp,
            0.01f,
        )

        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
        val legacyJson = """{"isEnabled":true,"iconShape":"CIRCLE"}"""
        val decoded = json.decodeFromString<CustomIconPackConfig>(legacyJson)
        assertTrue(decoded.isEnabled)
        assertEquals(56f, decoded.iconSizeDp, 0.01f)
    }

    @Test
    fun homeScreenEditor_showsQuickActions_sharedAppearanceAndLayoutTabs_andDismissesCleanly() {
        val apps = defaultTestApps()
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val theme = LauncherTheme(pages = pages, homePageId = LauncherTheme.MAIN_HUB_PAGE_ID)
        val uiState = LauncherUiState(
            isLoading = false,
            rawApps = apps,
            allApps = apps,
            favoriteApps = apps,
            ungroupedDrawerApps = apps,
            themeConfig = LauncherThemeConfig(compactTheme = theme, expandedTheme = theme),
            isThemeLoaded = true,
            hasCompletedOnboarding = true,
            isOnboardingChecked = true,
            dockApps = apps.take(3),
        )
        val windowSizeClass = WindowSizeClass.calculateFromSize(DpSize(411.dp, 915.dp))

        composeTestRule.setContent {
            BroeskiLauncherTheme(darkTheme = true, dynamicColor = false) {
                LauncherScreen(
                    windowSizeClass = windowSizeClass,
                    uiState = uiState,
                    widgetHost = widgetHost,
                    onSearchQueryChange = {},
                    onClearSearch = {},
                    onAlphabetScrub = {},
                    onAlphabetScrubEnd = {},
                    onLaunchApp = {},
                    onOpenAppContextMenu = { _, _, _, _, _ -> },
                    onOpenHomeFolderAppContextMenu = { _, _, _ -> },
                    onDismissAppContextMenu = {},
                    onLaunchShortcut = { _, _ -> },
                    onOpenAppInfo = {},
                    onUninstallApp = {},
                    onRemovePinnedShortcut = {},
                    onSubmitSearch = {},
                    onOpenSettings = {},
                    onOpenPageManager = {},
                    onDateClick = {},
                    onClockClick = {},
                    onBatteryClick = {},
                    onUpdateHeaderWidget = {},
                    onImportHeaderCustomFont = {},
                    onUpdateCustomIconPack = {},
                    onPullIconColorsFromWallpaper = {},
                    onSelectGridDensity = {},
                    onToggleDockEnabled = {},
                    resolveCustomColorArgb = { _, fallback -> fallback },
                    onExpandNotificationShade = {},
                    onTurnOffPromoChannel = {},
                    onKeepPromoChannel = {},
                    onAddWidget = { _, _, _ -> },
                    onSetPendingAddPageId = {},
                    onOpenWidgetContextMenu = {},
                    onDismissWidgetContextMenu = {},
                    onOpenFolderContextMenu = {},
                    onDismissFolderContextMenu = {},
                    onStartResizeGridItem = {},
                    onFinishResizeGridItem = {},
                    onStartMoveGridItem = {},
                    onFinishMoveGridItem = {},
                    onDismissMenusForDrag = {},
                    onAddAppToHomePage = { _, _, _, _ -> },
                    onAddAppToHomeFolder = { _, _ -> },
                    onRemoveHomeGridItem = {},
                    onResizeHomeGridItem = { _, _, _, _, _ -> },
                    onMoveHomeGridItem = { _, _, _, _ -> },
                    onSwapHomeGridItems = { _, _ -> },
                    onMergeHomeGridItems = { _, _ -> },
                    onRenameHomeFolder = { _, _ -> },
                    onRemoveItemFromHomeFolder = { _, _ -> },
                    onExtractItemFromHomeFolder = { _, _, _, _, _, _ -> },
                    onMoveHomeGridItemToPage = { _, _ -> },
                    onUpdateHomeGridItemDisplayTarget = { _, _ -> },
                    onOpenEditWidgetStack = {},
                    onDismissEditWidgetStack = {},
                    onRemoveWidgetFromStack = { _, _ -> },
                    onReorderWidgetsInStack = { _, _ -> },
                    onReconfigureWidget = {},
                    onUpdateWidgetStackDisplayTarget = { _, _ -> },
                    onUpdateWidgetStackPageId = { _, _ -> },
                    onDeleteWidgetStack = {},
                    onUpdateAppOverride = { _, _, _, _ -> },
                    onSetAppIconOverrideMode = { _, _ -> },
                    onSaveAppPolicy = {},
                    onResetAppPolicyCooldown = {},
                    onToggleFolderExpanded = { _, _ -> },
                    onCreateDrawerFolder = { _, _, _ -> },
                    onUpdateDrawerFolder = { _, _, _ -> },
                    onDeleteDrawerFolder = {},
                    onMoveAppToFolder = { _, _ -> },
                    onSaveCustomAppOrder = {},
                    onResetCustomAppOrder = {},
                    onOpenUsageAccessSettings = {},
                    onAddAppToDock = {},
                    onRemoveAppFromDock = {},
                    onMoveDockItem = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()

        // Long press empty space on Home grid
        composeTestRule.onNodeWithTag("home_grid_page_main_hub")
            .performTouchInput { longClick(position = Offset(width * 0.8f, height * 0.8f)) }
        composeTestRule.waitForIdle()

        // Pinned quick actions & Appearance tab visible
        composeTestRule.onNodeWithText("Add App").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add Widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_editor_tab_appearance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_editor_tab_layout").assertIsDisplayed()
        composeTestRule.onNodeWithText("Wallpaper").assertIsDisplayed()
        composeTestRule.onNodeWithText("Custom Icon Studio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("icon_size_slider").assertExists()

        // Switch to Layout tab
        composeTestRule.onNodeWithTag("home_editor_tab_layout")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Page Manager").assertIsDisplayed()
        composeTestRule.onNodeWithText("Grid Density").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bottom Bar (Dock)").assertIsDisplayed()

        // Dismiss returns cleanly to Home page
        composeTestRule.onNodeWithContentDescription("Close")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Home Screen Editor").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_grid_page_main_hub").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xxhdpi")
    fun dragFromAppListOntoFolder_withLargeIconSize_mergesAccurately() {
        val apps = defaultTestApps()
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val folderId = runBlocking {
            val a = homeGridRepository.addAppOrShortcut(apps[0].appKey, false, LauncherTheme.MAIN_HUB_PAGE_ID, 0, 0)
            val b = homeGridRepository.addAppOrShortcut(apps[1].appKey, false, LauncherTheme.MAIN_HUB_PAGE_ID, 1, 0)
            homeGridRepository.mergeItemsIntoFolder(a.id, b.id, defaultName = "Tools")!!
        }
        val theme = LauncherTheme(
            pages = pages,
            homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            customIconPack = CustomIconPackConfig(iconSizeDp = 64f),
        )
        val uiStateHolder = mutableStateOf(
            LauncherUiState(
                isLoading = false,
                rawApps = apps,
                allApps = apps,
                favoriteApps = apps,
                ungroupedDrawerApps = apps,
                themeConfig = LauncherThemeConfig(compactTheme = theme, expandedTheme = theme),
                isThemeLoaded = true,
                isExpandedLayout = true,
                hasCompletedOnboarding = true,
                isOnboardingChecked = true,
                dockApps = apps.take(3),
            ),
        )

        fun resolveItems(items: List<HomeGridItem>, folders: List<HomeFolderWithItems>): List<HomeGridItemUi> {
            val appsByKey = apps.associateBy { it.appKey }
            val foldersById = folders.associateBy { it.folder.folderId }
            return items.mapNotNull { item ->
                val f = foldersById[item.packageOrStackId] ?: return@mapNotNull null
                val resolved = f.items.sortedBy { it.sortOrder }.mapNotNull { e ->
                    appsByKey[e.packageOrKey]?.let { HomeFolderItemUi(e.packageOrKey, e.isShortcut, e.sortOrder, it) }
                }
                HomeGridItemUi(
                    id = item.id,
                    pageId = item.pageId,
                    itemType = HomeGridItemType.HOME_FOLDER,
                    packageOrStackId = item.packageOrStackId,
                    cellX = item.cellX,
                    cellY = item.cellY,
                    spanX = item.spanX,
                    spanY = item.spanY,
                    displayTarget = item.displayTarget,
                    homeFolder = HomeFolderUi(f.folder.folderId, f.folder.name, resolved),
                )
            }
        }

        val initialItems = runBlocking { homeGridRepository.observeGridItems().first() }
        val initialFolders = runBlocking { homeGridRepository.observeHomeFolders().first() }
        uiStateHolder.value = uiStateHolder.value.copy(
            homeGridItems = initialItems,
            resolvedHomeGridItems = resolveItems(initialItems, initialFolders),
        )

        val windowSizeClass = WindowSizeClass.calculateFromSize(DpSize(840.dp, 900.dp))
        composeTestRule.setContent {
            BroeskiLauncherTheme(darkTheme = true, dynamicColor = false) {
                LauncherScreen(
                    windowSizeClass = windowSizeClass,
                    uiState = uiStateHolder.value,
                    widgetHost = widgetHost,
                    onSearchQueryChange = {},
                    onClearSearch = {},
                    onAlphabetScrub = {},
                    onAlphabetScrubEnd = {},
                    onLaunchApp = {},
                    onOpenAppContextMenu = { _, _, _, _, _ -> },
                    onOpenHomeFolderAppContextMenu = { _, _, _ -> },
                    onDismissAppContextMenu = {},
                    onLaunchShortcut = { _, _ -> },
                    onOpenAppInfo = {},
                    onUninstallApp = {},
                    onRemovePinnedShortcut = {},
                    onSubmitSearch = {},
                    onOpenSettings = {},
                    onOpenPageManager = {},
                    onDateClick = {},
                    onClockClick = {},
                    onBatteryClick = {},
                    onUpdateHeaderWidget = {},
                    onImportHeaderCustomFont = {},
                    onUpdateCustomIconPack = {},
                    onPullIconColorsFromWallpaper = {},
                    onSelectGridDensity = {},
                    onToggleDockEnabled = {},
                    resolveCustomColorArgb = { _, fallback -> fallback },
                    onExpandNotificationShade = {},
                    onTurnOffPromoChannel = {},
                    onKeepPromoChannel = {},
                    onAddWidget = { _, _, _ -> },
                    onSetPendingAddPageId = {},
                    onOpenWidgetContextMenu = {},
                    onDismissWidgetContextMenu = {},
                    onOpenFolderContextMenu = {},
                    onDismissFolderContextMenu = {},
                    onStartResizeGridItem = {},
                    onFinishResizeGridItem = {},
                    onStartMoveGridItem = {},
                    onFinishMoveGridItem = {},
                    onDismissMenusForDrag = {},
                    onAddAppToHomePage = { _, _, _, _ -> },
                    onAddAppToHomeFolder = { app, targetFolderId ->
                        runBlocking {
                            homeGridRepository.addAppOrShortcutToHomeFolder(targetFolderId, app.appKey, app.isPinnedShortcut)
                        }
                        val nextItems = runBlocking { homeGridRepository.observeGridItems().first() }
                        val nextFolders = runBlocking { homeGridRepository.observeHomeFolders().first() }
                        uiStateHolder.value = uiStateHolder.value.copy(
                            homeGridItems = nextItems,
                            resolvedHomeGridItems = resolveItems(nextItems, nextFolders),
                        )
                    },
                    onRemoveHomeGridItem = {},
                    onResizeHomeGridItem = { _, _, _, _, _ -> },
                    onMoveHomeGridItem = { _, _, _, _ -> },
                    onSwapHomeGridItems = { _, _ -> },
                    onMergeHomeGridItems = { _, _ -> },
                    onRenameHomeFolder = { _, _ -> },
                    onRemoveItemFromHomeFolder = { _, _ -> },
                    onExtractItemFromHomeFolder = { _, _, _, _, _, _ -> },
                    onMoveHomeGridItemToPage = { _, _ -> },
                    onUpdateHomeGridItemDisplayTarget = { _, _ -> },
                    onOpenEditWidgetStack = {},
                    onDismissEditWidgetStack = {},
                    onRemoveWidgetFromStack = { _, _ -> },
                    onReorderWidgetsInStack = { _, _ -> },
                    onReconfigureWidget = {},
                    onUpdateWidgetStackDisplayTarget = { _, _ -> },
                    onUpdateWidgetStackPageId = { _, _ -> },
                    onDeleteWidgetStack = {},
                    onUpdateAppOverride = { _, _, _, _ -> },
                    onSetAppIconOverrideMode = { _, _ -> },
                    onSaveAppPolicy = {},
                    onResetAppPolicyCooldown = {},
                    onToggleFolderExpanded = { _, _ -> },
                    onCreateDrawerFolder = { _, _, _ -> },
                    onUpdateDrawerFolder = { _, _, _ -> },
                    onDeleteDrawerFolder = {},
                    onMoveAppToFolder = { _, _ -> },
                    onSaveCustomAppOrder = {},
                    onResetCustomAppOrder = {},
                    onOpenUsageAccessSettings = {},
                    onAddAppToDock = {},
                    onRemoveAppFromDock = {},
                    onMoveDockItem = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()

        val sourceBounds = composeTestRule.onNodeWithText(apps[2].label).getUnclippedBoundsInRoot()
        val folderBounds = composeTestRule.onNodeWithTag("grid_item_folder_$folderId").getUnclippedBoundsInRoot()

        val density = composeTestRule.density
        val startPx = with(density) {
            Offset((sourceBounds.left + sourceBounds.right).toPx() / 2f, (sourceBounds.top + sourceBounds.bottom).toPx() / 2f)
        }
        val targetPx = with(density) {
            Offset((folderBounds.left + folderBounds.right).toPx() / 2f, (folderBounds.top + folderBounds.bottom).toPx() / 2f)
        }

        composeTestRule.onRoot().performTouchInput {
            down(startPx)
            advanceEventTime(650L)
            moveTo(startPx + Offset(-40f, 0f))
            advanceEventTime(50L)
            moveTo(targetPx)
            advanceEventTime(100L)
            up()
        }
        composeTestRule.waitForIdle()

        val folderItems = runBlocking {
            database.homeFolderDao().getFolderItems(folderId).sortedBy { it.sortOrder }
        }
        assertEquals(3, folderItems.size)
        assertTrue(folderItems.any { it.packageOrKey == apps[2].appKey })
    }
}
