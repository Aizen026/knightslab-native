package com.example.chess

import com.example.model.ActiveGameHeaders
import com.example.model.HistoryPly
import kotlin.math.abs

const val STANDARD_START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

enum class PieceColor { WHITE, BLACK;
    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
    val fenChar: Char get() = if (this == WHITE) 'w' else 'b'
}

enum class PieceType(val symbol: Char, val matValue: Int) {
    PAWN('p', 1),
    KNIGHT('n', 3),
    BISHOP('b', 3),
    ROOK('r', 5),
    QUEEN('q', 9),
    KING('k', 0);

    companion object {
        fun fromChar(c: Char): PieceType? = when (c.lowercaseChar()) {
            'p' -> PAWN
            'n' -> KNIGHT
            'b' -> BISHOP
            'r' -> ROOK
            'q' -> QUEEN
            'k' -> KING
            else -> null
        }
    }
}

data class Piece(val color: PieceColor, val type: PieceType) {
    val code: String get() = "${color.fenChar}${type.symbol.uppercaseChar()}"
    val fenChar: Char get() = if (color == PieceColor.WHITE) type.symbol.uppercaseChar() else type.symbol
}

data class ChessMove(
    val from: Int,
    val to: Int,
    val piece: PieceType,
    val captured: PieceType? = null,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKing: Boolean = false,
    val isCastleQueen: Boolean = false
) {
    val fromAlgebraic: String get() = squareIndexToAlgebraic(from)
    val toAlgebraic: String get() = squareIndexToAlgebraic(to)
    val uci: String get() = buildString {
        append(fromAlgebraic)
        append(toAlgebraic)
        if (promotion != null) append(promotion.symbol)
    }
}

fun squareIndexToAlgebraic(index: Int): String {
    val file = index % 8
    val rank = 8 - (index / 8)
    return "${('a' + file)}$rank"
}

fun algebraicToSquareIndex(sq: String): Int {
    if (sq.length != 2) return -1
    val file = sq[0] - 'a'
    val rank = 8 - (sq[1] - '0')
    if (file !in 0..7 || rank !in 0..7) return -1
    return rank * 8 + file
}

fun computeMaterialDelta(fen: String): Int {
    val boardPart = fen.substringBefore(' ')
    var score = 0
    for (ch in boardPart) {
        val v = when (ch.lowercaseChar()) {
            'p' -> 1
            'n', 'b' -> 3
            'r' -> 5
            'q' -> 9
            else -> 0
        }
        if (v != 0) {
            score += if (ch.isUpperCase()) v else -v
        }
    }
    return score
}

/**
 * Pure Kotlin FIDE-compliant chess position engine:
 * supports FEN, full legal move generation, castling, en passant, promotions,
 * SAN formatting/parsing, UCI parsing, and multi-game PGN import/export.
 */
