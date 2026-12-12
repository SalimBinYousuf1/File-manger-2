package com.example.ui.recent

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.FileNode
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyIllustrationType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileRowItem
import com.example.ui.components.FilterChipRow
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.RoundActionButton
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.Formatters

@Composable
fun RecentScreen(
    viewModel: RecentViewModel,
    onOpenSearch: () -> Unit,
    onOpenFileDetails: (FileNode) -> Unit,
    onOpenFileMoreOptions: (FileNode) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSafeFolder: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenMe: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    var showMoreMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val chips = listOf("All", "Images", "Videos", "Documents", "Audio", "Downloads")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.recent_files),
                style = textStyles.largeTitle,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            RoundActionButton(
                icon = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_search),
                onClick = onOpenSearch,
                testTag = "recent_search_button"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box {
                RoundActionButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.cd_more),
                    onClick = { showMoreMenu = true },
                    testTag = "recent_more_button"
                )
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    containerColor = colors.surface
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (state.sortDescending) "Sort: Oldest first" else "Sort: Newest first",
                                color = colors.textPrimary
                            )
                        },
                        onClick = {
                            showMoreMenu = false
                            viewModel.toggleSortOrder()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Clear recent list", color = colors.destructive) },
                        onClick = {
                            showMoreMenu = false
                            showClearConfirm = true
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FilterChipRow(
            chips = chips,
            selectedChip = state.selectedChip,
            onChipSelected = { viewModel.selectChip(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            if (state.isEmpty) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Schedule,
                        illustration = EmptyIllustrationType.RECENT,
                        title = stringResource(R.string.recent_empty_title),
                        body = stringResource(R.string.recent_empty_body)
                    )
                }
            } else {
                state.groups.forEach { (bucket, files) ->
                    item(key = bucket.name) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bucket.title,
                                    style = textStyles.sectionHeader,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.filterBucket(bucket) }
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.see_all),
                                        style = textStyles.link,
                                        color = colors.accent
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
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
                                    files.take(6).forEachIndexed { idx, file ->
                                        if (idx > 0) InsetRowDivider()
                                        val timeText = Formatters.formatRecentTimestamp(file.modifiedAt)
                                        val subtitle = "${Formatters.formatBytesBinary(file.size)} • $timeText"
                                        FileRowItem(
                                            file = file,
                                            subtitle = subtitle,
                                            showThumbnails = state.showThumbnails,
                                            onClick = { onOpenFileDetails(file) },
                                            onLongClick = { onOpenFileMoreOptions(file) },
                                            onMoreClick = { onOpenFileMoreOptions(file) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Access Card (Reference 1 left, Spec 5.6)
            item {
                val cardShape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(shape = cardShape),
                    shape = cardShape,
                    color = colors.surface
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.quick_access),
                            style = textStyles.sectionHeaderMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickAccessTile(
                                label = stringResource(R.string.favorites),
                                icon = Icons.Filled.Star,
                                onClick = onOpenFavorites,
                                modifier = Modifier.weight(1f)
                            )
                            QuickAccessTile(
                                label = stringResource(R.string.safe_folder),
                                icon = Icons.Outlined.Lock,
                                onClick = onOpenSafeFolder,
                                modifier = Modifier.weight(1f)
                            )
                            QuickAccessTile(
                                label = stringResource(R.string.categories_trash),
                                icon = Icons.Outlined.DeleteOutline,
                                onClick = onOpenTrash,
                                modifier = Modifier.weight(1f)
                            )
                            QuickAccessTile(
                                label = stringResource(R.string.manage),
                                icon = Icons.Outlined.GridView,
                                onClick = onOpenMe,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmActionDialog(
            title = "Clear recent list?",
            message = "This clears your recent files history without deleting any files.",
            confirmLabel = "Clear",
            isDestructive = true,
            onConfirm = {
                showClearConfirm = false
                viewModel.clearRecents()
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun QuickAccessTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography

    val tileShape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .height(60.dp)
            .specCardElevation(shape = tileShape, halfStrength = true)
            .clip(tileShape)
            .background(colors.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = colors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = textStyles.caption,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
