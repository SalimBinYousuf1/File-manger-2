package com.example.domain.ops

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.data.index.IndexRepository
import com.example.data.local.OperationFileEntity
import com.example.data.local.OperationJournalDao
import com.example.data.local.OperationJournalEntity
import com.example.data.local.TrashDao
import com.example.data.local.TrashEntryEntity
import com.example.domain.model.ConflictDecision
import com.example.domain.model.ConflictPrompt
import com.example.domain.model.ConflictResolution
import com.example.domain.model.FileNode
import com.example.domain.model.OperationProgress
import com.example.domain.model.OperationType
import com.example.service.OperationService
import com.example.util.FileNameValidator
import com.example.util.NameValidationResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

data class ClipboardState(
    val files: List<FileNode> = emptyList(),
    val isCut: Boolean = false
) {
    val isEmpty: Boolean get() = files.isEmpty()
}

class FileOperationsEngine(
    private val context: Context,
    private val journalDao: OperationJournalDao,
    private val trashDao: TrashDao,
    private val indexRepository: IndexRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _clipboard = MutableStateFlow(ClipboardState())
    val clipboard: StateFlow<ClipboardState> = _clipboard.asStateFlow()

    private val _activeProgress = MutableStateFlow<OperationProgress?>(null)
    val activeProgress: StateFlow<OperationProgress?> = _activeProgress.asStateFlow()

    private val _pendingConflict = MutableStateFlow<ConflictPrompt?>(null)
    val pendingConflict: StateFlow<ConflictPrompt?> = _pendingConflict.asStateFlow()

    private val _unfinishedJournal = MutableStateFlow<OperationJournalEntity?>(null)
    val unfinishedJournal: StateFlow<OperationJournalEntity?> = _unfinishedJournal.asStateFlow()

    val trashEntries: Flow<List<TrashEntryEntity>> = trashDao.observeAll()
    val trashCount: Flow<Int> = trashDao.observeCount()

    private var conflictDeferred: CompletableDeferred<ConflictDecision?>? = null
    private var activeJob: Job? = null
    @Volatile
    private var pauseRequested = false
    @Volatile
    private var cancelRequested = false

    fun checkForUnfinishedOperations() {
        scope.launch {
            val unfinished = journalDao.getUnfinishedJournals().firstOrNull()
            _unfinishedJournal.value = unfinished
        }
    }

    fun setClipboard(files: List<FileNode>, isCut: Boolean) {
        _clipboard.value = ClipboardState(files = files, isCut = isCut)
    }

    fun clearClipboard() {
        _clipboard.value = ClipboardState()
    }

    fun resolveConflict(decision: ConflictDecision) {
        _pendingConflict.value = null
        conflictDeferred?.complete(decision)
    }

    fun cancelConflictPrompt() {
        _pendingConflict.value = null
        conflictDeferred?.complete(null)
    }

    fun togglePauseResume() {
        pauseRequested = !pauseRequested
        _activeProgress.value = _activeProgress.value?.copy(isPaused = pauseRequested)
    }

    fun cancelActiveOperation() {
        cancelRequested = true
        pauseRequested = false
        conflictDeferred?.complete(null)
        activeJob?.cancel()
    }

    suspend fun createFolder(parentPath: String, volumeId: String, name: String): Result<File> =
        withContext(Dispatchers.IO) {
            when (val valid = FileNameValidator.validate(name)) {
                is NameValidationResult.Invalid -> return@withContext Result.failure(IllegalArgumentException(valid.errorMessage))
                NameValidationResult.Valid -> Unit
            }
            val cleanName = name.trim()
            if (parentPath.startsWith("content://")) {
                val uri = runCatching { Uri.parse(parentPath) }.getOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Invalid storage URI"))
                val parentDoc = DocumentFile.fromTreeUri(context, uri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to access folder"))
                if (parentDoc.findFile(cleanName) != null) {
                    return@withContext Result.failure(IllegalStateException("A folder named '$cleanName' already exists."))
                }
                val created = parentDoc.createDirectory(cleanName)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to create folder here. Check permissions."))
                return@withContext Result.success(File(created.uri.toString()))
            }
            val target = File(parentPath, cleanName)
            if (target.exists()) {
                return@withContext Result.failure(IllegalStateException("A folder named '$cleanName' already exists."))
            }
            if (target.mkdirs() || target.exists()) {
                indexRepository.upsertIndexedFile(target, volumeId)
                Result.success(target)
            } else {
                Result.failure(IllegalStateException("Unable to create folder here. Check permissions."))
            }
        }

    suspend fun renameFile(fileNode: FileNode, newName: String): Result<File> =
        withContext(Dispatchers.IO) {
            when (val valid = FileNameValidator.validate(newName)) {
                is NameValidationResult.Invalid -> return@withContext Result.failure(IllegalArgumentException(valid.errorMessage))
                NameValidationResult.Valid -> Unit
            }
            val cleanNewName = newName.trim()
            if (fileNode.isSafUri || fileNode.path.startsWith("content://")) {
                val uri = runCatching { Uri.parse(fileNode.path) }.getOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Invalid URI"))
                val doc = DocumentFile.fromTreeUri(context, uri) ?: DocumentFile.fromSingleUri(context, uri)
                    ?: return@withContext Result.failure(IllegalStateException("Document not found"))
                return@withContext if (doc.renameTo(cleanNewName)) {
                    Result.success(File(doc.uri.toString()))
                } else {
                    Result.failure(IllegalStateException("Failed to rename ${fileNode.name}"))
                }
            }
            val src = File(fileNode.path)
            if (!src.exists()) {
                return@withContext Result.failure(IllegalStateException("File no longer exists."))
            }
            val parent = src.parentFile ?: return@withContext Result.failure(IllegalStateException("Invalid parent folder"))
            val dst = File(parent, cleanNewName)
            if (dst.exists()) {
                return@withContext Result.failure(IllegalStateException("'$cleanNewName' already exists."))
            }
            if (src.renameTo(dst)) {
                indexRepository.onPathRenamedOrMoved(src.absolutePath, dst, fileNode.volumeId)
                Result.success(dst)
            } else {
                Result.failure(IllegalStateException("Failed to rename ${fileNode.name}"))
            }
        }

    suspend fun batchRename(
        nodes: List<FileNode>,
        pattern: String,
        startNumber: Int,
        padding: Int
    ): Result<Int> = withContext(Dispatchers.IO) {
        var renamed = 0
        nodes.forEachIndexed { idx, node ->
            val targetName = FileNameValidator.applyBatchRenamePattern(
                pattern = pattern,
                originalName = node.name,
                modifiedAt = node.modifiedAt,
                indexNumber = startNumber + idx,
                padding = padding
            )
            if (FileNameValidator.validate(targetName) is NameValidationResult.Valid) {
                val clean = targetName.trim()
                if (node.isSafUri || node.path.startsWith("content://")) {
                    val uri = runCatching { Uri.parse(node.path) }.getOrNull()
                    val doc = uri?.let { DocumentFile.fromTreeUri(context, it) ?: DocumentFile.fromSingleUri(context, it) }
                    if (doc != null && doc.renameTo(clean)) renamed++
                } else {
                    val src = File(node.path)
                    val parent = src.parentFile
                    if (src.exists() && parent != null) {
                        val dst = File(parent, clean)
                        if (!dst.exists() && src.renameTo(dst)) {
                            indexRepository.onPathRenamedOrMoved(src.absolutePath, dst, node.volumeId)
                            renamed++
                        }
                    }
                }
            }
        }
        Result.success(renamed)
    }

    fun startCopyOrMove(
        sources: List<FileNode>,
        destFolderPath: String,
        destVolumeId: String,
        isMove: Boolean,
        defaultConflictResolution: ConflictResolution = ConflictResolution.ASK,
        verifyChecksum: Boolean = true,
        retentionDays: Int = 30,
        showNotifications: Boolean = true,
        onComplete: (Result<Int>) -> Unit = {}
    ) {
        activeJob?.cancel()
        pauseRequested = false
        cancelRequested = false

        activeJob = scope.launch {
            val opId = UUID.randomUUID().toString()
            val opType = if (isMove) OperationType.MOVE else OperationType.COPY
            if (destFolderPath.startsWith("content://")) {
                onComplete(Result.failure(IllegalStateException("Choose a device storage folder as destination.")))
                return@launch
            }
            val destDir = File(destFolderPath)
            val destCanonical = runCatching { destDir.canonicalPath }.getOrElse { destDir.absolutePath }

            // Guard against copying or moving a folder into itself or its own descendant
            val invalidSelf = sources.any { src ->
                if (!src.isDirectory || src.path.startsWith("content://")) return@any false
                val srcCanonical = runCatching { File(src.path).canonicalPath }.getOrElse { src.path }
                destCanonical == srcCanonical || destCanonical.startsWith(srcCanonical + File.separator)
            }
            if (invalidSelf) {
                val msg = if (isMove) "A folder can't be moved into itself." else "A folder can't be copied into itself."
                onComplete(Result.failure(IllegalStateException(msg)))
                return@launch
            }

            // Expand tasks from filesystem snapshot before writing anything
            val safSources = mutableListOf<Pair<FileNode, File>>()
            val fileTasks = mutableListOf<Pair<File, File>>()
            sources.forEach { srcNode ->
                if (srcNode.isSafUri || srcNode.path.startsWith("content://")) {
                    safSources.add(srcNode to File(destDir, srcNode.name))
                } else {
                    val srcFile = File(srcNode.path)
                    if (!srcFile.exists()) return@forEach
                    val targetTop = File(destDir, srcFile.name)
                    if (srcFile.isDirectory) {
                        srcFile.walkTopDown()
                            .filter { it.name != ".sawlim-trash" }
                            .toList()
                            .forEach { item ->
                                val rel = item.relativeTo(srcFile).path
                                val dst = if (rel.isEmpty()) targetTop else File(targetTop, rel)
                                fileTasks.add(item to dst)
                            }
                    } else {
                        fileTasks.add(srcFile to targetTop)
                    }
                }
            }

            if (fileTasks.isEmpty() && safSources.isEmpty()) {
                onComplete(Result.failure(IllegalStateException("Selected source files are no longer available.")))
                return@launch
            }

            val totalBytes = fileTasks.filter { it.first.isFile }.sumOf { it.first.length() } +
                safSources.sumOf { it.first.size.coerceAtLeast(0L) }
            val stats = runCatching { StatFs(destDir.absolutePath) }.getOrNull()
            val freeBytes = if (stats != null && stats.totalBytes > 0L) stats.availableBytes else Long.MAX_VALUE
            if (freeBytes != Long.MAX_VALUE && totalBytes > (freeBytes * 0.98).toLong()) {
                _activeProgress.value = OperationProgress(
                    operationId = opId,
                    type = opType,
                    currentFileName = "",
                    filesDone = 0,
                    totalFiles = fileTasks.size + safSources.size,
                    bytesDone = 0L,
                    totalBytes = totalBytes,
                    isPaused = true,
                    insufficientSpaceVolume = destVolumeId
                )
                onComplete(Result.failure(IllegalStateException("Not enough space on destination.")))
                return@launch
            }

            if (showNotifications && (fileTasks.size + safSources.size > 1 || totalBytes > 16L * 1024L * 1024L)) {
                runCatching {
                    ContextCompat.startForegroundService(context, Intent(context, OperationService::class.java))
                }
            }

            val now = System.currentTimeMillis()
            journalDao.upsertJournal(
                OperationJournalEntity(
                    operationId = opId,
                    type = opType.name,
                    state = "RUNNING",
                    startedAt = now,
                    updatedAt = now,
                    detailsJson = "$destVolumeId::$destFolderPath"
                )
            )
            val journalFiles = fileTasks.map { (src, dst) ->
                OperationFileEntity(
                    operationId = opId,
                    sourcePath = src.absolutePath,
                    destinationPath = dst.absolutePath,
                    isDirectory = src.isDirectory,
                    totalBytes = if (src.isDirectory) 0L else src.length(),
                    state = "PENDING",
                    bytesDone = 0L
                )
            }
            journalDao.insertFiles(journalFiles)

            var stickyConflictChoice: ConflictResolution? =
                if (defaultConflictResolution != ConflictResolution.ASK) defaultConflictResolution else null
            var bytesCompleted = 0L
            var filesDone = 0
            val totalItemCount = fileTasks.size + safSources.size
            var anySkipped = false

            try {
                // Handle SAF content:// sources first if present
                for ((safNode, rawDst) in safSources) {
                    if (cancelRequested) break
                    var dst = rawDst
                    val srcUri = runCatching { Uri.parse(safNode.path) }.getOrNull() ?: continue
                    _activeProgress.value = OperationProgress(
                        operationId = opId,
                        type = opType,
                        currentFileName = safNode.name,
                        filesDone = filesDone,
                        totalFiles = totalItemCount,
                        bytesDone = bytesCompleted,
                        totalBytes = totalBytes,
                        isPaused = pauseRequested
                    )
                    if (dst.exists()) {
                        val existingNames = dst.parentFile?.list()?.toSet() ?: emptySet()
                        dst = File(dst.parentFile, FileNameValidator.computeKeepBothName(existingNames, dst.name))
                    }
                    dst.parentFile?.mkdirs()
                    val partial = File(dst.parentFile, ".${dst.name}.partial")
                    val copiedOk = runCatching {
                        context.contentResolver.openInputStream(srcUri)?.use { input ->
                            FileOutputStream(partial).use { fos ->
                                val buf = ByteArray(128 * 1024)
                                while (!cancelRequested) {
                                    val r = input.read(buf)
                                    if (r <= 0) break
                                    fos.write(buf, 0, r)
                                    bytesCompleted += r
                                    _activeProgress.value = _activeProgress.value?.copy(bytesDone = bytesCompleted)
                                }
                            }
                        } != null
                    }.getOrDefault(false)
                    if (!copiedOk || cancelRequested) {
                        partial.delete()
                        if (cancelRequested) break
                    } else {
                        if (!partial.renameTo(dst)) {
                            partial.copyTo(dst, overwrite = true)
                            partial.delete()
                        }
                        if (isMove) {
                            DocumentFile.fromSingleUri(context, srcUri)?.delete()
                            indexRepository.onPathRenamedOrMoved(safNode.path, dst, destVolumeId)
                        } else {
                            indexRepository.upsertIndexedFile(dst, destVolumeId)
                        }
                        filesDone++
                    }
                }

                val persistedFiles = journalDao.getFilesForOperation(opId)
                for (entry in persistedFiles) {
                    if (cancelRequested) break
                    while (pauseRequested) {
                        delay(200)
                        if (cancelRequested) break
                    }

                    val src = File(entry.sourcePath)
                    if (!src.exists()) {
                        anySkipped = true
                        journalDao.updateFileState(entry.id, "FAILED", 0L, "Missing source")
                        continue
                    }
                    var dst = File(entry.destinationPath)
                    _activeProgress.value = OperationProgress(
                        operationId = opId,
                        type = opType,
                        currentFileName = src.name,
                        filesDone = filesDone,
                        totalFiles = totalItemCount,
                        bytesDone = bytesCompleted,
                        totalBytes = totalBytes,
                        isPaused = pauseRequested
                    )

                    if (src.isDirectory) {
                        dst.mkdirs()
                        indexRepository.upsertIndexedFile(dst, destVolumeId)
                        journalDao.updateFileState(entry.id, "DONE", 0L, null)
                        filesDone++
                        continue
                    }

                    // Same-path handling: duplicate for Copy ("Keep Both"), skip no-op for Move
                    if (dst.exists() && dst.canonicalPath == src.canonicalPath) {
                        if (isMove) {
                            anySkipped = true
                            journalDao.updateFileState(entry.id, "SKIPPED", 0L, null)
                            filesDone++
                            continue
                        } else {
                            val existingNames = dst.parentFile?.list()?.toSet() ?: emptySet()
                            val newName = FileNameValidator.computeKeepBothName(existingNames, dst.name)
                            dst = File(dst.parentFile, newName)
                        }
                    }

                    // Conflict check
                    if (dst.exists() && dst.canonicalPath != src.canonicalPath) {
                        val resolution = stickyConflictChoice ?: run {
                            val deferred = CompletableDeferred<ConflictDecision?>()
                            conflictDeferred = deferred
                            _pendingConflict.value = ConflictPrompt(
                                operationId = opId,
                                sourceName = src.name,
                                sourcePath = src.absolutePath,
                                sourceSize = src.length(),
                                sourceModifiedAt = src.lastModified(),
                                existingName = dst.name,
                                existingPath = dst.absolutePath,
                                existingSize = dst.length(),
                                existingModifiedAt = dst.lastModified(),
                                isDirectory = false
                            )
                            val decision = deferred.await()
                            if (decision == null) {
                                cancelRequested = true
                                break
                            }
                            if (decision.applyToAll) stickyConflictChoice = decision.resolution
                            decision.resolution
                        }

                        when (resolution) {
                            ConflictResolution.SKIP -> {
                                anySkipped = true
                                journalDao.updateFileState(entry.id, "SKIPPED", 0L, null)
                                filesDone++
                                continue
                            }
                            ConflictResolution.KEEP_BOTH -> {
                                val existingNames = dst.parentFile?.list()?.toSet() ?: emptySet()
                                val newName = FileNameValidator.computeKeepBothName(existingNames, dst.name)
                                dst = File(dst.parentFile, newName)
                            }
                            ConflictResolution.REPLACE -> {
                                // Move existing to trash before replacing so it's recoverable
                                trashSingleFile(dst, destVolumeId, retentionDays)
                            }
                            ConflictResolution.ASK -> Unit
                        }
                    }

                    dst.parentFile?.mkdirs()

                    // Same-volume atomic rename when moving
                    if (isMove && src.renameTo(dst)) {
                        journalDao.updateFileState(entry.id, "DONE", dst.length(), null)
                        indexRepository.onPathRenamedOrMoved(src.absolutePath, dst, destVolumeId)
                        bytesCompleted += dst.length()
                        filesDone++
                        continue
                    }

                    // Copy via .partial file
                    journalDao.updateFileState(entry.id, "COPYING", 0L, null)
                    val partial = File(dst.parentFile, ".${dst.name}.partial")
                    copyFileWithProgress(src, partial) { chunkBytes ->
                        bytesCompleted += chunkBytes
                        _activeProgress.value = _activeProgress.value?.copy(bytesDone = bytesCompleted)
                    }

                    if (cancelRequested) {
                        partial.delete()
                        break
                    }

                    if (verifyChecksum || isMove) {
                        val srcHash = sha256(src)
                        val dstHash = sha256(partial)
                        if (srcHash != dstHash) {
                            partial.delete()
                            throw IllegalStateException("Checksum verification failed for ${src.name}")
                        }
                    }

                    if (!partial.renameTo(dst)) {
                        partial.copyTo(dst, overwrite = true)
                        partial.delete()
                    }
                    dst.setLastModified(src.lastModified())

                    if (isMove) {
                        if (src.delete()) {
                            indexRepository.onPathRenamedOrMoved(src.absolutePath, dst, destVolumeId)
                        } else {
                            anySkipped = true
                            indexRepository.upsertIndexedFile(dst, destVolumeId)
                        }
                    } else {
                        indexRepository.upsertIndexedFile(dst, destVolumeId)
                    }
                    journalDao.updateFileState(entry.id, "DONE", dst.length(), null)
                    filesDone++
                }

                if (isMove && !cancelRequested) {
                    // Remove ONLY empty moved directories bottom-up so skipped files are never lost
                    sources.filter { it.isDirectory && !it.path.startsWith("content://") }.forEach { dirNode ->
                        File(dirNode.path).walkBottomUp()
                            .filter { it.isDirectory }
                            .forEach { subDir ->
                                if (subDir.list().isNullOrEmpty() && subDir.delete()) {
                                    indexRepository.removeIndexedPath(subDir.absolutePath)
                                }
                            }
                    }
                    if (!anySkipped) clearClipboard()
                }

                val finalState = if (cancelRequested) "CANCELLED" else "COMPLETED"
                journalDao.updateJournalState(opId, finalState, System.currentTimeMillis())
                _activeProgress.value = null
                onComplete(Result.success(filesDone))
            } catch (e: Exception) {
                journalDao.updateJournalState(opId, "FAILED", System.currentTimeMillis())
                _activeProgress.value = null
                onComplete(Result.failure(e))
            }
        }
    }

    suspend fun moveToTrash(files: List<FileNode>, retentionDays: Int): Result<Int> =
        withContext(Dispatchers.IO) {
            var count = 0
            files.forEach { node ->
                val f = File(node.path)
                if (f.exists()) {
                    if (trashSingleFile(f, node.volumeId, retentionDays)) {
                        indexRepository.removeIndexedPath(f.absolutePath)
                        count++
                    }
                }
            }
            Result.success(count)
        }

    private suspend fun trashSingleFile(file: File, volumeId: String, retentionDays: Int): Boolean {
        val trashDir = resolveTrashDir(volumeId)
        val uniqueName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}_${file.name}"
        val trashedFile = File(trashDir, uniqueName)
        val size = if (file.isDirectory) file.walkTopDown().filter { it.isFile }.sumOf { it.length() } else file.length()
        val moved = file.renameTo(trashedFile) || run {
            if (file.isDirectory) {
                file.copyRecursively(trashedFile, overwrite = true) && file.deleteRecursively()
            } else {
                file.copyTo(trashedFile, overwrite = true)
                file.delete()
            }
        }
        if (moved) {
            val now = System.currentTimeMillis()
            val expires = if (retentionDays <= 0) 0L else now + retentionDays * 86_400_000L
            trashDao.insert(
                TrashEntryEntity(
                    originalPath = file.absolutePath,
                    trashedPath = trashedFile.absolutePath,
                    volumeId = volumeId,
                    name = file.name,
                    isDirectory = trashedFile.isDirectory,
                    size = size,
                    mime = com.example.util.CategoryDetector.guessMimeType(file.name),
                    deletedAt = now,
                    expiresAt = expires,
                    sourceFolderName = file.parentFile?.name ?: "Internal Storage"
                )
            )
        }
        return moved
    }

    suspend fun restoreFromTrash(entries: List<TrashEntryEntity>, overrideDestDir: String? = null): Result<Int> =
        withContext(Dispatchers.IO) {
            var restored = 0
            entries.forEach { entry ->
                val src = File(entry.trashedPath)
                if (!src.exists()) {
                    trashDao.deleteById(entry.id)
                    return@forEach
                }
                val intendedDest = if (overrideDestDir != null) {
                    File(overrideDestDir, entry.name)
                } else {
                    File(entry.originalPath)
                }
                intendedDest.parentFile?.mkdirs()

                val finalDest = if (intendedDest.exists()) {
                    val existingNames = intendedDest.parentFile?.list()?.toSet() ?: emptySet()
                    File(intendedDest.parentFile, FileNameValidator.computeKeepBothName(existingNames, intendedDest.name))
                } else {
                    intendedDest
                }

                val ok = src.renameTo(finalDest) || run {
                    if (src.isDirectory) {
                        src.copyRecursively(finalDest, overwrite = true) && src.deleteRecursively()
                    } else {
                        src.copyTo(finalDest, overwrite = true)
                        src.delete()
                    }
                }
                if (ok) {
                    trashDao.deleteById(entry.id)
                    indexRepository.upsertIndexedFile(finalDest, entry.volumeId)
                    restored++
                }
            }
            Result.success(restored)
        }

    suspend fun deleteFromTrashPermanently(entries: List<TrashEntryEntity>): Result<Int> =
        withContext(Dispatchers.IO) {
            var count = 0
            entries.forEach { entry ->
                val f = File(entry.trashedPath)
                if (!f.exists() || f.deleteRecursively()) {
                    trashDao.deleteById(entry.id)
                    count++
                }
            }
            Result.success(count)
        }

    suspend fun emptyTrash(): Result<Int> = withContext(Dispatchers.IO) {
        val trashRoot = resolveTrashDir("internal")
        trashRoot.listFiles()?.forEach { it.deleteRecursively() }
        File(context.filesDir, "trash").listFiles()?.forEach { it.deleteRecursively() }
        trashDao.clearAll()
        Result.success(1)
    }

    suspend fun permanentDelete(files: List<FileNode>): Result<Int> = withContext(Dispatchers.IO) {
        var count = 0
        files.forEach { node ->
            val f = File(node.path)
            if (f.exists() && f.deleteRecursively()) {
                indexRepository.removeIndexedPath(f.absolutePath)
                count++
            }
        }
        Result.success(count)
    }

    suspend fun purgeExpiredTrash(): Int = withContext(Dispatchers.IO) {
        val expired = trashDao.getExpired(System.currentTimeMillis())
        expired.forEach { entry ->
            File(entry.trashedPath).deleteRecursively()
            trashDao.deleteById(entry.id)
        }
        expired.size
    }

    suspend fun discardUnfinishedJournal(journal: OperationJournalEntity) {
        withContext(Dispatchers.IO) {
            val files = journalDao.getFilesForOperation(journal.operationId)
            files.forEach { entry ->
                File(File(entry.destinationPath).parentFile, ".${File(entry.destinationPath).name}.partial").delete()
            }
            journalDao.updateJournalState(journal.operationId, "CANCELLED", System.currentTimeMillis())
            _unfinishedJournal.value = null
        }
    }

    suspend fun resumeUnfinishedJournal(journal: OperationJournalEntity) {
        withContext(Dispatchers.IO) {
            _unfinishedJournal.value = null
            val parts = journal.detailsJson.split("::")
            if (parts.size < 2) {
                discardUnfinishedJournal(journal)
                return@withContext
            }
            val files = journalDao.getFilesForOperation(journal.operationId).filter { it.state != "DONE" }
            val nodes = files.mapNotNull {
                val f = File(it.sourcePath)
                if (f.exists()) {
                    FileNode(
                        volumeId = "internal",
                        path = f.absolutePath,
                        name = f.name,
                        isDirectory = f.isDirectory,
                        size = f.length(),
                        modifiedAt = f.lastModified()
                    )
                } else null
            }
            journalDao.updateJournalState(journal.operationId, "CANCELLED", System.currentTimeMillis())
            if (nodes.isNotEmpty()) {
                startCopyOrMove(
                    sources = nodes,
                    destFolderPath = parts[1],
                    destVolumeId = parts[0],
                    isMove = journal.type == OperationType.MOVE.name
                )
            }
        }
    }

    private fun resolveTrashDir(volumeId: String): File {
        val externalTrash = File(Environment.getExternalStorageDirectory(), ".sawlim-trash")
        return if (volumeId == "internal" && (externalTrash.exists() || externalTrash.mkdirs()) && externalTrash.canWrite()) {
            externalTrash
        } else {
            File(context.filesDir, "trash").apply { if (!exists()) mkdirs() }
        }
    }

    private fun copyFileWithProgress(src: File, dst: File, onChunk: (Int) -> Unit) {
        val buf = ByteArray(128 * 1024)
        FileInputStream(src).use { fis ->
            FileOutputStream(dst).use { fos ->
                while (!cancelRequested) {
                    val read = fis.read(buf)
                    if (read <= 0) break
                    fos.write(buf, 0, read)
                    onChunk(read)
                }
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(64 * 1024)
        FileInputStream(file).use { fis ->
            while (true) {
                val read = fis.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
