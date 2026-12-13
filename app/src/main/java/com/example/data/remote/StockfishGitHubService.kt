package com.example.data.remote

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.StatFs
import com.example.model.EngineUpdateState
import com.example.model.GitHubReleaseAsset
import com.example.model.StockfishReleaseInfo
import com.example.model.UpdateCadence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

data class DeviceHardwareProfile(
    val ramGb: Double?,
    val cpuCores: Int,
    val freeStorageMb: Long?,
    val isLowEnd: Boolean,
    val isOnline: Boolean
) {
    fun summaryText(): String {
        val parts = mutableListOf<String>()
        if (ramGb != null) parts.add(String.format(java.util.Locale.US, "%.1f GB RAM", ramGb))
        parts.add("$cpuCores CPU Cores")
        parts.add("Android Native")
        if (freeStorageMb != null) {
            parts.add(
                if (freeStorageMb >= 1024) {
                    String.format(java.util.Locale.US, "%.1f GB Free", freeStorageMb / 1024.0)
                } else {
                    "$freeStorageMb MB Free"
                }
            )
        }
        return parts.joinToString(" · ")
    }
}

class StockfishGitHubService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    fun detectDeviceProfile(context: Context): DeviceHardwareProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val ramGb = if (am != null) {
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        } else null

        val cores = Runtime.getRuntime().availableProcessors()
        val freeStorageMb = try {
            val stat = StatFs(Environment.getDataDirectory().path)
            (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
        } catch (_: Exception) {
            null
        }

        val isLowEnd = (ramGb != null && ramGb <= 4.0) || cores <= 4
        return DeviceHardwareProfile(
            ramGb = ramGb,
            cpuCores = cores,
            freeStorageMb = freeStorageMb,
            isLowEnd = isLowEnd,
            isOnline = isNetworkOnline(context)
        )
    }

    fun isNetworkOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun shouldAutoCheckUpdates(lastCheckedAt: Long?, cadence: UpdateCadence): Boolean {
        if (cadence == UpdateCadence.MANUAL) return false
        if (lastCheckedAt == null) return true
        val elapsed = System.currentTimeMillis() - lastCheckedAt
        val threshold = if (cadence == UpdateCadence.DAILY) 86_400_000L else 604_800_000L
        return elapsed >= threshold
    }

    private fun fetchRepoReleases(repo: String): List<StockfishReleaseInfo> {
        val req = Request.Builder()
            .url("https://api.github.com/repos/$repo/releases?per_page=5")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "KnightLab-Android/1.0")
            .build()

        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                throw Exception("GitHub API error for $repo (${res.code}).")
            }
            val arr = JSONArray(res.body?.string().orEmpty())
            val out = mutableListOf<StockfishReleaseInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val assetsArr = obj.optJSONArray("assets")
                val assets = mutableListOf<GitHubReleaseAsset>()
                if (assetsArr != null) {
                    for (j in 0 until assetsArr.length()) {
                        val a = assetsArr.getJSONObject(j)
                        assets.add(
                            GitHubReleaseAsset(
                                name = a.optString("name", ""),
                                size = a.optLong("size", 0L),
                                downloadUrl = a.optString("browser_download_url", "")
                            )
                        )
                    }
                }
                val tag = obj.optString("tag_name", "")
                out.add(
                    StockfishReleaseInfo(
                        repo = repo,
                        tagName = tag,
                        name = obj.optString("name", tag).ifBlank { tag },
                        publishedAt = obj.optString("published_at", ""),
                        htmlUrl = obj.optString("html_url", ""),
                        body = obj.optString("body", ""),
                        assets = assets
                    )
                )
            }
            return out
        }
    }

    suspend fun checkGitHubUpdates(current: EngineUpdateState): EngineUpdateState =
        withContext(Dispatchers.IO) {
            var upstream = current.upstreamReleases
            var wasm = current.wasmReleases
            var upstreamErr: Exception? = null
            var wasmErr: Exception? = null

            try {
                upstream = fetchRepoReleases("official-stockfish/Stockfish")
            } catch (e: Exception) {
                upstreamErr = e
            }

            try {
                wasm = fetchRepoReleases("nmrugg/stockfish.js")
            } catch (e: Exception) {
                wasmErr = e
            }

            if (upstreamErr != null && wasmErr != null) {
                throw Exception("Could not reach GitHub API. Check your connection and try again.")
            }

            current.copy(
                lastCheckedAt = System.currentTimeMillis(),
                upstreamReleases = upstream,
                wasmReleases = wasm
            )
        }
}
