package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ClassBest
import com.example.ui.theme.ClassBestBg
import com.example.ui.theme.ClassBlunder
import com.example.ui.theme.ClassBlunderBg
import com.example.ui.theme.ClassBook
import com.example.ui.theme.ClassBookBg
import com.example.ui.theme.ClassBrilliant
import com.example.ui.theme.ClassBrilliantBg
import com.example.ui.theme.ClassExcellent
import com.example.ui.theme.ClassExcellentBg
import com.example.ui.theme.ClassGood
import com.example.ui.theme.ClassGoodBg
import com.example.ui.theme.ClassGreat
import com.example.ui.theme.ClassGreatBg
import com.example.ui.theme.ClassInaccuracy
import com.example.ui.theme.ClassInaccuracyBg
import com.example.ui.theme.ClassMiss
import com.example.ui.theme.ClassMissBg
import com.example.ui.theme.ClassMistake
import com.example.ui.theme.ClassMistakeBg
import com.example.ui.theme.ObsidianBackground
import com.squareup.moshi.JsonClass

enum class AppTab(val label: String) {
    ANALYZE("Analyze"),
    STUDY("Study"),
    IMPORT("Import"),
    LIBRARY("Library"),
    ENGINE("Engine")
}

enum class BoardThemeId(
    val id: String,
    val label: String,
    val shortLabel: String,
    val light: Color,
    val dark: Color,
    val lastLight: Color,
    val lastDark: Color
) {
    WALNUT(
        id = "walnut",
        label = "Tournament Walnut",
        shortLabel = "Walnut",
        light = Color(0xFFE6D6BC),
        dark = Color(0xFF9B724E),
        lastLight = Color(0xFFDFD27B),
        lastDark = Color(0xFFB9A243)
    ),
    EMERALD(
        id = "emerald",
        label = "Emerald Felt",
        shortLabel = "Emerald",
        light = Color(0xFFE5E8DC),
        dark = Color(0xFF587E62),
        lastLight = Color(0xFFD5DE80),
        lastDark = Color(0xFF8EA652)
    ),
    SLATE(
        id = "slate",
        label = "Slate Dusk",
        shortLabel = "Slate",
        light = Color(0xFFCBD5E1),
        dark = Color(0xFF5B6B7F),
        lastLight = Color(0xFFA8C5B8),
        lastDark = Color(0xFF528070)
    );

    companion object {
        fun fromId(id: String?): BoardThemeId =
            entries.find { it.id == id } ?: WALNUT
    }
}

enum class MoveClassification(
    val label: String,
    val symbol: String,
    val color: Color,
    val bgColor: Color,
    val textOnBadge: Color,
    val isKeyMoment: Boolean
) {
    BRILLIANT("Brilliant", "!!", ClassBrilliant, ClassBrilliantBg, Color.White, true),
    GREAT("Great", "!", ClassGreat, ClassGreatBg, Color.White, true),
    BEST("Best", "★", ClassBest, ClassBestBg, Color.White, false),
    EXCELLENT("Excellent", "✓", ClassExcellent, ClassExcellentBg, Color.White, false),
    GOOD("Good", "○", ClassGood, ClassGoodBg, Color.White, false),
    BOOK("Book", "B", ClassBook, ClassBookBg, Color.White, false),
    INACCURACY("Inaccuracy", "?!", ClassInaccuracy, ClassInaccuracyBg, ObsidianBackground, false),
    MISTAKE("Mistake", "?", ClassMistake, ClassMistakeBg, Color.White, true),
    MISS("Miss", "✕", ClassMiss, ClassMissBg, Color.White, true),
    BLUNDER("Blunder", "??", ClassBlunder, ClassBlunderBg, Color.White, true)
}

enum class PowerMode(val id: String, val label: String) {
    ECO("eco", "Eco (Low-End)"),
    BALANCED("balanced", "Balanced"),
    DEEP("deep", "Deep");

    companion object {
        fun fromId(id: String?): PowerMode = entries.find { it.id == id } ?: BALANCED
    }
}

enum class EngineModelTier(
    val id: String,
    val displayName: String,
    val shortName: String,
    val approxSizeLabel: String,
    val isStockfishWasm: Boolean
) {
    NATIVE(
        id = "native",
        displayName = "KnightLab Native PeSTO",
        shortName = "Native",
        approxSizeLabel = "0 MB (Built-in)",
        isStockfishWasm = false
    ),
    LITE(
        id = "lite",
        displayName = "Stockfish 19 Lite (NNUE)",
        shortName = "SF 19 Lite",
        approxSizeLabel = "~2 MB WASM",
        isStockfishWasm = true
    ),
    FULL(
        id = "full",
        displayName = "Stockfish 19 Full (Chess.com NNUE)",
        shortName = "SF 19 Full",
        approxSizeLabel = "~95 MB Full NNUE",
        isStockfishWasm = true
    );

    companion object {
        fun fromId(id: String?): EngineModelTier = entries.find { it.id == id } ?: LITE
    }
}

enum class UpdateCadence(val id: String, val label: String) {
    DAILY("daily", "Daily"),
    WEEKLY("weekly", "Weekly"),
    MANUAL("manual", "Manual");

    companion object {
        fun fromId(id: String?): UpdateCadence = entries.find { it.id == id } ?: DAILY
    }
}

