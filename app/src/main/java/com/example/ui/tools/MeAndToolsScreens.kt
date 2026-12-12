package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.fs.VolumeResolver
import com.example.data.index.CleanUpReport
import com.example.data.index.DuplicateGroup
import com.example.data.index.IndexRepository
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserPreferences
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.StorageVolumeInfo
import com.example.domain.ops.FileOperationsEngine
import com.example.ui.components.CleanUpBroomIcon
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyIllustrationType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileRowItem
import com.example.ui.components.FileThumbnailOrBadge
import com.example.ui.components.FilterChipRow
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.PrimaryOrangeButton
import com.example.ui.components.RoundActionButton
import com.example.ui.components.StorageDonut
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.AndroidFileIntents
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MeScreen(
    volumeResolver: VolumeResolver,
    indexRepository: IndexRepository,
    operationsEngine: FileOperationsEngine,
    preferences: AppPreferences,
    onOpenStorageDetails: (String) -> Unit,
    onOpenSafeFolder: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenLargeFiles: () -> Unit,
    onOpenCleanUp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current
    val trashCount by operationsEngine.trashCount.collectAsStateWithLifecycle(initialValue = 0)
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    var internalVol by remember { mutableStateOf<StorageVolumeInfo?>(null) }

    LaunchedEffect(userPrefs.safTreeUris) {
        internalVol = volumeResolver.getVolumes(userPrefs.safTreeUris).firstOrNull { it.id == "internal" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_me),
                style = textStyles.largeTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Storage Summary Card (matches Home storage card, height 104)
        item {
            val used = internalVol?.let { Formatters.formatBytesDecimal(it.usedBytes) } ?: "0 GB"
            val total = internalVol?.let { Formatters.formatBytesDecimal(it.totalBytes) } ?: "128 GB"
            val fraction = internalVol?.usedFraction ?: 0f
            val pct = internalVol?.usedPercent ?: 0
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 104.dp)
                    .specCardElevation(RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onOpenStorageDetails("internal") },
                shape = RoundedCornerShape(24.dp),
                color = colors.surface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StorageDonut(
                        fraction = fraction,
                        sizeDp = 88.dp,
                        strokeWidth = 10.dp,
                        isLoading = internalVol == null
                    ) {
                        Icon(
                            Icons.Outlined.Storage,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(textStyles.storage.toSpanStyle().copy(color = colors.textPrimary)) {
                                    append(used)
                                }
                                withStyle(textStyles.storageUnit.toSpanStyle().copy(color = colors.textSecondary)) {
                                    append(" / $total")
                                }
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$pct% used",
                            style = textStyles.rowCaption,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = colors.accent,
                            trackColor = colors.searchFieldFill
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Tools Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .specCardElevation(RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface
            ) {
                Column {
                    MeToolRow(Icons.Outlined.Lock, stringResource(R.string.safe_folder), null, onOpenSafeFolder, testTag = "me_safe_folder")
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Outlined.DeleteOutline, stringResource(R.string.categories_trash), null, onOpenTrash, badgeCount = trashCount, testTag = "me_trash")
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Filled.Star, stringResource(R.string.favorites), null, onOpenFavorites, testTag = "me_favorites")
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Outlined.ContentCopy, stringResource(R.string.duplicates_title), "Find identical files", onOpenDuplicates, testTag = "me_duplicates")
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Outlined.Inventory2, stringResource(R.string.large_files_title), "Files over 100 MB", onOpenLargeFiles, testTag = "me_large_files")
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Outlined.CleaningServices, stringResource(R.string.clean_up_title), "Free up space", onOpenCleanUp, testTag = "me_clean_up")
                }
            }
        }

        // Settings & Info Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .specCardElevation(RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface
            ) {
                Column {
                    MeToolRow(Icons.Outlined.Settings, stringResource(R.string.settings_title), null, onOpenSettings, testTag = "me_settings")
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.AutoMirrored.Outlined.HelpOutline, "Help", null, {
                        AndroidFileIntents.openUrl(context, context.getString(R.string.about_help_url))
                    })
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Outlined.StarBorder, "Rate App", null, {
                        AndroidFileIntents.openUrl(context, "https://play.google.com/store/apps/details?id=${context.packageName}")
                    })
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Outlined.Share, "Share App", null, {
                        AndroidFileIntents.shareAppText(context)
                    })
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Outlined.Info, stringResource(R.string.about_title), null, onOpenAbout, testTag = "me_about")
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.files_stay_on_device),
                style = textStyles.rowCaption,
                color = colors.textSecondaryAccessible,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MeToolRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    badgeCount: Int? = null,
    testTag: String? = null
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = textStyles.rowTitleStrong, color = colors.textPrimary)
            if (subtitle != null) {
                Text(subtitle, style = textStyles.rowCaption, color = colors.textSecondary)
            }
        }
        if (badgeCount != null && badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.searchFieldFill)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    badgeCount.toString(),
                    style = textStyles.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondaryAccessible
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun FavoritesScreen(
    indexRepository: IndexRepository,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFileDetails: (FileNode) -> Unit,
    onOpenFolder: (volumeId: String, path: String) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val favs by indexRepository.favourites.collectAsStateWithLifecycle(initialValue = emptyList())
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val scope = rememberCoroutineScope()
    var selectedChip by remember { mutableStateOf("All") }

    val filtered = favs.filter { node ->
        when (selectedChip) {
            "Images" -> node.category == FileCategory.IMAGES
            "Videos" -> node.category == FileCategory.VIDEOS
            "Documents" -> node.category == FileCategory.DOCUMENTS
            "Folders" -> node.isDirectory
            else -> true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundActionButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.cd_back), onBack)
            Spacer(modifier = Modifier.weight(1f))
            RoundActionButton(Icons.Outlined.Search, stringResource(R.string.cd_search), onOpenSearch)
        }

        Text(
            text = stringResource(R.string.favorites),
            style = textStyles.largeTitle,
            color = colors.textPrimary,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
        )

        FilterChipRow(
            chips = listOf("All", "Images", "Videos", "Documents", "Folders"),
            selectedChip = selectedChip,
            onChipSelected = { selectedChip = it }
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.Star,
                title = stringResource(R.string.favorites_empty_title),
                body = stringResource(R.string.favorites_empty_body),
                illustration = EmptyIllustrationType.STAR
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .specCardElevation(RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface
                    ) {
                        Column {
                            filtered.forEachIndexed { idx, node ->
                                if (idx > 0) InsetRowDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 72.dp)
                                        .clickable {
                                            if (node.isDirectory) onOpenFolder(node.volumeId, node.path)
                                            else onOpenFileDetails(node)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FileThumbnailOrBadge(node, userPrefs.showThumbnails, sizeDp = 56.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(node.name, style = textStyles.rowTitleStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (node.isDirectory) "Folder" else Formatters.formatBytesBinary(node.size),
                                            style = textStyles.rowCaption,
                                            color = colors.textSecondary
                                        )
                                    }
                                    IconButton(onClick = { scope.launch { indexRepository.removeFavouriteByPath(node.path) } }) {
                                        Icon(Icons.Filled.Star, contentDescription = "Remove from Favorites", tint = colors.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DuplicatesScreen(
    indexRepository: IndexRepository,
    operationsEngine: FileOperationsEngine,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenFileDetails: (FileNode) -> Unit = {}
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isScanning by remember { mutableStateOf(true) }
    var checkedCount by remember { mutableIntStateOf(0) }
    var totalCandidates by remember { mutableIntStateOf(0) }
    var groups by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }
    var confirmTrashNodes by remember { mutableStateOf<List<FileNode>?>(null) }
    var scanJob by remember { mutableStateOf<Job?>(null) }

    fun rescan() {
        scanJob?.cancel()
        isScanning = true
        scanJob = scope.launch {
            groups = indexRepository.findDuplicates { checked, total ->
                checkedCount = checked
                totalCandidates = total
            }
            isScanning = false
        }
    }

    LaunchedEffect(Unit) { rescan() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundActionButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.cd_back), onBack)
                Text(
                    text = stringResource(R.string.duplicates_title),
                    style = textStyles.screenTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(48.dp))
            }

            if (isScanning) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = colors.accent)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (totalCandidates > 0) "Checking $checkedCount of $totalCandidates files" else "Scanning for duplicate files…",
                        style = textStyles.rowCaption,
                        color = colors.textSecondary
                    )
                }
            } else if (groups.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.CheckCircle,
                    title = "No duplicate files found",
                    body = "Files on your device were checked by size and SHA-256 content hash.",
                    illustration = EmptyIllustrationType.FOLDER
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    groups.forEach { group ->
                        item(key = group.hash) {
                            Column {
                                Text(
                                    text = "${group.files.size} copies • ${Formatters.formatBytesBinary(group.fileSize)} each • Save ${Formatters.formatBytesBinary(group.reclaimableBytes)}",
                                    style = textStyles.rowCaption.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textSecondaryAccessible
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .specCardElevation(RoundedCornerShape(20.dp)),
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surface
                                ) {
                                    Column {
                                        group.files.forEachIndexed { idx, file ->
                                            if (idx > 0) InsetRowDivider()
                                            FileRowItem(
                                                file = file,
                                                subtitle = file.parentPath,
                                                showThumbnails = userPrefs.showThumbnails,
                                                onClick = { onOpenFileDetails(file) }
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(onClick = {
                                                val sorted = group.files.sortedByDescending { it.modifiedAt }
                                                confirmTrashNodes = sorted.drop(1)
                                            }) {
                                                Text("Keep newest", color = colors.accent)
                                            }
                                            TextButton(onClick = {
                                                val sorted = group.files.sortedBy { it.modifiedAt }
                                                confirmTrashNodes = sorted.drop(1)
                                            }) {
                                                Text("Keep oldest", color = colors.accent)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
    }

    confirmTrashNodes?.let { toTrash ->
        ConfirmActionDialog(
            title = "Move ${toTrash.size} duplicate(s) to Trash?",
            message = "One copy will be kept. The remaining ${toTrash.size} file(s) will move to Trash.",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                confirmTrashNodes = null
                scope.launch {
                    val moved = operationsEngine.moveToTrash(toTrash, userPrefs.trashRetentionDays).getOrDefault(0)
                    rescan()
                    snackbarHostState.showSnackbar("Moved $moved duplicate(s) to Trash")
                }
            },
            onDismiss = { confirmTrashNodes = null }
        )
    }
}

@Composable
fun LargeFilesScreen(
    indexRepository: IndexRepository,
    operationsEngine: FileOperationsEngine,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenFileDetails: (FileNode) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedChip by remember { mutableStateOf("Over 100 MB") }
    val threshold = when (selectedChip) {
        "Over 500 MB" -> 500L * 1024L * 1024L
        "Over 1 GB" -> 1024L * 1024L * 1024L
        else -> 100L * 1024L * 1024L
    }
    val largeFiles by indexRepository.observeLargeFiles(threshold).collectAsStateWithLifecycle(initialValue = emptyList())
    var deleteTarget by remember { mutableStateOf<FileNode?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundActionButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.cd_back), onBack)
                Text(
                    text = stringResource(R.string.large_files_title),
                    style = textStyles.screenTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(48.dp))
            }

            FilterChipRow(
                chips = listOf("Over 100 MB", "Over 500 MB", "Over 1 GB"),
                selectedChip = selectedChip,
                onChipSelected = { selectedChip = it }
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (largeFiles.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Inventory2,
                    title = "No large files",
                    body = "No files $selectedChip were found on this device.",
                    illustration = EmptyIllustrationType.FOLDER
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp)
                ) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .specCardElevation(RoundedCornerShape(20.dp)),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface
                        ) {
                            Column {
                                largeFiles.forEachIndexed { idx, file ->
                                    if (idx > 0) InsetRowDivider()
                                    val sizeLabel = Formatters.formatBytesBinary(file.size)
                                    val over1Gb = file.size >= 1024L * 1024L * 1024L
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 72.dp)
                                            .clickable { onOpenFileDetails(file) }
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FileThumbnailOrBadge(file, userPrefs.showThumbnails, sizeDp = 56.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.name, style = textStyles.rowTitleStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = "$sizeLabel • ${Formatters.formatDateOnly(file.modifiedAt)}",
                                                style = textStyles.rowCaption,
                                                color = if (over1Gb) colors.accent else colors.textSecondary
                                            )
                                        }
                                        IconButton(onClick = {
                                            if (userPrefs.confirmBeforeDelete) {
                                                deleteTarget = file
                                            } else {
                                                scope.launch {
                                                    operationsEngine.moveToTrash(listOf(file), userPrefs.trashRetentionDays)
                                                    snackbarHostState.showSnackbar("Moved to Trash")
                                                }
                                            }
                                        }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Move to Trash", tint = colors.destructive)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = "Move to Trash?",
            message = "Move \"${target.name}\" (${Formatters.formatBytesBinary(target.size)}) to Trash?",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    operationsEngine.moveToTrash(listOf(target), userPrefs.trashRetentionDays)
                    snackbarHostState.showSnackbar("Moved to Trash")
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
fun CleanUpScreen(
    volumeResolver: VolumeResolver,
    indexRepository: IndexRepository,
    operationsEngine: FileOperationsEngine,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenLargeFiles: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val scope = rememberCoroutineScope()

    var internalVol by remember { mutableStateOf<StorageVolumeInfo?>(null) }
    var report by remember { mutableStateOf<CleanUpReport?>(null) }
    var cleanEmptyFolders by remember { mutableStateOf(true) }
    var cleanAppCache by remember { mutableStateOf(true) }
    var cleanInstalledApks by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var freedMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(userPrefs.safTreeUris) {
        internalVol = volumeResolver.getVolumes(userPrefs.safTreeUris).firstOrNull { it.id == "internal" }
        report = indexRepository.scanCleanUpTargets()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundActionButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.cd_back), onBack)
                Text(
                    text = stringResource(R.string.clean_up_title),
                    style = textStyles.screenTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(48.dp))
            }
            Text(
                text = "Android doesn't allow clearing other apps' data.",
                style = textStyles.rowCaption,
                color = colors.textSecondaryAccessible
            )
        }

        item {
            val pct = internalVol?.usedPercent ?: 0
            val frac = internalVol?.usedFraction ?: 0f
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .specCardElevation(RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StorageDonut(fraction = frac, sizeDp = 76.dp, strokeWidth = 9.dp) {
                        Text("$pct%", style = textStyles.cardTitle, color = colors.textPrimary)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.clean_up_space), style = textStyles.rowTitleStrong, color = colors.textPrimary)
                        Text(stringResource(R.string.clean_up_sub), style = textStyles.rowCaption, color = colors.textSecondary)
                    }
                    CleanUpBroomIcon(sizeDp = 48.dp)
                }
            }
        }

        if (freedMessage != null) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.accentTint) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.accent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(freedMessage!!, style = textStyles.cardTitle, color = colors.textPrimary)
                    }
                }
            }
        }

        item {
            val r = report
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .specCardElevation(RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface
            ) {
                Column {
                    CleanUpCheckRow(
                        title = "Empty folders",
                        subtitle = "${r?.emptyFolderCount ?: 0} folders",
                        checked = cleanEmptyFolders,
                        onCheckedChange = { cleanEmptyFolders = it }
                    )
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    CleanUpCheckRow(
                        title = "App temporary cache",
                        subtitle = Formatters.formatBytesBinary(r?.tempCacheBytes ?: 0L),
                        checked = cleanAppCache,
                        onCheckedChange = { cleanAppCache = it }
                    )
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    CleanUpCheckRow(
                        title = "Installed APK files",
                        subtitle = "${r?.installedApks?.size ?: 0} APKs • ${Formatters.formatBytesBinary(r?.installedApkBytes ?: 0L)}",
                        checked = cleanInstalledApks,
                        onCheckedChange = { cleanInstalledApks = it }
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .specCardElevation(RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface
            ) {
                Column {
                    MeToolRow(Icons.Outlined.ContentCopy, stringResource(R.string.duplicates_title), "Review identical files", onOpenDuplicates)
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    MeToolRow(Icons.Outlined.Inventory2, stringResource(R.string.large_files_title), "Review files over 100 MB", onOpenLargeFiles)
                }
            }
        }

        item {
            val anySelected = cleanEmptyFolders || cleanAppCache || cleanInstalledApks
            PrimaryOrangeButton(
                text = "Clean",
                enabled = anySelected && report != null,
                onClick = { showConfirm = true }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showConfirm) {
        ConfirmActionDialog(
            title = "Clean selected items?",
            message = "Empty folders and app cache will be removed directly; installed APKs will move to Trash.",
            confirmLabel = "Clean",
            isDestructive = true,
            onConfirm = {
                showConfirm = false
                val r = report ?: return@ConfirmActionDialog
                scope.launch {
                    var freedBytes = 0L
                    var removedFolders = 0
                    val removedPaths = mutableListOf<String>()
                    withContext(Dispatchers.IO) {
                        if (cleanEmptyFolders) {
                            r.emptyFolders.forEach { dir ->
                                if (dir.delete()) {
                                    removedFolders++
                                    removedPaths.add(dir.absolutePath)
                                }
                            }
                        }
                        if (cleanAppCache) {
                            r.tempCacheFiles.forEach { f ->
                                val len = f.length()
                                if (f.delete()) {
                                    freedBytes += len
                                    removedPaths.add(f.absolutePath)
                                }
                            }
                        }
                    }
                    removedPaths.forEach { path -> indexRepository.removeIndexedPath(path) }
                    if (cleanInstalledApks && r.installedApks.isNotEmpty()) {
                        freedBytes += r.installedApkBytes
                        operationsEngine.moveToTrash(r.installedApks, userPrefs.trashRetentionDays)
                    }
                    freedMessage = "Freed ${Formatters.formatBytesBinary(freedBytes)} ($removedFolders empty folders removed)"
                    internalVol = volumeResolver.getVolumes(userPrefs.safTreeUris).firstOrNull { it.id == "internal" }
                    report = indexRepository.scanCleanUpTargets()
                }
            },
            onDismiss = { showConfirm = false }
        )
    }
}

@Composable
private fun CleanUpCheckRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = textStyles.rowTitle, color = colors.textPrimary)
            Text(subtitle, style = textStyles.rowCaption, color = colors.textSecondary)
        }
    }
}
