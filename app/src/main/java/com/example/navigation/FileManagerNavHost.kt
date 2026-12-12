package com.example.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.AppContainer
import com.example.domain.archive.ArchiveResult
import com.example.domain.model.FileCategory
import com.example.domain.model.FileNode
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ConflictResolutionDialog
import com.example.ui.components.MainBottomTabBar
import com.example.ui.components.MainTab
import com.example.ui.components.OperationProgressCard
import com.example.ui.details.FileDetailsScreen
import com.example.ui.details.StorageDetailsScreen
import com.example.ui.files.ArchivePasswordDialog
import com.example.ui.files.CompressZipDialog
import com.example.ui.files.CreateFolderScreen
import com.example.ui.files.FilesRootsScreen
import com.example.ui.files.FilesViewModel
import com.example.ui.files.FolderBrowserScreen
import com.example.ui.files.MoreOptionsBottomSheet
import com.example.ui.files.MoveToScreen
import com.example.ui.files.RenameSingleDialog
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.onboarding.AllowAccessScreen
import com.example.ui.onboarding.OnboardingPagerScreen
import com.example.ui.recent.RecentScreen
import com.example.ui.recent.RecentViewModel
import com.example.ui.safefolder.SafeFolderScreen
import com.example.ui.search.SearchScreen
import com.example.ui.settings.AboutScreen
import com.example.ui.settings.OpenSourceLicensesScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.FileManagerThemeTokens
import com.example.ui.tools.CleanUpScreen
import com.example.ui.tools.DuplicatesScreen
import com.example.ui.tools.FavoritesScreen
import com.example.ui.tools.LargeFilesScreen
import com.example.ui.tools.MeScreen
import com.example.ui.trash.TrashScreen
import com.example.util.AndroidFileIntents
import kotlinx.coroutines.launch
import java.io.File

object Routes {
    const val ONBOARDING = "onboarding"
    const val ALLOW_ACCESS = "allow_access"
    const val TAB_HOME = "home"
    const val TAB_FILES = "files"
    const val TAB_RECENT = "recent"
    const val TAB_ME = "me"
    const val FOLDER = "folder?vol={vol}&path={path}"
    const val CATEGORY = "category/{category}"
    const val SEARCH = "search?category={category}"
    const val FILE_DETAILS = "file_details?vol={vol}&path={path}"
    const val STORAGE_DETAILS = "storage_details/{vol}"
    const val CREATE_FOLDER = "create_folder?vol={vol}&path={path}"
    const val MOVE_TO = "move_to?isMove={isMove}"
    const val TRASH = "trash"
    const val SAFE_FOLDER = "safe_folder"
    const val FAVORITES = "favorites"
    const val DUPLICATES = "duplicates"
    const val LARGE_FILES = "large_files"
    const val CLEAN_UP = "clean_up"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val LICENSES = "licenses"

    fun folder(vol: String, path: String) = "folder?vol=${Uri.encode(vol)}&path=${Uri.encode(path)}"
    fun category(cat: FileCategory) = "category/${cat.name}"
    fun search(cat: FileCategory? = null) = "search?category=${cat?.name ?: ""}"
    fun fileDetails(vol: String, path: String) = "file_details?vol=${Uri.encode(vol)}&path=${Uri.encode(path)}"
    fun storageDetails(vol: String) = "storage_details/${Uri.encode(vol)}"
    fun createFolder(vol: String, path: String) = "create_folder?vol=${Uri.encode(vol)}&path=${Uri.encode(path)}"
    fun moveTo(isMove: Boolean) = "move_to?isMove=$isMove"
}

