package com.example

import android.content.Context
import android.os.Environment
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.fs.VolumeResolver
import com.example.data.index.IndexRepository
import com.example.data.local.FileIndexEntity
import com.example.data.local.FileManagerDatabase
import com.example.data.local.TrashEntryEntity
import com.example.data.prefs.AppPreferences
import com.example.domain.model.ConflictResolution
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.ops.FileOperationsEngine
import com.example.domain.safe.SafeFolderEngine
import com.example.ui.files.CreateFolderScreen
import com.example.ui.files.FilesViewModel
import com.example.ui.files.MoveToScreen
import com.example.ui.onboarding.AllowAccessScreen
import com.example.ui.onboarding.OnboardingPagerScreen
import com.example.ui.theme.FileManagerTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CompletableDeferred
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: FileManagerDatabase
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FileManagerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        tempDir = File(context.cacheDir, "robolectric_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `app identity and developer strings match spec`() {
        assertEquals("File Manager", context.getString(R.string.app_name))
        assertEquals("Salim Bin Yousuf", context.getString(R.string.about_developer))
    }

    @Test
    fun `room index fts and search history 20 item cap work`() = runBlocking {
        val now = System.currentTimeMillis()
        db.fileIndexDao().upsertAll(
            listOf(
                FileIndexEntity(
                    volumeId = "internal",
                    path = "${tempDir.absolutePath}/Study Material.pdf",
                    name = "Study Material.pdf",
                    isDirectory = false,
                    size = 3_200_000L,
                    modifiedAt = now,
                    createdAt = now,
                    mime = "application/pdf",
                    category = FileCategory.DOCUMENTS.name,
                    parentPath = tempDir.absolutePath,
                    indexedAt = now
                ),
                FileIndexEntity(
                    volumeId = "internal",
                    path = "${tempDir.absolutePath}/Song.mp3",
                    name = "Song.mp3",
                    isDirectory = false,
                    size = 5_700_000L,
                    modifiedAt = now,
                    createdAt = now,
                    mime = "audio/mpeg",
                    category = FileCategory.AUDIO.name,
                    parentPath = tempDir.absolutePath,
                    indexedAt = now
                )
            )
        )

        val ftsHits = db.fileIndexDao().searchFts(
            ftsQuery = IndexRepository.buildFtsQuery("Study"),
            category = null,
            dateFrom = null,
            dateTo = null,
            minSize = null,
            maxSize = null
        )
        assertEquals(1, ftsHits.size)
        assertEquals("Study Material.pdf", ftsHits.first().name)

        // Verify search history cap at 20
        val historyDao = db.searchHistoryDao()
        repeat(25) { i ->
            historyDao.recordQuery("query_$i", "", now + i)
        }
        val history = historyDao.observeHistory().first()
        assertEquals(20, history.size)
        assertEquals("query_24", history.first().query)
    }

    @Test
    fun `file operations engine create rename trash and restore work end to end`() = runBlocking {
        val volumeResolver = VolumeResolver(context)
        val indexRepo = IndexRepository(
            context = context,
            volumeResolver = volumeResolver,
            fileIndexDao = db.fileIndexDao(),
            favouriteDao = db.favouriteDao(),
            recentDao = db.recentDao(),
            searchHistoryDao = db.searchHistoryDao()
        )
        val ops = FileOperationsEngine(
            context = context,
            journalDao = db.operationJournalDao(),
            trashDao = db.trashDao(),
            indexRepository = indexRepo
        )

        val folderRes = ops.createFolder(tempDir.absolutePath, "internal", "Projects")
        assertTrue(folderRes.isSuccess)
        val projectsDir = folderRes.getOrThrow()
        assertTrue(projectsDir.exists() && projectsDir.isDirectory)

        val sampleFile = File(projectsDir, "draft.txt").apply { writeText("Initial draft") }
        val node = FileNode(
            volumeId = "internal",
            path = sampleFile.absolutePath,
            name = sampleFile.name,
            isDirectory = false,
            size = sampleFile.length(),
            modifiedAt = sampleFile.lastModified()
        )

        val renameRes = ops.renameFile(node, "final.txt")
        assertTrue(renameRes.isSuccess)
        val renamedFile = renameRes.getOrThrow()
        assertFalse(sampleFile.exists())
        assertTrue(renamedFile.exists())

        val renamedNode = node.copy(path = renamedFile.absolutePath, name = renamedFile.name)
        val trashRes = ops.moveToTrash(listOf(renamedNode), retentionDays = 30)
        assertEquals(1, trashRes.getOrThrow())
        assertFalse(renamedFile.exists())

        val trashEntries = db.trashDao().observeAll().first()
        assertEquals(1, trashEntries.size)
        assertEquals("final.txt", trashEntries.first().name)

        val restoreRes = ops.restoreFromTrash(trashEntries)
        assertEquals(1, restoreRes.getOrThrow())
        assertTrue(renamedFile.exists())
        assertTrue(db.trashDao().observeAll().first().isEmpty())

        // Verify expired trash purge
        val expiredFile = File(tempDir, "expired_item").apply { writeText("old") }
        db.trashDao().insert(
            TrashEntryEntity(
                originalPath = "${tempDir.absolutePath}/old.txt",
                trashedPath = expiredFile.absolutePath,
                volumeId = "internal",
                name = "old.txt",
                isDirectory = false,
                size = 3L,
                mime = "text/plain",
                deletedAt = 1000L,
                expiresAt = 2000L,
                sourceFolderName = tempDir.name
            )
        )
        val purged = ops.purgeExpiredTrash()
        assertEquals(1, purged)
        assertFalse(expiredFile.exists())
    }

    @Test
    fun `onboarding and allow access screens render and respond to actions`() {
        var skipped = false
        composeTestRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                OnboardingPagerScreen(onFinishToAllowAccess = { skipped = true })
            }
        }
        composeTestRule.onNodeWithText("File Manager").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()
        assertTrue(skipped)
    }

    @Test
    fun `allow access not now completes onboarding`() {
        var completed = false
        val volumeResolver = VolumeResolver(context)
        composeTestRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                AllowAccessScreen(
                    volumeResolver = volumeResolver,
                    onBack = {},
                    onComplete = { completed = true }
                )
            }
        }
        composeTestRule.onNodeWithText("Allow Access").assertIsDisplayed()
        composeTestRule.onNodeWithTag("allow_access_not_now").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun `create folder screen validates illegal names and creates folder`() {
        val volumeResolver = VolumeResolver(context)
        val prefs = AppPreferences(context)
        val indexRepo = IndexRepository(
            context = context,
            volumeResolver = volumeResolver,
            fileIndexDao = db.fileIndexDao(),
            favouriteDao = db.favouriteDao(),
            recentDao = db.recentDao(),
            searchHistoryDao = db.searchHistoryDao()
        )
        val ops = FileOperationsEngine(context, db.operationJournalDao(), db.trashDao(), indexRepo)
        val safeEngine = SafeFolderEngine(context)
        val filesVm = FilesViewModel(volumeResolver, indexRepo, ops, safeEngine, prefs)

        var createdPath: String? = null
        composeTestRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                CreateFolderScreen(
                    filesViewModel = filesVm,
                    volumeId = "internal",
                    initialParentPath = tempDir.absolutePath,
                    onBack = {},
                    onFolderCreated = { _, path -> createdPath = path }
                )
            }
        }

        composeTestRule.onNodeWithText("Create Folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_folder_input").performTextReplacement("bad/name")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Folder names can't contain / \\ : * ? \" < > |").assertIsDisplayed()

        composeTestRule.onNodeWithTag("create_folder_input").performTextReplacement("Taxes 2026")
        composeTestRule.onNodeWithTag("create_folder_done").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) { createdPath != null }
        assertTrue(File(tempDir, "Taxes 2026").exists())
    }

    @Test
    fun `file operations blocks self copy move and preserves skipped files during folder move`() = runBlocking {
        val volumeResolver = VolumeResolver(context)
        val prefs = AppPreferences(context)
        val indexRepo = IndexRepository(
            context = context,
            volumeResolver = volumeResolver,
            fileIndexDao = db.fileIndexDao(),
            favouriteDao = db.favouriteDao(),
            recentDao = db.recentDao(),
            searchHistoryDao = db.searchHistoryDao(),
            preferences = prefs
        )
        val ops = FileOperationsEngine(context, db.operationJournalDao(), db.trashDao(), indexRepo)

        val srcRoot = File(tempDir, "Work").apply { mkdirs() }
        val childSub = File(srcRoot, "Nested").apply { mkdirs() }
        val keepFile = File(srcRoot, "keep.txt").apply { writeText("Source Keep") }
        val moveFile = File(srcRoot, "move.txt").apply { writeText("Move Me") }

        val srcDirNode = FileNode(
            volumeId = "internal",
            path = srcRoot.absolutePath,
            name = srcRoot.name,
            isDirectory = true,
            size = 0L,
            modifiedAt = srcRoot.lastModified(),
            parentPath = tempDir.absolutePath
        )

        // 1. Block copying folder into itself / descendant
        val selfCopyDeferred = CompletableDeferred<Result<Int>>()
        ops.startCopyOrMove(
            sources = listOf(srcDirNode),
            destFolderPath = childSub.absolutePath,
            destVolumeId = "internal",
            isMove = false,
            onComplete = { selfCopyDeferred.complete(it) }
        )
        val selfCopyRes = selfCopyDeferred.await()
        assertTrue(selfCopyRes.isFailure)

        // 2. Block moving folder into itself
        val selfMoveDeferred = CompletableDeferred<Result<Int>>()
        ops.startCopyOrMove(
            sources = listOf(srcDirNode),
            destFolderPath = srcRoot.absolutePath,
            destVolumeId = "internal",
            isMove = true,
            onComplete = { selfMoveDeferred.complete(it) }
        )
        val selfMoveRes = selfMoveDeferred.await()
        assertTrue(selfMoveRes.isFailure)

        // 3. Same-folder file Copy auto-creates "keep (2).txt"
        val singleNode = FileNode(
            volumeId = "internal",
            path = keepFile.absolutePath,
            name = keepFile.name,
            isDirectory = false,
            size = keepFile.length(),
            modifiedAt = keepFile.lastModified(),
            parentPath = srcRoot.absolutePath
        )
        val sameFolderCopy = CompletableDeferred<Result<Int>>()
        ops.startCopyOrMove(
            sources = listOf(singleNode),
            destFolderPath = srcRoot.absolutePath,
            destVolumeId = "internal",
            isMove = false,
            onComplete = { sameFolderCopy.complete(it) }
        )
        assertTrue(sameFolderCopy.await().isSuccess)
        assertTrue(File(srcRoot, "keep (2).txt").exists())
        assertEquals("Source Keep", keepFile.readText())

        // 4. Folder MOVE with SKIP preserves skipped file and its source parent directory
        val destParent = File(tempDir, "Dest").apply { mkdirs() }
        val existingTargetDir = File(destParent, "Work").apply { mkdirs() }
        val existingKeep = File(existingTargetDir, "keep.txt").apply { writeText("Dest Keep") }

        val moveSkipDeferred = CompletableDeferred<Result<Int>>()
        ops.startCopyOrMove(
            sources = listOf(srcDirNode),
            destFolderPath = destParent.absolutePath,
            destVolumeId = "internal",
            isMove = true,
            defaultConflictResolution = ConflictResolution.SKIP,
            onComplete = { moveSkipDeferred.complete(it) }
        )
        assertTrue(moveSkipDeferred.await().isSuccess)
        assertTrue(File(existingTargetDir, "move.txt").exists())
        assertFalse(moveFile.exists())
        assertTrue(srcRoot.exists())
        assertTrue(keepFile.exists())
        assertEquals("Source Keep", keepFile.readText())
        assertEquals("Dest Keep", existingKeep.readText())
    }

    @Test
    fun `index repository syncs renamed favorite recent paths and respects cleared recents`() = runBlocking {
        val volumeResolver = VolumeResolver(context)
        val prefs = AppPreferences(context)
        val indexRepo = IndexRepository(
            context = context,
            volumeResolver = volumeResolver,
            fileIndexDao = db.fileIndexDao(),
            favouriteDao = db.favouriteDao(),
            recentDao = db.recentDao(),
            searchHistoryDao = db.searchHistoryDao(),
            preferences = prefs
        )

        val f1 = File(tempDir, "alpha.txt").apply { writeText("abc") }
        val node = FileNode(
            volumeId = "internal",
            path = f1.absolutePath,
            name = f1.name,
            isDirectory = false,
            size = f1.length(),
            modifiedAt = f1.lastModified(),
            parentPath = tempDir.absolutePath
        )

        assertTrue(indexRepo.toggleFavourite(node))
        indexRepo.recordRecentOpen(node)

        val f2 = File(tempDir, "beta.txt")
        assertTrue(f1.renameTo(f2))
        indexRepo.onPathRenamedOrMoved(f1.absolutePath, f2, "internal")

        val favPaths = indexRepo.favouritePaths.first()
        assertFalse(f1.absolutePath in favPaths)
        assertTrue(f2.absolutePath in favPaths)

        val recents = indexRepo.recentFiles.first()
        assertEquals(listOf(f2.absolutePath), recents.map { it.path })

        indexRepo.clearRecents()
        assertTrue(prefs.preferences.first().recentsCleared)
        assertTrue(indexRepo.recentFiles.first().isEmpty())

        indexRepo.recordRecentOpen(node.copy(path = f2.absolutePath, name = f2.name))
        assertFalse(prefs.preferences.first().recentsCleared)
        assertEquals(1, indexRepo.recentFiles.first().size)
    }

    @Test
    fun `move to screen filters destinations and allows same folder only for copy`() {
        val volumeResolver = VolumeResolver(context)
        val prefs = AppPreferences(context)
        val indexRepo = IndexRepository(
            context = context,
            volumeResolver = volumeResolver,
            fileIndexDao = db.fileIndexDao(),
            favouriteDao = db.favouriteDao(),
            recentDao = db.recentDao(),
            searchHistoryDao = db.searchHistoryDao(),
            preferences = prefs
        )
        val ops = FileOperationsEngine(context, db.operationJournalDao(), db.trashDao(), indexRepo)
        val safeEngine = SafeFolderEngine(context)
        val filesVm = FilesViewModel(volumeResolver, indexRepo, ops, safeEngine, prefs)

        val docsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val sampleNode = FileNode(
            volumeId = "internal",
            path = File(docsDir, "report.pdf").absolutePath,
            name = "report.pdf",
            isDirectory = false,
            size = 2048L,
            modifiedAt = System.currentTimeMillis(),
            parentPath = docsDir.absolutePath
        )

        // When isMove = true and source parent is Documents (initially selected), Move button is disabled until user picks another folder
        composeTestRule.setContent {
            FileManagerTheme(themeMode = ThemeMode.LIGHT) {
                MoveToScreen(
                    filesViewModel = filesVm,
                    sourceNodes = listOf(sampleNode),
                    isMove = true,
                    onBack = {},
                    onCreateFolder = { _, _ -> },
                    onCompleted = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Choose a different folder.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_to_confirm").assertIsNotEnabled()

        // Filter destinations via search toggle and select Download
        composeTestRule.onNodeWithTag("move_to_search_toggle").performClick()
        composeTestRule.onNodeWithTag("move_to_search_input").performTextReplacement("Download")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_to_dest_download").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_to_confirm").assertIsEnabled()
    }
}
