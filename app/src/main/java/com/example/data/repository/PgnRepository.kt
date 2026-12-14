package com.example.data.repository

import android.content.Context
import com.example.chess.PgnCodec
import com.example.data.local.PgnGameDao
import com.example.data.local.SavedPgnEntity
import com.example.model.BoardThemeId
import com.example.model.EngineModelTier
import com.example.model.EngineSettings
import com.example.model.EngineUpdateState
import com.example.model.GameSource
import com.example.model.PlyEvaluation
import com.example.model.PowerMode
import com.example.model.SavedPgnGame
import com.example.model.StudyProgress
import com.example.model.UpdateCadence
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class PgnRepository(
    context: Context,
    private val dao: PgnGameDao
) {
    private val prefs = context.getSharedPreferences("knightlab_prefs_v1", Context.MODE_PRIVATE)
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val evalListType = Types.newParameterizedType(List::class.java, PlyEvaluation::class.java)
    private val evalListAdapter = moshi.adapter<List<PlyEvaluation>>(evalListType)
    private val updateStateAdapter = moshi.adapter(EngineUpdateState::class.java)

    val savedGames: Flow<List<SavedPgnGame>> = dao.observeAllGames().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun seedSamplesIfFirstRun() {
        if (prefs.getBoolean("seeded_samples_v1", false)) return
        if (dao.count() == 0) {
            val now = System.currentTimeMillis()
            val samples = listOf(
                SavedPgnGame(
                    id = "sample-kasparov-immortal-1999",
                    title = "Kasparov vs Topalov — Wijk aan Zee",
                    white = "Garry Kasparov",
                    black = "Veselin Topalov",
                    whiteElo = "2812",
                    blackElo = "2700",
                    result = "1-0",
                    event = "Hoogovens Group A",
                    site = "Wijk aan Zee NED",
                    date = "1999.01.20",
                    eco = "B07",
                    opening = "Pirc Defense: Classical Variation",
                    source = GameSource.FILE,
                    moveCount = 87,
                    notes = "Known as Kasparov’s Immortal. Watch 24. Rxd4!! launching a king hunt across the entire board.",
                    starred = true,
                    savedAt = now,
                    updatedAt = now,
                    pgn = """
                        [Event "Hoogovens Group A"]
                        [Site "Wijk aan Zee NED"]
                        [Date "1999.01.20"]
                        [Round "4"]
                        [White "Garry Kasparov"]
                        [Black "Veselin Topalov"]
                        [Result "1-0"]
                        [WhiteElo "2812"]
                        [BlackElo "2700"]
                        [ECO "B07"]

                        1. e4 d6 2. d4 Nf6 3. Nc3 g6 4. Be3 Bg7 5. Qd2 c6 6. f3 b5 7. Nge2 Nbd7 8. Bh6 Bxh6 9. Qxh6 Bb7 10. a3 e5 11. O-O-O Qe7 12. Kb1 a6 13. Nc1 O-O-O 14. Nb3 exd4 15. Rxd4 c5 16. Rd1 Nb6 17. g3 Kb8 18. Na5 Ba8 19. Bh3 d5 20. Qf4+ Ka7 21. Rhe1 d4 22. Nd5 Nbxd5 23. exd5 Qd6 24. Rxd4 cxd4 25. Re7+ Kb6 26. Qxd4+ Kxa5 27. b4+ Ka4 28. Qc3 Qxd5 29. Ra7 Bb7 30. Rxb7 Qc4 31. Qxf6 Kxa3 32. Qxa6+ Kxb4 33. c3+ Kxc3 34. Qa1+ Kd2 35. Qb2+ Kd1 36. Bf1 Rd2 37. Rd7 Rxd7 38. Bxc4 bxc4 39. Qxh8 Rd3 40. Qa8 c3 41. Qa4+ Ke1 42. f4 f5 43. Kc1 Rd2 44. Qa7 1-0
                    """.trimIndent()
                ),
                SavedPgnGame(
                    id = "sample-opera-game-1858",
                    title = "Paul Morphy — The Opera Game",
                    white = "Paul Morphy",
                    black = "Duke Karl / Count Isouard",
                    whiteElo = null,
                    blackElo = null,
                    result = "1-0",
                    event = "Paris Opera House",
                    site = "Paris FRA",
                    date = "1858.11.02",
                    eco = "C41",
                    opening = "Philidor Defense",
                    source = GameSource.FILE,
                    moveCount = 33,
                    notes = "Classic model of rapid piece development, open files, and queen sacrifice finish (16. Qb8+ Nxb8 17. Rd8#).",
                    starred = false,
                    savedAt = now - 1000L,
                    updatedAt = now - 1000L,
                    pgn = """
                        [Event "Paris Opera House"]
                        [Site "Paris FRA"]
                        [Date "1858.11.02"]
                        [White "Paul Morphy"]
                        [Black "Duke Karl / Count Isouard"]
                        [Result "1-0"]
                        [ECO "C41"]

                        1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 5. Qxf3 dxe5 6. Bc4 Nf6 7. Qb3 Qe7 8. Nc3 c6 9. Bg5 b5 10. Nxb5 cxb5 11. Bxb5+ Nbd7 12. O-O-O Rd8 13. Rxd7 Rxd7 14. Rd1 Qe6 15. Bxd7+ Nxd7 16. Qb8+ Nxb8 17. Rd8# 1-0
                    """.trimIndent()
                )
            )
            samples.forEach { saveGame(it) }
        }
        prefs.edit().putBoolean("seeded_samples_v1", true).apply()
    }

    suspend fun saveGame(game: SavedPgnGame) {
        dao.upsert(game.toEntity())
    }

    suspend fun deleteGame(id: String) {
        dao.deleteById(id)
    }

    fun extractGameMetadataFromPgn(
        rawPgn: String,
        source: GameSource = GameSource.PASTE,
        evalHistory: List<PlyEvaluation>? = null
    ): SavedPgnGame {
        val today = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())
        val parsed = PgnCodec.parsePgnOrFen(rawPgn, defaultDate = today)
        val normalizedPgn = if (parsed.isFenOnly) {
            "[Event \"${parsed.headers.event}\"]\n[Site \"${parsed.site}\"]\n[Date \"${parsed.headers.date}\"]\n[White \"${parsed.headers.white}\"]\n[Black \"${parsed.headers.black}\"]\n[SetUp \"1\"]\n[FEN \"${parsed.initialFen}\"]\n[Result \"*\"]\n\n*"
        } else {
            rawPgn.trim()
        }
        val now = System.currentTimeMillis()
        return SavedPgnGame(
            id = "pgn-$now-${UUID.randomUUID().toString().take(6)}",
            title = "${parsed.headers.white} vs ${parsed.headers.black}",
            white = parsed.headers.white,
            black = parsed.headers.black,
            whiteElo = parsed.headers.whiteElo,
            blackElo = parsed.headers.blackElo,
            result = parsed.headers.result,
            event = parsed.headers.event,
            site = parsed.site,
            date = parsed.headers.date,
            eco = parsed.eco,
            opening = parsed.headers.opening,
            source = source,
            pgn = normalizedPgn,
            moveCount = parsed.plies.size,
            notes = "",
            starred = false,
            savedAt = now,
            updatedAt = now,
            evalHistory = evalHistory
        )
    }

    fun loadSettings(): EngineSettings = EngineSettings(
        engineTier = EngineModelTier.fromId(prefs.getString("engineTier", "lite")),
        powerMode = PowerMode.fromId(prefs.getString("powerMode", "balanced")),
        multiPV = prefs.getInt("multiPV", 2).coerceIn(1, 3),
        targetDepth = prefs.getInt("targetDepth", 15).coerceIn(10, 22),
        hashMb = prefs.getInt("hashMb", 32),
        autoAnalyze = prefs.getBoolean("autoAnalyze", true),
        showArrows = prefs.getBoolean("showArrows", true),
        boardTheme = BoardThemeId.fromId(prefs.getString("boardTheme", "walnut")),
        soundEnabled = prefs.getBoolean("soundEnabled", true),
        cloudStockfishBoost = prefs.getBoolean("cloudStockfishBoost", true),
        autoUpdateStockfish = prefs.getBoolean("autoUpdateStockfish", true),
        updateCadence = UpdateCadence.fromId(prefs.getString("updateCadence", "daily"))
    )

    fun persistSettings(s: EngineSettings) {
        prefs.edit()
            .putString("engineTier", s.engineTier.id)
            .putString("powerMode", s.powerMode.id)
            .putInt("multiPV", s.multiPV)
            .putInt("targetDepth", s.targetDepth)
            .putInt("hashMb", s.hashMb)
            .putBoolean("autoAnalyze", s.autoAnalyze)
            .putBoolean("showArrows", s.showArrows)
            .putString("boardTheme", s.boardTheme.id)
            .putBoolean("soundEnabled", s.soundEnabled)
            .putBoolean("cloudStockfishBoost", s.cloudStockfishBoost)
            .putBoolean("autoUpdateStockfish", s.autoUpdateStockfish)
            .putString("updateCadence", s.updateCadence.id)
            .apply()
    }

    fun loadEngineUpdateState(): EngineUpdateState {
        val raw = prefs.getString("engine_update_state_v1", null) ?: return EngineUpdateState()
        return try {
            updateStateAdapter.fromJson(raw) ?: EngineUpdateState()
        } catch (_: Exception) {
            EngineUpdateState()
        }
    }

    fun persistEngineUpdateState(state: EngineUpdateState) {
        try {
            prefs.edit().putString("engine_update_state_v1", updateStateAdapter.toJson(state)).apply()
        } catch (_: Exception) {
            // ignore
        }
    }

    fun loadStudyProgress(): StudyProgress = StudyProgress(
        studiedOpenings = prefs.getStringSet("study_studied_openings", emptySet())?.toSet() ?: emptySet(),
        drilledOpenings = prefs.getStringSet("study_drilled_openings", emptySet())?.toSet() ?: emptySet(),
        completedStrategies = prefs.getStringSet("study_completed_strategies", emptySet())?.toSet() ?: emptySet(),
        solvedPuzzles = prefs.getStringSet("study_solved_puzzles", emptySet())?.toSet() ?: emptySet(),
        currentTacticStreak = prefs.getInt("study_tactic_streak", 0),
        bestTacticStreak = prefs.getInt("study_best_tactic_streak", 0),
        completedEndgames = prefs.getStringSet("study_completed_endgames", emptySet())?.toSet() ?: emptySet()
    )

    fun persistStudyProgress(progress: StudyProgress) {
        prefs.edit()
            .putStringSet("study_studied_openings", progress.studiedOpenings)
            .putStringSet("study_drilled_openings", progress.drilledOpenings)
            .putStringSet("study_completed_strategies", progress.completedStrategies)
            .putStringSet("study_solved_puzzles", progress.solvedPuzzles)
            .putInt("study_tactic_streak", progress.currentTacticStreak)
            .putInt("study_best_tactic_streak", progress.bestTacticStreak)
            .putStringSet("study_completed_endgames", progress.completedEndgames)
            .apply()
    }

    private fun SavedPgnGame.toEntity(): SavedPgnEntity = SavedPgnEntity(
        id = id,
        title = title,
        white = white,
        black = black,
        whiteElo = whiteElo,
        blackElo = blackElo,
        result = result,
        event = event,
        site = site,
        date = date,
        eco = eco,
        opening = opening,
        source = source.id,
        pgn = pgn,
        moveCount = moveCount,
        notes = notes,
        starred = starred,
        savedAt = savedAt,
        updatedAt = updatedAt,
        evalHistoryJson = evalHistory?.let { evalListAdapter.toJson(it) }
    )

    private fun SavedPgnEntity.toDomain(): SavedPgnGame = SavedPgnGame(
        id = id,
        title = title,
        white = white,
        black = black,
        whiteElo = whiteElo,
        blackElo = blackElo,
        result = result,
        event = event,
        site = site,
        date = date,
        eco = eco,
        opening = opening,
        source = GameSource.fromId(source),
        pgn = pgn,
        moveCount = moveCount,
        notes = notes,
        starred = starred,
        savedAt = savedAt,
        updatedAt = updatedAt,
        evalHistory = evalHistoryJson?.let {
            try {
                evalListAdapter.fromJson(it)
            } catch (_: Exception) {
                null
            }
        }
    )
}
