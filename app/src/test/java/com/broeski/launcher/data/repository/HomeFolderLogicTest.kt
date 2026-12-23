package com.broeski.launcher.data.repository

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.broeski.launcher.data.local.LauncherDatabase
import com.broeski.launcher.data.model.HomeFolderEntity
import com.broeski.launcher.data.model.HomeFolderItemEntity
import com.broeski.launcher.data.model.HomeGridItem
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.system.LauncherWidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class HomeFolderLogicTest {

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

    @Test
    fun mergeTwoStandaloneApps_createsHomeFolderAtTargetCoordinates() = runBlocking {
        val appA = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.a/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 0,
            preferredCellY = 1,
        )
        val appB = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.b/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 2,
            preferredCellY = 3,
        )

        val folderId = homeGridRepository.mergeItemsIntoFolder(
            draggedItemId = appA.id,
            targetItemId = appB.id,
            defaultName = "Social",
        )

        assertNotNull(folderId)
        val gridItems = homeGridRepository.observeGridItems().first()
        assertEquals(1, gridItems.size)
        val folderGridItem = gridItems.single()
        assertEquals(HomeGridItemType.HOME_FOLDER, folderGridItem.itemType)
        assertEquals(folderId, folderGridItem.packageOrStackId)
        assertEquals(LauncherTheme.MAIN_HUB_PAGE_ID, folderGridItem.pageId)
        assertEquals(2, folderGridItem.cellX)
        assertEquals(3, folderGridItem.cellY)
        assertEquals(1, folderGridItem.spanX)
        assertEquals(1, folderGridItem.spanY)

        assertNull(database.homeGridDao().getItemById(appA.id))
        assertNull(database.homeGridDao().getItemById(appB.id))

        val folderWithItems = database.homeFolderDao().getFolderWithItems(folderId!!)
        assertNotNull(folderWithItems)
        assertEquals("Social", folderWithItems!!.folder.name)
        val sortedItems = folderWithItems.items.sortedBy { it.sortOrder }
        assertEquals(
            listOf(appB.packageOrStackId, appA.packageOrStackId),
            sortedItems.map { it.packageOrKey },
        )
        assertEquals(listOf(0, 1), sortedItems.map { it.sortOrder })
    }

    @Test
    fun dropThirdAppIntoExistingFolder_appendsItemAndRemovesStandaloneGridEntry() = runBlocking {
        val appA = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.a/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 0,
            preferredCellY = 0,
        )
        val appB = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.b/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 1,
            preferredCellY = 2,
        )
        val folderId = homeGridRepository.mergeItemsIntoFolder(
            draggedItemId = appA.id,
            targetItemId = appB.id,
            defaultName = "Apps",
        )!!
        val folderGridItem = database.homeGridDao().getItemByStackId(folderId)!!

        val appC = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.c/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 3,
            preferredCellY = 0,
        )

        val resultFolderId = homeGridRepository.mergeItemsIntoFolder(
            draggedItemId = appC.id,
            targetItemId = folderGridItem.id,
        )

        assertEquals(folderId, resultFolderId)
        assertNull(database.homeGridDao().getItemById(appC.id))

        val gridItems = homeGridRepository.observeGridItems().first()
        assertEquals(1, gridItems.size)
        val updatedFolderGridItem = gridItems.single()
        assertEquals(folderGridItem.id, updatedFolderGridItem.id)
        assertEquals(1, updatedFolderGridItem.cellX)
        assertEquals(2, updatedFolderGridItem.cellY)

        val folderItems = database.homeFolderDao().getFolderItems(folderId).sortedBy { it.sortOrder }
        assertEquals(
            listOf(appB.packageOrStackId, appA.packageOrStackId, appC.packageOrStackId),
            folderItems.map { it.packageOrKey },
        )
        assertEquals(listOf(0, 1, 2), folderItems.map { it.sortOrder })
    }

    @Test
    fun removeItemsFromFolder_twoToOneAutoDissolvesAndRestoresStandaloneAppAtSameCell() = runBlocking {
        val appA = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.a/.MainActivity",
            isShortcut = false,
            pageId = "page_2",
            preferredCellX = 0,
            preferredCellY = 0,
        )
        val appB = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.b/.MainActivity",
            isShortcut = false,
            pageId = "page_2",
            preferredCellX = 2,
            preferredCellY = 4,
        )
        val appC = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.c/.MainActivity",
            isShortcut = false,
            pageId = "page_2",
            preferredCellX = 3,
            preferredCellY = 1,
        )

        val folderId = homeGridRepository.mergeItemsIntoFolder(appA.id, appB.id)!!
        val folderGridItem = database.homeGridDao().getItemByStackId(folderId)!!
        homeGridRepository.mergeItemsIntoFolder(appC.id, folderGridItem.id)

        // Drop 3 -> 2: folder stays intact and sortOrder reindexes to [0, 1]
        homeGridRepository.removeItemFromHomeFolder(folderId, appB.packageOrStackId)
        val afterFirstRemoval = database.homeFolderDao().getFolderWithItems(folderId)
        assertNotNull(afterFirstRemoval)
        assertEquals(listOf(0, 1), afterFirstRemoval!!.items.sortedBy { it.sortOrder }.map { it.sortOrder })
        assertEquals(
            listOf(appA.packageOrStackId, appC.packageOrStackId),
            afterFirstRemoval.items.sortedBy { it.sortOrder }.map { it.packageOrKey },
        )

        // Drop 2 -> 1: folder auto-dissolves and restores sole remaining APP at (2, 4) on page_2
        homeGridRepository.removeItemFromHomeFolder(folderId, appA.packageOrStackId)
        assertNull(database.homeFolderDao().getFolderWithItems(folderId))

        val remainingGridItems = homeGridRepository.observeGridItems().first()
        assertEquals(1, remainingGridItems.size)
        val restored = remainingGridItems.single()
        assertEquals(HomeGridItemType.APP, restored.itemType)
        assertEquals(appC.packageOrStackId, restored.packageOrStackId)
        assertEquals("page_2", restored.pageId)
        assertEquals(2, restored.cellX)
        assertEquals(4, restored.cellY)
        assertEquals(1, restored.spanX)
        assertEquals(1, restored.spanY)
    }

    @Test
    fun dropFolderToZeroItems_deletesFolderAndGridEntryCleanly() = runBlocking {
        // Path A: prune all missing items from a 2-item folder -> 0 items
        val appA = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.a/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 0,
            preferredCellY = 0,
        )
        val appB = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.b/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 1,
            preferredCellY = 1,
        )
        val folderIdA = homeGridRepository.mergeItemsIntoFolder(appA.id, appB.id)!!

        homeGridRepository.pruneMissingFolderItems(validKeys = emptySet())

        assertNull(database.homeFolderDao().getFolderWithItems(folderIdA))
        assertTrue(database.homeFolderDao().getAllFoldersWithItems().isEmpty())
        assertTrue(homeGridRepository.observeGridItems().first().isEmpty())

        // Path B: remove sole remaining item from a 1-item folder -> 0 items
        val folderIdB = "hfolder_single_item"
        val soleKey = "com.example.only/.MainActivity"
        database.homeFolderDao().upsertFolder(HomeFolderEntity(folderId = folderIdB, name = "Temp"))
        database.homeFolderDao().upsertFolderItem(
            HomeFolderItemEntity(
                folderId = folderIdB,
                packageOrKey = soleKey,
                isShortcut = false,
                sortOrder = 0,
            ),
        )
        database.homeGridDao().upsertItem(
            HomeGridItem(
                id = "folder_$folderIdB",
                pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
                itemType = HomeGridItemType.HOME_FOLDER,
                packageOrStackId = folderIdB,
                cellX = 2,
                cellY = 2,
            ),
        )

        homeGridRepository.removeItemFromHomeFolder(folderIdB, soleKey)

        assertNull(database.homeFolderDao().getFolderWithItems(folderIdB))
        assertTrue(database.homeFolderDao().getFolderItems(folderIdB).isEmpty())
        assertTrue(homeGridRepository.observeGridItems().first().isEmpty())
    }

    @Test
    fun widgetsAndWidgetStacks_areRejectedFromMergingIntoFolders() = runBlocking {
        val appA = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.a/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 0,
            preferredCellY = 0,
        )
        val appC = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.c/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 1,
            preferredCellY = 0,
        )
        val appD = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.d/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 2,
            preferredCellY = 0,
        )
        val folderId = homeGridRepository.mergeItemsIntoFolder(appC.id, appD.id)!!
        val folderGridItem = database.homeGridDao().getItemByStackId(folderId)!!

        val singleWidget = homeGridRepository.addSingleWidget(
            appWidgetId = 101,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 0,
            preferredCellY = 1,
            spanX = 2,
            spanY = 2,
        )
        val stackSeedWidget = homeGridRepository.addSingleWidget(
            appWidgetId = 102,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 2,
            preferredCellY = 1,
            spanX = 2,
            spanY = 2,
        )
        assertNotNull(homeGridRepository.promoteWidgetToStack(stackSeedWidget.id, newAppWidgetId = 103))
        val widgetStackItem = database.homeGridDao().getItemById(stackSeedWidget.id)!!
        assertEquals(HomeGridItemType.WIDGET_STACK, widgetStackItem.itemType)

        val beforeGrid = homeGridRepository.observeGridItems().first()
        val beforeFolderItems = database.homeFolderDao().getFolderItems(folderId).sortedBy { it.sortOrder }

        // All 6 invalid widget/stack merge combinations must be rejected
        assertNull(homeGridRepository.mergeItemsIntoFolder(singleWidget.id, appA.id))
        assertNull(homeGridRepository.mergeItemsIntoFolder(appA.id, singleWidget.id))
        assertNull(homeGridRepository.mergeItemsIntoFolder(singleWidget.id, folderGridItem.id))
        assertNull(homeGridRepository.mergeItemsIntoFolder(widgetStackItem.id, appA.id))
        assertNull(homeGridRepository.mergeItemsIntoFolder(appA.id, widgetStackItem.id))
        assertNull(homeGridRepository.mergeItemsIntoFolder(widgetStackItem.id, folderGridItem.id))

        val afterGrid = homeGridRepository.observeGridItems().first()
        val afterFolderItems = database.homeFolderDao().getFolderItems(folderId).sortedBy { it.sortOrder }
        assertEquals(beforeGrid, afterGrid)
        assertEquals(beforeFolderItems, afterFolderItems)
    }

    @Test
    fun mergeExternalAppWithStandaloneApp_createsFolderAtTargetWithTargetFirst() = runBlocking {
        val targetApp = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.target/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 1,
            preferredCellY = 2,
        )

        val folderId = homeGridRepository.mergeExternalAppWithGridItem(
            packageOrKey = "com.example.dragged/.MainActivity",
            isShortcut = false,
            targetItemId = targetApp.id,
            defaultName = "Folder",
        )

        assertNotNull(folderId)
        assertNull(database.homeGridDao().getItemById(targetApp.id))

        val gridItems = homeGridRepository.observeGridItems().first()
        assertEquals(1, gridItems.size)
        val folderGridItem = gridItems.single()
        assertEquals(HomeGridItemType.HOME_FOLDER, folderGridItem.itemType)
        assertEquals(folderId, folderGridItem.packageOrStackId)
        assertEquals(1, folderGridItem.cellX)
        assertEquals(2, folderGridItem.cellY)

        val folderItems = database.homeFolderDao().getFolderItems(folderId!!).sortedBy { it.sortOrder }
        assertEquals(
            listOf("com.example.target/.MainActivity", "com.example.dragged/.MainActivity"),
            folderItems.map { it.packageOrKey },
        )
        assertEquals(listOf(0, 1), folderItems.map { it.sortOrder })

        // Same-key merge is rejected
        val secondTarget = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.same/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 0,
            preferredCellY = 0,
        )
        assertNull(
            homeGridRepository.mergeExternalAppWithGridItem(
                packageOrKey = "com.example.same/.MainActivity",
                isShortcut = false,
                targetItemId = secondTarget.id,
            ),
        )
    }

    @Test
    fun mergeExternalAppWithExistingFolder_appendsAndDeduplicates() = runBlocking {
        val appA = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.a/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 0,
            preferredCellY = 0,
        )
        val appB = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.b/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 1,
            preferredCellY = 1,
        )
        val folderId = homeGridRepository.mergeItemsIntoFolder(appA.id, appB.id)!!
        val folderGridItem = database.homeGridDao().getItemByStackId(folderId)!!

        val appendedFolderId = homeGridRepository.mergeExternalAppWithGridItem(
            packageOrKey = "com.example.c/.MainActivity",
            isShortcut = false,
            targetItemId = folderGridItem.id,
        )
        assertEquals(folderId, appendedFolderId)

        // Re-adding duplicate does not duplicate the row
        homeGridRepository.mergeExternalAppWithGridItem(
            packageOrKey = "com.example.c/.MainActivity",
            isShortcut = false,
            targetItemId = folderGridItem.id,
        )

        val folderItems = database.homeFolderDao().getFolderItems(folderId).sortedBy { it.sortOrder }
        assertEquals(
            listOf(
                "com.example.b/.MainActivity",
                "com.example.a/.MainActivity",
                "com.example.c/.MainActivity",
            ),
            folderItems.map { it.packageOrKey },
        )
        assertEquals(listOf(0, 1, 2), folderItems.map { it.sortOrder })
    }

    @Test
    fun extractItemFromTwoItemFolderOntoStandaloneApp_autoUnwrapsSourceAndCreatesNewFolder() = runBlocking {
        val appA = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.a/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 0,
            preferredCellY = 0,
        )
        val appB = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.b/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 1,
            preferredCellY = 1,
        )
        val targetApp = homeGridRepository.addAppOrShortcut(
            packageOrKey = "com.example.target/.MainActivity",
            isShortcut = false,
            pageId = LauncherTheme.MAIN_HUB_PAGE_ID,
            preferredCellX = 3,
            preferredCellY = 2,
        )
        val sourceFolderId = homeGridRepository.mergeItemsIntoFolder(appA.id, appB.id)!!

        val newFolderId = homeGridRepository.extractItemFromHomeFolderToMergeTarget(
            sourceFolderId = sourceFolderId,
            packageOrKey = appA.packageOrStackId,
            isShortcut = false,
            targetItemId = targetApp.id,
        )

        assertNotNull(newFolderId)
        assertNull(database.homeFolderDao().getFolderWithItems(sourceFolderId))
        assertNull(database.homeGridDao().getItemById(targetApp.id))

        val gridItems = homeGridRepository.observeGridItems().first()
        assertEquals(2, gridItems.size)
        val unwrapped = gridItems.first { it.itemType == HomeGridItemType.APP }
        assertEquals(appB.packageOrStackId, unwrapped.packageOrStackId)
        assertEquals(1, unwrapped.cellX)
        assertEquals(1, unwrapped.cellY)

        val newFolderItem = gridItems.first { it.itemType == HomeGridItemType.HOME_FOLDER }
        assertEquals(newFolderId, newFolderItem.packageOrStackId)
        assertEquals(3, newFolderItem.cellX)
        assertEquals(2, newFolderItem.cellY)

        val newFolderEntries = database.homeFolderDao().getFolderItems(newFolderId!!).sortedBy { it.sortOrder }
        assertEquals(
            listOf(targetApp.packageOrStackId, appA.packageOrStackId),
            newFolderEntries.map { it.packageOrKey },
        )
    }

    @Test
    fun extractItemFromFolderOntoAnotherFolder_movesItemAndRejectsSameFolder() = runBlocking {
        val appA = homeGridRepository.addAppOrShortcut("com.example.a/.MainActivity", false, LauncherTheme.MAIN_HUB_PAGE_ID, 0, 0)
        val appB = homeGridRepository.addAppOrShortcut("com.example.b/.MainActivity", false, LauncherTheme.MAIN_HUB_PAGE_ID, 1, 0)
        val appC = homeGridRepository.addAppOrShortcut("com.example.c/.MainActivity", false, LauncherTheme.MAIN_HUB_PAGE_ID, 2, 0)
        val appD = homeGridRepository.addAppOrShortcut("com.example.d/.MainActivity", false, LauncherTheme.MAIN_HUB_PAGE_ID, 3, 0)

        val sourceFolderId = homeGridRepository.mergeItemsIntoFolder(appA.id, appB.id)!!
        val sourceGridItem = database.homeGridDao().getItemByStackId(sourceFolderId)!!
        val targetFolderId = homeGridRepository.mergeItemsIntoFolder(appC.id, appD.id)!!
        val targetGridItem = database.homeGridDao().getItemByStackId(targetFolderId)!!

        // Dropping onto same source folder is rejected with no mutation
        assertNull(
            homeGridRepository.extractItemFromHomeFolderToMergeTarget(
                sourceFolderId = sourceFolderId,
                packageOrKey = appA.packageOrStackId,
                isShortcut = false,
                targetItemId = sourceGridItem.id,
            ),
        )
        assertEquals(2, database.homeFolderDao().getFolderItems(sourceFolderId).size)

        // Dropping onto another folder auto-unwraps source and appends to target
        val result = homeGridRepository.extractItemFromHomeFolderToMergeTarget(
            sourceFolderId = sourceFolderId,
            packageOrKey = appA.packageOrStackId,
            isShortcut = false,
            targetItemId = targetGridItem.id,
        )
        assertEquals(targetFolderId, result)
        assertNull(database.homeFolderDao().getFolderWithItems(sourceFolderId))

        val targetEntries = database.homeFolderDao().getFolderItems(targetFolderId).sortedBy { it.sortOrder }
        assertEquals(
            listOf(appD.packageOrStackId, appC.packageOrStackId, appA.packageOrStackId),
            targetEntries.map { it.packageOrKey },
        )
    }
}
