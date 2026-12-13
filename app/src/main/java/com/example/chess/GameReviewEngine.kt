package com.example.chess

import com.example.model.EngineLine
import com.example.model.GameReviewReport
import com.example.model.MoveClassification
import com.example.model.PlyEvaluation
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

fun formatEvalScore(scoreCp: Int?, scoreMate: Int?): String {
    if (scoreMate != null) {
        return if (scoreMate > 0) "M$scoreMate" else "-M${abs(scoreMate)}"
    }
    if (scoreCp == null) return "0.0"
    val pawns = scoreCp / 100.0
    if (abs(pawns) < 0.05) return "0.0"
    return String.format(java.util.Locale.US, "%s%.1f", if (pawns > 0) "+" else "", pawns)
}

fun evalToWhitePercent(scoreCp: Int?, scoreMate: Int?): Float {
    if (scoreMate != null) {
        return if (scoreMate > 0) 100f else 0f
    }
    if (scoreCp == null) return 50f
    val clamped = scoreCp.coerceIn(-1200, 1200)
    val winProb = 50.0 + 50.0 * (2.0 / (1.0 + exp(-0.00368208 * clamped)) - 1.0)
    return winProb.toFloat().coerceIn(4f, 96f)
}

fun evalToMoverWinPct(cp: Int?, mate: Int?, moverIsWhite: Boolean): Double {
    if (mate != null) {
        val whiteWins = mate > 0
        return if (whiteWins == moverIsWhite) 100.0 else 0.0
    }
    val signedCp = (cp ?: 0) * if (moverIsWhite) 1 else -1
    val clamped = signedCp.coerceIn(-1500, 1500)
    return 50.0 + 50.0 * (2.0 / (1.0 + exp(-0.00368208 * clamped)) - 1.0)
}

object GameReviewEngine {

    private data class OpeningEntry(val moves: List<String>, val name: String)

