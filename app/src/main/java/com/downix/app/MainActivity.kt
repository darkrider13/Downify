package com.downix.app

import android.Manifest
import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.DisposableEffect
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.abs
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream

/* ------------------------------------------------------------------ */
/*  Activity                                                           */
/* ------------------------------------------------------------------ */

class MainActivity : ComponentActivity() {

    /** A link sent into the app from another app (Share > Downix, or "Open with" > Downix). */
    private var pendingLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pendingLink = linkFromIntent(intent)
        setContent {
            // The app is Dark only (AMOLED black). Status / navigation bar icons are always light.
            DisposableEffect(Unit) {
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0xFF000000.toInt()))
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                )
                onDispose { }
            }

            DownixTheme {
                // The blur itself lives in MainScreen (it follows the popup state in the same frame).
                Box(Modifier.fillMaxSize()) {
                    MainScreen(
                        sharedLink = pendingLink,
                        onSharedLinkConsumed = { pendingLink = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingLink = linkFromIntent(intent)
    }

    private fun linkFromIntent(intent: Intent?): String? = when (intent?.action) {
        // Share > Downix (a magnet link in the text wins over a web link)
        Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT).let {
            TorrentEngine.extractMagnet(it) ?: extractLink(it)
        }
        // a download link, magnet link or .torrent file opened from another app, Downix picked in "Open with"
        Intent.ACTION_VIEW -> {
            val data = intent.data
            when {
                data == null -> null
                data.scheme.equals("content", true) || data.scheme.equals("file", true) -> data.toString()
                data.scheme.equals("magnet", true) -> TorrentEngine.normalizeMagnet(data.toString())
                data.scheme.equals("http", true) || data.scheme.equals("https", true) -> data.toString()
                else -> null
            }
        }
        else -> null
    }
}

private fun extractLink(text: String?): String? =
    text?.let { Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(it)?.value }

/** A box that suddenly gets this many more characters in one change was pasted (button, long-press, keyboard clip). */
internal const val PASTE_MIN_CHARS = 6

/** The loading state of Connect stays visible at least this long, then the result appears. */
internal const val CHECK_MIN_MS = 1500L

/* ------------------------------------------------------------------ */
/*  ViewModel                                                          */
/* ------------------------------------------------------------------ */

class MainViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = DownloadRepository.get(app)
    private val settingsRepo = SettingsRepository.get(app)

    private val updates = UpdateManager.get(app)

    val settings: StateFlow<AppSettings> = settingsRepo.settings
    val network: StateFlow<NetworkState> = repo.networkState
    val updateState: StateFlow<UpdateState> = updates.state
    val updatesConfigured: Boolean get() = updates.isConfigured

    // null = the list is still being read from the database (so the screen shows nothing yet,
    // instead of flashing "No downloads yet" for a moment).
    val downloads: StateFlow<List<DownloadItem>?> =
        repo.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // After add / resume the foreground service keeps the download alive in the background.
    fun add(url: String, fileName: String? = null) {
        viewModelScope.launch {
            if (repo.add(url, fileName) != null) DownloadService.start(app)
        }
    }
    suspend fun findDuplicate(url: String): DownloadItem? = repo.findByUrl(url)

    /** Torrent: add a magnet link and keep it alive in the background like any other download. */
    fun addMagnet(magnet: String) {
        viewModelScope.launch {
            if (repo.addMagnet(magnet) != null) DownloadService.start(app)
        }
    }
    suspend fun findMagnetDuplicate(magnet: String): DownloadItem? = repo.findMagnetDuplicate(magnet)

    /** Torrent from a .torrent file (picked in the app or opened from another app). */
    fun addTorrentFile(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { app.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            if (bytes == null || bytes.isEmpty() || bytes.size > 10 * 1024 * 1024) {
                onResult("Could not read the .torrent file")
                return@launch
            }
            val (id, error) = repo.addTorrentFile(bytes)
            if (id != null) {
                DownloadService.start(app)
                onResult("Torrent added")
            } else {
                onResult(error ?: "Could not add the torrent")
            }
        }
    }

    /** Multi-file torrents that wait for "Choose files". */
    val torrentSelectionRequests = repo.torrentSelectionRequests
    suspend fun torrentFiles(id: Long): List<TorrentFileInfo>? = repo.torrentFiles(id)
    suspend fun torrentTrackers(id: Long): List<TorrentTrackerInfo>? = repo.torrentTrackers(id)
    fun applyTorrentSelection(id: Long, selected: Set<Int>) {
        repo.applyTorrentSelection(id, selected)
        DownloadService.start(app)
    }
    fun deleteWithFile(id: Long, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val message = when (repo.deleteWithFile(id)) {
                FileDeleteResult.DELETED -> "File deleted from phone"
                FileDeleteResult.ALREADY_GONE -> "The file was already gone. Removed from the list."
                FileDeleteResult.FAILED ->
                    "Could not delete the file. Delete it in your Files app, then remove it from the list."
            }
            onResult(message)
        }
    }
    fun pause(id: Long) = repo.pause(id)
    fun resume(id: Long) {
        viewModelScope.launch {
            repo.resume(id)
            DownloadService.start(app)
        }
    }
    fun remove(id: Long) { viewModelScope.launch { repo.remove(id) } }
    /** Gives a paused / failed link a new address (the old one expired) and continues the same file. */
    fun changeLink(id: Long, link: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val error = repo.changeLink(id, link)
            if (error == null) DownloadService.start(app)
            onResult(error)
        }
    }
    /** Download the same link again from the start (a finished file stays on the phone). */
    fun restart(item: DownloadItem) {
        viewModelScope.launch {
            val added = if (item.isTorrent) {
                repo.restartTorrent(item) // removes the old row itself, only when it can really restart
            } else {
                repo.remove(item.id)
                repo.add(item.url, item.fileName.ifBlank { null })
            }
            if (added != null) DownloadService.start(app)
        }
    }
    fun removeMany(ids: List<Long>) { viewModelScope.launch { ids.forEach { repo.remove(it) } } }
    fun deleteManyWithFiles(ids: List<Long>, onResult: (String) -> Unit) {
        viewModelScope.launch {
            var failed = 0
            ids.forEach { if (repo.deleteWithFile(it) == FileDeleteResult.FAILED) failed++ }
            onResult(
                if (failed == 0) "${ids.size} deleted"
                else "$failed of ${ids.size} files could not be deleted. Delete them in your Files app."
            )
        }
    }
    fun pauseAll() { viewModelScope.launch { repo.pauseAll() } }
    fun clearFinished() { viewModelScope.launch { repo.clearFinished() } }

    /** Saves the changed settings at once (every tap in Settings). */
    fun applySettings(new: AppSettings) {
        val old = settingsRepo.current
        if (new.maxParallel != old.maxParallel) settingsRepo.setMaxParallel(new.maxParallel)
        if (new.wifiOnly != old.wifiOnly) settingsRepo.setWifiOnly(new.wifiOnly)
        if (new.notifications != old.notifications) settingsRepo.setNotifications(new.notifications)
        if (new.downloadFolder != old.downloadFolder) settingsRepo.setDownloadFolder(new.downloadFolder)
        if (new.maxTorrents != old.maxTorrents) settingsRepo.setMaxTorrents(new.maxTorrents)
        if (new.torrentDownKb != old.torrentDownKb) settingsRepo.setTorrentDownKb(new.torrentDownKb)
        if (new.torrentUpKb != old.torrentUpKb) settingsRepo.setTorrentUpKb(new.torrentUpKb)
        if (new.torrentDht != old.torrentDht) settingsRepo.setTorrentDht(new.torrentDht)
        if (new.torrentSeeding != old.torrentSeeding) settingsRepo.setTorrentSeeding(new.torrentSeeding)
        if (new.seedRatioX10 != old.seedRatioX10) settingsRepo.setSeedRatioX10(new.seedRatioX10)
        if (new.seedHours != old.seedHours) settingsRepo.setSeedHours(new.seedHours)
        if (new.seedWifiOnly != old.seedWifiOnly) settingsRepo.setSeedWifiOnly(new.seedWifiOnly)
    }

    /** Stops sharing a finished torrent (its saved files stay on the phone). */
    fun stopSeeding(id: Long) = repo.stopSeeding(id)
    fun partialUri(id: Long): String? = repo.partialUri(id)
    fun recheckTorrent(id: Long) = repo.recheckTorrent(id)
    fun isTorrentSequential(id: Long): Boolean = repo.isTorrentSequential(id)
    fun setTorrentSequential(id: Long, on: Boolean) = repo.setTorrentSequential(id, on)
    fun torrentOptions(id: Long): TorrentOptions = repo.torrentOptions(id)
    fun setTorrentOptions(id: Long, options: TorrentOptions) = repo.setTorrentOptions(id, options)

    /* ---------------------------- updates ---------------------------- */

    fun checkForUpdates() { viewModelScope.launch { updates.check(manual = true) } }
    fun autoCheckForUpdates() { viewModelScope.launch { updates.check(manual = false) } }
    fun downloadUpdate() = updates.startDownload()
    fun installUpdate(context: Context): InstallStart = updates.install(context)

}

