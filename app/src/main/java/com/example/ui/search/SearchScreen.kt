package com.example.ui.search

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircleFilled
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.fs.VolumeResolver
import com.example.data.index.IndexProgress
import com.example.data.index.IndexRepository
import com.example.data.local.SearchHistoryEntity
import com.example.data.prefs.AppPreferences
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.domain.model.SearchFilters
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyIllustrationType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileRowItem
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.PrimaryOrangeButton
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class SizePreset(val label: String, val minBytes: Long?, val maxBytes: Long?) {
    ANY("Any Size", null, null),
    UNDER_1MB("Under 1 MB", null, 1024L * 1024L),
    ONE_TO_TEN("1–10 MB", 1024L * 1024L, 10L * 1024L * 1024L),
    TEN_TO_HUNDRED("10–100 MB", 10L * 1024L * 1024L, 100L * 1024L * 1024L),
    OVER_100MB("Over 100 MB", 100L * 1024L * 1024L, null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    initialCategory: FileCategory?,
    indexRepository: IndexRepository,
    volumeResolver: VolumeResolver,
    preferences: AppPreferences,
    onCancel: () -> Unit,
    onOpenFileDetails: (FileNode) -> Unit,
    onOpenFolder: (volumeId: String, folderPath: String) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(SearchFilters(category = initialCategory)) }
    var sizePreset by remember { mutableStateOf(SizePreset.ANY) }
    var results by remember { mutableStateOf<List<FileNode>>(emptyList()) }
    var hasSearched by remember { mutableStateOf(initialCategory != null) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    var showTypeMenu by remember { mutableStateOf(false) }
    var showSizeMenu by remember { mutableStateOf(false) }
    var showDateDropdown by remember { mutableStateOf(false) }
    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }

    val history by indexRepository.searchHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    val indexProg by indexRepository.indexProgress.collectAsStateWithLifecycle(initialValue = IndexProgress())
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = com.example.data.prefs.UserPreferences())

    LaunchedEffect(Unit) {
        if (initialCategory == null) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    // Live debounced search (150ms)
    LaunchedEffect(query, filters, userPrefs.showHiddenFiles) {
        if (query.isBlank() && !filters.hasAnyFilter) {
            hasSearched = false
            results = emptyList()
            return@LaunchedEffect
        }
        delay(150)
        hasSearched = true
        results = indexRepository.search(query, filters, userPrefs.showHiddenFiles)
    }

    fun executeExplicitSearch() {
        scope.launch {
            if (query.isNotBlank()) indexRepository.recordSearchQuery(query)
            hasSearched = true
            results = indexRepository.search(query, filters, userPrefs.showHiddenFiles)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Top Search Bar (Reference 1 right, Spec 5.7)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val searchPillShape = RoundedCornerShape(28.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .specCardElevation(shape = searchPillShape, halfStrength = true)
                    .clip(searchPillShape)
                    .background(colors.searchFieldFill)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_in_files),
                            style = textStyles.rowTitle,
                            color = colors.textSecondary
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = textStyles.rowTitle.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("search_input")
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.textTertiary)
                            .clickable { query = "" },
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
            Spacer(modifier = Modifier.width(12.dp))
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("search_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                    style = textStyles.rowTitle,
                    color = colors.accent
                )
            }
        }

        if (indexProg.isIndexing) {
            val idxShape = RoundedCornerShape(14.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp)
                    .specCardElevation(shape = idxShape, halfStrength = true),
                shape = idxShape,
                color = colors.surface
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Indexing ${"%,d".format(indexProg.indexedCount)} files…",
                        style = textStyles.rowCaption,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accent,
                        trackColor = colors.searchFieldFill
                    )
                }
            }
        }

        if (hasSearched) {
            // Search Results View
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pluralStringResource(R.plurals.result_count, results.size, results.size),
                    style = textStyles.rowCaption,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (filters.hasAnyFilter) {
                    TextButton(onClick = {
                        filters = SearchFilters()
                        sizePreset = SizePreset.ANY
                    }) {
                        Text(stringResource(R.string.clear_filters), color = colors.accent, style = textStyles.rowCaption)
                    }
                }
            }

            if (results.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Search,
                    illustration = EmptyIllustrationType.SEARCH,
                    title = stringResource(R.string.no_matches),
                    body = stringResource(R.string.no_matches_body),
                    actionLabel = if (filters.hasAnyFilter) stringResource(R.string.clear_filters) else null,
                    onAction = {
                        filters = SearchFilters()
                        sizePreset = SizePreset.ANY
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    item {
                        val cardShape = RoundedCornerShape(20.dp)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .specCardElevation(shape = cardShape),
                            shape = cardShape,
                            color = colors.surface
                        ) {
                            Column {
                                results.forEachIndexed { idx, file ->
                                    if (idx > 0) InsetRowDivider()
                                    val folderLabel = file.parentPath
                                        .replace(volumeResolver.getInternalRootPath(), "Internal Storage")
                                        .ifEmpty { "Internal Storage" }
                                    FileRowItem(
                                        file = file,
                                        subtitle = "${Formatters.formatBytesBinary(file.size)} • $folderLabel",
                                        showThumbnails = userPrefs.showThumbnails,
                                        highlightQuery = query.trim(),
                                        showChevron = true,
                                        onClick = {
                                            scope.launch {
                                                if (query.isNotBlank()) indexRepository.recordSearchQuery(query)
                                                indexRepository.recordRecentOpen(file)
                                            }
                                            if (userPrefs.openResultInFolder || file.isDirectory) {
                                                onOpenFolder(file.volumeId, if (file.isDirectory) file.path else file.parentPath)
                                            } else {
                                                onOpenFileDetails(file)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Search Landing (Reference 1 right, Spec 5.7)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Search by Type
                item {
                    Text(
                        text = stringResource(R.string.search_by_type),
                        style = textStyles.sectionHeader,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SearchTypeTile(
                            label = stringResource(R.string.categories_images),
                            icon = Icons.Outlined.Image,
                            tint = colors.typeImageGreen,
                            onClick = {
                                filters = filters.copy(category = FileCategory.IMAGES)
                                executeExplicitSearch()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SearchTypeTile(
                            label = stringResource(R.string.categories_videos),
                            icon = Icons.Outlined.PlayCircleFilled,
                            tint = colors.typeVideoBlue,
                            onClick = {
                                filters = filters.copy(category = FileCategory.VIDEOS)
                                executeExplicitSearch()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SearchTypeTile(
                            label = stringResource(R.string.categories_documents),
                            icon = Icons.Outlined.Description,
                            tint = colors.typePdf,
                            onClick = {
                                filters = filters.copy(category = FileCategory.DOCUMENTS)
                                executeExplicitSearch()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SearchTypeTile(
                            label = stringResource(R.string.categories_audio),
                            icon = Icons.Outlined.MusicNote,
                            tint = colors.typeAudio,
                            onClick = {
                                filters = filters.copy(category = FileCategory.AUDIO)
                                executeExplicitSearch()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Search History
                if (history.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.search_history),
                                style = textStyles.sectionHeader,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showClearHistoryConfirm = true }) {
                                Text(
                                    text = stringResource(R.string.clear),
                                    style = textStyles.link,
                                    color = colors.accent
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val histShape = RoundedCornerShape(20.dp)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .specCardElevation(shape = histShape),
                            shape = histShape,
                            color = colors.surface
                        ) {
                            Column {
                                history.take(6).forEachIndexed { idx, item ->
                                    if (idx > 0) InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .clickable {
                                                query = item.query
                                                executeExplicitSearch()
                                            }
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Text(
                                            text = item.query,
                                            style = textStyles.rowTitle,
                                            color = colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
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

                // Advanced Search (Reference 1 right)
                item {
                    Text(
                        text = stringResource(R.string.advanced_search),
                        style = textStyles.sectionHeaderBold,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box {
                            AdvancedDropdownChip(
                                label = stringResource(R.string.date_label),
                                active = filters.dateFromMillis != null || filters.dateToMillis != null,
                                onClick = { showDateDropdown = true }
                            )
                            DropdownMenu(
                                expanded = showDateDropdown,
                                onDismissRequest = { showDateDropdown = false },
                                containerColor = colors.surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Any time", color = colors.textPrimary) },
                                    onClick = {
                                        showDateDropdown = false
                                        filters = filters.copy(dateFromMillis = null, dateToMillis = null)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Last 7 days", color = colors.textPrimary) },
                                    onClick = {
                                        showDateDropdown = false
                                        val now = System.currentTimeMillis()
                                        filters = filters.copy(dateFromMillis = now - 7L * 86_400_000L, dateToMillis = now)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Last 30 days", color = colors.textPrimary) },
                                    onClick = {
                                        showDateDropdown = false
                                        val now = System.currentTimeMillis()
                                        filters = filters.copy(dateFromMillis = now - 30L * 86_400_000L, dateToMillis = now)
                                    }
                                )
                            }
                        }
                        Box {
                            AdvancedDropdownChip(
                                label = stringResource(R.string.size_label),
                                active = sizePreset != SizePreset.ANY,
                                onClick = { showSizeMenu = true }
                            )
                            DropdownMenu(
                                expanded = showSizeMenu,
                                onDismissRequest = { showSizeMenu = false },
                                containerColor = colors.surface
                            ) {
                                SizePreset.entries.forEach { preset ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                preset.label,
                                                color = if (preset == sizePreset) colors.accent else colors.textPrimary
                                            )
                                        },
                                        onClick = {
                                            showSizeMenu = false
                                            sizePreset = preset
                                            filters = filters.copy(minSizeBytes = preset.minBytes, maxSizeBytes = preset.maxBytes)
                                        }
                                    )
                                }
                            }
                        }
                        Box {
                            AdvancedDropdownChip(
                                label = filters.category?.label ?: stringResource(R.string.type_label),
                                active = filters.category != null,
                                onClick = { showTypeMenu = true }
                            )
                            DropdownMenu(
                                expanded = showTypeMenu,
                                onDismissRequest = { showTypeMenu = false },
                                containerColor = colors.surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All types", color = colors.textPrimary) },
                                    onClick = {
                                        showTypeMenu = false
                                        filters = filters.copy(category = null)
                                    }
                                )
                                listOf(
                                    FileCategory.IMAGES,
                                    FileCategory.VIDEOS,
                                    FileCategory.DOCUMENTS,
                                    FileCategory.AUDIO,
                                    FileCategory.ARCHIVES,
                                    FileCategory.APPS
                                ).forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.label, color = colors.textPrimary) },
                                        onClick = {
                                            showTypeMenu = false
                                            filters = filters.copy(category = cat)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val advShape = RoundedCornerShape(20.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .specCardElevation(shape = advShape),
                        shape = advShape,
                        color = colors.surface
                    ) {
                        Column {
                            AdvancedRow(
                                icon = Icons.Outlined.CalendarToday,
                                label = stringResource(R.string.from_label),
                                value = filters.dateFromMillis?.let { Formatters.formatDateOnly(it) } ?: stringResource(R.string.select_date),
                                onClick = { showFromDatePicker = true }
                            )
                            InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                            AdvancedRow(
                                icon = Icons.Outlined.CalendarToday,
                                label = stringResource(R.string.to_label),
                                value = filters.dateToMillis?.let { Formatters.formatDateOnly(it) } ?: stringResource(R.string.select_date),
                                onClick = { showToDatePicker = true }
                            )
                            InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                            AdvancedRow(
                                icon = Icons.Outlined.Layers,
                                label = stringResource(R.string.size_label),
                                value = sizePreset.label,
                                onClick = { showSizeMenu = true }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    PrimaryOrangeButton(
                        text = stringResource(R.string.search_button),
                        leadingIcon = Icons.Outlined.Search,
                        onClick = { executeExplicitSearch() },
                        testTag = "search_submit_button"
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showClearHistoryConfirm) {
        ConfirmActionDialog(
            title = "Clear search history?",
            message = "Remove all recent search queries?",
            confirmLabel = "Clear",
            isDestructive = true,
            onConfirm = {
                showClearHistoryConfirm = false
                scope.launch { indexRepository.clearSearchHistory() }
            },
            onDismiss = { showClearHistoryConfirm = false }
        )
    }

    if (showFromDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = filters.dateFromMillis)
        DatePickerDialog(
            onDismissRequest = { showFromDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    showFromDatePicker = false
                    filters = filters.copy(dateFromMillis = pickerState.selectedDateMillis)
                }) { Text("OK", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showFromDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showToDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = filters.dateToMillis)
        DatePickerDialog(
            onDismissRequest = { showToDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    showToDatePicker = false
                    val selected = pickerState.selectedDateMillis
                    filters = filters.copy(dateToMillis = selected?.let { it + 86_399_999L })
                }) { Text("OK", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showToDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun SearchTypeTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .height(96.dp)
            .specCardElevation(shape = shape)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = colors.surface
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(label, style = textStyles.cardTitle, color = colors.textPrimary)
        }
    }
}

@Composable
private fun AdvancedDropdownChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier
            .height(40.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (active) colors.accent else colors.searchFieldFill
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = textStyles.chipLabel,
                color = if (active) Color.White else colors.textPrimary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = if (active) Color.White else colors.textPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AdvancedRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = textStyles.rowTitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Text(value, style = textStyles.rowCaption, color = colors.textSecondary)
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(16.dp)
        )
    }
}
