package com.broeski.launcher.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Color
import android.os.Process
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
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
import com.broeski.launcher.data.model.HomeFolderItemUi
import com.broeski.launcher.data.model.HomeFolderUi
import com.broeski.launcher.data.model.HomeFolderWithItems
import com.broeski.launcher.data.model.HomeGridItem
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomeGridSpec
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherPageType
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.LauncherThemeConfig
import com.broeski.launcher.data.model.WidgetStackItemUi
import com.broeski.launcher.data.repository.RoomHomeGridRepository
import com.broeski.launcher.data.repository.RoomWidgetStackRepository
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.screen.LauncherScreen
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class HomeGridMultiPageTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: LauncherDatabase
    private lateinit var widgetHost: LauncherWidgetHost
    private lateinit var homeGridRepository: RoomHomeGridRepository

    private var nextWidgetId = 100
    private val widgetLabels = mutableMapOf<Int, String>()
    private val recordedWidgetRequests = mutableListOf<Triple<String?, String, String?>>()
    private val recordedAppPageRequests = mutableListOf<String>()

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
        nextWidgetId = 100
        widgetLabels.clear()
        recordedWidgetRequests.clear()
        recordedAppPageRequests.clear()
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

    private fun resolveTargetWidgetHubPageId(
        candidatePageId: String?,
        themeConfig: LauncherThemeConfig,
        isExpandedLayout: Boolean,
    ): String? {
        val activeTheme = themeConfig.themeFor(isExpandedLayout)
        val activeHubs = activeTheme.widgetHubPages
        val trimmed = candidatePageId?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmed != null && activeHubs.any { it.pageId == trimmed }) {
            return trimmed
        }
        return activeTheme.primaryHubPageId?.takeIf { primary -> activeHubs.any { it.pageId == primary } }
            ?: activeHubs.firstOrNull()?.pageId
    }

    private fun resolveGridItems(
        gridItems: List<HomeGridItem>,
        rawApps: List<AppInfo>,
        homeFolders: List<HomeFolderWithItems> = emptyList(),
    ): List<HomeGridItemUi> {
        val appsByKey = rawApps.associateBy { it.appKey }
        val foldersById = homeFolders.associateBy { it.folder.folderId }
        return gridItems.mapNotNull { item ->
            when (item.itemType) {
                HomeGridItemType.APP,
                HomeGridItemType.SHORTCUT,
                -> {
                    val app = appsByKey[item.packageOrStackId] ?: return@mapNotNull null
                    HomeGridItemUi(
                        id = item.id,
                        pageId = item.pageId,
                        itemType = item.itemType,
                        packageOrStackId = item.packageOrStackId,
                        cellX = item.cellX,
                        cellY = item.cellY,
                        spanX = item.spanX,
                        spanY = item.spanY,
                        displayTarget = item.displayTarget,
                        app = app,
                    )
                }

                HomeGridItemType.HOME_FOLDER -> {
                    val folderWithItems = foldersById[item.packageOrStackId] ?: return@mapNotNull null
                    val resolvedItems = folderWithItems.items
                        .sortedBy { it.sortOrder }
                        .mapNotNull { entity ->
                            val app = appsByKey[entity.packageOrKey] ?: return@mapNotNull null
                            HomeFolderItemUi(
                                packageOrKey = entity.packageOrKey,
                                isShortcut = entity.isShortcut,
                                sortOrder = entity.sortOrder,
                                app = app,
                            )
                        }
                    if (resolvedItems.isEmpty()) return@mapNotNull null
                    HomeGridItemUi(
                        id = item.id,
                        pageId = item.pageId,
                        itemType = item.itemType,
                        packageOrStackId = item.packageOrStackId,
                        cellX = item.cellX,
                        cellY = item.cellY,
                        spanX = item.spanX,
                        spanY = item.spanY,
                        displayTarget = item.displayTarget,
                        homeFolder = HomeFolderUi(
                            folderId = folderWithItems.folder.folderId,
                            name = folderWithItems.folder.name,
                            items = resolvedItems,
                        ),
                    )
                }

                HomeGridItemType.WIDGET -> {
                    val appWidgetId = item.packageOrStackId.toIntOrNull() ?: return@mapNotNull null
                    val label = widgetLabels[appWidgetId] ?: "Widget #$appWidgetId"
                    HomeGridItemUi(
                        id = item.id,
                        pageId = item.pageId,
                        itemType = item.itemType,
                        packageOrStackId = item.packageOrStackId,
                        cellX = item.cellX,
                        cellY = item.cellY,
                        spanX = item.spanX,
                        spanY = item.spanY,
                        displayTarget = item.displayTarget,
                        singleWidget = WidgetStackItemUi(
                            appWidgetId = appWidgetId,
                            stackId = item.id,
                            sortOrder = 0,
                            label = label,
                            providerPackage = "com.example.widgets",
                            isConfigurable = false,
                            isAvailable = false,
                        ),
                    )
                }

                else -> null
            }
        }
    }

    private fun refreshGridState(uiStateHolder: MutableState<LauncherUiState>) {
        val items = runBlocking { homeGridRepository.observeGridItems().first() }
        val folders = runBlocking { homeGridRepository.observeHomeFolders().first() }
        val current = uiStateHolder.value
        uiStateHolder.value = current.copy(
            homeGridItems = items,
            resolvedHomeGridItems = resolveGridItems(items, current.rawApps, folders),
        )
    }

    private fun mountLauncherScreen(
        pages: List<LauncherPage>,
        homePageId: String = LauncherTheme.MAIN_HUB_PAGE_ID,
        isExpandedLayout: Boolean = false,
        windowSize: DpSize = DpSize(411.dp, 915.dp),
        nextWidgetLabel: () -> String = { "Fake Widget" },
    ): MutableState<LauncherUiState> {
        val apps = defaultTestApps()
        val theme = LauncherTheme(
            pages = pages,
            homePageId = homePageId,
        )
        val themeConfig = LauncherThemeConfig(
            compactTheme = theme,
            expandedTheme = theme,
        )
        val uiStateHolder = mutableStateOf(
            LauncherUiState(
                isLoading = false,
                rawApps = apps,
                allApps = apps,
                favoriteApps = apps,
                ungroupedDrawerApps = apps,
                themeConfig = themeConfig,
                isThemeLoaded = true,
                isExpandedLayout = isExpandedLayout,
                hasCompletedOnboarding = true,
                isOnboardingChecked = true,
                isOnboardingOpen = false,
                dockApps = apps.take(3),
            ),
        )
        val windowSizeClass = WindowSizeClass.calculateFromSize(windowSize)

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
                    onAddWidget = { stackId, pageId, promoteGridItemId ->
                        recordedWidgetRequests.add(Triple(stackId, pageId, promoteGridItemId))
                        val current = uiStateHolder.value
                        val resolvedPageId = resolveTargetWidgetHubPageId(
                            candidatePageId = pageId,
                            themeConfig = current.themeConfig,
                            isExpandedLayout = current.isExpandedLayout,
                        ) ?: return@LauncherScreen
                        val spec = HomeGridSpec.forPage(
                            isMainHub = resolvedPageId == current.activeTheme.primaryHubPageId,
                            isWideLayout = current.isExpandedLayout,
                            density = current.activeTheme.homeGridDensity,
                        )
                        val widgetId = nextWidgetId++
                        widgetLabels[widgetId] = nextWidgetLabel()
                        runBlocking {
                            homeGridRepository.addSingleWidget(
                                appWidgetId = widgetId,
                                pageId = resolvedPageId,
                                spanX = 2,
                                spanY = 2,
                                columns = spec.columns,
                                baseRows = spec.rows,
                            )
                        }
                        refreshGridState(uiStateHolder)
                    },
                    onSetPendingAddPageId = { pendingId ->
                        uiStateHolder.value = uiStateHolder.value.copy(pendingAddPageId = pendingId)
                    },
                    onOpenWidgetContextMenu = {},
                    onDismissWidgetContextMenu = {},
                    onOpenFolderContextMenu = {},
                    onDismissFolderContextMenu = {},
                    onStartResizeGridItem = {},
                    onFinishResizeGridItem = {},
                    onStartMoveGridItem = {},
                    onFinishMoveGridItem = {},
                    onDismissMenusForDrag = {},
                    onAddAppToHomePage = { app, pageId, preferredCellX, preferredCellY ->
                        recordedAppPageRequests.add(pageId)
                        val current = uiStateHolder.value
                        val resolvedPageId = resolveTargetWidgetHubPageId(
                            candidatePageId = pageId,
                            themeConfig = current.themeConfig,
                            isExpandedLayout = current.isExpandedLayout,
                        ) ?: return@LauncherScreen
                        val spec = HomeGridSpec.forPage(
                            isMainHub = resolvedPageId == current.activeTheme.primaryHubPageId,
                            isWideLayout = current.isExpandedLayout,
                            density = current.activeTheme.homeGridDensity,
                        )
                        runBlocking {
                            homeGridRepository.addAppOrShortcut(
                                packageOrKey = app.appKey,
                                isShortcut = app.isPinnedShortcut,
                                pageId = resolvedPageId,
                                preferredCellX = preferredCellX,
                                preferredCellY = preferredCellY,
                                columns = spec.columns,
                                baseRows = spec.rows,
                            )
                        }
                        refreshGridState(uiStateHolder)
                    },
                    onAddAppToHomeFolder = { app, folderId ->
                        runBlocking {
                            homeGridRepository.addAppOrShortcutToHomeFolder(
                                folderId = folderId,
                                packageOrKey = app.appKey,
                                isShortcut = app.isPinnedShortcut,
                            )
                        }
                        refreshGridState(uiStateHolder)
                    },
                    onMergeExternalAppWithHomeGridItem = { app, targetGridItemId ->
                        runBlocking {
                            homeGridRepository.mergeExternalAppWithGridItem(
                                packageOrKey = app.appKey,
                                isShortcut = app.isPinnedShortcut,
                                targetItemId = targetGridItemId,
                            )
                        }
                        refreshGridState(uiStateHolder)
                    },
                    onRemoveHomeGridItem = {},
                    onResizeHomeGridItem = { _, _, _, _, _ -> },
                    onMoveHomeGridItem = { _, _, _, _ -> },
                    onSwapHomeGridItems = { _, _ -> },
                    onMergeHomeGridItems = { _, _ -> },
                    onRenameHomeFolder = { folderId, newName ->
                        runBlocking {
                            homeGridRepository.renameHomeFolder(folderId, newName)
                        }
                        refreshGridState(uiStateHolder)
                    },
                    onRemoveItemFromHomeFolder = { _, _ -> },
                    onExtractItemFromHomeFolder = { folderId, app, isShortcut, targetPageId, preferredCellX, preferredCellY ->
                        val current = uiStateHolder.value
                        val resolvedPageId = resolveTargetWidgetHubPageId(
                            candidatePageId = targetPageId,
                            themeConfig = current.themeConfig,
                            isExpandedLayout = current.isExpandedLayout,
                        ) ?: return@LauncherScreen
                        val spec = HomeGridSpec.forPage(
                            isMainHub = resolvedPageId == current.activeTheme.primaryHubPageId,
                            isWideLayout = current.isExpandedLayout,
                            density = current.activeTheme.homeGridDensity,
                        )
                        runBlocking {
                            homeGridRepository.extractItemFromHomeFolderToGrid(
                                folderId = folderId,
                                packageOrKey = app.appKey,
                                isShortcut = isShortcut,
                                targetPageId = resolvedPageId,
                                preferredCellX = preferredCellX,
                                preferredCellY = preferredCellY,
                                columns = spec.columns,
                                baseRows = spec.rows,
                            )
                        }
                        refreshGridState(uiStateHolder)
                    },
                    onExtractItemFromHomeFolderToMergeTarget = { sourceFolderId, app, isShortcut, targetGridItemId ->
                        runBlocking {
                            homeGridRepository.extractItemFromHomeFolderToMergeTarget(
                                sourceFolderId = sourceFolderId,
                                packageOrKey = app.appKey,
                                isShortcut = isShortcut,
                                targetItemId = targetGridItemId,
                            )
                        }
                        refreshGridState(uiStateHolder)
                    },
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
        return uiStateHolder
    }

    private fun clickSheetAction(text: String) {
        composeTestRule.onNode(
            hasText(text) and hasAnyAncestor(isDialog()),
        ).performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
    }

    private fun navigateToPagerDot(index: Int, expectedPageId: String) {
        composeTestRule.onNodeWithTag("pager_dot_$index")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_grid_page_$expectedPageId").assertIsDisplayed()
    }

    private fun waitForTextExists(text: String, timeoutMs: Long = 3_000L) {
        composeTestRule.waitUntil(timeoutMillis = timeoutMs) {
            composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
    }

    private fun waitForGridItemDisplayed(
        text: String,
        pageId: String,
        timeoutMs: Long = 3_000L,
    ) {
        composeTestRule.waitUntil(timeoutMillis = timeoutMs) {
            composeTestRule.onNode(
                hasText(text) and hasAnyAncestor(hasTestTag("home_grid_page_$pageId")),
                useUnmergedTree = true,
            ).isDisplayed()
        }
    }

    private fun longPressEmptyArea(pageId: String) {
        composeTestRule.onNodeWithTag("home_grid_page_$pageId")
            .performTouchInput {
                longClick(position = Offset(width * 0.8f, height * 0.8f))
            }
        composeTestRule.waitForIdle()
    }

    @Test
    fun addAppAndWidget_toPage2_inStandardThreePageLayout_rendersOnPage2() {
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = "page_2", pageType = LauncherPageType.WIDGET_HUB, title = "Page 2"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val uiStateHolder = mountLauncherScreen(
            pages = pages,
            homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            nextWidgetLabel = { "Weather Forecast" },
        )

        navigateToPagerDot(1, "page_2")

        // Add app to Page 2 via action sheet
        longPressEmptyArea("page_2")
        composeTestRule.onNodeWithText("Page 2").assertExists()
        clickSheetAction("Add App")
        waitForTextExists("Add App to Page 2")
        composeTestRule.onNodeWithText("Add App to Page 2").assertExists()
        clickSheetAction("Notes")

        waitForGridItemDisplayed("Notes", "page_2")
        composeTestRule.onNode(
            hasText("Notes") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertDoesNotExist()
        assertEquals("page_2", recordedAppPageRequests.last())

        // Add widget to Page 2 via action sheet
        longPressEmptyArea("page_2")
        clickSheetAction("Add Widget")

        assertEquals("page_2", recordedWidgetRequests.last().second)
        waitForGridItemDisplayed("Weather Forecast • Long-press to manage", "page_2")
        composeTestRule.onNode(
            hasText("Weather Forecast • Long-press to manage") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertDoesNotExist()

        val dbItems = uiStateHolder.value.homeGridItems
        assertTrue(dbItems.any { it.itemType == HomeGridItemType.APP && it.pageId == "page_2" })
        assertTrue(dbItems.any { it.itemType == HomeGridItemType.WIDGET && it.pageId == "page_2" })
    }

    @Test
    fun addAppAndWidget_whenAppListPrecedesWidgetPage_rendersOnNonZeroPageWithoutCrash() {
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
            LauncherPage(pageId = "page_2", pageType = LauncherPageType.WIDGET_HUB, title = "Page 2"),
        )
        val uiStateHolder = mountLauncherScreen(
            pages = pages,
            homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            nextWidgetLabel = { "Calendar Agenda" },
        )

        // Page 2 is at index 2 in pages, after App List at index 1
        navigateToPagerDot(2, "page_2")

        longPressEmptyArea("page_2")
        clickSheetAction("Add App")
        waitForTextExists("Add App to Page 2")
        composeTestRule.onNodeWithText("Add App to Page 2").assertExists()
        clickSheetAction("Camera")

        longPressEmptyArea("page_2")
        clickSheetAction("Add Widget")

        waitForGridItemDisplayed("Camera", "page_2")
        composeTestRule.onNode(
            hasText("Camera") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertDoesNotExist()
        waitForGridItemDisplayed("Calendar Agenda • Long-press to manage", "page_2")
        composeTestRule.onNode(
            hasText("Calendar Agenda • Long-press to manage") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertDoesNotExist()

        assertEquals("page_2", recordedAppPageRequests.last())
        assertEquals("page_2", recordedWidgetRequests.last().second)
        assertEquals(2, uiStateHolder.value.homeGridItems.count { it.pageId == "page_2" })
    }

    @Test
    fun addAppAndWidget_whenAppListIsFirstPage_beforeAllWidgetPages_rendersOnPage2() {
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = "page_2", pageType = LauncherPageType.WIDGET_HUB, title = "Page 2"),
        )
        mountLauncherScreen(
            pages = pages,
            homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            nextWidgetLabel = { "Music Player" },
        )

        navigateToPagerDot(2, "page_2")

        longPressEmptyArea("page_2")
        clickSheetAction("Add App")
        waitForTextExists("Add App to Page 2")
        clickSheetAction("Music")

        longPressEmptyArea("page_2")
        clickSheetAction("Add Widget")

        waitForGridItemDisplayed("Music", "page_2")
        composeTestRule.onNode(
            hasText("Music") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertDoesNotExist()
        waitForGridItemDisplayed("Music Player • Long-press to manage", "page_2")
        composeTestRule.onNode(
            hasText("Music Player • Long-press to manage") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertDoesNotExist()
    }

    @Test
    fun staleOrDeletedPageId_andPageCountShrink_recoversWithoutCrash() {
        val initialPages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = "page_2", pageType = LauncherPageType.WIDGET_HUB, title = "Page 2"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val uiStateHolder = mountLauncherScreen(
            pages = initialPages,
            homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            nextWidgetLabel = { "Fallback Widget" },
        )

        composeTestRule.onNodeWithTag("pager_dot_1").performClick()
        composeTestRule.waitForIdle()

        // Open action sheet for page_2
        longPressEmptyArea("page_2")
        composeTestRule.onNodeWithText("Add App").assertIsDisplayed()

        // Delete page_2 while its action sheet is open and pager is on index 1
        val shrunkPages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val shrunkTheme = uiStateHolder.value.activeTheme.copy(pages = shrunkPages)
        composeTestRule.runOnIdle {
            uiStateHolder.value = uiStateHolder.value.copy(
                themeConfig = LauncherThemeConfig(compactTheme = shrunkTheme, expandedTheme = shrunkTheme),
            )
        }
        composeTestRule.waitForIdle()

        // Stale sheet should auto-dismiss cleanly without crashing
        composeTestRule.onNodeWithText("Add App").assertDoesNotExist()

        // Adding with a stale/deleted pageId should fall back safely to main_hub
        val stalePageId = "deleted_page_99"
        val fallbackPageId = resolveTargetWidgetHubPageId(
            candidatePageId = stalePageId,
            themeConfig = uiStateHolder.value.themeConfig,
            isExpandedLayout = false,
        )
        assertEquals(LauncherTheme.MAIN_HUB_PAGE_ID, fallbackPageId)

        val fallbackApp = defaultTestApps().first()
        runBlocking {
            homeGridRepository.addAppOrShortcut(
                packageOrKey = fallbackApp.appKey,
                isShortcut = false,
                pageId = fallbackPageId!!,
                columns = 4,
                baseRows = 5,
            )
            val widgetId = nextWidgetId++
            widgetLabels[widgetId] = "Fallback Widget"
            homeGridRepository.addSingleWidget(
                appWidgetId = widgetId,
                pageId = fallbackPageId,
                spanX = 2,
                spanY = 2,
                columns = 4,
                baseRows = 5,
            )
        }
        composeTestRule.runOnIdle {
            refreshGridState(uiStateHolder)
        }
        composeTestRule.onNodeWithTag("pager_dot_0").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(
            hasText(fallbackApp.label) and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Fallback Widget • Long-press to manage") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        assertNotNull(uiStateHolder.value.homeGridItems.firstOrNull { it.pageId == LauncherTheme.MAIN_HUB_PAGE_ID })
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xxhdpi")
    fun expandedLayout_addAppAndWidget_toPage2_whenAppListPrecedesWidgetPages() {
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = "page_2", pageType = LauncherPageType.WIDGET_HUB, title = "Page 2"),
        )
        mountLauncherScreen(
            pages = pages,
            homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            isExpandedLayout = true,
            windowSize = DpSize(840.dp, 900.dp),
            nextWidgetLabel = { "News Feed" },
        )

        // In Expanded mode, widgetHubPages are [main_hub (0), page_2 (1)]
        navigateToPagerDot(1, "page_2")

        longPressEmptyArea("page_2")
        clickSheetAction("Add App")
        waitForTextExists("Add App to Page 2")
        clickSheetAction("Browser")

        longPressEmptyArea("page_2")
        clickSheetAction("Add Widget")

        waitForGridItemDisplayed("Browser", "page_2")
        composeTestRule.onNode(
            hasText("Browser") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertDoesNotExist()
        waitForGridItemDisplayed("News Feed • Long-press to manage", "page_2")
        composeTestRule.onNode(
            hasText("News Feed • Long-press to manage") and hasAnyAncestor(hasTestTag("home_grid_page_main_hub")),
            useUnmergedTree = true,
        ).assertDoesNotExist()

        assertEquals("page_2", recordedAppPageRequests.last())
        assertEquals("page_2", recordedWidgetRequests.last().second)
    }

    @Test
    fun openHomeFolder_hidesRenameHelperCopy_whileTitleTapStillRenames() {
        val apps = defaultTestApps()
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val folderId = runBlocking {
            val a = homeGridRepository.addAppOrShortcut(apps[0].appKey, false, LauncherTheme.MAIN_HUB_PAGE_ID, 0, 0)
            val b = homeGridRepository.addAppOrShortcut(apps[1].appKey, false, LauncherTheme.MAIN_HUB_PAGE_ID, 1, 0)
            homeGridRepository.mergeItemsIntoFolder(a.id, b.id, defaultName = "Work")!!
        }
        val uiStateHolder = mountLauncherScreen(pages = pages)
        composeTestRule.runOnIdle { refreshGridState(uiStateHolder) }
        composeTestRule.waitForIdle()

        // Tap folder on Home grid to open overlay
        composeTestRule.onNodeWithTag("grid_item_folder_$folderId").performTouchInput { click() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_folder_overlay_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tap title to rename", substring = true).assertDoesNotExist()
        composeTestRule.onNode(
            hasText("Work") and hasAnyAncestor(hasTestTag("home_folder_overlay_card")),
            useUnmergedTree = true,
        ).assertIsDisplayed()

        // Tapping the title itself still enters inline rename mode
        composeTestRule.onNode(
            hasText("Work") and hasAnyAncestor(hasTestTag("home_folder_overlay_card")),
            useUnmergedTree = true,
        ).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Save folder name").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Work").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun dragAppOutOfOpenFolder_closesFolderKeepsDragActive_andAutoUnwrapsOnOpenCellDrop() {
        val apps = defaultTestApps()
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val folderId = runBlocking {
            val a = homeGridRepository.addAppOrShortcut(apps[0].appKey, false, LauncherTheme.MAIN_HUB_PAGE_ID, 0, 0)
            val b = homeGridRepository.addAppOrShortcut(apps[1].appKey, false, LauncherTheme.MAIN_HUB_PAGE_ID, 1, 0)
            homeGridRepository.mergeItemsIntoFolder(a.id, b.id, defaultName = "Media")!!
        }
        val uiStateHolder = mountLauncherScreen(pages = pages)
        composeTestRule.runOnIdle { refreshGridState(uiStateHolder) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("grid_item_folder_$folderId").performTouchInput { click() }
        composeTestRule.waitForIdle()

        val cardBounds = composeTestRule.onNodeWithTag("home_folder_overlay_card").getUnclippedBoundsInRoot()
        val tileBounds = composeTestRule.onNodeWithTag("folder_app_${apps[0].appKey}", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val gridBounds = composeTestRule.onNodeWithTag("home_grid_page_main_hub").getUnclippedBoundsInRoot()

        val density = composeTestRule.density
        val startPx = with(density) { Offset((tileBounds.left + tileBounds.right).toPx() / 2f, (tileBounds.top + tileBounds.bottom).toPx() / 2f) }
        val outsidePx = with(density) {
            Offset(
                ((gridBounds.left + gridBounds.right).toPx()) * 0.625f,
                cardBounds.bottom.toPx() + 48.dp.toPx(),
            )
        }

        // Long-press, drag out beyond folder card + 12dp buffer, wait past close animation, then release on open cell
        composeTestRule.onRoot().performTouchInput {
            down(startPx)
            advanceEventTime(650L)
            moveTo(startPx + Offset(0f, 30f))
            advanceEventTime(50L)
            moveTo(outsidePx)
            advanceEventTime(400L)
            up()
        }
        composeTestRule.waitForIdle()

        // Source folder should have auto-unwrapped into 2 standalone apps
        val items = runBlocking { homeGridRepository.observeGridItems().first() }
        assertEquals(2, items.size)
        assertTrue(items.all { it.itemType == HomeGridItemType.APP })
        val extracted = items.first { it.packageOrStackId == apps[0].appKey }
        val remaining = items.first { it.packageOrStackId == apps[1].appKey }
        assertEquals(1, remaining.cellX)
        assertEquals(0, remaining.cellY)
        assertTrue(extracted.cellX != remaining.cellX || extracted.cellY != remaining.cellY)
    }

    @Test
    fun dragAppOutOfOpenFolder_droppedOutOfBounds_snapsBackInsideOriginalFolder() {
        val apps = defaultTestApps()
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val folderId = runBlocking {
            val a = homeGridRepository.addAppOrShortcut(apps[0].appKey, false, LauncherTheme.MAIN_HUB_PAGE_ID, 0, 0)
            val b = homeGridRepository.addAppOrShortcut(apps[1].appKey, false, LauncherTheme.MAIN_HUB_PAGE_ID, 1, 0)
            homeGridRepository.mergeItemsIntoFolder(a.id, b.id, defaultName = "Keep")!!
        }
        val uiStateHolder = mountLauncherScreen(pages = pages)
        composeTestRule.runOnIdle { refreshGridState(uiStateHolder) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("grid_item_folder_$folderId").performTouchInput { click() }
        composeTestRule.waitForIdle()

        val tileBounds = composeTestRule.onNodeWithTag("folder_app_${apps[0].appKey}", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val startPx = with(composeTestRule.density) {
            Offset((tileBounds.left + tileBounds.right).toPx() / 2f, (tileBounds.top + tileBounds.bottom).toPx() / 2f)
        }
        // Release far above the Home grid (out of bounds)
        val outOfBoundsPx = Offset(startPx.x, 8f)

        composeTestRule.onRoot().performTouchInput {
            down(startPx)
            advanceEventTime(650L)
            moveTo(startPx + Offset(0f, -30f))
            advanceEventTime(50L)
            moveTo(outOfBoundsPx)
            advanceEventTime(200L)
            up()
        }
        composeTestRule.waitForIdle()

        val items = runBlocking { homeGridRepository.observeGridItems().first() }
        assertEquals(1, items.size)
        assertEquals(HomeGridItemType.HOME_FOLDER, items.single().itemType)
        assertEquals(2, runBlocking { database.homeFolderDao().getFolderItems(folderId).size })
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xxhdpi")
    fun dragFromAppListOntoExistingHomeApp_createsFolderAtTargetCell() {
        val apps = defaultTestApps()
        val pages = listOf(
            LauncherPage(pageId = LauncherTheme.MAIN_HUB_PAGE_ID, pageType = LauncherPageType.WIDGET_HUB, title = "Page 1"),
            LauncherPage(pageId = LauncherTheme.APP_LIST_PAGE_ID, pageType = LauncherPageType.APP_LIST, title = "App List"),
        )
        val targetHomeApp = runBlocking {
            homeGridRepository.addAppOrShortcut(
                packageOrKey = apps[0].appKey,
                isShortcut = false,
                pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
                preferredCellX = 1,
                preferredCellY = 1,
            )
        }
        val uiStateHolder = mountLauncherScreen(
            pages = pages,
            homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            isExpandedLayout = true,
            windowSize = DpSize(840.dp, 900.dp),
        )
        composeTestRule.runOnIdle { refreshGridState(uiStateHolder) }
        composeTestRule.waitForIdle()

        val sourceBounds = composeTestRule.onNodeWithText(apps[2].label).getUnclippedBoundsInRoot()
        val targetBounds = composeTestRule.onNodeWithTag("grid_item_${targetHomeApp.id}").getUnclippedBoundsInRoot()

        val density = composeTestRule.density
        val startPx = with(density) {
            Offset((sourceBounds.left + sourceBounds.right).toPx() / 2f, (sourceBounds.top + sourceBounds.bottom).toPx() / 2f)
        }
        val targetCenterPx = with(density) {
            Offset((targetBounds.left + targetBounds.right).toPx() / 2f, (targetBounds.top + targetBounds.bottom).toPx() / 2f)
        }

        composeTestRule.onRoot().performTouchInput {
            down(startPx)
            advanceEventTime(650L)
            moveTo(startPx + Offset(-40f, 0f))
            advanceEventTime(50L)
            moveTo(targetCenterPx)
            advanceEventTime(100L)
            up()
        }
        composeTestRule.waitForIdle()

        val gridItems = runBlocking { homeGridRepository.observeGridItems().first() }
        assertEquals(1, gridItems.size)
        val folderGridItem = gridItems.single()
        assertEquals(HomeGridItemType.HOME_FOLDER, folderGridItem.itemType)
        assertEquals(1, folderGridItem.cellX)
        assertEquals(1, folderGridItem.cellY)

        val folderItems = runBlocking {
            database.homeFolderDao().getFolderItems(folderGridItem.packageOrStackId).sortedBy { it.sortOrder }
        }
        assertEquals(
            listOf(apps[0].appKey, apps[2].appKey),
            folderItems.map { it.packageOrKey },
        )
    }
}