/* ------------------------------------------------------------------ */
/*  Main screen                                                        */
/* ------------------------------------------------------------------ */

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MainScreen(
    sharedLink: String?,
    onSharedLinkConsumed: () -> Unit,
    vm: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val loadedDownloads by vm.downloads.collectAsStateWithLifecycle()
    val listLoaded = loadedDownloads != null
    val downloads = loadedDownloads ?: emptyList()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val network by vm.network.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }
    var showUpdate by remember { mutableStateOf(false) }

    // List tools: filter chips, search, details popup
    var filter by rememberSaveable { mutableStateOf(DownloadFilter.ALL) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    // Search box opens / closes with a short glide (0 -> 1). The text field is created ahead of time (hidden, zero
    // height). The progress number is read ONLY in the layout phase, so nothing recomposes while it animates, and
    // the cards keep one fixed size, so the list below just slides down / up smoothly instead of jumping.
    val searchBoxPx = with(LocalDensity.current) { 54.dp.toPx() } // 44dp field + 10dp bottom padding
    val searchProgress = remember { Animatable(if (searchOpen) 1f else 0f) }
    LaunchedEffect(searchOpen) {
        searchProgress.animateTo(if (searchOpen) 1f else 0f, tween(220, easing = FastOutSlowInEasing))
    }
    var query by rememberSaveable { mutableStateOf("") }
    var detailsId by remember { mutableStateOf<Long?>(null) }
    var confirmDeleteFile by remember { mutableStateOf<DownloadItem?>(null) }
    var changeLinkItem by remember { mutableStateOf<DownloadItem?>(null) }
    var torrentOptionsItem by remember { mutableStateOf<DownloadItem?>(null) }
    val visible = remember(downloads, filter, query) { applyListTools(downloads, filter, query) }
    val detailsItem = downloads.firstOrNull { it.id == detailsId }

    // The list is newest-first. When a NEW download is added (its id is higher than the newest one seen
    // before) the list glides up to the top so the new card is visible. Deleting a card does not scroll.
    val listState = rememberLazyListState()
    val listDensity = LocalDensity.current
    var newestSeenId by remember { mutableStateOf<Long?>(null) }
    val newestId = downloads.firstOrNull()?.id
    LaunchedEffect(newestId, listLoaded) {
        if (!listLoaded) return@LaunchedEffect
        val previous = newestSeenId
        newestSeenId = newestId
        if (previous != null && newestId != null && newestId > previous) {
            // Light, smooth glide: from far away it first steps close to the top (no long fly-through of
            // many cards), then one soft eased slide brings the new card into view.
            if (listState.firstVisibleItemIndex > 2) listState.scrollToItem(2)
            val firstSize = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size
            if (firstSize != null) {
                val gapPx = with(listDensity) { 10.dp.roundToPx() }
                val distance = listState.firstVisibleItemIndex * (firstSize + gapPx) +
                    listState.firstVisibleItemScrollOffset
                if (distance > 0) {
                    listState.animateScrollBy(-distance.toFloat(), tween(340, easing = FastOutSlowInEasing))
                }
            } else {
                listState.animateScrollToItem(0)
            }
        }
    }
    var showAdd by remember { mutableStateOf(false) }
    var showMagnet by remember { mutableStateOf(false) }
    var filesDialogId by remember { mutableStateOf<Long?>(null) } // torrent waiting for "Choose files"
    var magnetInitial by remember { mutableStateOf("") }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    // Messages drop down from the top like a small island (see DownixIsland) instead of a toast above the + button.
    var toastText by remember { mutableStateOf<String?>(null) }
    var toastTick by remember { mutableStateOf(0) }
    val showToast: (String) -> Unit = { message ->
        toastText = message
        toastTick++
    }
    LaunchedEffect(toastTick) {
        if (toastTick > 0) {
            delay(2400)
            toastText = null
        }
    }
    // messages from helper functions (open / share / copy failures) reach the same island
    DisposableEffect(Unit) {
        DownixMessages.sink = { message ->
            toastText = message
            toastTick++
        }
        onDispose { DownixMessages.sink = null }
    }
    val clipboardManager = LocalClipboardManager.current
    var addInitial by remember { mutableStateOf("") }
    var confirmCancel by remember { mutableStateOf<DownloadItem?>(null) }
    var confirmRetry by remember { mutableStateOf<DownloadItem?>(null) }
    var confirmPause by remember { mutableStateOf<DownloadItem?>(null) }
    var confirmPauseAll by remember { mutableStateOf<List<DownloadItem>?>(null) }
    var confirmRemove by remember { mutableStateOf<DownloadItem?>(null) }

    // Multi-select: long press a card to start, tap cards to add / remove, then delete them together.
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var confirmBulk by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    // Cards that are playing their "going away" animation; the real delete runs when it ends.
    var removing by remember { mutableStateOf(setOf<Long>()) }
    // Cards already faded out: hidden from the list in one frame, then really deleted in the background.
    var hidden by remember { mutableStateOf(setOf<Long>()) }
    // The slide-up animation of the cards is switched on only while cards are being deleted. Left on all the time, a
    // list change in the middle of a running slide (a new download, a card changing place) could freeze a card half way
    // with an empty gap above it.
    var slideOn by remember { mutableStateOf(false) }
    val bulkScope = rememberCoroutineScope()
    val selecting = selected.isNotEmpty()
    LaunchedEffect(filter, query) { selected = emptySet() }
    LaunchedEffect(visible) {
        val ids = visible.map { it.id }.toSet()
        if (!ids.containsAll(selected)) selected = selected intersect ids
        if (!ids.containsAll(removing)) removing = removing intersect ids
        if (!ids.containsAll(hidden)) hidden = hidden intersect ids
    }
    LaunchedEffect(selected) { if (selected.isEmpty()) confirmBulk = false }
    BackHandler(enabled = selecting) { selected = emptySet() }

    // Same questions as before: finished -> "Delete download?", running / paused -> "Cancel this download?",
    // nothing downloaded yet -> removed at once.
    val requestRemove: (DownloadItem) -> Unit = { item ->
        when {
            item.isCompleted -> confirmRemove = item
            item.downloadedBytes == 0L -> vm.remove(item.id)
            else -> confirmCancel = item
        }
    }

    // Callbacks given to the cards are created ONCE here and take the id / item as a parameter. Before, every
    // card got brand-new lambdas on each list update (every 400 ms while downloading), so ALL visible cards
    // were redrawn and recomposed again and again, and the scroll stuttered. Now only the card that changed
    // is recomposed.
    val latestRequestRemove by rememberUpdatedState(requestRemove)
    val latestShowToast by rememberUpdatedState(showToast)
    val latestDownloads by rememberUpdatedState(downloads)
    // A link whose server can not resume loses its progress on pause: ask first (everything else pauses at once).
    val cardPause = remember<(Long) -> Unit>(vm) {
        { id ->
            val item = latestDownloads.firstOrNull { it.id == id }
            if (item != null && item.resumable == false) confirmPause = item else vm.pause(id)
        }
    }
    val cardResume = remember<(Long) -> Unit>(vm) { { id -> vm.resume(id) } }
    val cardRemove = remember<(DownloadItem) -> Unit> { { item -> latestRequestRemove(item) } }
    // Retry = download the same link again from the start. A finished file (or a download that already has data)
    // asks first: "Do you want to download this file again?"
    val cardRetry = remember<(DownloadItem) -> Unit>(vm) {
        { item ->
            if (item.isCompleted || item.downloadedBytes > 0L || item.state == DownloadState.FAILED) confirmRetry = item
            else vm.restart(item)
        }
    }
    // A multi-file torrent has received its info and waits: ask which files to download.
    LaunchedEffect(Unit) {
        vm.torrentSelectionRequests.collect { filesDialogId = it }
    }
    val pickTorrentFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.addTorrentFile(uri, showToast)
    }
    val cardOpen = remember<(String?) -> Unit>(context) { { uri -> openDownloaded(context, uri, latestShowToast) } }
    val cardDetails = remember<(Long) -> Unit> { { id -> detailsId = id } }
    val cardToggleSelect = remember<(Long) -> Unit> { { id -> selected = if (id in selected) selected - id else selected + id } }
    val cardLongPress = remember<(Long) -> Unit> { { id -> if (id !in selected) selected = selected + id } }

    // A link shared from another app opens the add dialog with the link filled in.
    LaunchedEffect(sharedLink) {
        if (sharedLink != null) {
            if (sharedLink.startsWith("content:", true) || sharedLink.startsWith("file:", true)) {
                // a .torrent file opened from another app
                vm.addTorrentFile(Uri.parse(sharedLink), showToast)
                onSharedLinkConsumed()
            } else if (TorrentEngine.normalizeMagnet(sharedLink) != null) {
                magnetInitial = sharedLink
                showMagnet = true
            } else {
                addInitial = sharedLink
                showAdd = true
            }
        }
    }

    // The check starts 2 seconds after the app opens. A new version only lights a small green dot on the
    // Settings icon (no banner, no popup); the update itself is opened from Settings > Updates.
    LaunchedEffect(Unit) {
        delay(2000)
        vm.autoCheckForUpdates()
    }

    // Permissions: notifications (Android 13+) and storage (Android 9 and below).
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }
    LaunchedEffect(Unit) {
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !context.isGranted(Manifest.permission.POST_NOTIFICATIONS)
            ) add(Manifest.permission.POST_NOTIFICATIONS)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                !context.isGranted(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            ) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        if (needed.isNotEmpty()) permissionLauncher.launch(needed.toTypedArray())
    }

    // Background downloads: once, when the first download is running, ask the system to leave Downix out of battery
    // optimization (1DM / ADM do the same). Without it some phones (Samsung, Xiaomi...) cut the network of apps in
    // the background after a while, and the download sits at "Connecting".
    val anyActive = downloads.any { it.isActive }
    LaunchedEffect(anyActive) {
        if (!anyActive) return@LaunchedEffect
        val prefs = context.getSharedPreferences("downix_prefs", Context.MODE_PRIVATE)
        // asked at most 3 times (one per app start with a running download) while the phone still limits Downix
        val asked = prefs.getInt("battery_ask_count", if (prefs.getBoolean("battery_asked", false)) 1 else 0)
        if (asked >= 3) return@LaunchedEffect
        val power = context.getSystemService(PowerManager::class.java) ?: return@LaunchedEffect
        if (power.isIgnoringBatteryOptimizations(context.packageName)) return@LaunchedEffect
        prefs.edit().putInt("battery_ask_count", asked + 1).apply()
        delay(800)
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
            )
        }
    }

    // The blur is switched on from the very same state that opens a popup, in the same frame (no waiting for the
    // popup window to register itself). It goes away in the same frame the popup closes.
    val popupOpen = showAdd || showMagnet || filesDialogId != null || showUpdate || detailsItem != null || confirmDeleteFile != null ||
        changeLinkItem != null || torrentOptionsItem != null ||
        confirmRemove != null || (confirmBulk && downloads.any { it.id in selected }) ||
        confirmClear || confirmCancel != null || confirmRetry != null || confirmPause != null || confirmPauseAll != null
    Box(Modifier.fillMaxSize().blurWhen(popupOpen || PopupLayers.count > 0)) {
    DownixBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Header(
                downloads = downloads,
                searchOpen = searchOpen,
                onSearch = {
                    if (searchOpen) query = ""
                    searchOpen = !searchOpen
                },
                onPauseAll = {
                    val risky = downloads.filter { it.isActive && it.resumable == false }
                    if (risky.isEmpty()) vm.pauseAll() else confirmPauseAll = risky
                },
                // Nothing finished / failed / cancelled in the list = nothing to clear = no popup.
                onClearFinished = { if (downloads.any { it.isClearable }) confirmClear = true },
                onSettings = { showSettings = true },
                updatePending = updateState is UpdateState.Available ||
                    updateState is UpdateState.Downloading ||
                    updateState is UpdateState.ReadyToInstall,
                loaded = listLoaded,
                selectedCount = selected.size,
                allSelected = visible.isNotEmpty() && selected.size == visible.size,
                onExitSelection = { selected = emptySet() },
                onSelectAll = { selected = visible.map { it.id }.toSet() },
                onDeleteSelected = { confirmBulk = true }
            )
            AnimatedVisibility(
                visible = network == NetworkState.NONE,
                enter = fadeIn(tween(200)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
            ) {
                OfflineBanner()
            }
            if (downloads.isNotEmpty()) {
                FilterBar(
                    items = downloads,
                    filter = filter,
                    onFilter = { filter = it }
                )
            }
            // Short open / close glide: the box slides down while it fades in; it takes real space only as it grows.
            if (downloads.isNotEmpty()) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    modifier = Modifier
                        .graphicsLayer { alpha = searchProgress.value }
                        .clipToBounds()
                        // closed: zero height and not placed (not drawn, not touchable)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val p = searchProgress.value
                            val h = (placeable.height * p).roundToInt()
                            layout(placeable.width, h) {
                                if (p > 0f) placeable.place(0, h - placeable.height)
                            }
                        }
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (!listLoaded) {
                    // still reading the list: show nothing for a moment
                } else if (downloads.isEmpty()) {
                    EmptyState(SaveLocation.folderLabel(settings.downloadFolder), Modifier.align(Alignment.Center))
                } else if (visible.isEmpty()) {
                    EmptyListMessage(filter, query, Modifier.align(Alignment.Center))
                } else {
                    // The first screen still shows exactly 5 equal cards above the + button area, but the list
                    // itself now fills the whole space and scrolls freely (normal fling, no snapping). Cards glide
                    // under the bottom fade; the last card can scroll fully above the + button.
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val density = LocalDensity.current
                        val gapPx = with(density) { 10.dp.roundToPx() }
                        val reservePx = with(density) { 100.dp.roundToPx() }
                        // the card size does not depend on the search box: opening it never resizes the cards
                        // The list area as it is with the search box closed. It is known in the very first frame (so the
                        // cards never pop in late) and is kept steady while the search box glides: a tiny change
                        // (rounding) or the glide itself never resizes the cards.
                        val liveClosed = constraints.maxHeight + (searchBoxPx * searchProgress.value).roundToInt()
                        val steady = remember { intArrayOf(0) }
                        if (steady[0] == 0 || abs(liveClosed - steady[0]) > 3) steady[0] = liveClosed
                        val areaPx = (steady[0] - reservePx).coerceAtLeast(0)
                        val minCardPx = with(density) { 96.dp.roundToPx() }
                        val cardPx = ((areaPx - gapPx * 4) / 5).coerceAtLeast(minCardPx)
                        val cardHeight = with(density) { cardPx.toDp() }
                        val shownList = remember(visible, hidden) { if (hidden.isEmpty()) visible else visible.filter { it.id !in hidden } }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(shownList, key = { it.id }, contentType = { "download" }) { item ->
                                val leaving = item.id in removing
                                DownloadCard(
                                    modifier = Modifier
                                        .then(if (slideOn) Modifier.animateItemPlacement(tween(260, easing = FastOutSlowInEasing)) else Modifier)
                                        .fadeAtListEdges(listState, item.id),
                                    item = item,
                                    cardHeight = cardHeight,
                                    selected = item.id in selected || leaving,
                                    selectionMode = selecting || leaving,
                                    removing = leaving,
                                    onPause = cardPause,
                                    onResume = cardResume,
                                    onRemove = cardRemove,
                                    onRetry = cardRetry,
                                    onOpen = cardOpen,
                                    onDetails = cardDetails,
                                    onToggleSelect = cardToggleSelect,
                                    onLongPress = cardLongPress
                                )
                            }
                        }
                    }
                }
            }
        }

        // The + button hides while the list is scrolled and comes back only at the very top of the list.
        // It is passed as a lambda and read only inside PlusMenu, so the big screen is NOT recomposed
        // when the button hides or shows (that recomposition was what made scrolling stutter).
        PlusMenu(
            atTop = { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 },
            expanded = menuOpen,
            onToggle = { menuOpen = !menuOpen },
            onClose = { menuOpen = false },
            onAddLink = {
                menuOpen = false
                addInitial = ""
                showAdd = true
            },
            onTorrent = {
                menuOpen = false
                // A magnet link on the clipboard is filled in for you; otherwise the box starts empty.
                val copied = runCatching { clipboardManager.getText()?.text }.getOrNull()
                magnetInitial = TorrentEngine.extractMagnet(copied) ?: ""
                showMagnet = true
            },
            onFromClipboard = {
                menuOpen = false
                // Same clipboard logic as the Add dialog: find a web link in the copied text.
                val copied = runCatching { clipboardManager.getText()?.text }.getOrNull()
                val link = copied?.let { extractLink(it) }
                if (link != null) {
                    addInitial = link
                    showAdd = true
                } else {
                    showToast("No link found on the clipboard")
                }
            }
        )

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150))
        ) {
            SettingsScreen(
                settings = settings,
                updateState = updateState,
                updatesConfigured = vm.updatesConfigured,
                onApply = vm::applySettings,
                onCheckUpdate = vm::checkForUpdates,
                onOpenUpdate = { showUpdate = true },
                onInstallUpdate = { installUpdate(context, vm, showToast) },
                onMessage = showToast,
                onClose = { showSettings = false }
            )
        }

        // drawn last, in its own window, so it is visible above the Settings screen and the popups too
        DownixIsland(
            text = toastText,
            topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        )

        // Start-up: until the list is read from the database the screen stays one plain solid colour
        // (same as the launch splash), so there is no half-drawn background flash. Then everything shows at once.
        // The plain cover fades away softly (0.18 s) instead of vanishing in one frame, so the first frames of
        // the list (cards settling into place) are never seen as a jerk.
        AnimatedVisibility(
            visible = !listLoaded,
            enter = EnterTransition.None,
            exit = fadeOut(tween(180, easing = FastOutSlowInEasing))
        ) {
            Box(Modifier.fillMaxSize().background(Downix.colors.background))
        }
    }
    }

    if (showAdd) {
        AddLinkDialog(
            initial = addInitial,
            onFindDuplicate = vm::findDuplicate,
            onDismiss = {
                showAdd = false
                onSharedLinkConsumed()
            },
            onSubmit = { url, fileName ->
                vm.add(url, fileName)
                showAdd = false
                onSharedLinkConsumed()
            }
        )
    }

    if (showMagnet) {
        MagnetDialog(
            initial = magnetInitial,
            onFindDuplicate = vm::findMagnetDuplicate,
            onDismiss = {
                showMagnet = false
                onSharedLinkConsumed()
            },
            onPickFile = {
                showMagnet = false
                onSharedLinkConsumed()
                pickTorrentFile.launch(arrayOf("application/x-bittorrent", "application/octet-stream"))
            },
            onSubmit = { magnet ->
                vm.addMagnet(magnet)
                showMagnet = false
                onSharedLinkConsumed()
            }
        )
    }

    filesDialogId?.let { torrentId ->
        var torrentFiles by remember(torrentId) { mutableStateOf<List<TorrentFileInfo>?>(null) }
        LaunchedEffect(torrentId) {
            torrentFiles = vm.torrentFiles(torrentId)
            if (torrentFiles == null) filesDialogId = null // the torrent is gone, nothing to choose
        }
        torrentFiles?.let { list ->
            TorrentFilesDialog(
                name = downloads.firstOrNull { it.id == torrentId }?.fileName.orEmpty(),
                files = list,
                onCancelTorrent = {
                    vm.remove(torrentId)
                    filesDialogId = null
                },
                onConfirm = { chosen ->
                    vm.applyTorrentSelection(torrentId, chosen)
                    filesDialogId = null
                },
                onDismiss = {
                    // Back / outside tap: the safe choice, download everything
                    vm.applyTorrentSelection(torrentId, list.map { it.index }.toSet())
                    filesDialogId = null
                }
            )
        }
    }

    if (showUpdate) {
        UpdateDialog(
            state = updateState,
            onDownload = vm::downloadUpdate,
            onInstall = { installUpdate(context, vm, showToast) },
            onClose = { showUpdate = false }
        )
    }

    if (detailsItem != null) {
        DetailsDialog(
            item = detailsItem,
            onClose = { detailsId = null },
            onCopyLink = { copyLink(context, copyableLink(detailsItem), showToast) },
            onDeleteFile = { confirmDeleteFile = detailsItem },
            onOpenFolder = { detailsItem.folderRef?.let { openTorrentFolder(context, it) } },
            onStopSeeding = {
                vm.stopSeeding(detailsItem.id)
                showToast("Stopped seeding")
            },
            onRecheck = {
                vm.recheckTorrent(detailsItem.id)
                detailsId = null // the popup is its own window and would hide the toast
                showToast("Checking files...")
            },
            onChangeLink = { changeLinkItem = detailsItem },
            partialUri = { vm.partialUri(detailsItem.id) },
            sequential = vm.isTorrentSequential(detailsItem.id),
            onSequentialChange = { on ->
                vm.setTorrentSequential(detailsItem.id, on)
                showToast(if (on) "Sequential download on" else "Sequential download off")
            },
            onTorrentOptions = {
                torrentOptionsItem = detailsItem
                detailsId = null
            },
            loadFiles = { vm.torrentFiles(detailsItem.id) },
            loadTrackers = { vm.torrentTrackers(detailsItem.id) }
        )
    }

    torrentOptionsItem?.let { item ->
        TorrentOptionsDialog(
            name = item.fileName,
            initial = vm.torrentOptions(item.id),
            onDismiss = { torrentOptionsItem = null },
            onSave = { options ->
                vm.setTorrentOptions(item.id, options)
                torrentOptionsItem = null
                showToast("Torrent options saved")
            }
        )
    }

    changeLinkItem?.let { item ->
        ChangeLinkDialog(
            item = item,
            onDismiss = { changeLinkItem = null },
            onSubmit = { link ->
                vm.changeLink(item.id, link) { error -> showToast(error ?: "New link set. Continuing the download.") }
                changeLinkItem = null
                detailsId = null
            }
        )
    }

    confirmDeleteFile?.let { item ->
        ConfirmDeleteFileDialog(
            fileName = item.fileName,
            isFolder = item.isFolderTorrent,
            onKeep = { confirmDeleteFile = null },
            onDelete = {
                showToast("File deleted from phone")
                vm.deleteWithFile(item.id) { if (it != "File deleted from phone") showToast(it) }
                confirmDeleteFile = null
                detailsId = null
            }
        )
    }

    confirmRemove?.let { item ->
        ConfirmRemoveDialog(
            item = item,
            onCancel = { confirmRemove = null },
            onListOnly = {
                vm.remove(item.id)
                confirmRemove = null
                showToast("Removed from list")
            },
            onDeleteFile = {
                showToast("File deleted from phone")
                vm.deleteWithFile(item.id) { if (it != "File deleted from phone") showToast(it) }
                confirmRemove = null
            }
        )
    }

    if (confirmBulk) {
        val chosen = downloads.filter { it.id in selected }
        if (chosen.isNotEmpty()) {
            ConfirmBulkDeleteDialog(
                count = chosen.size,
                hasFinished = chosen.any { it.isCompleted },
                onCancel = { confirmBulk = false },
                onListOnly = {
                    val ids = chosen.map { it.id }
                    showToast(if (ids.size == 1) "Removed from list" else "${ids.size} removed from the list")
                    removing = removing + ids
                    selected = emptySet()
                    confirmBulk = false
                    slideOn = true
                    bulkScope.launch {
                        delay(200) // cards finish fading in place, then all rows leave the list together
                        hidden = hidden + ids
                        removing = removing - ids.toSet()
                        vm.removeMany(ids)
                        delay(500) // the slide-up is over
                        slideOn = false
                    }
                },
                onDeleteFiles = {
                    val ids = chosen.map { it.id }
                    showToast("${ids.size} deleted")
                    removing = removing + ids
                    selected = emptySet()
                    confirmBulk = false
                    slideOn = true
                    bulkScope.launch {
                        delay(200)
                        hidden = hidden + ids
                        removing = removing - ids.toSet()
                        vm.deleteManyWithFiles(ids) {
                            hidden = hidden - ids.toSet() // a card whose file could not be deleted stays visible
                            if (it != "${ids.size} deleted") showToast(it)
                        }
                        delay(700) // the slide-up is over
                        slideOn = false
                    }
                }
            )
        }
    }

    if (confirmClear) {
        ConfirmClearDialog(
            onCancel = { confirmClear = false },
            onClear = {
                vm.clearFinished()
                confirmClear = false
            }
        )
    }

    confirmPause?.let { item ->
        ConfirmPauseDialog(
            fileName = item.fileName,
            count = 1,
            onKeep = { confirmPause = null },
            onPause = {
                vm.pause(item.id)
                confirmPause = null
            }
        )
    }

    confirmPauseAll?.let { risky ->
        ConfirmPauseDialog(
            fileName = "",
            count = risky.size,
            onKeep = { confirmPauseAll = null },
            onPause = {
                vm.pauseAll()
                confirmPauseAll = null
            }
        )
    }

    confirmRetry?.let { item ->
        ConfirmRetryDialog(
            item = item,
            onNo = { confirmRetry = null },
            onYes = {
                confirmRetry = null
                vm.restart(item)
            }
        )
    }

    confirmCancel?.let { item ->
        ConfirmCancelDialog(
            fileName = item.fileName,
            onKeep = { confirmCancel = null },
            onCancelDownload = {
                vm.remove(item.id)
                confirmCancel = null
                showToast("Download cancelled")
            }
        )
    }
}

