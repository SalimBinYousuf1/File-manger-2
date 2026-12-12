package com.example.ui.trash

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.TrashEntryEntity
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserPreferences
import com.example.domain.model.FileNode
import com.example.domain.ops.FileOperationsEngine
import com.example.ui.components.BottomBarAction
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyIllustrationType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileThumbnailOrBadge
import com.example.ui.components.FloatingActionBar
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.RoundActionButton
import com.example.ui.components.SelectionCheckCircle
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.CategoryDetector
import com.example.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrashScreen(
    operationsEngine: FileOperationsEngine,
    preferences: AppPreferences,
    onBack: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val entries by operationsEngine.trashEntries.collectAsStateWithLifecycle(initialValue = emptyList())
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val selectionMode = selectedIds.isNotEmpty()
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var deleteConfirmEntries by remember { mutableStateOf<List<TrashEntryEntity>?>(null) }

    val totalSize = entries.sumOf { it.size }
    val now = System.currentTimeMillis()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectionMode) {
                    RoundActionButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        onClick = { selectedIds = emptySet() }
                    )
                    Text(
                        text = pluralStringResource(R.plurals.selected_count, selectedIds.size, selectedIds.size),
                        style = textStyles.screenTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.width(48.dp))
                } else {
                    RoundActionButton(
                        icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        testTag = "trash_back"
                    )
                    Text(
                        text = stringResource(R.string.trash_title),
                        style = textStyles.screenTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    TextButton(
                        enabled = entries.isNotEmpty(),
                        onClick = { showEmptyConfirm = true },
                        modifier = Modifier.testTag("trash_empty_button")
                    ) {
                        Text(
                            text = stringResource(R.string.empty_action),
                            style = textStyles.buttonLabel,
                            color = if (entries.isNotEmpty()) colors.destructive else colors.textTertiary
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.DeleteOutline,
                    title = stringResource(R.string.trash_empty_title),
                    body = stringResource(R.string.trash_empty_body),
                    illustration = EmptyIllustrationType.TRASH
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .specCardElevation(RoundedCornerShape(20.dp)),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text(
                                    text = "${entries.size} items • ${Formatters.formatBytesBinary(totalSize)}",
                                    style = textStyles.rowTitleStrong,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val retentionText = if (userPrefs.trashRetentionDays <= 0) {
                                    "Items are kept until you delete them."
                                } else {
                                    "Items are kept for ${userPrefs.trashRetentionDays} days."
                                }
                                Text(retentionText, style = textStyles.rowCaption, color = colors.textSecondary)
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
                                entries.forEachIndexed { idx, entry ->
                                    if (idx > 0) InsetRowDivider()
                                    val daysLeft = if (entry.expiresAt > 0) {
                                        ((entry.expiresAt - now) / 86_400_000L).toInt().coerceAtLeast(0)
                                    } else null
                                    val isSelected = entry.id in selectedIds
                                    val pseudoNode = FileNode(
                                        volumeId = entry.volumeId,
                                        path = entry.trashedPath,
                                        name = entry.name,
                                        isDirectory = entry.isDirectory,
                                        size = entry.size,
                                        modifiedAt = entry.deletedAt,
                                        mimeType = entry.mime,
                                        category = CategoryDetector.detectCategory(entry.name, entry.mime, entry.isDirectory)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 72.dp)
                                            .background(if (isSelected) colors.selectedRow else Color.Transparent)
                                            .combinedClickable(
                                                onClick = {
                                                    if (selectionMode) {
                                                        selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                                                    } else {
                                                        selectedIds = setOf(entry.id)
                                                    }
                                                },
                                                onLongClick = { selectedIds = selectedIds + entry.id }
                                            )
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FileThumbnailOrBadge(file = pseudoNode, showThumbnails = userPrefs.showThumbnails, sizeDp = 56.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.name,
                                                style = textStyles.rowTitleStrong,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Deleted ${Formatters.formatRecentTimestamp(entry.deletedAt)} • from ${entry.sourceFolderName}",
                                                style = textStyles.rowCaption,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (daysLeft != null) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 24.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSelected) colors.selectedRow else colors.searchFieldFill)
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = pluralStringResource(R.plurals.days_left, daysLeft, daysLeft),
                                                    style = textStyles.caption.copy(fontWeight = FontWeight.Medium),
                                                    color = colors.accent
                                                )
                                            }
                                        }
                                        if (selectionMode) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            SelectionCheckCircle(selected = isSelected)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectionMode) {
            val selectedEntries = entries.filter { it.id in selectedIds }
            FloatingActionBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                actions = listOf(
                    BottomBarAction(
                        id = "restore",
                        label = stringResource(R.string.restore),
                        icon = Icons.Outlined.RestoreFromTrash,
                        onClick = {
                            scope.launch {
                                val res = operationsEngine.restoreFromTrash(selectedEntries)
                                selectedIds = emptySet()
                                snackbarHostState.showSnackbar("Restored ${res.getOrDefault(0)} item(s)")
                            }
                        }
                    ),
                    BottomBarAction(
                        id = "delete_now",
                        label = stringResource(R.string.delete),
                        icon = Icons.Outlined.DeleteForever,
                        isDestructive = true,
                        onClick = { deleteConfirmEntries = selectedEntries }
                    ),
                    BottomBarAction(
                        id = "empty_all",
                        label = stringResource(R.string.empty_action),
                        icon = Icons.Outlined.DeleteOutline,
                        isDestructive = true,
                        onClick = { showEmptyConfirm = true }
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

    if (showEmptyConfirm) {
        ConfirmActionDialog(
            title = "Empty Trash?",
            message = "Permanently delete all ${entries.size} items in Trash? This cannot be undone.",
            confirmLabel = "Empty Trash",
            isDestructive = true,
            onConfirm = {
                showEmptyConfirm = false
                selectedIds = emptySet()
                scope.launch { operationsEngine.emptyTrash() }
            },
            onDismiss = { showEmptyConfirm = false }
        )
    }

    deleteConfirmEntries?.let { targets ->
        ConfirmActionDialog(
            title = "Delete permanently?",
            message = "Permanently delete ${targets.size} item(s)? They cannot be recovered.",
            confirmLabel = "Delete permanently",
            isDestructive = true,
            onConfirm = {
                deleteConfirmEntries = null
                selectedIds = emptySet()
                scope.launch { operationsEngine.deleteFromTrashPermanently(targets) }
            },
            onDismiss = { deleteConfirmEntries = null }
        )
    }
}
