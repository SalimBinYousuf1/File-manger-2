package com.example.ui.files

import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.SdCard
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.FileNode
import androidx.compose.foundation.layout.heightIn
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.FileThumbnailOrBadge
import com.example.ui.components.HeroOrangeFolder
import com.example.ui.components.PrimaryOrangeButton
import com.example.ui.components.RoundActionButton
import com.example.ui.components.SelectionCheckCircle
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.FileNameValidator
import com.example.util.Formatters
import com.example.util.NameValidationResult
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CreateFolderScreen(
    filesViewModel: FilesViewModel,
    volumeId: String,
    initialParentPath: String,
    onBack: () -> Unit,
    onFolderCreated: (volumeId: String, createdFolderPath: String) -> Unit
) {
    val state by filesViewModel.uiState.collectAsStateWithLifecycle()
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val scope = rememberCoroutineScope()

    val defaultName = "New Folder"
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(defaultName, selection = TextRange(0, defaultName.length)))
    }
    var selectedParentPath by remember { mutableStateOf(initialParentPath) }
    var serverError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }

    val validation = FileNameValidator.validate(fieldValue.text)
    val canDone = validation is NameValidationResult.Valid

    val handleBack = {
        if (fieldValue.text.trim() != defaultName && fieldValue.text.isNotBlank()) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(onBack = handleBack)

    if (showLocationPicker) {
        DestinationPickerContent(
            title = "Choose Location",
            sourceNodes = emptyList(),
            volumes = state.volumes,
            primaryButtonLabel = "Select",
            onBack = { showLocationPicker = false },
            onConfirmDestination = { _, path ->
                selectedParentPath = path
                showLocationPicker = false
            },
            onCreateFolderInside = null
        )
        return
    }

    val currentVol = state.volumes.firstOrNull { it.id == volumeId }
    val locationLabel = when {
        selectedParentPath == currentVol?.rootPath -> currentVol.name
        selectedParentPath.startsWith("content://") -> currentVol?.name ?: "Connected Folder"
        else -> File(selectedParentPath).name.ifEmpty { "Internal Storage" }
    }
    val spaceLabel = currentVol?.let {
        "${Formatters.formatBytesDecimal(it.usedBytes)} / ${Formatters.formatBytesDecimal(it.totalBytes)}"
    } ?: ""

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundActionButton(
                icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = handleBack,
                testTag = "create_folder_back"
            )
            Text(
                text = stringResource(R.string.create_folder),
                style = textStyles.screenTitle,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            TextButton(
                enabled = canDone,
                onClick = {
                    scope.launch {
                        val res = filesViewModel.operationsEngine.createFolder(
                            parentPath = selectedParentPath,
                            volumeId = volumeId,
                            name = fieldValue.text
                        )
                        if (res.isSuccess) {
                            onFolderCreated(volumeId, res.getOrThrow().absolutePath)
                        } else {
                            serverError = res.exceptionOrNull()?.message
                        }
                    }
                },
                modifier = Modifier.testTag("create_folder_done")
            ) {
                Text(
                    text = stringResource(R.string.done),
                    style = textStyles.buttonLabel,
                    color = if (canDone) colors.accent else colors.textTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
        HeroOrangeFolder(sizeDp = 150.dp)
        Spacer(modifier = Modifier.height(28.dp))

        // Name Field (52dp high, 20dp radius)
        val fieldShape = RoundedCornerShape(20.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .specCardElevation(shape = fieldShape),
            shape = fieldShape,
            color = colors.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = fieldValue,
                    onValueChange = {
                        fieldValue = it
                        serverError = null
                    },
                    singleLine = true,
                    textStyle = textStyles.rowTitle.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_folder_input")
                )
                if (fieldValue.text.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.textTertiary)
                            .clickable {
                                fieldValue = TextFieldValue("")
                                serverError = null
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_clear),
                            tint = colors.surface,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        val errMsg = serverError ?: (validation as? NameValidationResult.Invalid)?.errorMessage
        if (errMsg != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errMsg,
                style = textStyles.caption,
                color = colors.destructive,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.location),
            style = textStyles.sectionCaption,
            color = colors.textSecondary,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))

        val locShape = RoundedCornerShape(20.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .specCardElevation(shape = locShape)
                .clip(locShape)
                .clickable { showLocationPicker = true },
            shape = locShape,
            color = colors.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Home,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(locationLabel, style = textStyles.rowTitleStrong, color = colors.textPrimary)
                    if (spaceLabel.isNotEmpty()) {
                        Text(spaceLabel, style = textStyles.rowCaption, color = colors.textSecondary)
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showDiscardDialog) {
        ConfirmActionDialog(
            title = "Discard folder?",
            message = "Your changes to \"${fieldValue.text.trim()}\" won't be saved.",
            confirmLabel = "Discard",
            isDestructive = true,
            onConfirm = {
                showDiscardDialog = false
                onBack()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }
}

@Composable
fun MoveToScreen(
    filesViewModel: FilesViewModel,
    sourceNodes: List<FileNode>,
    isMove: Boolean,
    onBack: () -> Unit,
    onCreateFolder: (volumeId: String, parentPath: String) -> Unit,
    onCompleted: (String) -> Unit
) {
    val state by filesViewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Box(modifier = Modifier.fillMaxSize()) {
        DestinationPickerContent(
            title = if (isMove) stringResource(R.string.move_to) else stringResource(R.string.copy_to),
            sourceNodes = sourceNodes,
            volumes = state.volumes,
            isMove = isMove,
            primaryButtonLabel = if (isMove) stringResource(R.string.move) else stringResource(R.string.copy),
            onBack = onBack,
            onCreateFolderInside = { volId, path -> onCreateFolder(volId, path) },
            onConfirmDestination = { destVolId, destPath ->
                filesViewModel.operationsEngine.startCopyOrMove(
                    sources = sourceNodes,
                    destFolderPath = destPath,
                    destVolumeId = destVolId,
                    isMove = isMove
                ) { res ->
                    if (res.isSuccess) {
                        filesViewModel.exitSelectionMode()
                        filesViewModel.loadCurrentDirectory()
                        val actionWord = if (isMove) "Moved" else "Copied"
                        onCompleted("$actionWord ${res.getOrDefault(0)} item(s)")
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: "Operation failed")
                        }
                    }
                }
            }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}

private data class DestinationRow(
    val volumeId: String,
    val path: String,
    val name: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
private fun DestinationPickerContent(
    title: String,
    sourceNodes: List<FileNode>,
    volumes: List<com.example.domain.model.StorageVolumeInfo>,
    primaryButtonLabel: String,
    isMove: Boolean = true,
    onBack: () -> Unit,
    onConfirmDestination: (volumeId: String, path: String) -> Unit,
    onCreateFolderInside: ((volumeId: String, path: String) -> Unit)?
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography

    val internalRoot = Environment.getExternalStorageDirectory().absolutePath
    val destinations = remember(volumes) {
        buildList {
            volumes.forEach { vol ->
                add(
                    DestinationRow(
                        volumeId = vol.id,
                        path = vol.rootPath,
                        name = vol.name,
                        subtitle = if (vol.totalBytes > 0L) {
                            "${Formatters.formatBytesDecimal(vol.usedBytes)} / ${Formatters.formatBytesDecimal(vol.totalBytes)}"
                        } else "External Drive",
                        icon = if (vol.isRemovable) Icons.Outlined.SdCard else Icons.Outlined.Smartphone
                    )
                )
            }
            listOf(
                Triple(Environment.DIRECTORY_DOCUMENTS, "Documents", Icons.Outlined.Folder),
                Triple(Environment.DIRECTORY_DOWNLOADS, "Download", Icons.Outlined.Download),
                Triple(Environment.DIRECTORY_MOVIES, "Movies", Icons.Outlined.PlayCircleOutline),
                Triple(Environment.DIRECTORY_MUSIC, "Music", Icons.Outlined.MusicNote),
                Triple(Environment.DIRECTORY_PICTURES, "Pictures", Icons.Outlined.Folder)
            ).forEach { (dirType, label, icon) ->
                val dir = Environment.getExternalStoragePublicDirectory(dirType)
                val free = runCatching { Formatters.formatBytesDecimal(StatFs(internalRoot).availableBytes) }.getOrDefault("")
                add(
                    DestinationRow(
                        volumeId = "internal",
                        path = dir.absolutePath,
                        name = label,
                        subtitle = "$free free",
                        icon = icon
                    )
                )
            }
            // User custom subfolders at internal root
            File(internalRoot).listFiles()
                ?.filter { it.isDirectory && !it.name.startsWith(".") }
                ?.take(8)
                ?.forEach { sub ->
                    if (none { it.path == sub.absolutePath }) {
                        add(
                            DestinationRow(
                                volumeId = "internal",
                                path = sub.absolutePath,
                                name = sub.name,
                                subtitle = "${sub.list()?.size ?: 0} items",
                                icon = Icons.Outlined.Folder
                            )
                        )
                    }
                }
        }
    }

    var selectedPath by remember { mutableStateOf(destinations.firstOrNull()?.path ?: internalRoot) }
    var selectedVolId by remember { mutableStateOf(destinations.firstOrNull()?.volumeId ?: "internal") }
    var isSearchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredDestinations = remember(destinations, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) destinations
        else destinations.filter {
            it.name.contains(q, ignoreCase = true) || it.path.contains(q, ignoreCase = true)
        }
    }

    val sameAsSource = isMove && sourceNodes.isNotEmpty() && sourceNodes.all {
        it.parentPath.trimEnd('/') == selectedPath.trimEnd('/')
    }
    val intoSelf = sourceNodes.any { src ->
        src.isDirectory && (selectedPath.trimEnd('/') == src.path.trimEnd('/') ||
            selectedPath.startsWith(src.path.trimEnd('/') + File.separator))
    }
    val canConfirm = !sameAsSource && !intoSelf

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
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
                testTag = "move_to_back"
            )
            Text(
                text = title,
                style = textStyles.screenTitle,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            RoundActionButton(
                icon = if (isSearchVisible) Icons.Outlined.Close else Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_search),
                onClick = {
                    isSearchVisible = !isSearchVisible
                    if (!isSearchVisible) searchQuery = ""
                },
                testTag = "move_to_search_toggle"
            )
        }

        if (isSearchVisible) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.searchFieldFill)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text("Filter destinations…", style = textStyles.rowCaption, color = colors.textSecondary)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = textStyles.rowTitle.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("move_to_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_clear),
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (sourceNodes.isNotEmpty()) {
                item {
                    val first = sourceNodes.first()
                    val nameText = if (sourceNodes.size == 1) first.name else "${sourceNodes.size} items"
                    val sizeText = Formatters.formatBytesBinary(sourceNodes.sumOf { it.size })
                    val cardShape = RoundedCornerShape(20.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 84.dp)
                            .specCardElevation(shape = cardShape),
                        shape = cardShape,
                        color = colors.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FileThumbnailOrBadge(
                                file = first,
                                showThumbnails = true,
                                sizeDp = 56.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(nameText, style = textStyles.rowTitleStrong, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(sizeText, style = textStyles.rowCaption, color = colors.textSecondary)
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.choose_destination),
                    style = textStyles.sectionCaption,
                    color = colors.textSecondary
                )
            }

            items(filteredDestinations, key = { it.path }) { dest ->
                val selected = dest.path == selectedPath
                val destShape = RoundedCornerShape(18.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (!selected) Modifier.specCardElevation(shape = destShape, halfStrength = true)
                            else Modifier
                        )
                        .testTag("move_to_dest_${dest.name.lowercase().replace(' ', '_')}")
                        .clip(destShape)
                        .clickable {
                            selectedPath = dest.path
                            selectedVolId = dest.volumeId
                        },
                    shape = destShape,
                    color = if (selected) colors.selectedRow else colors.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 72.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = null,
                            tint = if (selected) colors.accent else colors.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dest.name, style = textStyles.rowTitleStrong, color = colors.textPrimary)
                            Text(dest.subtitle, style = textStyles.rowCaption, color = colors.textSecondary)
                        }
                        SelectionCheckCircle(selected = selected)
                    }
                }
            }

            if (onCreateFolderInside != null) {
                item {
                    val newShape = RoundedCornerShape(18.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .specCardElevation(shape = newShape, halfStrength = true)
                            .clip(newShape)
                            .clickable { onCreateFolderInside(selectedVolId, selectedPath) },
                        shape = newShape,
                        color = colors.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreateNewFolder,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.new_folder),
                                style = textStyles.rowTitleStrong,
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }

        if (!canConfirm) {
            Text(
                text = if (intoSelf) {
                    if (isMove) "A folder can't be moved into itself." else "A folder can't be copied into itself."
                } else {
                    "Choose a different folder."
                },
                style = textStyles.caption,
                color = colors.destructive,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        PrimaryOrangeButton(
            text = primaryButtonLabel,
            enabled = canConfirm,
            onClick = { onConfirmDestination(selectedVolId, selectedPath) },
            testTag = "move_to_confirm"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            TextButton(onClick = onBack) {
                Text(
                    stringResource(R.string.cancel),
                    style = textStyles.buttonLabel,
                    color = colors.textPrimary
                )
            }
        }
    }
}
