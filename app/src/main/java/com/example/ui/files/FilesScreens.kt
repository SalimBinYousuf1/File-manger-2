package com.example.ui.files

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SdCard
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.example.data.fs.InstalledAppItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.archive.ArchiveResult
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.SortOption
import com.example.domain.model.ViewMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.heightIn
import com.example.ui.components.BottomBarAction
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyIllustrationType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileRowItem
import com.example.ui.components.FileThumbnailOrBadge
import com.example.ui.components.FilterChipRow
import com.example.ui.components.FloatingActionBar
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.RoundActionButton
import com.example.ui.components.SelectionCheckCircle
import com.example.ui.components.SkeletonFileRow
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.AndroidFileIntents
import com.example.util.CategoryDetector
import com.example.util.Formatters
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun FilesRootsScreen(
    viewModel: FilesViewModel,
    onOpenSearch: () -> Unit,
    onOpenFolder: (volumeId: String, path: String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current

    val safPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.addSafTreeUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshVolumes()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.nav_files),
                style = textStyles.largeTitle,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            RoundActionButton(
                icon = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_search),
                onClick = onOpenSearch
            )
            Spacer(modifier = Modifier.width(12.dp))
            RoundActionButton(
                icon = Icons.Outlined.MoreVert,
                contentDescription = stringResource(R.string.cd_more),
                onClick = onOpenSettings
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.storage_section),
            style = textStyles.sectionCaption,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))

        val cardShape = RoundedCornerShape(20.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .specCardElevation(shape = cardShape),
            shape = cardShape,
            color = colors.surface
        ) {
            Column {
                state.volumes.forEachIndexed { idx, vol ->
                    if (idx > 0) InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    val icon = when {
                        vol.isCloudOrSaf -> Icons.Outlined.Cloud
                        vol.isRemovable -> Icons.Outlined.SdCard
                        else -> Icons.Outlined.Smartphone
                    }
                    val subtitle = if (vol.totalBytes > 0L) {
                        "${Formatters.formatBytesDecimal(vol.usedBytes)} / ${Formatters.formatBytesDecimal(vol.totalBytes)}"
                    } else {
                        "Connected document provider"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable { onOpenFolder(vol.id, vol.rootPath) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(vol.name, style = textStyles.rowTitleStrong, color = colors.textPrimary)
                            Text(subtitle, style = textStyles.rowCaption, color = colors.textSecondary)
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("add_cloud_location")
                        .clickable { safPickerLauncher.launch(null) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(R.string.add_cloud_location),
                        style = textStyles.rowTitleStrong,
                        color = colors.accent
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FolderBrowserScreen(
    viewModel: FilesViewModel,
    onBackToRoots: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCreateFolder: (volumeId: String, parentPath: String) -> Unit,
    onOpenMoveTo: (nodes: List<FileNode>, isMove: Boolean) -> Unit,
    onOpenFileDetails: (FileNode) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showSortMenu by remember { mutableStateOf(false) }
    var showTopMoreMenu by remember { mutableStateOf(false) }
    var showMoreOptionsSheet by remember { mutableStateOf(false) }
    var sheetTargets by remember { mutableStateOf<List<FileNode>>(emptyList()) }
    var showDeleteConfirm by remember { mutableStateOf<List<FileNode>?>(null) }
    var renameTarget by remember { mutableStateOf<FileNode?>(null) }
    var showBatchRename by remember { mutableStateOf<List<FileNode>?>(null) }
    var compressTargets by remember { mutableStateOf<List<FileNode>?>(null) }
    var extractPasswordTarget by remember { mutableStateOf<FileNode?>(null) }
    var showPropertiesNodes by remember { mutableStateOf<List<FileNode>?>(null) }
    var showNoAppDialogFor by remember { mutableStateOf<FileNode?>(null) }
    var showUnsupportedArchiveFor by remember { mutableStateOf<FileNode?>(null) }

    BackHandler {
        if (!viewModel.navigateUp()) {
            onBackToRoots()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar (Normal vs Selection Mode)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.selectionMode) {
                    RoundActionButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        onClick = { viewModel.exitSelectionMode() },
                        testTag = "selection_close_button"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.selected_count,
                                state.selectedPaths.size,
                                state.selectedPaths.size
                            ),
                            style = textStyles.screenTitle,
                            color = colors.textPrimary
                        )
                        if (state.hiddenSelectedCount > 0) {
                            Text(
                                text = "(${state.hiddenSelectedCount} hidden)",
                                style = textStyles.caption,
                                color = colors.textSecondary
                            )
                        }
                    }
                    RoundActionButton(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.delete),
                        onClick = {
                            if (state.selectedNodes.isNotEmpty()) {
                                if (state.confirmBeforeDelete) {
                                    showDeleteConfirm = state.selectedNodes
                                } else {
                                    viewModel.deleteToTrash(state.selectedNodes) { count ->
                                        scope.launch { snackbarHostState.showSnackbar("Moved $count item(s) to Trash") }
                                    }
                                }
                            }
                        },
                        testTag = "selection_top_delete"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box {
                        RoundActionButton(
                            icon = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.cd_more),
                            onClick = { showTopMoreMenu = true },
                            testTag = "selection_top_more"
                        )
                        DropdownMenu(
                            expanded = showTopMoreMenu,
                            onDismissRequest = { showTopMoreMenu = false },
                            containerColor = colors.surface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Select All", color = colors.textPrimary) },
                                onClick = {
                                    showTopMoreMenu = false
                                    viewModel.selectAllVisible()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("More Options", color = colors.textPrimary) },
                                onClick = {
                                    showTopMoreMenu = false
                                    if (state.selectedNodes.isNotEmpty()) {
                                        sheetTargets = state.selectedNodes
                                        showMoreOptionsSheet = true
                                    }
                                }
                            )
                        }
                    }
                } else {
                    RoundActionButton(
                        icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = {
                            if (!viewModel.navigateUp()) onBackToRoots()
                        },
                        testTag = "folder_back_button"
                    )
                    Text(
                        text = state.title,
                        style = textStyles.screenTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    RoundActionButton(
                        icon = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        onClick = onOpenSearch,
                        testTag = "folder_search_button"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box {
                        RoundActionButton(
                            icon = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.cd_more),
                            onClick = { showTopMoreMenu = true },
                            testTag = "folder_more_button"
                        )
                        DropdownMenu(
                            expanded = showTopMoreMenu,
                            onDismissRequest = { showTopMoreMenu = false },
                            containerColor = colors.surface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Select", color = colors.textPrimary) },
                                onClick = {
                                    showTopMoreMenu = false
                                    state.displayedItems.firstOrNull()?.let { viewModel.enterSelectionMode(it) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Refresh", color = colors.textPrimary) },
                                onClick = {
                                    showTopMoreMenu = false
                                    viewModel.loadCurrentDirectory()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Toolbar OR Selection Chips
            if (state.selectionMode) {
                FilterChipRow(
                    chips = listOf("All", "Images", "Videos", "Documents", "Audio", "Archives"),
                    selectedChip = state.selectionFilterChip,
                    onChipSelected = { viewModel.setSelectionFilterChip(it) }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        val sortShape = RoundedCornerShape(20.dp)
                        Surface(
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("folder_sort_chip")
                                .clip(sortShape)
                                .clickable { showSortMenu = true },
                            shape = sortShape,
                            color = colors.searchFieldFill
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.sortConfig.option.label,
                                    style = textStyles.chipLabel,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        SortDropdownMenu(
                            expanded = showSortMenu,
                            currentSort = state.sortConfig,
                            onDismiss = { showSortMenu = false },
                            onSelectOption = { opt ->
                                showSortMenu = false
                                viewModel.setSortOption(opt)
                            },
                            onToggleFoldersFirst = {
                                viewModel.setSortOption(
                                    state.sortConfig.option,
                                    ascending = state.sortConfig.ascending,
                                    foldersFirst = !state.sortConfig.foldersFirst
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Grid / List segmented toggle (80dp x 40dp, 14dp outer / 11dp inner thumb)
                    val segShape = RoundedCornerShape(14.dp)
                    val reduceMotion = FileManagerThemeTokens.reduceMotion
                    Surface(
                        modifier = Modifier
                            .width(80.dp)
                            .height(40.dp),
                        shape = segShape,
                        color = colors.searchFieldFill
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isGrid = state.viewMode == ViewMode.GRID
                            val gridBg by animateColorAsState(
                                targetValue = if (isGrid) colors.accent else Color.Transparent,
                                animationSpec = tween(if (reduceMotion) 0 else 200),
                                label = "gridThumb"
                            )
                            val listBg by animateColorAsState(
                                targetValue = if (!isGrid) colors.accent else Color.Transparent,
                                animationSpec = tween(if (reduceMotion) 0 else 200),
                                label = "listThumb"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("view_mode_grid")
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(gridBg)
                                    .clickable { viewModel.setViewMode(ViewMode.GRID) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = "Grid view",
                                    tint = if (isGrid) Color.White else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("view_mode_list")
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(listBg)
                                    .clickable { viewModel.setViewMode(ViewMode.LIST) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.List,
                                    contentDescription = "List view",
                                    tint = if (!isGrid) Color.White else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Breadcrumb row
            if (state.categoryMode == null && !state.currentPath.startsWith("content://")) {
                Spacer(modifier = Modifier.height(10.dp))
                BreadcrumbBar(
                    rootPath = state.rootPath,
                    currentPath = state.currentPath,
                    rootLabel = state.volumes.firstOrNull { it.id == state.volumeId }?.name ?: "Internal Storage",
                    onNavigateToPath = { targetPath -> viewModel.openFolder(state.volumeId, targetPath) }
                )
            }

            if (state.isReadOnly && state.categoryMode == null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.searchFieldFill
                ) {
                    Text(
                        text = "This location is read-only.",
                        style = textStyles.rowCaption,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Content
            PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = { viewModel.loadCurrentDirectory() },
                modifier = Modifier.weight(1f)
            ) {
                when {
                    state.isLimitedFolder -> {
                        EmptyStateView(
                            icon = Icons.Outlined.Lock,
                            illustration = EmptyIllustrationType.LOCK,
                            title = stringResource(R.string.limited_android_folder),
                            body = "Android restricts access to Android/data and Android/obb on this version. Grant access only for specific folders where supported."
                        )
                    }
                    state.isLoading && state.displayedItems.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            repeat(6) { idx ->
                                if (idx > 0) InsetRowDivider(startInset = 84.dp, endInset = 16.dp)
                                SkeletonFileRow()
                            }
                        }
                    }
                    state.categoryMode == FileCategory.APPS -> {
                        AppsCategoryList(
                            apkFiles = state.displayedItems,
                            installedApps = state.installedApps,
                            onOpenApk = { AndroidFileIntents.openFile(context, it) },
                            onMoreApk = {
                                sheetTargets = listOf(it)
                                showMoreOptionsSheet = true
                            }
                        )
                    }
                    state.displayedItems.isEmpty() -> {
                        EmptyStateView(
                            icon = Icons.Outlined.FolderOpen,
                            illustration = EmptyIllustrationType.FOLDER,
                            title = stringResource(R.string.empty_folder_title),
                            body = stringResource(R.string.empty_folder_body),
                            actionLabel = if (!state.isReadOnly && state.categoryMode == null) {
                                stringResource(R.string.new_folder)
                            } else null,
                            useSecondaryAction = true,
                            onAction = { onOpenCreateFolder(state.volumeId, state.currentPath) }
                        )
                    }
                    state.selectionMode -> {
                        // Selection mode uses spaced 18.dp-radius individual cards (Reference 3 left, Spec 5.10)
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(state.displayedItems, key = { _, it -> it.uniqueKey }) { idx, file ->
                                if (idx >= state.displayedItems.lastIndex - 20) {
                                    LaunchedEffect(idx) { viewModel.loadNextPage() }
                                }
                                val selected = file.path in state.selectedPaths
                                val subtitle = if (file.isDirectory) {
                                    val cnt = file.itemCount ?: 0
                                    "${pluralStringResource(R.plurals.item_count, cnt, cnt)} • ${Formatters.formatDateOnly(file.modifiedAt)}"
                                } else {
                                    "${Formatters.formatBytesBinary(file.size)} • ${Formatters.formatRecentTimestamp(file.modifiedAt)}"
                                }
                                val cardShape = RoundedCornerShape(18.dp)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (!selected) Modifier.specCardElevation(shape = cardShape, halfStrength = true)
                                            else Modifier
                                        ),
                                    shape = cardShape,
                                    color = if (selected) colors.selectedRow else colors.surface
                                ) {
                                    FileRowItem(
                                        file = file,
                                        subtitle = subtitle,
                                        showThumbnails = state.showThumbnails,
                                        selectionMode = true,
                                        isSelected = selected,
                                        onClick = { viewModel.toggleSelection(file) }
                                    )
                                }
                            }
                        }
                    }
                    state.viewMode == ViewMode.GRID -> {
                        // Grid mode uses transparent tiles directly over background (Spec 5.9)
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 112.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(state.displayedItems, key = { _, it -> it.uniqueKey }) { idx, file ->
                                if (idx >= state.displayedItems.lastIndex - 20) {
                                    LaunchedEffect(idx) { viewModel.loadNextPage() }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .combinedClickable(
                                            onClick = {
                                                handleItemTap(
                                                    file = file,
                                                    viewModel = viewModel,
                                                    onOpenFolder = { viewModel.openFolder(file.volumeId, file.path) },
                                                    onOpenFileDetails = onOpenFileDetails,
                                                    onUnsupportedArchive = { showUnsupportedArchiveFor = it }
                                                )
                                            },
                                            onLongClick = { viewModel.enterSelectionMode(file) }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    FileThumbnailOrBadge(
                                        file = file,
                                        showThumbnails = state.showThumbnails,
                                        sizeDp = 56.dp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = file.name,
                                        style = textStyles.rowCaption,
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        // List mode rows sit directly on background with 92dp-inset dividers (Reference 2 right, Spec 5.9)
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp)
                        ) {
                            itemsIndexed(state.displayedItems, key = { _, it -> it.uniqueKey }) { idx, file ->
                                if (idx >= state.displayedItems.lastIndex - 20) {
                                    LaunchedEffect(idx) { viewModel.loadNextPage() }
                                }
                                if (idx > 0) InsetRowDivider(startInset = 92.dp, endInset = 24.dp)
                                val subtitle = if (file.isDirectory) {
                                    val cnt = file.itemCount ?: 0
                                    "${pluralStringResource(R.plurals.item_count, cnt, cnt)} • ${Formatters.formatDateOnly(file.modifiedAt)}"
                                } else {
                                    "${Formatters.formatBytesBinary(file.size)} • ${Formatters.formatDateOnly(file.modifiedAt)}"
                                }
                                FileRowItem(
                                    file = file,
                                    subtitle = subtitle,
                                    showThumbnails = state.showThumbnails,
                                    showChevron = file.isDirectory,
                                    useStrongFolderName = true,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    onClick = {
                                        handleItemTap(
                                            file = file,
                                            viewModel = viewModel,
                                            onOpenFolder = { viewModel.openFolder(file.volumeId, file.path) },
                                            onOpenFileDetails = onOpenFileDetails,
                                            onUnsupportedArchive = { showUnsupportedArchiveFor = it }
                                        )
                                    },
                                    onLongClick = { viewModel.enterSelectionMode(file) },
                                    onMoreClick = if (!file.isDirectory) {
                                        {
                                            sheetTargets = listOf(file)
                                            showMoreOptionsSheet = true
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Action Bar
        if (state.selectionMode) {
            FloatingActionBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                actions = listOf(
                    BottomBarAction(
                        id = "share",
                        label = stringResource(R.string.share),
                        icon = Icons.Outlined.Share,
                        enabled = state.selectedNodes.any { !it.isDirectory },
                        onClick = { AndroidFileIntents.shareFiles(context, state.selectedNodes.filter { !it.isDirectory }) }
                    ),
                    BottomBarAction(
                        id = "move",
                        label = stringResource(R.string.move),
                        icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                        enabled = state.selectedNodes.isNotEmpty(),
                        onClick = { onOpenMoveTo(state.selectedNodes, true) }
                    ),
                    BottomBarAction(
                        id = "delete",
                        label = stringResource(R.string.delete),
                        icon = Icons.Outlined.DeleteOutline,
                        enabled = state.selectedNodes.isNotEmpty(),
                        isDestructive = true,
                        onClick = {
                            if (state.confirmBeforeDelete) {
                                showDeleteConfirm = state.selectedNodes
                            } else {
                                viewModel.deleteToTrash(state.selectedNodes) { count ->
                                    scope.launch { snackbarHostState.showSnackbar("Moved $count item(s) to Trash") }
                                }
                            }
                        }
                    ),
                    BottomBarAction(
                        id = "more",
                        label = stringResource(R.string.more),
                        icon = Icons.Outlined.MoreHoriz,
                        enabled = state.selectedNodes.isNotEmpty(),
                        onClick = {
                            sheetTargets = state.selectedNodes
                            showMoreOptionsSheet = true
                        }
                    )
                )
            )
        } else if (state.categoryMode == null && !state.isLimitedFolder) {
            FloatingActionBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                actions = listOf(
                    BottomBarAction(
                        id = "new_folder",
                        label = stringResource(R.string.new_folder),
                        icon = Icons.Outlined.CreateNewFolder,
                        enabled = !state.isReadOnly,
                        onClick = { onOpenCreateFolder(state.volumeId, state.currentPath) }
                    ),
                    BottomBarAction(
                        id = "paste",
                        label = stringResource(R.string.paste),
                        icon = Icons.Outlined.ContentPaste,
                        enabled = !state.isReadOnly && !state.clipboard.isEmpty,
                        onClick = {
                            viewModel.pasteHere { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        }
                    ),
                    BottomBarAction(
                        id = "sort",
                        label = stringResource(R.string.sort),
                        icon = Icons.Outlined.SwapVert,
                        onClick = { showSortMenu = true }
                    ),
                    BottomBarAction(
                        id = "more",
                        label = stringResource(R.string.more),
                        icon = Icons.Outlined.MoreHoriz,
                        onClick = { showTopMoreMenu = true }
                    )
                )
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        )
    }

    // More Options Bottom Sheet (Reference 3 right)
    if (showMoreOptionsSheet && sheetTargets.isNotEmpty()) {
        MoreOptionsBottomSheet(
            targets = sheetTargets,
            isFavourite = sheetTargets.all { it.path in state.favouritePaths },
            onDismiss = { showMoreOptionsSheet = false },
            onOpen = {
                val target = sheetTargets.first()
                viewModel.recordOpenedFile(target)
                if (!AndroidFileIntents.openFile(context, target)) {
                    showNoAppDialogFor = target
                }
            },
            onShare = { AndroidFileIntents.shareFiles(context, sheetTargets.filter { !it.isDirectory }) },
            onMoveTo = { onOpenMoveTo(sheetTargets, true) },
            onCopyTo = { onOpenMoveTo(sheetTargets, false) },
            onRename = {
                if (sheetTargets.size == 1) renameTarget = sheetTargets.first()
                else showBatchRename = sheetTargets
            },
            onCompress = { compressTargets = sheetTargets },
            onExtract = {
                val archive = sheetTargets.first()
                viewModel.extractArchive(archive) { res ->
                    when (res) {
                        is ArchiveResult.Success -> scope.launch {
                            snackbarHostState.showSnackbar("Extracted ${res.filesProcessed} items")
                        }
                        is ArchiveResult.PasswordRequired, is ArchiveResult.WrongPassword -> {
                            extractPasswordTarget = archive
                        }
                        is ArchiveResult.Error -> scope.launch {
                            snackbarHostState.showSnackbar(res.message)
                        }
                    }
                }
            },
            onDetails = { onOpenFileDetails(sheetTargets.first()) },
            onSetWallpaper = {
                viewModel.setAsWallpaper(context, sheetTargets.first()) { ok ->
                    scope.launch {
                        snackbarHostState.showSnackbar(if (ok) "Wallpaper updated" else "Failed to set wallpaper")
                    }
                }
            },
            onToggleFavourite = {
                sheetTargets.forEach { node ->
                    viewModel.toggleFavourite(node)
                }
            },
            onMoveToSafeFolder = {
                viewModel.moveToSafeFolder(sheetTargets) { count, err ->
                    scope.launch {
                        snackbarHostState.showSnackbar(err ?: "Moved $count item(s) to Safe Folder")
                    }
                }
            },
            onProperties = {
                if (sheetTargets.size == 1) onOpenFileDetails(sheetTargets.first())
                else showPropertiesNodes = sheetTargets
            }
        )
    }

    // Dialogs
    showDeleteConfirm?.let { targets ->
        val label = if (targets.size == 1) "\"${targets.first().name}\"" else "${targets.size} items"
        ConfirmActionDialog(
            title = "Move to Trash?",
            message = "Move $label to Trash? Items are kept for 30 days so you can restore them.",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = null
                viewModel.deleteToTrash(targets) { count ->
                    scope.launch { snackbarHostState.showSnackbar("Moved $count item(s) to Trash") }
                }
            },
            onDismiss = { showDeleteConfirm = null }
        )
    }

    renameTarget?.let { node ->
        RenameSingleDialog(
            node = node,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                viewModel.renameItem(node, newName) { res ->
                    renameTarget = null
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (res.isSuccess) "Renamed to $newName" else res.exceptionOrNull()?.message ?: "Rename failed"
                        )
                    }
                }
            }
        )
    }

    showBatchRename?.let { targets ->
        BatchRenameDialog(
            nodes = targets,
            onDismiss = { showBatchRename = null },
            onConfirm = { pattern, startNum, padding ->
                showBatchRename = null
                viewModel.batchRenameItems(targets, pattern, startNum, padding) { count ->
                    scope.launch { snackbarHostState.showSnackbar("Renamed $count item(s)") }
                }
            }
        )
    }

    compressTargets?.let { targets ->
        CompressZipDialog(
            targets = targets,
            onDismiss = { compressTargets = null },
            onConfirm = { zipName, password ->
                compressTargets = null
                viewModel.compressSelection(targets, zipName, password) { res ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            when (res) {
                                is ArchiveResult.Success -> "Created ${File(res.outputPath).name}"
                                is ArchiveResult.Error -> res.message
                                else -> "Archive failed"
                            }
                        )
                    }
                }
            }
        )
    }

    extractPasswordTarget?.let { archive ->
        ArchivePasswordDialog(
            archiveName = archive.name,
            onDismiss = { extractPasswordTarget = null },
            onConfirm = { pass ->
                viewModel.extractArchive(archive, password = pass) { res ->
                    when (res) {
                        is ArchiveResult.Success -> {
                            extractPasswordTarget = null
                            scope.launch { snackbarHostState.showSnackbar("Extracted ${res.filesProcessed} items") }
                        }
                        is ArchiveResult.WrongPassword -> scope.launch {
                            snackbarHostState.showSnackbar(res.message)
                        }
                        is ArchiveResult.Error -> {
                            extractPasswordTarget = null
                            scope.launch { snackbarHostState.showSnackbar(res.message) }
                        }
                        else -> Unit
                    }
                }
            }
        )
    }

    showPropertiesNodes?.let { nodes ->
        MultiPropertiesDialog(
            nodes = nodes,
            onDismiss = { showPropertiesNodes = null }
        )
    }

    showNoAppDialogFor?.let { file ->
        ConfirmActionDialog(
            title = "Can't open file",
            message = "No app can open ${file.name}. Share it instead?",
            confirmLabel = "Share",
            isDestructive = false,
            onConfirm = {
                showNoAppDialogFor = null
                AndroidFileIntents.shareFiles(context, listOf(file))
            },
            onDismiss = { showNoAppDialogFor = null }
        )
    }

    showUnsupportedArchiveFor?.let { file ->
        ConfirmActionDialog(
            title = "Archive format not supported",
            message = "Not supported yet. Extract ${file.name} with another app.",
            confirmLabel = "Share",
            isDestructive = false,
            onConfirm = {
                showUnsupportedArchiveFor = null
                AndroidFileIntents.shareFiles(context, listOf(file))
            },
            onDismiss = { showUnsupportedArchiveFor = null }
        )
    }
}

private fun handleItemTap(
    file: FileNode,
    viewModel: FilesViewModel,
    onOpenFolder: () -> Unit,
    onOpenFileDetails: (FileNode) -> Unit,
    onUnsupportedArchive: (FileNode) -> Unit
) {
    if (file.isDirectory) {
        onOpenFolder()
    } else if (CategoryDetector.isUnsupportedArchive(file.name)) {
        onUnsupportedArchive(file)
    } else {
        viewModel.recordOpenedFile(file)
        onOpenFileDetails(file)
    }
}

@Composable
private fun BreadcrumbBar(
    rootPath: String,
    currentPath: String,
    rootLabel: String,
    onNavigateToPath: (String) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val normalizedRoot = rootPath.trimEnd('/')
    val normalizedCur = currentPath.trimEnd('/')
    val relParts = if (normalizedCur.startsWith(normalizedRoot) && normalizedCur.length > normalizedRoot.length) {
        normalizedCur.removePrefix(normalizedRoot).trimStart('/').split('/').filter { it.isNotEmpty() }
    } else {
        emptyList()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onNavigateToPath(rootPath) }
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Home,
                contentDescription = rootLabel,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = rootLabel,
                style = textStyles.rowCaption,
                color = if (relParts.isEmpty()) colors.textPrimary else colors.textSecondary
            )
        }

        var acc = normalizedRoot
        relParts.forEachIndexed { idx, part ->
            acc = "$acc/$part"
            val target = acc
            val isLast = idx == relParts.lastIndex
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = part,
                style = textStyles.rowCaption.copy(
                    fontWeight = if (isLast) FontWeight.Medium else FontWeight.Normal
                ),
                color = if (isLast) colors.textPrimary else colors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isLast) { onNavigateToPath(target) }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun SortDropdownMenu(
    expanded: Boolean,
    currentSort: com.example.domain.model.SortConfig,
    onDismiss: () -> Unit,
    onSelectOption: (SortOption) -> Unit,
    onToggleFoldersFirst: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = colors.surface
    ) {
        SortOption.entries.forEach { opt ->
            val selected = currentSort.option == opt
            val suffix = if (selected) (if (currentSort.ascending) " ↑" else " ↓") else ""
            DropdownMenuItem(
                text = {
                    Text(
                        text = "${opt.label}$suffix",
                        color = if (selected) colors.accent else colors.textPrimary,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                onClick = { onSelectOption(opt) }
            )
        }
        DropdownMenuItem(
            text = {
                Text(
                    text = if (currentSort.foldersFirst) "Folders first: On" else "Folders first: Off",
                    color = colors.textSecondary
                )
            },
            onClick = {
                onToggleFoldersFirst()
                onDismiss()
            }
        )
    }
}

@Composable
private fun AppsCategoryList(
    apkFiles: List<FileNode>,
    installedApps: List<InstalledAppItem>,
    onOpenApk: (FileNode) -> Unit,
    onMoreApk: (FileNode) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (apkFiles.isNotEmpty()) {
            item {
                Text("APK Files (${apkFiles.size})", style = textStyles.sectionHeader, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                val cardShape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier.specCardElevation(shape = cardShape),
                    shape = cardShape,
                    color = colors.surface
                ) {
                    Column {
                        apkFiles.forEachIndexed { idx, file ->
                            if (idx > 0) InsetRowDivider()
                            FileRowItem(
                                file = file,
                                subtitle = "${Formatters.formatBytesBinary(file.size)} • ${Formatters.formatDateOnly(file.modifiedAt)}",
                                showThumbnails = false,
                                onClick = { onOpenApk(file) },
                                onMoreClick = { onMoreApk(file) }
                            )
                        }
                    }
                }
            }
        }
        item {
            Text("Installed Apps (${installedApps.size})", style = textStyles.sectionHeader, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(10.dp))
            val cardShape = RoundedCornerShape(20.dp)
            Surface(
                modifier = Modifier.specCardElevation(shape = cardShape),
                shape = cardShape,
                color = colors.surface
            ) {
                Column {
                    installedApps.forEachIndexed { idx, app ->
                        if (idx > 0) InsetRowDivider(startInset = 72.dp, endInset = 16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.typeApps.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ViewInAr,
                                    contentDescription = null,
                                    tint = colors.typeApps
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, style = textStyles.rowTitleStrong, color = colors.textPrimary, maxLines = 1)
                                Text(
                                    "${app.packageName} • ${Formatters.formatBytesBinary(app.apkSize)}",
                                    style = textStyles.rowCaption,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
