package com.example

import com.example.chess.ChessPosition
import com.example.chess.PieceColor
import com.example.chess.STANDARD_START_FEN
import com.example.data.study.MasteryCurriculum
import com.example.data.study.OpeningCurriculum
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyCurriculumValidationTest {

    @Test
    fun allOpeningsHaveLegalMoveSequences() {
        assertTrue("Expected at least 20 openings", OpeningCurriculum.allOpenings.size >= 20)
        OpeningCurriculum.allOpenings.forEach { opening ->
            var pos = ChessPosition.fromFen(STANDARD_START_FEN)
            assertTrue("Opening ${opening.id} has no moves", opening.uciMoves.isNotEmpty())
            opening.uciMoves.forEachIndexed { idx, uci ->
                val move = pos.findMoveByUci(uci)
                assertNotNull(
                    "Illegal move '$uci' at ply ${idx + 1} in opening '${opening.id}' (${opening.name})",
                    move
                )
                pos = pos.applyMove(move!!)
            }
        }
    }

    @Test
    fun allStrategyLessonsHaveValidFensAndLegalDemos() {
        assertTrue("Expected at least 10 strategy lessons", MasteryCurriculum.strategyLessons.size >= 10)
        MasteryCurriculum.strategyLessons.forEach { lesson ->
            var pos = ChessPosition.fromFen(lesson.fen)
            assertTrue(
                "Strategy '${lesson.id}' missing white king",
                pos.findKingSquare(PieceColor.WHITE) in 0..63
            )
            assertTrue(
                "Strategy '${lesson.id}' missing black king",
                pos.findKingSquare(PieceColor.BLACK) in 0..63
            )
            assertTrue("Strategy '${lesson.id}' has no demo moves", lesson.demonstrationUci.isNotEmpty())
            lesson.demonstrationUci.forEachIndexed { idx, uci ->
                val move = pos.findMoveByUci(uci)
                assertNotNull(
                    "Illegal demo move '$uci' at step ${idx + 1} in strategy '${lesson.id}' (${lesson.title})",
                    move
                )
                pos = pos.applyMove(move!!)
            }
        }
    }

    @Test
    fun allTacticPuzzlesHaveValidFensAndLegalSolutions() {
        assertTrue("Expected at least 15 tactic puzzles", MasteryCurriculum.tacticPuzzles.size >= 15)
        MasteryCurriculum.tacticPuzzles.forEach { puzzle ->
            var pos = ChessPosition.fromFen(puzzle.fen)
            assertTrue(
                "Puzzle '${puzzle.id}' missing white king",
                pos.findKingSquare(PieceColor.WHITE) in 0..63
            )
            assertTrue(
                "Puzzle '${puzzle.id}' missing black king",
                pos.findKingSquare(PieceColor.BLACK) in 0..63
            )
            assertTrue("Puzzle '${puzzle.id}' has empty solution", puzzle.solutionUci.isNotEmpty())
            puzzle.solutionUci.forEachIndexed { idx, uci ->
                val move = pos.findMoveByUci(uci)
                assertNotNull(
                    "Illegal solution move '$uci' at ply ${idx + 1} in puzzle '${puzzle.id}' (${puzzle.title})",
                    move
                )
                pos = pos.applyMove(move!!)
            }
            if (puzzle.motif.contains("Mate", ignoreCase = true) ||
                puzzle.title.contains("Mate", ignoreCase = true)
            ) {
                assertTrue(
                    "Mate puzzle '${puzzle.id}' (${puzzle.title}) did not end in checkmate! Final FEN: ${pos.toFen()}",
                    pos.isCheckmate()
                )
            }
        }
    }

    @Test
    fun allEndgameDrillsHaveValidFensAndLegalMoves() {
        assertTrue("Expected at least 10 endgame drills", MasteryCurriculum.endgameDrills.size >= 10)
        MasteryCurriculum.endgameDrills.forEach { drill ->
            val pos = ChessPosition.fromFen(drill.fen)
            assertTrue(
                "Endgame '${drill.id}' missing white king",
                pos.findKingSquare(PieceColor.WHITE) in 0..63
            )
            assertTrue(
                "Endgame '${drill.id}' missing black king",
                pos.findKingSquare(PieceColor.BLACK) in 0..63
            )
            assertTrue(
                "Endgame '${drill.id}' has no legal moves",
                pos.generateLegalMoves().isNotEmpty()
            )
        }
    }
}
