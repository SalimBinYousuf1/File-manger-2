package com.example.ui.files

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.FileNode
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.SecondaryGreyButton
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.CategoryDetector
import com.example.util.FileNameValidator
import com.example.util.Formatters
import com.example.util.NameValidationResult

private data class SheetActionRow(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreOptionsBottomSheet(
    targets: List<FileNode>,
    isFavourite: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onMoveTo: () -> Unit,
    onCopyTo: () -> Unit,
    onRename: () -> Unit,
    onCompress: () -> Unit,
    onExtract: () -> Unit,
    onDetails: () -> Unit,
    onSetWallpaper: () -> Unit,
    onToggleFavourite: () -> Unit,
    onMoveToSafeFolder: () -> Unit,
    onProperties: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val single = targets.size == 1
    val first = targets.firstOrNull()
    val isSingleImage = single && first != null && !first.isDirectory &&
        first.extension in setOf("jpg", "jpeg", "png", "webp")
    val isSingleSupportedArchive = single && first != null && !first.isDirectory &&
        CategoryDetector.isSupportedExtractArchive(first.name)

    val rows = buildList {
        if (single && first != null && !first.isDirectory) {
            add(SheetActionRow("open", stringResource(R.string.action_open), Icons.AutoMirrored.Outlined.OpenInNew, onOpen))
        }
        if (targets.any { !it.isDirectory }) {
            add(SheetActionRow("share", stringResource(R.string.share), Icons.Outlined.Share, onShare))
        }
        add(SheetActionRow("move_to", stringResource(R.string.action_move_to), Icons.AutoMirrored.Outlined.DriveFileMove, onMoveTo))
        add(SheetActionRow("copy_to", stringResource(R.string.action_copy_to), Icons.Outlined.ContentCopy, onCopyTo))
        add(SheetActionRow("rename", stringResource(R.string.action_rename), Icons.Outlined.DriveFileRenameOutline, onRename))
        add(SheetActionRow("compress", stringResource(R.string.action_compress), Icons.Outlined.FolderZip, onCompress))
        if (isSingleSupportedArchive) {
            add(SheetActionRow("extract", stringResource(R.string.action_extract), Icons.Outlined.Archive, onExtract))
        }
        if (single) {
            add(SheetActionRow("details", stringResource(R.string.action_details), Icons.Outlined.Info, onDetails))
        }
        if (isSingleImage) {
            add(SheetActionRow("wallpaper", stringResource(R.string.action_wallpaper), Icons.Outlined.Image, onSetWallpaper))
        }
        add(
            SheetActionRow(
                "favorite",
                if (isFavourite) stringResource(R.string.action_remove_favorite) else stringResource(R.string.action_add_favorite),
                if (isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                onToggleFavourite
            )
        )
        if (targets.any { !it.isDirectory }) {
            add(SheetActionRow("safe_folder", stringResource(R.string.action_move_safe_folder), Icons.Outlined.Lock, onMoveToSafeFolder))
        }
        add(SheetActionRow("properties", stringResource(R.string.action_properties), Icons.Outlined.Settings, onProperties))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        scrimColor = colors.scrimDim,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.textTertiary)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.more_options),
                style = textStyles.sectionHeader,
                color = colors.textPrimary,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            val cardShape = RoundedCornerShape(20.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .specCardElevation(shape = cardShape),
                shape = cardShape,
                color = colors.surface
            ) {
                Column {
                    rows.forEachIndexed { idx, row ->
                        if (idx > 0) InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("more_option_${row.id}")
                                .clickable {
                                    onDismiss()
                                    row.onClick()
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = row.icon,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = row.label,
                                style = textStyles.rowTitle,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SecondaryGreyButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun RenameSingleDialog(
    node: FileNode,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    var text by remember { mutableStateOf(node.name) }
    var askExtensionChange by remember { mutableStateOf(false) }

    val validation = FileNameValidator.validate(text)
    val oldExt = node.extension
    val newExt = text.trim().substringAfterLast('.', "").lowercase()

    if (askExtensionChange) {
        ConfirmActionDialog(
            title = "Change extension?",
            message = "Changing \".$oldExt\" to \".$newExt\" might keep the file from opening properly.",
            confirmLabel = "Rename",
            isDestructive = false,
            onConfirm = {
                askExtensionChange = false
                onConfirm(text.trim())
            },
            onDismiss = { askExtensionChange = false }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Rename", color = colors.textPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    isError = validation is NameValidationResult.Invalid,
                    label = { Text("Name") }
                )
                if (validation is NameValidationResult.Invalid) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(validation.errorMessage, color = colors.destructive, style = FileManagerThemeTokens.typography.caption)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = validation is NameValidationResult.Valid && text.trim() != node.name,
                onClick = {
                    if (!node.isDirectory && oldExt.isNotEmpty() && oldExt != newExt) {
                        askExtensionChange = true
                    } else {
                        onConfirm(text.trim())
                    }
                }
            ) {
                Text("Rename", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun BatchRenameDialog(
    nodes: List<FileNode>,
    onDismiss: () -> Unit,
    onConfirm: (pattern: String, startNumber: Int, padding: Int) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    var pattern by remember { mutableStateOf("{name}_{n}") }
    var startNumberText by remember { mutableStateOf("1") }
    var padding by remember { mutableIntStateOf(2) }

    val startNumber = startNumberText.toIntOrNull() ?: 1
    val previews = nodes.take(3).mapIndexed { idx, node ->
        FileNameValidator.applyBatchRenamePattern(pattern, node.name, node.modifiedAt, startNumber + idx, padding)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Rename ${nodes.size} items", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text("Pattern") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("{name}", "{n}", "{date}", "{ext}").forEach { token ->
                        FilterChip(
                            selected = false,
                            onClick = { pattern += token },
                            label = { Text(token, style = textStyles.caption) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startNumberText,
                        onValueChange = { startNumberText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Start #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = padding.toString(),
                        onValueChange = {
                            val v = it.toIntOrNull() ?: 1
                            padding = v.coerceIn(1, 6)
                        },
                        label = { Text("Digits (1-6)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Preview:", style = textStyles.caption, color = colors.textSecondary)
                previews.forEach { preview ->
                    Text(preview, style = textStyles.rowCaption, color = colors.accent)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = pattern.isNotBlank(),
                onClick = { onConfirm(pattern, startNumber, padding) }
            ) {
                Text("Rename", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun CompressZipDialog(
    targets: List<FileNode>,
    onDismiss: () -> Unit,
    onConfirm: (zipName: String, password: String?) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val defaultName = if (targets.size == 1 && targets.first().isDirectory) {
        "${targets.first().name}.zip"
    } else {
        "Archive.zip"
    }
    var zipName by remember { mutableStateOf(defaultName) }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Compress to ZIP", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = zipName,
                    onValueChange = { zipName = it },
                    label = { Text("Archive name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = zipName.isNotBlank(),
                onClick = { onConfirm(zipName.trim(), password.takeIf { it.isNotEmpty() }) }
            ) {
                Text("Compress", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun ArchivePasswordDialog(
    archiveName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Password required", color = colors.textPrimary) },
        text = {
            Column {
                Text("Enter password to extract $archiveName", color = colors.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = password.isNotEmpty(),
                onClick = { onConfirm(password) }
            ) {
                Text("Extract", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun MultiPropertiesDialog(
    nodes: List<FileNode>,
    onDismiss: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val totalSize = nodes.sumOf { it.size }
    val folderCount = nodes.count { it.isDirectory }
    val fileCount = nodes.size - folderCount

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Properties", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Items: ${nodes.size} ($fileCount files, $folderCount folders)", color = colors.textPrimary)
                Text("Combined size: ${Formatters.formatBytesBinary(totalSize)} ($totalSize bytes)", color = colors.textSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = colors.accent)
            }
        }
    )
}
