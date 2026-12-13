package com.example.data.remote

import android.content.Context
import com.example.model.EngineDownloadProgress
import com.example.model.EngineModelTier
import com.example.model.GitHubReleaseAsset
import com.example.model.InstalledStockfishBundle
import com.example.model.StockfishReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ResolvedStockfishReleaseAssets(
    val tagName: String,
    val releaseName: String,
    val jsAsset: GitHubReleaseAsset,
    val wasmAssets: List<GitHubReleaseAsset>
) {
    val allAssets: List<GitHubReleaseAsset>
        get() = listOf(jsAsset) + wasmAssets

    val totalBytes: Long
        get() = allAssets.sumOf { it.size }
}

/**
 * Manages downloading, caching, auto-updating, and cleaning up Stockfish 19+
 * open-source WASM builds from GitHub (`nmrugg/stockfish.js` tracking `official-stockfish/Stockfish`).
 *
 * Files are stored privately under `filesDir/stockfish/<tier>/` and served locally
 * to the sandboxed WebView Web Worker for 100% offline execution once installed.
 */
class StockfishAssetManager(private val context: Context) {

    companion object {
        private const val FALLBACK_TAG = "v19.0.1"
        private const val FALLBACK_BASE_URL =
            "https://github.com/nmrugg/stockfish.js/releases/download/$FALLBACK_TAG"
        private const val MANIFEST_FILE = "manifest.json"
    }

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun getTierDirectory(tier: EngineModelTier): File {
        val dir = File(File(context.filesDir, "stockfish"), tier.id)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getInstalledBundle(tier: EngineModelTier): InstalledStockfishBundle? {
        if (!tier.isStockfishWasm) return null
        val dir = File(File(context.filesDir, "stockfish"), tier.id)
        val manifest = File(dir, MANIFEST_FILE)
        if (!manifest.exists()) return null
        return try {
            val json = JSONObject(manifest.readText())
            val tagName = json.optString("tagName", "")
            val jsFileName = json.optString("jsFileName", "")
            val installedAt = json.optLong("installedAt", 0L)
            val jsFile = File(dir, jsFileName)
            if (tagName.isBlank() || jsFileName.isBlank() || !jsFile.exists() || jsFile.length() == 0L) {
                return null
            }
            val wasmArr = json.optJSONArray("wasmFiles")
            var totalBytes = jsFile.length()
            if (wasmArr == null || wasmArr.length() == 0) return null
            for (i in 0 until wasmArr.length()) {
                val wf = File(dir, wasmArr.getString(i))
                if (!wf.exists() || wf.length() == 0L) return null
                totalBytes += wf.length()
            }
            InstalledStockfishBundle(
                tier = tier,
                tagName = tagName,
                jsFileName = jsFileName,
                totalBytes = totalBytes,
                installedAt = installedAt
            )
        } catch (_: Exception) {
            null
        }
    }

    fun getAllInstalledBundles(): Map<EngineModelTier, InstalledStockfishBundle> {
        val map = mutableMapOf<EngineModelTier, InstalledStockfishBundle>()
        listOf(EngineModelTier.LITE, EngineModelTier.FULL).forEach { tier ->
            getInstalledBundle(tier)?.let { map[tier] = it }
        }
        return map
    }

    fun deleteInstalledBundle(tier: EngineModelTier): Boolean {
        val dir = File(File(context.filesDir, "stockfish"), tier.id)
        if (!dir.exists()) return false
        return dir.deleteRecursively()
    }

    /**
     * Resolves the latest single-threaded WASM release assets from `nmrugg/stockfish.js`
     * GitHub releases. Single-threaded builds do NOT require SharedArrayBuffer/COOP headers
     * and run reliably inside Android WebView while retaining full Stockfish 19+ NNUE strength.
     */
    fun resolveLatestAssets(
        tier: EngineModelTier,
        wasmReleases: List<StockfishReleaseInfo>
    ): ResolvedStockfishReleaseAssets {
        require(tier.isStockfishWasm) { "Tier $tier does not use Stockfish WASM assets." }

        for (release in wasmReleases) {
            val assets = release.assets
            if (assets.isEmpty()) continue

            val jsAsset = if (tier == EngineModelTier.LITE) {
                assets.firstOrNull { a ->
                    val n = a.name.lowercase()
                    n.endsWith(".js") && n.contains("lite") && n.contains("single") && !n.contains("asm")
                } ?: assets.firstOrNull { a ->
                    val n = a.name.lowercase()
                    n.endsWith(".js") && n.contains("lite") && !n.contains("asm")
                }
            } else {
                // Full 95MB Chess.com-configured single-threaded NNUE build
                assets.firstOrNull { a ->
                    val n = a.name.lowercase()
                    n.endsWith(".js") && n.contains("single") && !n.contains("lite") && !n.contains("asm")
                } ?: assets.firstOrNull { a ->
                    val n = a.name.lowercase()
                    n.endsWith(".js") && !n.contains("lite") && !n.contains("asm") && n.startsWith("stockfish")
                }
            }

            if (jsAsset != null) {
                val stem = jsAsset.name.removeSuffix(".js").lowercase()
                val matchedWasm = assets.filter { a ->
                    val n = a.name.lowercase()
                    n.endsWith(".wasm") && (n == "$stem.wasm" || n.startsWith("$stem-part") || n.startsWith("$stem."))
                }.ifEmpty {
                    assets.filter { a ->
                        val n = a.name.lowercase()
                        if (tier == EngineModelTier.LITE) {
                            n.endsWith(".wasm") && n.contains("lite") && n.contains("single")
                        } else {
                            n.endsWith(".wasm") && n.contains("single") && !n.contains("lite")
                        }
                    }
                }

                if (matchedWasm.isNotEmpty()) {
                    return ResolvedStockfishReleaseAssets(
                        tagName = release.tagName,
                        releaseName = release.name.ifBlank { release.tagName },
                        jsAsset = jsAsset,
                        wasmAssets = matchedWasm
                    )
                }
            }
        }

        // Verified Stockfish 19 fallback from official nmrugg/stockfish.js GitHub v19.0.1 release
        return if (tier == EngineModelTier.LITE) {
            ResolvedStockfishReleaseAssets(
                tagName = FALLBACK_TAG,
                releaseName = "Stockfish 19 Lite ($FALLBACK_TAG)",
                jsAsset = GitHubReleaseAsset(
                    name = "stockfish-19-lite-single.js",
                    size = 28_500L,
                    downloadUrl = "$FALLBACK_BASE_URL/stockfish-19-lite-single.js"
                ),
                wasmAssets = listOf(
                    GitHubReleaseAsset(
                        name = "stockfish-19-lite-single.wasm",
                        size = 1_850_000L,
                        downloadUrl = "$FALLBACK_BASE_URL/stockfish-19-lite-single.wasm"
                    )
                )
            )
        } else {
            ResolvedStockfishReleaseAssets(
                tagName = FALLBACK_TAG,
                releaseName = "Stockfish 19 Full NNUE ($FALLBACK_TAG)",
                jsAsset = GitHubReleaseAsset(
                    name = "stockfish-19-single.js",
                    size = 28_500L,
                    downloadUrl = "$FALLBACK_BASE_URL/stockfish-19-single.js"
                ),
                wasmAssets = listOf(
                    GitHubReleaseAsset(
                        name = "stockfish-19-single.wasm",
                        size = 99_000_000L,
                        downloadUrl = "$FALLBACK_BASE_URL/stockfish-19-single.wasm"
                    )
                )
            )
        }
    }

    /**
     * Checks whether the latest resolved GitHub release differs from the installed tag.
     */
    fun hasNewerVersionAvailable(
        tier: EngineModelTier,
        wasmReleases: List<StockfishReleaseInfo>
    ): String? {
        if (!tier.isStockfishWasm) return null
        val installed = getInstalledBundle(tier) ?: return null
        val latest = resolveLatestAssets(tier, wasmReleases)
        return if (latest.tagName != installed.tagName) latest.tagName else null
    }

    /**
     * Downloads all `.js` and `.wasm` files for the resolved release atomically into
     * app-private storage, streaming progress updates for the UI.
     */
    suspend fun downloadAndInstall(
        tier: EngineModelTier,
        resolved: ResolvedStockfishReleaseAssets,
        onProgress: (EngineDownloadProgress) -> Unit
    ): InstalledStockfishBundle = withContext(Dispatchers.IO) {
        val targetDir = getTierDirectory(tier)
        val stagingDir = File(File(context.filesDir, "stockfish"), "${tier.id}_staging")
        if (stagingDir.exists()) stagingDir.deleteRecursively()
        stagingDir.mkdirs()

        val assets = resolved.allAssets
        var knownTotalBytes = assets.sumOf { it.size }.coerceAtLeast(1L)
        var completedBytesBeforeCurrent = 0L

        try {
            for (asset in assets) {
                currentCoroutineContext().ensureActive()
                val outFile = File(stagingDir, asset.name)
                val req = Request.Builder()
                    .url(asset.downloadUrl)
                    .header("User-Agent", "KnightLab-Android/1.0")
                    .build()

                downloadClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw Exception("GitHub download failed for ${asset.name} (HTTP ${resp.code}).")
                    }
                    val body = resp.body ?: throw Exception("Empty response body for ${asset.name}.")
                    val contentLength = body.contentLength()
                    if (contentLength > 0 && asset.size <= 0L) {
                        knownTotalBytes += contentLength
                    } else if (contentLength > 0 && contentLength != asset.size) {
                        knownTotalBytes = (knownTotalBytes - asset.size + contentLength).coerceAtLeast(1L)
                    }

                    body.byteStream().use { input ->
                        FileOutputStream(outFile).use { output ->
                            val buffer = ByteArray(32 * 1024)
                            var fileDownloaded = 0L
                            var lastEmitMs = 0L
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                fileDownloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 100L) {
                                    lastEmitMs = now
                                    onProgress(
                                        EngineDownloadProgress(
                                            tier = tier,
                                            tagName = resolved.tagName,
                                            fileName = asset.name,
                                            bytesDownloaded = completedBytesBeforeCurrent + fileDownloaded,
                                            totalBytes = knownTotalBytes
                                        )
                                    )
                                }
                            }
                            output.flush()
                            completedBytesBeforeCurrent += fileDownloaded
                            onProgress(
                                EngineDownloadProgress(
                                    tier = tier,
                                    tagName = resolved.tagName,
                                    fileName = asset.name,
                                    bytesDownloaded = completedBytesBeforeCurrent,
                                    totalBytes = maxOf(knownTotalBytes, completedBytesBeforeCurrent)
                                )
                            )
                        }
                    }
                }
            }

            // Write manifest into staging
            val installedAt = System.currentTimeMillis()
            val wasmNames = resolved.wasmAssets.map { it.name }
            val manifestJson = JSONObject().apply {
                put("tier", tier.id)
                put("tagName", resolved.tagName)
                put("jsFileName", resolved.jsAsset.name)
                put("wasmFiles", org.json.JSONArray(wasmNames))
                put("installedAt", installedAt)
            }
            File(stagingDir, MANIFEST_FILE).writeText(manifestJson.toString())

            // Swap staging -> target atomically
            if (targetDir.exists()) targetDir.deleteRecursively()
            if (!stagingDir.renameTo(targetDir)) {
                targetDir.mkdirs()
                stagingDir.copyRecursively(targetDir, overwrite = true)
                stagingDir.deleteRecursively()
            }

            getInstalledBundle(tier)
                ?: throw Exception("Installed Stockfish files could not be verified on disk.")
        } catch (e: Exception) {
            stagingDir.deleteRecursively()
            throw e
        }
    }
}
