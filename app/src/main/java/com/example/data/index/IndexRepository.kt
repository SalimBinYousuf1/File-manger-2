package com.example.data.index

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.MediaStore
import com.example.data.fs.VolumeResolver
import com.example.data.local.CategoryStatsRow
import com.example.data.local.FavouriteDao
import com.example.data.local.FavouriteEntity
import com.example.data.local.FileIndexDao
import com.example.data.local.FileIndexEntity
import com.example.data.local.RecentDao
import com.example.data.local.RecentEntryEntity
import com.example.data.local.SearchHistoryDao
import com.example.data.local.SearchHistoryEntity
import com.example.data.prefs.AppPreferences
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.SearchFilters
import com.example.util.CategoryDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class IndexProgress(
    val isIndexing: Boolean = false,
    val indexedCount: Int = 0
)

data class DuplicateGroup(
    val hash: String,
    val fileSize: Long,
    val files: List<FileNode>
) {
    val reclaimableBytes: Long get() = fileSize * (files.size - 1).coerceAtLeast(0)
}

data class CleanUpReport(
    val emptyFolders: List<File>,
    val tempCacheFiles: List<File>,
    val installedApks: List<FileNode>
) {
    val emptyFolderCount: Int get() = emptyFolders.size
    val tempCacheBytes: Long get() = tempCacheFiles.sumOf { it.length() }
    val installedApkBytes: Long get() = installedApks.sumOf { it.size }
}

