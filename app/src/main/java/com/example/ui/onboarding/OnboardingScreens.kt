package com.example.ui.onboarding

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.fs.VolumeResolver
import com.example.ui.components.HeroAllowAccessShield
import com.example.ui.components.HeroOrangeFolder
import com.example.ui.components.HeroSafeFolderLock
import com.example.ui.components.HeroSearchFiles
import com.example.ui.components.InsetRowDivider
import com.example.ui.components.IosStyleToggle
import com.example.ui.components.PrimaryOrangeButton
import com.example.ui.components.RoundActionButton
import com.example.ui.components.WaveBackground
import com.example.ui.components.specCardElevation
import com.example.ui.theme.FileManagerThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun OnboardingPagerScreen(
    onFinishToAllowAccess: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var splashMinElapsed by remember { mutableStateOf(false) }

    val heroAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val titleAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val titleSlideDp = remember { Animatable(if (reduceMotion) 0f else 12f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            launch {
                heroAlpha.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
            }
            launch {
                delay(120)
                launch { titleAlpha.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
                launch { titleSlideDp.animateTo(0f, tween(350, easing = FastOutSlowInEasing)) }
            }
        }
        delay(1200)
        splashMinElapsed = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WaveBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar with Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onFinishToAllowAccess,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.skip),
                        style = textStyles.link,
                        color = colors.textSecondaryAccessible
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    0 -> {
                        // Splash / Onboarding page 1 (Reference 4 left, Spec 5.1)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() }
                                ) {
                                    if (splashMinElapsed) {
                                        scope.launch { pagerState.animateScrollToPage(1) }
                                    }
                                }
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.weight(0.6f))
                            Box(modifier = Modifier.alpha(heroAlpha.value)) {
                                HeroOrangeFolder(sizeDp = 220.dp)
                            }
                            Spacer(modifier = Modifier.height(36.dp))
                            Column(
                                modifier = Modifier
                                    .alpha(titleAlpha.value)
                                    .offset { IntOffset(0, titleSlideDp.value.dp.roundToPx()) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = textStyles.display,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.app_tagline),
                                    style = textStyles.sectionCaption,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(modifier = Modifier.height(36.dp))
                            PageDotsIndicator(currentPage = 0, pageCount = 3)
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = stringResource(R.string.splash_footer_line1),
                                style = textStyles.rowMetaBody,
                                color = colors.textSecondaryAccessible,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.splash_footer_line2),
                                style = textStyles.rowMetaBody,
                                color = colors.textSecondaryAccessible,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(36.dp))
                        }
                    }

                    1 -> {
                        // Onboarding page 2 (Spec 5.2)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.weight(0.6f))
                            HeroSearchFiles(sizeDp = 200.dp)
                            Spacer(modifier = Modifier.height(36.dp))
                            Text(
                                text = stringResource(R.string.onboarding_p2_title),
                                style = textStyles.heroTitle,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.onboarding_p2_body),
                                style = textStyles.rowMetaBody,
                                color = colors.textSecondaryAccessible,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 280.dp)
                            )
                            Spacer(modifier = Modifier.height(36.dp))
                            PageDotsIndicator(currentPage = 1, pageCount = 3)
                            Spacer(modifier = Modifier.weight(1f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 24.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                                    modifier = Modifier.testTag("onboarding_next_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.next_label),
                                        style = textStyles.buttonLabel,
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // Onboarding page 3 (Spec 5.3)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.weight(0.6f))
                            HeroSafeFolderLock(sizeDp = 180.dp)
                            Spacer(modifier = Modifier.height(36.dp))
                            Text(
                                text = stringResource(R.string.onboarding_p3_title),
                                style = textStyles.heroTitle,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.onboarding_p3_body),
                                style = textStyles.rowMetaBody,
                                color = colors.textSecondaryAccessible,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 280.dp)
                            )
                            Spacer(modifier = Modifier.height(36.dp))
                            PageDotsIndicator(currentPage = 2, pageCount = 3)
                            Spacer(modifier = Modifier.weight(1f))
                            PrimaryOrangeButton(
                                text = stringResource(R.string.continue_label),
                                onClick = onFinishToAllowAccess,
                                modifier = Modifier.widthIn(max = 340.dp),
                                testTag = "onboarding_continue_button"
                            )
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageDotsIndicator(
    currentPage: Int,
    pageCount: Int
) {
    val colors = FileManagerThemeTokens.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { idx ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (idx == currentPage) colors.accent
                        else colors.textTertiary
                    )
            )
        }
    }
}

