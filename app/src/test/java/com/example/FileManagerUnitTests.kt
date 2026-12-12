package com.example

import com.example.data.index.IndexRepository
import com.example.domain.archive.ArchiveEngine
import com.example.domain.archive.ArchiveResult
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.SortConfig
import com.example.domain.model.SortOption
import com.example.ui.recent.RecentDayBucket
import com.example.ui.recent.RecentViewModel
import com.example.util.CategoryDetector
import com.example.util.FileNameValidator
import com.example.util.Formatters
import com.example.util.NameValidationResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

class FileManagerUnitTests {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `file name validator rejects forbidden characters dot and dotdot`() {
        assertTrue(FileNameValidator.validate("") is NameValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("   ") is NameValidationResult.Invalid)
        assertTrue(FileNameValidator.validate(".") is NameValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("..") is NameValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("bad/name") is NameValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("bad:name") is NameValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("bad*name?") is NameValidationResult.Invalid)
        assertTrue(FileNameValidator.validate("a".repeat(256)) is NameValidationResult.Invalid)

        assertTrue(FileNameValidator.validate("Vacation Photos 2026") is NameValidationResult.Valid)
        assertTrue(FileNameValidator.validate("report_v2.pdf") is NameValidationResult.Valid)
    }

    @Test
    fun `keep both naming increments suffix correctly`() {
        val existing = setOf("photo.jpg", "photo (2).jpg")
        assertEquals("photo (3).jpg", FileNameValidator.computeKeepBothName(existing, "photo.jpg"))
        assertEquals("notes.txt", FileNameValidator.computeKeepBothName(existing, "notes.txt"))
    }

    @Test
    fun `batch rename pattern expands tokens and pads numbers`() {
        val cal = Calendar.getInstance().apply {
            set(2025, Calendar.DECEMBER, 5, 9, 41, 0)
        }
        val renamed = FileNameValidator.applyBatchRenamePattern(
            pattern = "{date}_{name}_{n}.{ext}",
            originalName = "IMG_001.jpg",
            modifiedAt = cal.timeInMillis,
            indexNumber = 4,
            padding = 3
        )
        assertEquals("20251205_IMG_001_004.jpg", renamed)
    }

    @Test
    fun `formatters compute floored used percent and human readable sizes`() {
        val total128Gb = 128_000_000_000L
        val used723Gb = 72_300_000_000L
        assertEquals(56, Formatters.computeUsedPercent(used723Gb, total128Gb))
        assertEquals("72.3 GB", Formatters.formatBytesDecimal(used723Gb))
        assertEquals("128 GB", Formatters.formatBytesDecimal(total128Gb))
        assertEquals("0 B", Formatters.formatBytesBinary(0L))
        assertEquals("1.0 KB", Formatters.formatBytesBinary(1024L))
        assertEquals("01:05", Formatters.formatDuration(65_000L))
        assertEquals("1:01:05", Formatters.formatDuration(3_665_000L))
    }

