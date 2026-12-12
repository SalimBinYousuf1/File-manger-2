package com.example.domain.model

enum class FileCategory(val label: String) {
    ALL("All"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    DOCUMENTS("Documents"),
    AUDIO("Audio"),
    DOWNLOADS("Downloads"),
    APPS("Apps"),
    ARCHIVES("Archives"),
    OTHER("Other"),
    FOLDERS("Folders")
}

enum class SortOption(val label: String) {
    NAME("Name"),
    DATE("Date modified"),
    SIZE("Size"),
    TYPE("Type")
}

enum class ViewMode {
    LIST,
    GRID
}

data class SortConfig(
    val option: SortOption = SortOption.NAME,
    val ascending: Boolean = true,
    val foldersFirst: Boolean = true
)

data class FileNode(
    val volumeId: String,
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val modifiedAt: Long,
    val createdAt: Long = modifiedAt,
    val mimeType: String = "",
    val category: FileCategory = FileCategory.OTHER,
    val parentPath: String = "",
    val itemCount: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Long? = null,
    val isFavourite: Boolean = false,
    val isTrashed: Boolean = false,
    val isLimited: Boolean = false,
    val isReadOnly: Boolean = false,
    val isSafUri: Boolean = false
) {
    val uniqueKey: String get() = "$volumeId::$path"
    val extension: String
        get() = if (isDirectory) "" else name.substringAfterLast('.', "").lowercase()
}

data class StorageVolumeInfo(
    val id: String,
    val name: String,
    val rootPath: String,
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long,
    val isRemovable: Boolean = false,
    val isCloudOrSaf: Boolean = false,
    val isReadOnly: Boolean = false
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f) else 0f

    val usedPercent: Int
        get() = ((usedFraction * 100f).toInt()).coerceIn(0, 100)
}

enum class OperationType(val displayName: String) {
    COPY("Copy"),
    MOVE("Move"),
    DELETE_TO_TRASH("Move to Trash"),
    PERMANENT_DELETE("Delete Permanently"),
    RENAME("Rename"),
    CREATE_FOLDER("Create Folder"),
    COMPRESS("Compress"),
    EXTRACT("Extract"),
    MOVE_TO_SAFE("Move to Safe Folder"),
    MOVE_OUT_OF_SAFE("Move out of Safe Folder"),
    RESTORE_FROM_TRASH("Restore"),
    BATCH_RENAME("Batch Rename")
}

enum class ConflictResolution(val label: String) {
    ASK("Ask"),
    KEEP_BOTH("Keep both"),
    SKIP("Skip"),
    REPLACE("Replace")
}

data class ConflictPrompt(
    val operationId: String,
    val sourceName: String,
    val sourcePath: String,
    val sourceSize: Long,
    val sourceModifiedAt: Long,
    val existingName: String,
    val existingPath: String,
    val existingSize: Long,
    val existingModifiedAt: Long,
    val isDirectory: Boolean
)

data class ConflictDecision(
    val resolution: ConflictResolution,
    val applyToAll: Boolean
)

data class OperationProgress(
    val operationId: String,
    val type: OperationType,
    val currentFileName: String,
    val filesDone: Int,
    val totalFiles: Int,
    val bytesDone: Long,
    val totalBytes: Long,
    val isPaused: Boolean = false,
    val isComplete: Boolean = false,
    val errorMessage: String? = null,
    val insufficientSpaceVolume: String? = null
) {
    val fraction: Float
        get() = when {
            totalBytes > 0L -> (bytesDone.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
            totalFiles > 0 -> (filesDone.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

data class SearchFilters(
    val category: FileCategory? = null,
    val dateFromMillis: Long? = null,
    val dateToMillis: Long? = null,
    val minSizeBytes: Long? = null,
    val maxSizeBytes: Long? = null,
    val folderPath: String? = null
) {
    val hasAnyFilter: Boolean
        get() = category != null || dateFromMillis != null || dateToMillis != null ||
            minSizeBytes != null || maxSizeBytes != null || folderPath != null
}
