package com.example.ui.files

import android.content.Context
import android.net.Uri
import android.os.StatFs
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.fs.InstalledAppItem
import com.example.data.fs.VolumeResolver
import com.example.data.index.IndexRepository
import com.example.data.prefs.AppPreferences
import com.example.domain.archive.ArchiveEngine
import com.example.domain.archive.ArchiveResult
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.SortConfig
import com.example.domain.model.SortOption
import com.example.domain.model.StorageVolumeInfo
import com.example.domain.model.ViewMode
import com.example.domain.ops.ClipboardState
import com.example.domain.ops.FileOperationsEngine
import com.example.domain.safe.SafeFolderEngine
import com.example.util.AndroidFileIntents
import com.example.util.FileNameValidator
import com.example.util.NameValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class FolderUiState(
    val title: String = "Internal Storage",
    val volumeId: String = "internal",
    val currentPath: String = "",
    val rootPath: String = "",
    val categoryMode: FileCategory? = null,
    val allItems: List<FileNode> = emptyList(),
    val visiblePageCount: Int = 300,
    val installedApps: List<InstalledAppItem> = emptyList(),
    val isLoading: Boolean = false,
    val isLimitedFolder: Boolean = false,
    val isReadOnly: Boolean = false,
    val sortConfig: SortConfig = SortConfig(),
    val viewMode: ViewMode = ViewMode.LIST,
    val showThumbnails: Boolean = true,
    val selectionMode: Boolean = false,
    val selectedPaths: Set<String> = emptySet(),
    val selectionFilterChip: String = "All",
    val clipboard: ClipboardState = ClipboardState(),
    val volumes: List<StorageVolumeInfo> = emptyList(),
    val favouritePaths: Set<String> = emptySet(),
    val confirmBeforeDelete: Boolean = true
) {
    val displayedItems: List<FileNode>
        get() {
            val filtered = if (!selectionMode || selectionFilterChip == "All") {
                allItems
            } else {
                allItems.filter { node ->
                    when (selectionFilterChip) {
                        "Images" -> node.category == FileCategory.IMAGES
                        "Videos" -> node.category == FileCategory.VIDEOS
                        "Documents" -> node.category == FileCategory.DOCUMENTS
                        "Audio" -> node.category == FileCategory.AUDIO
                        "Archives" -> node.category == FileCategory.ARCHIVES
                        else -> true
                    }
                }
            }
            return filtered.take(visiblePageCount)
        }

    val selectedNodes: List<FileNode>
        get() = allItems.filter { it.path in selectedPaths }

    val hiddenSelectedCount: Int
        get() {
            val visibleSet = displayedItems.map { it.path }.toSet()
            return selectedPaths.count { it !in visibleSet }
        }
}