@Composable
private fun Header(
    downloads: List<DownloadItem>,
    searchOpen: Boolean,
    onSearch: () -> Unit,
    onPauseAll: () -> Unit,
    onClearFinished: () -> Unit,
    onSettings: () -> Unit,
    updatePending: Boolean = false,
    loaded: Boolean = true,
    selectedCount: Int = 0,
    allSelected: Boolean = false,
    onExitSelection: () -> Unit = {},
    onSelectAll: () -> Unit = {},
    onDeleteSelected: () -> Unit = {}
) {
    // keeps the last count while the selection bar fades out, so it never shows "0 selected"
    val lastCount = remember { intArrayOf(0) }
    if (selectedCount > 0) lastCount[0] = selectedCount
    Crossfade(targetState = selectedCount > 0, animationSpec = tween(200, easing = FastOutSlowInEasing), label = "headerMode") { selecting ->
        if (selecting) {
            SelectionHeader(
                count = if (selectedCount > 0) selectedCount else lastCount[0],
                allSelected = allSelected,
                onExit = onExitSelection,
                onSelectAll = onSelectAll,
                onDelete = onDeleteSelected
            )
        } else {
            NormalHeader(downloads, searchOpen, onSearch, onPauseAll, onClearFinished, onSettings, updatePending, loaded)
        }
    }
}