class ChessPosition(
    val board: Array<Piece?> = arrayOfNulls(64),
    var turn: PieceColor = PieceColor.WHITE,
    var castlingRights: Int = 0b1111, // bit 0=WK, 1=WQ, 2=BK, 3=BQ
    var enPassantSquare: Int = -1,
    var halfMoveClock: Int = 0,
    var fullMoveNumber: Int = 1
) {
    companion object {
        const val CASTLE_WK = 1
        const val CASTLE_WQ = 2
        const val CASTLE_BK = 4
        const val CASTLE_BQ = 8

        private val KNIGHT_OFFSETS = arrayOf(
            intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
            intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1)
        )
        private val KING_OFFSETS = arrayOf(
            intArrayOf(-1, -1), intArrayOf(-1, 0), intArrayOf(-1, 1), intArrayOf(0, -1),
            intArrayOf(0, 1), intArrayOf(1, -1), intArrayOf(1, 0), intArrayOf(1, 1)
        )
        private val BISHOP_DIRS = arrayOf(
            intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1)
        )
        private val ROOK_DIRS = arrayOf(
            intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1)
        )

        fun fromFen(fen: String): ChessPosition {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 2) { "Invalid FEN string" }
            val pos = ChessPosition(castlingRights = 0)
            val rows = parts[0].split('/')
            require(rows.size == 8) { "Invalid FEN board rows" }
            var sq = 0
            for (row in rows) {
                for (ch in row) {
                    if (ch in '1'..'8') {
                        sq += (ch - '0')
                    } else {
                        val color = if (ch.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                        val type = PieceType.fromChar(ch) ?: throw IllegalArgumentException("Invalid piece '$ch'")
                        if (sq >= 64) throw IllegalArgumentException("FEN overflow")
                        pos.board[sq++] = Piece(color, type)
                    }
                }
            }
            require(sq == 64) { "Incomplete FEN board" }
            pos.turn = if (parts[1] == "b") PieceColor.BLACK else PieceColor.WHITE
            val castling = parts.getOrNull(2) ?: "-"
            var cr = 0
            if ('K' in castling) cr = cr or CASTLE_WK
            if ('Q' in castling) cr = cr or CASTLE_WQ
            if ('k' in castling) cr = cr or CASTLE_BK
            if ('q' in castling) cr = cr or CASTLE_BQ
            pos.castlingRights = cr
            val ep = parts.getOrNull(3) ?: "-"
            pos.enPassantSquare = if (ep == "-") -1 else algebraicToSquareIndex(ep)
            pos.halfMoveClock = parts.getOrNull(4)?.toIntOrNull() ?: 0
            pos.fullMoveNumber = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return pos
        }

        fun startPosition(): ChessPosition = fromFen(STANDARD_START_FEN)
    }

    fun copy(): ChessPosition = ChessPosition(
        board = board.copyOf(),
        turn = turn,
        castlingRights = castlingRights,
        enPassantSquare = enPassantSquare,
        halfMoveClock = halfMoveClock,
        fullMoveNumber = fullMoveNumber
    )

    fun toFen(): String {
        val sb = StringBuilder(72)
        for (r in 0..7) {
            var empty = 0
            for (f in 0..7) {
                val p = board[r * 8 + f]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.fenChar)
                }
            }
            if (empty > 0) sb.append(empty)
            if (r < 7) sb.append('/')
        }
        sb.append(' ').append(turn.fenChar).append(' ')
        if (castlingRights == 0) {
            sb.append('-')
        } else {
            if ((castlingRights and CASTLE_WK) != 0) sb.append('K')
            if ((castlingRights and CASTLE_WQ) != 0) sb.append('Q')
            if ((castlingRights and CASTLE_BK) != 0) sb.append('k')
            if ((castlingRights and CASTLE_BQ) != 0) sb.append('q')
        }
        sb.append(' ')
        sb.append(if (enPassantSquare in 0..63) squareIndexToAlgebraic(enPassantSquare) else "-")
        sb.append(' ').append(halfMoveClock).append(' ').append(fullMoveNumber)
        return sb.toString()
    }

    fun getPieceAt(sq: String): Piece? {
        val idx = algebraicToSquareIndex(sq)
        return if (idx in 0..63) board[idx] else null
    }

    fun findKingSquare(color: PieceColor): Int {
        for (i in 0..63) {
            val p = board[i]
            if (p != null && p.color == color && p.type == PieceType.KING) return i
        }
        return -1
    }

    fun isSquareAttacked(sq: Int, byColor: PieceColor): Boolean {
        val r = sq / 8
        val f = sq % 8

        // Pawn attacks
        val pawnRow = if (byColor == PieceColor.WHITE) r + 1 else r - 1
        if (pawnRow in 0..7) {
            if (f - 1 >= 0) {
                val p = board[pawnRow * 8 + (f - 1)]
                if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
            }
            if (f + 1 <= 7) {
                val p = board[pawnRow * 8 + (f + 1)]
                if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
            }
        }

        // Knight attacks
        for (off in KNIGHT_OFFSETS) {
            val nr = r + off[0]
            val nf = f + off[1]
            if (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (off in KING_OFFSETS) {
            val nr = r + off[0]
            val nf = f + off[1]
            if (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // Diagonal sliders (Bishop / Queen)
        for (dir in BISHOP_DIRS) {
            var nr = r + dir[0]
            var nf = f + dir[1]
            while (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                nr += dir[0]
                nf += dir[1]
            }
        }

        // Orthogonal sliders (Rook / Queen)
        for (dir in ROOK_DIRS) {
            var nr = r + dir[0]
            var nf = f + dir[1]
            while (nr in 0..7 && nf in 0..7) {
                val p = board[nr * 8 + nf]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                nr += dir[0]
                nf += dir[1]
            }
        }

        return false
    }

    fun isInCheck(color: PieceColor = turn): Boolean {
        val kingSq = findKingSquare(color)
        return kingSq != -1 && isSquareAttacked(kingSq, color.opposite())
    }

    fun generatePseudoLegalMoves(capturesOnly: Boolean = false): List<ChessMove> {
        val moves = ArrayList<ChessMove>(48)
        val us = turn
        val them = us.opposite()

        for (sq in 0..63) {
            val p = board[sq] ?: continue
            if (p.color != us) continue
            val r = sq / 8
            val f = sq % 8

            when (p.type) {
                PieceType.PAWN -> {
                    val dir = if (us == PieceColor.WHITE) -1 else 1
                    val startRow = if (us == PieceColor.WHITE) 6 else 1
                    val promoRow = if (us == PieceColor.WHITE) 0 else 7
                    val nextRow = r + dir

                    if (nextRow in 0..7) {
                        // Forward push
                        val oneStep = nextRow * 8 + f
                        if (board[oneStep] == null) {
                            if (nextRow == promoRow) {
                                for (pr in arrayOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                                    moves.add(ChessMove(sq, oneStep, PieceType.PAWN, promotion = pr))
                                }
                            } else if (!capturesOnly) {
                                moves.add(ChessMove(sq, oneStep, PieceType.PAWN))
                                if (r == startRow) {
                                    val twoStep = (r + 2 * dir) * 8 + f
                                    if (board[twoStep] == null) {
                                        moves.add(ChessMove(sq, twoStep, PieceType.PAWN))
                                    }
                                }
                            }
                        }

                        // Captures & En Passant
                        for (df in intArrayOf(-1, 1)) {
                            val nf = f + df
                            if (nf !in 0..7) continue
                            val targetSq = nextRow * 8 + nf
                            val targetPiece = board[targetSq]
                            if (targetPiece != null && targetPiece.color == them) {
                                if (nextRow == promoRow) {
                                    for (pr in arrayOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                                        moves.add(ChessMove(sq, targetSq, PieceType.PAWN, captured = targetPiece.type, promotion = pr))
                                    }
                                } else {
                                    moves.add(ChessMove(sq, targetSq, PieceType.PAWN, captured = targetPiece.type))
                                }
                            } else if (targetSq == enPassantSquare) {
                                moves.add(ChessMove(sq, targetSq, PieceType.PAWN, captured = PieceType.PAWN, isEnPassant = true))
                            }
                        }
                    }
                }

                PieceType.KNIGHT -> {
                    for (off in KNIGHT_OFFSETS) {
                        val nr = r + off[0]
                        val nf = f + off[1]
                        if (nr in 0..7 && nf in 0..7) {
                            val targetSq = nr * 8 + nf
                            val target = board[targetSq]
                            if (target == null) {
                                if (!capturesOnly) moves.add(ChessMove(sq, targetSq, PieceType.KNIGHT))
                            } else if (target.color == them) {
                                moves.add(ChessMove(sq, targetSq, PieceType.KNIGHT, captured = target.type))
                            }
                        }
                    }
                }

                PieceType.BISHOP -> addSliderMoves(sq, r, f, BISHOP_DIRS, PieceType.BISHOP, them, capturesOnly, moves)
                PieceType.ROOK -> addSliderMoves(sq, r, f, ROOK_DIRS, PieceType.ROOK, them, capturesOnly, moves)
                PieceType.QUEEN -> {
                    addSliderMoves(sq, r, f, BISHOP_DIRS, PieceType.QUEEN, them, capturesOnly, moves)
                    addSliderMoves(sq, r, f, ROOK_DIRS, PieceType.QUEEN, them, capturesOnly, moves)
                }

                PieceType.KING -> {
                    for (off in KING_OFFSETS) {
                        val nr = r + off[0]
                        val nf = f + off[1]
                        if (nr in 0..7 && nf in 0..7) {
                            val targetSq = nr * 8 + nf
                            val target = board[targetSq]
                            if (target == null) {
                                if (!capturesOnly) moves.add(ChessMove(sq, targetSq, PieceType.KING))
                            } else if (target.color == them) {
                                moves.add(ChessMove(sq, targetSq, PieceType.KING, captured = target.type))
                            }
                        }
                    }
                    if (!capturesOnly) {
                        if (us == PieceColor.WHITE && sq == 60) {
                            if ((castlingRights and CASTLE_WK) != 0 &&
                                board[61] == null && board[62] == null &&
                                board[63]?.type == PieceType.ROOK && board[63]?.color == PieceColor.WHITE &&
                                !isSquareAttacked(60, them) && !isSquareAttacked(61, them) && !isSquareAttacked(62, them)
                            ) {
                                moves.add(ChessMove(60, 62, PieceType.KING, isCastleKing = true))
                            }
                            if ((castlingRights and CASTLE_WQ) != 0 &&
                                board[59] == null && board[58] == null && board[57] == null &&
                                board[56]?.type == PieceType.ROOK && board[56]?.color == PieceColor.WHITE &&
                                !isSquareAttacked(60, them) && !isSquareAttacked(59, them) && !isSquareAttacked(58, them)
                            ) {
                                moves.add(ChessMove(60, 58, PieceType.KING, isCastleQueen = true))
                            }
                        } else if (us == PieceColor.BLACK && sq == 4) {
                            if ((castlingRights and CASTLE_BK) != 0 &&
                                board[5] == null && board[6] == null &&
                                board[7]?.type == PieceType.ROOK && board[7]?.color == PieceColor.BLACK &&
                                !isSquareAttacked(4, them) && !isSquareAttacked(5, them) && !isSquareAttacked(6, them)
                            ) {
                                moves.add(ChessMove(4, 6, PieceType.KING, isCastleKing = true))
                            }
                            if ((castlingRights and CASTLE_BQ) != 0 &&
                                board[3] == null && board[2] == null && board[1] == null &&
                                board[0]?.type == PieceType.ROOK && board[0]?.color == PieceColor.BLACK &&
                                !isSquareAttacked(4, them) && !isSquareAttacked(3, them) && !isSquareAttacked(2, them)
                            ) {
                                moves.add(ChessMove(4, 2, PieceType.KING, isCastleQueen = true))
                            }
                        }
                    }
                }
            }
        }
        return moves
    }

    private fun addSliderMoves(
        sq: Int,
        r: Int,
        f: Int,
        dirs: Array<IntArray>,
        type: PieceType,
        them: PieceColor,
        capturesOnly: Boolean,
        out: MutableList<ChessMove>
    ) {
        for (dir in dirs) {
            var nr = r + dir[0]
            var nf = f + dir[1]
            while (nr in 0..7 && nf in 0..7) {
                val targetSq = nr * 8 + nf
                val target = board[targetSq]
                if (target == null) {
                    if (!capturesOnly) out.add(ChessMove(sq, targetSq, type))
                } else {
                    if (target.color == them) {
                        out.add(ChessMove(sq, targetSq, type, captured = target.type))
                    }
                    break
                }
                nr += dir[0]
                nf += dir[1]
            }
        }
    }

    fun applyMove(move: ChessMove): ChessPosition {
        val next = copy()
        val us = next.turn
        val moving = next.board[move.from] ?: Piece(us, move.piece)

        next.board[move.from] = null
        next.board[move.to] = if (move.promotion != null) Piece(us, move.promotion) else moving

        if (move.isEnPassant) {
            val capSq = if (us == PieceColor.WHITE) move.to + 8 else move.to - 8
            next.board[capSq] = null
        }

        if (move.isCastleKing) {
            if (us == PieceColor.WHITE) {
                next.board[61] = next.board[63]
                next.board[63] = null
            } else {
                next.board[5] = next.board[7]
                next.board[7] = null
            }
        } else if (move.isCastleQueen) {
            if (us == PieceColor.WHITE) {
                next.board[59] = next.board[56]
                next.board[56] = null
            } else {
                next.board[3] = next.board[0]
                next.board[0] = null
            }
        }

        // Update castling rights
        var cr = next.castlingRights
        if (move.from == 60 || move.to == 60) cr = cr and (CASTLE_WK or CASTLE_WQ).inv()
        if (move.from == 4 || move.to == 4) cr = cr and (CASTLE_BK or CASTLE_BQ).inv()
        if (move.from == 63 || move.to == 63) cr = cr and CASTLE_WK.inv()
        if (move.from == 56 || move.to == 56) cr = cr and CASTLE_WQ.inv()
        if (move.from == 7 || move.to == 7) cr = cr and CASTLE_BK.inv()
        if (move.from == 0 || move.to == 0) cr = cr and CASTLE_BQ.inv()
        next.castlingRights = cr

        // En passant square
        next.enPassantSquare = if (move.piece == PieceType.PAWN && abs(move.to - move.from) == 16) {
            (move.from + move.to) / 2
        } else {
            -1
        }

        // Halfmove / Fullmove clocks
        next.halfMoveClock = if (move.piece == PieceType.PAWN || move.captured != null) 0 else next.halfMoveClock + 1
        if (us == PieceColor.BLACK) next.fullMoveNumber++
        next.turn = us.opposite()
        return next
    }

    fun generateLegalMoves(capturesOnly: Boolean = false): List<ChessMove> {
        val us = turn
        val pseudo = generatePseudoLegalMoves(capturesOnly)
        val legal = ArrayList<ChessMove>(pseudo.size)
        for (m in pseudo) {
            val next = applyMove(m)
            if (!next.isInCheck(us)) {
                legal.add(m)
            }
        }
        return legal
    }

    fun legalMovesFrom(squareIdx: Int): List<ChessMove> =
        generateLegalMoves().filter { it.from == squareIdx }

    fun isCheckmate(): Boolean = isInCheck(turn) && generateLegalMoves().isEmpty()

    fun isStalemate(): Boolean = !isInCheck(turn) && generateLegalMoves().isEmpty()

    fun isInsufficientMaterial(): Boolean {
        var minorCount = 0
        var lastMinorColor = -1
        for (i in 0..63) {
            val p = board[i] ?: continue
            when (p.type) {
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                PieceType.KNIGHT, PieceType.BISHOP -> {
                    minorCount++
                    if (minorCount > 1) return false
                    lastMinorColor = i
                }
                PieceType.KING -> {}
            }
        }
        return minorCount <= 1 || lastMinorColor == -1
    }

    fun isDraw(): Boolean = isStalemate() || isInsufficientMaterial() || halfMoveClock >= 100

    fun formatSan(move: ChessMove, allLegal: List<ChessMove> = generateLegalMoves()): String {
        val sb = StringBuilder()
        if (move.isCastleKing) {
            sb.append("O-O")
        } else if (move.isCastleQueen) {
            sb.append("O-O-O")
        } else {
            if (move.piece == PieceType.PAWN) {
                if (move.captured != null) {
                    sb.append('a' + (move.from % 8)).append('x')
                }
            } else {
                sb.append(move.piece.symbol.uppercaseChar())
                val ambiguous = allLegal.filter {
                    it.piece == move.piece && it.to == move.to && it.from != move.from
                }
                if (ambiguous.isNotEmpty()) {
                    val sameFile = ambiguous.any { it.from % 8 == move.from % 8 }
                    val sameRank = ambiguous.any { it.from / 8 == move.from / 8 }
                    if (!sameFile) {
                        sb.append('a' + (move.from % 8))
                    } else if (!sameRank) {
                        sb.append(8 - (move.from / 8))
                    } else {
                        sb.append(move.fromAlgebraic)
                    }
                }
                if (move.captured != null) sb.append('x')
            }
            sb.append(move.toAlgebraic)
            if (move.promotion != null) {
                sb.append('=').append(move.promotion.symbol.uppercaseChar())
            }
        }

        val after = applyMove(move)
        if (after.isInCheck(after.turn)) {
            if (after.generateLegalMoves().isEmpty()) sb.append('#') else sb.append('+')
        }
        return sb.toString()
    }

    fun findMoveByUci(uci: String): ChessMove? {
        if (uci.length < 4) return null
        val fromIdx = algebraicToSquareIndex(uci.substring(0, 2))
        val toIdx = algebraicToSquareIndex(uci.substring(2, 4))
        val promo = if (uci.length > 4) PieceType.fromChar(uci[4]) else null
        return generateLegalMoves().firstOrNull {
            it.from == fromIdx && it.to == toIdx && (promo == null || it.promotion == promo)
        }
    }

    fun findMoveBySan(rawSan: String): ChessMove? {
        val clean = rawSan.trim()
            .replace("0-0-0", "O-O-O")
            .replace("0-0", "O-O")
            .trimEnd('+', '#', '!', '?')
        if (clean.isEmpty()) return null
        val legal = generateLegalMoves()

        // Fast exact match against formatted SAN
        for (m in legal) {
            val formatted = formatSan(m, legal).trimEnd('+', '#')
            if (formatted == clean) return m
        }

        // Fallback tolerant SAN matcher
        if (clean == "O-O") return legal.firstOrNull { it.isCastleKing }
        if (clean == "O-O-O") return legal.firstOrNull { it.isCastleQueen }

        val promoIdx = clean.indexOf('=')
        val promoType = if (promoIdx >= 0 && promoIdx + 1 < clean.length) {
            PieceType.fromChar(clean[promoIdx + 1])
        } else null
        val body = if (promoIdx >= 0) clean.substring(0, promoIdx) else clean
        val noCapture = body.replace("x", "")
        if (noCapture.length < 2) return null

        val targetStr = noCapture.takeLast(2)
        val targetSq = algebraicToSquareIndex(targetStr)
        if (targetSq == -1) return null

        val prefix = noCapture.dropLast(2)
        val pieceType = if (prefix.isNotEmpty() && prefix[0].isUpperCase()) {
            PieceType.fromChar(prefix[0]) ?: PieceType.PAWN
        } else {
            PieceType.PAWN
        }
        val disambig = if (prefix.isNotEmpty() && prefix[0].isUpperCase()) prefix.drop(1) else prefix

        return legal.firstOrNull { m ->
            m.piece == pieceType &&
                m.to == targetSq &&
                (promoType == null || m.promotion == promoType) &&
                (disambig.isEmpty() ||
                    (disambig.length == 2 && m.fromAlgebraic == disambig) ||
                    (disambig.length == 1 && disambig[0] in 'a'..'h' && (m.from % 8) == (disambig[0] - 'a')) ||
                    (disambig.length == 1 && disambig[0] in '1'..'8' && (8 - m.from / 8) == (disambig[0] - '0')))
        }
    }

    fun positionStatusText(): String {
        if (isCheckmate()) {
            return if (turn == PieceColor.WHITE) "Checkmate · Black wins" else "Checkmate · White wins"
        }
        if (isStalemate()) return "Draw · Stalemate"
        if (isInsufficientMaterial()) return "Draw · Insufficient material"
        if (halfMoveClock >= 100) return "Draw · 50-move rule"
        val side = if (turn == PieceColor.WHITE) "White to move" else "Black to move"
        return if (isInCheck()) "$side · Check" else side
    }
}

data class ParsedPgnGame(
    val initialFen: String,
    val headers: ActiveGameHeaders,
    val eco: String?,
    val site: String,
    val plies: List<HistoryPly>,
    val isFenOnly: Boolean = false
)

object PgnCodec {
    private val HEADER_REGEX = Regex("""\[([A-Za-z0-9_]+)\s+"([^"]*)"\]""")

    fun splitMultiGamePgn(raw: String): List<String> {
        val cleaned = raw.replace("\r\n", "\n").trim()
        if (cleaned.isEmpty()) return emptyList()
        val parts = cleaned.split(Regex("""\n(?=\[Event\s)""")).map { it.trim() }.filter { it.isNotEmpty() }
        return if (parts.isNotEmpty()) parts else listOf(cleaned)
    }

    fun parsePgnOrFen(raw: String, defaultDate: String = "2026.12.13"): ParsedPgnGame {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Empty PGN or FEN input." }

        // Check if it looks like a pure FEN string (no PGN headers, 4-6 fields, 7 slashes in first token)
        val firstToken = trimmed.substringBefore(' ')
        if (!trimmed.startsWith("[") && firstToken.count { it == '/' } == 7) {
            val pos = ChessPosition.fromFen(trimmed)
            val fen = pos.toFen()
            return ParsedPgnGame(
                initialFen = fen,
                headers = ActiveGameHeaders(
                    white = "White",
                    black = "Black",
                    event = "Custom Position",
                    date = defaultDate,
                    result = "*"
                ),
                eco = null,
                site = "KnightLab Offline",
                plies = emptyList(),
                isFenOnly = true
            )
        }

        val headerMap = mutableMapOf<String, String>()
        for (match in HEADER_REGEX.findAll(trimmed)) {
            headerMap[match.groupValues[1]] = match.groupValues[2]
        }

        val startFen = headerMap["FEN"]?.takeIf { it.isNotBlank() } ?: STANDARD_START_FEN
        var pos = ChessPosition.fromFen(startFen)

        // Strip headers, comments {..}, semicolon comments, and nested RAV variations (..)
        val withoutHeaders = HEADER_REGEX.replace(trimmed, " ")
        val cleanedBody = stripAnnotationsAndVariations(withoutHeaders)
        val tokens = cleanedBody.split(Regex("\\s+")).filter { it.isNotBlank() }

        val plies = mutableListOf<HistoryPly>()
        for (rawTok in tokens) {
            // Strip leading move numbers like "1.", "23...", "1.e4"
            val tok = rawTok.replace(Regex("""^\d+\.+"""), "").trim()
            if (tok.isEmpty()) continue
            if (tok.startsWith("$")) continue
            if (tok in setOf("1-0", "0-1", "1/2-1/2", "*")) break

            val legal = pos.generateLegalMoves()
            val move = pos.findMoveBySan(tok) ?: pos.findMoveByUci(tok) ?: continue
            val san = pos.formatSan(move, legal)
            pos = pos.applyMove(move)
            plies.add(
                HistoryPly(
                    san = san,
                    uci = move.uci,
                    from = move.fromAlgebraic,
                    to = move.toAlgebraic,
                    fen = pos.toFen(),
                    captured = move.captured?.symbol,
                    isCastle = move.isCastleKing || move.isCastleQueen,
                    isCheck = pos.isInCheck(),
                    isCheckmate = pos.isCheckmate()
                )
            )
        }

        return ParsedPgnGame(
            initialFen = startFen,
            headers = ActiveGameHeaders(
                white = headerMap["White"]?.ifBlank { "White" } ?: "White",
                black = headerMap["Black"]?.ifBlank { "Black" } ?: "Black",
                whiteElo = headerMap["WhiteElo"]?.takeIf { it.isNotBlank() && it != "?" },
                blackElo = headerMap["BlackElo"]?.takeIf { it.isNotBlank() && it != "?" },
                event = headerMap["Event"]?.ifBlank { "Imported Game" } ?: "Imported Game",
                date = headerMap["Date"]?.ifBlank { defaultDate } ?: defaultDate,
                result = headerMap["Result"]?.ifBlank { "*" } ?: "*",
                opening = headerMap["Opening"]?.takeIf { it.isNotBlank() } ?: headerMap["ECO"]
            ),
            eco = headerMap["ECO"],
            site = headerMap["Site"]?.ifBlank { "KnightLab Offline" } ?: "KnightLab Offline",
            plies = plies,
            isFenOnly = false
        )
    }

    private fun stripAnnotationsAndVariations(input: String): String {
        val out = StringBuilder(input.length)
        var braceDepth = 0
        var parenDepth = 0
        var inLineComment = false
        for (ch in input) {
            if (inLineComment) {
                if (ch == '\n') inLineComment = false
                continue
            }
            when (ch) {
                ';' -> if (braceDepth == 0 && parenDepth == 0) inLineComment = true
                '{' -> braceDepth++
                '}' -> if (braceDepth > 0) braceDepth--
                '(' -> if (braceDepth == 0) parenDepth++
                ')' -> if (braceDepth == 0 && parenDepth > 0) parenDepth--
                else -> if (braceDepth == 0 && parenDepth == 0) out.append(ch)
            }
        }
        return out.toString()
    }

    fun buildPgn(
        initialFen: String,
        plies: List<HistoryPly>,
        headers: ActiveGameHeaders
    ): String {
        val sb = StringBuilder()
        sb.append("[Event \"${headers.event}\"]\n")
        sb.append("[Site \"KnightLab Offline\"]\n")
        sb.append("[Date \"${headers.date}\"]\n")
        sb.append("[White \"${headers.white}\"]\n")
        sb.append("[Black \"${headers.black}\"]\n")
        if (!headers.whiteElo.isNullOrBlank()) sb.append("[WhiteElo \"${headers.whiteElo}\"]\n")
        if (!headers.blackElo.isNullOrBlank()) sb.append("[BlackElo \"${headers.blackElo}\"]\n")
        if (initialFen != STANDARD_START_FEN) {
            sb.append("[SetUp \"1\"]\n")
            sb.append("[FEN \"$initialFen\"]\n")
        }
        sb.append("[Result \"${headers.result}\"]\n\n")

        if (plies.isNotEmpty()) {
            for (i in plies.indices) {
                if (i % 2 == 0) {
                    if (i > 0) sb.append(' ')
                    sb.append("${(i / 2) + 1}. ")
                } else {
                    sb.append(' ')
                }
                sb.append(plies[i].san)
            }
            sb.append(' ')
        }
        sb.append(headers.result)
        return sb.toString()
    }

    fun uciPvToSan(fen: String, uciMoves: List<String>, maxMoves: Int = 10): List<String> {
        var pos = try {
            ChessPosition.fromFen(fen)
        } catch (_: Exception) {
            return uciMoves.take(maxMoves)
        }
        val out = mutableListOf<String>()
        for (i in 0 until minOf(uciMoves.size, maxMoves)) {
            val uci = uciMoves[i]
            val legal = pos.generateLegalMoves()
            val m = pos.findMoveByUci(uci) ?: break
            out.add(pos.formatSan(m, legal))
            pos = pos.applyMove(m)
        }
        return out
    }
}
