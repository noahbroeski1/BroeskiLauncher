package com.broeski.launcher.ui

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.broeski.launcher.data.local.LauncherDatabase
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherPageType
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.LauncherThemeConfig
import com.broeski.launcher.data.repository.RoomHomeGridRepository
import com.broeski.launcher.data.repository.RoomWidgetStackRepository
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.screen.settings.PageManagerSubScreen
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h915dp-xxhdpi")
class PageManagerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: LauncherDatabase
    private lateinit var homeGridRepository: RoomHomeGridRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val widgetHost = LauncherWidgetHost(context)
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

    private fun initialThreePageTheme(): LauncherTheme = LauncherTheme(
        pages = listOf(
            LauncherPage(
                pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
                pageType = LauncherPageType.WIDGET_HUB,
                title = "Page 1",
            ),
            LauncherPage(
                pageId = "page_2",
                pageType = LauncherPageType.WIDGET_HUB,
                title = "Page 2",
            ),
            LauncherPage(
                pageId = LauncherTheme.APP_LIST_PAGE_ID,
                pageType = LauncherPageType.APP_LIST,
                title = "App List",
            ),
        ),
        homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
    ).sanitized()

    @Test
    fun reorderPages_preservesGridItemPageIdsUpdatesDefaultLabelsWithoutRenamingAppListAndKeepsHomePageId() = runBlocking {
        homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.notes",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
        )
        homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.camera",
            isShortcut = false,
            pageId = "page_2",
        )

        val initialTheme = initialThreePageTheme()
        // Reorder [main_hub (Page 1), page_2 (Page 2), app_list (App List)] -> [app_list, page_2, main_hub]
        val reordered = initialTheme
            .movePage(LauncherTheme.APP_LIST_PAGE_ID, moveEarlier = true)
            .movePage(LauncherTheme.APP_LIST_PAGE_ID, moveEarlier = true)
            .movePage("page_2", moveEarlier = true)

        assertEquals(
            listOf(LauncherTheme.APP_LIST_PAGE_ID, "page_2", LauncherTheme.MAIN_HUB_PAGE_ID),
            reordered.pages.map { it.pageId },
        )

        // Sequential default display labels update without renaming App List
        val appListPage = reordered.pages.first { it.pageId == LauncherTheme.APP_LIST_PAGE_ID }
        val page2MovedFirst = reordered.pages.first { it.pageId == "page_2" }
        val mainHubMovedLast = reordered.pages.first { it.pageId == LauncherTheme.MAIN_HUB_PAGE_ID }
        assertEquals("App List", reordered.displayTitleFor(appListPage))
        assertEquals("Page 1", reordered.displayTitleFor(page2MovedFirst))
        assertEquals("Page 2", reordered.displayTitleFor(mainHubMovedLast))

        // homePageId follows the designated page regardless of index
        assertEquals(LauncherTheme.MAIN_HUB_PAGE_ID, reordered.homePageId)
        assertEquals(2, reordered.homePageIndex)

        // Reassign homePageId to page_2 and move it to index 0
        val reassigned = reordered
            .withHomePage("page_2")
            .movePage("page_2", moveEarlier = true)
        assertEquals("page_2", reassigned.homePageId)
        assertEquals(0, reassigned.homePageIndex)

        // Existing HomeGridItem pageId associations stay intact
        val storedItems = homeGridRepository.observeGridItems().first()
        val notesItem = storedItems.first { it.packageOrStackId == "com.example.notes" }
        val cameraItem = storedItems.first { it.packageOrStackId == "com.example.camera" }
        assertEquals(LauncherTheme.MAIN_HUB_PAGE_ID, notesItem.pageId)
        assertEquals("page_2", cameraItem.pageId)
    }

    @Test
    fun deletePage_blocksAppListAndLastRemainingPage() {
        val theme = initialThreePageTheme()

        // APP_LIST cannot be deleted
        assertFalse(theme.canDeletePage(LauncherTheme.APP_LIST_PAGE_ID))
        assertEquals(theme.pages, theme.deletePage(LauncherTheme.APP_LIST_PAGE_ID).pages)

        // Regular pages can be deleted down to the last remaining page
        assertTrue(theme.canDeletePage("page_2"))
        val afterDeletePage2 = theme.deletePage("page_2")
        assertEquals(
            listOf(LauncherTheme.MAIN_HUB_PAGE_ID, LauncherTheme.APP_LIST_PAGE_ID),
            afterDeletePage2.pages.map { it.pageId },
        )

        val afterDeleteMainHub = afterDeletePage2.deletePage(LauncherTheme.MAIN_HUB_PAGE_ID)
        assertEquals(listOf(LauncherTheme.APP_LIST_PAGE_ID), afterDeleteMainHub.pages.map { it.pageId })
        assertFalse(afterDeleteMainHub.canDeletePage(LauncherTheme.APP_LIST_PAGE_ID))
        assertEquals(
            listOf(LauncherTheme.APP_LIST_PAGE_ID),
            afterDeleteMainHub.deletePage(LauncherTheme.APP_LIST_PAGE_ID).pages.map { it.pageId },
        )

        // Unsanitized single widget page edge case is also blocked from deletion
        val singleWidgetPageTheme = LauncherTheme(
            pages = listOf(
                LauncherPage(
                    pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
                    pageType = LauncherPageType.WIDGET_HUB,
                    title = "Page 1",
                ),
            ),
            homePageId = LauncherTheme.MAIN_HUB_PAGE_ID,
        )
        assertFalse(singleWidgetPageTheme.canDeletePage(LauncherTheme.MAIN_HUB_PAGE_ID))
        assertEquals(1, singleWidgetPageTheme.deletePage(LauncherTheme.MAIN_HUB_PAGE_ID).pages.size)
    }

    @Test
    fun pageManagerSubScreen_uiReorderHomeAssignmentAndDeleteGuards() {
        val initialTheme = initialThreePageTheme()
        val uiStateHolder = mutableStateOf(
            LauncherUiState(
                isLoading = false,
                themeConfig = LauncherThemeConfig(
                    compactTheme = initialTheme,
                    expandedTheme = initialTheme,
                ),
                isThemeLoaded = true,
            ),
        )

        fun updateTheme(transform: (LauncherTheme) -> LauncherTheme) {
            val updated = transform(uiStateHolder.value.editingTheme)
            uiStateHolder.value = uiStateHolder.value.copy(
                themeConfig = LauncherThemeConfig(
                    compactTheme = updated,
                    expandedTheme = updated,
                ),
            )
        }

        composeTestRule.setContent {
            BroeskiLauncherTheme(darkTheme = true, dynamicColor = false) {
                PageManagerSubScreen(
                    uiState = uiStateHolder.value,
                    onSelectEditingLayoutTarget = {},
                    onSetHomePage = { pageId -> updateTheme { it.withHomePage(pageId) } },
                    onAddPage = {},
                    onDeletePage = { pageId -> updateTheme { it.deletePage(pageId) } },
                    onMovePage = { pageId, moveEarlier -> updateTheme { it.movePage(pageId, moveEarlier) } },
                    onRenamePage = { _, _ -> },
                )
            }
        }

        // Reorder [Page 1, Page 2, App List] -> [App List, Page 2, Page 1]
        composeTestRule.onNodeWithTag("page_move_up_${LauncherTheme.APP_LIST_PAGE_ID}").performClick()
        composeTestRule.onNodeWithTag("page_move_up_${LauncherTheme.APP_LIST_PAGE_ID}").performClick()
        composeTestRule.onNodeWithTag("page_move_up_page_2").performClick()

        assertEquals(
            listOf(LauncherTheme.APP_LIST_PAGE_ID, "page_2", LauncherTheme.MAIN_HUB_PAGE_ID),
            uiStateHolder.value.editingTheme.pages.map { it.pageId },
        )
        composeTestRule.onNode(
            hasText("App List") and hasAnyAncestor(hasTestTag("page_row_${LauncherTheme.APP_LIST_PAGE_ID}")),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Page 1") and hasAnyAncestor(hasTestTag("page_row_page_2")),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Page 2") and hasAnyAncestor(hasTestTag("page_row_${LauncherTheme.MAIN_HUB_PAGE_ID}")),
            useUnmergedTree = true,
        ).assertIsDisplayed()

        // Set page_2 (currently labeled "Page 1") as Home
        composeTestRule.onNodeWithTag("page_set_home_page_2").performClick()
        assertEquals("page_2", uiStateHolder.value.editingTheme.homePageId)
        composeTestRule.onNodeWithText("Home: Page 1 • 2 Pages + 1 App List").assertIsDisplayed()

        // App List delete button is disabled
        composeTestRule.onNodeWithTag("page_delete_${LauncherTheme.APP_LIST_PAGE_ID}").assertIsNotEnabled()

        // Delete both regular pages; App List stays as last remaining page with delete disabled
        composeTestRule.onNodeWithTag("page_delete_page_2").performClick()
        composeTestRule.onNodeWithTag("page_delete_${LauncherTheme.MAIN_HUB_PAGE_ID}").performClick()
        assertEquals(
            listOf(LauncherTheme.APP_LIST_PAGE_ID),
            uiStateHolder.value.editingTheme.pages.map { it.pageId },
        )
        composeTestRule.onNodeWithTag("page_delete_${LauncherTheme.APP_LIST_PAGE_ID}").assertIsNotEnabled()
    }
}
