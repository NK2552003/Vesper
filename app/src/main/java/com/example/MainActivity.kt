package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.ClipDescription
import android.content.ContentValues
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Rational
import android.view.OrientationEventListener
import android.view.PixelCopy
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import com.example.data.LibraryMediaFilter
import com.example.data.MoreContentRepository
import com.example.playback.MediaKind
import com.example.playback.isNetworkUri
import com.example.ui.MusicDetailDestination
import com.example.ui.PlayerViewModel
import com.example.widget.VesperMediaWidgetProvider
import com.example.ui.components.FirstRunPermissionsSheet
import com.example.ui.components.VesperDockTab
import com.example.ui.components.VesperGlassDock
import com.example.ui.components.VesperGlassSidebar
import com.example.ui.components.VesperLaunchAnimationOverlay
import com.example.ui.components.VesperLaunchSplashState
import com.example.ui.components.VesperMiniPlayerBar
import com.example.ui.components.VesperUndoBanner
import com.example.ui.components.WifiTransferDialog
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.LockScreenLyricsActivity
import com.example.ui.screens.MusicBrowseScreen
import com.example.ui.screens.MusicDetailOverlayHost
import com.example.ui.screens.MusicLibraryHubScreen
import com.example.ui.screens.MusicSearchScreen
import com.example.ui.screens.NowPlayingAudioScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SongActionModalHost
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.rememberSongActionModalState
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class AppRootRoute {
    MAIN_SHELL,
    SETTINGS,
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
                    onRequestEnterPip = { enterVideoPictureInPicture() },
                    onCaptureScreenshot = { captureVideoScreenshot() }
                )
            }
        }

        // Zero-Flash Boot Gate: hold splash draw until preferences, Room library, and initial session restore finish
        val contentView: View = findViewById(android.R.id.content)
        val bootStartMs = SystemClock.elapsedRealtime()
        contentView.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val state = playerViewModel.uiState.value
                val ready = (state.preferencesLoaded && state.library.isLibraryLoaded && state.isInitialRestoreComplete) ||
                    (SystemClock.elapsedRealtime() - bootStartMs >= 450L)
                if (ready) {
                    contentView.viewTreeObserver.removeOnPreDrawListener(this)
                }
                return ready
            }
        })
    }

    internal fun captureVideoScreenshot() {
        val rect = videoSourceRect
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || rect == null || rect.width() <= 0 || rect.height() <= 0) {
            playerViewModel.showTransientStatus(getString(R.string.screenshot_failed_message))
            return
        }
        val bitmap = try {
            Bitmap.createBitmap(rect.width(), rect.height(), Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            playerViewModel.showTransientStatus(getString(R.string.screenshot_failed_message))
            return
        }
        try {
            PixelCopy.request(
                window,
                rect,
                bitmap,
                { copyResult ->
                    if (copyResult == PixelCopy.SUCCESS) {
                        saveBitmapToGallery(bitmap)
                    } else {
                        bitmap.recycle()
                        playerViewModel.showTransientStatus(getString(R.string.screenshot_failed_message))
                    }
                },
                Handler(Looper.getMainLooper())
            )
        } catch (_: Throwable) {
            bitmap.recycle()
            playerViewModel.showTransientStatus(getString(R.string.screenshot_failed_message))
        }
    }

    private fun saveBitmapToGallery(bitmap: Bitmap) {
        val fileName = "Vesper_${System.currentTimeMillis()}.png"
        val resolver = contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Vesper")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            bitmap.recycle()
            playerViewModel.showTransientStatus(getString(R.string.screenshot_failed_message))
            return
        }
        val saved = runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            } ?: false
        }.getOrDefault(false)
        bitmap.recycle()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            runCatching { resolver.update(uri, values, null, null) }
        }
        playerViewModel.showTransientStatus(
            getString(if (saved) R.string.screenshot_saved_message else R.string.screenshot_failed_message)
        )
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
            VesperMediaWidgetProvider.ACTION_WIDGET_SHUFFLE_MUSIC -> {
                playerViewModel.shuffleAllMusic()
            }
            VesperMediaWidgetProvider.ACTION_WIDGET_OPEN_LOVED -> {
                playerViewModel.playFavorites()
            }
            VesperMediaWidgetProvider.ACTION_WIDGET_OPEN_VIDEOS -> {
                playerViewModel.selectDockTab(VesperDockTab.HOME)
                playerViewModel.setHomeMediaFilter(LibraryMediaFilter.VIDEO)
            }
            VesperMediaWidgetProvider.ACTION_NEXT -> {
                playerViewModel.nextTrack()
            }
            VesperMediaWidgetProvider.ACTION_PREV -> {
                playerViewModel.previousTrack()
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
    onRequestEnterPip: () -> Unit,
    onCaptureScreenshot: () -> Unit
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

    val openLyricsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { lyricsUri: Uri? ->
        if (lyricsUri != null) {
            try {
                activity.contentResolver.takePersistableUriPermission(
                    lyricsUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Session read grant is sufficient
            }
            viewModel.loadExternalLyrics(lyricsUri)
        }
    }

    val launchOpenFiles: (Boolean) -> Unit = { append ->
        appendFilesOnPick = append
        // Support any local media file / container extension
        openMultipleFilesLauncher.launch(arrayOf("*/*"))
    }

    val launchOpenFolder: (Boolean) -> Unit = { append ->
        appendFolderOnPick = append
        openFolderLauncher.launch(null)
    }

    val launchOpenSubtitle: () -> Unit = {
        openSubtitleLauncher.launch(arrayOf("*/*"))
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { targetUri: Uri? ->
        if (targetUri != null) {
            viewModel.exportBackupJsonToUri(targetUri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { sourceUri: Uri? ->
        if (sourceUri != null) {
            viewModel.importBackupJsonFromUri(sourceUri)
        }
    }

    var showWifiTransferDialog by remember { mutableStateOf(false) }

    val launchOpenLyrics: () -> Unit = {
        openLyricsLauncher.launch(arrayOf("*/*"))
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

    // Keep screen awake ONLY during active visible video playback
    val keepScreenOn = uiState.playback.isPlaying &&
        uiState.playback.mediaKind != MediaKind.AUDIO &&
        !uiState.overlay.isPlayerMinimized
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

    val musicTracks by viewModel.musicTracks.collectAsStateWithLifecycle()
    val musicArtists by viewModel.musicArtists.collectAsStateWithLifecycle()
    val musicAlbums by viewModel.musicAlbums.collectAsStateWithLifecycle()
    val musicGenres by viewModel.musicGenres.collectAsStateWithLifecycle()
    val musicPlaylists by viewModel.musicPlaylists.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val hiddenFolderKeys by viewModel.hiddenFolderKeys.collectAsStateWithLifecycle()
    val musicDetailStack by viewModel.musicDetailStack.collectAsStateWithLifecycle()
    val undoBanner by viewModel.undoBanner.collectAsStateWithLifecycle()
    val podcastShows by viewModel.podcastShows.collectAsStateWithLifecycle()
    val podcastEpisodes by viewModel.podcastEpisodes.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val lyricsCache by viewModel.lyricsCache.collectAsStateWithLifecycle()
    val detectedAudiobookCount = remember(musicTracks) {
        MoreContentRepository.detectAudiobooks(musicTracks).size
    }
    val songActionModalState = rememberSongActionModalState()

    val activeRoute = when {
        uiState.overlay.isAboutVisible -> AppRootRoute.ABOUT
        uiState.overlay.isSettingsVisible -> AppRootRoute.SETTINGS
        uiState.playback.hasMedia &&
            !uiState.overlay.isPlayerMinimized &&
            uiState.playback.mediaKind == MediaKind.AUDIO -> AppRootRoute.NOW_PLAYING_AUDIO
        uiState.playback.hasMedia &&
            !uiState.overlay.isPlayerMinimized -> AppRootRoute.PLAYER
        else -> AppRootRoute.MAIN_SHELL
    }

    // Real Auto-Rotation Sensor Detection (Issue 11) with hysteresis & system auto-rotate respect
    var manualOrientationOverride by remember { mutableStateOf<Int?>(null) }
    val autoRotateActive = activeRoute == AppRootRoute.PLAYER &&
        uiState.preferences.autoRotateVideoEnabled &&
        !uiState.overlay.isScreenLocked &&
        !uiState.overlay.isInPipMode

    DisposableEffect(activity, autoRotateActive) {
        if (!autoRotateActive) {
            onDispose { }
        } else {
            val listener = object : OrientationEventListener(activity) {
                private var lastBandOrientation: Int = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

                override fun onOrientationChanged(orientation: Int) {
                    if (orientation == ORIENTATION_UNKNOWN) return
                    val systemAutoRotate = runCatching {
                        Settings.System.getInt(
                            activity.contentResolver,
                            Settings.System.ACCELEROMETER_ROTATION,
                            1
                        ) == 1
                    }.getOrDefault(true)
                    if (!systemAutoRotate) return

                    val targetOrientation = when (orientation) {
                        in 65..115 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                        in 245..295 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        in 0..25, in 335..360 -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        else -> return
                    }

                    // If user manually rotated, release override only once device tilts into the manual target band
                    val manual = manualOrientationOverride
                    if (manual != null) {
                        val matchesManual = (manual == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE &&
                            (targetOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ||
                                targetOrientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE)) ||
                            (manual == ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT &&
                                targetOrientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)
                        if (!matchesManual) return
                        manualOrientationOverride = null
                    }

                    if (targetOrientation != lastBandOrientation && activity.requestedOrientation != targetOrientation) {
                        lastBandOrientation = targetOrientation
                        activity.requestedOrientation = targetOrientation
                    }
                }
            }
            if (listener.canDetectOrientation()) {
                listener.enable()
            }
            onDispose { listener.disable() }
        }
    }

    val isCurrentFavorite = uiState.playback.mediaUri?.toString()?.let { it in uiState.favoriteUris } ?: false

    val showNavigationShell = activeRoute == AppRootRoute.MAIN_SHELL
    val showMiniPlayer = showNavigationShell &&
        uiState.playback.hasMedia &&
        uiState.overlay.isPlayerMinimized
    val pagerScope = rememberCoroutineScope()
    val mainPagerState = rememberPagerState(
        initialPage = uiState.overlay.activeDockTab.ordinal,
        pageCount = { VesperDockTab.entries.size }
    )
    var isProgrammaticTabSwitch by remember { mutableStateOf(false) }

    // Keep HorizontalPager synchronized cleanly when user taps the Glass Dock / Sidebar:
    // - Adjacent tabs animate smoothly with FastOutSlowInEasing
    // - Non-adjacent jumps (e.g., Home <-> Settings) switch instantaneously so the middle tab never flashes!
    LaunchedEffect(uiState.overlay.activeDockTab, activeRoute) {
        if (activeRoute == AppRootRoute.MAIN_SHELL) {
            val targetPage = uiState.overlay.activeDockTab.ordinal
            if (mainPagerState.currentPage != targetPage) {
                isProgrammaticTabSwitch = true
                try {
                    if (kotlin.math.abs(mainPagerState.currentPage - targetPage) > 1) {
                        mainPagerState.scrollToPage(targetPage)
                    } else {
                        mainPagerState.animateScrollToPage(
                            page = targetPage,
                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                        )
                    }
                } finally {
                    isProgrammaticTabSwitch = false
                }
            }
        }
    }

    // Keep activeDockTab synchronized ONLY after manual user swipes settle (never fights dock clicks!)
    LaunchedEffect(mainPagerState, activeRoute) {
        if (activeRoute == AppRootRoute.MAIN_SHELL) {
            snapshotFlow { mainPagerState.settledPage to mainPagerState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { (settled, scrolling) ->
                    if (!scrolling && !isProgrammaticTabSwitch) {
                        val swipedTab = VesperDockTab.entries.getOrNull(settled) ?: return@collect
                        if (swipedTab != viewModel.uiState.value.overlay.activeDockTab) {
                            viewModel.selectDockTab(swipedTab)
                        }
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
            VesperDockTab.BROWSE -> launchOpenFiles(false)
            VesperDockTab.LIBRARY -> launchOpenFiles(false)
            VesperDockTab.SEARCH -> launchOpenFiles(false)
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
                    onActionOrbClick = onContextualOrbClick,
                    onOpenSettings = viewModel::openSettings
                )
            }

            val shellBackdropState = rememberVesperBackdropState()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
                // Base Layer: MAIN_SHELL stays permanently mounted with all 4 tabs pre-warmed (preserves scroll positions!)
                HorizontalPager(
                    state = mainPagerState,
                    beyondViewportPageCount = 3,
                    userScrollEnabled = showNavigationShell &&
                        uiState.library.selectedFolderUri == null &&
                        musicDetailStack.isEmpty(),
                    modifier = Modifier
                        .fillMaxSize()
                        .vesperBackdropSource(shellBackdropState)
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
                            onAutoScanStorageClick = requestAutoScanStorage,
                            onRescanFoldersClick = viewModel::rescanLibrary,
                            onOpenFolderClick = viewModel::openFolderFromHome,
                            onOpenRecentClick = viewModel::openRecentItem,
                            onRemoveRecentClick = viewModel::removeRecentItem,
                            onClearRecentsClick = viewModel::clearRecentHistory,
                            onCycleThemeClick = viewModel::cycleThemeMode,
                            selectedFolderUri = uiState.library.selectedFolderUri,
                            viewMode = uiState.library.viewMode,
                            searchQuery = uiState.library.searchQuery,
                            qualityFilter = uiState.library.qualityFilter,
                            sortOrder = uiState.library.sortOrder,
                            scanProgress = uiState.library.scanProgress,
                            onSelectFolder = viewModel::selectLibraryFolder,
                            onNavigateFolderUp = viewModel::navigateFolderUp,
                            onToggleViewMode = viewModel::toggleLibraryViewMode,
                            onSelectViewMode = viewModel::setLibraryViewMode,
                            onSearchQueryChange = viewModel::setLibrarySearchQuery,
                            onQualityFilterChange = viewModel::setLibraryQualityFilter,
                            onSortOrderChange = viewModel::setLibrarySortOrder,
                            onPlayLibraryItem = viewModel::playLibraryItem,
                            onPlayNextItem = viewModel::playNextLibraryItem,
                            onAddToPlaylist = viewModel::addLibraryItemToPlaylist,
                            onDeleteMediaItem = viewModel::deleteLibraryMediaItem,
                            thumbnailPathsByUri = thumbnailPathsByUri,
                            statusMessage = uiState.library.statusMessage,
                            onDismissStatus = viewModel::dismissLibraryStatus,
                            hasLeftSidebar = useLeftSidebar,
                            hasMiniPlayer = showMiniPlayer,
                            isActivePage = showNavigationShell &&
                                musicDetailStack.isEmpty() &&
                                uiState.overlay.activeDockTab == VesperDockTab.HOME,
                            homeMediaFilter = uiState.preferences.homeMediaFilter,
                            onHomeMediaFilterChange = viewModel::setHomeMediaFilter,
                            favorites = uiState.favorites,
                            favoriteUris = uiState.favoriteUris,
                            onToggleFavoriteItem = viewModel::toggleFavoriteForLibraryItem,
                            onPlayFavoritesClick = viewModel::playFavorites,
                            onShuffleMusicClick = viewModel::shuffleAllMusic,
                            isLibraryLoaded = uiState.library.isLibraryLoaded,
                            onOpenSettingsClick = viewModel::openSettings,
                            musicTracks = musicTracks,
                            musicArtists = musicArtists,
                            homeSectionOrder = uiState.preferences.homeSectionOrder,
                            onPlayMusicTracks = viewModel::playTracks,
                            onOpenArtist = { viewModel.openMusicDetail(MusicDetailDestination.Artist(it)) },
                            onUpdateHomeSectionOrder = viewModel::setHomeSectionOrder
                        )

                        VesperDockTab.BROWSE -> MusicBrowseScreen(
                            tracks = musicTracks,
                            albums = musicAlbums,
                            genres = musicGenres,
                            currentPlayingUri = uiState.playback.mediaUri?.toString(),
                            streamHistory = uiState.streamHistory,
                            isOffline = uiState.playback.isOffline,
                            isLibraryLoaded = uiState.library.isLibraryLoaded,
                            hasLeftSidebar = useLeftSidebar,
                            hasMiniPlayer = showMiniPlayer,
                            onPlayTracks = viewModel::playTracks,
                            onOpenAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(it)) },
                            onOpenGenre = { viewModel.openMusicDetail(MusicDetailDestination.Genre(it)) },
                            onTrackMoreClick = { songActionModalState.openForTrack(it) },
                            onAutoScanStorage = requestAutoScanStorage,
                            onPlayStreamUrl = viewModel::openStreamUrl,
                            onRemoveStreamUrl = viewModel::removeStreamHistory,
                            onClearStreamHistory = viewModel::clearStreamHistory,
                            onOpenSettings = viewModel::openSettings,
                            podcastShowCount = podcastShows.size,
                            radioStationCount = radioStations.size,
                            audiobookCount = detectedAudiobookCount,
                            onOpenPodcasts = { viewModel.openMusicDetail(MusicDetailDestination.Podcasts) },
                            onOpenRadio = { viewModel.openMusicDetail(MusicDetailDestination.Radio) },
                            onOpenAudiobooks = { viewModel.openMusicDetail(MusicDetailDestination.Audiobooks) }
                        )

                        VesperDockTab.LIBRARY -> MusicLibraryHubScreen(
                            tracks = musicTracks,
                            artists = musicArtists,
                            albums = musicAlbums,
                            genres = musicGenres,
                            playlists = musicPlaylists,
                            folders = uiState.library.folders,
                            recentMedia = uiState.recentMedia,
                            isLibraryLoaded = uiState.library.isLibraryLoaded,
                            hasLeftSidebar = useLeftSidebar,
                            hasMiniPlayer = showMiniPlayer,
                            onOpenSection = { section ->
                                viewModel.openMusicDetail(MusicDetailDestination.LibrarySection(section))
                            },
                            onOpenAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(it)) },
                            onCreatePlaylist = { name, desc -> viewModel.createPlaylist(name, desc) },
                            onAutoScanStorage = requestAutoScanStorage,
                            onOpenSettings = viewModel::openSettings,
                            onOpenStats = { viewModel.openMusicDetail(MusicDetailDestination.Stats) },
                            onOpenDuplicateFinder = { viewModel.openMusicDetail(MusicDetailDestination.DuplicateFinder) },
                            onOpenPrivateVault = { viewModel.openMusicDetail(MusicDetailDestination.PrivateVault) },
                            onOpenWifiTransfer = { showWifiTransferDialog = true }
                        )

                        VesperDockTab.SEARCH -> MusicSearchScreen(
                            tracks = musicTracks,
                            artists = musicArtists,
                            albums = musicAlbums,
                            playlists = musicPlaylists,
                            genres = musicGenres,
                            libraryMedia = uiState.library.mediaItems,
                            recentSearches = recentSearches,
                            currentPlayingUri = uiState.playback.mediaUri?.toString(),
                            hasLeftSidebar = useLeftSidebar,
                            hasMiniPlayer = showMiniPlayer,
                            onPlayTracks = viewModel::playTracks,
                            onPlayLibraryVideo = viewModel::playLibraryItem,
                            onOpenAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(it)) },
                            onOpenArtist = { viewModel.openMusicDetail(MusicDetailDestination.Artist(it)) },
                            onOpenPlaylist = { viewModel.openMusicDetail(MusicDetailDestination.Playlist(it)) },
                            onOpenGenre = { viewModel.openMusicDetail(MusicDetailDestination.Genre(it)) },
                            onTrackMoreClick = { songActionModalState.openForTrack(it) },
                            onRecordSearch = viewModel::recordRecentSearch,
                            onDeleteRecentSearch = viewModel::deleteRecentSearch,
                            onClearRecentSearches = viewModel::clearRecentSearches,
                            onOpenSettings = viewModel::openSettings,
                            lyricsCache = lyricsCache,
                            podcastEpisodes = podcastEpisodes,
                            radioStations = radioStations,
                            onPlayPodcastEpisode = viewModel::playPodcastEpisode,
                            onPlayRadioStation = viewModel::playRadioStation
                        )
                    }
                }

                // Detail Overlay Layer (Library Sections, Album, Artist, Playlist, Genre) above tabs
                val activeMusicDetail = musicDetailStack.lastOrNull()
                if (showNavigationShell && activeMusicDetail != null) {
                    MusicDetailOverlayHost(
                        destination = activeMusicDetail,
                        viewModel = viewModel,
                        tracks = musicTracks,
                        artists = musicArtists,
                        albums = musicAlbums,
                        genres = musicGenres,
                        playlists = musicPlaylists,
                        folders = uiState.library.folders,
                        hiddenFolderKeys = hiddenFolderKeys,
                        recentMedia = uiState.recentMedia,
                        currentPlayingUri = uiState.playback.mediaUri?.toString(),
                        hasLeftSidebar = useLeftSidebar,
                        hasMiniPlayer = showMiniPlayer,
                        modalState = songActionModalState
                    )
                }

                // Undo Banner + Floating Mini Player + Bottom Dock stacked cleanly above MAIN_SHELL
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    AnimatedVisibility(
                        visible = showNavigationShell && undoBanner != null,
                        enter = fadeIn(tween(150)) + slideInVertically(tween(170)) { it / 2 },
                        exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 2 }
                    ) {
                        undoBanner?.let { banner ->
                            VesperUndoBanner(
                                banner = banner,
                                onUndo = viewModel::triggerUndo,
                                onDismiss = viewModel::dismissUndoBanner,
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showMiniPlayer,
                        enter = fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(190, easing = FastOutSlowInEasing)) { it / 3 },
                        exit = fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { it / 3 }
                    ) {
                        VesperMiniPlayerBar(
                            playback = uiState.playback,
                            cachedThumbnailPath = uiState.playback.mediaUri?.toString()?.let { thumbnailPathsByUri[it] },
                            onExpand = viewModel::expandMiniPlayer,
                            onPlayPause = viewModel::togglePlayPause,
                            onNextTrack = viewModel::nextTrack,
                            onClose = viewModel::closeMedia,
                            backdropState = shellBackdropState,
                            progressFlow = viewModel.playbackProgress,
                            isFavorite = isCurrentFavorite,
                            onToggleFavorite = viewModel::toggleFavoriteForCurrent,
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

                    AnimatedVisibility(
                        visible = showNavigationShell && !useLeftSidebar,
                        enter = fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(190, easing = FastOutSlowInEasing)) { it / 3 },
                        exit = fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { it / 3 }
                    ) {
                        VesperGlassDock(
                            activeTab = uiState.overlay.activeDockTab,
                            onSelectTab = viewModel::selectDockTab,
                            onActionOrbClick = onContextualOrbClick,
                            backdropState = shellBackdropState
                        )
                    }
                }

                // Overlay 1: Apple Music-inspired Full Audio Player (fast GPU-only slide + fade, zero lag)
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeRoute == AppRootRoute.NOW_PLAYING_AUDIO,
                    enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(210, easing = FastOutSlowInEasing)) { it / 6 },
                    exit = fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                        slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 6 },
                    modifier = Modifier.fillMaxSize()
                ) {
                    NowPlayingAudioScreen(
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
                        onClearAbRepeat = viewModel::clearAbRepeat,
                        progressFlow = viewModel.playbackProgress,
                        spectrumBandsFlow = viewModel.spectrumBands,
                        isFavorite = isCurrentFavorite,
                        onToggleFavorite = viewModel::toggleFavoriteForCurrent,
                        onImportLyrics = launchOpenLyrics,
                        onBassBoostChange = viewModel::setBassBoostStrength,
                        onVirtualizerChange = viewModel::setVirtualizerStrength,
                        onSelectReverbPreset = viewModel::setReverbPreset,
                        onLoudnessNormalizationChange = viewModel::setLoudnessNormalization,
                        onToggleAutoplay = viewModel::setAutoplaySimilarEnabled,
                        onPlayHistoryItem = viewModel::playHistoryItem,
                        onAdjustLyricsOffset = viewModel::adjustLyricsOffsetMs,
                        onResetLyricsOffset = viewModel::resetLyricsOffset,
                        onSaveEditedLyrics = viewModel::saveEditedLyrics,
                        onSelectNowPlayingLayout = viewModel::setNowPlayingLayout,
                        onSelectVisualizerStyle = viewModel::setVisualizerStyle,
                        onNavigateToArtist = viewModel::openArtistFromNowPlaying,
                        onNavigateToAlbum = viewModel::openAlbumFromNowPlaying,
                        onToggleLockScreenLyrics = {
                            viewModel.setLockScreenLyricsEnabled(!uiState.preferences.lockScreenLyricsEnabled)
                        },
                        onPreviewLockScreenLyrics = {
                            LockScreenLyricsActivity.launch(activity)
                        }
                    )
                }

                // Overlay 2: Full-Bleed Video Player
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeRoute == AppRootRoute.PLAYER,
                    enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(150, easing = FastOutSlowInEasing)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    PlayerScreen(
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
                            val target = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                            manualOrientationOverride = target
                            activity.requestedOrientation = target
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
                        onHoverControlsChanged = viewModel::onControlsHoverChanged,
                        progressFlow = viewModel.playbackProgress,
                        onBassBoostChange = viewModel::setBassBoostStrength,
                        onVirtualizerChange = viewModel::setVirtualizerStrength,
                        onToggleVideoMirror = viewModel::toggleVideoMirror,
                        onCaptureScreenshot = onCaptureScreenshot,
                        onPlayAsAudio = viewModel::switchVideoToAudioMode,
                        onPlayNextItem = viewModel::playNextLibraryItem,
                        onAddLibraryItemToQueue = viewModel::addLibraryItemToPlaylist,
                        onPlayLibraryItem = viewModel::playLibraryItem,
                        favoriteUris = uiState.favoriteUris,
                        onToggleFavoriteItem = viewModel::toggleFavoriteForLibraryItem,
                        onToggleFavoriteCurrent = viewModel::toggleFavoriteForCurrent
                    )
                }

                // Overlay 3: Settings Screen (header-accessible across all 4 tabs, keeps tab scroll state intact)
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeRoute == AppRootRoute.SETTINGS,
                    enter = fadeIn(tween(VesperMotion.StandardDurationMs)),
                    exit = fadeOut(tween(VesperMotion.FastDurationMs)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    LaunchedEffect(activeRoute) {
                        if (activeRoute == AppRootRoute.SETTINGS) {
                            viewModel.refreshStorageStats()
                        }
                    }
                    SettingsScreen(
                        preferences = uiState.preferences,
                        onBack = viewModel::closeSettings,
                        onDefaultSpeedChange = viewModel::setDefaultSpeed,
                        onSkipSecondsChange = viewModel::setSkipSeconds,
                        onResumeEnabledChange = viewModel::setResumeEnabled,
                        onBackgroundAudioEnabledChange = viewModel::setBackgroundAudioEnabled,
                        onAutoPipEnabledChange = viewModel::setAutoPipEnabled,
                        onAutoRotateVideoChange = viewModel::setAutoRotateVideoEnabled,
                        equalizer = uiState.playback.equalizer,
                        sleepTimerOption = uiState.playback.sleepTimerOption,
                        onEqualizerEnabledChange = viewModel::setEqualizerEnabled,
                        onSelectEqualizerPreset = viewModel::selectEqualizerPreset,
                        onSelectReverbPreset = viewModel::setReverbPreset,
                        onLoudnessNormalizationChange = viewModel::setLoudnessNormalization,
                        onCrossfadeSecondsChange = viewModel::setCrossfadeSeconds,
                        onGaplessPlaybackChange = viewModel::setGaplessPlaybackEnabled,
                        onSmoothAudioFadesChange = viewModel::setSmoothAudioFadesEnabled,
                        onAutoplaySimilarChange = viewModel::setAutoplaySimilarEnabled,
                        onSelectSleepTimer = viewModel::setSleepTimer,
                        onNowPlayingLayoutChange = viewModel::setNowPlayingLayout,
                        onVisualizerStyleChange = viewModel::setVisualizerStyle,
                        onSubtitleStyleChange = viewModel::setSubtitleStyle,
                        onSubtitleColorChange = viewModel::setSubtitleColor,
                        onSubtitleFontSizeChange = viewModel::setSubtitleFontSizeSp,
                        onLockScreenLyricsEnabledChange = viewModel::setLockScreenLyricsEnabled,
                        onLockScreenOledBlackChange = viewModel::setLockScreenOledBlack,
                        onLockScreenShowControlsChange = viewModel::setLockScreenShowControls,
                        onLyricsFontSizeChange = viewModel::setLyricsFontSizeSp,
                        onKeepScreenAwakeOnLyricsChange = viewModel::setKeepScreenAwakeOnLyrics,
                        onPreviewLockScreenLyrics = { LockScreenLyricsActivity.launch(activity) },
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
                        onPrivateSessionChange = viewModel::setPrivateSessionEnabled,
                        onReducedMotionChange = viewModel::setReducedMotionEnabled,
                        onReducedTransparencyChange = viewModel::setReducedTransparencyEnabled,
                        onCrashLoggingConsentChange = viewModel::setCrashLoggingConsentEnabled,
                        onExportBackupJson = { exportBackupLauncher.launch("vesper-backup.json") },
                        onImportBackupJson = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        onOpenWifiTransfer = { showWifiTransferDialog = true },
                        onClearCrashLog = viewModel::clearCrashLogFromSettings,
                        onDeleteAllAppData = viewModel::deleteAllAppDataFromSettings,
                        isPipSupported = isPipSupported,
                        onOpenAbout = viewModel::openAbout,
                        showBackButton = true,
                        handleBack = true,
                        hasMiniPlayer = false
                    )
                }

                // Overlay 4: About & Licenses Screen
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeRoute == AppRootRoute.ABOUT,
                    enter = fadeIn(tween(VesperMotion.StandardDurationMs)),
                    exit = fadeOut(tween(VesperMotion.FastDurationMs)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    AboutScreen(onBack = viewModel::closeAbout)
                }
            }
        }

        SongActionModalHost(
            state = songActionModalState,
            playlists = musicPlaylists,
            viewModel = viewModel
        )

        if (showWifiTransferDialog) {
            val wifiState by viewModel.wifiTransferState.collectAsStateWithLifecycle()
            WifiTransferDialog(
                state = wifiState,
                onStartServer = viewModel::startWifiTransfer,
                onStopServer = viewModel::stopWifiTransfer,
                onDismiss = { showWifiTransferDialog = false }
            )
        }

        // First-run permissions & Auto Scan setup (shown once on fresh install after library state is loaded)
        val showFirstRunOnboarding = uiState.preferencesLoaded &&
            uiState.library.isLibraryLoaded &&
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
                onDismiss = viewModel::completeOnboarding
            )
        }

        // One-shot background-free vector-drawing logo intro on cold app open
        var showLaunchIntro by remember {
            mutableStateOf(!VesperLaunchSplashState.hasPlayed && !uiState.playback.hasMedia)
        }
        LaunchedEffect(uiState.playback.hasMedia) {
            if (uiState.playback.hasMedia && showLaunchIntro) {
                VesperLaunchSplashState.hasPlayed = true
                showLaunchIntro = false
            }
        }
        if (showLaunchIntro) {
            VesperLaunchAnimationOverlay(
                onFinished = { showLaunchIntro = false },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
