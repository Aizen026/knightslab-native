package com.example.data.remote

import com.example.model.LichessExplorerMove
import com.example.model.LichessExplorerResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Live Lichess Opening Explorer API client (Masters & Lichess Community databases).
 * Requires zero API key; fails cleanly offline so bundled offline openings remain seamless.
 */
class OpeningExplorerService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun fetchExplorerStats(
        fen: String,
        mastersDatabase: Boolean = true
    ): LichessExplorerResult = withContext(Dispatchers.IO) {
        val encodedFen = URLEncoder.encode(fen, "UTF-8")
        val endpoint = if (mastersDatabase) {
            "https://explorer.lichess.ovh/masters?fen=$encodedFen&moves=8&topGames=0"
        } else {
            "https://explorer.lichess.ovh/lichess?variant=standard&speeds=blitz,rapid,classical&ratings=1800,2000,2200,2500&fen=$encodedFen&moves=8&topGames=0&recentGames=0"
        }

        val req = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/json")
            .header("User-Agent", "KnightLab-Android/1.0")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw Exception("Lichess Explorer unavailable (${resp.code}).")
            }
            val body = resp.body?.string() ?: throw Exception("Empty response from Lichess Explorer.")
            val json = JSONObject(body)

            val whiteTotal = json.optLong("white", 0L)
            val drawsTotal = json.optLong("draws", 0L)
            val blackTotal = json.optLong("black", 0L)
            val openingObj = json.optJSONObject("opening")
            val openingName = openingObj?.optString("name", "")?.takeIf { it.isNotBlank() }
            val openingEco = openingObj?.optString("eco", "")?.takeIf { it.isNotBlank() }

            val movesArr = json.optJSONArray("moves")
            val moves = mutableListOf<LichessExplorerMove>()
            if (movesArr != null) {
                for (i in 0 until movesArr.length()) {
                    val m = movesArr.getJSONObject(i)
                    val uci = m.optString("uci", "")
                    val san = m.optString("san", "")
                    if (uci.isBlank() || san.isBlank()) continue
                    moves.add(
                        LichessExplorerMove(
                            uci = uci,
                            san = san,
                            whiteWins = m.optLong("white", 0L),
                            draws = m.optLong("draws", 0L),
                            blackWins = m.optLong("black", 0L),
                            averageRating = m.optInt("averageRating", 0).takeIf { it > 0 }
                        )
                    )
                }
            }

            LichessExplorerResult(
                fen = fen,
                databaseLabel = if (mastersDatabase) "Masters DB" else "Lichess 1800+",
                openingName = openingName,
                openingEco = openingEco,
                totalGames = whiteTotal + drawsTotal + blackTotal,
                moves = moves
            )
        }
    }
}