/** Replaces the normal header while cards are selected: close, count, select all, red trash. */
@Composable
private fun SelectionHeader(
    count: Int,
    allSelected: Boolean,
    onExit: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit
) {
    val c = Downix.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)
            .padding(start = 0.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlainIconButton(icon = DownixIcons.Close, description = "Cancel selection", tint = c.text, onClick = onExit)
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text("$count selected", color = c.text, fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
            Text("Tap cards to select more", color = c.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        PlainIconButton(
            icon = DownixIcons.SelectAll,
            description = "Select all",
            tint = c.text,
            onClick = onSelectAll,
            enabled = !allSelected
        )
        PlainIconButton(icon = DownixIcons.Trash, description = "Delete selected", tint = c.red, onClick = onDelete)
    }
}

@Composable
private fun NormalHeader(
    downloads: List<DownloadItem>,
    searchOpen: Boolean,
    onSearch: () -> Unit,
    onPauseAll: () -> Unit,
    onClearFinished: () -> Unit,
    onSettings: () -> Unit,
    updatePending: Boolean = false,
    loaded: Boolean = true
) {
    val c = Downix.colors
    val active = downloads.count { it.isActive }
    val speed = downloads.sumOf { it.speedBytesPerSec }
    val subtitle = when {
        !loaded -> ""
        active > 0 -> "$active active · ${formatSpeed(speed)}"
        downloads.isEmpty() -> "No downloads yet"
        else -> "${downloads.size} in your list"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Downloads", color = c.text, fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = c.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        PlainIconButton(
            icon = if (searchOpen) DownixIcons.Close else DownixIcons.Search,
            description = if (searchOpen) "Close search" else "Search downloads",
            tint = c.text,
            onClick = onSearch,
            enabled = downloads.isNotEmpty()
        )
        AnimatedIconButton(
            icon = DownixIcons.Pause,
            description = "Pause all downloads",
            tint = c.text,
            onClick = onPauseAll,
            enabled = active > 0
        )
        PlainIconButton(
            icon = DownixIcons.Trash,
            description = "Clear finished downloads",
            tint = c.red,
            onClick = onClearFinished,
            enabled = downloads.any { it.isClearable }
        )
        Box {
            PlainIconButton(
                icon = DownixIcons.Settings,
                description = if (updatePending) "Settings, update available" else "Settings",
                tint = c.text,
                onClick = onSettings
            )
            if (updatePending) {
                // small green dot above the gear's top-right corner, with a clear gap
                UpdateDot(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp))
            }
        }
    }
}

@Composable
private fun EmptyState(folderName: String, modifier: Modifier = Modifier) {
    val c = Downix.colors
    Column(modifier.padding(horizontal = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.CloudDownload, null, tint = c.text, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text("No downloads yet", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            // the folder name follows the folder chosen in Settings (Movies, Downloads, SD card / Movies ...)
            text = androidx.compose.ui.text.buildAnnotatedString {
                append("Tap + and paste a file link. Finished files are saved in your ")
                pushStyle(androidx.compose.ui.text.SpanStyle(color = c.text, fontWeight = FontWeight.Bold))
                append(folderName)
                pop()
                append(" folder.")
            },
            color = c.textSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Plus button + animated menu (design: plus-menu).
 * Closed: 56 white circle with a black "+". Open: "+" turns 45 degrees into "x" (250 ms), overlay fades in (200 ms),
 * and three options rise above it: "Add link" (bottom), "From clipboard" (above it) and "Torrent" (top, magnet icon),
 * each a little later than the one below.
 */
@Composable
private fun BoxScope.PlusMenu(
    atTop: () -> Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onClose: () -> Unit,
    onAddLink: () -> Unit,
    onTorrent: () -> Unit,
    onFromClipboard: () -> Unit
) {
    val c = Downix.colors
    BackHandler(enabled = expanded, onBack = onClose)

    // ONE value drives the overlay, the "+" turning and both options. It is read only while drawing
    // (graphicsLayer / drawBehind), so opening the menu does not recompose anything: fast and smooth.
    val open = animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(if (expanded) 200 else 140, easing = FastOutSlowInEasing),
        label = "plusMenu"
    )

    // Always drawn (it fades with the menu), but it only has a touch handler while the menu is open.
    // When closed it must NOT take touches, or the whole screen behind it stops responding.
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(c.plusOverlay, alpha = open.value) }
            .then(
                if (expanded) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
                } else Modifier
            )
    )

    Column(
        Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(end = 21.dp, bottom = 88.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PlusMenuOption("Torrent", DownixIcons.Magnet, expanded, { ((open.value - 0.4f) / 0.6f).coerceIn(0f, 1f) }, onClick = onTorrent)
        PlusMenuOption("From clipboard", DownixIcons.Clipboard, expanded, { ((open.value - 0.2f) / 0.8f).coerceIn(0f, 1f) }, onClick = onFromClipboard)
        PlusMenuOption("Add link", DownixIcons.Link, expanded, { open.value }, onClick = onAddLink)
    }

    // Hide / show of the + button. The scroll position is watched in a coroutine (not in composition), so while
    // scrolling nothing recomposes; only the draw layer in PlusFab changes. Hidden while the list is scrolled,
    // back only at the very top, and always visible while the menu is open.
    val fabShow = remember { Animatable(1f) }
    val touchable = remember { mutableStateOf(true) } // read ONLY inside PlusFab, so a flip recomposes just the button
    val atTopNow by rememberUpdatedState(atTop)
    val expandedNow by rememberUpdatedState(expanded)
    LaunchedEffect(Unit) {
        snapshotFlow { atTopNow() || expandedNow }
            .distinctUntilChanged()
            .collectLatest { show ->
                if (show) {
                    touchable.value = true // touchable again as soon as it starts coming back
                    fabShow.animateTo(1f, tween(240, easing = LinearOutSlowInEasing))
                } else {
                    touchable.value = false // stops taking touches at once, so the list below gets them
                    fabShow.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
                }
            }
    }
    PlusFab(fabShow, touchable, expanded, open, onToggle)
}

/**
 * The round + button. It lives in its own composable so that hiding / showing it never recomposes the menu,
 * and its fade does not use an offscreen buffer (ModulateAlpha), so the hide animation costs the GPU almost
 * nothing while the list is scrolling at the same time.
 */
@Composable
private fun BoxScope.PlusFab(
    show: Animatable<Float, AnimationVector1D>,
    touchable: State<Boolean>,
    expanded: Boolean,
    open: State<Float>,
    onToggle: () -> Unit
) {
    val lift = with(LocalDensity.current) { 14.dp.toPx() }
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(end = 16.dp, bottom = 18.dp)
            .size(56.dp)
            .graphicsLayer {
                val v = show.value
                compositingStrategy = CompositingStrategy.ModulateAlpha
                alpha = v
                scaleX = 0.8f + 0.2f * v
                scaleY = 0.8f + 0.2f * v
                translationY = lift * (1f - v) // soft slide: sinks a little when hiding, rises when returning
            }
            .then(if (touchable.value) Modifier.pressable(pressedScale = 0.9f, onClick = onToggle) else Modifier)
            .whiteButton(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            DownixIcons.Plus,
            contentDescription = if (expanded) "Close menu" else "Add download",
            tint = Color.Black,
            modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = 45f * open.value }
        )
    }
}

/**
 * One menu row: label chip + round white icon. Fades and rises 14 dp while it opens (no bounce, no shadows),
 * so it is light to draw. [progress] is read only in graphicsLayer.
 */
