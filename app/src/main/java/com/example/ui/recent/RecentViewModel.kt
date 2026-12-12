package com.example.ui.recent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.index.IndexRepository
import com.example.data.prefs.AppPreferences
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class RecentDayBucket(val title: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    EARLIER_THIS_WEEK("Earlier this week"),
    EARLIER("Earlier")
}

data class RecentUiState(
    val selectedChip: String = "All",
    val showThumbnails: Boolean = true,
    val sortDescending: Boolean = true,
    val groups: Map<RecentDayBucket, List<FileNode>> = emptyMap(),
    val isEmpty: Boolean = true
)

class RecentViewModel(
    private val indexRepository: IndexRepository,
    preferences: AppPreferences
) : ViewModel() {

    private val _selectedChip = MutableStateFlow("All")
    private val _sortDescending = MutableStateFlow(true)
    private val _bucketFilter = MutableStateFlow<RecentDayBucket?>(null)

    val uiState: StateFlow<RecentUiState> = combine(
        indexRepository.recentFiles,
        _selectedChip,
        _sortDescending,
        _bucketFilter,
        preferences.preferences
    ) { allFiles, chip, desc, bucketFilter, prefs ->
        val filtered = allFiles.filter { node ->
            when (chip) {
                "Images" -> node.category == FileCategory.IMAGES
                "Videos" -> node.category == FileCategory.VIDEOS
                "Documents" -> node.category == FileCategory.DOCUMENTS
                "Audio" -> node.category == FileCategory.AUDIO
                "Downloads" -> node.parentPath.contains("Download", ignoreCase = true)
                else -> true
            }
        }
        val sorted = if (desc) filtered.sortedByDescending { it.modifiedAt } else filtered.sortedBy { it.modifiedAt }
        val grouped = groupByDay(sorted).let { map ->
            if (bucketFilter != null) map.filterKeys { it == bucketFilter } else map
        }
        RecentUiState(
            selectedChip = chip,
            showThumbnails = prefs.showThumbnails,
            sortDescending = desc,
            groups = grouped,
            isEmpty = grouped.isEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RecentUiState()
    )

    fun selectChip(chip: String) {
        _selectedChip.value = chip
        _bucketFilter.value = null
    }

    fun filterBucket(bucket: RecentDayBucket?) {
        _bucketFilter.value = bucket
    }

    fun toggleSortOrder() {
        _sortDescending.value = !_sortDescending.value
    }

    fun clearRecents() {
        viewModelScope.launch { indexRepository.clearRecents() }
    }

    companion object {
        fun groupByDay(files: List<FileNode>, nowMillis: Long = System.currentTimeMillis()): Map<RecentDayBucket, List<FileNode>> {
            val calToday = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfToday = calToday.timeInMillis
            val startOfYesterday = startOfToday - 86_400_000L
            val startOfWeek = startOfToday - 6L * 86_400_000L

            val linked = linkedMapOf<RecentDayBucket, MutableList<FileNode>>()
            files.forEach { file ->
                val bucket = when {
                    file.modifiedAt >= startOfToday -> RecentDayBucket.TODAY
                    file.modifiedAt >= startOfYesterday -> RecentDayBucket.YESTERDAY
                    file.modifiedAt >= startOfWeek -> RecentDayBucket.EARLIER_THIS_WEEK
                    else -> RecentDayBucket.EARLIER
                }
                linked.getOrPut(bucket) { mutableListOf() }.add(file)
            }
            return linked
        }
    }

    class Factory(
        private val indexRepository: IndexRepository,
        private val preferences: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecentViewModel(indexRepository, preferences) as T
        }
    }
}
