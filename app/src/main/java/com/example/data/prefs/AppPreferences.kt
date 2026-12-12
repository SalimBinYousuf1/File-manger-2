package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ConflictResolution
import com.example.domain.model.SortOption
import com.example.domain.model.ViewMode
import com.example.ui.theme.AccentOption
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "file_manager_prefs")

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentOption: AccentOption = AccentOption.ORANGE,
    val defaultViewMode: ViewMode = ViewMode.LIST,
    val showThumbnails: Boolean = true,
    val showHiddenFiles: Boolean = false,
    val showFileExtensions: Boolean = true,
    val foldersFirst: Boolean = true,
    val defaultSortOption: SortOption = SortOption.NAME,
    val defaultSortAscending: Boolean = true,
    val openResultInFolder: Boolean = false,
    val confirmBeforeDelete: Boolean = true,
    val trashRetentionDays: Int = 30,
    val notifyBeforeTrashRemoval: Boolean = false,
    val safeFolderAutoLockMinutes: Int = 2,
    val safeFolderSetupDone: Boolean = false,
    val conflictDefault: ConflictResolution = ConflictResolution.ASK,
    val verifyCopiesWithChecksum: Boolean = true,
    val keepOperationNotifications: Boolean = true,
    val contentIndexEnabled: Boolean = false,
    val checkForUpdates: Boolean = false,
    val appLanguage: String = "English",
    val lastTab: String = "home",
    val lastVolumeId: String = "internal",
    val lastFolderPath: String = "",
    val safTreeUris: Set<String> = emptySet(),
    val lastIndexVersion: Int = 0,
    val recentsCleared: Boolean = false
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val DEFAULT_VIEW_MODE = stringPreferencesKey("default_view_mode")
        val SHOW_THUMBNAILS = booleanPreferencesKey("show_thumbnails")
        val SHOW_HIDDEN_FILES = booleanPreferencesKey("show_hidden_files")
        val SHOW_FILE_EXTENSIONS = booleanPreferencesKey("show_file_extensions")
        val FOLDERS_FIRST = booleanPreferencesKey("folders_first")
        val DEFAULT_SORT_OPTION = stringPreferencesKey("default_sort_option")
        val DEFAULT_SORT_ASC = booleanPreferencesKey("default_sort_asc")
        val OPEN_RESULT_IN_FOLDER = booleanPreferencesKey("open_result_in_folder")
        val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")
        val TRASH_RETENTION_DAYS = intPreferencesKey("trash_retention_days")
        val NOTIFY_BEFORE_TRASH_REMOVAL = booleanPreferencesKey("notify_before_trash_removal")
        val SAFE_FOLDER_AUTO_LOCK_MIN = intPreferencesKey("safe_folder_auto_lock_min")
        val SAFE_FOLDER_SETUP_DONE = booleanPreferencesKey("safe_folder_setup_done")
        val CONFLICT_DEFAULT = stringPreferencesKey("conflict_default")
        val VERIFY_COPIES_CHECKSUM = booleanPreferencesKey("verify_copies_checksum")
        val KEEP_OP_NOTIFICATIONS = booleanPreferencesKey("keep_op_notifications")
        val CONTENT_INDEX_ENABLED = booleanPreferencesKey("content_index_enabled")
        val CHECK_FOR_UPDATES = booleanPreferencesKey("check_for_updates")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LAST_TAB = stringPreferencesKey("last_tab")
        val LAST_VOLUME_ID = stringPreferencesKey("last_volume_id")
        val LAST_FOLDER_PATH = stringPreferencesKey("last_folder_path")
        val SAF_TREE_URIS = stringPreferencesKey("saf_tree_uris")
        val LAST_INDEX_VERSION = intPreferencesKey("last_index_version")
        val RECENTS_CLEARED = booleanPreferencesKey("recents_cleared")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "") }.getOrDefault(ThemeMode.SYSTEM),
            accentOption = runCatching { AccentOption.valueOf(prefs[Keys.ACCENT_OPTION] ?: "") }.getOrDefault(AccentOption.ORANGE),
            defaultViewMode = runCatching { ViewMode.valueOf(prefs[Keys.DEFAULT_VIEW_MODE] ?: "") }.getOrDefault(ViewMode.LIST),
            showThumbnails = prefs[Keys.SHOW_THUMBNAILS] ?: true,
            showHiddenFiles = prefs[Keys.SHOW_HIDDEN_FILES] ?: false,
            showFileExtensions = prefs[Keys.SHOW_FILE_EXTENSIONS] ?: true,
            foldersFirst = prefs[Keys.FOLDERS_FIRST] ?: true,
            defaultSortOption = runCatching { SortOption.valueOf(prefs[Keys.DEFAULT_SORT_OPTION] ?: "") }.getOrDefault(SortOption.NAME),
            defaultSortAscending = prefs[Keys.DEFAULT_SORT_ASC] ?: true,
            openResultInFolder = prefs[Keys.OPEN_RESULT_IN_FOLDER] ?: false,
            confirmBeforeDelete = prefs[Keys.CONFIRM_BEFORE_DELETE] ?: true,
            trashRetentionDays = prefs[Keys.TRASH_RETENTION_DAYS] ?: 30,
            notifyBeforeTrashRemoval = prefs[Keys.NOTIFY_BEFORE_TRASH_REMOVAL] ?: false,
            safeFolderAutoLockMinutes = prefs[Keys.SAFE_FOLDER_AUTO_LOCK_MIN] ?: 2,
            safeFolderSetupDone = prefs[Keys.SAFE_FOLDER_SETUP_DONE] ?: false,
            conflictDefault = runCatching { ConflictResolution.valueOf(prefs[Keys.CONFLICT_DEFAULT] ?: "") }.getOrDefault(ConflictResolution.ASK),
            verifyCopiesWithChecksum = prefs[Keys.VERIFY_COPIES_CHECKSUM] ?: true,
            keepOperationNotifications = prefs[Keys.KEEP_OP_NOTIFICATIONS] ?: true,
            contentIndexEnabled = prefs[Keys.CONTENT_INDEX_ENABLED] ?: false,
            checkForUpdates = prefs[Keys.CHECK_FOR_UPDATES] ?: false,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "English",
            lastTab = prefs[Keys.LAST_TAB] ?: "home",
            lastVolumeId = prefs[Keys.LAST_VOLUME_ID] ?: "internal",
            lastFolderPath = prefs[Keys.LAST_FOLDER_PATH] ?: "",
            safTreeUris = (prefs[Keys.SAF_TREE_URIS] ?: "").split("|").filter { it.isNotBlank() }.toSet(),
            lastIndexVersion = prefs[Keys.LAST_INDEX_VERSION] ?: 0,
            recentsCleared = prefs[Keys.RECENTS_CLEARED] ?: false
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) = update { it[Keys.ONBOARDING_COMPLETED] = done }
    suspend fun setThemeMode(mode: ThemeMode) = update { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentOption(option: AccentOption) = update { it[Keys.ACCENT_OPTION] = option.name }
    suspend fun setDefaultViewMode(mode: ViewMode) = update { it[Keys.DEFAULT_VIEW_MODE] = mode.name }
    suspend fun setShowThumbnails(enabled: Boolean) = update { it[Keys.SHOW_THUMBNAILS] = enabled }
    suspend fun setShowHiddenFiles(enabled: Boolean) = update { it[Keys.SHOW_HIDDEN_FILES] = enabled }
    suspend fun setShowFileExtensions(enabled: Boolean) = update { it[Keys.SHOW_FILE_EXTENSIONS] = enabled }
    suspend fun setFoldersFirst(enabled: Boolean) = update { it[Keys.FOLDERS_FIRST] = enabled }
    suspend fun setDefaultSort(option: SortOption, ascending: Boolean) = update {
        it[Keys.DEFAULT_SORT_OPTION] = option.name
        it[Keys.DEFAULT_SORT_ASC] = ascending
    }
    suspend fun setOpenResultInFolder(enabled: Boolean) = update { it[Keys.OPEN_RESULT_IN_FOLDER] = enabled }
    suspend fun setConfirmBeforeDelete(enabled: Boolean) = update { it[Keys.CONFIRM_BEFORE_DELETE] = enabled }
    suspend fun setTrashRetentionDays(days: Int) = update { it[Keys.TRASH_RETENTION_DAYS] = days }
    suspend fun setNotifyBeforeTrashRemoval(enabled: Boolean) = update { it[Keys.NOTIFY_BEFORE_TRASH_REMOVAL] = enabled }
    suspend fun setSafeFolderAutoLockMinutes(minutes: Int) = update { it[Keys.SAFE_FOLDER_AUTO_LOCK_MIN] = minutes }
    suspend fun setSafeFolderSetupDone(done: Boolean) = update { it[Keys.SAFE_FOLDER_SETUP_DONE] = done }
    suspend fun setConflictDefault(resolution: ConflictResolution) = update {
        // Replace is never allowed as persistent default per Section 6.21
        val safe = if (resolution == ConflictResolution.REPLACE) ConflictResolution.ASK else resolution
        it[Keys.CONFLICT_DEFAULT] = safe.name
    }
    suspend fun setVerifyCopiesWithChecksum(enabled: Boolean) = update { it[Keys.VERIFY_COPIES_CHECKSUM] = enabled }
    suspend fun setKeepOperationNotifications(enabled: Boolean) = update { it[Keys.KEEP_OP_NOTIFICATIONS] = enabled }
    suspend fun setContentIndexEnabled(enabled: Boolean) = update { it[Keys.CONTENT_INDEX_ENABLED] = enabled }
    suspend fun setCheckForUpdates(enabled: Boolean) = update { it[Keys.CHECK_FOR_UPDATES] = enabled }
    suspend fun setAppLanguage(lang: String) = update { it[Keys.APP_LANGUAGE] = lang }
    suspend fun setLastState(tab: String, volumeId: String, folderPath: String) = update {
        it[Keys.LAST_TAB] = tab
        it[Keys.LAST_VOLUME_ID] = volumeId
        it[Keys.LAST_FOLDER_PATH] = folderPath
    }
    suspend fun addSafTreeUri(uriString: String) = update { prefs ->
        val existing = (prefs[Keys.SAF_TREE_URIS] ?: "").split("|").filter { it.isNotBlank() }.toMutableSet()
        existing.add(uriString)
        prefs[Keys.SAF_TREE_URIS] = existing.joinToString("|")
    }
    suspend fun removeSafTreeUri(uriString: String) = update { prefs ->
        val existing = (prefs[Keys.SAF_TREE_URIS] ?: "").split("|").filter { it.isNotBlank() }.toMutableSet()
        existing.remove(uriString)
        prefs[Keys.SAF_TREE_URIS] = existing.joinToString("|")
    }
    suspend fun setLastIndexVersion(version: Int) = update { it[Keys.LAST_INDEX_VERSION] = version }
    suspend fun setRecentsCleared(cleared: Boolean) = update { it[Keys.RECENTS_CLEARED] = cleared }

    suspend fun resetAllSettings() = context.dataStore.edit { prefs ->
        val onboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        val safeSetup = prefs[Keys.SAFE_FOLDER_SETUP_DONE] ?: false
        val safUris = prefs[Keys.SAF_TREE_URIS] ?: ""
        prefs.clear()
        prefs[Keys.ONBOARDING_COMPLETED] = onboarding
        prefs[Keys.SAFE_FOLDER_SETUP_DONE] = safeSetup
        if (safUris.isNotEmpty()) prefs[Keys.SAF_TREE_URIS] = safUris
    }

    private suspend fun update(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