@Composable
private fun PlusMenuOption(
    label: String,
    icon: ImageVector,
    visible: Boolean,
    progress: () -> Float,
    onClick: () -> Unit
) {
    val c = Downix.colors
    Row(
        Modifier.graphicsLayer {
            val p = progress()
            alpha = p
            translationY = (1f - p) * 14.dp.toPx()
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .then(if (visible) Modifier.pressable(onClick = onClick) else Modifier)
                .glass(RoundedCornerShape(12.dp), strong = true, flat = true)
                .heightIn(min = 36.dp)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .size(46.dp)
                .then(if (visible) Modifier.pressable(onClick = onClick) else Modifier)
                .clip(CircleShape)
                .background(Color.White, CircleShape)
                .border(1.dp, c.whiteBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.Black, modifier = Modifier.size(20.dp))
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Download card                                                      */
/* ------------------------------------------------------------------ */

@Composable
private fun DownloadCard(
    item: DownloadItem,
    cardHeight: Dp,
    selected: Boolean,
    selectionMode: Boolean,
    removing: Boolean = false,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onRemove: (DownloadItem) -> Unit,
    onRetry: (DownloadItem) -> Unit,
    onOpen: (String?) -> Unit,
    onDetails: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onLongPress: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Downix.colors
    val cardShape = RoundedCornerShape(16.dp)
    // Avg speed / Time taken are no longer on the card: they live in the Details popup, so every card has the same height
    val heightNow = cardHeight
    // 0 -> 1 while selection mode turns on: the checkbox slot grows, the box fades and scales in, all together
    val sel by animateFloatAsState(if (selectionMode) 1f else 0f, tween(200, easing = FastOutSlowInEasing), label = "selectMode")
    val showBox by remember { derivedStateOf { sel > 0.001f } }
    val borderAlpha by animateFloatAsState(if (selected) 0.9f else 0f, tween(160, easing = FastOutSlowInEasing), label = "selectBorder")
    // Selected card sinks a little (springy), gets a soft tint; a deleted card slides out, shrinks and fades.
    val selScale by animateFloatAsState(
        if (selected && !removing) 0.98f else 1f,
        tween(160, easing = FastOutSlowInEasing),
        label = "selectScale"
    )
    val tint by animateFloatAsState(if (selected) 1f else 0f, tween(160, easing = FastOutSlowInEasing), label = "selectTint")
    // Delete, step 1: the card fades and shrinks a little in place (180 ms). Step 2 (in the screen): the row is taken
    // out of the list in one go and the cards below glide up with ONE placement animation. Nothing else moves
    // meanwhile, so there is no shaking.
    val gone by animateFloatAsState(if (removing) 1f else 0f, tween(180, easing = FastOutLinearInEasing), label = "cardGone")
    Column(
        modifier
            .fillMaxWidth()
            .height(heightNow)
            .graphicsLayer {
                val k = selScale * (1f - 0.05f * gone)
                scaleX = k
                scaleY = k
                alpha = 1f - gone
            }
            .pressable(
                pressedScale = 1f, // no press animation on a card at all: nothing may move when a finger starts a scroll
                onLongClick = { onLongPress(item.id) },
                onClick = { if (removing) Unit else if (selectionMode) onToggleSelect(item.id) else onDetails(item.id) }
            )
            .glass(cardShape)
            .drawBehind { if (tint > 0.01f) drawRect(c.text.copy(alpha = 0.07f * tint)) }
            .drawWithContent {
                drawContent()
                if (borderAlpha > 0.01f) {
                    val w = 1.5.dp.toPx()
                    drawRoundRect(
                        color = c.text.copy(alpha = borderAlpha),
                        topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx() - w / 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(w)
                    )
                }
            }
            .padding(start = 12.dp, top = 12.dp, end = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        // Row 1: file tile, name, status
        Row(verticalAlignment = Alignment.CenterVertically) {
            // checkbox (22) + gap (10) = 32 dp slot that opens smoothly instead of popping in
            // the width is changed in the layout phase only, so opening it never recomposes the card
            Box(
                Modifier.layout { measurable, constraints ->
                    val p = measurable.measure(constraints.copy(minWidth = 0))
                    layout((32.dp.roundToPx() * sel).roundToInt(), p.height) { p.place(0, 0) }
                },
                contentAlignment = Alignment.CenterStart
            ) {
                // not even composed while selection mode is off (it has 4 animations of its own per card)
                if (showBox) {
                    DownixCheckbox(
                        selected,
                        Modifier
                            .requiredSize(22.dp)
                            .graphicsLayer {
                                alpha = sel
                                val k = 0.6f + 0.4f * sel
                                scaleX = k
                                scaleY = k
                            }
                    )
                }
            }
            FileTile(item.fileName)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.fileName.ifBlank { "Getting file info" },
                    color = c.text,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { StatusLine(item) }
                }
            }
            if (item.isCompleted) {
                // same 40 dp wide slot as the red cross button below, so the tick sits exactly above the cross
                Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
                    Icon(DownixIcons.CheckCircle, null, tint = c.green, modifier = Modifier.size(24.dp))
                }
            }
        }

        // Row 2: progress bar (green while running, gray when paused / waiting, hidden when done)
        if (!item.isCompleted) {
            val barColor = when (item.state) {
                DownloadState.DOWNLOADING, DownloadState.QUEUED -> c.greenBar
                else -> c.paused
            }
            Box(Modifier.padding(end = 4.dp)) {
                GlassProgress(
                    progress = item.progress,
                    indeterminate = item.state == DownloadState.DOWNLOADING && !item.hasKnownSize,
                    color = barColor,
                    active = item.state == DownloadState.DOWNLOADING
                )
            }
        } else {
            Spacer(Modifier.height(0.dp)) // keeps the same gap the design has on finished cards
        }

        // Row 3: size info, white round button, plain red icon
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Cards have a fixed height now, so a failure reason replaces the size text (one line) instead
            // of adding an extra row that would not fit.
            val failedReason = if (item.state == DownloadState.FAILED) item.error?.takeIf { it.isNotBlank() } else null
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    failedReason ?: sizeLabel(item),
                    color = if (failedReason != null) c.red else c.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                // how long it has been running: right next to "left", same size, separated by a dot
                if (failedReason == null && !item.isCompleted) RunTimer(item)
            }
            when {
                item.isCompleted -> {
                    AnimatedIconButton(DownixIcons.Restart, "Download again", c.text, { onRetry(item) }, enabled = !selectionMode, animateSwap = false)
                    AnimatedIconButton(DownixIcons.OpenFile, "Open file", c.text, { onOpen(openTarget(item)) }, enabled = !selectionMode, animateSwap = false)
                }
                item.canPause -> {
                    AnimatedIconButton(
                        DownixIcons.Pause, "Pause", c.text, { onPause(item.id) },
                        enabled = !selectionMode,
                        // no instant Play icon when a warning may open first
                        optimisticIcon = if (item.resumable == false) null else DownixIcons.Play,
                        animateSwap = false
                    )
                }
                else -> {
                    // paused / canceled: a second button downloads the link again from the start
                    // (a failed card already has its own Retry below, which continues the download)
                    if (item.state != DownloadState.FAILED) {
                        AnimatedIconButton(DownixIcons.Restart, "Download again", c.text, { onRetry(item) }, enabled = !selectionMode, animateSwap = false)
                    }
                    AnimatedIconButton(
                        icon = if (item.state == DownloadState.FAILED) DownixIcons.Retry else DownixIcons.Play,
                        description = if (item.state == DownloadState.FAILED) "Retry" else "Resume",
                        tint = c.text,
                        // failed: Retry asks first ("download again from the beginning?"); paused / canceled: Resume
                        onClick = { if (item.state == DownloadState.FAILED) onRetry(item) else onResume(item.id) },
                        enabled = !selectionMode,
                        optimisticIcon = if (item.state == DownloadState.FAILED) null else DownixIcons.Pause,
                        animateSwap = false
                    )
                }
            }
            // Thick red cross on every card (active, paused, failed, completed), same weight and size as pause / resume.
            PlainIconButton(
                DownixIcons.CloseBold, "Remove", c.red, { onRemove(item) },
                enabled = !selectionMode, iconSize = 22.dp
            )
        }

    }
}

/** "612.4 / 916.3 MB · 40s left" while running, "4.2 MB · Downloads" when finished. */
internal fun sizeLabel(item: DownloadItem): String = when {
    item.isCompleted ->
        "${formatBytes(maxOf(item.totalBytes, item.downloadedBytes))} · ${SaveLocation.savedFolderLabel(item.savedUri)}"
    item.hasKnownSize -> {
        val done = formatBytes(item.downloadedBytes)
        val total = formatBytes(item.totalBytes)
        val unit = total.substringAfter(' ', "")
        val head = if (unit.isNotEmpty() && done.endsWith(" $unit")) done.removeSuffix(" $unit") else done
        buildString {
            append("$head / $total")
            if (item.state == DownloadState.DOWNLOADING && item.etaSeconds >= 0) {
                append(" · ${formatEta(item.etaSeconds)} left")
            }
        }
    }
    item.state == DownloadState.DOWNLOADING && item.speedBytesPerSec > 0 && item.savingPercent < 0 ->
        "${formatBytes(item.downloadedBytes)} · ${formatSpeed(item.speedBytesPerSec)}"
    else -> formatBytes(item.downloadedBytes)
}

/** Torrents show "connected/known" peers: " · 7/749" (just " · 7" while the swarm size is not known). */
private fun torrentPeers(item: DownloadItem): String = when {
    !item.isTorrent || item.peers <= 0 -> ""
    item.peerTotal > item.peers -> " · ${item.peers}/${item.peerTotal}"
    else -> " · ${item.peers}/${item.peers}"
}

/** Which line the status text shows. Only a change of kind is animated, never the live numbers inside a kind. */
private enum class StatusKind { CONNECTING, RUNNING, SAVING, QUEUED, WAITING, PAUSED, FAILED, COMPLETED, SEEDING, CANCELED }

private fun statusText(kind: StatusKind, item: DownloadItem, compact: Boolean = false): String = when (kind) {
    StatusKind.CONNECTING ->
        if (!item.isTorrent) item.error?.takeIf { it.isNotBlank() } ?: "Connecting"
        else if (item.error == TorrentEngine.NO_PEERS) "No peers yet · still searching"
        else "Finding peers"
    StatusKind.SAVING -> "Saving file · ${maxOf(item.savingPercent, 0)}%"
    StatusKind.RUNNING ->
        if (compact) (if (item.hasKnownSize) "Downloading · ${item.percent}%" else "Downloading") + torrentPeers(item)
        else if (item.hasKnownSize) "${item.percent}% · ${formatSpeed(item.speedBytesPerSec)}" + torrentPeers(item)
        else formatSpeed(item.speedBytesPerSec) + torrentPeers(item)
    StatusKind.QUEUED -> "Waiting in queue"
    StatusKind.WAITING -> item.error?.takeIf { it.isNotBlank() } ?: "Waiting for network"
    StatusKind.PAUSED ->
        if (item.isTorrent && item.error == TorrentEngine.CHOOSE_FILES) "Choose files · tap resume"
        else if (item.resumable == false) "Paused · restarts on resume"
        else if (item.hasKnownSize) "Paused · ${item.percent}%" else "Paused"
    StatusKind.FAILED -> "Failed"
    StatusKind.COMPLETED -> "Completed"
    StatusKind.SEEDING -> {
        val seed = item.seeding
        if (seed != null && seed.uploadSpeed > 0) "Seeding · ${formatSpeed(seed.uploadSpeed)} up" else "Seeding · ratio ${"%.2f".format(seed?.ratio ?: 0f)}"
    }
    StatusKind.CANCELED -> "Canceled"
}

