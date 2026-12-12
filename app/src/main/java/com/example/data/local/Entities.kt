package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "file_index",
    indices = [
        Index(value = ["volumeId", "path"], unique = true),
        Index(value = ["category"]),
        Index(value = ["parentPath"]),
        Index(value = ["size"]),
        Index(value = ["modifiedAt"])
    ]
)
data class FileIndexEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val volumeId: String,
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val modifiedAt: Long,
    val createdAt: Long,
    val mime: String,
    val category: String,
    val parentPath: String,
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Long? = null,
    val favourite: Boolean = false,
    val trashed: Boolean = false,
    val hash: String? = null,
    val contentSnippet: String = "",
    val indexedAt: Long
)

@Fts4(contentEntity = FileIndexEntity::class)
@Entity(tableName = "file_fts")
data class FileFtsEntity(
    @PrimaryKey @ColumnInfo(name = "rowid") val rowId: Int,
    val name: String,
    val contentSnippet: String
)

@Entity(
    tableName = "trash_entry",
    indices = [Index(value = ["trashedPath"], unique = true)]
)
data class TrashEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalPath: String,
    val trashedPath: String,
    val volumeId: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val mime: String,
    val deletedAt: Long,
    val expiresAt: Long,
    val sourceFolderName: String
)

@Entity(tableName = "favourite")
data class FavouriteEntity(
    @PrimaryKey val path: String,
    val volumeId: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val modifiedAt: Long,
    val mime: String,
    val category: String,
    val addedAt: Long
)

@Entity(tableName = "recent_entry")
data class RecentEntryEntity(
    @PrimaryKey val path: String,
    val volumeId: String,
    val name: String,
    val size: Long,
    val mime: String,
    val category: String,
    val lastOpenedAt: Long,
    val lastModifiedSeen: Long
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val filtersJson: String = "",
    val createdAt: Long
)

@Entity(tableName = "operation_journal")
data class OperationJournalEntity(
    @PrimaryKey val operationId: String,
    val type: String,
    val state: String, // RUNNING, PAUSED, COMPLETED, CANCELLED, FAILED
    val startedAt: Long,
    val updatedAt: Long,
    val detailsJson: String
)

@Entity(
    tableName = "operation_file",
    indices = [Index(value = ["operationId"])]
)
data class OperationFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operationId: String,
    val sourcePath: String,
    val destinationPath: String,
    val isDirectory: Boolean,
    val totalBytes: Long,
    val state: String, // PENDING, COPYING, VERIFIED, DONE, FAILED
    val bytesDone: Long,
    val error: String? = null
)
