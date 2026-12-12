package com.example.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.FileManagerApp
import kotlinx.coroutines.flow.first

class IndexWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = runCatching {
        val container = (applicationContext as FileManagerApp).container
        val prefs = container.preferences.preferences.first()
        container.indexRepository.rebuildIndex(includeTextContent = prefs.contentIndexEnabled)
        Result.success()
    }.getOrElse {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
}

class TrashCleanupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = runCatching {
        val container = (applicationContext as FileManagerApp).container
        container.operationsEngine.purgeExpiredTrash()
        Result.success()
    }.getOrElse {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
}
