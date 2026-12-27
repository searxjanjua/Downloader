package com.example

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DownloadStatus
import com.example.model.MainTab
import com.example.ui.ClipPulseViewModel
import com.example.ui.components.AnimatedAuroraWallpaper
import com.example.ui.components.FolderPickerBottomSheet
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FetchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeIntroScreen
import com.example.ui.theme.ClipPulseTheme
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NightCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SlateSurface
import androidx.compose.foundation.layout.BoxWithConstraints

class MainActivity : ComponentActivity() {

    private val viewModel: ClipPulseViewModel by viewModels {
        val app = application as ClipPulseApp
        ClipPulseViewModel.Factory(app.container.mediaRepository)
    }

    private var showIntroState = mutableStateOf(true)
    private var introSessionKey = mutableIntStateOf(0)
    private var suppressNextRestartIntro = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        showIntroState.value = true
        introSessionKey.intValue += 1

        handleShareIntent(intent)

        setContent {
            ClipPulseTheme {
                val showIntro by showIntroState
                val sessionKey by introSessionKey
                AnimatedContent(
                    targetState = showIntro,
                    transitionSpec = {
                        fadeIn(tween(450)) togetherWith fadeOut(tween(450))
                    },
                    label = "intro_transition"
                ) { displayingIntro ->
                    if (displayingIntro) {
                        key(sessionKey) {
                            WelcomeIntroScreen(
                                onFinished = { showIntroState.value = false }
                            )
                        }
                    } else {
                        ClipPulseRootApp(
                            viewModel = viewModel,
                            onLaunchingExternalIntent = { suppressNextRestartIntro = true }
                        )
                    }
                }
            }
        }
    }

    override fun onRestart() {
        super.onRestart()
        if (suppressNextRestartIntro) {
            suppressNextRestartIntro = false
        } else {
            introSessionKey.intValue += 1
            showIntroState.value = true
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
            viewModel.checkClipboardSuggestion(text)
        }
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                viewModel.selectTab(MainTab.FETCH)
                viewModel.onPasteUrl(shared)
            }
        }
    }
}

