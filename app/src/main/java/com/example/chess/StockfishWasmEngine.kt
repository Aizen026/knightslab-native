package com.example.chess

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.model.EngineLine
import com.example.model.EngineModelTier
import com.example.model.EngineSnapshot
import com.example.model.InstalledStockfishBundle
import com.example.model.SparringStrength
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs real open-source Stockfish 19+ WebAssembly (`nmrugg/stockfish.js` Lite ~2MB
 * or Full Chess.com-configured ~95MB NNUE) offline inside a sandboxed headless
 * Android WebView Web Worker, bridged to Kotlin via UCI protocol.
 *
 * Uses zero `.so`/`.dex` dynamic code loading and streams `.wasm` files straight
 * from local app storage via `shouldInterceptRequest` + `FileInputStream`.
 */
class StockfishWasmEngine(private val context: Context) {

    companion object {
        private const val VIRTUAL_HOST = "stockfish.knightlab.local"
        private const val RUNNER_URL = "https://$VIRTUAL_HOST/runner.html"
        private const val MAX_CACHED_POSITIONS = 400

        private val RUNNER_HTML = """
            <!doctype html>
            <html>
            <head><meta charset="utf-8"></head>
            <body>
            <script>
              let worker = null;
              window.startEngine = function(jsFileName) {
                if (worker) {
                  try { worker.terminate(); } catch (e) {}
                  worker = null;
                }
                try {
                  worker = new Worker('https://$VIRTUAL_HOST/' + jsFileName);
                  worker.onmessage = function(ev) {
                    const line = typeof ev.data === 'string' ? ev.data : String(ev.data || '');
                    if (line) AndroidBridge.onUciLine(line);
                  };
                  worker.onerror = function(ev) {
                    const msg = (ev && ev.message) ? ev.message : 'Stockfish WebAssembly worker failed to initialize.';
                    AndroidBridge.onEngineError(msg);
                  };
                  worker.postMessage('uci');
                } catch (err) {
                  AndroidBridge.onEngineError(String(err));
                }
              };
              window.sendUci = function(cmd) {
                if (worker) worker.postMessage(cmd);
              };
              window.terminateEngine = function() {
                if (worker) {
                  try { worker.terminate(); } catch (e) {}
                  worker = null;
                }
              };
            </script>
            </body>
            </html>
        """.trimIndent()
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val searchMutex = Mutex()
    private val loadMutex = Mutex()

    @Volatile
    private var webView: WebView? = null
    @Volatile
    private var pageLoadedDeferred: CompletableDeferred<Unit>? = null

    @Volatile
    private var activeTierDir: File? = null
    @Volatile
    private var loadedTier: EngineModelTier? = null
    @Volatile
    private var loadedTag: String? = null
    @Volatile
    private var reportedEngineIdName: String? = null

    private var appliedHashMb: Int = -1
    private var appliedMultiPv: Int = -1
    private var appliedLimitStrength: Boolean = false
    private var appliedElo: Int = 3200

    // UCI handshake & active search listeners
    @Volatile
    private var uciOkDeferred: CompletableDeferred<Unit>? = null
    @Volatile
    private var readyOkDeferred: CompletableDeferred<Unit>? = null
    @Volatile
    private var bestMoveDeferred: CompletableDeferred<String?>? = null
    @Volatile
    private var activeSearchCallback: ((String) -> Unit)? = null
    @Volatile
    private var rendererCrashedCallback: ((String) -> Unit)? = null

    private val stopRequested = AtomicBoolean(false)

    // LRU snapshot cache per loaded engine variant
    private val snapshotCache = object : LinkedHashMap<String, EngineSnapshot>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, EngineSnapshot>?): Boolean =
            size > MAX_CACHED_POSITIONS
    }

    fun setRendererCrashHandler(handler: (String) -> Unit) {
        rendererCrashedCallback = handler
    }

    fun getLoadedEngineName(): String? = reportedEngineIdName

    fun isLoadedFor(tier: EngineModelTier, tagName: String): Boolean =
        webView != null && loadedTier == tier && loadedTag == tagName

    @Synchronized
    fun getCacheSize(): Int = snapshotCache.size

    @Synchronized
    fun clearCache() {
        snapshotCache.clear()
    }

    @Synchronized
    fun getCachedSnapshot(fen: String): EngineSnapshot? {
        val key = NativeChessEngine.normalizeFenKey(fen)
        val cached = snapshotCache[key] ?: return null
        return cached.copy(fen = fen, isSearching = false, fromCache = true)
    }

    @Synchronized
    private fun storeInCache(fen: String, lines: List<EngineLine>, engineLabel: String) {
        if (lines.isEmpty()) return
        val key = NativeChessEngine.normalizeFenKey(fen)
        val primary = lines.first()
        val existing = snapshotCache[key]
        if (existing != null &&
            (existing.depth > primary.depth ||
                (existing.depth == primary.depth && existing.lines.size > lines.size))
        ) {
            return
        }
        snapshotCache[key] = EngineSnapshot(
            fen = fen,
            depth = primary.depth,
            nodes = primary.nodes,
            nps = primary.nps,
            bestMoveUci = primary.pvUci.firstOrNull(),
            lines = lines,
            isSearching = false,
            fromCache = true,
            isCloudStockfish = false,
            engineName = engineLabel
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun ensureWebViewReady() {
        if (webView != null) {
            pageLoadedDeferred?.await()
            return
        }
        val ready = CompletableDeferred<Unit>()
        pageLoadedDeferred = ready

        withContext(Dispatchers.Main) {
            val wv = WebView(context.applicationContext).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                addJavascriptInterface(UciJsBridge(), "AndroidBridge")
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val uri = request?.url ?: return super.shouldInterceptRequest(view, request)
                        if (uri.host != VIRTUAL_HOST) return super.shouldInterceptRequest(view, request)

                        val path = uri.path?.trimStart('/').orEmpty()
                        val corsHeaders = mapOf(
                            "Access-Control-Allow-Origin" to "*",
                            "Cache-Control" to "no-store"
                        )
                        if (path == "runner.html" || path.isEmpty()) {
                            return WebResourceResponse(
                                "text/html",
                                "UTF-8",
                                200,
                                "OK",
                                corsHeaders,
                                ByteArrayInputStream(RUNNER_HTML.toByteArray(Charsets.UTF_8))
                            )
                        }

                        val baseDir = activeTierDir ?: return WebResourceResponse(
                            "text/plain", "UTF-8", 404, "Not Found", corsHeaders,
                            ByteArrayInputStream("Engine not mounted".toByteArray())
                        )
                        val targetFile = File(baseDir, path)
                        val canonicalBase = baseDir.canonicalPath
                        val canonicalTarget = targetFile.canonicalPath
                        if (!canonicalTarget.startsWith(canonicalBase) || !targetFile.exists()) {
                            return WebResourceResponse(
                                "text/plain", "UTF-8", 404, "Not Found", corsHeaders,
                                ByteArrayInputStream("Asset not found".toByteArray())
                            )
                        }

                        val mime = when {
                            path.endsWith(".wasm", ignoreCase = true) -> "application/wasm"
                            path.endsWith(".js", ignoreCase = true) -> "application/javascript"
                            else -> "application/octet-stream"
                        }
                        val encoding = if (mime == "application/wasm") null else "UTF-8"
                        return WebResourceResponse(
                            mime,
                            encoding,
                            200,
                            "OK",
                            corsHeaders,
                            FileInputStream(targetFile)
                        )
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (!ready.isCompleted) ready.complete(Unit)
                    }

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        val crashMsg = if (loadedTier == EngineModelTier.FULL) {
                            "Stockfish 19 Full (95 MB NNUE) exceeded WebView memory on this device. Falling back safely."
                        } else {
                            "Stockfish WASM worker renderer stopped unexpectedly."
                        }
                        destroyInternal()
                        failPendingDeferreds(crashMsg)
                        rendererCrashedCallback?.invoke(crashMsg)
                        return true // Prevent app crash!
                    }
                }
            }
            webView = wv
            wv.loadUrl(RUNNER_URL)
        }
        withTimeout(10_000L) { ready.await() }
    }

    /**
     * Loads or hot-swaps a locally installed Stockfish WASM bundle into the WebView worker.
     */
    suspend fun loadBundle(
        tierDir: File,
        bundle: InstalledStockfishBundle
    ): String = loadMutex.withLock {
        if (isLoadedFor(bundle.tier, bundle.tagName)) {
            return@withLock reportedEngineIdName ?: bundle.tier.displayName
        }

        ensureWebViewReady()
        activeTierDir = tierDir
        appliedHashMb = -1
        appliedMultiPv = -1
        appliedLimitStrength = false
        appliedElo = 3200
        reportedEngineIdName = null
        clearCache()

        val uciDone = CompletableDeferred<Unit>()
        uciOkDeferred = uciDone

        val escapedFile = JSONObject.quote(bundle.jsFileName)
        evalJs("window.startEngine($escapedFile);")

        // 95 MB NNUE can take several seconds to compile WASM on mid-range mobile CPUs
        val initTimeoutMs = if (bundle.tier == EngineModelTier.FULL) 45_000L else 18_000L
        withTimeout(initTimeoutMs) {
            uciDone.await()
        }

        sendIsReadyAndAwait(10_000L)

        loadedTier = bundle.tier
        loadedTag = bundle.tagName
        reportedEngineIdName ?: "${bundle.tier.displayName} (${bundle.tagName})"
    }

    fun stop() {
        stopRequested.set(true)
        sendUci("stop")
    }

    fun unload() {
        stopRequested.set(true)
        loadedTier = null
        loadedTag = null
        reportedEngineIdName = null
        appliedHashMb = -1
        appliedMultiPv = -1
        appliedLimitStrength = false
        appliedElo = 3200
        evalJs("if(window.terminateEngine) window.terminateEngine();")
    }

    fun destroy() {
        mainHandler.post { destroyInternal() }
    }

    private fun destroyInternal() {
        val wv = webView
        webView = null
        loadedTier = null
        loadedTag = null
        reportedEngineIdName = null
        pageLoadedDeferred = null
        appliedHashMb = -1
        appliedMultiPv = -1
        appliedLimitStrength = false
        appliedElo = 3200
        if (wv != null) {
            try {
                wv.stopLoading()
                wv.removeJavascriptInterface("AndroidBridge")
                wv.destroy()
            } catch (_: Exception) {
            }
        }
    }

    private fun failPendingDeferreds(reason: String) {
        val ex = IllegalStateException(reason)
        uciOkDeferred?.completeExceptionally(ex)
        readyOkDeferred?.completeExceptionally(ex)
        bestMoveDeferred?.completeExceptionally(ex)
        uciOkDeferred = null
        readyOkDeferred = null
        bestMoveDeferred = null
        activeSearchCallback = null
    }

    private fun evalJs(script: String) {
        mainHandler.post {
            webView?.evaluateJavascript(script, null)
        }
    }

    private fun sendUci(command: String) {
        val quoted = JSONObject.quote(command)
        evalJs("window.sendUci($quoted);")
    }

    private suspend fun sendIsReadyAndAwait(timeoutMs: Long = 8_000L) {
        val deferred = CompletableDeferred<Unit>()
        readyOkDeferred = deferred
        sendUci("isready")
        withTimeout(timeoutMs) { deferred.await() }
    }

    private suspend fun configureOptionsIfNeeded(
        hashMb: Int,
        multiPv: Int,
        limitStrength: Boolean = false,
        targetElo: Int = 3200
    ) {
        var changed = false
        val clampedHash = hashMb.coerceIn(8, 128)
        val clampedMultiPv = multiPv.coerceIn(1, 3)
        val clampedElo = targetElo.coerceIn(1320, 3190)

        if (appliedHashMb != clampedHash) {
            sendUci("setoption name Hash value $clampedHash")
            appliedHashMb = clampedHash
            changed = true
        }
        if (appliedMultiPv != clampedMultiPv) {
            sendUci("setoption name MultiPV value $clampedMultiPv")
            appliedMultiPv = clampedMultiPv
            changed = true
        }
        if (appliedLimitStrength != limitStrength) {
            sendUci("setoption name UCI_LimitStrength value $limitStrength")
            appliedLimitStrength = limitStrength
            changed = true
        }
        if (limitStrength && appliedElo != clampedElo) {
            sendUci("setoption name UCI_Elo value $clampedElo")
            appliedElo = clampedElo
            changed = true
        }
        if (changed) {
            sendIsReadyAndAwait()
        }
    }

    /**
     * Streams live Stockfish 19+ MultiPV analysis for a position.
     */
    suspend fun analyzePosition(
        fen: String,
        targetDepth: Int,
        multiPV: Int,
        hashMb: Int,
        forceRecalculate: Boolean = false,
        onUpdate: (EngineSnapshot) -> Unit
    ) {
        val cached = getCachedSnapshot(fen)
        if (!forceRecalculate && cached != null && cached.depth >= targetDepth && cached.lines.size >= multiPV) {
            onUpdate(cached)
            return
        }

        // Stop any active search cleanly before acquiring mutex
        stop()

        searchMutex.withLock {
            if (webView == null || loadedTier == null) {
                throw IllegalStateException("Stockfish WASM engine is not loaded.")
            }

            stopRequested.set(false)
            if (cached != null) {
                onUpdate(cached.copy(isSearching = true))
            }

            configureOptionsIfNeeded(hashMb = hashMb, multiPv = multiPV)

            val sideSign = if (fen.trim().split(Regex("\\s+")).getOrNull(1) == "b") -1 else 1
            val engineLabel = buildActiveLabel()
            val linesByMultiPv = ConcurrentHashMap<Int, EngineLine>()
            val bmDeferred = CompletableDeferred<String?>()
            bestMoveDeferred = bmDeferred

            var lastEmitMs = 0L

            activeSearchCallback = { rawLine ->
                if (rawLine.startsWith("info ") && rawLine.contains(" pv ")) {
                    val parsed = parseUciInfoLine(rawLine, fen, sideSign)
                    if (parsed != null && parsed.multipv <= multiPV) {
                        linesByMultiPv[parsed.multipv] = parsed
                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 110L || parsed.depth >= targetDepth) {
                            lastEmitMs = now
                            val sorted = linesByMultiPv.values.sortedBy { it.multipv }
                            val primary = sorted.firstOrNull()
                            if (primary != null) {
                                onUpdate(
                                    EngineSnapshot(
                                        fen = fen,
                                        depth = primary.depth,
                                        nodes = primary.nodes,
                                        nps = primary.nps,
                                        bestMoveUci = primary.pvUci.firstOrNull(),
                                        lines = sorted,
                                        isSearching = !stopRequested.get(),
                                        fromCache = false,
                                        isCloudStockfish = false,
                                        engineName = engineLabel
                                    )
                                )
                            }
                        }
                    }
                }
            }

            sendUci("position fen $fen")
            sendUci("go depth ${targetDepth.coerceIn(6, 24)}")

            try {
                withTimeout(90_000L) {
                    bmDeferred.await()
                }
            } catch (_: Exception) {
                sendUci("stop")
            } finally {
                activeSearchCallback = null
                bestMoveDeferred = null
            }

            val finalLines = linesByMultiPv.values.sortedBy { it.multipv }
            if (finalLines.isNotEmpty()) {
                storeInCache(fen, finalLines, engineLabel)
                val primary = finalLines.first()
                onUpdate(
                    EngineSnapshot(
                        fen = fen,
                        depth = primary.depth,
                        nodes = primary.nodes,
                        nps = primary.nps,
                        bestMoveUci = primary.pvUci.firstOrNull(),
                        lines = finalLines,
                        isSearching = false,
                        fromCache = false,
                        isCloudStockfish = false,
                        engineName = engineLabel
                    )
                )
            }
        }
    }

    /**
     * Evaluates a single position sequentially for Full-Game Review.
     */
    suspend fun evaluatePositionLines(
        fen: String,
        reviewDepth: Int,
        multiPV: Int = 2,
        hashMb: Int = 32
    ): List<EngineLine> {
        val cached = getCachedSnapshot(fen)
        if (cached != null && cached.depth >= reviewDepth && cached.lines.size >= multiPV) {
            return cached.lines
        }

        stop()

        return searchMutex.withLock {
            if (webView == null || loadedTier == null) return@withLock emptyList()

            stopRequested.set(false)
            configureOptionsIfNeeded(hashMb = hashMb, multiPv = multiPV)

            val sideSign = if (fen.trim().split(Regex("\\s+")).getOrNull(1) == "b") -1 else 1
            val engineLabel = buildActiveLabel()
            val linesByMultiPv = ConcurrentHashMap<Int, EngineLine>()
            val bmDeferred = CompletableDeferred<String?>()
            bestMoveDeferred = bmDeferred

            activeSearchCallback = { rawLine ->
                if (rawLine.startsWith("info ") && rawLine.contains(" pv ")) {
                    val parsed = parseUciInfoLine(rawLine, fen, sideSign)
                    if (parsed != null && parsed.multipv <= multiPV) {
                        linesByMultiPv[parsed.multipv] = parsed
                    }
                }
            }

            val clampedDepth = reviewDepth.coerceIn(8, 20)
            // Guard per-ply movetime so full-game review stays responsive even on 95MB Full NNUE
            val maxMoveTimeMs = if (loadedTier == EngineModelTier.FULL) 3200 else 1800
            sendUci("position fen $fen")
            sendUci("go depth $clampedDepth movetime $maxMoveTimeMs")

            try {
                withTimeout(maxMoveTimeMs + 8_000L) {
                    bmDeferred.await()
                }
            } catch (_: Exception) {
                sendUci("stop")
            } finally {
                activeSearchCallback = null
                bestMoveDeferred = null
            }

            val sorted = linesByMultiPv.values.sortedBy { it.multipv }
            if (sorted.isNotEmpty()) {
                storeInCache(fen, sorted, engineLabel)
            }
            sorted
        }
    }

    /**
     * Picks a sparring move from Stockfish 19 at the requested Elo strength.
     * Uses Stockfish UCI_LimitStrength + UCI_Elo (and gentle MultiPV variety for sub-1320 levels).
     */
    suspend fun findSparringMove(
        fen: String,
        strength: SparringStrength,
        hashMb: Int = 32
    ): String? {
        stop()
        return searchMutex.withLock {
            if (webView == null || loadedTier == null) return@withLock null
            stopRequested.set(false)

            val useLimit = strength != SparringStrength.MAX
            val requestMultiPv = if (strength == SparringStrength.BEGINNER || strength == SparringStrength.CLUB) 3 else 1
            configureOptionsIfNeeded(
                hashMb = hashMb,
                multiPv = requestMultiPv,
                limitStrength = useLimit,
                targetElo = strength.elo
            )

            val sideSign = if (fen.trim().split(Regex("\\s+")).getOrNull(1) == "b") -1 else 1
            val linesByMultiPv = ConcurrentHashMap<Int, EngineLine>()
            val bmDeferred = CompletableDeferred<String?>()
            bestMoveDeferred = bmDeferred

            activeSearchCallback = { rawLine ->
                if (requestMultiPv > 1 && rawLine.startsWith("info ") && rawLine.contains(" pv ")) {
                    val parsed = parseUciInfoLine(rawLine, fen, sideSign)
                    if (parsed != null && parsed.multipv <= requestMultiPv) {
                        linesByMultiPv[parsed.multipv] = parsed
                    }
                }
            }

            val moveTimeMs = when (strength) {
                SparringStrength.BEGINNER -> 350
                SparringStrength.CLUB -> 500
                SparringStrength.INTERMEDIATE -> 650
                SparringStrength.EXPERT -> 900
                SparringStrength.MASTER -> 1200
                SparringStrength.MAX -> 1500
            }
            sendUci("position fen $fen")
            sendUci("go depth ${strength.depthCap.coerceIn(1, 18)} movetime $moveTimeMs")

            val bestMove = try {
                withTimeout(moveTimeMs + 6_000L) { bmDeferred.await() }
            } catch (_: Exception) {
                sendUci("stop")
                null
            } finally {
                activeSearchCallback = null
                bestMoveDeferred = null
            }

            val candidates = linesByMultiPv.values
                .sortedBy { it.multipv }
                .mapNotNull { it.pvUci.firstOrNull() }
                .filter { it.length >= 4 && it != "(none)" }

            if (candidates.size >= 2 && (strength == SparringStrength.BEGINNER || strength == SparringStrength.CLUB)) {
                val roll = kotlin.random.Random.nextDouble()
                val chosen = if (strength == SparringStrength.BEGINNER) {
                    when {
                        roll < 0.45 -> candidates[0]
                        roll < 0.80 -> candidates.getOrElse(1) { candidates[0] }
                        else -> candidates.getOrElse(2) { candidates.last() }
                    }
                } else {
                    when {
                        roll < 0.70 -> candidates[0]
                        roll < 0.92 -> candidates.getOrElse(1) { candidates[0] }
                        else -> candidates.getOrElse(2) { candidates.last() }
                    }
                }
                return@withLock chosen
            }

            bestMove?.takeIf { it.length >= 4 && it != "(none)" } ?: candidates.firstOrNull()
        }
    }

    /**
     * Fast full-strength Stockfish best-move lookup for Study / Endgame hints.
     */
    suspend fun findFastBestMove(fen: String, hashMb: Int = 32): String? {
        getCachedSnapshot(fen)?.bestMoveUci?.let { return it }
        stop()
        return searchMutex.withLock {
            if (webView == null || loadedTier == null) return@withLock null
            stopRequested.set(false)
            configureOptionsIfNeeded(hashMb = hashMb, multiPv = 1, limitStrength = false)

            val bmDeferred = CompletableDeferred<String?>()
            bestMoveDeferred = bmDeferred
            activeSearchCallback = null

            sendUci("position fen $fen")
            sendUci("go depth 12 movetime 900")
            try {
                withTimeout(6_000L) { bmDeferred.await() }
                    ?.takeIf { it.length >= 4 && it != "(none)" }
            } catch (_: Exception) {
                sendUci("stop")
                null
            } finally {
                activeSearchCallback = null
                bestMoveDeferred = null
            }
        }
    }

    private fun buildActiveLabel(): String {
        val base = reportedEngineIdName ?: when (loadedTier) {
            EngineModelTier.FULL -> "Stockfish 19 Full"
            EngineModelTier.LITE -> "Stockfish 19 Lite"
            else -> "Stockfish 19"
        }
        return when (loadedTier) {
            EngineModelTier.FULL -> "$base (95MB NNUE)"
            EngineModelTier.LITE -> "$base (Lite NNUE)"
            else -> base
        }
    }

    private fun parseUciInfoLine(line: String, fen: String, sideSign: Int): EngineLine? {
        val tokens = line.trim().split(Regex("\\s+"))
        var depth = 0
        var seldepth = 0
        var multipv = 1
        var scoreCp: Int? = null
        var scoreMate: Int? = null
        var nodes = 0L
        var nps = 0L
        var timeMs = 0L
        var pvStartIdx = -1

        var i = 1
        while (i < tokens.size) {
            when (tokens[i]) {
                "depth" -> {
                    depth = tokens.getOrNull(i + 1)?.toIntOrNull() ?: depth
                    i += 2
                }
                "seldepth" -> {
                    seldepth = tokens.getOrNull(i + 1)?.toIntOrNull() ?: seldepth
                    i += 2
                }
                "multipv" -> {
                    multipv = tokens.getOrNull(i + 1)?.toIntOrNull() ?: multipv
                    i += 2
                }
                "score" -> {
                    val kind = tokens.getOrNull(i + 1)
                    val value = tokens.getOrNull(i + 2)?.toIntOrNull()
                    if (kind == "cp" && value != null) {
                        scoreCp = value * sideSign
                        scoreMate = null
                    } else if (kind == "mate" && value != null) {
                        scoreMate = value * sideSign
                        scoreCp = null
                    }
                    i += 3
                }
                "nodes" -> {
                    nodes = tokens.getOrNull(i + 1)?.toLongOrNull() ?: nodes
                    i += 2
                }
                "nps" -> {
                    nps = tokens.getOrNull(i + 1)?.toLongOrNull() ?: nps
                    i += 2
                }
                "time" -> {
                    timeMs = tokens.getOrNull(i + 1)?.toLongOrNull() ?: timeMs
                    i += 2
                }
                "pv" -> {
                    pvStartIdx = i + 1
                    break
                }
                else -> i++
            }
        }

        if (pvStartIdx < 0 || pvStartIdx >= tokens.size || depth <= 0) return null
        val pvUci = tokens.subList(pvStartIdx, tokens.size)
        val pvSan = PgnCodec.uciPvToSan(fen, pvUci, 10)
        return EngineLine(
            multipv = multipv,
            depth = depth,
            seldepth = if (seldepth > 0) seldepth else depth,
            scoreCp = scoreCp,
            scoreMate = scoreMate,
            pvUci = pvUci,
            pvSan = pvSan,
            nodes = nodes,
            nps = nps,
            timeMs = timeMs,
            isCloudStockfish = false
        )
    }

    private inner class UciJsBridge {
        @JavascriptInterface
        fun onUciLine(raw: String) {
            val line = raw.trim()
            if (line.isEmpty()) return
            when {
                line.startsWith("id name ") -> {
                    reportedEngineIdName = line.removePrefix("id name ").trim()
                }
                line == "uciok" -> {
                    uciOkDeferred?.let { if (!it.isCompleted) it.complete(Unit) }
                }
                line == "readyok" -> {
                    readyOkDeferred?.let { if (!it.isCompleted) it.complete(Unit) }
                }
                line.startsWith("bestmove ") -> {
                    val bm = line.split(Regex("\\s+")).getOrNull(1)
                    bestMoveDeferred?.let { if (!it.isCompleted) it.complete(bm) }
                }
                line.startsWith("info ") -> {
                    activeSearchCallback?.invoke(line)
                }
            }
        }

        @JavascriptInterface
        fun onEngineError(message: String) {
            failPendingDeferreds(message)
        }
    }
}