enum class GameSource(val id: String, val label: String) {
    LICHESS("lichess", "Lichess"),
    CHESSCOM("chesscom", "Chess.com"),
    PASTE("paste", "Pasted PGN"),
    FILE("file", "PGN File"),
    ANALYSIS("analysis", "Analysis");

    companion object {
        fun fromId(id: String?): GameSource = entries.find { it.id == id } ?: ANALYSIS
    }
}

data class EngineLine(
    val multipv: Int,
    val depth: Int,
    val seldepth: Int,
    val scoreCp: Int?,
    val scoreMate: Int?,
    val pvUci: List<String>,
    val pvSan: List<String>,
    val nodes: Long,
    val nps: Long,
    val timeMs: Long,
    val isCloudStockfish: Boolean = false
)

data class EngineSnapshot(
    val fen: String,
    val depth: Int,
    val nodes: Long,
    val nps: Long,
    val bestMoveUci: String?,
    val lines: List<EngineLine>,
    val isSearching: Boolean,
    val fromCache: Boolean = false,
    val isCloudStockfish: Boolean = false,
    val engineName: String? = null
)

@JsonClass(generateAdapter = true)
data class PlyEvaluation(
    val ply: Int,
    val san: String,
    val uci: String,
    val evalCp: Int?,
    val evalMate: Int?,
    val bestMoveBeforeUci: String? = null,
    val bestMoveBeforeSan: String? = null,
    val bestMoveUci: String? = null,
    val classification: MoveClassification? = null,
    val cpLoss: Int? = null,
    val winLoss: Double? = null,
    val comment: String? = null,
    val openingName: String? = null
)

data class EngineSettings(
    val engineTier: EngineModelTier = EngineModelTier.LITE,
    val powerMode: PowerMode = PowerMode.BALANCED,
    val multiPV: Int = 2,
    val targetDepth: Int = 15,
    val hashMb: Int = 32,
    val autoAnalyze: Boolean = true,
    val showArrows: Boolean = true,
    val boardTheme: BoardThemeId = BoardThemeId.WALNUT,
    val soundEnabled: Boolean = true,
    val cloudStockfishBoost: Boolean = true,
    val autoUpdateStockfish: Boolean = true,
    val updateCadence: UpdateCadence = UpdateCadence.DAILY
)

data class InstalledStockfishBundle(
    val tier: EngineModelTier,
    val tagName: String,
    val jsFileName: String,
    val totalBytes: Long,
    val installedAt: Long
)

data class EngineDownloadProgress(
    val tier: EngineModelTier,
    val tagName: String,
    val fileName: String,
    val bytesDownloaded: Long,
    val totalBytes: Long
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class ActiveGameHeaders(
    val white: String = "White",
    val black: String = "Black",
    val whiteElo: String? = null,
    val blackElo: String? = null,
    val event: String = "Analysis Board",
    val date: String = "2026.12.13",
    val result: String = "*",
    val opening: String? = null
)

data class HistoryPly(
    val san: String,
    val uci: String,
    val from: String,
    val to: String,
    val fen: String,
    val captured: Char? = null,
    val isCastle: Boolean = false,
    val isCheck: Boolean = false,
    val isCheckmate: Boolean = false
)

data class SavedPgnGame(
    val id: String,
    val title: String,
    val white: String,
    val black: String,
    val whiteElo: String? = null,
    val blackElo: String? = null,
    val result: String,
    val event: String,
    val site: String,
    val date: String,
    val eco: String? = null,
    val opening: String? = null,
    val source: GameSource,
    val pgn: String,
    val moveCount: Int,
    val notes: String = "",
    val starred: Boolean = false,
    val savedAt: Long,
    val updatedAt: Long,
    val evalHistory: List<PlyEvaluation>? = null
)

data class RemoteGameSummary(
    val id: String,
    val source: GameSource,
    val white: String,
    val black: String,
    val whiteElo: String? = null,
    val blackElo: String? = null,
    val result: String,
    val timeControl: String,
    val opening: String,
    val eco: String? = null,
    val date: String,
    val url: String,
    val pgn: String,
    val moveCount: Int
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseAsset(
    val name: String,
    val size: Long,
    val downloadUrl: String
)

@JsonClass(generateAdapter = true)
data class StockfishReleaseInfo(
    val repo: String,
    val tagName: String,
    val name: String,
    val publishedAt: String,
    val htmlUrl: String,
    val body: String,
    val assets: List<GitHubReleaseAsset>
)

@JsonClass(generateAdapter = true)
data class EngineUpdateState(
    val activeEngineName: String = "KnightLab Native Engine (Offline)",
    val activeLabel: String = "Built-in Native MultiPV + Cloud Stockfish NNUE",
    val lastCheckedAt: Long? = null,
    val upstreamReleases: List<StockfishReleaseInfo> = emptyList(),
    val wasmReleases: List<StockfishReleaseInfo> = emptyList()
)

data class GameReviewReport(
    val whiteAccuracy: Double,
    val blackAccuracy: Double,
    val whiteEstElo: Int,
    val blackEstElo: Int,
    val whiteCounts: Map<MoveClassification, Int>,
    val blackCounts: Map<MoveClassification, Int>,
    val keyMomentPlies: List<Int>
)
