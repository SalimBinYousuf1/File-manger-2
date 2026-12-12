package com.example

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.fs.VolumeResolver
import com.example.data.index.IndexRepository
import com.example.data.local.FileManagerDatabase
import com.example.data.prefs.AppPreferences
import com.example.domain.ops.FileOperationsEngine
import com.example.domain.safe.SafeFolderEngine
import com.example.service.IndexWorker
import com.example.service.OperationService
import com.example.service.TrashCleanupWorker
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val preferences = AppPreferences(context)
    val database = FileManagerDatabase.getInstance(context)
    val volumeResolver = VolumeResolver(context)
    val indexRepository = IndexRepository(
        context = context,
        volumeResolver = volumeResolver,
        fileIndexDao = database.fileIndexDao(),
        favouriteDao = database.favouriteDao(),
        recentDao = database.recentDao(),
        searchHistoryDao = database.searchHistoryDao(),
        preferences = preferences
    )
    val operationsEngine = FileOperationsEngine(
        context = context,
        journalDao = database.operationJournalDao(),
        trashDao = database.trashDao(),
        indexRepository = indexRepository
    )
    val safeFolderEngine = SafeFolderEngine(context)
}

class FileManagerApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        OperationService.ensureChannels(this)
        container.operationsEngine.checkForUnfinishedOperations()
        scheduleBackgroundWorkers()
    }

    private fun scheduleBackgroundWorkers() {
        runCatching {
            val wm = WorkManager.getInstance(this)
            val trashCleanup = PeriodicWorkRequestBuilder<TrashCleanupWorker>(1, TimeUnit.DAYS).build()
            wm.enqueueUniquePeriodicWork(
                "daily_trash_cleanup",
                ExistingPeriodicWorkPolicy.KEEP,
                trashCleanup
            )
            val dailyIndex = PeriodicWorkRequestBuilder<IndexWorker>(1, TimeUnit.DAYS).build()
            wm.enqueueUniquePeriodicWork(
                "daily_index_repair",
                ExistingPeriodicWorkPolicy.KEEP,
                dailyIndex
            )
        }
    }
}