@Composable
fun FileManagerNavHost(
    container: AppContainer,
    onboardingCompleted: Boolean,
    initialTab: String
) {
    val navController = rememberNavController()
    val reduceMotion = FileManagerThemeTokens.reduceMotion
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            container.volumeResolver,
            container.indexRepository,
            container.operationsEngine,
            container.preferences
        )
    )
    val filesViewModel: FilesViewModel = viewModel(
        factory = FilesViewModel.Factory(
            container.volumeResolver,
            container.indexRepository,
            container.operationsEngine,
            container.safeFolderEngine,
            container.preferences
        )
    )
    val recentViewModel: RecentViewModel = viewModel(
        factory = RecentViewModel.Factory(
            container.indexRepository,
            container.preferences
        )
    )

    var moveToSourceNodes by remember { mutableStateOf<List<FileNode>>(emptyList()) }
    var recentMoreTarget by remember { mutableStateOf<FileNode?>(null) }
    var recentRenameTarget by remember { mutableStateOf<FileNode?>(null) }
    var recentCompressTarget by remember { mutableStateOf<FileNode?>(null) }
    var recentExtractPasswordTarget by remember { mutableStateOf<FileNode?>(null) }

    val activeProgress by container.operationsEngine.activeProgress.collectAsStateWithLifecycle()
    val pendingConflict by container.operationsEngine.pendingConflict.collectAsStateWithLifecycle()
    val unfinishedJournal by container.operationsEngine.unfinishedJournal.collectAsStateWithLifecycle()
    val favPaths by container.indexRepository.favouritePaths.collectAsStateWithLifecycle(initialValue = emptySet())

    val startDestination = if (onboardingCompleted) {
        when (initialTab) {
            MainTab.FILES.route -> Routes.TAB_FILES
            MainTab.RECENT.route -> Routes.TAB_RECENT
            MainTab.ME.route -> Routes.TAB_ME
            else -> Routes.TAB_HOME
        }
    } else {
        Routes.ONBOARDING
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentMainTab = when (currentRoute) {
        Routes.TAB_HOME -> MainTab.HOME
        Routes.TAB_FILES -> MainTab.FILES
        Routes.TAB_RECENT -> MainTab.RECENT
        Routes.TAB_ME -> MainTab.ME
        else -> null
    }

    val slideSpec = tween<IntOffset>(durationMillis = 300, easing = FastOutSlowInEasing)
    val fadeSpec = tween<Float>(durationMillis = if (reduceMotion) 150 else 300, easing = FastOutSlowInEasing)
    val enterAnim: () -> EnterTransition = {
        if (reduceMotion) fadeIn(fadeSpec) else slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)
    }
    val exitAnim: () -> ExitTransition = {
        if (reduceMotion) fadeOut(fadeSpec) else slideOutHorizontally(slideSpec) { -(it * 3) / 10 } + fadeOut(fadeSpec)
    }
    val popEnterAnim: () -> EnterTransition = {
        if (reduceMotion) fadeIn(fadeSpec) else slideInHorizontally(slideSpec) { -(it * 3) / 10 } + fadeIn(fadeSpec)
    }
    val popExitAnim: () -> ExitTransition = {
        if (reduceMotion) fadeOut(fadeSpec) else slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { enterAnim() },
            exitTransition = { exitAnim() },
            popEnterTransition = { popEnterAnim() },
            popExitTransition = { popExitAnim() }
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingPagerScreen(
                    onFinishToAllowAccess = { navController.navigate(Routes.ALLOW_ACCESS) }
                )
            }

            composable(Routes.ALLOW_ACCESS) {
                AllowAccessScreen(
                    volumeResolver = container.volumeResolver,
                    onBack = { navController.popBackStack() },
                    onComplete = {
                        scope.launch {
                            container.preferences.setOnboardingCompleted(true)
                            homeViewModel.refresh()
                            navController.navigate(Routes.TAB_HOME) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(Routes.TAB_HOME) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onOpenSearch = { navController.navigate(Routes.search()) },
                    onOpenStorageDetails = { volId -> navController.navigate(Routes.storageDetails(volId)) },
                    onOpenCategory = { cat -> navController.navigate(Routes.category(cat)) },
                    onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onOpenRecent = { navController.navigate(Routes.TAB_RECENT) { launchSingleTop = true } },
                    onOpenFolder = { volId, path -> navController.navigate(Routes.folder(volId, path)) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) }
                )
            }

            composable(Routes.TAB_FILES) {
                BackHandler {
                    navController.navigate(Routes.TAB_HOME) {
                        popUpTo(Routes.TAB_HOME) { inclusive = true }
                    }
                }
                FilesRootsScreen(
                    viewModel = filesViewModel,
                    onOpenSearch = { navController.navigate(Routes.search()) },
                    onOpenFolder = { volId, path -> navController.navigate(Routes.folder(volId, path)) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }

            composable(Routes.TAB_RECENT) {
                BackHandler {
                    navController.navigate(Routes.TAB_HOME) {
                        popUpTo(Routes.TAB_HOME) { inclusive = true }
                    }
                }
                RecentScreen(
                    viewModel = recentViewModel,
                    onOpenSearch = { navController.navigate(Routes.search()) },
                    onOpenFileDetails = { node ->
                        if (!node.isSafUri && !File(node.path).exists()) {
                            scope.launch {
                                container.indexRepository.removeIndexedPath(node.path)
                                snackbarHostState.showSnackbar("File no longer exists")
                            }
                        } else {
                            scope.launch { container.indexRepository.recordRecentOpen(node) }
                            navController.navigate(Routes.fileDetails(node.volumeId, node.path))
                        }
                    },
                    onOpenFileMoreOptions = { node ->
                        if (!node.isSafUri && !File(node.path).exists()) {
                            scope.launch {
                                container.indexRepository.removeIndexedPath(node.path)
                                snackbarHostState.showSnackbar("File no longer exists")
                            }
                        } else {
                            recentMoreTarget = node
                        }
                    },
                    onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                    onOpenSafeFolder = { navController.navigate(Routes.SAFE_FOLDER) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onOpenMe = { navController.navigate(Routes.TAB_ME) { launchSingleTop = true } }
                )
            }

            composable(Routes.TAB_ME) {
                BackHandler {
                    navController.navigate(Routes.TAB_HOME) {
                        popUpTo(Routes.TAB_HOME) { inclusive = true }
                    }
                }
                MeScreen(
                    volumeResolver = container.volumeResolver,
                    indexRepository = container.indexRepository,
                    operationsEngine = container.operationsEngine,
                    preferences = container.preferences,
                    onOpenStorageDetails = { vol -> navController.navigate(Routes.storageDetails(vol)) },
                    onOpenSafeFolder = { navController.navigate(Routes.SAFE_FOLDER) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                    onOpenDuplicates = { navController.navigate(Routes.DUPLICATES) },
                    onOpenLargeFiles = { navController.navigate(Routes.LARGE_FILES) },
                    onOpenCleanUp = { navController.navigate(Routes.CLEAN_UP) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) }
                )
            }

            composable(
                route = Routes.FOLDER,
                arguments = listOf(
                    navArgument("vol") { type = NavType.StringType; defaultValue = "internal" },
                    navArgument("path") { type = NavType.StringType; defaultValue = "" }
                )
            ) { entry ->
                val vol = Uri.decode(entry.arguments?.getString("vol") ?: "internal")
                val path = Uri.decode(entry.arguments?.getString("path") ?: "")
                LaunchedEffect(vol, path) {
                    filesViewModel.openFolder(vol, path)
                }
                FolderBrowserScreen(
                    viewModel = filesViewModel,
                    onBackToRoots = { navController.popBackStack() },
                    onOpenSearch = { navController.navigate(Routes.search()) },
                    onOpenCreateFolder = { v, p -> navController.navigate(Routes.createFolder(v, p)) },
                    onOpenMoveTo = { nodes, isMove ->
                        moveToSourceNodes = nodes
                        navController.navigate(Routes.moveTo(isMove))
                    },
                    onOpenFileDetails = { node ->
                        navController.navigate(Routes.fileDetails(node.volumeId, node.path))
                    }
                )
            }

            composable(
                route = Routes.CATEGORY,
                arguments = listOf(navArgument("category") { type = NavType.StringType })
            ) { entry ->
                val catName = entry.arguments?.getString("category") ?: FileCategory.IMAGES.name
                val cat = runCatching { FileCategory.valueOf(catName) }.getOrDefault(FileCategory.IMAGES)
                LaunchedEffect(cat) {
                    filesViewModel.openCategory(cat)
                }
                FolderBrowserScreen(
                    viewModel = filesViewModel,
                    onBackToRoots = { navController.popBackStack() },
                    onOpenSearch = { navController.navigate(Routes.search(cat)) },
                    onOpenCreateFolder = { v, p -> navController.navigate(Routes.createFolder(v, p)) },
                    onOpenMoveTo = { nodes, isMove ->
                        moveToSourceNodes = nodes
                        navController.navigate(Routes.moveTo(isMove))
                    },
                    onOpenFileDetails = { node ->
                        navController.navigate(Routes.fileDetails(node.volumeId, node.path))
                    }
                )
            }

            composable(
                route = Routes.SEARCH,
                arguments = listOf(navArgument("category") { type = NavType.StringType; defaultValue = "" })
            ) { entry ->
                val catArg = entry.arguments?.getString("category").orEmpty()
                val initialCat = catArg.takeIf { it.isNotEmpty() }?.let {
                    runCatching { FileCategory.valueOf(it) }.getOrNull()
                }
                SearchScreen(
                    initialCategory = initialCat,
                    indexRepository = container.indexRepository,
                    volumeResolver = container.volumeResolver,
                    preferences = container.preferences,
                    onCancel = { navController.popBackStack() },
                    onOpenFileDetails = { node ->
                        navController.navigate(Routes.fileDetails(node.volumeId, node.path))
                    },
                    onOpenFolder = { vol, path ->
                        navController.navigate(Routes.folder(vol, path))
                    }
                )
            }

            composable(
                route = Routes.FILE_DETAILS,
                arguments = listOf(
                    navArgument("vol") { type = NavType.StringType; defaultValue = "internal" },
                    navArgument("path") { type = NavType.StringType; defaultValue = "" }
                )
            ) { entry ->
                val vol = Uri.decode(entry.arguments?.getString("vol") ?: "internal")
                val path = Uri.decode(entry.arguments?.getString("path") ?: "")
                FileDetailsScreen(
                    filePath = path,
                    volumeId = vol,
                    filesViewModel = filesViewModel,
                    indexRepository = container.indexRepository,
                    volumeResolver = container.volumeResolver,
                    onBack = { navController.popBackStack() },
                    onOpenContainingFolder = { v, folder ->
                        navController.navigate(Routes.folder(v, folder))
                    },
                    onOpenMoveTo = { nodes, isMove ->
                        moveToSourceNodes = nodes
                        navController.navigate(Routes.moveTo(isMove))
                    }
                )
            }

            composable(
                route = Routes.STORAGE_DETAILS,
                arguments = listOf(navArgument("vol") { type = NavType.StringType })
            ) { entry ->
                val vol = Uri.decode(entry.arguments?.getString("vol") ?: "internal")
                StorageDetailsScreen(
                    volumeId = vol,
                    volumeResolver = container.volumeResolver,
                    indexRepository = container.indexRepository,
                    preferences = container.preferences,
                    onBack = { navController.popBackStack() },
                    onOpenCleanUp = { navController.navigate(Routes.CLEAN_UP) },
                    onOpenCategorySearch = { cat -> navController.navigate(Routes.search(cat)) },
                    onOpenFolder = { v, p -> navController.navigate(Routes.folder(v, p)) }
                )
            }

            composable(
                route = Routes.CREATE_FOLDER,
                arguments = listOf(
                    navArgument("vol") { type = NavType.StringType; defaultValue = "internal" },
                    navArgument("path") { type = NavType.StringType; defaultValue = "" }
                )
            ) { entry ->
                val vol = Uri.decode(entry.arguments?.getString("vol") ?: "internal")
                val path = Uri.decode(entry.arguments?.getString("path") ?: container.volumeResolver.getInternalRootPath())
                CreateFolderScreen(
                    filesViewModel = filesViewModel,
                    volumeId = vol,
                    initialParentPath = path,
                    onBack = { navController.popBackStack() },
                    onFolderCreated = { createdVol, createdPath ->
                        navController.popBackStack()
                        filesViewModel.openFolder(createdVol, createdPath)
                        scope.launch { snackbarHostState.showSnackbar("Folder created") }
                    }
                )
            }

            composable(
                route = Routes.MOVE_TO,
                arguments = listOf(navArgument("isMove") { type = NavType.BoolType; defaultValue = true })
            ) { entry ->
                val isMove = entry.arguments?.getBoolean("isMove") ?: true
                MoveToScreen(
                    filesViewModel = filesViewModel,
                    sourceNodes = moveToSourceNodes,
                    isMove = isMove,
                    onBack = { navController.popBackStack() },
                    onCreateFolder = { v, p -> navController.navigate(Routes.createFolder(v, p)) },
                    onCompleted = { msg ->
                        navController.popBackStack()
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }

            composable(Routes.TRASH) {
                TrashScreen(
                    operationsEngine = container.operationsEngine,
                    preferences = container.preferences,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SAFE_FOLDER) {
                SafeFolderScreen(
                    safeFolderEngine = container.safeFolderEngine,
                    indexRepository = container.indexRepository,
                    preferences = container.preferences,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    indexRepository = container.indexRepository,
                    preferences = container.preferences,
                    onBack = { navController.popBackStack() },
                    onOpenSearch = { navController.navigate(Routes.search()) },
                    onOpenFileDetails = { node -> navController.navigate(Routes.fileDetails(node.volumeId, node.path)) },
                    onOpenFolder = { v, p -> navController.navigate(Routes.folder(v, p)) }
                )
            }

            composable(Routes.DUPLICATES) {
                DuplicatesScreen(
                    indexRepository = container.indexRepository,
                    operationsEngine = container.operationsEngine,
                    preferences = container.preferences,
                    onBack = { navController.popBackStack() },
                    onOpenFileDetails = { node -> navController.navigate(Routes.fileDetails(node.volumeId, node.path)) }
                )
            }

            composable(Routes.LARGE_FILES) {
                LargeFilesScreen(
                    indexRepository = container.indexRepository,
                    operationsEngine = container.operationsEngine,
                    preferences = container.preferences,
                    onBack = { navController.popBackStack() },
                    onOpenFileDetails = { node -> navController.navigate(Routes.fileDetails(node.volumeId, node.path)) }
                )
            }

            composable(Routes.CLEAN_UP) {
                CleanUpScreen(
                    volumeResolver = container.volumeResolver,
                    indexRepository = container.indexRepository,
                    operationsEngine = container.operationsEngine,
                    preferences = container.preferences,
                    onBack = { navController.popBackStack() },
                    onOpenDuplicates = { navController.navigate(Routes.DUPLICATES) },
                    onOpenLargeFiles = { navController.navigate(Routes.LARGE_FILES) }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    preferences = container.preferences,
                    volumeResolver = container.volumeResolver,
                    indexRepository = container.indexRepository,
                    onBack = { navController.popBackStack() },
                    onOpenSafeFolder = { navController.navigate(Routes.SAFE_FOLDER) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onOpenLicenses = { navController.navigate(Routes.LICENSES) }
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLicenses = { navController.navigate(Routes.LICENSES) }
                )
            }

            composable(Routes.LICENSES) {
                OpenSourceLicensesScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // Bottom Tab Bar on the 4 main tabs
        if (currentMainTab != null) {
            MainBottomTabBar(
                selectedTab = currentMainTab,
                onTabSelected = { tab ->
                    scope.launch {
                        container.preferences.setLastState(tab.route, "internal", "")
                    }
                    navController.navigate(tab.route) {
                        popUpTo(Routes.TAB_HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Live Operation Progress overlay card
        activeProgress?.let { prog ->
            OperationProgressCard(
                progress = prog,
                onPauseResume = { container.operationsEngine.togglePauseResume() },
                onCancel = { container.operationsEngine.cancelActiveOperation() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 96.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        )
    }

    // Conflict Resolution Dialog (Section 7.3)
    pendingConflict?.let { conflict ->
        ConflictResolutionDialog(
            conflict = conflict,
            onResolve = { decision -> container.operationsEngine.resolveConflict(decision) },
            onCancel = { container.operationsEngine.cancelConflictPrompt() }
        )
    }

    // Unfinished Journal Recovery Prompt (Section 7.5)
    unfinishedJournal?.let { journal ->
        ConfirmActionDialog(
            title = "Unfinished operation",
            message = "An operation didn't finish. Resume or cancel?",
            confirmLabel = "Resume",
            isDestructive = false,
            onConfirm = {
                scope.launch { container.operationsEngine.resumeUnfinishedJournal(journal) }
            },
            onDismiss = {
                scope.launch { container.operationsEngine.discardUnfinishedJournal(journal) }
            }
        )
    }

    // More Options sheet triggered from Recent row kebab
    recentMoreTarget?.let { node ->
        MoreOptionsBottomSheet(
            targets = listOf(node),
            isFavourite = node.path in favPaths,
            onDismiss = { recentMoreTarget = null },
            onOpen = {
                if (!AndroidFileIntents.openFile(context, node)) {
                    scope.launch { snackbarHostState.showSnackbar("No app can open this file.") }
                }
            },
            onShare = { AndroidFileIntents.shareFiles(context, listOf(node)) },
            onMoveTo = {
                moveToSourceNodes = listOf(node)
                navController.navigate(Routes.moveTo(true))
            },
            onCopyTo = {
                moveToSourceNodes = listOf(node)
                navController.navigate(Routes.moveTo(false))
            },
            onRename = { recentRenameTarget = node },
            onCompress = { recentCompressTarget = node },
            onExtract = {
                filesViewModel.extractArchive(node) { res ->
                    when (res) {
                        is ArchiveResult.Success -> scope.launch {
                            snackbarHostState.showSnackbar("Extracted ${res.filesProcessed} items")
                        }
                        is ArchiveResult.PasswordRequired, is ArchiveResult.WrongPassword -> {
                            recentExtractPasswordTarget = node
                        }
                        is ArchiveResult.Error -> scope.launch {
                            snackbarHostState.showSnackbar(res.message)
                        }
                    }
                }
            },
            onDetails = { navController.navigate(Routes.fileDetails(node.volumeId, node.path)) },
            onSetWallpaper = {
                filesViewModel.setAsWallpaper(context, node) { ok ->
                    scope.launch { snackbarHostState.showSnackbar(if (ok) "Wallpaper updated" else "Failed") }
                }
            },
            onToggleFavourite = {
                filesViewModel.toggleFavourite(node) { isNowFav ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (isNowFav) "Added to Favorites" else "Removed from Favorites"
                        )
                    }
                }
            },
            onMoveToSafeFolder = {
                filesViewModel.moveToSafeFolder(listOf(node)) { count, err ->
                    scope.launch { snackbarHostState.showSnackbar(err ?: "Moved $count item to Safe Folder") }
                }
            },
            onProperties = { navController.navigate(Routes.fileDetails(node.volumeId, node.path)) }
        )
    }

    recentRenameTarget?.let { node ->
        RenameSingleDialog(
            node = node,
            onDismiss = { recentRenameTarget = null },
            onConfirm = { newName ->
                filesViewModel.renameItem(node, newName) { res ->
                    recentRenameTarget = null
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (res.isSuccess) "Renamed to $newName"
                            else res.exceptionOrNull()?.message ?: "Rename failed"
                        )
                    }
                }
            }
        )
    }

    recentCompressTarget?.let { node ->
        CompressZipDialog(
            targets = listOf(node),
            onDismiss = { recentCompressTarget = null },
            onConfirm = { zipName, password ->
                recentCompressTarget = null
                filesViewModel.compressSelection(listOf(node), zipName, password) { res ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            when (res) {
                                is ArchiveResult.Success -> "Created ${File(res.outputPath).name}"
                                is ArchiveResult.Error -> res.message
                                else -> "Archive failed"
                            }
                        )
                    }
                }
            }
        )
    }

    recentExtractPasswordTarget?.let { archive ->
        ArchivePasswordDialog(
            archiveName = archive.name,
            onDismiss = { recentExtractPasswordTarget = null },
            onConfirm = { pass ->
                filesViewModel.extractArchive(archive, password = pass) { res ->
                    when (res) {
                        is ArchiveResult.Success -> {
                            recentExtractPasswordTarget = null
                            scope.launch { snackbarHostState.showSnackbar("Extracted ${res.filesProcessed} items") }
                        }
                        is ArchiveResult.WrongPassword -> scope.launch {
                            snackbarHostState.showSnackbar(res.message)
                        }
                        is ArchiveResult.Error -> {
                            recentExtractPasswordTarget = null
                            scope.launch { snackbarHostState.showSnackbar(res.message) }
                        }
                        else -> Unit
                    }
                }
            }
        )
    }
}
