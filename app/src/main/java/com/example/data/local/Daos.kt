package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class CategoryStatsRow(
    val category: String,
    val itemCount: Long,
    val totalSize: Long
)

@Dao
interface FileIndexDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FileIndexEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FileIndexEntity)

    @Query("DELETE FROM file_index WHERE volumeId = :volumeId AND indexedAt < :beforeTimestamp")
    suspend fun deleteStale(volumeId: String, beforeTimestamp: Long)

    @Query("DELETE FROM file_index WHERE path = :path")
    suspend fun deleteByPath(path: String)

    @Query("DELETE FROM file_index")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM file_index WHERE trashed = 0 AND isDirectory = 0")
    fun observeTotalFileCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM file_index WHERE trashed = 0 AND isDirectory = 1")
    fun observeTotalFolderCount(): Flow<Int>

    @Query("SELECT category, COUNT(*) AS itemCount, COALESCE(SUM(size), 0) AS totalSize FROM file_index WHERE trashed = 0 AND isDirectory = 0 GROUP BY category")
    fun observeCategoryStats(): Flow<List<CategoryStatsRow>>

    @Query("SELECT * FROM file_index WHERE trashed = 0 AND isDirectory = 0 AND category = :category ORDER BY modifiedAt DESC")
    suspend fun getByCategory(category: String): List<FileIndexEntity>

    @Query("SELECT * FROM file_index WHERE trashed = 0 AND isDirectory = 0 AND size >= :minSizeBytes ORDER BY size DESC")
    fun observeLargeFiles(minSizeBytes: Long): Flow<List<FileIndexEntity>>

    @Query("SELECT * FROM file_index WHERE trashed = 0 AND isDirectory = 0 AND size > 0 GROUP BY size HAVING COUNT(*) > 1")
    suspend fun getDuplicateSizeCandidates(): List<FileIndexEntity>

    @Query("SELECT * FROM file_index WHERE trashed = 0 AND isDirectory = 0 AND size IN (SELECT size FROM file_index WHERE trashed = 0 AND isDirectory = 0 AND size > 0 GROUP BY size HAVING COUNT(*) > 1) ORDER BY size DESC")
    suspend fun getAllFilesWithDuplicateSizes(): List<FileIndexEntity>

    @Query("""
        SELECT fi.* FROM file_index fi
        JOIN file_fts fts ON fi.id = fts.rowid
        WHERE file_fts MATCH :ftsQuery
          AND fi.trashed = 0
          AND (:category IS NULL OR fi.category = :category)
          AND (:dateFrom IS NULL OR fi.modifiedAt >= :dateFrom)
          AND (:dateTo IS NULL OR fi.modifiedAt <= :dateTo)
          AND (:minSize IS NULL OR fi.size >= :minSize)
          AND (:maxSize IS NULL OR fi.size <= :maxSize)
        ORDER BY fi.modifiedAt DESC
        LIMIT 500
    """)
    suspend fun searchFts(
        ftsQuery: String,
        category: String?,
        dateFrom: Long?,
        dateTo: Long?,
        minSize: Long?,
        maxSize: Long?
    ): List<FileIndexEntity>

    @Query("""
        SELECT * FROM file_index
        WHERE trashed = 0
          AND (:namePattern = '' OR name LIKE '%' || :namePattern || '%')
          AND (:category IS NULL OR category = :category)
          AND (:dateFrom IS NULL OR modifiedAt >= :dateFrom)
          AND (:dateTo IS NULL OR modifiedAt <= :dateTo)
          AND (:minSize IS NULL OR size >= :minSize)
          AND (:maxSize IS NULL OR size <= :maxSize)
        ORDER BY modifiedAt DESC
        LIMIT 500
    """)
    suspend fun searchFiltered(
        namePattern: String,
        category: String?,
        dateFrom: Long?,
        dateTo: Long?,
        minSize: Long?,
        maxSize: Long?
    ): List<FileIndexEntity>

    @Query("UPDATE file_index SET favourite = :isFavourite WHERE path = :path")
    suspend fun updateFavouriteFlag(path: String, isFavourite: Boolean)

    @Query("SELECT parentPath AS category, COUNT(*) AS itemCount, COALESCE(SUM(size), 0) AS totalSize FROM file_index WHERE trashed = 0 AND isDirectory = 0 GROUP BY parentPath ORDER BY totalSize DESC LIMIT 10")
    fun observeTopFoldersBySize(): Flow<List<CategoryStatsRow>>
}