@Composable
private fun ClipPulseRootApp(
    viewModel: ClipPulseViewModel,
    onLaunchingExternalIntent: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.downloadsHistory.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var startAfterSafPick by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            val friendlyName = extractFolderDisplayName(treeUri)
            viewModel.onCustomSafFolderPicked(
                uriString = treeUri.toString(),
                displayName = friendlyName,
                startDownloadImmediately = startAfterSafPick
            )
        }
        startAfterSafPick = false
    }

    LaunchedEffect(uiState.statusSnackbar) {
        val msg = uiState.statusSnackbar
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    if (uiState.selectedTab != MainTab.FETCH) {
        BackHandler {
            viewModel.selectTab(MainTab.FETCH)
        }
    }

    val isDownloadingActive = uiState.activeDownload?.status == DownloadStatus.DOWNLOADING ||
        uiState.activeDownload?.status == DownloadStatus.PREPARING

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        AnimatedAuroraWallpaper(scrimAlpha = 0.18f)

        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NightCard,
                        contentColor = FrostWhite,
                        actionColor = NeonCyan,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    ClipPulseBottomBar(
                        selectedTab = uiState.selectedTab,
                        isDownloadingActive = isDownloadingActive,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    ClipPulseNavRail(
                        selectedTab = uiState.selectedTab,
                        isDownloadingActive = isDownloadingActive,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (uiState.selectedTab) {
                        MainTab.FETCH -> FetchScreen(
                            uiState = uiState,
                            prefs = prefs,
                            onUrlChanged = { viewModel.onUrlInputChanged(it) },
                            onPasteClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                viewModel.onPasteUrl(text)
                            },
                            onClearClick = viewModel::clearUrl,
                            onFetchClick = { viewModel.fetchVideoInfo() },
                            onAcceptClipboard = viewModel::acceptClipboardSuggestion,
                            onDismissClipboard = viewModel::dismissClipboardSuggestion,
                            onSelectKind = viewModel::selectMediaKind,
                            onSelectFormat = viewModel::selectFormat,
                            onDownloadClick = viewModel::requestDownloadWithFolderPrompt,
                            onCancelDownload = viewModel::cancelActiveDownload,
                            onDismissActiveDownload = viewModel::dismissActiveDownloadCard,
                            onOpenSavedFile = { uri ->
                                val mime = if (uiState.activeDownload?.kind == com.example.model.MediaKind.AUDIO) {
                                    "audio/*"
                                } else {
                                    "video/*"
                                }
                                onLaunchingExternalIntent()
                                openMediaUri(context, uri, mime)
                            },
                            onOpenSourceBrowser = { url ->
                                onLaunchingExternalIntent()
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        )

                        MainTab.DOWNLOADS -> DownloadsScreen(
                            history = history,
                            activeDownload = uiState.activeDownload,
                            glowEnabled = prefs.neonGlowEnabled,
                            onCancelActive = viewModel::cancelActiveDownload,
                            onDismissActive = viewModel::dismissActiveDownloadCard,
                            onOpenFile = { uri, mime ->
                                onLaunchingExternalIntent()
                                openMediaUri(context, uri, mime)
                            },
                            onShareFile = { uri, mime ->
                                onLaunchingExternalIntent()
                                shareMediaUri(context, uri, mime)
                            },
                            onDeleteItem = viewModel::deleteHistoryItem
                        )

                        MainTab.SETTINGS -> SettingsScreen(
                            prefs = prefs,
                            onPickDefaultFolder = {
                                startAfterSafPick = false
                                onLaunchingExternalIntent()
                                folderPickerLauncher.launch(null)
                            },
                            onToggleAutoClipboard = viewModel::setAutoDetectClipboard,
                            onToggleNeonGlow = viewModel::setNeonGlowEnabled,
                            onSelectDefaultQuality = viewModel::setDefaultQuality,
                            onClearHistory = viewModel::clearAllHistory
                        )
                    }
                }
            }
        }
    }

    // Mandatory pre-download folder chooser bottom sheet
    val formatForSheet = uiState.selectedFormat
    val metaForSheet = uiState.metadata
    if (uiState.showFolderPickerSheet && formatForSheet != null && metaForSheet != null) {
        FolderPickerBottomSheet(
            title = metaForSheet.title,
            selectedFormat = formatForSheet,
            prefs = prefs,
            glowEnabled = prefs.neonGlowEnabled,
            onDismiss = viewModel::dismissFolderPicker,
            onConfirmDestination = { destination -> viewModel.startDownload(destination) },
            onPickCustomSafFolder = {
                startAfterSafPick = true
                onLaunchingExternalIntent()
                folderPickerLauncher.launch(null)
            }
        )
    }
}