class IndexRepository(
    private val context: Context,
    private val volumeResolver: VolumeResolver,
    private val fileIndexDao: FileIndexDao,
    private val favouriteDao: FavouriteDao,
    private val recentDao: RecentDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val preferences: AppPreferences? = null
) {
    private val _indexProgress = MutableStateFlow(IndexProgress())
    val indexProgress: StateFlow<IndexProgress> = _indexProgress.asStateFlow()

    val totalFilesCount: Flow<Int> = fileIndexDao.observeTotalFileCount()
    val totalFoldersCount: Flow<Int> = fileIndexDao.observeTotalFolderCount()
    val categoryStats: Flow<List<CategoryStatsRow>> = fileIndexDao.observeCategoryStats()
    val topFoldersBySize: Flow<List<CategoryStatsRow>> = fileIndexDao.observeTopFoldersBySize()
    val favourites: Flow<List<FileNode>> = favouriteDao.observeAll().map { list ->
        list.map {
            FileNode(
                volumeId = it.volumeId,
                path = it.path,
                name = it.name,
                isDirectory = it.isDirectory,
                size = it.size,
                modifiedAt = it.modifiedAt,
                mimeType = it.mime,
                category = runCatching { FileCategory.valueOf(it.category) }.getOrDefault(FileCategory.OTHER),
                parentPath = File(it.path).parent ?: "",
                isFavourite = true,
                isSafUri = it.path.startsWith("content://")
            )
        }
    }
    val favouriteCount: Flow<Int> = favouriteDao.observeCount()
    val favouritePaths: Flow<Set<String>> = favouriteDao.observePaths().map { it.toSet() }
    val recentFiles: Flow<List<FileNode>> = recentDao.observeAll().map { list ->
        list.map {
            FileNode(
                volumeId = it.volumeId,
                path = it.path,
                name = it.name,
                isDirectory = false,
                size = it.size,
                modifiedAt = it.lastOpenedAt,
                mimeType = it.mime,
                category = runCatching { FileCategory.valueOf(it.category) }.getOrDefault(FileCategory.OTHER),
                parentPath = File(it.path).parent ?: "",
                isSafUri = it.path.startsWith("content://")
            )
        }
    }
    val searchHistory: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeHistory()

    fun observeLargeFiles(minSizeBytes: Long): Flow<List<FileNode>> {
        return fileIndexDao.observeLargeFiles(minSizeBytes).map { list ->
            list.map { it.toFileNode() }
        }
    }

    suspend fun rebuildIndex(includeTextContent: Boolean = false) = withContext(Dispatchers.IO) {
        if (_indexProgress.value.isIndexing) return@withContext
        val scanTime = System.currentTimeMillis()
        _indexProgress.value = IndexProgress(isIndexing = true, indexedCount = 0)

        try {
            val favSet = favouriteDao.getPaths().toSet()
            val batch = mutableListOf<FileIndexEntity>()
            var totalCount = 0

            if (volumeResolver.hasAllFilesAccess()) {
                val root = Environment.getExternalStorageDirectory()
                val stack = ArrayDeque<File>()
                stack.add(root)
                while (stack.isNotEmpty()) {
                    val dir = stack.removeFirst()
                    if (volumeResolver.isLimitedAndroidRestrictedPath(dir.absolutePath)) continue
                    if (dir.name == ".sawlim-trash") continue

                    val children = dir.listFiles() ?: continue
                    for (child in children) {
                        if (child.name == ".sawlim-trash") continue
                        if (child.isDirectory) {
                            if (!volumeResolver.isLimitedAndroidRestrictedPath(child.absolutePath)) {
                                stack.addLast(child)
                            }
                        }
                        val entity = buildEntity(child, "internal", scanTime, includeTextContent, child.absolutePath in favSet)
                        batch.add(entity)
                        totalCount++
                        if (batch.size >= 250) {
                            fileIndexDao.upsertAll(batch.toList())
                            batch.clear()
                            _indexProgress.value = IndexProgress(isIndexing = true, indexedCount = totalCount)
                        }
                    }
                }
            } else {
                // Limited mode: index MediaStore items
                listOf(
                    FileCategory.IMAGES,
                    FileCategory.VIDEOS,
                    FileCategory.AUDIO,
                    FileCategory.DOCUMENTS
                ).forEach { cat ->
                    val items = volumeResolver.queryMediaStoreCategory(cat)
                    items.forEach { node ->
                        batch.add(
                            FileIndexEntity(
                                volumeId = node.volumeId,
                                path = node.path,
                                name = node.name,
                                isDirectory = false,
                                size = node.size,
                                modifiedAt = node.modifiedAt,
                                createdAt = node.createdAt,
                                mime = node.mimeType,
                                category = node.category.name,
                                parentPath = node.parentPath,
                                indexedAt = scanTime
                            )
                        )
                        totalCount++
                        if (batch.size >= 250) {
                            fileIndexDao.upsertAll(batch.toList())
                            batch.clear()
                            _indexProgress.value = IndexProgress(isIndexing = true, indexedCount = totalCount)
                        }
                    }
                }
            }

            if (batch.isNotEmpty()) {
                fileIndexDao.upsertAll(batch)
                batch.clear()
            }
            fileIndexDao.deleteStale("internal", scanTime)

            // Sync recent files from MediaStore if recent_entry is empty
            seedRecentsFromMediaStoreIfEmpty()
        } finally {
            _indexProgress.value = IndexProgress(isIndexing = false, indexedCount = 0)
        }
    }

    private suspend fun seedRecentsFromMediaStoreIfEmpty() {
        val recentsCleared = runCatching { preferences?.preferences?.first()?.recentsCleared }.getOrNull() ?: false
        if (recentsCleared || recentDao.getCount() > 0) return
        val mediaItems = volumeResolver.queryMediaStoreCategory(FileCategory.ALL).take(24)
        mediaItems.forEach { node ->
            recentDao.upsert(
                RecentEntryEntity(
                    path = node.path,
                    volumeId = node.volumeId,
                    name = node.name,
                    size = node.size,
                    mime = node.mimeType,
                    category = node.category.name,
                    lastOpenedAt = node.modifiedAt,
                    lastModifiedSeen = node.modifiedAt
                )
            )
        }
    }

    private fun buildEntity(
        file: File,
        volumeId: String,
        scanTime: Long,
        includeTextContent: Boolean,
        isFav: Boolean
    ): FileIndexEntity {
        val isDir = file.isDirectory
        val name = file.name
        val mime = if (isDir) "" else CategoryDetector.guessMimeType(name)
        val cat = CategoryDetector.detectCategory(name, mime, isDir)
        var snippet = ""
        if (includeTextContent && !isDir && file.length() in 1L..(10L * 1024L * 1024L)) {
            val ext = file.extension.lowercase()
            if (ext in setOf("txt", "md", "csv", "json", "html", "xml")) {
                snippet = runCatching {
                    file.inputStream().bufferedReader().use { reader ->
                        val buf = CharArray(2048)
                        val read = reader.read(buf)
                        if (read > 0) String(buf, 0, read) else ""
                    }
                }.getOrDefault("")
            }
        }

        return FileIndexEntity(
            volumeId = volumeId,
            path = file.absolutePath,
            name = name,
            isDirectory = isDir,
            size = if (isDir) 0L else file.length(),
            modifiedAt = file.lastModified(),
            createdAt = file.lastModified(),
            mime = mime,
            category = cat.name,
            parentPath = file.parent ?: "",
            favourite = isFav,
            trashed = false,
            contentSnippet = snippet,
            indexedAt = scanTime
        )
    }

    suspend fun search(
        query: String,
        filters: SearchFilters,
        showHidden: Boolean
    ): List<FileNode> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val catName = filters.category?.takeIf { it != FileCategory.ALL }?.name

        val entities = if (trimmed.isNotEmpty()) {
            val fts = buildFtsQuery(trimmed)
            val ftsHits = if (fts.isNotEmpty()) {
                runCatching {
                    fileIndexDao.searchFts(
                        ftsQuery = fts,
                        category = catName,
                        dateFrom = filters.dateFromMillis,
                        dateTo = filters.dateToMillis,
                        minSize = filters.minSizeBytes,
                        maxSize = filters.maxSizeBytes
                    )
                }.getOrNull()
            } else null

            ftsHits ?: fileIndexDao.searchFiltered(
                namePattern = trimmed,
                category = catName,
                dateFrom = filters.dateFromMillis,
                dateTo = filters.dateToMillis,
                minSize = filters.minSizeBytes,
                maxSize = filters.maxSizeBytes
            )
        } else {
            fileIndexDao.searchFiltered(
                namePattern = "",
                category = catName,
                dateFrom = filters.dateFromMillis,
                dateTo = filters.dateToMillis,
                minSize = filters.minSizeBytes,
                maxSize = filters.maxSizeBytes
            )
        }

        entities
            .filter { showHidden || !it.name.startsWith(".") }
            .filter { filters.folderPath == null || it.parentPath.startsWith(filters.folderPath) }
            .map { it.toFileNode() }
    }

    suspend fun getCategoryFiles(category: FileCategory, showHidden: Boolean): List<FileNode> =
        withContext(Dispatchers.IO) {
            if (category == FileCategory.DOWNLOADS) {
                val dlPath = volumeResolver.getInternalDownloadsPath()
                return@withContext volumeResolver.listFolder(
                    volumeId = "internal",
                    folderPath = dlPath,
                    showHidden = showHidden,
                    sortConfig = com.example.domain.model.SortConfig()
                )
            }
            val indexed = fileIndexDao.getByCategory(category.name)
                .filter { showHidden || !it.name.startsWith(".") }
                .map { it.toFileNode() }
            if (indexed.isNotEmpty()) {
                indexed
            } else {
                volumeResolver.queryMediaStoreCategory(category)
            }
        }

    suspend fun recordRecentOpen(node: FileNode) = withContext(Dispatchers.IO) {
        if (node.isDirectory) return@withContext
        preferences?.setRecentsCleared(false)
        recentDao.upsert(
            RecentEntryEntity(
                path = node.path,
                volumeId = node.volumeId,
                name = node.name,
                size = node.size,
                mime = node.mimeType,
                category = node.category.name,
                lastOpenedAt = System.currentTimeMillis(),
                lastModifiedSeen = node.modifiedAt
            )
        )
    }

    suspend fun clearRecents() = withContext(Dispatchers.IO) {
        preferences?.setRecentsCleared(true)
        recentDao.clearAll()
    }

    suspend fun toggleFavourite(node: FileNode): Boolean = withContext(Dispatchers.IO) {
        val currentlyFav = favouriteDao.isFavourite(node.path)
        if (currentlyFav) {
            favouriteDao.deleteByPath(node.path)
            fileIndexDao.updateFavouriteFlag(node.path, false)
            false
        } else {
            favouriteDao.insert(
                FavouriteEntity(
                    path = node.path,
                    volumeId = node.volumeId,
                    name = node.name,
                    isDirectory = node.isDirectory,
                    size = node.size,
                    modifiedAt = node.modifiedAt,
                    mime = node.mimeType,
                    category = node.category.name,
                    addedAt = System.currentTimeMillis()
                )
            )
            fileIndexDao.updateFavouriteFlag(node.path, true)
            true
        }
    }

    suspend fun removeFavouriteByPath(path: String) = withContext(Dispatchers.IO) {
        favouriteDao.deleteByPath(path)
        fileIndexDao.updateFavouriteFlag(path, false)
    }

    suspend fun recordSearchQuery(query: String) = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isNotEmpty()) {
            searchHistoryDao.recordQuery(clean, "", System.currentTimeMillis())
        }
    }

    suspend fun deleteSearchHistoryItem(query: String) = withContext(Dispatchers.IO) {
        searchHistoryDao.deleteByQuery(query)
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        searchHistoryDao.clearAll()
    }

    suspend fun removeIndexedPath(path: String) = withContext(Dispatchers.IO) {
        fileIndexDao.deleteByPath(path)
        favouriteDao.deleteByPath(path)
        recentDao.deleteByPath(path)
    }

    suspend fun onPathRenamedOrMoved(oldPath: String, newFile: File, newVolumeId: String) = withContext(Dispatchers.IO) {
        val wasFav = favouriteDao.isFavourite(oldPath)
        fileIndexDao.deleteByPath(oldPath)
        if (wasFav) {
            favouriteDao.updatePath(oldPath, newFile.absolutePath, newFile.name, newVolumeId)
        }
        recentDao.updatePath(oldPath, newFile.absolutePath, newFile.name, newVolumeId)
        fileIndexDao.upsert(buildEntity(newFile, newVolumeId, System.currentTimeMillis(), false, wasFav))
    }

    suspend fun upsertIndexedFile(file: File, volumeId: String) = withContext(Dispatchers.IO) {
        fileIndexDao.upsert(buildEntity(file, volumeId, System.currentTimeMillis(), false, favouriteDao.isFavourite(file.absolutePath)))
    }

    suspend fun findDuplicates(
        onProgress: (checked: Int, total: Int) -> Unit
    ): List<DuplicateGroup> = withContext(Dispatchers.Default) {
        val candidates = fileIndexDao.getAllFilesWithDuplicateSizes()
            .filter { File(it.path).exists() }
        val total = candidates.size
        if (total == 0) return@withContext emptyList()

        val sizeGroups = candidates.groupBy { it.size }.filterValues { it.size > 1 }
        val result = mutableListOf<DuplicateGroup>()
        var checked = 0

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager

        for ((size, group) in sizeGroups) {
            // Stage 2a: first 64 KB hash
            val prefixGroups = group.groupBy { entity ->
                checkThermalYield(powerManager)
                checked++
                onProgress(checked, total)
                sha256Partial(File(entity.path), 64 * 1024)
            }.filterKeys { it != null }.filterValues { it.size > 1 }

            // Stage 2b: full SHA-256 verification
            for ((_, prefixMatches) in prefixGroups) {
                val fullGroups = prefixMatches.groupBy { entity ->
                    checkThermalYield(powerManager)
                    sha256Full(File(entity.path))
                }.filterKeys { it != null }.filterValues { it.size > 1 }

                fullGroups.forEach { (hash, dupes) ->
                    if (hash != null) {
                        result.add(
                            DuplicateGroup(
                                hash = hash,
                                fileSize = size,
                                files = dupes.map { it.toFileNode() }
                            )
                        )
                    }
                }
            }
        }
        result.sortedByDescending { it.reclaimableBytes }
    }

    suspend fun scanCleanUpTargets(): CleanUpReport = withContext(Dispatchers.IO) {
        val emptyFolders = mutableListOf<File>()
        if (volumeResolver.hasAllFilesAccess()) {
            val root = Environment.getExternalStorageDirectory()
            val stack = ArrayDeque<File>()
            stack.add(root)
            while (stack.isNotEmpty() && emptyFolders.size < 500) {
                val dir = stack.removeFirst()
                if (dir == root || volumeResolver.isLimitedAndroidRestrictedPath(dir.absolutePath)) continue
                if (dir.name.startsWith(".")) continue
                val children = dir.listFiles()
                if (children != null) {
                    if (children.isEmpty()) {
                        emptyFolders.add(dir)
                    } else {
                        children.filter { it.isDirectory }.forEach { stack.addLast(it) }
                    }
                }
            }
        }

        val tempCacheFiles = mutableListOf<File>()
        context.cacheDir.walkTopDown().forEach { f ->
            if (f.isFile && !f.absolutePath.contains("image_cache")) {
                tempCacheFiles.add(f)
            }
        }

        val installedMap = volumeResolver.getVisibleInstalledApps().associateBy { it.packageName }
        val apks = fileIndexDao.getByCategory(FileCategory.APPS.name)
            .map { it.toFileNode() }
            .filter { node ->
                val f = File(node.path)
                if (!f.exists() || !f.name.endsWith(".apk", ignoreCase = true)) return@filter false
                val archiveInfo = context.packageManager.getPackageArchiveInfo(f.absolutePath, 0)
                val pkg = archiveInfo?.packageName
                pkg != null && installedMap.containsKey(pkg)
            }

        CleanUpReport(
            emptyFolders = emptyFolders,
            tempCacheFiles = tempCacheFiles,
            installedApks = apks
        )
    }

    suspend fun computeMediaMetadata(path: String): Pair<Pair<Int, Int>?, Long?> = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext null to null
        val cat = CategoryDetector.detectCategory(file.name, CategoryDetector.guessMimeType(file.name), false)
        when (cat) {
            FileCategory.IMAGES -> {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, opts)
                val dims = if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
                dims to null
            }
            FileCategory.VIDEOS, FileCategory.AUDIO -> {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(path)
                    val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                    val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                    val dims = if (w != null && h != null && w > 0 && h > 0) w to h else null
                    dims to dur
                } catch (_: Exception) {
                    null to null
                } finally {
                    runCatching { retriever.release() }
                }
            }
            else -> null to null
        }
    }

    suspend fun computeFileSha256(path: String): String? = withContext(Dispatchers.Default) {
        sha256Full(File(path))
    }

    private suspend fun checkThermalYield(pm: PowerManager?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
            if (pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE) {
                delay(250)
            }
        }
    }

    private fun sha256Partial(file: File, maxBytes: Int): String? = runCatching {
        if (!file.exists() || !file.canRead()) return null
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(maxBytes)
        FileInputStream(file).use { fis ->
            val read = fis.read(buf)
            if (read > 0) digest.update(buf, 0, read)
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    private fun sha256Full(file: File): String? = runCatching {
        if (!file.exists() || !file.canRead()) return null
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(64 * 1024)
        FileInputStream(file).use { fis ->
            while (true) {
                val read = fis.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    companion object {
        fun buildFtsQuery(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length >= 3) {
                val inner = trimmed.substring(1, trimmed.length - 1)
                    .replace(Regex("[^\\p{L}\\p{N}_ ]"), " ")
                    .trim()
                return if (inner.isNotEmpty()) "\"$inner\"" else ""
            }
            val tokens = trimmed.split(Regex("\\s+"))
                .map { it.replace(Regex("[^\\p{L}\\p{N}_]"), "") }
                .filter { it.isNotEmpty() }
            return tokens.joinToString(" ") { "$it*" }
        }
    }
}

private fun FileIndexEntity.toFileNode(): FileNode {
    return FileNode(
        volumeId = volumeId,
        path = path,
        name = name,
        isDirectory = isDirectory,
        size = size,
        modifiedAt = modifiedAt,
        createdAt = createdAt,
        mimeType = mime,
        category = runCatching { FileCategory.valueOf(category) }.getOrDefault(FileCategory.OTHER),
        parentPath = parentPath,
        width = width,
        height = height,
        durationMs = durationMs,
        isFavourite = favourite,
        isTrashed = trashed,
        isSafUri = path.startsWith("content://")
    )
}