    private val OPENING_BOOK = listOf(
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "a7a6", "b5a4", "g8f6", "e1g1", "f8e7"), "Ruy Lopez: Closed"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "g8f6"), "Ruy Lopez: Berlin Defense"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "f8c5", "c2c3", "g8f6"), "Italian Game: Giuoco Piano"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "g8f6", "d2d3", "f8c5"), "Italian Game: Two Knights"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "b8c6", "d2d4", "e5d4", "f3d4"), "Scotch Game"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "g8f6", "f3e5", "d7d6", "e5f3", "f6e4"), "Petrov's Defense"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "d7d6", "d2d4", "c8g4"), "Philidor Defense"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "d7d6", "d2d4", "e5d4", "f3d4", "g8f6"), "Philidor Defense"),
        OpeningEntry(listOf("e2e4", "e7e5", "b1c3", "g8f6", "f2f4"), "Vienna Gambit"),
        OpeningEntry(listOf("e2e4", "e7e5", "f2f4", "e5f4"), "King's Gambit"),
        OpeningEntry(listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4", "g8f6", "b1c3", "a7a6"), "Sicilian Defense: Najdorf"),
        OpeningEntry(listOf("e2e4", "c7c5", "g1f3", "b8c6", "d2d4", "c5d4", "f3d4", "g8f6", "b1c3", "e7e5"), "Sicilian Defense: Sveshnikov"),
        OpeningEntry(listOf("e2e4", "c7c5", "g1f3", "e7e6", "d2d4", "c5d4", "f3d4", "a7a6"), "Sicilian Defense: Kan"),
        OpeningEntry(listOf("e2e4", "c7c5", "c2c3", "g8f6", "e4e5", "f6d5"), "Sicilian Defense: Alapin"),
        OpeningEntry(listOf("e2e4", "e7e6", "d2d4", "d7d5", "b1c3", "g8f6"), "French Defense: Classical"),
        OpeningEntry(listOf("e2e4", "e7e6", "d2d4", "d7d5", "e4e5", "c7c5"), "French Defense: Advance"),
        OpeningEntry(listOf("e2e4", "c7c6", "d2d4", "d7d5", "b1c3", "d5e4", "c3e4", "c8f5"), "Caro-Kann Defense: Classical"),
        OpeningEntry(listOf("e2e4", "c7c6", "d2d4", "d7d5", "e4e5", "c8f5"), "Caro-Kann Defense: Advance"),
        OpeningEntry(listOf("e2e4", "d7d6", "d2d4", "g8f6", "b1c3", "g7g6", "c1e3", "f8g7", "d1d2", "c7c6"), "Pirc Defense: Classical"),
        OpeningEntry(listOf("e2e4", "d7d5", "e4d5", "d8d5", "b1c3", "d5a5"), "Scandinavian Defense"),
        OpeningEntry(listOf("d2d4", "d7d5", "c2c4", "e7e6", "b1c3", "g8f6", "c1g5", "f8e7"), "Queen's Gambit Declined"),
        OpeningEntry(listOf("d2d4", "d7d5", "c2c4", "c7c6", "g1f3", "g8f6", "b1c3", "d5c4"), "Slav Defense"),
        OpeningEntry(listOf("d2d4", "d7d5", "c2c4", "d5c4", "g1f3", "g8f6"), "Queen's Gambit Accepted"),
        OpeningEntry(listOf("d2d4", "d7d5", "c1f4", "g8f6", "e2e3", "c7c5", "c2c3"), "London System"),
        OpeningEntry(listOf("d2d4", "g8f6", "c2c4", "g7g6", "b1c3", "f8g7", "e2e4", "d7d6", "g1f3", "e8g8"), "King's Indian Defense"),
        OpeningEntry(listOf("d2d4", "g8f6", "c2c4", "e7e6", "b1c3", "f8b4", "e2e3", "e8g8"), "Nimzo-Indian Defense"),
        OpeningEntry(listOf("d2d4", "g8f6", "c2c4", "g7g6", "b1c3", "d7d5", "c4d5", "f6d5"), "Grünfeld Defense"),
        OpeningEntry(listOf("c2c4", "e7e5", "b1c3", "g8f6", "g1f3", "b8c6"), "English Opening: Four Knights"),
        OpeningEntry(listOf("g1f3", "d7d5", "g2g3", "g8f6", "f1g2"), "Réti Opening")
    )

    fun matchOpeningBook(uciHistoryPrefix: List<String>): String? {
        if (uciHistoryPrefix.isEmpty() || uciHistoryPrefix.size > 10) return null
        for (entry in OPENING_BOOK) {
            if (uciHistoryPrefix.size > entry.moves.size) continue
            var matches = true
            for (i in uciHistoryPrefix.indices) {
                if (entry.moves[i] != uciHistoryPrefix[i]) {
                    matches = false
                    break
                }
            }
            if (matches) return entry.name
        }
        return null
    }

    private fun totalMaterialForColor(pos: ChessPosition, color: PieceColor): Int {
        var sum = 0
        for (p in pos.board) {
            if (p != null && p.color == color) sum += p.type.matValue
        }
        return sum
    }

    private fun isPieceSacrifice(fenBefore: String, moveUci: String, moverIsWhite: Boolean): Boolean {
        return try {
            val before = ChessPosition.fromFen(fenBefore)
            val fromIdx = algebraicToSquareIndex(moveUci.substring(0, 2))
            val movingPiece = if (fromIdx in 0..63) before.board[fromIdx] else null
            if (movingPiece == null || movingPiece.type == PieceType.PAWN || movingPiece.type == PieceType.KING) {
                return false
            }

            val moverColor = if (moverIsWhite) PieceColor.WHITE else PieceColor.BLACK
            val oppColor = moverColor.opposite()
            val matDiffBefore = totalMaterialForColor(before, moverColor) - totalMaterialForColor(before, oppColor)

            val move = before.findMoveByUci(moveUci) ?: return false
            val after = before.applyMove(move)

            val capturedVal = move.captured?.matValue ?: 0
            val movedVal = movingPiece.type.matValue

            val oppCaptures = after.generateLegalMoves(capturesOnly = true)
                .filter { it.to == move.to }
                .sortedBy { it.piece.matValue }

            if (oppCaptures.isNotEmpty()) {
                val cheapest = oppCaptures.first()
                val sim = after.applyMove(cheapest)
                val moverRecaptures = sim.generateLegalMoves(capturesOnly = true).filter { it.to == move.to }
                if (moverRecaptures.isEmpty()) {
                    if (movedVal - capturedVal >= 2) return true
                } else {
                    val netAfterOpp = totalMaterialForColor(sim, moverColor) - totalMaterialForColor(sim, oppColor)
                    val expectedAfterTrade = netAfterOpp + cheapest.piece.matValue
                    if (matDiffBefore - expectedAfterTrade >= 2) return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun classifyPlyMove(
        ply: Int,
        san: String,
        uci: String,
        fenBefore: String,
        fenAfter: String,
        moverIsWhite: Boolean,
        uciPrefix: List<String>,
        linesBefore: List<EngineLine>,
        lineAfter: EngineLine?,
        prevClassification: MoveClassification?
    ): PlyEvaluation {
        val bestBefore = linesBefore.getOrNull(0)
        val secondBefore = linesBefore.getOrNull(1)
        val bestMoveBeforeUci = bestBefore?.pvUci?.firstOrNull()
        val bestMoveBeforeSan = bestBefore?.pvSan?.firstOrNull()

        val isCheckmateAfter = try {
            ChessPosition.fromFen(fenAfter).isCheckmate()
        } catch (_: Exception) {
            false
        }

        val evalCpAfter = if (isCheckmateAfter) null else (lineAfter?.scoreCp ?: bestBefore?.scoreCp ?: 0)
        val evalMateAfter = if (isCheckmateAfter) 0 else lineAfter?.scoreMate

        val winBefore = evalToMoverWinPct(bestBefore?.scoreCp ?: 0, bestBefore?.scoreMate, moverIsWhite)
        val winAfter = if (isCheckmateAfter) 100.0 else evalToMoverWinPct(evalCpAfter, evalMateAfter, moverIsWhite)
        val secondWin = secondBefore?.let { evalToMoverWinPct(it.scoreCp, it.scoreMate, moverIsWhite) }

        val playedBest = bestMoveBeforeUci != null && uci == bestMoveBeforeUci
        val winLoss = if (playedBest) 0.0 else max(0.0, winBefore - winAfter)

        val cpBeforeNum = when {
            bestBefore?.scoreMate != null -> if (bestBefore.scoreMate > 0) 1500 else -1500
            else -> bestBefore?.scoreCp ?: 0
        }
        val cpAfterNum = when {
            isCheckmateAfter -> if (moverIsWhite) 1500 else -1500
            evalMateAfter != null -> if (evalMateAfter > 0) 1500 else -1500
            else -> evalCpAfter ?: 0
        }
        val cpLoss = if (playedBest) 0 else max(0, if (moverIsWhite) cpBeforeNum - cpAfterNum else cpAfterNum - cpBeforeNum)

        val moveNumLabel = "${ceil(ply / 2.0).toInt()}${if (moverIsWhite) "." else "..."} $san"
        val evalAfterLabel = if (isCheckmateAfter) "#" else formatEvalScore(evalCpAfter, evalMateAfter)

        // 1. Opening Book
        val openingName = matchOpeningBook(uciPrefix)
        if (openingName != null && winLoss <= 8.0) {
            return PlyEvaluation(
                ply = ply,
                san = san,
                uci = uci,
                evalCp = evalCpAfter,
                evalMate = if (isCheckmateAfter) (if (moverIsWhite) 1 else -1) else evalMateAfter,
                bestMoveBeforeUci = bestMoveBeforeUci,
                bestMoveBeforeSan = bestMoveBeforeSan,
                bestMoveUci = lineAfter?.pvUci?.firstOrNull(),
                classification = MoveClassification.BOOK,
                cpLoss = 0,
                winLoss = 0.0,
                openingName = openingName,
                comment = "$moveNumLabel is a Book move in the $openingName."
            )
        }

        val moverHadForcedMate = bestBefore?.scoreMate != null &&
            (if (moverIsWhite) bestBefore.scoreMate > 0 else bestBefore.scoreMate < 0)
        val moverKeepsForcedMate = isCheckmateAfter ||
            (evalMateAfter != null && (if (moverIsWhite) evalMateAfter > 0 else evalMateAfter < 0))
        val oppNowHasForcedMate = !isCheckmateAfter && evalMateAfter != null &&
            (if (moverIsWhite) evalMateAfter < 0 else evalMateAfter > 0)

        val onlyMoveGap = if (secondWin != null) winBefore - secondWin else 0.0
        val sacrifice = (playedBest || winLoss <= 2.2) && isPieceSacrifice(fenBefore, uci, moverIsWhite)
        val oppJustBlundered = prevClassification in setOf(
            MoveClassification.MISTAKE,
            MoveClassification.BLUNDER,
            MoveClassification.MISS
        )

        val classification: MoveClassification
        val comment: String

        when {
            sacrifice &&
                winAfter >= 46.0 &&
                (winBefore < 92.0 || isCheckmateAfter || moverKeepsForcedMate) &&
                (onlyMoveGap >= 6.0 || isCheckmateAfter || moverKeepsForcedMate) -> {
                classification = MoveClassification.BRILLIANT
                comment = if (isCheckmateAfter || moverKeepsForcedMate) {
                    "$moveNumLabel is Brilliant! A decisive piece sacrifice forcing checkmate."
                } else {
                    "$moveNumLabel is Brilliant! A bold piece sacrifice that keeps a strong position ($evalAfterLabel)."
                }
            }

            (playedBest || winLoss <= 2.5) &&
                onlyMoveGap >= 14.0 &&
                winAfter >= 42.0 &&
                winBefore < 94.0 -> {
                classification = MoveClassification.GREAT
                comment = "$moveNumLabel is a Great move — the only move that keeps the advantage ($evalAfterLabel)."
            }

            playedBest || winLoss <= 1.6 -> {
                classification = MoveClassification.BEST
                comment = if (isCheckmateAfter) {
                    "$moveNumLabel delivers checkmate!"
                } else {
                    "$moveNumLabel is the Best move ($evalAfterLabel)."
                }
            }

            winLoss <= 4.8 -> {
                classification = MoveClassification.EXCELLENT
                comment = "$moveNumLabel is an Excellent move ($evalAfterLabel)."
            }

            winLoss <= 9.5 -> {
                classification = MoveClassification.GOOD
                comment = if (bestMoveBeforeSan != null) {
                    "$moveNumLabel is a solid Good move, though $bestMoveBeforeSan was slightly stronger."
                } else {
                    "$moveNumLabel is a Good move ($evalAfterLabel)."
                }
            }

            (moverHadForcedMate && !moverKeepsForcedMate && !oppNowHasForcedMate) ||
                (winLoss >= 14.0 && winBefore >= 68.0 && winAfter >= 40.0 && (oppJustBlundered || winLoss <= 34.0)) -> {
                classification = MoveClassification.MISS
                comment = if (moverHadForcedMate) {
                    "$moveNumLabel is a Miss — it missed a forced checkmate with ${bestMoveBeforeSan ?: "the best move"}."
                } else {
                    "$moveNumLabel is a Miss — it passed up a winning chance with ${bestMoveBeforeSan ?: "the best move"}."
                }
            }

            winLoss > 24.0 || oppNowHasForcedMate -> {
                classification = MoveClassification.BLUNDER
                comment = if (oppNowHasForcedMate) {
                    "$moveNumLabel is a Blunder — it allows a forced checkmate. Best was ${bestMoveBeforeSan ?: "a defensive move"}."
                } else {
                    "$moveNumLabel is a Blunder ($evalAfterLabel).${if (bestMoveBeforeSan != null) " Best was $bestMoveBeforeSan." else ""}"
                }
            }

            winLoss > 15.5 -> {
                classification = MoveClassification.MISTAKE
                comment = "$moveNumLabel is a Mistake ($evalAfterLabel).${if (bestMoveBeforeSan != null) " Best was $bestMoveBeforeSan." else ""}"
            }

            else -> {
                classification = MoveClassification.INACCURACY
                comment = "$moveNumLabel is an Inaccuracy ($evalAfterLabel).${if (bestMoveBeforeSan != null) " Prefer $bestMoveBeforeSan." else ""}"
            }
        }

        return PlyEvaluation(
            ply = ply,
            san = san,
            uci = uci,
            evalCp = evalCpAfter,
            evalMate = if (isCheckmateAfter) (if (moverIsWhite) 1 else -1) else evalMateAfter,
            bestMoveBeforeUci = bestMoveBeforeUci,
            bestMoveBeforeSan = bestMoveBeforeSan,
            bestMoveUci = lineAfter?.pvUci?.firstOrNull(),
            classification = classification,
            cpLoss = cpLoss,
            winLoss = winLoss,
            comment = comment
        )
    }

    private fun plyWinLossToAccuracy(winLoss: Double, isBook: Boolean): Double {
        if (isBook) return 100.0
        val raw = 103.1668 * exp(-0.04354 * max(0.0, winLoss)) - 3.1669
        return raw.coerceIn(0.0, 100.0)
    }

    private fun accuracyToEstimatedElo(accuracy: Double): Int {
        val clamped = accuracy.coerceIn(20.0, 100.0)
        val normalized = (clamped - 20.0) / 80.0
        val elo = 450.0 + normalized.pow(1.55) * 2400.0
        return (elo / 25.0).roundToInt() * 25
    }

    fun computeGameReviewReport(evaluations: List<PlyEvaluation>): GameReviewReport? {
        val moveEvals = evaluations.filter { it.ply > 0 && it.classification != null }
        if (moveEvals.isEmpty()) return null

        val whiteCounts = MoveClassification.entries.associateWith { 0 }.toMutableMap()
        val blackCounts = MoveClassification.entries.associateWith { 0 }.toMutableMap()
        val whiteAccs = mutableListOf<Double>()
        val blackAccs = mutableListOf<Double>()
        val keyMomentPlies = mutableListOf<Int>()

        for (ev in moveEvals) {
            val cls = ev.classification!!
            val isWhite = ev.ply % 2 == 1
            if (isWhite) {
                whiteCounts[cls] = (whiteCounts[cls] ?: 0) + 1
                whiteAccs.add(plyWinLossToAccuracy(ev.winLoss ?: 0.0, cls == MoveClassification.BOOK))
            } else {
                blackCounts[cls] = (blackCounts[cls] ?: 0) + 1
                blackAccs.add(plyWinLossToAccuracy(ev.winLoss ?: 0.0, cls == MoveClassification.BOOK))
            }
            if (cls.isKeyMoment) keyMomentPlies.add(ev.ply)
        }

        val wAvg = if (whiteAccs.isEmpty()) 0.0 else (whiteAccs.average() * 10.0).roundToInt() / 10.0
        val bAvg = if (blackAccs.isEmpty()) 0.0 else (blackAccs.average() * 10.0).roundToInt() / 10.0

        return GameReviewReport(
            whiteAccuracy = wAvg,
            blackAccuracy = bAvg,
            whiteEstElo = accuracyToEstimatedElo(wAvg),
            blackEstElo = accuracyToEstimatedElo(bAvg),
            whiteCounts = whiteCounts,
            blackCounts = blackCounts,
            keyMomentPlies = keyMomentPlies
        )
    }
}
