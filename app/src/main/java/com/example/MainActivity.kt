package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.ClipDescription
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.VideoSize
import com.example.playback.MediaKind
import com.example.playback.isNetworkUri
import com.example.ui.PlayerViewModel
import com.example.ui.components.FirstRunPermissionsSheet
import com.example.ui.components.VesperDockTab
import com.example.ui.components.VesperGlassDock
import com.example.ui.components.VesperGlassSidebar
import com.example.ui.components.VesperMiniPlayerBar
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.NowPlayingAudioScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class AppRootRoute {
    MAIN_SHELL,
    PLAYER,
    NOW_PLAYING_AUDIO,
    ABOUT
}

class MainActivity : ComponentActivity() {

    private val playerViewModel: PlayerViewModel by viewModels()

    private val isPipSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    private var videoSourceRect: Rect? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_MyApplication)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        handleIncomingIntent(intent)

        setContent {
            val uiState by playerViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            LaunchedEffect(
                isDarkTheme,
                uiState.playback.hasMedia,
                uiState.playback.mediaKind,
                uiState.overlay.isSettingsVisible,
                uiState.overlay.isAboutVisible
            ) {
                val forceDarkBars = uiState.playback.hasMedia &&
                    !uiState.overlay.isSettingsVisible &&
                    !uiState.overlay.isAboutVisible &&
                    uiState.playback.mediaKind != MediaKind.AUDIO
                val useDarkBars = isDarkTheme || forceDarkBars
                val barStyle = if (useDarkBars) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            VesperTheme(
                themeMode = uiState.preferences.themeMode,
                accentOption = uiState.preferences.accentOption
            ) {
                VesperAppRoot(
                    activity = this,
                    viewModel = playerViewModel,
                    isPipSupported = isPipSupported,
                    onVideoBoundsChanged = { rect -> videoSourceRect = rect },
                    onRequestEnterPip = { enterVideoPictureInPicture() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        playerViewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode
        playerViewModel.onAppBackgrounded(inPictureInPicture = inPip)
    }

    internal fun buildPipParams(autoEnter: Boolean): PictureInPictureParams? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !isPipSupported) return null
        val builder = PictureInPictureParams.Builder()
        val videoSize = playerViewModel.player.videoSize
        if (videoSize != VideoSize.UNKNOWN && videoSize.width > 0 && videoSize.height > 0) {
            val ratio = videoSize.width.toFloat() / videoSize.height.toFloat()
            val clampedRatio = ratio.coerceIn(1f / 2.39f, 2.39f)
            builder.setAspectRatio(Rational((clampedRatio * 1000).toInt(), 1000))
        } else {
            builder.setAspectRatio(Rational(16, 9))
        }
        videoSourceRect?.let { rect ->
            if (!rect.isEmpty) {
                builder.setSourceRectHint(rect)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnter)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    private fun enterVideoPictureInPicture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !isPipSupported) return
        val params = buildPipParams(autoEnter = true) ?: return
        try {
            enterPictureInPictureMode(params)
        } catch (_: IllegalStateException) {
            // Device currently disallows PiP transition
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uri: Uri? = intent.data
                if (uri != null) {
                    if (isNetworkUri(uri)) {
                        playerViewModel.openStreamUrl(uri.toString())
                    } else {
                        playerViewModel.openMedia(uri)
                    }
                }
            }
            Intent.ACTION_SEND -> {
                val sharedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (sharedUri != null) {
                    playerViewModel.openMedia(sharedUri)
                } else {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                    if (!sharedText.isNullOrBlank()) {
                        val candidate = Uri.parse(sharedText)
                        if (isNetworkUri(candidate)) {
                            playerViewModel.openStreamUrl(sharedText)
                        }
                    }
                }
            }
        }
    }
}

