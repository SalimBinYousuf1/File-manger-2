package com.example.ui.details

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.fs.VolumeResolver
import com.example.data.index.IndexRepository
import com.example.data.local.CategoryStatsRow
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserPreferences
import com.example.domain.archive.ArchiveResult
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.StorageVolumeInfo
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import com.example.ui.components.BottomBarAction
import com.example.ui.components.CleanUpBroomIcon
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.FileThumbnailOrBadge
import com.example.ui.components.FloatingActionBar
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.RoundActionButton
import com.example.ui.components.StorageDonut
import com.example.ui.components.specCardElevation
import com.example.ui.files.ArchivePasswordDialog
import com.example.ui.files.CompressZipDialog
import com.example.ui.files.FilesViewModel
import com.example.ui.files.MoreOptionsBottomSheet
import com.example.ui.files.MultiPropertiesDialog
import com.example.ui.files.RenameSingleDialog
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.AndroidFileIntents
import com.example.util.CategoryDetector
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun FileDetailsScreen(
    filePath: String,
    volumeId: String,
    filesViewModel: FilesViewModel,
    indexRepository: IndexRepository,
    volumeResolver: VolumeResolver,
    onBack: () -> Unit,
    onOpenContainingFolder: (volumeId: String, folderPath: String) -> Unit,
    onOpenMoveTo: (List<FileNode>, Boolean) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val filesUiState by filesViewModel.uiState.collectAsStateWithLifecycle()

    var currentPath by remember(filePath) { mutableStateOf(filePath) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val fileNode = remember(currentPath, volumeId, refreshTick) {
        if (currentPath.startsWith("content://")) {
            val doc = volumeResolver.resolveDocumentFile(currentPath)
            val docName = doc?.name ?: volumeResolver.resolveDisplayName(currentPath)
            val mime = doc?.type ?: CategoryDetector.guessMimeType(docName)
            val isDir = doc?.isDirectory == true
            FileNode(
                volumeId = volumeId,
                path = currentPath,
                name = docName,
                isDirectory = isDir,
                size = if (isDir) 0L else doc?.length() ?: 0L,
                modifiedAt = doc?.lastModified() ?: 0L,
                mimeType = mime,
                category = CategoryDetector.detectCategory(docName, mime, isDir),
                isReadOnly = doc?.canWrite() != true,
                isSafUri = true
            )
        } else {
            volumeResolver.fileToNode(volumeId, File(currentPath))
        }
    }
    val isFavourite = currentPath in filesUiState.favouritePaths

    var dimensions by remember(currentPath) { mutableStateOf<Pair<Int, Int>?>(null) }
    var durationMs by remember(currentPath) { mutableStateOf<Long?>(null) }
    var sha256 by remember(currentPath) { mutableStateOf<String?>(null) }
    var videoThumb by remember(currentPath) { mutableStateOf<Bitmap?>(null) }
    var pdfPageBitmap by remember(currentPath) { mutableStateOf<Bitmap?>(null) }
    var pdfPageIndex by remember(currentPath) { mutableIntStateOf(0) }
    var pdfPageCount by remember(currentPath) { mutableIntStateOf(0) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showExactBytes by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showCompressDialog by remember { mutableStateOf(false) }
    var showExtractPasswordDialog by remember { mutableStateOf(false) }
    var showPropertiesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentPath) {
        if (!currentPath.startsWith("content://")) {
            val (dims, dur) = indexRepository.computeMediaMetadata(currentPath)
            dimensions = dims
            durationMs = dur
        }
        if (fileNode.category == FileCategory.VIDEOS) {
            videoThumb = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    if (currentPath.startsWith("content://")) {
                        retriever.setDataSource(context, Uri.parse(currentPath))
                    } else {
                        retriever.setDataSource(currentPath)
                    }
                    retriever.getFrameAtTime(0)
                } catch (_: Exception) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }
    }

    LaunchedEffect(currentPath, pdfPageIndex) {
        if (fileNode.extension == "pdf") {
            withContext(Dispatchers.IO) {
                var fd: ParcelFileDescriptor? = null
                var renderer: PdfRenderer? = null
                var page: PdfRenderer.Page? = null
                try {
                    fd = if (currentPath.startsWith("content://")) {
                        context.contentResolver.openFileDescriptor(Uri.parse(currentPath), "r")
                    } else {
                        ParcelFileDescriptor.open(File(currentPath), ParcelFileDescriptor.MODE_READ_ONLY)
                    }
                    if (fd != null) {
                        renderer = PdfRenderer(fd)
                        val count = renderer.pageCount.coerceAtLeast(1)
                        val clampedIdx = pdfPageIndex.coerceIn(0, count - 1)
                        page = renderer.openPage(clampedIdx)
                        val maxSide = max(page.width, page.height).coerceAtLeast(1)
                        val scale = if (maxSide > 1200) 1200f / maxSide.toFloat() else 1f
                        val bmpW = (page.width * scale).roundToInt().coerceAtLeast(1)
                        val bmpH = (page.height * scale).roundToInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        pdfPageCount = count
                        pdfPageIndex = clampedIdx
                        pdfPageBitmap = bmp
                    }
                } catch (_: Exception) {
                    pdfPageBitmap = null
                } finally {
                    runCatching { page?.close() }
                    runCatching { renderer?.close() }
                    runCatching { fd?.close() }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundActionButton(
                        icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        testTag = "file_details_back"
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    RoundActionButton(
                        icon = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.share),
                        onClick = { AndroidFileIntents.shareFiles(context, listOf(fileNode)) }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    RoundActionButton(
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.cd_more),
                        onClick = { showMoreSheet = true }
                    )
                }
            }

            // Preview Card (Reference 5 left, Spec 5.11)
            item {
                val previewShape = RoundedCornerShape(24.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .specCardElevation(shape = previewShape)
                        .clip(previewShape)
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        fileNode.category == FileCategory.IMAGES -> {
                            AsyncImage(
                                model = if (fileNode.isSafUri) Uri.parse(fileNode.path) else File(fileNode.path),
                                contentDescription = fileNode.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        fileNode.category == FileCategory.VIDEOS && videoThumb != null -> {
                            Image(
                                bitmap = videoThumb!!.asImageBitmap(),
                                contentDescription = fileNode.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.4f))
                                    .clickable { AndroidFileIntents.openFile(context, fileNode) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                        fileNode.extension == "pdf" && pdfPageBitmap != null -> {
                            Image(
                                bitmap = pdfPageBitmap!!.asImageBitmap(),
                                contentDescription = fileNode.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            FileThumbnailOrBadge(file = fileNode, showThumbnails = false, sizeDp = 88.dp)
                        }
                    }

                    // Page / media counter pill (images 1 / 1 or multi-page PDF)
                    val showCounter = (fileNode.extension == "pdf" && pdfPageCount > 0) || fileNode.category == FileCategory.IMAGES
                    if (showCounter) {
                        val isPdf = fileNode.extension == "pdf" && pdfPageCount > 0
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .defaultMinSize(minWidth = 44.dp, minHeight = 26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(colors.pillDark)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isPdf && pdfPageCount > 1) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = "Previous page",
                                    tint = if (pdfPageIndex > 0) Color.White else Color.White.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable(enabled = pdfPageIndex > 0) { pdfPageIndex-- }
                                )
                            }
                            Text(
                                text = if (isPdf) "${pdfPageIndex + 1} / $pdfPageCount" else "1 / 1",
                                style = textStyles.counter,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            if (isPdf && pdfPageCount > 1) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Next page",
                                    tint = if (pdfPageIndex < pdfPageCount - 1) Color.White else Color.White.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable(enabled = pdfPageIndex < pdfPageCount - 1) { pdfPageIndex++ }
                                )
                            }
                        }
                    }
                }
            }

            // Summary Card
            item {
                val summaryShape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .specCardElevation(shape = summaryShape),
                    shape = summaryShape,
                    color = colors.surface
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FileThumbnailOrBadge(
                            file = fileNode,
                            showThumbnails = false,
                            sizeDp = 52.dp,
                            useDetailsVioletBadge = true
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fileNode.name,
                                style = textStyles.rowTitleStrong,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val typeDesc = if (fileNode.category == FileCategory.IMAGES && fileNode.extension in setOf("jpg", "jpeg")) {
                                "JPEG Image"
                            } else {
                                fileNode.extension.uppercase().ifEmpty { fileNode.category.label }
                            }
                            Text(
                                text = "${Formatters.formatBytesBinary(fileNode.size)} • $typeDesc",
                                style = textStyles.rowCaption,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Metadata Card
            item {
                val metaShape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(shape = metaShape),
                    shape = metaShape,
                    color = colors.surface
                ) {
                    Column {
                        val displayParent = when {
                            fileNode.isSafUri -> "Connected Location"
                            fileNode.parentPath.isBlank() -> "Internal Storage"
                            else -> fileNode.parentPath.replace(volumeResolver.getInternalRootPath(), "Internal Storage")
                        }
                        DetailRow(
                            icon = Icons.Outlined.Folder,
                            label = stringResource(R.string.location),
                            value = displayParent,
                            hasChevron = fileNode.parentPath.isNotBlank() && !fileNode.isSafUri,
                            onClick = {
                                if (fileNode.parentPath.isNotBlank() && !fileNode.isSafUri) {
                                    onOpenContainingFolder(fileNode.volumeId, fileNode.parentPath)
                                }
                            }
                        )
                        InsetRowDivider(startInset = 56.dp)
                        DetailRow(
                            icon = Icons.Outlined.CalendarToday,
                            label = stringResource(R.string.modified),
                            value = Formatters.formatShortDateTime(fileNode.modifiedAt),
                            hasChevron = false,
                            onClick = {}
                        )
                        dimensions?.let { (w, h) ->
                            InsetRowDivider(startInset = 56.dp)
                            DetailRow(
                                icon = Icons.Outlined.AspectRatio,
                                label = stringResource(R.string.dimensions),
                                value = "$w × $h",
                                hasChevron = false,
                                onClick = {}
                            )
                        }
                        durationMs?.let { dur ->
                            InsetRowDivider(startInset = 56.dp)
                            DetailRow(
                                icon = Icons.Outlined.Timer,
                                label = stringResource(R.string.duration),
                                value = Formatters.formatDuration(dur),
                                hasChevron = false,
                                onClick = {}
                            )
                        }
                        InsetRowDivider(startInset = 56.dp)
                        DetailRow(
                            icon = Icons.Outlined.Inventory2,
                            label = stringResource(R.string.size_label),
                            value = if (showExactBytes) "${fileNode.size} bytes" else Formatters.formatBytesBinary(fileNode.size),
                            hasChevron = true,
                            onClick = { showExactBytes = !showExactBytes }
                        )
                        InsetRowDivider(startInset = 56.dp)
                        DetailRow(
                            icon = Icons.Outlined.Description,
                            label = stringResource(R.string.mime_type),
                            value = fileNode.mimeType.ifBlank { "application/octet-stream" },
                            hasChevron = false,
                            onClick = {}
                        )
                        InsetRowDivider(startInset = 56.dp)
                        DetailRow(
                            icon = Icons.Outlined.Fingerprint,
                            label = stringResource(R.string.checksum),
                            value = sha256 ?: "Tap to compute SHA-256",
                            hasChevron = sha256 == null,
                            onClick = {
                                scope.launch {
                                    if (sha256 == null) {
                                        sha256 = indexRepository.computeFileSha256(fileNode.path) ?: "Unavailable"
                                    } else {
                                        clipboardManager.setText(AnnotatedString(sha256!!))
                                        snackbarHostState.showSnackbar("SHA-256 copied")
                                    }
                                }
                            }
                        )
                        InsetRowDivider(startInset = 56.dp)
                        val (canRead, canWrite) = if (fileNode.isSafUri) {
                            val doc = volumeResolver.resolveDocumentFile(fileNode.path)
                            (doc?.canRead() == true) to (doc?.canWrite() == true)
                        } else {
                            val f = File(fileNode.path)
                            f.canRead() to f.canWrite()
                        }
                        DetailRow(
                            icon = Icons.Outlined.LockOpen,
                            label = stringResource(R.string.permissions),
                            value = "Read: ${if (canRead) "Yes" else "No"} • Write: ${if (canWrite) "Yes" else "No"}",
                            hasChevron = false,
                            onClick = {}
                        )
                    }
                }
            }
        }

        FloatingActionBar(
            modifier = Modifier.align(Alignment.BottomCenter),
            actions = listOf(
                BottomBarAction(
                    id = "open",
                    label = stringResource(R.string.action_open),
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    onClick = {
                        if (!AndroidFileIntents.openFile(context, fileNode)) {
                            scope.launch { snackbarHostState.showSnackbar("No app can open this file.") }
                        }
                    }
                ),
                BottomBarAction(
                    id = "share",
                    label = stringResource(R.string.share),
                    icon = Icons.Outlined.Share,
                    onClick = { AndroidFileIntents.shareFiles(context, listOf(fileNode)) }
                ),
                BottomBarAction(
                    id = "delete",
                    label = stringResource(R.string.delete),
                    icon = Icons.Outlined.DeleteOutline,
                    isDestructive = true,
                    onClick = {
                        if (filesUiState.confirmBeforeDelete) {
                            showDeleteConfirm = true
                        } else {
                            filesViewModel.deleteToTrash(listOf(fileNode)) { onBack() }
                        }
                    }
                ),
                BottomBarAction(
                    id = "more",
                    label = stringResource(R.string.more),
                    icon = Icons.Outlined.MoreHoriz,
                    onClick = { showMoreSheet = true }
                )
            )
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        )
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = "Move to Trash?",
            message = "Move \"${fileNode.name}\" to Trash?",
            confirmLabel = "Move to Trash",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                filesViewModel.deleteToTrash(listOf(fileNode)) { onBack() }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showMoreSheet) {
        MoreOptionsBottomSheet(
            targets = listOf(fileNode),
            isFavourite = isFavourite,
            onDismiss = { showMoreSheet = false },
            onOpen = {
                if (!AndroidFileIntents.openFile(context, fileNode)) {
                    scope.launch { snackbarHostState.showSnackbar("No app can open this file.") }
                }
            },
            onShare = { AndroidFileIntents.shareFiles(context, listOf(fileNode)) },
            onMoveTo = { onOpenMoveTo(listOf(fileNode), true) },
            onCopyTo = { onOpenMoveTo(listOf(fileNode), false) },
            onRename = { showRenameDialog = true },
            onCompress = { showCompressDialog = true },
            onExtract = {
                filesViewModel.extractArchive(fileNode) { res ->
                    when (res) {
                        is ArchiveResult.Success -> scope.launch {
                            snackbarHostState.showSnackbar("Extracted ${res.filesProcessed} items")
                        }
                        is ArchiveResult.PasswordRequired, is ArchiveResult.WrongPassword -> {
                            showExtractPasswordDialog = true
                        }
                        is ArchiveResult.Error -> scope.launch {
                            snackbarHostState.showSnackbar(res.message)
                        }
                    }
                }
            },
            onDetails = {
                scope.launch { listState.animateScrollToItem(2) }
            },
            onSetWallpaper = {
                filesViewModel.setAsWallpaper(context, fileNode) { ok ->
                    scope.launch { snackbarHostState.showSnackbar(if (ok) "Wallpaper updated" else "Failed") }
                }
            },
            onToggleFavourite = {
                filesViewModel.toggleFavourite(fileNode) { isNowFav ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (isNowFav) "Added to Favorites" else "Removed from Favorites"
                        )
                    }
                }
            },
            onMoveToSafeFolder = {
                filesViewModel.moveToSafeFolder(listOf(fileNode)) { _, err ->
                    if (err != null) {
                        scope.launch { snackbarHostState.showSnackbar(err) }
                    } else {
                        onBack()
                    }
                }
            },
            onProperties = { showPropertiesDialog = true }
        )
    }

    if (showRenameDialog) {
        RenameSingleDialog(
            node = fileNode,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                filesViewModel.renameItem(fileNode, newName) { res ->
                    showRenameDialog = false
                    if (res.isSuccess) {
                        val updated = res.getOrThrow()
                        currentPath = updated.path
                        refreshTick++
                        scope.launch { snackbarHostState.showSnackbar("Renamed to $newName") }
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: "Rename failed")
                        }
                    }
                }
            }
        )
    }

    if (showCompressDialog) {
        CompressZipDialog(
            targets = listOf(fileNode),
            onDismiss = { showCompressDialog = false },
            onConfirm = { zipName, password ->
                showCompressDialog = false
                filesViewModel.compressSelection(listOf(fileNode), zipName, password) { res ->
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

    if (showExtractPasswordDialog) {
        ArchivePasswordDialog(
            archiveName = fileNode.name,
            onDismiss = { showExtractPasswordDialog = false },
            onConfirm = { pass ->
                filesViewModel.extractArchive(fileNode, password = pass) { res ->
                    when (res) {
                        is ArchiveResult.Success -> {
                            showExtractPasswordDialog = false
                            scope.launch { snackbarHostState.showSnackbar("Extracted ${res.filesProcessed} items") }
                        }
                        is ArchiveResult.WrongPassword -> scope.launch {
                            snackbarHostState.showSnackbar(res.message)
                        }
                        is ArchiveResult.Error -> {
                            showExtractPasswordDialog = false
                            scope.launch { snackbarHostState.showSnackbar(res.message) }
                        }
                        else -> Unit
                    }
                }
            }
        )
    }

    if (showPropertiesDialog) {
        MultiPropertiesDialog(
            nodes = listOf(fileNode),
            onDismiss = { showPropertiesDialog = false }
        )
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    hasChevron: Boolean,
    onClick: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = textStyles.rowTitleStrong, color = colors.textPrimary)
            Text(value, style = textStyles.rowCaption, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (hasChevron) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun StorageDetailsScreen(
    volumeId: String,
    volumeResolver: VolumeResolver,
    indexRepository: IndexRepository,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenCleanUp: () -> Unit,
    onOpenCategorySearch: (FileCategory) -> Unit,
    onOpenFolder: (volumeId: String, path: String) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    var volume by remember { mutableStateOf<StorageVolumeInfo?>(null) }
    var totalFiles by remember { mutableIntStateOf(0) }
    var totalFolders by remember { mutableIntStateOf(0) }
    var catStats by remember { mutableStateOf<List<CategoryStatsRow>>(emptyList()) }
    var topFolders by remember { mutableStateOf<List<CategoryStatsRow>>(emptyList()) }

    LaunchedEffect(volumeId, userPrefs.safTreeUris) {
        val vols = volumeResolver.getVolumes(userPrefs.safTreeUris)
        volume = vols.firstOrNull { it.id == volumeId } ?: vols.firstOrNull()
    }
    LaunchedEffect(Unit) {
        launch { indexRepository.totalFilesCount.collect { totalFiles = it } }
        launch { indexRepository.totalFoldersCount.collect { totalFolders = it } }
        launch { indexRepository.categoryStats.collect { catStats = it } }
        launch { indexRepository.topFoldersBySize.collect { topFolders = it } }
    }

    val counts = catStats.associateBy { it.category }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top bar (Title: "Storage" per D5 / Spec 5.12)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundActionButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    testTag = "storage_details_back"
                )
                Text(
                    text = stringResource(R.string.storage_title),
                    style = textStyles.screenTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                RoundActionButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.cd_more),
                    onClick = onOpenCleanUp
                )
            }
        }

        // Donut summary (Reference 5 right, Spec 5.12)
        item {
            val pct = volume?.usedPercent ?: 0
            val fraction = volume?.usedFraction ?: 0f
            val used = volume?.let { Formatters.formatBytesDecimal(it.usedBytes) } ?: "0 GB"
            val total = volume?.let { Formatters.formatBytesDecimal(it.totalBytes) } ?: "128 GB"

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StorageDonut(
                    fraction = fraction,
                    sizeDp = 176.dp,
                    strokeWidth = 15.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$pct%",
                            style = textStyles.storageLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Used",
                            style = textStyles.rowMetaBody,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = volume?.name ?: stringResource(R.string.internal_storage),
                        style = textStyles.rowTitleStrong,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$used / $total",
                        style = textStyles.rowMetaBody,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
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
            }
        }

        // Manage Storage row
        item {
            val manageShape = RoundedCornerShape(20.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .specCardElevation(shape = manageShape)
                    .clip(manageShape)
                    .clickable(onClick = onOpenCleanUp),
                shape = manageShape,
                color = colors.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.manage_storage),
                        style = textStyles.rowTitleStrong,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // File Properties card (Reference 5 right)
        item {
            Text(
                text = stringResource(R.string.file_properties),
                style = textStyles.sectionHeaderMedium.copy(fontWeight = FontWeight.Normal),
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            val propertyRows = listOf(
                Triple(Icons.Outlined.Description, stringResource(R.string.total_files), totalFiles.toLong() to FileCategory.ALL),
                Triple(Icons.Outlined.Folder, stringResource(R.string.folders), totalFolders.toLong() to FileCategory.FOLDERS),
                Triple(Icons.Outlined.Image, stringResource(R.string.categories_images), (counts[FileCategory.IMAGES.name]?.itemCount ?: 0L) to FileCategory.IMAGES),
                Triple(Icons.Outlined.VideoLibrary, stringResource(R.string.categories_videos), (counts[FileCategory.VIDEOS.name]?.itemCount ?: 0L) to FileCategory.VIDEOS),
                Triple(Icons.Outlined.MusicNote, stringResource(R.string.categories_audio), (counts[FileCategory.AUDIO.name]?.itemCount ?: 0L) to FileCategory.AUDIO),
                Triple(Icons.Outlined.Description, stringResource(R.string.categories_documents), (counts[FileCategory.DOCUMENTS.name]?.itemCount ?: 0L) to FileCategory.DOCUMENTS),
                Triple(Icons.Outlined.Inventory2, "Other", (counts[FileCategory.OTHER.name]?.itemCount ?: 0L) to FileCategory.OTHER)
            )
            val propShape = RoundedCornerShape(20.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .specCardElevation(shape = propShape),
                shape = propShape,
                color = colors.surface
            ) {
                Column {
                    propertyRows.forEachIndexed { idx, (icon, label, pair) ->
                        if (idx > 0) InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable {
                                    if (pair.second != FileCategory.ALL && pair.second != FileCategory.FOLDERS) {
                                        onOpenCategorySearch(pair.second)
                                    }
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(label, style = textStyles.rowTitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            Text("%,d".format(pair.first), style = textStyles.rowTitleStrong, color = colors.textPrimary)
                        }
                    }
                }
            }
        }

        // Top largest folders
        if (topFolders.isNotEmpty()) {
            item {
                Text(
                    text = "Largest Folders",
                    style = textStyles.sectionHeaderMedium.copy(fontWeight = FontWeight.Normal),
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                val topShape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(shape = topShape),
                    shape = topShape,
                    color = colors.surface
                ) {
                    Column {
                        topFolders.forEachIndexed { idx, row ->
                            if (idx > 0) InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clickable { onOpenFolder("internal", row.category) }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Folder, contentDescription = null, tint = colors.folderYellowDark, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = File(row.category).name.ifEmpty { row.category },
                                    style = textStyles.rowTitle,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = Formatters.formatBytesDecimal(row.totalSize),
                                    style = textStyles.rowCaption,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Clean Up Space Card (Reference 5 right)
        item {
            val cleanShape = RoundedCornerShape(20.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 84.dp)
                    .specCardElevation(shape = cleanShape)
                    .testTag("storage_clean_up_card")
                    .clip(cleanShape)
                    .clickable(onClick = onOpenCleanUp),
                shape = cleanShape,
                color = colors.surface
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CleanUpBroomIcon(sizeDp = 48.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.clean_up_space),
                            style = textStyles.rowTitleStrong,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.clean_up_sub),
                            style = textStyles.rowCaption,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
