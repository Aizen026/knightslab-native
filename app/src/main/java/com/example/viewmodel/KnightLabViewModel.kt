package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChessSoundPlayer
import com.example.audio.ChessSoundType
import com.example.chess.ChessPosition
import com.example.chess.GameReviewEngine
import com.example.chess.NativeChessEngine
import com.example.chess.PgnCodec
import com.example.chess.PieceType
import com.example.chess.STANDARD_START_FEN
import com.example.chess.StockfishWasmEngine
import com.example.chess.algebraicToSquareIndex
import com.example.data.local.KnightLabDatabase
import com.example.data.remote.DeviceHardwareProfile
import com.example.data.remote.GameImportService
import com.example.data.remote.OpeningExplorerService
import com.example.data.remote.StockfishAssetManager
import com.example.data.remote.StockfishGitHubService
import com.example.data.repository.PgnRepository
import com.example.model.ActiveGameHeaders
import com.example.model.AppTab
import com.example.model.EngineDownloadProgress
import com.example.model.EngineLine
import com.example.model.EngineModelTier
import com.example.model.EngineSettings
import com.example.model.EngineSnapshot
import com.example.model.EngineUpdateState
import com.example.model.GameReviewReport
import com.example.model.GameSource
import com.example.model.HistoryPly
import com.example.model.InstalledStockfishBundle
import com.example.model.LichessExplorerResult
import com.example.model.PlyEvaluation
import com.example.model.PowerMode
import com.example.model.RemoteGameSummary
import com.example.model.SavedPgnGame
import com.example.model.SparringStrength
import com.example.model.StudyProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class KnightLabUiState(
    val activeTab: AppTab = AppTab.ANALYZE,
    val settings: EngineSettings = EngineSettings(),
    val initialFen: String = STANDARD_START_FEN,
    val plies: List<HistoryPly> = emptyList(),
    val currentPly: Int = 0,
    val activeSource: GameSource = GameSource.ANALYSIS,
    val headers: ActiveGameHeaders = ActiveGameHeaders(),
    val orientationWhite: Boolean = true,
    val isAutoPlaying: Boolean = false,
    val engineSnapshot: EngineSnapshot? = null,
    val engineError: String? = null,
    val evalHistory: List<PlyEvaluation> = emptyList(),
    val reviewReport: GameReviewReport? = null,
    val isFullReviewRunning: Boolean = false,
    val reviewProgress: Int = 0,
    val reviewCurrentMoveLabel: String = "",
    val toastMessage: String? = null,
    // Remote import state
    val importLoading: Boolean = false,
    val importError: String? = null,
    val remoteGames: List<RemoteGameSummary> = emptyList(),
    val savedRemoteIds: Set<String> = emptySet(),
    val pgnFeedback: String? = null,
    // Engine / GitHub state
    val updateState: EngineUpdateState = EngineUpdateState(),
    val checkingGitHub: Boolean = false,
    val engineStatusMessage: String? = null,
    val engineLoadingMessage: String? = null,
    val activeRunningEngineName: String = "KnightLab Native PeSTO",
    val installedBundles: Map<EngineModelTier, InstalledStockfishBundle> = emptyMap(),
    val availableUpdates: Map<EngineModelTier, String> = emptyMap(),
    val downloadProgress: EngineDownloadProgress? = null,
    val cachedPositionCount: Int = 0,
    val isOnline: Boolean = true,
    val deviceProfile: DeviceHardwareProfile? = null,
    // Study Hub progress
    val studyProgress: StudyProgress = StudyProgress()
) {
    val currentFen: String
        get() = if (currentPly <= 0) initialFen else plies.getOrNull(currentPly - 1)?.fen ?: initialFen

    val currentPgn: String
        get() = PgnCodec.buildPgn(initialFen, plies, headers)

    val reviewDepth: Int
        get() = when {
            settings.engineTier == EngineModelTier.FULL -> 18
            settings.powerMode == PowerMode.ECO -> 10
            settings.engineTier == EngineModelTier.LITE -> 14
            else -> 12
        }
}

class KnightLabViewModel(application: Application) : AndroidViewModel(application) {

    private val db = KnightLabDatabase.getInstance(application)
    private val repository = PgnRepository(application, db.pgnGameDao())
    private val nativeEngine = NativeChessEngine()
    private val stockfishEngine = StockfishWasmEngine(application)
    private val assetManager = StockfishAssetManager(application)
    private val importService = GameImportService()
    private val githubService = StockfishGitHubService()
    private val explorerService = OpeningExplorerService()

    val savedGames: StateFlow<List<SavedPgnGame>> = repository.savedGames.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val initialSettings = repository.loadSettings()
    private val initialInstalled = assetManager.getAllInstalledBundles()
    private val initialUpdateState = repository.loadEngineUpdateState()
    private val initialStudyProgress = repository.loadStudyProgress()

    private val _uiState = MutableStateFlow(
        KnightLabUiState(
            settings = initialSettings,
            headers = ActiveGameHeaders(date = todayFormatted()),
            updateState = initialUpdateState,
            installedBundles = initialInstalled,
            availableUpdates = computeAvailableUpdates(initialUpdateState),
            activeRunningEngineName = resolveInitialEngineLabel(initialSettings.engineTier, initialInstalled),
            isOnline = githubService.isNetworkOnline(application),
            deviceProfile = githubService.detectDeviceProfile(application),
            studyProgress = initialStudyProgress
        )
    )
    val uiState: StateFlow<KnightLabUiState> = _uiState.asStateFlow()

    private var liveAnalysisJob: Job? = null
    private var fullReviewJob: Job? = null
    private var autoPlayJob: Job? = null
    private var toastJob: Job? = null
    private var downloadJob: Job? = null

