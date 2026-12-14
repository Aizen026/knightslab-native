package com.example.model

enum class StudyCategory(val label: String) {
    OPENINGS("Openings"),
    STRATEGY("Strategy"),
    TACTICS("Tactics"),
    ENDGAMES("Endgames")
}

enum class OpeningSide(val label: String) {
    WHITE("White"),
    BLACK("Black")
}

enum class EndgameGoal(val label: String) {
    WIN("Win the Position"),
    DRAW("Hold the Draw")
}

data class OpeningLine(
    val id: String,
    val eco: String,
    val name: String,
    val variation: String,
    val side: OpeningSide,
    val difficulty: String,
    val uciMoves: List<String>,
    val summary: String,
    val keyPlans: List<String>,
    val commonTraps: List<String>,
    val moveNotes: Map<Int, String> = emptyMap()
)

data class StrategyLesson(
    val id: String,
    val topic: String,
    val title: String,
    val subtitle: String,
    val fen: String,
    val orientationWhite: Boolean,
    val demonstrationUci: List<String>,
    val stepNotes: List<String>,
    val takeaways: List<String>
)

data class TacticPuzzle(
    val id: String,
    val motif: String,
    val title: String,
    val rating: Int,
    val fen: String,
    val solutionUci: List<String>,
    val hint: String,
    val explanation: String
)

data class EndgameDrill(
    val id: String,
    val category: String,
    val title: String,
    val goal: EndgameGoal,
    val difficulty: String,
    val fen: String,
    val playerIsWhite: Boolean,
    val keyIdea: String,
    val checklist: List<String>
)

data class LichessExplorerMove(
    val uci: String,
    val san: String,
    val whiteWins: Long,
    val draws: Long,
    val blackWins: Long,
    val averageRating: Int?
) {
    val totalGames: Long get() = whiteWins + draws + blackWins
    val whitePct: Float get() = if (totalGames > 0) whiteWins.toFloat() / totalGames else 0f
    val drawPct: Float get() = if (totalGames > 0) draws.toFloat() / totalGames else 0f
    val blackPct: Float get() = if (totalGames > 0) blackWins.toFloat() / totalGames else 0f
}

data class LichessExplorerResult(
    val fen: String,
    val databaseLabel: String,
    val openingName: String?,
    val openingEco: String?,
    val totalGames: Long,
    val moves: List<LichessExplorerMove>
)

data class StudyProgress(
    val studiedOpenings: Set<String> = emptySet(),
    val drilledOpenings: Set<String> = emptySet(),
    val completedStrategies: Set<String> = emptySet(),
    val solvedPuzzles: Set<String> = emptySet(),
    val currentTacticStreak: Int = 0,
    val bestTacticStreak: Int = 0,
    val completedEndgames: Set<String> = emptySet()
)

enum class SparringStrength(val label: String, val elo: Int, val depthCap: Int) {
    BEGINNER("800 · Beginner", 800, 1),
    CLUB("1200 · Club", 1200, 2),
    INTERMEDIATE("1600 · Interm.", 1600, 4),
    EXPERT("2000 · Expert", 2000, 8),
    MASTER("2500 · Master", 2500, 12),
    MAX("Max Stockfish", 3200, 15)
}
