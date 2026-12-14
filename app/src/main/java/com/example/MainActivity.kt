package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.chess.PgnCodec
import com.example.model.AppTab
import com.example.model.GameSource
import com.example.ui.components.GameAnalysisLoaderDialog
import com.example.ui.screens.AnalyzerScreen
import com.example.ui.screens.EngineScreen
import com.example.ui.screens.ImportScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.StudyScreen
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.KnightLabTheme
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.KnightLabViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: KnightLabViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            KnightLabTheme {
                KnightLabApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavSpec(
    val tab: AppTab,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavSpec(AppTab.ANALYZE, R.string.nav_analyze, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    NavSpec(AppTab.STUDY, R.string.nav_study, Icons.Filled.School, Icons.Outlined.School),
    NavSpec(AppTab.IMPORT, R.string.nav_import, Icons.Filled.CloudDownload, Icons.Outlined.CloudDownload),
    NavSpec(AppTab.LIBRARY, R.string.nav_library, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
    NavSpec(AppTab.ENGINE, R.string.nav_engine, Icons.Filled.Memory, Icons.Outlined.Memory)
)

@Composable
fun KnightLabApp(viewModel: KnightLabViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedGames by viewModel.savedGames.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var pastedPgnText by rememberSaveable { mutableStateOf("") }
    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    var importFileTarget by remember { mutableStateOf("paste") }

    // Pause native engine automatically when app goes to background to save Android battery
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> viewModel.pauseEngine()
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForeground()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back button returns from secondary tabs to primary Analyze board
    BackHandler(enabled = state.activeTab != AppTab.ANALYZE) {
        viewModel.selectTab(AppTab.ANALYZE)
    }

    // Zero-permission Android SAF launcher for opening .pgn files
    val openPgnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                val parts = PgnCodec.splitMultiGamePgn(content)
                if (importFileTarget == "library" || parts.size > 1) {
                    viewModel.batchSavePgns(content, GameSource.FILE)
                    if (importFileTarget == "paste") pastedPgnText = content
                } else {
                    pastedPgnText = content
                    viewModel.showToast("Loaded .pgn file. Tap Load in Analyzer or Save Offline.")
                }
            }
        } catch (_: Exception) {
            viewModel.showToast("Could not read the selected .pgn file.")
        }
    }

    // Zero-permission Android SAF launcher for exporting .pgn files
    val createPgnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-chess-pgn")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri == null || content == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
            viewModel.showToast("Exported .pgn file successfully.")
        } catch (_: Exception) {
            viewModel.showToast("Could not write .pgn file.")
        }
    }

    fun triggerExportPgn(filename: String, content: String) {
        pendingExportContent = content
        val finalName = if (filename.endsWith(".pgn")) filename else "$filename.pgn"
        createPgnLauncher.launch(finalName)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        val useNavigationRail = maxWidth >= 780.dp

        Scaffold(
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                KnightLabTopBar(
                    onLogoClick = { viewModel.selectTab(AppTab.ANALYZE) },
                    onSavePgnClick = { viewModel.saveCurrentToLibrary() }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = ObsidianBackground,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                        modifier = Modifier.border(width = 0.5.dp, color = SlateBorder)
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldBright,
                                    selectedTextColor = EmeraldBright,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = ObsidianBackground,
                        modifier = Modifier
                            .fillMaxHeight()
                            .border(width = 0.5.dp, color = SlateBorder)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        NAV_ITEMS.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes), fontSize = 11.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldBright,
                                    selectedTextColor = EmeraldBright,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_rail_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Offline banner when device has no internet
                        if (!state.isOnline) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AmberWarningBg)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Offline mode — native analysis & PGN vault available.",
                                    color = Color(0xFFFDE68A),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (state.activeTab) {
                                AppTab.ANALYZE -> AnalyzerScreen(
                                    state = state,
                                    onSelectPly = viewModel::selectPly,
                                    onToggleAutoPlay = viewModel::toggleAutoPlay,
                                    onMakeMove = viewModel::makeBoardMove,
                                    onPlayUciMove = viewModel::playUciMove,
                                    onFlipBoard = viewModel::toggleOrientation,
                                    onResetBoard = viewModel::resetBoard,
                                    onToggleAutoAnalyze = {
                                        viewModel.updateSettings { it.copy(autoAnalyze = !it.autoAnalyze) }
                                    },
                                    onSwitchEngineTier = { tier -> viewModel.switchEngineTier(tier) },
                                    onDeepenPosition = viewModel::deepenPosition,
                                    onRunFullReview = viewModel::runFullReview,
                                    onCancelFullReview = viewModel::cancelFullReview,
                                    onTryBestMoveFromPrevious = viewModel::tryBestMoveFromPrevious,
                                    onSaveToLibrary = viewModel::saveCurrentToLibrary,
                                    onExportPgn = ::triggerExportPgn
                                )

                                AppTab.STUDY -> StudyScreen(
                                    state = state,
                                    onMarkOpeningStudied = viewModel::markOpeningStudied,
                                    onMarkOpeningDrilled = viewModel::markOpeningDrilled,
                                    onMarkStrategyCompleted = viewModel::markStrategyCompleted,
                                    onRecordTacticSolved = viewModel::recordTacticSolved,
                                    onRecordTacticMistake = viewModel::recordTacticMistake,
                                    onMarkEndgameCompleted = viewModel::markEndgameCompleted,
                                    onFetchExplorer = viewModel::fetchOpeningExplorer,
                                    onComputeSparringMove = viewModel::computeSparringMove,
                                    onComputeHintMove = viewModel::computeHintMove,
                                    onOpenInAnalyzer = viewModel::openPositionInAnalyzer
                                )

                                AppTab.IMPORT -> ImportScreen(
                                    state = state,
                                    pastedPgnText = pastedPgnText,
                                    onPastedPgnChange = { pastedPgnText = it },
                                    onFetchLichess = viewModel::fetchLichessGames,
                                    onFetchChessCom = viewModel::fetchChessComGames,
                                    onClearImportFeedback = viewModel::clearImportFeedback,
                                    onAnalyzePgn = { pgn, src -> viewModel.loadPgnIntoAnalyzer(pgn, src) },
                                    onSaveRemotePgn = { pgn, src, remoteId -> viewModel.saveRawPgnOffline(pgn, src, remoteId) },
                                    onBatchSavePgn = { raw, src, cb -> viewModel.batchSavePgns(raw, src, cb) },
                                    onRequestOpenPgnFile = {
                                        importFileTarget = "paste"
                                        openPgnLauncher.launch(arrayOf("*/*"))
                                    }
                                )

                                AppTab.LIBRARY -> LibraryScreen(
                                    games = savedGames,
                                    onLoadGame = { game ->
                                        viewModel.loadPgnIntoAnalyzer(
                                            rawPgn = game.pgn,
                                            source = game.source,
                                            savedEvalHistory = game.evalHistory,
                                            overrideOpening = game.opening
                                        )
                                    },
                                    onDeleteGame = viewModel::deleteSavedGame,
                                    onToggleStar = viewModel::toggleStar,
                                    onUpdateNotes = viewModel::updateGameNotes,
                                    onImportPgnFile = {
                                        importFileTarget = "library"
                                        openPgnLauncher.launch(arrayOf("*/*"))
                                    },
                                    onExportPgn = ::triggerExportPgn
                                )

                                AppTab.ENGINE -> EngineScreen(
                                    state = state,
                                    onUpdateSettings = viewModel::updateSettings,
                                    onSwitchTier = { tier -> viewModel.switchEngineTier(tier) },
                                    onDownloadStockfish = { tier -> viewModel.downloadAndInstallStockfish(tier) },
                                    onCancelDownload = viewModel::cancelEngineDownload,
                                    onDeleteStockfishBundle = viewModel::deleteStockfishBundle,
                                    onCheckGitHub = { viewModel.checkGitHubUpdates(triggerAutoUpdate = true) },
                                    onClearCache = viewModel::clearEngineCache
                                )
                            }
                        }
                    }

                    // Transient Toast Notice
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.toastMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        state.toastMessage?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xF21B222C),
                                shadowElevation = 10.dp,
                                modifier = Modifier.border(
                                    1.dp,
                                    EmeraldPrimary.copy(alpha = 0.35f),
                                    RoundedCornerShape(12.dp)
                                )
                            ) {
                                Text(
                                    text = msg,
                                    color = EmeraldOnContainer,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pre-Analysis Full Game Review Loading Modal
        if (state.isFullReviewRunning && state.plies.isNotEmpty()) {
            GameAnalysisLoaderDialog(
                white = state.headers.white,
                black = state.headers.black,
                opening = state.headers.opening,
                engineTier = state.settings.engineTier,
                reviewDepth = state.reviewDepth,
                progress = state.reviewProgress,
                analyzedCount = (state.evalHistory.size - 1).coerceAtLeast(0),
                totalPlies = state.plies.size,
                currentMoveLabel = state.reviewCurrentMoveLabel,
                evalHistory = state.evalHistory,
                onSkip = viewModel::cancelFullReview
            )
        }
    }
}

@Composable
private fun KnightLabTopBar(
    onLogoClick: () -> Unit,
    onSavePgnClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onLogoClick() }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_knightlab_icon_1797176813863),
                    contentDescription = "KnightLab emblem",
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Text(
                    text = stringResource(R.string.app_name),
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
            }

            Button(
                onClick = onSavePgnClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = EmeraldOnPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .testTag("top_save_pgn_button")
            ) {
                Text(
                    text = stringResource(R.string.action_save_pgn),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        HorizontalDivider(color = SlateBorder)
    }
}
