package com.example.ui.safefolder

import android.app.KeyguardManager
import android.content.Context
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.index.IndexRepository
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserPreferences
import com.example.domain.model.FileNode
import com.example.domain.safe.SafeEntryMetadata
import com.example.domain.safe.SafeFolderEngine
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyIllustrationType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileThumbnailOrBadge
import com.example.ui.components.HeroSafeFolderLock
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.PrimaryOrangeButton
import com.example.ui.components.RoundActionButton
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import com.example.util.AndroidFileIntents
import com.example.util.CategoryDetector
import com.example.util.Formatters
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SafeFolderScreen(
    safeFolderEngine: SafeFolderEngine,
    indexRepository: IndexRepository,
    preferences: AppPreferences,
    onBack: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val userPrefs by preferences.preferences.collectAsStateWithLifecycle(initialValue = UserPreferences())

    var isUnlocked by remember { mutableStateOf(false) }
    var backgroundedAt by remember { mutableStateOf<Long?>(null) }
    var entries by remember { mutableStateOf<List<SafeEntryMetadata>>(emptyList()) }
    var authError by remember { mutableStateOf<String?>(null) }
    var sessionWarningShown by remember { mutableStateOf(false) }
    var showMenuForEntry by remember { mutableStateOf<SafeEntryMetadata?>(null) }
    var deleteConfirmEntry by remember { mutableStateOf<SafeEntryMetadata?>(null) }

    BackHandler {
        safeFolderEngine.clearPreviewCache()
        onBack()
    }

    // Auto-lock policy per Section 6.14
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, userPrefs.safeFolderAutoLockMinutes) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgroundedAt = System.currentTimeMillis()
                    if (userPrefs.safeFolderAutoLockMinutes == 0) {
                        isUnlocked = false
                        safeFolderEngine.clearPreviewCache()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    val leftAt = backgroundedAt
                    if (leftAt != null && isUnlocked) {
                        val elapsedMin = (System.currentTimeMillis() - leftAt) / 60_000L
                        if (elapsedMin >= userPrefs.safeFolderAutoLockMinutes) {
                            isUnlocked = false
                            safeFolderEngine.clearPreviewCache()
                        }
                    }
                }
                Lifecycle.Event.ON_DESTROY -> {
                    safeFolderEngine.clearPreviewCache()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            safeFolderEngine.clearPreviewCache()
        }
    }

    LaunchedEffect(isUnlocked) {
        if (isUnlocked) {
            entries = safeFolderEngine.listSafeEntries()
        }
    }

    fun triggerAuth(isSetup: Boolean) {
        authError = null
        val activity = context as? FragmentActivity
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuth = biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS

        if (activity != null && canAuth) {
            val executor = ContextCompat.getMainExecutor(context)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        scope.launch {
                            if (isSetup) preferences.setSafeFolderSetupDone(true)
                            isUnlocked = true
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        authError = errString.toString()
                    }
                }
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Safe Folder")
                .setSubtitle(if (isSetup) "Verify your identity to set up Safe Folder" else "Unlock to view private files")
                .setAllowedAuthenticators(authenticators)
                .build()
            prompt.authenticate(info)
        } else if (km?.isDeviceSecure == false) {
            // No screen lock configured on device/emulator: unlock directly with warning
            scope.launch {
                if (isSetup) preferences.setSafeFolderSetupDone(true)
                isUnlocked = true
                snackbarHostState.showSnackbar("Set a device PIN or fingerprint in Android Settings for stronger protection.")
            }
        } else {
            authError = "Biometric or device credential authentication unavailable."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundActionButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = {
                        safeFolderEngine.clearPreviewCache()
                        onBack()
                    }
                )
                Text(
                    text = stringResource(R.string.safe_folder),
                    style = textStyles.screenTitle,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                if (isUnlocked) {
                    RoundActionButton(
                        icon = Icons.Outlined.Lock,
                        contentDescription = "Lock now",
                        onClick = {
                            isUnlocked = false
                            safeFolderEngine.clearPreviewCache()
                        },
                        testTag = "safe_folder_lock_now"
                    )
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            Crossfade(
                targetState = isUnlocked,
                animationSpec = tween(durationMillis = if (FileManagerThemeTokens.reduceMotion) 0 else 300),
                modifier = Modifier.fillMaxSize(),
                label = "safeFolderLockTransition"
            ) { unlocked ->
                if (!unlocked) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        HeroSafeFolderLock(sizeDp = 180.dp)
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = stringResource(R.string.safe_folder),
                            style = textStyles.heroTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (!userPrefs.safeFolderSetupDone) {
                                "Files here are encrypted and locked with your fingerprint or device lock. They are not shown in other apps. If you lose your device lock without a backup, files cannot be recovered."
                            } else {
                                "Unlock to view your private files."
                            },
                            style = textStyles.rowMetaBody,
                            color = colors.textSecondaryAccessible,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 300.dp)
                        )
                        if (authError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(authError!!, style = textStyles.caption, color = colors.destructive, textAlign = TextAlign.Center)
                        }
                        Spacer(modifier = Modifier.height(28.dp))
                        PrimaryOrangeButton(
                            text = if (!userPrefs.safeFolderSetupDone) "Set up Safe Folder" else "Unlock",
                            onClick = { triggerAuth(isSetup = !userPrefs.safeFolderSetupDone) },
                            leadingIcon = Icons.Outlined.Fingerprint,
                            modifier = Modifier.width(240.dp),
                            testTag = "safe_folder_unlock_button"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Protected by your fingerprint or device lock.",
                            style = textStyles.rowCaption,
                            color = colors.textSecondaryAccessible,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    if (entries.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Outlined.Lock,
                            title = "Safe Folder is empty",
                            body = "Select any file in Files, tap More, and choose Move to Safe Folder.",
                            illustration = EmptyIllustrationType.LOCK
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 100.dp)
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
                                        entries.forEachIndexed { idx, entry ->
                                            if (idx > 0) InsetRowDivider()
                                            val pseudoNode = FileNode(
                                                volumeId = "safe",
                                                path = entry.id,
                                                name = entry.originalName,
                                                isDirectory = false,
                                                size = entry.originalSize,
                                                modifiedAt = entry.addedAt,
                                                mimeType = entry.mimeType,
                                                category = CategoryDetector.detectCategory(entry.originalName, entry.mimeType, false)
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 72.dp)
                                                    .clickable {
                                                        if (entry.isDamaged) {
                                                            deleteConfirmEntry = entry
                                                        } else {
                                                            scope.launch {
                                                                val res = safeFolderEngine.decryptToPreviewCache(entry.id)
                                                                if (res.isSuccess) {
                                                                    val tempFile = res.getOrThrow()
                                                                    if (!sessionWarningShown) {
                                                                        sessionWarningShown = true
                                                                        snackbarHostState.showSnackbar("Opened files are temporarily stored on this device until you close them.")
                                                                    }
                                                                    AndroidFileIntents.openFile(
                                                                        context,
                                                                        pseudoNode.copy(path = tempFile.absolutePath)
                                                                    )
                                                                } else {
                                                                    snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: "This file is damaged")
                                                                }
                                                            }
                                                        }
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (entry.isDamaged) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.WarningAmber,
                                                        contentDescription = null,
                                                        tint = colors.destructive,
                                                        modifier = Modifier.size(36.dp)
                                                    )
                                                } else {
                                                    FileThumbnailOrBadge(file = pseudoNode, showThumbnails = false, sizeDp = 56.dp)
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (entry.isDamaged) "This file is damaged" else entry.originalName,
                                                        style = textStyles.rowTitleStrong,
                                                        color = if (entry.isDamaged) colors.destructive else colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${Formatters.formatBytesBinary(entry.originalSize)} • ${Formatters.formatDateOnly(entry.addedAt)}",
                                                        style = textStyles.rowCaption,
                                                        color = colors.textSecondary
                                                    )
                                                }
                                                Box {
                                                    RoundActionButton(
                                                        icon = Icons.Outlined.MoreVert,
                                                        contentDescription = stringResource(R.string.cd_more),
                                                        onClick = { showMenuForEntry = entry }
                                                    )
                                                    DropdownMenu(
                                                        expanded = showMenuForEntry?.id == entry.id,
                                                        onDismissRequest = { showMenuForEntry = null },
                                                        containerColor = colors.surface
                                                    ) {
                                                        if (!entry.isDamaged) {
                                                            DropdownMenuItem(
                                                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.DriveFileMove, null) },
                                                                text = { Text("Move out of Safe Folder", color = colors.textPrimary) },
                                                                onClick = {
                                                                    showMenuForEntry = null
                                                                    scope.launch {
                                                                        val rawParent = entry.originalPath.takeIf { it.isNotBlank() }?.let { File(it).parentFile }
                                                                        val destDir = if (rawParent != null && !rawParent.absolutePath.startsWith(context.cacheDir.absolutePath)) {
                                                                            rawParent
                                                                        } else {
                                                                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                                                        }
                                                                        val destFile = File(destDir, entry.originalName)
                                                                        val res = safeFolderEngine.moveOutOfSafeFolder(entry.id, destFile)
                                                                        val restoredFile = res.getOrNull()
                                                                        if (restoredFile != null) {
                                                                            indexRepository.upsertIndexedFile(restoredFile, "internal")
                                                                        }
                                                                        entries = safeFolderEngine.listSafeEntries()
                                                                        snackbarHostState.showSnackbar(
                                                                            if (restoredFile != null) "Restored to ${restoredFile.parentFile?.name ?: destDir.name}"
                                                                            else res.exceptionOrNull()?.message ?: "Failed"
                                                                        )
                                                                    }
                                                                }
                                                            )
                                                        }
                                                        DropdownMenuItem(
                                                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = colors.destructive) },
                                                            text = { Text("Delete from Safe Folder", color = colors.destructive) },
                                                            onClick = {
                                                                showMenuForEntry = null
                                                                deleteConfirmEntry = entry
                                                            }
                                                        )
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
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }

    deleteConfirmEntry?.let { entry ->
        ConfirmActionDialog(
            title = "Delete permanently?",
            message = "Remove \"${entry.originalName}\" from Safe Folder? This cannot be undone.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                deleteConfirmEntry = null
                scope.launch {
                    safeFolderEngine.deleteSafeEntry(entry.id)
                    entries = safeFolderEngine.listSafeEntries()
                }
            },
            onDismiss = { deleteConfirmEntry = null }
        )
    }
}
