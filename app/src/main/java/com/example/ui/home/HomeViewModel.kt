package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.fs.VolumeResolver
import com.example.data.index.IndexRepository
import com.example.data.prefs.AppPreferences
import com.example.domain.model.FileCategory
import com.example.domain.model.StorageVolumeInfo
import com.example.domain.ops.FileOperationsEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val internalVolume: StorageVolumeInfo? = null,
    val allVolumes: List<StorageVolumeInfo> = emptyList(),
    val recentCount: Int = 0,
    val favouriteCount: Int = 0,
    val trashCount: Int = 0,
    val categoryCounts: Map<FileCategory, Int> = emptyMap(),
    val hasAllFilesAccess: Boolean = true,
    val bannerDismissed: Boolean = false,
    val isIndexing: Boolean = false,
    val indexedCount: Int = 0
)

class HomeViewModel(
    private val volumeResolver: VolumeResolver,
    private val indexRepository: IndexRepository,
    private val operationsEngine: FileOperationsEngine,
    private val preferences: AppPreferences
) : ViewModel() {

    private val _volumes = MutableStateFlow<List<StorageVolumeInfo>>(emptyList())
    private val _bannerDismissed = MutableStateFlow(false)
    private val _hasAllFilesAccess = MutableStateFlow(volumeResolver.hasAllFilesAccess())

    val uiState: StateFlow<HomeUiState> = combine(
        _volumes,
        indexRepository.recentFiles,
        indexRepository.favouriteCount,
        operationsEngine.trashCount,
        indexRepository.categoryStats,
        _hasAllFilesAccess,
        _bannerDismissed,
        indexRepository.indexProgress
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val vols = values[0] as List<StorageVolumeInfo>
        @Suppress("UNCHECKED_CAST")
        val recents = values[1] as List<*>
        val favCount = values[2] as Int
        val trashCnt = values[3] as Int
        @Suppress("UNCHECKED_CAST")
        val catRows = values[4] as List<com.example.data.local.CategoryStatsRow>
        val allAccess = values[5] as Boolean
        val dismissed = values[6] as Boolean
        val idxProg = values[7] as com.example.data.index.IndexProgress

        val countsMap = mutableMapOf<FileCategory, Int>()
        catRows.forEach { row ->
            val cat = runCatching { FileCategory.valueOf(row.category) }.getOrNull()
            if (cat != null) countsMap[cat] = row.itemCount.toInt()
        }

        HomeUiState(
            internalVolume = vols.firstOrNull { it.id == "internal" },
            allVolumes = vols,
            recentCount = recents.size,
            favouriteCount = favCount,
            trashCount = trashCnt,
            categoryCounts = countsMap,
            hasAllFilesAccess = allAccess,
            bannerDismissed = dismissed,
            isIndexing = idxProg.isIndexing,
            indexedCount = idxProg.indexedCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    init {
        refresh()
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            indexRepository.rebuildIndex(includeTextContent = prefs.contentIndexEnabled)
        }
    }

    fun refresh() {
        _hasAllFilesAccess.value = volumeResolver.hasAllFilesAccess()
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            _volumes.value = volumeResolver.getVolumes(prefs.safTreeUris)
        }
    }

    fun dismissLimitedAccessBanner() {
        _bannerDismissed.value = true
    }

    class Factory(
        private val volumeResolver: VolumeResolver,
        private val indexRepository: IndexRepository,
        private val operationsEngine: FileOperationsEngine,
        private val preferences: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(volumeResolver, indexRepository, operationsEngine, preferences) as T
        }
    }
}