    @Test
    fun `recent grouping buckets items into today yesterday this week and earlier`() {
        val nowCal = Calendar.getInstance().apply {
            set(2025, Calendar.DECEMBER, 10, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = nowCal.timeInMillis
        val todayFile = sampleNode("today.jpg", now - 3600_000L)
        val yesterdayFile = sampleNode("yesterday.jpg", now - 24 * 3600_000L)
        val thisWeekFile = sampleNode("week.pdf", now - 4L * 86_400_000L)
        val earlierFile = sampleNode("old.mp3", now - 20L * 86_400_000L)

        val grouped = RecentViewModel.groupByDay(
            listOf(todayFile, yesterdayFile, thisWeekFile, earlierFile),
            nowMillis = now
        )

        assertEquals(listOf(todayFile), grouped[RecentDayBucket.TODAY])
        assertEquals(listOf(yesterdayFile), grouped[RecentDayBucket.YESTERDAY])
        assertEquals(listOf(thisWeekFile), grouped[RecentDayBucket.EARLIER_THIS_WEEK])
        assertEquals(listOf(earlierFile), grouped[RecentDayBucket.EARLIER])
    }

    @Test
    fun `fts query builder sanitizes punctuation and supports exact phrases`() {
        assertEquals("study* material*", IndexRepository.buildFtsQuery("study material"))
        assertEquals("\"exact match\"", IndexRepository.buildFtsQuery("\"exact match\""))
        assertEquals("report* 2025*", IndexRepository.buildFtsQuery("report: (2025)!"))
        assertEquals("", IndexRepository.buildFtsQuery("..."))
    }

    @Test
    fun `zip slip path check rejects parent traversal backslash and absolute paths`() {
        val destDir = tempFolder.newFolder("extract_dest")
        assertTrue(ArchiveEngine.isSafeArchiveEntryPath(destDir, "docs/notes.txt"))
        assertTrue(ArchiveEngine.isSafeArchiveEntryPath(destDir, "docs/sub/notes.txt"))
        assertFalse(ArchiveEngine.isSafeArchiveEntryPath(destDir, "docs/../sub/notes.txt"))
        assertFalse(ArchiveEngine.isSafeArchiveEntryPath(destDir, "../../etc/passwd"))
        assertFalse(ArchiveEngine.isSafeArchiveEntryPath(destDir, "../outside.txt"))
        assertFalse(ArchiveEngine.isSafeArchiveEntryPath(destDir, "..\\..\\evil.txt"))
        assertFalse(ArchiveEngine.isSafeArchiveEntryPath(destDir, "/etc/passwd"))
        assertFalse(ArchiveEngine.isSafeArchiveEntryPath(destDir, "\\Windows\\System32\\cmd.exe"))
    }

    @Test
    fun `archive engine compresses and extracts zip with and without password`() = runTest {
        val srcDir = tempFolder.newFolder("archive_src")
        val f1 = File(srcDir, "hello.txt").apply { writeText("Hello File Manager") }
        val f2 = File(srcDir, "data.json").apply { writeText("{\"ok\":true}") }

        val zipFile = File(tempFolder.root, "bundle.zip")
        val compressRes = ArchiveEngine.compressToZip(listOf(f1, f2), zipFile)
        assertTrue(compressRes is ArchiveResult.Success)
        assertTrue(zipFile.exists())

        val outDir = tempFolder.newFolder("archive_out")
        val extractRes = ArchiveEngine.extractArchive(zipFile, outDir)
        assertTrue(extractRes is ArchiveResult.Success)
        assertEquals("Hello File Manager", File(outDir, "hello.txt").readText())
        assertEquals("{\"ok\":true}", File(outDir, "data.json").readText())

        // Password-protected ZIP round-trip
        val protectedZip = File(tempFolder.root, "secret.zip")
        val encRes = ArchiveEngine.compressToZip(listOf(f1), protectedZip, password = "s3cr3t")
        assertTrue(encRes is ArchiveResult.Success)

        val lockedDir = tempFolder.newFolder("locked_out")
        assertTrue(ArchiveEngine.extractArchive(protectedZip, lockedDir) is ArchiveResult.PasswordRequired)
        assertTrue(ArchiveEngine.extractArchive(protectedZip, lockedDir, password = "wrong") is ArchiveResult.WrongPassword)
        val unlockedRes = ArchiveEngine.extractArchive(protectedZip, lockedDir, password = "s3cr3t")
        assertTrue(unlockedRes is ArchiveResult.Success)
        assertEquals("Hello File Manager", File(lockedDir, "hello.txt").readText())
    }

    @Test
    fun `archive engine fails cleanly on missing sources and insufficient free space`() = runTest {
        val missing = File(tempFolder.root, "does_not_exist.txt")
        val targetZip = File(tempFolder.root, "empty_fail.zip")
        val errRes = ArchiveEngine.compressToZip(listOf(missing), targetZip)
        assertTrue(errRes is ArchiveResult.Error)
        assertFalse(targetZip.exists())
        assertFalse(File(tempFolder.root, ".empty_fail.zip.partial").exists())

        val src = File(tempFolder.root, "payload.txt").apply {
            writeText("A".repeat(4096))
        }
        val validZip = File(tempFolder.root, "payload.zip")
        assertTrue(ArchiveEngine.compressToZip(listOf(src), validZip) is ArchiveResult.Success)

        val outDir = tempFolder.newFolder("low_space_out")
        val spaceErr = ArchiveEngine.extractArchive(validZip, outDir, availableFreeBytes = 10L)
        assertTrue(spaceErr is ArchiveResult.Error)
        assertTrue((spaceErr as ArchiveResult.Error).message.contains("free space", ignoreCase = true))
    }

    @Test
    fun `archive engine extracts tar and tar gz archives cleanly`() = runTest {
        val payload = "Tar Archive Verification Data".toByteArray()
        val tarFile = File(tempFolder.root, "sample.tar")
        TarArchiveOutputStream(FileOutputStream(tarFile)).use { tos ->
            val entry = TarArchiveEntry("folder/readme.txt").apply {
                size = payload.size.toLong()
            }
            tos.putArchiveEntry(entry)
            tos.write(payload)
            tos.closeArchiveEntry()
        }

        val tarOut = tempFolder.newFolder("tar_out")
        val tarRes = ArchiveEngine.extractArchive(tarFile, tarOut)
        assertTrue(tarRes is ArchiveResult.Success)
        assertEquals("Tar Archive Verification Data", File(tarOut, "folder/readme.txt").readText())

        val tarGzFile = File(tempFolder.root, "sample.tar.gz")
        TarArchiveOutputStream(GzipCompressorOutputStream(FileOutputStream(tarGzFile))).use { tos ->
            val entry = TarArchiveEntry("sub/info.txt").apply {
                size = payload.size.toLong()
            }
            tos.putArchiveEntry(entry)
            tos.write(payload)
            tos.closeArchiveEntry()
        }

        val tarGzOut = tempFolder.newFolder("targz_out")
        val tarGzRes = ArchiveEngine.extractArchive(tarGzFile, tarGzOut)
        assertTrue(tarGzRes is ArchiveResult.Success)
        assertEquals("Tar Archive Verification Data", File(tarGzOut, "sub/info.txt").readText())
    }

    @Test
    fun `category detector identifies media documents archives and apks`() {
        assertEquals(FileCategory.IMAGES, CategoryDetector.detectCategory("pic.heic", "", false))
        assertEquals(FileCategory.VIDEOS, CategoryDetector.detectCategory("clip.mp4", "", false))
        assertEquals(FileCategory.AUDIO, CategoryDetector.detectCategory("track.flac", "", false))
        assertEquals(FileCategory.DOCUMENTS, CategoryDetector.detectCategory("notes.pdf", "", false))
        assertEquals(FileCategory.ARCHIVES, CategoryDetector.detectCategory("backup.tar.gz", "", false))
        assertEquals(FileCategory.APPS, CategoryDetector.detectCategory("installer.apk", "", false))
        assertEquals(FileCategory.FOLDERS, CategoryDetector.detectCategory("DCIM", "", true))
        assertTrue(CategoryDetector.isSupportedExtractArchive("bundle.tar.gz"))
        assertTrue(CategoryDetector.isUnsupportedArchive("legacy.rar"))
    }

    @Test
    fun `sort comparator respects folders first and sort direction`() {
        val folderA = sampleNode("Alpha", 100L, isDir = true, size = 0L)
        val fileB = sampleNode("beta.txt", 300L, isDir = false, size = 500L)
        val fileC = sampleNode("charlie.jpg", 200L, isDir = false, size = 100L)
        val items = listOf(fileC, fileB, folderA)

        val bySizeDesc = sortNodesForTest(items, SortConfig(SortOption.SIZE, ascending = false, foldersFirst = true))
        assertEquals(listOf("Alpha", "beta.txt", "charlie.jpg"), bySizeDesc.map { it.name })

        val byNameDescNoFoldersFirst = sortNodesForTest(items, SortConfig(SortOption.NAME, ascending = false, foldersFirst = false))
        assertEquals(listOf("charlie.jpg", "beta.txt", "Alpha"), byNameDescNoFoldersFirst.map { it.name })
    }

    private fun sortNodesForTest(nodes: List<FileNode>, config: SortConfig): List<FileNode> {
        val comparator = Comparator<FileNode> { a, b ->
            if (config.foldersFirst && a.isDirectory != b.isDirectory) {
                return@Comparator if (a.isDirectory) -1 else 1
            }
            val cmp = when (config.option) {
                SortOption.NAME -> a.name.compareTo(b.name, ignoreCase = true)
                SortOption.DATE -> a.modifiedAt.compareTo(b.modifiedAt)
                SortOption.SIZE -> a.size.compareTo(b.size)
                SortOption.TYPE -> a.extension.compareTo(b.extension, ignoreCase = true)
                    .let { if (it == 0) a.name.compareTo(b.name, ignoreCase = true) else it }
            }
            if (config.ascending) cmp else -cmp
        }
        return nodes.sortedWith(comparator)
    }

    private fun sampleNode(
        name: String,
        modifiedAt: Long,
        isDir: Boolean = false,
        size: Long = 1024L
    ) = FileNode(
        volumeId = "internal",
        path = "/storage/emulated/0/$name",
        name = name,
        isDirectory = isDir,
        size = size,
        modifiedAt = modifiedAt,
        category = CategoryDetector.detectCategory(name, "", isDir)
    )
}