@Dao
interface TrashDao {
    @Query("SELECT * FROM trash_entry ORDER BY deletedAt DESC")
    fun observeAll(): Flow<List<TrashEntryEntity>>

    @Query("SELECT COUNT(*) FROM trash_entry")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TrashEntryEntity)

    @Query("DELETE FROM trash_entry WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM trash_entry")
    suspend fun clearAll()

    @Query("SELECT * FROM trash_entry WHERE expiresAt > 0 AND expiresAt <= :nowMillis")
    suspend fun getExpired(nowMillis: Long): List<TrashEntryEntity>
}

@Dao
interface FavouriteDao {
    @Query("SELECT * FROM favourite ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavouriteEntity>>

    @Query("SELECT path FROM favourite")
    fun observePaths(): Flow<List<String>>

    @Query("SELECT path FROM favourite")
    suspend fun getPaths(): List<String>

    @Query("SELECT COUNT(*) FROM favourite")
    fun observeCount(): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM favourite WHERE path = :path)")
    fun observeIsFavourite(path: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favourite WHERE path = :path)")
    suspend fun isFavourite(path: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FavouriteEntity)

    @Query("DELETE FROM favourite WHERE path = :path")
    suspend fun deleteByPath(path: String)

    @Query("UPDATE favourite SET path = :newPath, name = :newName, volumeId = :newVolumeId WHERE path = :oldPath")
    suspend fun updatePath(oldPath: String, newPath: String, newName: String, newVolumeId: String)
}

@Dao
interface RecentDao {
    @Query("SELECT * FROM recent_entry ORDER BY lastOpenedAt DESC LIMIT 200")
    fun observeAll(): Flow<List<RecentEntryEntity>>

    @Query("SELECT COUNT(*) FROM recent_entry")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: RecentEntryEntity)

    @Query("DELETE FROM recent_entry WHERE path = :path")
    suspend fun deleteByPath(path: String)

    @Query("UPDATE recent_entry SET path = :newPath, name = :newName, volumeId = :newVolumeId WHERE path = :oldPath")
    suspend fun updatePath(oldPath: String, newPath: String, newName: String, newVolumeId: String)

    @Query("DELETE FROM recent_entry")
    suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY createdAt DESC LIMIT 20")
    fun observeHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteByQuery(query: String)

    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY createdAt DESC LIMIT 20)")
    suspend fun trimTo20()

    @Query("DELETE FROM search_history")
    suspend fun clearAll()

    @Transaction
    suspend fun recordQuery(query: String, filtersJson: String, createdAt: Long) {
        deleteByQuery(query)
        insert(SearchHistoryEntity(query = query, filtersJson = filtersJson, createdAt = createdAt))
        trimTo20()
    }
}

@Dao
interface OperationJournalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournal(journal: OperationJournalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiles(files: List<OperationFileEntity>)

    @Query("UPDATE operation_file SET state = :state, bytesDone = :bytesDone, error = :error WHERE id = :id")
    suspend fun updateFileState(id: Long, state: String, bytesDone: Long, error: String?)

    @Query("UPDATE operation_journal SET state = :state, updatedAt = :updatedAt WHERE operationId = :operationId")
    suspend fun updateJournalState(operationId: String, state: String, updatedAt: Long)

    @Query("SELECT * FROM operation_journal WHERE state IN ('RUNNING', 'PAUSED') ORDER BY updatedAt DESC")
    suspend fun getUnfinishedJournals(): List<OperationJournalEntity>

    @Query("SELECT * FROM operation_file WHERE operationId = :operationId ORDER BY id ASC")
    suspend fun getFilesForOperation(operationId: String): List<OperationFileEntity>
}