@Composable
fun AllowAccessScreen(
    volumeResolver: VolumeResolver,
    onBack: () -> Unit,
    onComplete: () -> Unit
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography
    val context = LocalContext.current

    BackHandler(onBack = onBack)

    var storageEnabled by remember { mutableStateOf(true) }
    var mediaEnabled by remember { mutableStateOf(true) }
    var notificationsEnabled by remember { mutableStateOf(true) }

    var storageDeniedHint by remember { mutableStateOf(false) }
    var mediaDeniedHint by remember { mutableStateOf(false) }
    var notificationsDeniedHint by remember { mutableStateOf(false) }

    var pendingStep by remember { mutableStateOf(0) }

    lateinit var runNextStep: (Int) -> Unit

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            notificationsEnabled = false
            notificationsDeniedHint = true
        }
        onComplete()
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val anyGranted = results.values.any { it }
        if (!anyGranted && results.isNotEmpty()) {
            mediaEnabled = false
            mediaDeniedHint = true
        }
        runNextStep(2)
    }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        if (!granted) {
            storageEnabled = false
            storageDeniedHint = true
        }
        runNextStep(1)
    }

    val allFilesAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (!volumeResolver.hasAllFilesAccess()) {
            storageEnabled = false
            storageDeniedHint = true
        }
        runNextStep(1)
    }

    runNextStep = { step ->
        pendingStep = step
        when (step) {
            0 -> {
                if (storageEnabled && !volumeResolver.hasAllFilesAccess()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        runCatching { allFilesAccessLauncher.launch(intent) }
                            .onFailure {
                                storageEnabled = false
                                storageDeniedHint = true
                                runNextStep(1)
                            }
                    } else {
                        legacyStorageLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_EXTERNAL_STORAGE,
                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                            )
                        )
                    }
                } else {
                    runNextStep(1)
                }
            }
            1 -> {
                if (mediaEnabled && !volumeResolver.hasMediaAccess()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        mediaPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_MEDIA_IMAGES,
                                Manifest.permission.READ_MEDIA_VIDEO,
                                Manifest.permission.READ_MEDIA_AUDIO
                            )
                        )
                    } else {
                        mediaPermissionLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
                    }
                } else {
                    runNextStep(2)
                }
            }
            2 -> {
                if (notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !volumeResolver.hasNotificationPermission()) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onComplete()
                }
            }
            else -> onComplete()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WaveBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundActionButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    testTag = "allow_access_back"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HeroAllowAccessShield(sizeDp = 200.dp)
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.allow_access_title),
                style = textStyles.heroTitle,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.allow_access_body),
                style = textStyles.rowMetaBody,
                color = colors.textSecondaryAccessible,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 300.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            val cardShape = RoundedCornerShape(20.dp)
            Surface(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .specCardElevation(shape = cardShape),
                shape = cardShape,
                color = colors.surface
            ) {
                Column {
                    PermissionRow(
                        icon = Icons.Outlined.Folder,
                        title = stringResource(R.string.perm_storage_title),
                        subtitle = stringResource(R.string.perm_storage_sub),
                        deniedHint = if (storageDeniedHint) stringResource(R.string.perm_denied_hint) else null,
                        checked = storageEnabled,
                        onCheckedChange = {
                            storageEnabled = it
                            if (it) storageDeniedHint = false
                        },
                        testTag = "toggle_storage_access"
                    )
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    PermissionRow(
                        icon = Icons.Outlined.Image,
                        title = stringResource(R.string.perm_media_title),
                        subtitle = stringResource(R.string.perm_media_sub),
                        deniedHint = if (mediaDeniedHint) stringResource(R.string.perm_denied_hint) else null,
                        checked = mediaEnabled,
                        onCheckedChange = {
                            mediaEnabled = it
                            if (it) mediaDeniedHint = false
                        },
                        testTag = "toggle_media_access"
                    )
                    InsetRowDivider(startInset = 56.dp, endInset = 16.dp)
                    PermissionRow(
                        icon = Icons.Outlined.Notifications,
                        title = stringResource(R.string.perm_notif_title),
                        subtitle = stringResource(R.string.perm_notif_sub),
                        deniedHint = if (notificationsDeniedHint) stringResource(R.string.perm_denied_hint) else null,
                        checked = notificationsEnabled,
                        onCheckedChange = {
                            notificationsEnabled = it
                            if (it) notificationsDeniedHint = false
                        },
                        testTag = "toggle_notifications_access"
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            PrimaryOrangeButton(
                text = stringResource(R.string.allow_button),
                onClick = { runNextStep(0) },
                modifier = Modifier.widthIn(max = 560.dp),
                testTag = "allow_access_button"
            )

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = onComplete,
                modifier = Modifier.testTag("allow_access_not_now")
            ) {
                Text(
                    text = stringResource(R.string.not_now),
                    style = textStyles.rowTitle.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondaryAccessible
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    deniedHint: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = FileManagerThemeTokens.colors
    val textStyles = FileManagerThemeTokens.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
                text = title,
                style = textStyles.rowTitleStrong,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = textStyles.rowCaption,
                color = colors.textSecondary
            )
            if (deniedHint != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = deniedHint,
                    style = textStyles.caption,
                    color = colors.destructive
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        IosStyleToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = title,
            testTag = testTag
        )
    }
}