/**
 * 12 sp status text: green while running / completed, gray when paused or waiting.
 * After a resume the engine really waits in the queue (no download yet), then the text fades into "Connecting" and the speed text. Kinds change with a 380 ms cross-fade (same duration and easing as the progress bar colour);
 * every kind has its own colour, and one font weight is used everywhere so the text never jumps in width.
 */
@Composable
internal fun StatusLine(item: DownloadItem, compact: Boolean = false) {
    val c = Downix.colors
    val kind = when (item.state) {
        DownloadState.DOWNLOADING -> when {
            item.savingPercent >= 0 -> StatusKind.SAVING
            item.speedBytesPerSec <= 0 -> StatusKind.CONNECTING
            else -> StatusKind.RUNNING
        }
        DownloadState.QUEUED -> StatusKind.QUEUED
        DownloadState.WAITING -> StatusKind.WAITING
        DownloadState.PAUSED -> StatusKind.PAUSED
        DownloadState.FAILED -> StatusKind.FAILED
        DownloadState.COMPLETED -> if (item.seeding != null) StatusKind.SEEDING else StatusKind.COMPLETED
        DownloadState.CANCELED -> StatusKind.CANCELED
    }
    // Plain text (no cross-fade): a cross-fade is a whole animation machine per card, which made scrolling heavy.
    val color = when (kind) {
        StatusKind.CONNECTING, StatusKind.RUNNING, StatusKind.SAVING, StatusKind.COMPLETED, StatusKind.SEEDING -> c.green
        StatusKind.FAILED -> c.red
        else -> c.textSecondary
    }
    Text(
        statusText(kind, item, compact),
        color = color,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** 3725 -> "01:02:05", 155 -> "02:35". */
private fun formatClock(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(java.util.Locale.US, "%02d:%02d", m, s)
}

/** "5m 12s" / "1h 05m" / "42s": how long a finished download really ran. */
internal fun formatTaken(ms: Long): String {
    val total = maxOf(1L, (ms + 500L) / 1000L)
    return when {
        total < 60 -> "${total}s"
        total < 3600 -> "${total / 60}m ${total % 60}s"
        else -> "${total / 3600}h ${String.format(java.util.Locale.US, "%02d", (total % 3600) / 60)}m"
    }
}

/** " · 02:35" right after the size / "left" text: same 11 sp gray, counting while it downloads, still when paused. */
@Composable
private fun RunTimer(item: DownloadItem) {
    val c = Downix.colors
    val running = item.state == DownloadState.DOWNLOADING && item.clockOrigin >= 0L
    if (!running && item.activeMs <= 0L) return
    Text(" · ", color = c.textSecondary, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1)
    if (running) RunningClockText(item.clockOrigin, c.textSecondary) else ClockText(item.activeMs, c.textSecondary)
}

/**
 * The only thing that changes every second. It owns its own state, so only this small text is redrawn each
 * tick: the card, the list and the download itself are not touched.
 */
@Composable
private fun RunningClockText(origin: Long, color: Color) {
    var ms by remember(origin) { mutableStateOf(SystemClock.elapsedRealtime() - origin) }
    LaunchedEffect(origin) {
        while (true) {
            val now = SystemClock.elapsedRealtime() - origin
            ms = now
            delay(1000L - (now % 1000L)) // tick on the second, so the clock never drifts
        }
    }
    ClockText(ms, color)
}

@Composable
private fun ClockText(ms: Long, color: Color) {
    Text(
        formatClock(ms),
        color = color,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        maxLines = 1
    )
}

/** Small rounded tile on a finished card: icon + label above, value below ("Avg speed" / "Time taken"). */
@Composable
internal fun StatTile(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    val c = Downix.colors
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.text.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.textSecondary, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = c.textSecondary, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
        }
        Text(
            value,
            color = c.text,
            fontSize = 9.5.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // 13 dp icon + 5 dp gap = 18 dp, so the value lines up with the label text, not the icon
            modifier = Modifier.padding(start = 18.dp)
        )
    }
}

/** 34 dp glass tile with a thin file-type icon. */
@Composable
internal fun FileTile(fileName: String) {
    val c = Downix.colors
    Box(Modifier.size(34.dp).glass(RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
        Icon(fileKind(fileName), null, tint = c.text, modifier = Modifier.size(17.dp))
    }
}

private fun fileKind(name: String): ImageVector =
    when (name.substringAfterLast('.', "").lowercase()) {
        "mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "m4v" -> DownixIcons.FileVideo
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "svg" -> DownixIcons.FileImage
        "mp3", "wav", "flac", "aac", "m4a", "ogg", "opus" -> DownixIcons.FileAudio
        "zip", "rar", "7z", "tar", "gz", "xz" -> DownixIcons.FileZip
        "apk", "aab", "xapk" -> DownixIcons.FileApp
        "pdf", "doc", "docx", "txt", "xls", "xlsx", "ppt", "pptx", "epub" -> DownixIcons.FileDoc
        else -> DownixIcons.FileOther
    }

/**
 * Flat 6 dp progress bar: a rounded track with a solid, rounded fill in the bar colour (no gloss, no border,
 * no sheen), so it looks clean and costs almost nothing to draw. The fill follows the progress with a smooth
 * ease-out. Unknown size ([indeterminate]) = a solid segment gliding across the track.
 * [active] is kept so old calls still compile.
 */
@Composable
internal fun GlassProgress(
    progress: Float,
    indeterminate: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    active: Boolean = true
) {
    val c = Downix.colors
    val animated by animateFloatAsState(progress, tween(500, easing = LinearOutSlowInEasing), label = "progress")
    val shownColor by animateColorAsState(color, tween(380, easing = FastOutSlowInEasing), label = "barColor")
    // the endless sweep stops while a popup is open (the screen behind is blurred; a moving bar would force a re-blur every frame)
    val x = if (indeterminate && active && PopupLayers.count == 0) {
        val sweep = rememberInfiniteTransition(label = "sweep")
        sweep.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
            label = "sweepX"
        )
    } else null

    Box(
        modifier
            .fillMaxWidth()
            .height(6.dp)
            .drawBehind {
                val r = CornerRadius(size.height / 2f)
                drawRoundRect(color = c.track, cornerRadius = r)
                if (x != null) {
                    val w = size.width * 0.3f
                    val start = (size.width + w) * x.value - w
                    val left = start.coerceAtLeast(0f)
                    val right = (start + w).coerceAtMost(size.width)
                    if (right > left) {
                        drawRoundRect(
                            color = shownColor,
                            topLeft = Offset(left, 0f),
                            size = Size(right - left, size.height),
                            cornerRadius = r
                        )
                    }
                } else {
                    val fill = size.width * animated.coerceIn(0f, 1f)
                    if (fill > 0.5f) {
                        // never narrower than the bar is high, so the rounded end always looks right
                        drawRoundRect(
                            color = shownColor,
                            size = Size(maxOf(fill, size.height), size.height),
                            cornerRadius = r
                        )
                    }
                }
            }
    )
}

