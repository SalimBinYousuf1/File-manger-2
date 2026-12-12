package com.example.ui.settings

import android.content.Context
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.fs.VolumeResolver
import com.example.data.index.IndexProgress
import com.example.data.index.IndexRepository
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserPreferences
import com.example.domain.model.ConflictResolution
import com.example.domain.model.SortOption
import com.example.domain.model.ViewMode
import com.example.ui.components.AppLauncherBadgeIcon
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.IosStyleToggle
import com.example.ui.components.RoundActionButton
import com.example.ui.components.SecondaryGreyButton
import com.example.ui.components.specCardElevation
import com.example.ui.theme.AccentOption
import com.example.ui.theme.FileManagerThemeTokens
import com.example.ui.theme.ThemeMode
import com.example.util.AndroidFileIntents
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

private val LAUNCH_LANGUAGES = listOf(
    "English", "Español", "Français", "Deutsch", "Português (Brasil)",
    "日本語", "한국어", "简体中文", "हिन्दी", "العربية",
    "Bahasa Indonesia", "Русский", "Türkçe", "Tiếng Việt"
)

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    volumeResolver: VolumeResolver,
    indexRepository: IndexRepository,
    onBack: () -> Unit,
    onOpenSafeFolder: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())
    val indexProg by indexRepository.indexProgress.collectAsStateWithLifecycle(initialValue = IndexProgress())
    val allAccess = volumeResolver.hasAllFilesAccess()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showAccentDialog by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showConflictMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    var thumbCacheSize by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        thumbCacheSize = withContext(Dispatchers.IO) { computeCoilCacheBytes(context) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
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
                    RoundActionButton(
                        icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        testTag = "settings_back"
                    )
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = textStyles.screenTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // App Header Card (Spec 5.19: 96dp tall, 64dp app icon radius 16)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .specCardElevation(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppLauncherBadgeIcon(sizeDp = 64.dp, cornerRadiusDp = 16.dp)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(stringResource(R.string.app_name), style = textStyles.sectionHeaderMedium, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Version ${BuildConfig.VERSION_NAME}", style = textStyles.rowMetaBody, color = colors.textSecondary)
                        }
                    }
                }
            }

            // Appearance
            item {
                SettingsSectionHeader("Appearance")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface
                ) {
                    Column {
                        SettingsValueRow("Theme", prefs.themeMode.label) { showThemeDialog = true }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsValueRow("Accent colour", prefs.accentOption.label) { showAccentDialog = true }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsValueRow(
                            "Default view",
                            if (prefs.defaultViewMode == ViewMode.LIST) "List" else "Grid"
                        ) {
                            scope.launch {
                                preferences.setDefaultViewMode(
                                    if (prefs.defaultViewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
                                )
                            }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Thumbnails", prefs.showThumbnails) {
                            scope.launch { preferences.setShowThumbnails(it) }
                        }
                    }
                }
            }

            // Browsing
            item {
                SettingsSectionHeader("Browsing")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface
                ) {
                    Column {
                        SettingsSwitchRow("Show hidden files", prefs.showHiddenFiles) {
                            scope.launch { preferences.setShowHiddenFiles(it) }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Show file extensions", prefs.showFileExtensions) {
                            scope.launch { preferences.setShowFileExtensions(it) }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Folders first", prefs.foldersFirst) {
                            scope.launch { preferences.setFoldersFirst(it) }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        Box {
                            SettingsValueRow("Default sort", prefs.defaultSortOption.label) { showSortMenu = true }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, containerColor = colors.surface) {
                                SortOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.label, color = colors.textPrimary) },
                                        onClick = {
                                            showSortMenu = false
                                            scope.launch { preferences.setDefaultSort(opt, prefs.defaultSortAscending) }
                                        }
                                    )
                                }
                            }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Open result in folder", prefs.openResultInFolder) {
                            scope.launch { preferences.setOpenResultInFolder(it) }
                        }
                    }
                }
            }

            // Safety
            item {
                SettingsSectionHeader("Safety")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface
                ) {
                    Column {
                        SettingsSwitchRow("Confirm before delete", prefs.confirmBeforeDelete) {
                            scope.launch { preferences.setConfirmBeforeDelete(it) }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        val retLabel = if (prefs.trashRetentionDays <= 0) "Never" else "${prefs.trashRetentionDays} days"
                        SettingsValueRow("Trash retention", retLabel) { showRetentionDialog = true }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Notify before trash items are removed", prefs.notifyBeforeTrashRemoval) {
                            scope.launch { preferences.setNotifyBeforeTrashRemoval(it) }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        val lockLabel = if (prefs.safeFolderAutoLockMinutes == 0) "Immediately" else "${prefs.safeFolderAutoLockMinutes} min"
                        SettingsValueRow("Safe Folder auto-lock", lockLabel) { showAutoLockDialog = true }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsValueRow(stringResource(R.string.safe_folder), "") { onOpenSafeFolder() }
                    }
                }
            }

            // Operations
            item {
                SettingsSectionHeader("Operations")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface
                ) {
                    Column {
                        Box {
                            SettingsValueRow("Conflict default", prefs.conflictDefault.label) { showConflictMenu = true }
                            DropdownMenu(expanded = showConflictMenu, onDismissRequest = { showConflictMenu = false }, containerColor = colors.surface) {
                                listOf(ConflictResolution.ASK, ConflictResolution.KEEP_BOTH, ConflictResolution.SKIP).forEach { res ->
                                    DropdownMenuItem(
                                        text = { Text(res.label, color = colors.textPrimary) },
                                        onClick = {
                                            showConflictMenu = false
                                            scope.launch { preferences.setConflictDefault(res) }
                                        }
                                    )
                                }
                            }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Verify copies with checksum", prefs.verifyCopiesWithChecksum) {
                            scope.launch { preferences.setVerifyCopiesWithChecksum(it) }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Keep operation notifications", prefs.keepOperationNotifications) {
                            scope.launch { preferences.setKeepOperationNotifications(it) }
                        }
                    }
                }
            }

            // Storage & Index
            item {
                SettingsSectionHeader("Storage")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface
                ) {
                    Column {
                        SettingsValueRow("All Files Access", if (allAccess) "On" else "Off") {
                            AndroidFileIntents.openAllFilesAccessSettings(context)
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsValueRow(
                            "Rebuild search index",
                            if (indexProg.isIndexing) "${indexProg.indexedCount}…" else ""
                        ) {
                            scope.launch {
                                indexRepository.rebuildIndex(prefs.contentIndexEnabled)
                                snackbarHostState.showSnackbar("Search index updated")
                            }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Index text file contents", prefs.contentIndexEnabled) {
                            scope.launch { preferences.setContentIndexEnabled(it) }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsValueRow("Clear thumbnail cache", Formatters.formatBytesBinary(thumbCacheSize)) {
                            scope.launch {
                                context.imageLoader.memoryCache?.clear()
                                withContext(Dispatchers.IO) {
                                    @OptIn(ExperimentalCoilApi::class)
                                    context.imageLoader.diskCache?.clear()
                                    File(context.cacheDir, "image_cache").deleteRecursively()
                                }
                                thumbCacheSize = 0L
                                snackbarHostState.showSnackbar("Thumbnail cache cleared")
                            }
                        }
                    }
                }
            }

            // General
            item {
                SettingsSectionHeader("General")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface
                ) {
                    Column {
                        SettingsValueRow("Language", prefs.appLanguage) { showLanguageDialog = true }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsSwitchRow("Check for updates", prefs.checkForUpdates) {
                            scope.launch { preferences.setCheckForUpdates(it) }
                        }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsValueRow("Notifications", "") {
                            AndroidFileIntents.openNotificationChannelSettings(context)
                        }
                    }
                }
            }

            // About
            item {
                SettingsSectionHeader("About")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specCardElevation(RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface
                ) {
                    Column {
                        SettingsValueRow(stringResource(R.string.about_title), "") { onOpenAbout() }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsValueRow(stringResource(R.string.open_source_licenses), "") { onOpenLicenses() }
                        InsetRowDivider(startInset = 16.dp)
                        SettingsValueRow("Help", "") {
                            AndroidFileIntents.openUrl(context, context.getString(R.string.about_help_url))
                        }
                    }
                }
            }

            // Reset Settings
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SecondaryGreyButton(
                    text = stringResource(R.string.reset_settings),
                    leadingIcon = Icons.Outlined.RestartAlt,
                    onClick = { showResetConfirm = true },
                    testTag = "settings_reset_button"
                )
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
    }

    if (showThemeDialog) {
        OptionChoiceDialog(
            title = "Theme",
            options = ThemeMode.entries.map { it.label to (it == prefs.themeMode) },
            onSelect = { idx ->
                showThemeDialog = false
                scope.launch { preferences.setThemeMode(ThemeMode.entries[idx]) }
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showAccentDialog) {
        OptionChoiceDialog(
            title = "Accent colour",
            options = AccentOption.entries.map { it.label to (it == prefs.accentOption) },
            onSelect = { idx ->
                showAccentDialog = false
                scope.launch { preferences.setAccentOption(AccentOption.entries[idx]) }
            },
            onDismiss = { showAccentDialog = false }
        )
    }

    if (showRetentionDialog) {
        val opts = listOf(7 to "7 days", 14 to "14 days", 30 to "30 days", -1 to "Never")
        OptionChoiceDialog(
            title = "Trash retention",
            options = opts.map { it.second to (it.first == prefs.trashRetentionDays) },
            onSelect = { idx ->
                showRetentionDialog = false
                scope.launch { preferences.setTrashRetentionDays(opts[idx].first) }
            },
            onDismiss = { showRetentionDialog = false }
        )
    }

    if (showAutoLockDialog) {
        val opts = listOf(0 to "Immediately", 1 to "1 minute", 2 to "2 minutes", 5 to "5 minutes", 10 to "10 minutes")
        OptionChoiceDialog(
            title = "Safe Folder auto-lock",
            options = opts.map { it.second to (it.first == prefs.safeFolderAutoLockMinutes) },
            onSelect = { idx ->
                showAutoLockDialog = false
                scope.launch { preferences.setSafeFolderAutoLockMinutes(opts[idx].first) }
            },
            onDismiss = { showAutoLockDialog = false }
        )
    }

    if (showLanguageDialog) {
        OptionChoiceDialog(
            title = "Language",
            options = LAUNCH_LANGUAGES.map { it to (it == prefs.appLanguage) },
            onSelect = { idx ->
                showLanguageDialog = false
                val selectedLang = LAUNCH_LANGUAGES[idx]
                scope.launch {
                    preferences.setAppLanguage(selectedLang)
                    snackbarHostState.showSnackbar("Language set to $selectedLang")
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "Reset Settings?",
            message = "Restore all settings to defaults? Your files are not affected.",
            confirmLabel = "Reset",
            isDestructive = true,
            onConfirm = {
                showResetConfirm = false
                scope.launch {
                    preferences.resetAllSettings()
                    snackbarHostState.showSnackbar("Settings restored to defaults")
                }
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current
    val year = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val devName = stringResource(R.string.about_developer)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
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
                    text = stringResource(R.string.about_title),
                    style = textStyles.screenTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppLauncherBadgeIcon(sizeDp = 96.dp, cornerRadiusDp = 22.dp)
                Spacer(modifier = Modifier.height(18.dp))
                Text(stringResource(R.string.app_name), style = textStyles.heroTitle, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${stringResource(R.string.splash_footer_line1)}\n${stringResource(R.string.splash_footer_line2)}",
                    style = textStyles.rowMetaBody,
                    color = colors.textSecondaryAccessible,
                    textAlign = TextAlign.Center
                )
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
                    SettingsValueRow("Version", BuildConfig.VERSION_NAME, showChevron = false, rowHeight = 52) {}
                    InsetRowDivider(startInset = 16.dp, endInset = 16.dp)
                    SettingsValueRow("Build number", "${BuildConfig.VERSION_CODE}", showChevron = false, rowHeight = 52) {}
                    InsetRowDivider(startInset = 16.dp, endInset = 16.dp)
                    SettingsValueRow("Developer", devName, showChevron = false, rowHeight = 52) {}
                    InsetRowDivider(startInset = 16.dp, endInset = 16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "© $year $devName. All rights reserved.",
                            style = textStyles.rowCaption,
                            color = colors.textSecondaryAccessible
                        )
                    }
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
                    SettingsValueRow("Privacy Policy", "", rowHeight = 52) {
                        AndroidFileIntents.openUrl(context, context.getString(R.string.about_privacy_url))
                    }
                    InsetRowDivider(startInset = 16.dp, endInset = 16.dp)
                    SettingsValueRow("Terms of Use", "", rowHeight = 52) {
                        AndroidFileIntents.openUrl(context, context.getString(R.string.about_terms_url))
                    }
                    InsetRowDivider(startInset = 16.dp, endInset = 16.dp)
                    SettingsValueRow(stringResource(R.string.open_source_licenses), "", rowHeight = 52) { onOpenLicenses() }
                    InsetRowDivider(startInset = 16.dp, endInset = 16.dp)
                    SettingsValueRow("Help & Feedback", "", rowHeight = 52) {
                        AndroidFileIntents.composeEmail(
                            context,
                            context.getString(R.string.about_support_email),
                            "File Manager Feedback (v${BuildConfig.VERSION_NAME})"
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Your files stay on this device. Storage screen uses decimal units (1 KB = 1,000 B); file rows use binary units (1 KB = 1,024 B).",
                style = textStyles.rowCaption,
                color = colors.textSecondaryAccessible,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun OpenSourceLicensesScreen(onBack: () -> Unit) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val licenses = listOf(
        "AndroidX / Jetpack Compose / Room / WorkManager / Biometric" to "Apache License 2.0",
        "Kotlin Standard Library & Coroutines" to "Apache License 2.0",
        "Coil Image Loading" to "Apache License 2.0",
        "Apache Commons Compress" to "Apache License 2.0",
        "Zip4j" to "Apache License 2.0",
        "Inter Font Family" to "SIL Open Font License 1.1",
        "JetBrains Mono Font Family" to "SIL Open Font License 1.1"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    text = stringResource(R.string.open_source_licenses),
                    style = textStyles.screenTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(48.dp))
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
                    licenses.forEachIndexed { idx, (lib, lic) ->
                        if (idx > 0) InsetRowDivider(startInset = 16.dp, endInset = 16.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(lib, style = textStyles.rowTitleStrong, color = colors.textPrimary)
                            Text(lic, style = textStyles.rowCaption, color = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = FileManagerThemeTokens.typography.sectionCaption,
        color = FileManagerThemeTokens.colors.textSecondaryAccessible,
        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)
    )
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    showChevron: Boolean = true,
    rowHeight: Int = 56,
    onClick: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowHeight.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = textStyles.rowTitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) {
            Text(value, style = textStyles.rowMetaBody, color = colors.textSecondary)
            if (showChevron) Spacer(modifier = Modifier.width(6.dp))
        }
        if (showChevron) {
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
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = textStyles.rowTitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
        IosStyleToggle(checked = checked, onCheckedChange = onCheckedChange, contentDescription = title)
    }
}

@Composable
private fun OptionChoiceDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(title, color = colors.textPrimary) },
        text = {
            LazyColumn {
                items(options.size) { idx ->
                    val (label, selected) = options[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(idx) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = { onSelect(idx) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, color = colors.textPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = colors.accent) }
        }
    )
}

@OptIn(ExperimentalCoilApi::class)
private fun computeCoilCacheBytes(context: Context): Long {
    val dirs = buildSet {
        context.imageLoader.diskCache?.directory?.toFile()?.let { add(it.canonicalFile) }
        add(File(context.cacheDir, "image_cache").canonicalFile)
    }
    return dirs.sumOf { dir ->
        if (!dir.exists()) 0L
        else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