class FilesViewModel(
    private val volumeResolver: VolumeResolver,
    private val indexRepository: IndexRepository,
    val operationsEngine: FileOperationsEngine,
    private val safeFolderEngine: SafeFolderEngine,
    private val preferences: AppPreferences
) : ViewModel() {

    private val _volumes = MutableStateFlow<List<StorageVolumeInfo>>(emptyList())
    private val _title = MutableStateFlow("Internal Storage")
    private val _volumeId = MutableStateFlow("internal")
    private val _currentPath = MutableStateFlow(volumeResolver.getInternalRootPath())
    private val _rootPath = MutableStateFlow(volumeResolver.getInternalRootPath())
    private val _categoryMode = MutableStateFlow<FileCategory?>(null)
    private val _allItems = MutableStateFlow<List<FileNode>>(emptyList())
    private val _visiblePageCount = MutableStateFlow(300)
    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    private val _isLoading = MutableStateFlow(false)
    private val _isLimitedFolder = MutableStateFlow(false)
    private val _isReadOnly = MutableStateFlow(false)
    private val _sortConfig = MutableStateFlow(SortConfig())
    private val _viewMode = MutableStateFlow(ViewMode.LIST)
    private val _selectionMode = MutableStateFlow(false)
    private val _selectedPaths = MutableStateFlow<Set<String>>(emptySet())
    private val _selectionFilterChip = MutableStateFlow("All")
    private val _safBackStack = ArrayDeque<String>()

    val uiState: StateFlow<FolderUiState> = combine(
        _volumes,
        _title,
        _volumeId,
        _currentPath,
        _rootPath,
        _categoryMode,
        _allItems,
        _visiblePageCount,
        _installedApps,
        _isLoading,
        _isLimitedFolder,
        _isReadOnly,
        _sortConfig,
        _viewMode,
        _selectionMode,
        _selectedPaths,
        _selectionFilterChip,
        operationsEngine.clipboard,
        indexRepository.favouritePaths,
        preferences.preferences
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val vols = arr[0] as List<StorageVolumeInfo>
        val title = arr[1] as String
        val volId = arr[2] as String
        val curPath = arr[3] as String
        val rootPath = arr[4] as String
        val catMode = arr[5] as FileCategory?
        @Suppress("UNCHECKED_CAST")
        val items = arr[6] as List<FileNode>
        val pageCnt = arr[7] as Int
        @Suppress("UNCHECKED_CAST")
        val apps = arr[8] as List<InstalledAppItem>
        val loading = arr[9] as Boolean
        val limited = arr[10] as Boolean
        val readOnly = arr[11] as Boolean
        val sortCfg = arr[12] as SortConfig
        val viewMode = arr[13] as ViewMode
        val selMode = arr[14] as Boolean
        @Suppress("UNCHECKED_CAST")
        val selPaths = arr[15] as Set<String>
        val selChip = arr[16] as String
        val clip = arr[17] as ClipboardState
        @Suppress("UNCHECKED_CAST")
        val favs = arr[18] as Set<String>
        val prefs = arr[19] as com.example.data.prefs.UserPreferences

        FolderUiState(
            title = title,
            volumeId = volId,
            currentPath = curPath,
            rootPath = rootPath,
            categoryMode = catMode,
            allItems = items.map { it.copy(isFavourite = it.path in favs) },
            visiblePageCount = pageCnt,
            installedApps = apps,
            isLoading = loading,
            isLimitedFolder = limited,
            isReadOnly = readOnly,
            sortConfig = sortCfg,
            viewMode = viewMode,
            showThumbnails = prefs.showThumbnails,
            selectionMode = selMode,
            selectedPaths = selPaths,
            selectionFilterChip = selChip,
            clipboard = clip,
            volumes = vols,
            favouritePaths = favs,
            confirmBeforeDelete = prefs.confirmBeforeDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FolderUiState()
    )

    init {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            _sortConfig.value = SortConfig(
                option = prefs.defaultSortOption,
                ascending = prefs.defaultSortAscending,
                foldersFirst = prefs.foldersFirst
            )
            _viewMode.value = prefs.defaultViewMode
            refreshVolumes()
        }
    }

    fun refreshVolumes() {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            _volumes.value = volumeResolver.getVolumes(prefs.safTreeUris)
        }
    }

    fun addSafTreeUri(uri: Uri) {
        viewModelScope.launch {
            preferences.addSafTreeUri(uri.toString())
            refreshVolumes()
        }
    }

    fun openFolder(volumeId: String, path: String) {
        openFolderInternal(volumeId, path, pushSafStack = true)
    }

    private fun openFolderInternal(volumeId: String, path: String, pushSafStack: Boolean) {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            val vols = volumeResolver.getVolumes(prefs.safTreeUris)
            _volumes.value = vols
            val vol = vols.firstOrNull { it.id == volumeId }
            val resolvedRoot = vol?.rootPath ?: volumeResolver.getInternalRootPath()
            val targetPath = path.ifBlank { resolvedRoot }

            val prevPath = _currentPath.value
            val prevVol = _volumeId.value
            if (!targetPath.startsWith("content://") || targetPath == resolvedRoot || prevVol != volumeId) {
                _safBackStack.clear()
            } else if (pushSafStack && prevPath.startsWith("content://") && prevPath != targetPath) {
                _safBackStack.addLast(prevPath)
            }

            _categoryMode.value = null
            _volumeId.value = volumeId
            _rootPath.value = resolvedRoot
            _currentPath.value = targetPath
            _visiblePageCount.value = 300
            _selectionMode.value = false
            _selectedPaths.value = emptySet()

            _title.value = if (targetPath == resolvedRoot) {
                vol?.name ?: "Internal Storage"
            } else {
                volumeResolver.resolveDisplayName(targetPath).ifEmpty { vol?.name ?: "Folder" }
            }

            preferences.setLastState("files", volumeId, targetPath)
            loadCurrentDirectory()
        }
    }

    fun openCategory(category: FileCategory) {
        viewModelScope.launch {
            _categoryMode.value = category
            _title.value = category.label
            _visiblePageCount.value = 300
            _selectionMode.value = false
            _selectedPaths.value = emptySet()
            _isLoading.value = true
            val prefs = preferences.preferences.first()
            if (category == FileCategory.APPS) {
                _installedApps.value = volumeResolver.getVisibleInstalledApps()
            }
            val list = indexRepository.getCategoryFiles(category, prefs.showHiddenFiles)
            _allItems.value = volumeResolver.sortNodes(list, _sortConfig.value)
            _isLoading.value = false
        }
    }

    fun loadCurrentDirectory() {
        val cat = _categoryMode.value
        if (cat != null) {
            openCategory(cat)
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            val prefs = preferences.preferences.first()
            val cur = _currentPath.value
            val volId = _volumeId.value
            _isLimitedFolder.value = volumeResolver.isLimitedAndroidRestrictedPath(cur)
            _isReadOnly.value = !volumeResolver.isLocationWritable(cur)
            val nodes = volumeResolver.listFolder(
                volumeId = volId,
                folderPath = cur,
                showHidden = prefs.showHiddenFiles,
                sortConfig = _sortConfig.value
            )
            _allItems.value = nodes
            _isLoading.value = false
        }
    }

    fun loadNextPage() {
        val total = _allItems.value.size
        if (_visiblePageCount.value < total) {
            _visiblePageCount.value = (_visiblePageCount.value + 300).coerceAtMost(total)
        }
    }

    fun setSortOption(option: SortOption, ascending: Boolean? = null, foldersFirst: Boolean? = null) {
        val cur = _sortConfig.value
        val next = SortConfig(
            option = option,
            ascending = ascending ?: if (cur.option == option) !cur.ascending else true,
            foldersFirst = foldersFirst ?: cur.foldersFirst
        )
        _sortConfig.value = next
        _allItems.value = volumeResolver.sortNodes(_allItems.value, next)
        viewModelScope.launch {
            preferences.setDefaultSort(next.option, next.ascending)
            preferences.setFoldersFirst(next.foldersFirst)
        }
    }

    fun setViewMode(mode: ViewMode) {
        _viewMode.value = mode
        viewModelScope.launch { preferences.setDefaultViewMode(mode) }
    }

    fun navigateUp(): Boolean {
        if (_selectionMode.value) {
            exitSelectionMode()
            return true
        }
        if (_categoryMode.value != null) {
            _categoryMode.value = null
            return false
        }
        val cur = _currentPath.value.trimEnd('/')
        val root = _rootPath.value.trimEnd('/')
        if (cur.startsWith("content://")) {
            val prevSaf = _safBackStack.removeLastOrNull() ?: return false
            openFolderInternal(_volumeId.value, prevSaf, pushSafStack = false)
            return true
        }
        if (cur == root) {
            return false
        }
        val parent = File(cur).parent ?: return false
        openFolderInternal(_volumeId.value, parent, pushSafStack = false)
        return true
    }

    fun enterSelectionMode(initialFile: FileNode) {
        _selectionMode.value = true
        _selectedPaths.value = setOf(initialFile.path)
        _selectionFilterChip.value = "All"
    }

    fun toggleSelection(file: FileNode) {
        val current = _selectedPaths.value.toMutableSet()
        if (file.path in current) current.remove(file.path) else current.add(file.path)
        _selectedPaths.value = current
    }

    fun selectAllVisible() {
        _selectedPaths.value = uiState.value.displayedItems.map { it.path }.toSet()
    }

    fun exitSelectionMode() {
        _selectionMode.value = false
        _selectedPaths.value = emptySet()
        _selectionFilterChip.value = "All"
    }

    fun setSelectionFilterChip(chip: String) {
        _selectionFilterChip.value = chip
    }

    fun recordOpenedFile(node: FileNode) {
        viewModelScope.launch { indexRepository.recordRecentOpen(node) }
    }

    fun toggleFavourite(node: FileNode, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val isNowFav = indexRepository.toggleFavourite(node)
            onDone(isNowFav)
        }
    }

    fun deleteToTrash(nodes: List<FileNode>, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            val res = operationsEngine.moveToTrash(nodes, prefs.trashRetentionDays)
            exitSelectionMode()
            loadCurrentDirectory()
            onDone(res.getOrDefault(0))
        }
    }

    fun pasteHere(onMessage: (String) -> Unit) {
        val clip = operationsEngine.clipboard.value
        if (clip.isEmpty) return
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            operationsEngine.startCopyOrMove(
                sources = clip.files,
                destFolderPath = _currentPath.value,
                destVolumeId = _volumeId.value,
                isMove = clip.isCut,
                defaultConflictResolution = prefs.conflictDefault,
                verifyChecksum = prefs.verifyCopiesWithChecksum,
                retentionDays = prefs.trashRetentionDays,
                showNotifications = prefs.keepOperationNotifications
            ) { res ->
                loadCurrentDirectory()
                val msg = if (res.isSuccess) {
                    "${if (clip.isCut) "Moved" else "Copied"} ${res.getOrDefault(0)} item(s)"
                } else {
                    res.exceptionOrNull()?.message ?: "Operation failed"
                }
                onMessage(msg)
            }
        }
    }

    fun renameItem(node: FileNode, newName: String, onResult: (Result<File>) -> Unit) {
        viewModelScope.launch {
            val res = operationsEngine.renameFile(node, newName)
            if (res.isSuccess) {
                exitSelectionMode()
                loadCurrentDirectory()
            }
            onResult(res)
        }
    }

    fun batchRenameItems(nodes: List<FileNode>, pattern: String, startNum: Int, padding: Int, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val res = operationsEngine.batchRename(nodes, pattern, startNum, padding)
            exitSelectionMode()
            loadCurrentDirectory()
            onDone(res.getOrDefault(0))
        }
    }

    fun compressSelection(nodes: List<FileNode>, zipName: String, password: String?, onResult: (ArchiveResult) -> Unit) {
        viewModelScope.launch {
            val rawName = zipName.trim()
            val cleanName = if (rawName.endsWith(".zip", ignoreCase = true)) rawName else "$rawName.zip"
            when (val valid = FileNameValidator.validate(cleanName)) {
                is NameValidationResult.Invalid -> {
                    onResult(ArchiveResult.Error(valid.errorMessage))
                    return@launch
                }
                NameValidationResult.Valid -> Unit
            }
            val destDirPath = nodes.firstOrNull()?.parentPath
                ?.takeIf { it.isNotBlank() && !it.startsWith("content://") }
                ?: _currentPath.value.takeIf { it.isNotBlank() && !it.startsWith("content://") }
                ?: volumeResolver.getInternalDownloadsPath()
            val destDir = File(destDirPath).apply { if (!exists()) mkdirs() }
            val existingNames = destDir.list()?.toSet() ?: emptySet()
            val uniqueZipName = FileNameValidator.computeKeepBothName(existingNames, cleanName)
            val destZip = File(destDir, uniqueZipName)
            val localSources = nodes.filter { !it.isSafUri && !it.path.startsWith("content://") }.map { File(it.path) }
            if (localSources.isEmpty()) {
                onResult(ArchiveResult.Error("Select device storage files to compress."))
                return@launch
            }
            val res = ArchiveEngine.compressToZip(
                sources = localSources,
                destZipFile = destZip,
                password = password
            )
            if (res is ArchiveResult.Success) {
                val outVolId = _volumeId.value.takeIf { !it.startsWith("saf_") } ?: "internal"
                indexRepository.upsertIndexedFile(destZip, outVolId)
                exitSelectionMode()
                loadCurrentDirectory()
            }
            onResult(res)
        }
    }

    fun extractArchive(node: FileNode, password: String? = null, onResult: (ArchiveResult) -> Unit) {
        viewModelScope.launch {
            if (node.isSafUri || node.path.startsWith("content://")) {
                onResult(ArchiveResult.Error("Copy this archive to device storage before extracting."))
                return@launch
            }
            val archiveFile = File(node.path)
            if (!archiveFile.exists()) {
                onResult(ArchiveResult.Error("Archive file no longer exists."))
                return@launch
            }
            val parent = archiveFile.parentFile ?: File(_currentPath.value)
            val rawFolderName = archiveFile.nameWithoutExtension.removeSuffix(".tar").ifBlank { "Extracted" }
            val existingNames = parent.list()?.toSet() ?: emptySet()
            val uniqueFolderName = FileNameValidator.computeKeepBothName(existingNames, rawFolderName)
            val destDir = File(parent, uniqueFolderName)
            val stats = runCatching { StatFs(parent.absolutePath) }.getOrNull()
            val freeBytes = if (stats != null && stats.totalBytes > 0L) stats.availableBytes else Long.MAX_VALUE
            val res = ArchiveEngine.extractArchive(
                archiveFile = archiveFile,
                destDir = destDir,
                password = password,
                availableFreeBytes = freeBytes
            )
            if (res is ArchiveResult.Success) {
                indexRepository.upsertIndexedFile(destDir, node.volumeId)
                loadCurrentDirectory()
            }
            onResult(res)
        }
    }

    fun moveToSafeFolder(nodes: List<FileNode>, onDone: (Int, String?) -> Unit) {
        viewModelScope.launch {
            var count = 0
            var err: String? = null
            nodes.filter { !it.isDirectory }.forEach { node ->
                val res = if (node.isSafUri || node.path.startsWith("content://")) {
                    safeFolderEngine.encryptAndImportSafUri(node.path, node.name, node.mimeType, deleteOriginalOnSuccess = true)
                } else {
                    safeFolderEngine.encryptAndImportFile(File(node.path), node.mimeType, deleteOriginalOnSuccess = true)
                }
                if (res.isSuccess) {
                    indexRepository.removeIndexedPath(node.path)
                    count++
                } else {
                    err = res.exceptionOrNull()?.message
                }
            }
            preferences.setSafeFolderSetupDone(true)
            exitSelectionMode()
            loadCurrentDirectory()
            onDone(count, err)
        }
    }

    fun setAsWallpaper(context: Context, node: FileNode, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = AndroidFileIntents.setAsWallpaper(context, node)
            onDone(ok)
        }
    }

    class Factory(
        private val volumeResolver: VolumeResolver,
        private val indexRepository: IndexRepository,
        private val operationsEngine: FileOperationsEngine,
        private val safeFolderEngine: SafeFolderEngine,
        private val preferences: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FilesViewModel(volumeResolver, indexRepository, operationsEngine, safeFolderEngine, preferences) as T
        }
    }
}