    init {
        stockfishEngine.setRendererCrashHandler { crashReason ->
            viewModelScope.launch {
                val fallbackTier = if (assetManager.getInstalledBundle(EngineModelTier.LITE) != null &&
                    _uiState.value.settings.engineTier == EngineModelTier.FULL
                ) {
                    EngineModelTier.LITE
                } else {
                    EngineModelTier.NATIVE
                }
                _uiState.update {
                    it.copy(
                        engineError = crashReason,
                        engineLoadingMessage = null
                    )
                }
                switchEngineTier(fallbackTier, autoDownloadIfMissing = false)
            }
        }

        viewModelScope.launch {
            repository.seedSamplesIfFirstRun()
        }

        // Boot or auto-download active Stockfish 19 engine & check GitHub updates
        viewModelScope.launch {
            val s = _uiState.value
            val activeTier = s.settings.engineTier

            // 1. Check GitHub releases according to cadence (or if auto-update is enabled and active Stockfish needs install)
            val needsFirstLiteInstall = activeTier == EngineModelTier.LITE &&
                !s.installedBundles.containsKey(EngineModelTier.LITE) && s.isOnline
            if (s.isOnline && (needsFirstLiteInstall ||
                    githubService.shouldAutoCheckUpdates(s.updateState.lastCheckedAt, s.settings.updateCadence))
            ) {
                try {
                    val next = githubService.checkGitHubUpdates(_uiState.value.updateState)
                    repository.persistEngineUpdateState(next)
                    val updates = computeAvailableUpdates(next)
                    _uiState.update {
                        it.copy(updateState = next, availableUpdates = updates)
                    }
                } catch (_: Exception) {
                    // quiet background check; verified Stockfish 19 fallback URLs still work
                }
            }

            // 2. Auto-update or mount active Stockfish 19 bundle
            val currentState = _uiState.value
            if (activeTier.isStockfishWasm) {
                val installed = assetManager.getInstalledBundle(activeTier)
                val newerTag = assetManager.hasNewerVersionAvailable(activeTier, currentState.updateState.wasmReleases)
                when {
                    installed != null && newerTag != null && currentState.settings.autoUpdateStockfish && currentState.isOnline -> {
                        // Mount current offline bundle immediately, then auto-update in background
                        mountStockfishBundle(installed)
                        downloadAndInstallStockfish(activeTier, isAutoUpdate = true)
                    }
                    installed != null -> {
                        mountStockfishBundle(installed)
                    }
                    activeTier == EngineModelTier.LITE && currentState.isOnline -> {
                        // Automatically download lightweight ~2MB Stockfish 19 Lite on first launch
                        downloadAndInstallStockfish(EngineModelTier.LITE, isAutoUpdate = false)
                    }
                    else -> {
                        // Offline before download: run Built-in Native cleanly until user downloads
                        scheduleLiveAnalysis()
                    }
                }
            } else {
                scheduleLiveAnalysis()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        downloadJob?.cancel()
        liveAnalysisJob?.cancel()
        fullReviewJob?.cancel()
        nativeEngine.stop()
        stockfishEngine.destroy()
    }

    private fun resolveInitialEngineLabel(
        tier: EngineModelTier,
        installed: Map<EngineModelTier, InstalledStockfishBundle>
    ): String {
        val bundle = installed[tier]
        return when {
            tier == EngineModelTier.NATIVE -> "KnightLab Native PeSTO"
            bundle != null -> "${tier.displayName} (${bundle.tagName})"
            else -> "${tier.displayName} (Pending Download)"
        }
    }

    private fun computeAvailableUpdates(updateState: EngineUpdateState): Map<EngineModelTier, String> {
        val out = mutableMapOf<EngineModelTier, String>()
        listOf(EngineModelTier.LITE, EngineModelTier.FULL).forEach { tier ->
            assetManager.hasNewerVersionAvailable(tier, updateState.wasmReleases)?.let { newer ->
                out[tier] = newer
            }
        }
        return out
    }

    private fun todayFormatted(): String =
        SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2600)
            _uiState.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == AppTab.ANALYZE) {
            scheduleLiveAnalysis()
        } else {
            pauseEngine()
        }
        if (tab == AppTab.ENGINE) {
            refreshDeviceInfo()
        }
    }

    fun refreshDeviceInfo() {
        val ctx = getApplication<Application>()
        val installed = assetManager.getAllInstalledBundles()
        _uiState.update {
            it.copy(
                isOnline = githubService.isNetworkOnline(ctx),
                deviceProfile = githubService.detectDeviceProfile(ctx),
                installedBundles = installed,
                availableUpdates = computeAvailableUpdates(it.updateState),
                cachedPositionCount = activeCacheSize(it.settings.engineTier)
            )
        }
    }

    private fun activeCacheSize(tier: EngineModelTier): Int =
        if (tier.isStockfishWasm) stockfishEngine.getCacheSize() else nativeEngine.getCacheSize()

    fun pauseEngine() {
        liveAnalysisJob?.cancel()
        nativeEngine.stop()
        stockfishEngine.stop()
    }

    fun onAppForeground() {
        refreshDeviceInfo()
        if (_uiState.value.activeTab == AppTab.ANALYZE) {
            scheduleLiveAnalysis()
        }
    }

    fun updateSettings(transform: (EngineSettings) -> EngineSettings) {
        _uiState.update { state ->
            val next = transform(state.settings)
            repository.persistSettings(next)
            state.copy(settings = next)
        }
        scheduleLiveAnalysis()
    }

    private suspend fun mountStockfishBundle(bundle: InstalledStockfishBundle): Boolean {
        return try {
            _uiState.update {
                it.copy(
                    engineLoadingMessage = "Loading ${bundle.tier.shortName} (${bundle.tagName})...",
                    engineError = null
                )
            }
            val dir = assetManager.getTierDirectory(bundle.tier)
            val idName = stockfishEngine.loadBundle(dir, bundle)
            val displayLabel = when (bundle.tier) {
                EngineModelTier.FULL -> "$idName (95MB Chess.com NNUE · ${bundle.tagName})"
                EngineModelTier.LITE -> "$idName (Lite NNUE · ${bundle.tagName})"
                EngineModelTier.NATIVE -> "KnightLab Native PeSTO"
            }
            _uiState.update {
                val nextUpdate = it.updateState.copy(activeEngineName = displayLabel)
                repository.persistEngineUpdateState(nextUpdate)
                it.copy(
                    updateState = nextUpdate,
                    activeRunningEngineName = displayLabel,
                    engineLoadingMessage = null,
                    engineError = null,
                    cachedPositionCount = stockfishEngine.getCacheSize()
                )
            }
            scheduleLiveAnalysis(forceDeepen = false)
            true
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    engineLoadingMessage = null,
                    engineError = "Could not start ${bundle.tier.displayName}: ${e.message ?: "WebView worker failed"}. Using Built-in Native fallback."
                )
            }
            scheduleLiveAnalysis(forceDeepen = false)
            false
        }
    }

    fun switchEngineTier(tier: EngineModelTier, autoDownloadIfMissing: Boolean = true) {
        pauseEngine()
        updateSettings { prev ->
            when (tier) {
                EngineModelTier.FULL -> prev.copy(
                    engineTier = EngineModelTier.FULL,
                    powerMode = PowerMode.DEEP,
                    targetDepth = 20,
                    multiPV = 3,
                    hashMb = 64
                )
                EngineModelTier.LITE -> prev.copy(
                    engineTier = EngineModelTier.LITE,
                    powerMode = if (prev.powerMode == PowerMode.DEEP) PowerMode.BALANCED else prev.powerMode,
                    targetDepth = if (prev.powerMode == PowerMode.ECO) 12 else 16,
                    multiPV = if (prev.powerMode == PowerMode.ECO) 1 else 2,
                    hashMb = if (prev.powerMode == PowerMode.ECO) 16 else 32
                )
                EngineModelTier.NATIVE -> prev.copy(
                    engineTier = EngineModelTier.NATIVE,
                    powerMode = if (prev.powerMode == PowerMode.DEEP) PowerMode.BALANCED else prev.powerMode,
                    targetDepth = 14,
                    multiPV = 2,
                    hashMb = 32
                )
            }
        }

        if (tier == EngineModelTier.NATIVE) {
            stockfishEngine.unload()
            val label = "KnightLab Native PeSTO (Built-in Offline)"
            _uiState.update {
                val nextUpdate = it.updateState.copy(activeEngineName = label)
                repository.persistEngineUpdateState(nextUpdate)
                it.copy(
                    updateState = nextUpdate,
                    activeRunningEngineName = label,
                    engineSnapshot = null,
                    engineLoadingMessage = null,
                    engineError = null,
                    engineStatusMessage = "Switched to KnightLab Native PeSTO (0 MB, instant offline).",
                    cachedPositionCount = nativeEngine.getCacheSize()
                )
            }
            showToast("Engine: KnightLab Native PeSTO")
            scheduleLiveAnalysis()
            return
        }

        // Stockfish 19 Lite or Stockfish 19 Full (95MB Chess.com Configured)
        val installed = assetManager.getInstalledBundle(tier)
        if (installed != null) {
            _uiState.update {
                it.copy(
                    engineSnapshot = null,
                    engineError = null,
                    engineStatusMessage = "Activating ${tier.displayName} (${installed.tagName})..."
                )
            }
            viewModelScope.launch {
                val ok = mountStockfishBundle(installed)
                if (ok) {
                    _uiState.update {
                        it.copy(
                            engineStatusMessage = if (tier == EngineModelTier.FULL) {
                                "Active: Stockfish 19 Full 95MB NNUE (${installed.tagName}) · Chess.com Preset (Depth 18/20, MultiPV 3, 64 MB Hash)."
                            } else {
                                "Active: Stockfish 19 Lite NNUE (${installed.tagName}) · Offline Ready."
                            }
                        )
                    }
                    showToast("Engine: ${tier.shortName} (${installed.tagName})")
                }
            }
        } else if (autoDownloadIfMissing) {
            downloadAndInstallStockfish(tier, isAutoUpdate = false)
        } else {
            _uiState.update {
                it.copy(
                    engineSnapshot = null,
                    activeRunningEngineName = "${tier.shortName} (Not Downloaded — Using Native)",
                    engineStatusMessage = "${tier.displayName} is not downloaded yet. Connect to download from GitHub."
                )
            }
            scheduleLiveAnalysis()
        }
    }

    fun downloadAndInstallStockfish(tier: EngineModelTier, isAutoUpdate: Boolean = false) {
        if (!tier.isStockfishWasm) return
        if (!githubService.isNetworkOnline(getApplication())) {
            _uiState.update {
                it.copy(engineError = "You are offline. Connect to download ${tier.displayName} from GitHub.")
            }
            return
        }

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    engineError = null,
                    engineStatusMessage = if (isAutoUpdate) {
                        "Auto-updating ${tier.shortName} to latest GitHub release..."
                    } else {
                        "Fetching latest ${tier.displayName} from GitHub..."
                    }
                )
            }

            try {
                // Refresh GitHub releases first if we don't have any cached yet
                var currentReleases = _uiState.value.updateState.wasmReleases
                if (currentReleases.isEmpty()) {
                    try {
                        val synced = githubService.checkGitHubUpdates(_uiState.value.updateState)
                        repository.persistEngineUpdateState(synced)
                        currentReleases = synced.wasmReleases
                        _uiState.update {
                            it.copy(updateState = synced, availableUpdates = computeAvailableUpdates(synced))
                        }
                    } catch (_: Exception) {
                        // Fall back cleanly to verified v19.0.1 GitHub release asset URLs
                    }
                }

                val resolved = assetManager.resolveLatestAssets(tier, currentReleases)
                val bundle = assetManager.downloadAndInstall(tier, resolved) { progress ->
                    _uiState.update { it.copy(downloadProgress = progress) }
                }

                val allInstalled = assetManager.getAllInstalledBundles()
                _uiState.update {
                    it.copy(
                        downloadProgress = null,
                        installedBundles = allInstalled,
                        availableUpdates = computeAvailableUpdates(it.updateState),
                        engineStatusMessage = "Installed ${tier.displayName} (${bundle.tagName}) from GitHub."
                    )
                }

                // Mount if this tier is currently selected
                if (_uiState.value.settings.engineTier == tier) {
                    val mounted = mountStockfishBundle(bundle)
                    if (mounted) {
                        showToast(
                            if (isAutoUpdate) "Auto-updated ${tier.shortName} to ${bundle.tagName}!"
                            else "Ready: ${tier.shortName} (${bundle.tagName})"
                        )
                    }
                } else {
                    showToast("Downloaded ${tier.shortName} (${bundle.tagName}).")
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                _uiState.update {
                    it.copy(
                        downloadProgress = null,
                        engineStatusMessage = "Stockfish download cancelled."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        downloadProgress = null,
                        engineError = e.message ?: "Failed to download ${tier.displayName} from GitHub."
                    )
                }
                scheduleLiveAnalysis()
            }
        }
    }

    fun cancelEngineDownload() {
        downloadJob?.cancel()
        _uiState.update { it.copy(downloadProgress = null) }
        showToast("Download cancelled.")
    }

    fun deleteStockfishBundle(tier: EngineModelTier) {
        if (!tier.isStockfishWasm) return
        if (_uiState.value.settings.engineTier == tier) {
            pauseEngine()
            stockfishEngine.unload()
        }
        assetManager.deleteInstalledBundle(tier)
        val remaining = assetManager.getAllInstalledBundles()
        _uiState.update {
            it.copy(
                installedBundles = remaining,
                availableUpdates = computeAvailableUpdates(it.updateState),
                engineStatusMessage = "Deleted cached ${tier.displayName} weights from device storage."
            )
        }
        showToast("Removed ${tier.shortName} cached files.")
        if (_uiState.value.settings.engineTier == tier) {
            val fallback = if (tier == EngineModelTier.FULL && remaining.containsKey(EngineModelTier.LITE)) {
                EngineModelTier.LITE
            } else {
                EngineModelTier.NATIVE
            }
            switchEngineTier(fallback, autoDownloadIfMissing = false)
        }
    }

    fun clearEngineCache() {
        nativeEngine.clearCache()
        stockfishEngine.clearCache()
        _uiState.update { it.copy(cachedPositionCount = 0) }
        showToast("Cleared cached position evaluations.")
        scheduleLiveAnalysis()
    }

    private fun isStockfishActiveAndReady(): Boolean {
        val tier = _uiState.value.settings.engineTier
        if (!tier.isStockfishWasm) return false
        val bundle = _uiState.value.installedBundles[tier] ?: return false
        return stockfishEngine.isLoadedFor(tier, bundle.tagName)
    }

    private fun scheduleLiveAnalysis(forceDeepen: Boolean = false) {
        liveAnalysisJob?.cancel()
        val state = _uiState.value
        if (state.isFullReviewRunning) return

        val fen = state.currentFen
        val useStockfish = isStockfishActiveAndReady()
        val cached = if (useStockfish) {
            stockfishEngine.getCachedSnapshot(fen)
        } else {
            nativeEngine.getCachedSnapshot(fen)
        }

        if (!forceDeepen && cached != null && cached.lines.size >= state.settings.multiPV) {
            _uiState.update {
                it.copy(
                    engineSnapshot = cached,
                    cachedPositionCount = activeCacheSize(state.settings.engineTier)
                )
            }
            return
        }

        if (!state.settings.autoAnalyze || state.activeTab != AppTab.ANALYZE || state.isAutoPlaying) {
            nativeEngine.stop()
            stockfishEngine.stop()
            return
        }

        nativeEngine.stop()
        stockfishEngine.stop()
        liveAnalysisJob = viewModelScope.launch {
            if (!forceDeepen) delay(220)
            val currentState = _uiState.value
            val targetDepth = if (forceDeepen) {
                minOf(24, maxOf(currentState.settings.targetDepth, (currentState.engineSnapshot?.depth ?: 0) + 3))
            } else {
                currentState.settings.targetDepth
            }

            if (isStockfishActiveAndReady()) {
                try {
                    stockfishEngine.analyzePosition(
                        fen = fen,
                        targetDepth = targetDepth,
                        multiPV = currentState.settings.multiPV,
                        hashMb = currentState.settings.hashMb,
                        forceRecalculate = forceDeepen,
                        onUpdate = { snap ->
                            _uiState.update { s ->
                                if (s.currentFen == snap.fen) {
                                    s.copy(
                                        engineSnapshot = snap,
                                        engineError = null,
                                        cachedPositionCount = stockfishEngine.getCacheSize()
                                    )
                                } else s
                            }
                        }
                    )
                    return@launch
                } catch (_: kotlinx.coroutines.CancellationException) {
                    return@launch
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(engineError = "Stockfish search interrupted (${e.message ?: "error"}). Falling back to Native.")
                    }
                }
            }

            // Built-in Native PeSTO + optional Lichess Cloud NNUE Boost
            val online = githubService.isNetworkOnline(getApplication())
            nativeEngine.analyzePosition(
                fen = fen,
                targetDepth = targetDepth,
                multiPV = currentState.settings.multiPV,
                useCloudBoost = online && currentState.settings.cloudStockfishBoost,
                forceRecalculate = forceDeepen,
                onUpdate = { snap ->
                    val labeledSnap = snap.copy(
                        engineName = if (snap.isCloudStockfish) "Stockfish Cloud NNUE" else "KnightLab Native PeSTO"
                    )
                    _uiState.update { s ->
                        if (s.currentFen == labeledSnap.fen) {
                            s.copy(
                                engineSnapshot = labeledSnap,
                                cachedPositionCount = nativeEngine.getCacheSize()
                            )
                        } else s
                    }
                }
            )
        }
    }

    fun deepenPosition() {
        scheduleLiveAnalysis(forceDeepen = true)
    }

    fun selectPly(ply: Int) {
        stopAutoPlay()
        _uiState.update { s ->
            val clamped = ply.coerceIn(0, s.plies.size)
            s.copy(currentPly = clamped)
        }
        scheduleLiveAnalysis()
    }

    fun toggleOrientation() {
        _uiState.update { it.copy(orientationWhite = !it.orientationWhite) }
    }

    fun toggleAutoPlay() {
        if (_uiState.value.isAutoPlaying) {
            stopAutoPlay()
            scheduleLiveAnalysis()
            return
        }
        if (_uiState.value.plies.isEmpty()) return
        if (_uiState.value.currentPly >= _uiState.value.plies.size) {
            _uiState.update { it.copy(currentPly = 0) }
        }
        pauseEngine()
        _uiState.update { it.copy(isAutoPlaying = true) }
        autoPlayJob?.cancel()
        autoPlayJob = viewModelScope.launch {
            while (_uiState.value.isAutoPlaying) {
                delay(850)
                val s = _uiState.value
                if (s.currentPly >= s.plies.size) {
                    _uiState.update { it.copy(isAutoPlaying = false) }
                    scheduleLiveAnalysis()
                    break
                }
                val next = s.currentPly + 1
                val plyObj = s.plies.getOrNull(next - 1)
                _uiState.update { it.copy(currentPly = next) }
                if (plyObj != null) {
                    val soundType = when {
                        plyObj.isCheckmate -> ChessSoundType.GAME_END
                        plyObj.isCheck -> ChessSoundType.CHECK
                        plyObj.captured != null -> ChessSoundType.CAPTURE
                        plyObj.isCastle -> ChessSoundType.CASTLE
                        else -> ChessSoundType.MOVE
                    }
                    ChessSoundPlayer.play(soundType, s.settings.soundEnabled)
                }
            }
        }
    }

    private fun stopAutoPlay() {
        autoPlayJob?.cancel()
        if (_uiState.value.isAutoPlaying) {
            _uiState.update { it.copy(isAutoPlaying = false) }
        }
    }

    fun makeBoardMove(fromSq: String, toSq: String, promotionChar: Char? = null): Boolean {
        val state = _uiState.value
        val pos = try {
            ChessPosition.fromFen(state.currentFen)
        } catch (_: Exception) {
            return false
        }
        val fromIdx = algebraicToSquareIndex(fromSq)
        val toIdx = algebraicToSquareIndex(toSq)
        val promoType = promotionChar?.let { PieceType.fromChar(it) }
        val legal = pos.generateLegalMoves()
        val move = legal.firstOrNull {
            it.from == fromIdx && it.to == toIdx && (promoType == null || it.promotion == promoType)
        } ?: return false

        stopAutoPlay()
        val san = pos.formatSan(move, legal)
        val after = pos.applyMove(move)
        val nextPly = HistoryPly(
            san = san,
            uci = move.uci,
            from = move.fromAlgebraic,
            to = move.toAlgebraic,
            fen = after.toFen(),
            captured = move.captured?.symbol,
            isCastle = move.isCastleKing || move.isCastleQueen,
            isCheck = after.isInCheck(),
            isCheckmate = after.isCheckmate()
        )

        val truncated = state.plies.take(state.currentPly)
        val nextPlies = truncated + nextPly
        val nextEvalHistory = state.evalHistory.take(state.currentPly + 1)

        _uiState.update {
            it.copy(
                plies = nextPlies,
                currentPly = nextPlies.size,
                evalHistory = nextEvalHistory,
                reviewReport = GameReviewEngine.computeGameReviewReport(nextEvalHistory)
            )
        }

        val soundType = when {
            after.isCheckmate() || after.isDraw() -> ChessSoundType.GAME_END
            after.isInCheck() -> ChessSoundType.CHECK
            move.captured != null -> ChessSoundType.CAPTURE
            move.isCastleKing || move.isCastleQueen -> ChessSoundType.CASTLE
            else -> ChessSoundType.MOVE
        }
        ChessSoundPlayer.play(soundType, state.settings.soundEnabled)
        scheduleLiveAnalysis()
        return true
    }

    fun playUciMove(uci: String) {
        if (uci.length < 4) return
        val from = uci.substring(0, 2)
        val to = uci.substring(2, 4)
        val promo = uci.getOrNull(4)
        makeBoardMove(from, to, promo)
    }

    fun tryBestMoveFromPrevious(ply: Int, bestUci: String) {
        if (ply < 1 || bestUci.length < 4) return
        val state = _uiState.value
        val baseFen = if (ply == 1) state.initialFen else state.plies.getOrNull(ply - 2)?.fen ?: return
        val pos = try {
            ChessPosition.fromFen(baseFen)
        } catch (_: Exception) {
            return
        }
        val legal = pos.generateLegalMoves()
        val move = pos.findMoveByUci(bestUci) ?: return
        stopAutoPlay()
        val san = pos.formatSan(move, legal)
        val after = pos.applyMove(move)
        val nextPly = HistoryPly(
            san = san,
            uci = move.uci,
            from = move.fromAlgebraic,
            to = move.toAlgebraic,
            fen = after.toFen(),
            captured = move.captured?.symbol,
            isCastle = move.isCastleKing || move.isCastleQueen,
            isCheck = after.isInCheck(),
            isCheckmate = after.isCheckmate()
        )
        val nextPlies = state.plies.take(ply - 1) + nextPly
        val nextEvalHistory = state.evalHistory.take(ply)
        _uiState.update {
            it.copy(
                plies = nextPlies,
                currentPly = nextPlies.size,
                evalHistory = nextEvalHistory,
                reviewReport = GameReviewEngine.computeGameReviewReport(nextEvalHistory)
            )
        }
        ChessSoundPlayer.play(
            if (move.captured != null) ChessSoundType.CAPTURE else ChessSoundType.MOVE,
            state.settings.soundEnabled
        )
        showToast("Explored best move: $san")
        scheduleLiveAnalysis()
    }

    fun resetBoard() {
        cancelFullReview()
        stopAutoPlay()
        _uiState.update {
            it.copy(
                initialFen = STANDARD_START_FEN,
                plies = emptyList(),
                currentPly = 0,
                evalHistory = emptyList(),
                reviewReport = null,
                activeSource = GameSource.ANALYSIS,
                headers = ActiveGameHeaders(date = todayFormatted()),
                engineSnapshot = null
            )
        }
        scheduleLiveAnalysis()
    }

    fun loadPgnIntoAnalyzer(
        rawPgn: String,
        source: GameSource,
        savedEvalHistory: List<PlyEvaluation>? = null,
        overrideOpening: String? = null,
        autoStartReview: Boolean = true
    ): Result<Unit> {
        return try {
            cancelFullReview()
            stopAutoPlay()
            val parsed = PgnCodec.parsePgnOrFen(rawPgn, defaultDate = todayFormatted())
            val hasSavedReview = savedEvalHistory != null && savedEvalHistory.size > parsed.plies.size
            val headers = parsed.headers.copy(
                opening = overrideOpening ?: parsed.headers.opening
            )
            val evalList = savedEvalHistory ?: emptyList()

            _uiState.update {
                it.copy(
                    initialFen = parsed.initialFen,
                    plies = parsed.plies,
                    currentPly = 0,
                    activeSource = source,
                    headers = headers,
                    evalHistory = evalList,
                    reviewReport = GameReviewEngine.computeGameReviewReport(evalList),
                    activeTab = AppTab.ANALYZE,
                    engineSnapshot = null
                )
            }

            if (autoStartReview && parsed.plies.isNotEmpty() && !hasSavedReview) {
                runFullReview()
            } else {
                scheduleLiveAnalysis()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun runFullReview() {
        val state = _uiState.value
        if (state.plies.isEmpty()) return
        fullReviewJob?.cancel()
        liveAnalysisJob?.cancel()
        stopAutoPlay()

        _uiState.update {
            it.copy(
                isFullReviewRunning = true,
                reviewProgress = 0,
                reviewCurrentMoveLabel = "Evaluating starting position..."
            )
        }

        fullReviewJob = viewModelScope.launch {
            val plies = _uiState.value.plies
            val initialFen = _uiState.value.initialFen
            val reviewDepth = _uiState.value.reviewDepth
            val hashMb = _uiState.value.settings.hashMb
            val useStockfishWasm = isStockfishActiveAndReady()
            val useCloud = !useStockfishWasm &&
                githubService.isNetworkOnline(getApplication()) &&
                _uiState.value.settings.cloudStockfishBoost
            val totalPositions = plies.size + 1
            val results = mutableListOf<PlyEvaluation>()
            val uciPrefix = mutableListOf<String>()

            suspend fun evalPos(fen: String, allowCloud: Boolean): List<EngineLine> {
                if (useStockfishWasm) {
                    val sfLines = stockfishEngine.evaluatePositionLines(
                        fen = fen,
                        reviewDepth = reviewDepth,
                        multiPV = 2,
                        hashMb = hashMb
                    )
                    if (sfLines.isNotEmpty()) return sfLines
                }
                return nativeEngine.evaluatePositionLines(
                    fen = fen,
                    reviewDepth = reviewDepth,
                    multiPV = 2,
                    useCloudBoost = allowCloud
                )
            }

            try {
                var prevLines: List<EngineLine> = evalPos(initialFen, useCloud)
                val startPrimary = prevLines.firstOrNull()
                results.add(
                    PlyEvaluation(
                        ply = 0,
                        san = "Start",
                        uci = "",
                        evalCp = startPrimary?.scoreCp ?: 0,
                        evalMate = startPrimary?.scoreMate,
                        bestMoveUci = startPrimary?.pvUci?.firstOrNull()
                    )
                )
                _uiState.update {
                    it.copy(
                        evalHistory = results.toList(),
                        reviewProgress = ((1.0 / totalPositions) * 100).toInt()
                    )
                }

                var prevFen = initialFen
                for (i in plies.indices) {
                    val ply = plies[i]
                    uciPrefix.add(ply.uci)
                    val moveNum = (i / 2) + 1
                    val dots = if (i % 2 == 0) "." else "..."
                    _uiState.update {
                        it.copy(reviewCurrentMoveLabel = "Analyzing $moveNum$dots ${ply.san}")
                    }

                    val nextLines = evalPos(ply.fen, useCloud && i < 14)

                    val prevEval = results.last()
                    val moverIsWhite = prevFen.split(" ").getOrNull(1) != "b"
                    val classified = GameReviewEngine.classifyPlyMove(
                        ply = i + 1,
                        san = ply.san,
                        uci = ply.uci,
                        fenBefore = prevFen,
                        fenAfter = ply.fen,
                        moverIsWhite = moverIsWhite,
                        uciPrefix = uciPrefix.toList(),
                        linesBefore = prevLines,
                        lineAfter = nextLines.firstOrNull(),
                        prevClassification = prevEval.classification
                    )

                    results.add(classified)
                    val snapshotList = results.toList()
                    _uiState.update { s ->
                        s.copy(
                            evalHistory = snapshotList,
                            reviewReport = GameReviewEngine.computeGameReviewReport(snapshotList),
                            reviewProgress = (((i + 2).toDouble() / totalPositions) * 100).toInt().coerceIn(0, 100),
                            headers = if (classified.openingName != null) {
                                s.headers.copy(opening = classified.openingName)
                            } else s.headers,
                            cachedPositionCount = activeCacheSize(s.settings.engineTier)
                        )
                    }

                    prevLines = nextLines
                    prevFen = ply.fen
                }

                _uiState.update {
                    it.copy(
                        currentPly = 0,
                        isFullReviewRunning = false,
                        reviewCurrentMoveLabel = ""
                    )
                }
                showToast("Game Review ready — step through moves at 0% CPU.")
                scheduleLiveAnalysis()
            } catch (_: kotlinx.coroutines.CancellationException) {
                _uiState.update { it.copy(isFullReviewRunning = false, reviewCurrentMoveLabel = "") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isFullReviewRunning = false,
                        reviewCurrentMoveLabel = "",
                        engineError = e.message ?: "Review failed."
                    )
                }
            }
        }
    }

    fun cancelFullReview() {
        fullReviewJob?.cancel()
        nativeEngine.stop()
        stockfishEngine.stop()
        _uiState.update { it.copy(isFullReviewRunning = false, reviewCurrentMoveLabel = "") }
        scheduleLiveAnalysis()
    }

    // ---- Offline PGN Library CRUD ----

    fun saveCurrentToLibrary() {
        val state = _uiState.value
        viewModelScope.launch {
            try {
                val record = repository.extractGameMetadataFromPgn(
                    rawPgn = state.currentPgn,
                    source = state.activeSource,
                    evalHistory = state.evalHistory.takeIf { it.size > 1 }
                )
                repository.saveGame(record)
                showToast("Saved \"${record.title}\" for offline review.")
            } catch (e: Exception) {
                showToast(e.message ?: "Could not save PGN.")
            }
        }
    }

    fun saveRawPgnOffline(rawPgn: String, source: GameSource, remoteId: String? = null) {
        viewModelScope.launch {
            try {
                val record = repository.extractGameMetadataFromPgn(rawPgn, source)
                repository.saveGame(record)
                if (remoteId != null) {
                    _uiState.update { it.copy(savedRemoteIds = it.savedRemoteIds + remoteId) }
                }
                showToast("Saved \"${record.title}\" offline.")
            } catch (e: Exception) {
                _uiState.update { it.copy(importError = e.message ?: "Could not save PGN offline.") }
            }
        }
    }

    fun batchSavePgns(rawText: String, source: GameSource, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val parts = PgnCodec.splitMultiGamePgn(rawText)
            var count = 0
            for (p in parts) {
                try {
                    val rec = repository.extractGameMetadataFromPgn(p, source)
                    repository.saveGame(rec)
                    count++
                } catch (_: Exception) {
                    // skip unparseable block
                }
            }
            onComplete(count)
            if (count > 0) {
                showToast("Saved $count game${if (count == 1) "" else "s"} offline.")
            }
        }
    }

    fun deleteSavedGame(id: String) {
        viewModelScope.launch {
            repository.deleteGame(id)
            showToast("Removed game from Offline Library.")
        }
    }

    fun toggleStar(game: SavedPgnGame) {
        viewModelScope.launch {
            repository.saveGame(
                game.copy(starred = !game.starred, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun updateGameNotes(game: SavedPgnGame, notes: String) {
        viewModelScope.launch {
            repository.saveGame(
                game.copy(notes = notes, updatedAt = System.currentTimeMillis())
            )
            showToast("Study note saved offline.")
        }
    }

    // ---- Remote Import (Lichess & Chess.com) ----

    fun clearImportFeedback() {
        _uiState.update { it.copy(importError = null, pgnFeedback = null, remoteGames = emptyList()) }
    }

    fun fetchLichessGames(username: String) {
        val clean = username.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(importError = "Enter a Lichess username to fetch recent games.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(importLoading = true, importError = null, pgnFeedback = null) }
            try {
                val list = importService.fetchLichessGames(clean, 20)
                _uiState.update {
                    it.copy(
                        importLoading = false,
                        remoteGames = list,
                        importError = if (list.isEmpty()) "No standard public games found for \"$clean\"." else null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        importLoading = false,
                        remoteGames = emptyList(),
                        importError = e.message ?: "Failed to load Lichess games."
                    )
                }
            }
        }
    }

    fun fetchChessComGames(username: String) {
        val clean = username.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(importError = "Enter a Chess.com username to fetch recent games.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(importLoading = true, importError = null, pgnFeedback = null) }
            try {
                val list = importService.fetchChessComGames(clean, 20)
                _uiState.update {
                    it.copy(
                        importLoading = false,
                        remoteGames = list,
                        importError = if (list.isEmpty()) "No recent public games found for \"$clean\"." else null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        importLoading = false,
                        remoteGames = emptyList(),
                        importError = e.message ?: "Failed to load Chess.com games."
                    )
                }
            }
        }
    }

    // ---- GitHub Stockfish Releases & Auto-Update ----

    fun checkGitHubUpdates(triggerAutoUpdate: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(checkingGitHub = true, engineError = null, engineStatusMessage = null) }
            try {
                val next = githubService.checkGitHubUpdates(_uiState.value.updateState)
                repository.persistEngineUpdateState(next)
                val updates = computeAvailableUpdates(next)
                val upTag = next.upstreamReleases.firstOrNull()?.tagName ?: "checked"
                val wasmTag = next.wasmReleases.firstOrNull()?.tagName ?: "checked"
                val activeTier = _uiState.value.settings.engineTier
                val activeUpdateTag = updates[activeTier]

                _uiState.update {
                    it.copy(
                        checkingGitHub = false,
                        updateState = next,
                        availableUpdates = updates,
                        engineStatusMessage = if (activeUpdateTag != null) {
                            "New Stockfish release found ($activeUpdateTag)! Upstream $upTag · WASM $wasmTag."
                        } else {
                            "Synced GitHub releases: Upstream $upTag · WASM $wasmTag (up to date)."
                        }
                    )
                }

                if (triggerAutoUpdate &&
                    _uiState.value.settings.autoUpdateStockfish &&
                    activeTier.isStockfishWasm &&
                    activeUpdateTag != null
                ) {
                    downloadAndInstallStockfish(activeTier, isAutoUpdate = true)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        checkingGitHub = false,
                        engineError = e.message ?: "GitHub release check failed."
                    )
                }
            }
        }
    }

    // ---- Chess Study Hub, Lichess Explorer & Sparring vs Stockfish ----

    private fun updateStudyProgress(transform: (StudyProgress) -> StudyProgress) {
        _uiState.update { state ->
            val next = transform(state.studyProgress)
            repository.persistStudyProgress(next)
            state.copy(studyProgress = next)
        }
    }

    fun markOpeningStudied(openingId: String) {
        updateStudyProgress { it.copy(studiedOpenings = it.studiedOpenings + openingId) }
    }

    fun markOpeningDrilled(openingId: String) {
        updateStudyProgress {
            it.copy(
                studiedOpenings = it.studiedOpenings + openingId,
                drilledOpenings = it.drilledOpenings + openingId
            )
        }
    }

    fun markStrategyCompleted(lessonId: String) {
        updateStudyProgress { it.copy(completedStrategies = it.completedStrategies + lessonId) }
    }

    fun recordTacticSolved(puzzleId: String, cleanSolve: Boolean) {
        updateStudyProgress { prev ->
            val nextStreak = if (cleanSolve) prev.currentTacticStreak + 1 else prev.currentTacticStreak
            prev.copy(
                solvedPuzzles = prev.solvedPuzzles + puzzleId,
                currentTacticStreak = nextStreak,
                bestTacticStreak = maxOf(prev.bestTacticStreak, nextStreak)
            )
        }
    }

    fun recordTacticMistake() {
        updateStudyProgress { it.copy(currentTacticStreak = 0) }
    }

    fun markEndgameCompleted(drillId: String) {
        updateStudyProgress { it.copy(completedEndgames = it.completedEndgames + drillId) }
    }

    suspend fun computeSparringMove(fen: String, strength: SparringStrength): String? {
        val hashMb = _uiState.value.settings.hashMb
        if (isStockfishActiveAndReady()) {
            try {
                val sfMove = stockfishEngine.findSparringMove(fen, strength, hashMb)
                if (sfMove != null) return sfMove
            } catch (_: Exception) {
                // Fall back seamlessly to built-in native engine
            }
        }
        return nativeEngine.findSparringMove(fen, strength)
    }

    suspend fun computeHintMove(fen: String): String? {
        val hashMb = _uiState.value.settings.hashMb
        if (isStockfishActiveAndReady()) {
            try {
                val sfMove = stockfishEngine.findFastBestMove(fen, hashMb)
                if (sfMove != null) return sfMove
            } catch (_: Exception) {
                // Fall back to native hint
            }
        }
        return nativeEngine.findFastBestMove(fen)
    }

    suspend fun fetchOpeningExplorer(fen: String, masters: Boolean): Result<LichessExplorerResult> {
        return try {
            val res = explorerService.fetchExplorerStats(fen = fen, mastersDatabase = masters)
            Result.success(res)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openPositionInAnalyzer(
        title: String,
        initialFen: String,
        uciMoves: List<String> = emptyList(),
        orientationWhite: Boolean = true
    ) {
        cancelFullReview()
        stopAutoPlay()

        var pos = try {
            ChessPosition.fromFen(initialFen)
        } catch (_: Exception) {
            ChessPosition.startPosition()
        }
        val builtPlies = mutableListOf<HistoryPly>()
        for (uci in uciMoves) {
            val legal = pos.generateLegalMoves()
            val move = pos.findMoveByUci(uci) ?: break
            val san = pos.formatSan(move, legal)
            val after = pos.applyMove(move)
            builtPlies.add(
                HistoryPly(
                    san = san,
                    uci = move.uci,
                    from = move.fromAlgebraic,
                    to = move.toAlgebraic,
                    fen = after.toFen(),
                    captured = move.captured?.symbol,
                    isCastle = move.isCastleKing || move.isCastleQueen,
                    isCheck = after.isInCheck(),
                    isCheckmate = after.isCheckmate()
                )
            )
            pos = after
        }

        _uiState.update {
            it.copy(
                initialFen = initialFen,
                plies = builtPlies,
                currentPly = builtPlies.size,
                orientationWhite = orientationWhite,
                activeSource = GameSource.ANALYSIS,
                headers = ActiveGameHeaders(
                    white = "Study",
                    black = "Stockfish Lab",
                    event = title,
                    date = todayFormatted(),
                    opening = title
                ),
                evalHistory = emptyList(),
                reviewReport = null,
                activeTab = AppTab.ANALYZE,
                engineSnapshot = null
            )
        }
        showToast("Opened \"$title\" in Analyzer")
        scheduleLiveAnalysis()
    }
}