private fun requiredMediaPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private fun hasMediaReadPermission(context: android.content.Context): Boolean {
    return requiredMediaPermissions().any { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VesperAppRoot(
    activity: MainActivity,
    viewModel: PlayerViewModel,
    isPipSupported: Boolean,
    onVideoBoundsChanged: (Rect) -> Unit,
    onRequestEnterPip: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VesperTheme.colors
    val focusRequester = remember { FocusRequester() }

    var appendFilesOnPick by remember { mutableStateOf(false) }
    var appendFolderOnPick by remember { mutableStateOf(false) }
    var windowBrightness by remember { mutableFloatStateOf(0.55f) }
    var requestedNotificationPermission by remember { mutableStateOf(false) }

    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Android 13+ notification runtime permission for lock screen / shade media controls
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    // Full internal storage media read permission (API 33+: READ_MEDIA_VIDEO + READ_MEDIA_AUDIO, API <= 32: READ_EXTERNAL_STORAGE)
    val mediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            viewModel.autoScanStorage()
        } else {
            viewModel.onMediaPermissionDenied()
        }
    }

    val requestAutoScanStorage: () -> Unit = {
        viewModel.completeOnboarding()
        if (hasMediaReadPermission(activity)) {
            viewModel.autoScanStorage()
        } else {
            mediaPermissionsLauncher.launch(requiredMediaPermissions())
        }
    }

    LaunchedEffect(uiState.playback.isPlaying, uiState.preferences.backgroundAudioEnabled) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            uiState.playback.isPlaying &&
            uiState.preferences.backgroundAudioEnabled &&
            !requestedNotificationPermission &&
            !notificationsGranted
        ) {
            requestedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Observe Picture-in-Picture mode changes
    DisposableEffect(activity) {
        val pipListener = Consumer<PictureInPictureModeChangedInfo> { info ->
            viewModel.onPipModeChanged(info.isInPictureInPictureMode)
        }
        activity.addOnPictureInPictureModeChangedListener(pipListener)
        onDispose {
            activity.removeOnPictureInPictureModeChangedListener(pipListener)
        }
    }

    // Configure automatic PiP on Home swipe (API 31+) or user leave hint (API 26-30)
    val shouldAutoEnterPip = isPipSupported &&
        uiState.preferences.autoPipEnabled &&
        uiState.playback.hasMedia &&
        uiState.playback.isPlaying &&
        uiState.playback.mediaKind != MediaKind.AUDIO &&
        !uiState.overlay.isSettingsVisible &&
        !uiState.overlay.isAboutVisible

    LaunchedEffect(shouldAutoEnterPip, uiState.playback.mediaUri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isPipSupported) {
            activity.buildPipParams(autoEnter = shouldAutoEnterPip)?.let { params ->
                try {
                    activity.setPictureInPictureParams(params)
                } catch (_: Exception) {
                    // Best-effort PiP params sync
                }
            }
        }
    }

    DisposableEffect(activity, shouldAutoEnterPip) {
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S && shouldAutoEnterPip) {
            val userLeaveListener = Runnable { onRequestEnterPip() }
            activity.addOnUserLeaveHintListener(userLeaveListener)
            onDispose { activity.removeOnUserLeaveHintListener(userLeaveListener) }
        } else {
            onDispose { }
        }
    }

    // Reset window brightness and manual screen orientation back to system default when leaving the player
    LaunchedEffect(uiState.playback.hasMedia) {
        if (!uiState.playback.hasMedia) {
            val lp = activity.window.attributes
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            activity.window.attributes = lp
            windowBrightness = 0.55f
            if (activity.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    val openMultipleFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    activity.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Temporary session grant still allows playback
                }
            }
            viewModel.openFiles(uris, append = appendFilesOnPick)
        }
    }

    val openFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            try {
                activity.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Best-effort persistable tree permission
            }
            viewModel.openFolder(treeUri, append = appendFolderOnPick)
        }
    }

    val openLibraryFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            try {
                activity.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Best-effort persistable tree grant
            }
            viewModel.addLibraryFolder(treeUri)
        }
    }

    val openSubtitleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { subtitleUri: Uri? ->
        if (subtitleUri != null) {
            try {
                activity.contentResolver.takePersistableUriPermission(
                    subtitleUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Session read grant is sufficient
            }
            viewModel.loadExternalSubtitle(subtitleUri)
        }
    }

    val launchOpenFiles: (Boolean) -> Unit = { append ->
        appendFilesOnPick = append
        openMultipleFilesLauncher.launch(arrayOf("video/*", "audio/*"))
    }

    val launchOpenFolder: (Boolean) -> Unit = { append ->
        appendFolderOnPick = append
        openFolderLauncher.launch(null)
    }

    val launchAddLibraryFolder: () -> Unit = {
        openLibraryFolderLauncher.launch(null)
    }

    val launchOpenSubtitle: () -> Unit = {
        openSubtitleLauncher.launch(arrayOf("*/*"))
    }

    // Sync immersive fullscreen system bars
    val isFullscreen = uiState.overlay.isFullscreen &&
        !uiState.overlay.isSettingsVisible &&
        !uiState.overlay.isAboutVisible
    LaunchedEffect(isFullscreen) {
        val window = activity.window
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (isFullscreen) {
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Keep screen awake during active video playback
    val keepScreenOn = uiState.playback.isPlaying && uiState.playback.mediaKind != MediaKind.AUDIO
    DisposableEffect(keepScreenOn) {
        if (keepScreenOn) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(uiState.playback.hasMedia) {
        focusRequester.requestFocus()
    }

    val dragAndDropTarget = remember(activity, viewModel) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) = viewModel.onDragHoverChanged(true)
            override fun onExited(event: DragAndDropEvent) = viewModel.onDragHoverChanged(false)
            override fun onEnded(event: DragAndDropEvent) = viewModel.onDragHoverChanged(false)
            override fun onDrop(event: DragAndDropEvent): Boolean {
                viewModel.onDragHoverChanged(false)
                val androidEvent = event.toAndroidDragEvent()
                val clipData = androidEvent.clipData ?: return false
                if (clipData.itemCount <= 0) return false
                val uris = (0 until clipData.itemCount).mapNotNull { i -> clipData.getItemAt(i)?.uri }
                if (uris.isEmpty()) return false
                try {
                    activity.requestDragAndDropPermissions(androidEvent)
                } catch (_: Exception) {
                    // Best-effort URI permission grant
                }
                viewModel.openFiles(uris, append = false)
                return true
            }
        }
    }

    val activeRoute = when {
        uiState.overlay.isAboutVisible -> AppRootRoute.ABOUT
        uiState.playback.hasMedia &&
            !uiState.overlay.isSettingsVisible &&
            !uiState.overlay.isPlayerMinimized &&
            uiState.playback.mediaKind == MediaKind.AUDIO -> AppRootRoute.NOW_PLAYING_AUDIO
        uiState.playback.hasMedia &&
            !uiState.overlay.isSettingsVisible &&
            !uiState.overlay.isPlayerMinimized -> AppRootRoute.PLAYER
        else -> AppRootRoute.MAIN_SHELL
    }

    val showNavigationShell = activeRoute == AppRootRoute.MAIN_SHELL
    val showMiniPlayer = showNavigationShell &&
        uiState.playback.hasMedia &&
        uiState.overlay.isPlayerMinimized
    val pagerScope = rememberCoroutineScope()
    val mainPagerState = rememberPagerState(
        initialPage = uiState.overlay.activeDockTab.ordinal,
        pageCount = { VesperDockTab.entries.size }
    )

    // Keep HorizontalPager synchronized when user taps the Glass Dock / Sidebar
    LaunchedEffect(uiState.overlay.activeDockTab, activeRoute) {
        if (activeRoute == AppRootRoute.MAIN_SHELL) {
            val targetPage = uiState.overlay.activeDockTab.ordinal
            if (mainPagerState.currentPage != targetPage) {
                mainPagerState.animateScrollToPage(
                    page = targetPage,
                    animationSpec = tween(durationMillis = VesperMotion.EmphasizedDurationMs)
                )
            }
        }
    }

    // Keep activeDockTab synchronized when user swipes left/right between Home, Library, Network, Settings
    LaunchedEffect(mainPagerState, activeRoute) {
        if (activeRoute == AppRootRoute.MAIN_SHELL) {
            snapshotFlow { mainPagerState.settledPage }
                .distinctUntilChanged()
                .collect { settled ->
                    val swipedTab = VesperDockTab.entries.getOrNull(settled) ?: return@collect
                    if (swipedTab != viewModel.uiState.value.overlay.activeDockTab) {
                        viewModel.selectDockTab(swipedTab)
                    }
                }
        }
    }

    val thumbnailPathsByUri = remember(uiState.library.mediaItems) {
        buildMap {
            uiState.library.mediaItems.forEach { item ->
                item.thumbnailPath?.let { path -> put(item.uriString, path) }
            }
        }
    }

    val onContextualOrbClick: () -> Unit = {
        when (uiState.overlay.activeDockTab) {
            VesperDockTab.HOME -> launchOpenFiles(false)
            VesperDockTab.LIBRARY -> launchAddLibraryFolder()
            VesperDockTab.NETWORK -> launchOpenFiles(false)
            VesperDockTab.SETTINGS -> launchOpenFiles(false)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .focusRequester(focusRequester)
            .focusable()
            .dragAndDropTarget(
                shouldStartDragAndDrop = { event ->
                    val mimeTypes = event.mimeTypes()
                    mimeTypes.any { mime ->
                        mime.startsWith("video/") ||
                            mime.startsWith("audio/") ||
                            mime == ClipDescription.MIMETYPE_TEXT_URILIST ||
                            mime == "*/*"
                    } || mimeTypes.isEmpty()
                },
                target = dragAndDropTarget
            )
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (activeRoute != AppRootRoute.PLAYER || uiState.overlay.isScreenLocked) {
                    return@onPreviewKeyEvent false
                }

                when (keyEvent.key) {
                    Key.Spacebar -> {
                        viewModel.togglePlayPause()
                        true
                    }
                    Key.DirectionLeft -> {
                        viewModel.skipBackward()
                        true
                    }
                    Key.DirectionRight -> {
                        viewModel.skipForward()
                        true
                    }
                    Key.DirectionUp -> {
                        viewModel.adjustVolumeStep(0.05f)
                        true
                    }
                    Key.DirectionDown -> {
                        viewModel.adjustVolumeStep(-0.05f)
                        true
                    }
                    Key.F -> {
                        viewModel.toggleFullscreen()
                        true
                    }
                    Key.Escape -> {
                        if (uiState.overlay.isFullscreen) {
                            viewModel.exitFullscreen()
                        } else {
                            viewModel.closeMedia()
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        val useLeftSidebar = maxWidth >= 720.dp
        val expandLeftSidebar = maxWidth >= 960.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showNavigationShell && useLeftSidebar) {
                VesperGlassSidebar(
                    activeTab = uiState.overlay.activeDockTab,
                    expanded = expandLeftSidebar,
                    onSelectTab = viewModel::selectDockTab,
                    onActionOrbClick = onContextualOrbClick
                )
            }

            val shellBackdropState = rememberVesperBackdropState()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
                AnimatedContent(
                    targetState = activeRoute,
                    modifier = Modifier
                        .fillMaxSize()
                        .vesperBackdropSource(shellBackdropState),
                    transitionSpec = {
                        fadeIn(tween(VesperMotion.EmphasizedDurationMs)) togetherWith
                            fadeOut(tween(VesperMotion.StandardDurationMs))
                    },
                    label = "app_root_transition"
                ) { route ->
                    when (route) {
                        AppRootRoute.MAIN_SHELL -> HorizontalPager(
                            state = mainPagerState,
                            beyondViewportPageCount = 1,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (VesperDockTab.entries[page]) {
                                VesperDockTab.HOME -> WelcomeScreen(
                                    isDragHovering = uiState.overlay.isDragHovering,
                                    recentMedia = uiState.recentMedia,
                                    folders = uiState.library.folders,
                                    libraryMedia = uiState.library.mediaItems,
                                    isScanningLibrary = uiState.library.isScanning,
                                    themeMode = uiState.preferences.themeMode,
                                    onOpenFilesClick = { launchOpenFiles(false) },
                                    onAddFolderClick = launchAddLibraryFolder,
                                    onAutoScanStorageClick = requestAutoScanStorage,
                                    onRescanFoldersClick = viewModel::rescanLibrary,
                                    onOpenFolderClick = viewModel::openFolderFromHome,
                                    onOpenRecentClick = viewModel::openRecentItem,
                                    onRemoveRecentClick = viewModel::removeRecentItem,
                                    onClearRecentsClick = viewModel::clearRecentHistory,
                                    onCycleThemeClick = viewModel::cycleThemeMode,
                                    thumbnailPathsByUri = thumbnailPathsByUri,
                                    statusMessage = uiState.library.statusMessage,
                                    onDismissStatus = viewModel::dismissLibraryStatus,
                                    hasLeftSidebar = useLeftSidebar,
                                    hasMiniPlayer = showMiniPlayer
                                )

                                VesperDockTab.LIBRARY -> LibraryScreen(
                                    folders = uiState.library.folders,
                                    mediaItems = uiState.library.mediaItems,
                                    activeTab = uiState.library.activeTab,
                                    viewMode = uiState.library.viewMode,
                                    selectedFolderUri = uiState.library.selectedFolderUri,
                                    searchQuery = uiState.library.searchQuery,
                                    qualityFilter = uiState.library.qualityFilter,
                                    sortOrder = uiState.library.sortOrder,
                                    isScanning = uiState.library.isScanning,
                                    scanProgress = uiState.library.scanProgress,
                                    errorMessage = uiState.library.errorMessage,
                                    statusMessage = uiState.library.statusMessage,
                                    onTabChange = viewModel::setLibraryTab,
                                    onToggleViewMode = viewModel::toggleLibraryViewMode,
                                    onSelectFolder = viewModel::selectLibraryFolder,
                                    onSearchQueryChange = viewModel::setLibrarySearchQuery,
                                    onQualityFilterChange = viewModel::setLibraryQualityFilter,
                                    onSortOrderChange = viewModel::setLibrarySortOrder,
                                    onAddFolderClick = launchAddLibraryFolder,
                                    onAutoScanStorageClick = requestAutoScanStorage,
                                    onRemoveFolderClick = viewModel::removeLibraryFolder,
                                    onRescanClick = viewModel::rescanLibrary,
                                    onPlayLibraryItem = viewModel::playLibraryItem,
                                    onAddToPlaylist = viewModel::addLibraryItemToPlaylist,
                                    onDeleteMediaItem = viewModel::deleteLibraryMediaItem,
                                    onDismissStatus = viewModel::dismissLibraryStatus,
                                    hasLeftSidebar = useLeftSidebar,
                                    hasMiniPlayer = showMiniPlayer,
                                    isActivePage = uiState.overlay.activeDockTab == VesperDockTab.LIBRARY
                                )

                                VesperDockTab.NETWORK -> NetworkScreen(
                                    streamHistory = uiState.streamHistory,
                                    onPlayUrl = viewModel::openStreamUrl,
                                    onRemoveUrl = viewModel::removeStreamHistory,
                                    onClearHistory = viewModel::clearStreamHistory,
                                    isOffline = uiState.playback.isOffline,
                                    hasLeftSidebar = useLeftSidebar,
                                    hasMiniPlayer = showMiniPlayer
                                )

                                VesperDockTab.SETTINGS -> {
                                    LaunchedEffect(uiState.overlay.activeDockTab) {
                                        if (uiState.overlay.activeDockTab == VesperDockTab.SETTINGS) {
                                            viewModel.refreshStorageStats()
                                        }
                                    }
                                    SettingsScreen(
                                        preferences = uiState.preferences,
                                        onBack = {
                                            viewModel.closeSettings()
                                            pagerScope.launch {
                                                mainPagerState.animateScrollToPage(VesperDockTab.HOME.ordinal)
                                            }
                                        },
                                        onDefaultSpeedChange = viewModel::setDefaultSpeed,
                                        onSkipSecondsChange = viewModel::setSkipSeconds,
                                        onResumeEnabledChange = viewModel::setResumeEnabled,
                                        onBackgroundAudioEnabledChange = viewModel::setBackgroundAudioEnabled,
                                        onAutoPipEnabledChange = viewModel::setAutoPipEnabled,
                                        onSubtitleStyleChange = viewModel::setSubtitleStyle,
                                        onSubtitleColorChange = viewModel::setSubtitleColor,
                                        onSubtitleFontSizeChange = viewModel::setSubtitleFontSizeSp,
                                        onGestureBrightnessVolumeChange = viewModel::setGestureBrightnessVolumeEnabled,
                                        onGestureHorizontalSeekChange = viewModel::setGestureHorizontalSeekEnabled,
                                        onGestureDoubleTapSeekChange = viewModel::setGestureDoubleTapSeekEnabled,
                                        onGesturePinchZoomChange = viewModel::setGesturePinchZoomEnabled,
                                        onGestureLongPress2xChange = viewModel::setGestureLongPress2xEnabled,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onAccentOptionChange = viewModel::setAccentOption,
                                        storageSummary = com.example.ui.screens.SettingsStorageSummary(
                                            thumbnailCacheBytes = uiState.overlay.thumbnailCacheBytes,
                                            indexedFolderCount = uiState.library.folders.size,
                                            indexedItemCount = uiState.library.mediaItems.size,
                                            watchHistoryCount = uiState.recentMedia.size,
                                            streamHistoryCount = uiState.streamHistory.size
                                        ),
                                        onClearThumbnailCache = viewModel::clearThumbnailCache,
                                        onClearWatchHistory = viewModel::clearWatchHistoryFromSettings,
                                        onClearStreamHistory = viewModel::clearStreamHistoryFromSettings,
                                        storageStatusMessage = uiState.overlay.storageStatusMessage,
                                        onDismissStorageStatus = viewModel::dismissStorageStatus,
                                        isPipSupported = isPipSupported,
                                        onOpenAbout = viewModel::openAbout,
                                        showBackButton = false,
                                        handleBack = uiState.overlay.activeDockTab == VesperDockTab.SETTINGS,
                                        hasMiniPlayer = showMiniPlayer
                                    )
                                }
                            }
                        }

                        AppRootRoute.ABOUT -> AboutScreen(
                            onBack = viewModel::closeAbout
                        )

                        AppRootRoute.NOW_PLAYING_AUDIO -> NowPlayingAudioScreen(
                            uiState = uiState,
                            cachedThumbnailPath = uiState.playback.mediaUri?.toString()?.let { thumbnailPathsByUri[it] },
                            onMinimize = viewModel::minimizePlayer,
                            onCloseMedia = viewModel::closeMedia,
                            onStop = viewModel::stopPlayback,
                            onPlayPause = viewModel::togglePlayPause,
                            onPreviousTrack = viewModel::previousTrack,
                            onNextTrack = viewModel::nextTrack,
                            onSeek = viewModel::seekTo,
                            onScrubbingChanged = viewModel::onScrubbingChanged,
                            onToggleRemainingTime = viewModel::toggleRemainingTimeDisplay,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onAppendFiles = { launchOpenFiles(true) },
                            onAppendFolder = { launchOpenFolder(true) },
                            onTogglePlaylist = viewModel::togglePlaylist,
                            onDismissPlaylist = viewModel::dismissPlaylist,
                            onPlayPlaylistIndex = viewModel::playPlaylistIndex,
                            onReorderPlaylistItem = viewModel::reorderPlaylistItem,
                            onRemovePlaylistItem = viewModel::removePlaylistItem,
                            onOpenSheet = viewModel::openSheet,
                            onDismissSheet = viewModel::dismissSheet,
                            onLoadSubtitleFile = launchOpenSubtitle,
                            onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
                            onDisableSubtitles = viewModel::disableSubtitles,
                            onSubtitleSizeChange = viewModel::setSubtitleFontSizeSp,
                            onSubtitleColorChange = viewModel::setSubtitleColor,
                            onSelectAudioTrack = viewModel::selectAudioTrack,
                            onSelectSpeed = viewModel::setPlaybackSpeed,
                            onToggleQuickSettings = viewModel::toggleQuickSettings,
                            onDismissQuickSettings = viewModel::dismissQuickSettings,
                            onSubtitleDelayChange = viewModel::setSubtitleDelayMs,
                            onAudioDelayChange = viewModel::setAudioDelayMs,
                            onEqualizerEnabledChange = viewModel::setEqualizerEnabled,
                            onSelectEqualizerPreset = viewModel::selectEqualizerPreset,
                            onEqualizerBandChange = viewModel::setEqualizerBandLevel,
                            onSelectSleepTimer = viewModel::setSleepTimer,
                            onSetAbPointA = viewModel::setAbRepeatPointA,
                            onSetAbPointB = viewModel::setAbRepeatPointB,
                            onClearAbRepeat = viewModel::clearAbRepeat
                        )

                        AppRootRoute.PLAYER -> PlayerScreen(
                            player = viewModel.player,
                            uiState = uiState,
                            isPipSupported = isPipSupported,
                            currentBrightness = windowBrightness,
                            onPlayPause = viewModel::togglePlayPause,
                            onStop = viewModel::stopPlayback,
                            onPreviousTrack = viewModel::previousTrack,
                            onNextTrack = viewModel::nextTrack,
                            onSeek = viewModel::seekTo,
                            onScrubbingChanged = viewModel::onScrubbingChanged,
                            onSkipBack = viewModel::skipBackward,
                            onSkipForward = viewModel::skipForward,
                            onVolumeChange = { v -> viewModel.setVolume(v, showHud = false) },
                            onVolumeGestureChange = { v -> viewModel.setVolume(v, showHud = true) },
                            onBrightnessGestureChange = { b ->
                                windowBrightness = b
                                val lp = activity.window.attributes
                                lp.screenBrightness = b.coerceIn(0.05f, 1f)
                                activity.window.attributes = lp
                                viewModel.onBrightnessGestureChanged(b)
                            },
                            onSeekGesturePreview = viewModel::onSeekGesturePreview,
                            onSeekGestureCommitted = viewModel::onSeekGestureCommitted,
                            onSeekGestureCancelled = viewModel::onSeekGestureCancelled,
                            onZoomGestureChange = viewModel::onZoomGestureChanged,
                            onToggleMute = viewModel::toggleMute,
                            onToggleFullscreen = viewModel::toggleFullscreen,
                            onExitFullscreen = viewModel::exitFullscreen,
                            onToggleOrientation = {
                                val isLandscape = activity.resources.configuration.orientation ==
                                    Configuration.ORIENTATION_LANDSCAPE
                                activity.requestedOrientation = if (isLandscape) {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                            },
                            onToggleRemainingTime = viewModel::toggleRemainingTimeDisplay,
                            onLongPressSpeedStart = viewModel::startLongPressSpeedBoost,
                            onLongPressSpeedEnd = viewModel::endLongPressSpeedBoost,
                            onEnterPip = onRequestEnterPip,
                            onToggleScreenLock = viewModel::toggleScreenLock,
                            onVideoBoundsChanged = onVideoBoundsChanged,
                            onOpenFiles = { launchOpenFiles(false) },
                            onAppendFiles = { launchOpenFiles(true) },
                            onAppendFolder = { launchOpenFolder(true) },
                            onCloseMedia = viewModel::closeMedia,
                            onRetry = viewModel::retry,
                            onTogglePlaylist = viewModel::togglePlaylist,
                            onDismissPlaylist = viewModel::dismissPlaylist,
                            onPlayPlaylistIndex = viewModel::playPlaylistIndex,
                            onReorderPlaylistItem = viewModel::reorderPlaylistItem,
                            onRemovePlaylistItem = viewModel::removePlaylistItem,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onOpenSheet = viewModel::openSheet,
                            onDismissSheet = viewModel::dismissSheet,
                            onLoadSubtitleFile = launchOpenSubtitle,
                            onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
                            onDisableSubtitles = viewModel::disableSubtitles,
                            onSubtitleSizeChange = viewModel::setSubtitleFontSizeSp,
                            onSubtitleColorChange = viewModel::setSubtitleColor,
                            onSelectAudioTrack = viewModel::selectAudioTrack,
                            onSelectSpeed = viewModel::setPlaybackSpeed,
                            onCycleAspectRatio = viewModel::cycleAspectRatioMode,
                            onToggleQuickSettings = viewModel::toggleQuickSettings,
                            onDismissQuickSettings = viewModel::dismissQuickSettings,
                            onSubtitleDelayChange = viewModel::setSubtitleDelayMs,
                            onAudioDelayChange = viewModel::setAudioDelayMs,
                            onEqualizerEnabledChange = viewModel::setEqualizerEnabled,
                            onSelectEqualizerPreset = viewModel::selectEqualizerPreset,
                            onEqualizerBandChange = viewModel::setEqualizerBandLevel,
                            onSelectSleepTimer = viewModel::setSleepTimer,
                            onSetAbPointA = viewModel::setAbRepeatPointA,
                            onSetAbPointB = viewModel::setAbRepeatPointB,
                            onClearAbRepeat = viewModel::clearAbRepeat,
                            onSurfaceTap = viewModel::onVideoSurfaceTap,
                            onPointerMovement = viewModel::onPointerMovement,
                            onHoverControlsChanged = viewModel::onControlsHoverChanged
                        )
                    }
                }

                // Floating Mini Player (Screen 9) + iOS 27 Liquid Glass Bottom Dock stacked cleanly at bottom
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showMiniPlayer,
                        enter = fadeIn(tween(VesperMotion.StandardDurationMs)) +
                            slideInVertically(tween(VesperMotion.StandardDurationMs)) { it / 2 },
                        exit = fadeOut(tween(VesperMotion.FastDurationMs)) +
                            slideOutVertically(tween(VesperMotion.FastDurationMs)) { it / 2 }
                    ) {
                        VesperMiniPlayerBar(
                            playback = uiState.playback,
                            cachedThumbnailPath = uiState.playback.mediaUri?.toString()?.let { thumbnailPathsByUri[it] },
                            onExpand = viewModel::expandMiniPlayer,
                            onPlayPause = viewModel::togglePlayPause,
                            onNextTrack = viewModel::nextTrack,
                            onClose = viewModel::closeMedia,
                            backdropState = shellBackdropState,
                            modifier = Modifier
                                .padding(horizontal = VesperTheme.spacing.screenMargin)
                                .then(
                                    if (useLeftSidebar) {
                                        Modifier
                                            .navigationBarsPadding()
                                            .padding(bottom = VesperTheme.spacing.screenMargin)
                                    } else {
                                        Modifier.padding(bottom = 2.dp)
                                    }
                                )
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showNavigationShell && !useLeftSidebar,
                        enter = fadeIn(tween(VesperMotion.StandardDurationMs)) +
                            slideInVertically(tween(VesperMotion.StandardDurationMs)) { it / 2 },
                        exit = fadeOut(tween(VesperMotion.FastDurationMs)) +
                            slideOutVertically(tween(VesperMotion.FastDurationMs)) { it / 2 }
                    ) {
                        VesperGlassDock(
                            activeTab = uiState.overlay.activeDockTab,
                            onSelectTab = viewModel::selectDockTab,
                            onActionOrbClick = onContextualOrbClick,
                            backdropState = shellBackdropState
                        )
                    }
                }
            }
        }

        // First-run permissions & two-option setup (Auto Scan Storage vs Choose Folder — shown once on fresh install)
        val showFirstRunOnboarding = uiState.preferencesLoaded &&
            !uiState.preferences.hasCompletedOnboarding &&
            uiState.library.folders.isEmpty() &&
            !uiState.playback.hasMedia

        if (showFirstRunOnboarding) {
            FirstRunPermissionsSheet(
                showNotificationRow = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                notificationsGranted = notificationsGranted,
                onRequestNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        requestedNotificationPermission = true
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onAutoScanStorage = requestAutoScanStorage,
                onChooseFolder = {
                    viewModel.completeOnboarding()
                    launchAddLibraryFolder()
                },
                onDismiss = viewModel::completeOnboarding
            )
        }
    }
}
