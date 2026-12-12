package com.example.ui.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SdCard
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.FileCategory
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.LimitedAccessBanner
import com.example.ui.components.RoundActionButton
import com.example.ui.components.SearchPillField
import com.example.ui.components.StorageDonut
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.AndroidFileIntents
import com.example.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSearch: () -> Unit,
    onOpenStorageDetails: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenFolder: (volumeId: String, path: String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showOverflowMenu by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = textStyles.largeTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    RoundActionButton(
                        icon = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        onClick = onOpenSearch,
                        testTag = "home_search_button"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box {
                        RoundActionButton(
                            icon = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.cd_more),
                            onClick = { showOverflowMenu = true },
                            testTag = "home_more_button"
                        )
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = colors.surface
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_title), color = colors.textPrimary) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenSettings()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.about_title), color = colors.textPrimary) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenAbout()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Help", color = colors.textPrimary) },
                                onClick = {
                                    showOverflowMenu = false
                                    AndroidFileIntents.openUrl(context, context.getString(R.string.about_help_url))
                                }
                            )
                        }
                    }
                }
            }

            // Search Pill Field
            item {
                SearchPillField(
                    placeholder = stringResource(R.string.search_files_placeholder),
                    onClick = onOpenSearch,
                    heightDp = 44.dp,
                    testTag = "home_search_pill"
                )
            }

            // Limited Access Banner
            if (!state.hasAllFilesAccess && !state.bannerDismissed) {
                item {
                    LimitedAccessBanner(
                        onTurnOnClick = { AndroidFileIntents.openAllFilesAccessSettings(context) },
                        onDismiss = { viewModel.dismissLimitedAccessBanner() }
                    )
                }
            }

            // Storage Card (Reference 2 left)
            item {
                val vol = state.internalVolume
                val usedText = vol?.let { Formatters.formatBytesDecimal(it.usedBytes) } ?: "0 GB"
                val totalText = vol?.let { Formatters.formatBytesDecimal(it.totalBytes) } ?: "128 GB"
                val pct = vol?.usedPercent ?: 0
                val fraction = vol?.usedFraction ?: 0f

                val storageCardShape = RoundedCornerShape(24.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 104.dp)
                        .specCardElevation(shape = storageCardShape)
                        .testTag("home_storage_card")
                        .clickable { onOpenStorageDetails("internal") },
                    shape = storageCardShape,
                    color = colors.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StorageDonut(
                            fraction = fraction,
                            sizeDp = 88.dp,
                            strokeWidth = 10.dp
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = colors.textPrimary,
                                            fontSize = textStyles.storage.fontSize,
                                            fontWeight = textStyles.storage.fontWeight
                                        )
                                    ) {
                                        append(usedText)
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = colors.textSecondary,
                                            fontSize = textStyles.storageUnit.fontSize,
                                            fontWeight = textStyles.storageUnit.fontWeight
                                        )
                                    ) {
                                        append(" / $totalText")
                                    }
                                },
                                style = textStyles.storage,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$pct% ${stringResource(R.string.used_suffix)}",
                                style = textStyles.rowCaption,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = colors.accent,
                                trackColor = colors.searchFieldFill
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 4x2 Category Grid (Reference 2 left)
            item {
                val tiles = listOf(
                    CategoryTileItem(
                        id = "images",
                        label = stringResource(R.string.categories_images),
                        icon = Icons.Outlined.Image,
                        tint = colors.typeImage,
                        count = state.categoryCounts[FileCategory.IMAGES] ?: 0,
                        onClick = { onOpenCategory(FileCategory.IMAGES) }
                    ),
                    CategoryTileItem(
                        id = "videos",
                        label = stringResource(R.string.categories_videos),
                        icon = Icons.Outlined.PlayCircleOutline,
                        tint = colors.typeVideo,
                        count = state.categoryCounts[FileCategory.VIDEOS] ?: 0,
                        onClick = { onOpenCategory(FileCategory.VIDEOS) }
                    ),
                    CategoryTileItem(
                        id = "documents",
                        label = stringResource(R.string.categories_documents),
                        icon = Icons.Outlined.Description,
                        tint = colors.typeDocument,
                        count = state.categoryCounts[FileCategory.DOCUMENTS] ?: 0,
                        onClick = { onOpenCategory(FileCategory.DOCUMENTS) }
                    ),
                    CategoryTileItem(
                        id = "audio",
                        label = stringResource(R.string.categories_audio),
                        icon = Icons.Outlined.MusicNote,
                        tint = colors.typeApps,
                        count = state.categoryCounts[FileCategory.AUDIO] ?: 0,
                        onClick = { onOpenCategory(FileCategory.AUDIO) }
                    ),
                    CategoryTileItem(
                        id = "downloads",
                        label = stringResource(R.string.categories_downloads),
                        icon = Icons.Outlined.Download,
                        tint = colors.typeDocument,
                        count = state.categoryCounts[FileCategory.DOWNLOADS] ?: 0,
                        onClick = { onOpenCategory(FileCategory.DOWNLOADS) }
                    ),
                    CategoryTileItem(
                        id = "apps",
                        label = stringResource(R.string.categories_apps),
                        icon = Icons.Outlined.ViewInAr,
                        tint = colors.typeApps,
                        count = state.categoryCounts[FileCategory.APPS] ?: 0,
                        onClick = { onOpenCategory(FileCategory.APPS) }
                    ),
                    CategoryTileItem(
                        id = "favorites",
                        label = stringResource(R.string.categories_favorites),
                        icon = Icons.Filled.Star,
                        tint = colors.typeImage,
                        count = state.favouriteCount,
                        onClick = onOpenFavorites
                    ),
                    CategoryTileItem(
                        id = "trash",
                        label = stringResource(R.string.categories_trash),
                        icon = Icons.Outlined.DeleteOutline,
                        tint = colors.typeBlack,
                        count = state.trashCount,
                        onClick = onOpenTrash
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (rowIdx in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (colIdx in 0..3) {
                                val tile = tiles[rowIdx * 4 + colIdx]
                                HomeCategoryTile(
                                    item = tile,
                                    onLongClick = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("${tile.label}: ${tile.count} items")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Collections Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.collections),
                        style = textStyles.sectionHeader,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenRecent)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CollectionCardItem(
                        title = stringResource(R.string.recent_files),
                        subtitle = pluralStringResource(R.plurals.item_count, state.recentCount, state.recentCount),
                        icon = Icons.Outlined.Schedule,
                        badgeColor = colors.typeVideoBlue,
                        onClick = onOpenRecent,
                        testTag = "collection_recent",
                        modifier = Modifier.weight(1f)
                    )
                    CollectionCardItem(
                        title = stringResource(R.string.favorites),
                        subtitle = pluralStringResource(R.plurals.item_count, state.favouriteCount, state.favouriteCount),
                        icon = Icons.Filled.Star,
                        badgeColor = colors.typeVideo,
                        onClick = onOpenFavorites,
                        testTag = "collection_favorites",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Storage Locations Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.storage_locations),
                    style = textStyles.sectionHeader,
                    color = colors.textPrimary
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
                        state.allVolumes.forEachIndexed { idx, vol ->
                            if (idx > 0) InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                            val icon = when {
                                vol.isCloudOrSaf -> Icons.Outlined.Cloud
                                vol.isRemovable -> Icons.Outlined.SdCard
                                else -> Icons.Outlined.Smartphone
                            }
                            val spaceSubtitle = if (vol.totalBytes > 0L) {
                                "${Formatters.formatBytesDecimal(vol.usedBytes)} / ${Formatters.formatBytesDecimal(vol.totalBytes)}"
                            } else {
                                "Connected location"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 62.dp)
                                    .testTag("storage_location_${vol.id}")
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
                                    Text(
                                        text = vol.name,
                                        style = textStyles.rowTitleStrong,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = spaceSubtitle,
                                        style = textStyles.rowCaption,
                                        color = colors.textSecondary
                                    )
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
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        )
    }
}

private data class CategoryTileItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val count: Int,
    val onClick: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeCategoryTile(
    item: CategoryTileItem,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val tileShape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier
            .height(84.dp)
            .specCardElevation(shape = tileShape)
            .testTag("category_tile_${item.id}")
            .clip(tileShape)
            .combinedClickable(
                onClick = item.onClick,
                onLongClick = onLongClick
            ),
        shape = tileShape,
        color = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = item.tint,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.label,
                style = textStyles.cardTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CollectionCardItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val cardShape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier
            .height(80.dp)
            .specCardElevation(shape = cardShape)
            .testTag(testTag)
            .clip(cardShape)
            .clickable(onClick = onClick),
        shape = cardShape,
        color = colors.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = textStyles.cardTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = textStyles.rowCaption,
                    color = colors.textSecondary,
                    maxLines = 1
                )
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