/* ------------------------------------------------------------------ */
/*  Dialogs                                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun AddLinkDialog(
    initial: String,
    onFindDuplicate: suspend (String) -> DownloadItem?,
    onDismiss: () -> Unit,
    onSubmit: (url: String, fileName: String?) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    var text by remember { mutableStateOf(initial) }
    var name by remember { mutableStateOf("") }
    // true once the person typed their own file name; then the name found from the link is never put over it
    var nameEditedByUser by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var duplicate by remember { mutableStateOf<DownloadItem?>(null) }
    var checking by remember { mutableStateOf(false) }
    var probe by remember { mutableStateOf<LinkProbe?>(null) }
    val checkJob = remember { arrayOfNulls<Job>(1) } // the running check, so a newer one (or an edit) can replace it
    val canDownload = probe?.status == ProbeStatus.OK || probe?.status == ProbeStatus.WARN
    // Filled from inside the popup window (see below): hides the keyboard of THAT window.
    val hideKeyboard = remember { arrayOf<() -> Unit>({}) }

    fun connect() {
        val value = text.trim()
        if (!DownloadEngine.isValidUrl(value)) {
            showError = true
            return
        }
        hideKeyboard[0]() // keyboard goes down as soon as Connect starts
        probe = null
        checking = true
        checkJob[0]?.cancel()
        checkJob[0] = scope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            val result = LinkChecker.check(value)
            // The loading state always stays visible for 1.5 s, then the result (ok or error) appears.
            val remaining = CHECK_MIN_MS - (SystemClock.elapsedRealtime() - startedAt)
            if (remaining > 0) delay(remaining)
            checking = false
            // Ignore the answer if the link was edited while checking.
            if (value == text.trim()) {
                probe = result
                // Show the real file name of the link in the name box (unless the person wrote their own).
                if (!nameEditedByUser) name = result.fileName.orEmpty()
            }
        }
    }

    /** Any change of the link throws away an old / running check. */
    fun resetCheck() {
        checkJob[0]?.cancel()
        checking = false
        showError = false
        duplicate = null
        probe = null
        if (!nameEditedByUser) name = "" // old link's name must not stay for a new link
    }

    /** A pasted (or prefilled) link connects by itself, no tap on Connect needed. */
    fun autoConnect() {
        if (DownloadEngine.isValidUrl(text.trim())) connect()
    }

    LaunchedEffect(Unit) {
        delay(300) // after the popup has finished opening, so the keyboard does not make it jump
        // Opened with a link already in the box (From clipboard, shared / opened from another app): connect at once.
        // Otherwise the box is empty: bring up the keyboard for typing / pasting.
        if (DownloadEngine.isValidUrl(initial.trim())) autoConnect() else runCatching { focus.requestFocus() }
    }

    fun submit(skipDuplicateCheck: Boolean = false) {
        val value = text.trim()
        if (!DownloadEngine.isValidUrl(value)) {
            showError = true
            return
        }
        if (!canDownload) return
        // Own name only if the person typed it; otherwise the engine takes the server's name (same as shown).
        val customName = if (nameEditedByUser) name.trim().ifBlank { null } else null
        if (skipDuplicateCheck) {
            onSubmit(value, customName)
            return
        }
        scope.launch {
            val existing = onFindDuplicate(value)
            if (existing == null) onSubmit(value, customName) else duplicate = existing
        }
    }

    GlassCenterDialog(onDismiss = onDismiss, title = "Add link") {
        val c = Downix.colors
        val dialogView = LocalView.current
        val dialogFocus = LocalFocusManager.current
        SideEffect {
            hideKeyboard[0] = {
                dialogFocus.clearFocus(force = true)
                (dialogView.context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                    as android.view.inputmethod.InputMethodManager)
                    .hideSoftInputFromWindow(dialogView.windowToken, 0)
            }
        }
        GlassField(
            value = text,
            onValueChange = { new ->
                val pasted = new.length - text.length >= PASTE_MIN_CHARS
                // A whole sentence pasted: keep only the web link inside it.
                text = if (pasted && !DownloadEngine.isValidUrl(new.trim())) extractLink(new) ?: new else new
                resetCheck()
                if (pasted) autoConnect()
            },
            placeholder = "File link",
            isError = showError,
            focusRequester = focus,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            trailing = {
                // Empty box: paste button. As soon as there is text: one tap clears the box.
                AnimatedContent(
                    targetState = text.isNotEmpty(),
                    transitionSpec = {
                        (fadeIn(tween(140)) + scaleIn(initialScale = 0.7f, animationSpec = tween(140))) togetherWith
                            (fadeOut(tween(90)) + scaleOut(targetScale = 0.7f, animationSpec = tween(90)))
                    },
                    label = "fieldAction"
                ) { hasText ->
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (hasText) {
                                    text = ""
                                    runCatching { focus.requestFocus() }
                                    resetCheck()
                                } else {
                                    clipboard.getText()?.text?.let {
                                        text = extractLink(it) ?: it.trim()
                                    }
                                    resetCheck()
                                    autoConnect() // pasted: connect by itself
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (hasText) DownixIcons.Close else DownixIcons.Clipboard,
                            contentDescription = if (hasText) "Clear text" else "Paste from clipboard",
                            tint = c.text,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )
        if (showError) {
            Spacer(Modifier.height(6.dp))
            Text("That doesn't look like a valid link. Check it and try again.", color = c.red, fontSize = 11.sp)
        }

        Spacer(Modifier.height(10.dp))
        GlassField(
            value = name,
            onValueChange = {
                name = it
                nameEditedByUser = it.isNotBlank()
            },
            placeholder = if (checking) "Getting file name..." else "File name",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (canDownload) submit() else connect() })
        )

        duplicate?.let { existing ->
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(12.dp)) {
                Text("Already in your list", color = c.paused, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${existing.fileName.ifBlank { "This link" }}, ${stateLabel(existing).lowercase()}",
                    color = c.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        // Status line: a short hint, the checking message, or the result of the check (fades between them).
        Crossfade(targetState = checking to probe, animationSpec = tween(180), label = "linkStatus") { (isChecking, result) ->
            // two lines of room: the result messages are 1 or 2 lines long, so the popup keeps the same height
            Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                when {
                    isChecking -> Text("Checking the link...", color = c.textSecondary, fontSize = 11.sp)
                    result != null -> {
                        val color = when (result.status) {
                            // Connected: whole line green if the server can resume, red if it can not.
                            ProbeStatus.OK -> if (result.resumable == false) c.red else c.green
                            ProbeStatus.WARN -> c.paused
                            ProbeStatus.FAIL -> c.red
                        }
                        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(8.dp))
                        Text(result.message, color = color, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    }
                    else -> Text("Tap Connect to check the link first.", color = c.textSecondary, fontSize = 11.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        val actionMode = when {
            checking -> ActionMode.CHECKING
            canDownload -> ActionMode.READY
            else -> ActionMode.CONNECT
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Cancel", onClick = onDismiss, outlineRed = true, modifier = Modifier.weight(1f))
            MorphActionButton(
                mode = actionMode,
                label = when (actionMode) {
                    ActionMode.CHECKING -> "Connecting"
                    ActionMode.READY -> if (duplicate != null) "Download again" else "Download"
                    ActionMode.CONNECT -> if (probe != null) "Connect again" else "Connect"
                },
                enabled = when (actionMode) {
                    ActionMode.CHECKING -> false
                    ActionMode.READY -> true
                    ActionMode.CONNECT -> text.isNotBlank()
                },
                onClick = {
                    when (actionMode) {
                        ActionMode.READY -> if (duplicate != null) submit(skipDuplicateCheck = true) else submit()
                        else -> connect()
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

internal enum class ActionMode { CONNECT, CHECKING, READY }

/**
 * One button that does two jobs in the Add link popup: it starts as a white "Connect", shows a small
 * spinner while the link is checked, then turns green and becomes "Download". The colour fades and the
 * label slides out / in, so the two never overlap or clash.
 */
@Composable
internal fun MorphActionButton(
    mode: ActionMode,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Downix.colors
    val ready = mode == ActionMode.READY
    val fill by animateColorAsState(if (ready) c.green else Color.White, tween(280), label = "actionFill")
    val border by animateColorAsState(if (ready) c.green else c.whiteBorder, tween(280), label = "actionBorder")
    val alpha by animateFloatAsState(if (enabled) 1f else 0.4f, tween(180), label = "actionAlpha")
    Box(
        modifier
            .pressable(enabled = enabled, onClick = onClick)
            .alpha(alpha)
            .heightIn(min = 42.dp)
            .clip(CircleShape)
            .background(fill, CircleShape)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = mode to label,
            transitionSpec = {
                (fadeIn(tween(180, delayMillis = 90)) + slideInVertically(tween(220, delayMillis = 60)) { it / 2 }) togetherWith
                    (fadeOut(tween(90)) + slideOutVertically(tween(160)) { -it / 2 })
            },
            contentAlignment = Alignment.Center,
            label = "actionLabel"
        ) { (shownMode, shownLabel) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (shownMode == ActionMode.CHECKING) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.Black)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    shownLabel,
                    color = if (shownMode == ActionMode.READY) c.onGreen else Color.Black,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ConfirmClearDialog(onCancel: () -> Unit, onClear: () -> Unit) {
    GlassBottomSheet(onDismiss = onCancel, title = "Clear finished downloads?", instant = true) {
        Text(
            "Completed, failed and cancelled downloads will be removed from the list. Files already saved on your phone are not deleted.",
            color = Downix.colors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Cancel", onClick = onCancel, modifier = Modifier.weight(1f))
            PillButton("Clear", onClick = onClear, danger = true, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ConfirmRetryDialog(item: DownloadItem, onNo: () -> Unit, onYes: () -> Unit) {
    GlassBottomSheet(onDismiss = onNo, title = "Download again?", instant = true) {
        Text(
            if (item.isCompleted) {
                "${item.fileName.ifBlank { "This file" }} is already downloaded. Do you want to download this file again?"
            } else if (item.state == DownloadState.FAILED) {
                "${item.fileName.ifBlank { "This file" }} failed to download. Do you want to start the download again from the beginning?"
            } else {
                "${item.fileName.ifBlank { "This file" }} will start again from the beginning. The part already downloaded will be deleted."
            },
            color = Downix.colors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("No", onClick = onNo, modifier = Modifier.weight(1f), primary = false)
            PillButton("Yes, download", onClick = onYes, modifier = Modifier.weight(1f), danger = true)
        }
    }
}

/** Shown before pausing a link whose server can not resume: the download would start again from the beginning. */
@Composable
private fun ConfirmPauseDialog(fileName: String, count: Int, onKeep: () -> Unit, onPause: () -> Unit) {
    GlassBottomSheet(
        onDismiss = onKeep,
        title = if (count > 1) "Pause all downloads?" else "Pause this download?",
        instant = true
    ) {
        Text(
            if (count > 1) {
                "$count of your running downloads do not support resume. If you pause everything, those $count will " +
                    "start again from the beginning when you continue, and the part already downloaded will be lost."
            } else {
                "${fileName.ifBlank { "This download" }} does not support resume. If you pause it, it will start again " +
                    "from the beginning when you continue, and the part already downloaded will be lost."
            },
            color = Downix.colors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Keep downloading", onClick = onKeep, modifier = Modifier.weight(1f))
            PillButton("Pause anyway", onClick = onPause, danger = true, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ConfirmCancelDialog(fileName: String, onKeep: () -> Unit, onCancelDownload: () -> Unit) {
    GlassBottomSheet(onDismiss = onKeep, title = "Cancel this download?", instant = true) {
        Text(
            "${fileName.ifBlank { "This file" }} will be removed and the part already downloaded will be deleted.",
            color = Downix.colors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Keep", onClick = onKeep, modifier = Modifier.weight(1f))
            PillButton("Cancel download", onClick = onCancelDownload, danger = true, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * Full-screen Settings (design: settings-day / settings-dark): glass top bar with a back arrow,
 * white section pills, one glass group per section, white "Done" button at the bottom.
 */
@Composable
private fun SettingsScreen(
    settings: AppSettings,
    updateState: UpdateState,
    updatesConfigured: Boolean,
    onApply: (AppSettings) -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val c = Downix.colors
    val context = LocalContext.current
    // Every change is saved at once: no Apply button.
    val showMessage = onMessage
    BackHandler(onBack = onClose)

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            if (SaveLocation.keepAccess(context, uri)) onApply(settings.copy(downloadFolder = uri.toString()))
            else showMessage("Can't use this folder, choose another one")
        }
    }

    // Battery: is Downix allowed to run without limits in the background? (re-checked every time we come back)
    val powerManager = remember { context.getSystemService(PowerManager::class.java) }
    var unrestricted by remember { mutableStateOf(powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        unrestricted = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        onPauseOrDispose { }
    }

    // The full screen sits on top of the list: swallow touches so nothing behind it reacts.
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
    ) {
        DownixBackground {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                // Top bar
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 0.dp)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlainIconButton(
                        icon = DownixIcons.Back,
                        description = "Back",
                        tint = c.text,
                        onClick = onClose
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Settings", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                }

                // The credit sits in the middle of the free space under the settings (or just after them
                // on a small screen, where the page scrolls).
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    val density = LocalDensity.current
                    val viewportPx = with(density) { maxHeight.roundToPx() }
                    var contentPx by remember { mutableStateOf(0) }
                    var creditPx by remember { mutableStateOf(0) }
                    val gap = if (contentPx > 0 && creditPx > 0) {
                        with(density) { ((viewportPx - contentPx - creditPx) / 2).toDp() }.coerceAtLeast(20.dp)
                    } else 20.dp
                    val settingsScroll = rememberScrollState()
                    Column(Modifier.fillMaxSize().scrollEdgeFade(settingsScroll).verticalScroll(settingsScroll)) {
                        Column(Modifier.onSizeChanged { contentPx = it.height }.padding(bottom = 8.dp)) {
                        SettingSection("General", first = true)
                        SettingGroup {
                            SettingRow(
                                title = SettingNames.DOWNLOAD_FOLDER,
                                subtitle = SaveLocation.folderPath(settings.downloadFolder)
                            ) {
                                PillButton(
                                    "Change",
                                    onClick = {
                                        runCatching { folderLauncher.launch(null) }
                                            .onFailure { showMessage("No folder picker found on this phone") }
                                    }
                                )
                            }
                            SettingDivider()
                            SettingRow(title = SettingNames.MAX_PARALLEL, subtitle = "Files at the same time") {
                                Stepper(
                                    value = settings.maxParallel,
                                    min = AppSettings.MIN_PARALLEL,
                                    max = AppSettings.MAX_PARALLEL,
                                    onChange = { onApply(settings.copy(maxParallel = it)) }
                                )
                            }
                            SettingDivider()
                            SettingRow(
                                title = "Background downloads",
                                subtitle = if (unrestricted) "On: full speed with the screen off"
                                else "Off: battery is optimized, speed can drop with the screen off"
                            ) {
                                GlassSwitch(unrestricted) { wantOn ->
                                    if (wantOn) {
                                        // ON: the system shows its own "Allow Downify to run in background?" box.
                                        val pkg = Uri.parse("package:${context.packageName}")
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg))
                                        }.onFailure {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                            }.onFailure { showMessage("Open phone Settings, Apps, Downify, Battery, Unrestricted") }
                                        }
                                    } else {
                                        // OFF: Android does not let an app take this permission back by itself,
                                        // so open the system list where Downix can be set to "Optimized".
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                        }.onFailure { showMessage("Open phone Settings, Apps, Downify, Battery, Optimized") }
                                    }
                                }
                            }
                        }

                        SettingSection("Torrents")
                        SettingGroup {
                            SettingRow(title = SettingNames.MAX_TORRENTS, subtitle = "Torrents at the same time, the rest wait") {
                                Stepper(
                                    value = settings.maxTorrents,
                                    min = AppSettings.MIN_TORRENTS,
                                    max = AppSettings.MAX_TORRENTS,
                                    onChange = { onApply(settings.copy(maxTorrents = it)) }
                                )
                            }
                            SettingDivider()
                            SettingRow(title = SettingNames.TORRENT_DOWN, subtitle = "Per second, all torrents together") {
                                Stepper(
                                    value = TorrentLimits.indexOf(TorrentLimits.SPEED_KB, settings.torrentDownKb),
                                    min = 0,
                                    max = TorrentLimits.SPEED_KB.lastIndex,
                                    onChange = { onApply(settings.copy(torrentDownKb = TorrentLimits.SPEED_KB[it])) },
                                    label = { TorrentLimits.speedLabel(TorrentLimits.SPEED_KB[it]) }
                                )
                            }
                            SettingDivider()
                            SettingRow(title = SettingNames.TORRENT_UP, subtitle = "Per second, all torrents together") {
                                Stepper(
                                    value = TorrentLimits.indexOf(TorrentLimits.SPEED_KB, settings.torrentUpKb),
                                    min = 0,
                                    max = TorrentLimits.SPEED_KB.lastIndex,
                                    onChange = { onApply(settings.copy(torrentUpKb = TorrentLimits.SPEED_KB[it])) },
                                    label = { TorrentLimits.speedLabel(TorrentLimits.SPEED_KB[it]) }
                                )
                            }
                            SettingDivider()
                            SettingRow(title = SettingNames.TORRENT_DHT, subtitle = "Find more peers without a tracker") {
                                GlassSwitch(settings.torrentDht) { onApply(settings.copy(torrentDht = it)) }
                            }
                            SettingDivider()
                            SettingRow(title = SettingNames.TORRENT_SEEDING, subtitle = "Keep sharing a finished torrent") {
                                GlassSwitch(settings.torrentSeeding) { onApply(settings.copy(torrentSeeding = it)) }
                            }
                            if (settings.torrentSeeding) {
                                SettingDivider()
                                SettingRow(title = SettingNames.SEED_WIFI_ONLY, subtitle = "No sharing on mobile data") {
                                    GlassSwitch(settings.seedWifiOnly) { onApply(settings.copy(seedWifiOnly = it)) }
                                }
                                SettingDivider()
                                SettingRow(title = SettingNames.SEED_RATIO, subtitle = "Uploaded size divided by torrent size") {
                                    Stepper(
                                        value = TorrentLimits.indexOf(TorrentLimits.RATIOS_X10, settings.seedRatioX10),
                                        min = 0,
                                        max = TorrentLimits.RATIOS_X10.lastIndex,
                                        onChange = { onApply(settings.copy(seedRatioX10 = TorrentLimits.RATIOS_X10[it])) },
                                        label = { TorrentLimits.ratioLabel(TorrentLimits.RATIOS_X10[it]) }
                                    )
                                }
                                SettingDivider()
                                SettingRow(title = SettingNames.SEED_HOURS, subtitle = "Whichever comes first stops it") {
                                    Stepper(
                                        value = TorrentLimits.indexOf(TorrentLimits.HOURS, settings.seedHours),
                                        min = 0,
                                        max = TorrentLimits.HOURS.lastIndex,
                                        onChange = { onApply(settings.copy(seedHours = TorrentLimits.HOURS[it])) },
                                        label = { TorrentLimits.hoursLabel(TorrentLimits.HOURS[it]) }
                                    )
                                }
                            }
                        }

                        SettingSection("Network and alerts")
                        SettingGroup {
                            SettingRow(title = SettingNames.WIFI_ONLY, subtitle = "Never use mobile data") {
                                GlassSwitch(settings.wifiOnly) { onApply(settings.copy(wifiOnly = it)) }
                            }
                            SettingDivider()
                            SettingRow(title = SettingNames.NOTIFICATIONS, subtitle = "When finished or failed") {
                                GlassSwitch(settings.notifications) { onApply(settings.copy(notifications = it)) }
                            }
                        }

                        SettingSection("Updates")
                        SettingGroup {
                            UpdateSettingsRow(
                                state = updateState,
                                configured = updatesConfigured,
                                onCheck = onCheckUpdate,
                                onOpen = onOpenUpdate,
                                onInstall = onInstallUpdate
                            )
                        }
                        }
                        Spacer(Modifier.height(gap))
                        DeveloperCredit(Modifier.onSizeChanged { creditPx = it.height })
                        Spacer(Modifier.height(gap))
                    }
                }

            }
        }
    }
}

/** Bold headline above a settings group (no background). */
@Composable
private fun SettingSection(title: String, first: Boolean = false) {
    Text(
        title,
        color = Downix.colors.text,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 24.dp, top = if (first) 10.dp else 28.dp, bottom = 12.dp)
    )
}

/** One glass group per section (radius 16, side margin 12). */
@Composable
private fun SettingGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .glass(RoundedCornerShape(22.dp)),
        content = content
    )
}

@Composable
internal fun SettingRow(title: String, subtitle: String, control: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = Downix.colors.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotEmpty()) Text(
                subtitle,
                color = Downix.colors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        control()
    }
}

@Composable
internal fun SettingDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Downix.colors.divider))
}

/**
 * Compact "-" / "+" with the number between them. Small 14 dp icons, but a clear tap animation:
 * a quick squeeze on press, a soft glow ring that pops out, and the number rolls up / down.
 */
@Composable
private fun Stepper(value: Int, min: Int, max: Int, onChange: (Int) -> Unit, label: (Int) -> String = { "$it" }) {
    val c = Downix.colors
    // The 36 dp tap boxes leave empty space around the icons: shift the row so the "+" ends at the
    // same right edge as the buttons and switches in the other rows.
    Row(Modifier.offset(x = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        StepButton(DownixIcons.Minus, "Fewer downloads", enabled = value > min) { onChange(value - 1) }
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                val up = targetState > initialState
                (slideInVertically(tween(180)) { if (up) it else -it } + fadeIn(tween(180))) togetherWith
                    (slideOutVertically(tween(180)) { if (up) -it else it } + fadeOut(tween(120)))
            },
            contentAlignment = Alignment.Center,
            modifier = Modifier.widthIn(min = 26.dp),
            label = "stepperValue"
        ) { shown ->
            Text(
                label(shown),
                color = c.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        StepButton(DownixIcons.Plus, "More downloads", enabled = value < max) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Downix.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.6f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 700f),
        label = "stepScale"
    )
    val ring by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(if (pressed) 90 else 260),
        label = "stepRing"
    )
    val alpha by animateFloatAsState(if (enabled) 1f else 0.3f, tween(200), label = "stepAlpha")
    Box(
        Modifier
            .size(44.dp)
            .graphicsLayer { this.alpha = alpha }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .drawBehind {
                // soft ring behind the icon while pressed
                drawCircle(c.text.copy(alpha = 0.16f * ring), radius = size.minDimension / 2f * (0.55f + 0.45f * ring))
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = c.text,
            modifier = Modifier.size(18.dp).graphicsLayer { scaleX = scale; scaleY = scale }
        )
    }
}

/** Toggle 38x22: ON = white track + black knob, OFF = gray track + gray knob. */
@Composable
internal fun GlassSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = Downix.colors
    val knobX by animateDpAsState(if (checked) 23.dp else 3.dp, tween(160), label = "toggleKnob")
    val track = RoundedCornerShape(13.dp)
    Box(
        Modifier
            .offset(x = 1.dp) // 40 dp tap box, 38 dp switch: its right edge lines up with the other rows
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(width = 46.dp, height = 26.dp)
                .clip(track)
                .background(if (checked) Color.White else c.toggleOffTrack, track)
                .border(1.dp, if (checked) c.whiteBorder else c.toggleOffBorder, track),
            contentAlignment = Alignment.CenterStart // knob is centred vertically; only x moves
        ) {
            Box(
                Modifier
                    .offset(x = knobX)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color.Black else c.paused, CircleShape)
            )
        }
    }
}

/** Shown under the header while the phone has no internet. */
@Composable
private fun OfflineBanner() {
    Row(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.WifiOff, null, tint = Downix.colors.paused, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "No internet connection. Downloads continue when you are back online.",
            color = Downix.colors.text,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Helpers                                                            */
/* ------------------------------------------------------------------ */

private fun appVersion(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
} catch (e: Exception) {
    ""
}

/** Starts the system installer for the downloaded update and explains the one case that needs a user action. */
private fun installUpdate(context: Context, vm: MainViewModel, onMessage: (String) -> Unit) {
    when (vm.installUpdate(context)) {
        InstallStart.STARTED -> Unit
        InstallStart.NEEDS_PERMISSION -> onMessage("Allow Downify to install apps, then come back and tap Install")
        InstallStart.FAILED -> onMessage("Could not start the installer")
    }
}

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun openDownloaded(context: Context, target: String?, onMessage: (String) -> Unit = {}) {
    // A multi-file torrent opens its folder (the target starts with FOLDER_TAG), everything else opens the file.
    if (target != null && target.startsWith(FOLDER_TAG)) {
        openTorrentFolder(context, target.removePrefix(FOLDER_TAG))
    } else {
        openSavedFile(context, target)
    }
}