@Composable
private fun ClipPulseBottomBar(
    selectedTab: MainTab,
    isDownloadingActive: Boolean,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationBar(
        containerColor = SlateSurface.copy(alpha = 0.80f),
        contentColor = FrostWhite,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            selected = selectedTab == MainTab.FETCH,
            onClick = { onSelectTab(MainTab.FETCH) },
            modifier = Modifier.testTag("nav_tab_fetch"),
            icon = {
                Icon(
                    imageVector = if (selectedTab == MainTab.FETCH) Icons.Rounded.Download else Icons.Outlined.Download,
                    contentDescription = stringResource(R.string.nav_fetch),
                    modifier = Modifier.size(22.dp)
                )
            },
            label = { Text(stringResource(R.string.nav_fetch)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NeonCyan,
                selectedTextColor = NeonCyan,
                indicatorColor = NeonCyan.copy(alpha = 0.16f),
                unselectedIconColor = SilverMist,
                unselectedTextColor = SilverMist
            )
        )

        NavigationBarItem(
            selected = selectedTab == MainTab.DOWNLOADS,
            onClick = { onSelectTab(MainTab.DOWNLOADS) },
            modifier = Modifier.testTag("nav_tab_downloads"),
            icon = {
                BadgedBox(
                    badge = {
                        if (isDownloadingActive) {
                            Badge(containerColor = NeonViolet)
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (selectedTab == MainTab.DOWNLOADS) Icons.Rounded.FolderOpen else Icons.Outlined.FolderOpen,
                        contentDescription = stringResource(R.string.nav_downloads),
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            label = { Text(stringResource(R.string.nav_downloads)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NeonCyan,
                selectedTextColor = NeonCyan,
                indicatorColor = NeonCyan.copy(alpha = 0.16f),
                unselectedIconColor = SilverMist,
                unselectedTextColor = SilverMist
            )
        )

        NavigationBarItem(
            selected = selectedTab == MainTab.SETTINGS,
            onClick = { onSelectTab(MainTab.SETTINGS) },
            modifier = Modifier.testTag("nav_tab_settings"),
            icon = {
                Icon(
                    imageVector = if (selectedTab == MainTab.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    modifier = Modifier.size(22.dp)
                )
            },
            label = { Text(stringResource(R.string.nav_settings)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NeonCyan,
                selectedTextColor = NeonCyan,
                indicatorColor = NeonCyan.copy(alpha = 0.16f),
                unselectedIconColor = SilverMist,
                unselectedTextColor = SilverMist
            )
        )
    }
}

@Composable
private fun ClipPulseNavRail(
    selectedTab: MainTab,
    isDownloadingActive: Boolean,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationRail(
        containerColor = SlateSurface.copy(alpha = 0.80f),
        contentColor = FrostWhite,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
    ) {
        NavigationRailItem(
            selected = selectedTab == MainTab.FETCH,
            onClick = { onSelectTab(MainTab.FETCH) },
            icon = {
                Icon(
                    imageVector = if (selectedTab == MainTab.FETCH) Icons.Rounded.Download else Icons.Outlined.Download,
                    contentDescription = stringResource(R.string.nav_fetch)
                )
            },
            label = { Text(stringResource(R.string.nav_fetch)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = NeonCyan,
                selectedTextColor = NeonCyan,
                indicatorColor = NeonCyan.copy(alpha = 0.16f),
                unselectedIconColor = SilverMist,
                unselectedTextColor = SilverMist
            )
        )
        NavigationRailItem(
            selected = selectedTab == MainTab.DOWNLOADS,
            onClick = { onSelectTab(MainTab.DOWNLOADS) },
            icon = {
                BadgedBox(
                    badge = { if (isDownloadingActive) Badge(containerColor = NeonViolet) }
                ) {
                    Icon(
                        imageVector = if (selectedTab == MainTab.DOWNLOADS) Icons.Rounded.FolderOpen else Icons.Outlined.FolderOpen,
                        contentDescription = stringResource(R.string.nav_downloads)
                    )
                }
            },
            label = { Text(stringResource(R.string.nav_downloads)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = NeonCyan,
                selectedTextColor = NeonCyan,
                indicatorColor = NeonCyan.copy(alpha = 0.16f),
                unselectedIconColor = SilverMist,
                unselectedTextColor = SilverMist
            )
        )
        NavigationRailItem(
            selected = selectedTab == MainTab.SETTINGS,
            onClick = { onSelectTab(MainTab.SETTINGS) },
            icon = {
                Icon(
                    imageVector = if (selectedTab == MainTab.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.nav_settings)
                )
            },
            label = { Text(stringResource(R.string.nav_settings)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = NeonCyan,
                selectedTextColor = NeonCyan,
                indicatorColor = NeonCyan.copy(alpha = 0.16f),
                unselectedIconColor = SilverMist,
                unselectedTextColor = SilverMist
            )
        )
    }
}

private fun extractFolderDisplayName(treeUri: Uri): String {
    return runCatching {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val afterColon = docId.substringAfter(':', docId)
        afterColon.substringAfterLast('/').ifBlank { afterColon }
    }.getOrDefault("Selected Folder")
}

private fun openMediaUri(context: Context, uriString: String, mimeType: String) {
    runCatching {
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open with"))
    }
}

private fun shareMediaUri(context: Context, uriString: String, mimeType: String) {
    runCatching {
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share media"))
    }
}
