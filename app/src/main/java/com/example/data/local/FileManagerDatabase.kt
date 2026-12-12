package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FileIndexEntity::class,
        FileFtsEntity::class,
        TrashEntryEntity::class,
        FavouriteEntity::class,
        RecentEntryEntity::class,
        SearchHistoryEntity::class,
        OperationJournalEntity::class,
        OperationFileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FileManagerDatabase : RoomDatabase() {
    abstract fun fileIndexDao(): FileIndexDao
    abstract fun trashDao(): TrashDao
    abstract fun favouriteDao(): FavouriteDao
    abstract fun recentDao(): RecentDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun operationJournalDao(): OperationJournalDao

    companion object {
        @Volatile
        private var INSTANCE: FileManagerDatabase? = null

        fun getInstance(context: Context): FileManagerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FileManagerDatabase::class.java,
                    "file_manager.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
