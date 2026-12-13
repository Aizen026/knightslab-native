package com.example.data.remote

import com.example.model.GameSource
import com.example.model.RemoteGameSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class GameImportService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun formatUnixDate(ms: Long): String {
        return SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date(ms))
    }

    private fun countMovesFromPgn(pgn: String): Int {
        val body = pgn.replace(Regex("""\[[^\]]*\]"""), " ")
            .replace(Regex("""\{[^}]*\}"""), " ")
        return body.split(Regex("\\s+")).count { tok ->
            tok.isNotEmpty() &&
                !tok.matches(Regex("""^\d+\.+$""")) &&
                tok !in setOf("1-0", "0-1", "1/2-1/2", "*")
        }
    }

    private fun parseOpeningFromEcoUrl(ecoUrl: String?): String {
        if (ecoUrl.isNullOrBlank()) return "Standard Chess"
        val last = ecoUrl.substringAfterLast('/')
        if (last.isBlank()) return "Standard Chess"
        return try {
            URLDecoder.decode(last, "UTF-8")
                .replace('-', ' ')
                .split(' ')
                .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
        } catch (_: Exception) {
            "Standard Chess"
        }
    }

    suspend fun fetchLichessGames(username: String, max: Int = 20): List<RemoteGameSummary> =
        withContext(Dispatchers.IO) {
            val cleanUser = username.trim()
            if (cleanUser.isEmpty()) throw IllegalArgumentException("Enter a Lichess username.")

            val encoded = URLEncoder.encode(cleanUser, "UTF-8")
            val url = "https://lichess.org/api/games/user/$encoded?max=$max&pgnInJson=true&opening=true&clocks=false&evals=false"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/x-ndjson")
                .header("User-Agent", "KnightLab-Android/1.0")
                .build()

            client.newCall(req).execute().use { res ->
                when (res.code) {
                    404 -> throw Exception("Lichess user \"$cleanUser\" was not found.")
                    429 -> throw Exception("Lichess rate limit reached. Wait a few seconds and try again.")
                }
                if (!res.isSuccessful) {
                    throw Exception("Lichess request failed (${res.code}).")
                }

                val text = res.body?.string().orEmpty()
                val games = mutableListOf<RemoteGameSummary>()
                for (line in text.lineSequence()) {
                    val trimmed = line.trim()
                    if (trimmed.isEmpty()) continue
                    try {
                        val g = JSONObject(trimmed)
                        val variant = g.optString("variant", "standard")
                        if (variant != "standard") continue
                        val pgn = g.optString("pgn", "")
                        if (pgn.isEmpty()) continue

                        val players = g.optJSONObject("players")
                        val wObj = players?.optJSONObject("white")
                        val bObj = players?.optJSONObject("black")
                        val white = wObj?.optJSONObject("user")?.optString("name")?.takeIf { it.isNotBlank() }
                            ?: if (wObj?.has("aiLevel") == true) "Stockfish AI L${wObj.optInt("aiLevel")}" else "Anonymous"
                        val black = bObj?.optJSONObject("user")?.optString("name")?.takeIf { it.isNotBlank() }
                            ?: if (bObj?.has("aiLevel") == true) "Stockfish AI L${bObj.optInt("aiLevel")}" else "Anonymous"

                        val winner = g.optString("winner", "")
                        val status = g.optString("status", "")
                        val result = when {
                            winner == "white" -> "1-0"
                            winner == "black" -> "0-1"
                            status == "draw" || status == "stalemate" -> "1/2-1/2"
                            else -> "*"
                        }

                        val speed = g.optString("speed", "Game")
                        val clock = g.optJSONObject("clock")
                        val tc = if (clock != null) {
                            "${Math.round(clock.optInt("initial") / 60.0)}+${clock.optInt("increment")}"
                        } else {
                            speed.ifBlank { "Correspondence" }
                        }

                        val openingObj = g.optJSONObject("opening")
                        val id = g.optString("id", "${games.size}")
                        val createdAt = g.optLong("createdAt", 0L)

                        games.add(
                            RemoteGameSummary(
                                id = "lichess-$id",
                                source = GameSource.LICHESS,
                                white = white,
                                black = black,
                                whiteElo = if (wObj?.has("rating") == true) wObj.optInt("rating").toString() else null,
                                blackElo = if (bObj?.has("rating") == true) bObj.optInt("rating").toString() else null,
                                result = result,
                                timeControl = "${speed.replaceFirstChar { it.uppercaseChar() }} $tc",
                                opening = openingObj?.optString("name")?.takeIf { it.isNotBlank() } ?: "Standard Chess",
                                eco = openingObj?.optString("eco")?.takeIf { it.isNotBlank() },
                                date = if (createdAt > 0L) formatUnixDate(createdAt) else "Unknown",
                                url = "https://lichess.org/$id",
                                pgn = pgn,
                                moveCount = countMovesFromPgn(pgn)
                            )
                        )
                    } catch (_: Exception) {
                        // skip malformed NDJSON line
                    }
                }
                games
            }
        }

    suspend fun fetchChessComGames(username: String, max: Int = 20): List<RemoteGameSummary> =
        withContext(Dispatchers.IO) {
            val cleanUser = username.trim().lowercase(Locale.US)
            if (cleanUser.isEmpty()) throw IllegalArgumentException("Enter a Chess.com username.")

            val encoded = URLEncoder.encode(cleanUser, "UTF-8")
            val archivesReq = Request.Builder()
                .url("https://api.chess.com/pub/player/$encoded/games/archives")
                .header("User-Agent", "KnightLab-Android/1.0")
                .build()

            val archiveUrls = client.newCall(archivesReq).execute().use { res ->
                if (res.code == 404) {
                    throw Exception("Chess.com user \"${username.trim()}\" was not found.")
                }
                if (!res.isSuccessful) {
                    throw Exception("Chess.com request failed (${res.code}).")
                }
                val json = JSONObject(res.body?.string().orEmpty())
                val arr = json.optJSONArray("archives") ?: return@withContext emptyList()
                List(arr.length()) { arr.getString(it) }
            }

            if (archiveUrls.isEmpty()) return@withContext emptyList()

            val collected = mutableListOf<RemoteGameSummary>()
            val startIdx = (archiveUrls.size - 3).coerceAtLeast(0)
            for (i in archiveUrls.size - 1 downTo startIdx) {
                if (collected.size >= max) break
                val monthReq = Request.Builder()
                    .url(archiveUrls[i])
                    .header("User-Agent", "KnightLab-Android/1.0")
                    .build()
                try {
                    client.newCall(monthReq).execute().use { monthRes ->
                        if (!monthRes.isSuccessful) return@use
                        val monthJson = JSONObject(monthRes.body?.string().orEmpty())
                        val gamesArr = monthJson.optJSONArray("games") ?: return@use
                        for (gIdx in gamesArr.length() - 1 downTo 0) {
                            if (collected.size >= max) break
                            val g = gamesArr.getJSONObject(gIdx)
                            val rules = g.optString("rules", "chess")
                            if (rules != "chess") continue
                            val pgn = g.optString("pgn", "")
                            if (pgn.isEmpty()) continue

                            val wObj = g.optJSONObject("white")
                            val bObj = g.optJSONObject("black")
                            val result = when {
                                wObj?.optString("result") == "win" -> "1-0"
                                bObj?.optString("result") == "win" -> "0-1"
                                else -> "1/2-1/2"
                            }
                            val ecoHeader = Regex("""\[ECO\s+"([^"]+)"\]""").find(pgn)?.groupValues?.getOrNull(1)
                            val tcClass = g.optString("time_class", "Standard")
                                .replaceFirstChar { it.uppercaseChar() }
                            val gameUrl = g.optString("url", "")
                            val endTime = g.optLong("end_time", 0L)

                            collected.add(
                                RemoteGameSummary(
                                    id = "chesscom-${gameUrl.substringAfterLast('/').ifBlank { collected.size.toString() }}",
                                    source = GameSource.CHESSCOM,
                                    white = wObj?.optString("username")?.ifBlank { "White" } ?: "White",
                                    black = bObj?.optString("username")?.ifBlank { "Black" } ?: "Black",
                                    whiteElo = if (wObj?.has("rating") == true) wObj.optInt("rating").toString() else null,
                                    blackElo = if (bObj?.has("rating") == true) bObj.optInt("rating").toString() else null,
                                    result = result,
                                    timeControl = tcClass,
                                    opening = parseOpeningFromEcoUrl(g.optString("eco", null)),
                                    eco = ecoHeader,
                                    date = if (endTime > 0L) formatUnixDate(endTime * 1000L) else "Unknown",
                                    url = gameUrl,
                                    pgn = pgn,
                                    moveCount = countMovesFromPgn(pgn)
                                )
                            )
                        }
                    }
                } catch (_: Exception) {
                    // continue to previous month
                }
            }
            collected
        }
}
