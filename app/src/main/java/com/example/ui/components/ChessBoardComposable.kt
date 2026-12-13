package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.ChessPosition
import com.example.chess.PieceColor
import com.example.chess.algebraicToSquareIndex
import com.example.chess.squareIndexToAlgebraic
import com.example.model.BoardThemeId
import com.example.model.MoveClassification
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.SlateBorderStrong
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextSecondary
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class BoardMoveHighlight(val from: String, val to: String)
data class BoardMoveBadge(val square: String, val classification: MoveClassification)

private data class PendingPromotion(
    val from: String,
    val to: String,
    val color: PieceColor
)

@Composable
fun InteractiveChessBoard(
    fen: String,
    orientationWhite: Boolean,
    theme: BoardThemeId,
    lastMove: BoardMoveHighlight?,
    moveBadge: BoardMoveBadge?,
    bestMoveUci: String?,
    secondMoveUci: String?,
    showArrows: Boolean,
    onMove: (from: String, to: String, promotion: Char?) -> Boolean,
    modifier: Modifier = Modifier
) {
    val position = remember(fen) {
        try {
            ChessPosition.fromFen(fen)
        } catch (_: Exception) {
            ChessPosition.startPosition()
        }
    }

    var selectedSquare by remember { mutableStateOf<String?>(null) }
    var pendingPromotion by remember { mutableStateOf<PendingPromotion?>(null) }

    // Drag gesture tracking
    var draggingSquare by remember { mutableStateOf<String?>(null) }
    var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(fen) {
        selectedSquare = null
        draggingSquare = null
        pendingPromotion = null
    }

    val legalTargets = remember(position, selectedSquare) {
        val sq = selectedSquare ?: return@remember emptyMap<String, Boolean>()
        val idx = algebraicToSquareIndex(sq)
        if (idx !in 0..63) return@remember emptyMap()
        position.legalMovesFrom(idx).associate { it.toAlgebraic to (it.captured != null) }
    }

    val kingInCheckSq = remember(position) {
        if (!position.isInCheck()) return@remember null
        val kIdx = position.findKingSquare(position.turn)
        if (kIdx in 0..63) squareIndexToAlgebraic(kIdx) else null
    }

    fun tryCommitMove(fromSq: String, toSq: String): Boolean {
        val fromIdx = algebraicToSquareIndex(fromSq)
        val toIdx = algebraicToSquareIndex(toSq)
        if (fromIdx !in 0..63 || toIdx !in 0..63) return false
        val matching = position.legalMovesFrom(fromIdx).filter { it.to == toIdx }
        if (matching.isEmpty()) return false
        if (matching.any { it.promotion != null }) {
            pendingPromotion = PendingPromotion(fromSq, toSq, position.turn)
            return true
        }
        val ok = onMove(fromSq, toSq, null)
        if (ok) selectedSquare = null
        return ok
    }

    fun handleSquareTap(sq: String) {
        if (pendingPromotion != null) return
        if (selectedSquare == sq) {
            selectedSquare = null
            return
        }
        val currentSel = selectedSquare
        if (currentSel != null && legalTargets.containsKey(sq)) {
            tryCommitMove(currentSel, sq)
            return
        }
        val piece = position.getPieceAt(sq)
        selectedSquare = if (piece != null && piece.color == position.turn) sq else null
    }

    val displayRanks = if (orientationWhite) (0..7).toList() else (7 downTo 0).toList()
    val displayFiles = if (orientationWhite) (0..7).toList() else (7 downTo 0).toList()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, SlateBorderStrong, RoundedCornerShape(12.dp))
            .testTag("chess_board")
    ) {
        val boardWidthDp = maxWidth
        val boardPx = with(LocalDensity.current) { boardWidthDp.toPx() }
        val sqPx = boardPx / 8f

        fun offsetToSquare(offset: Offset): String? {
            val col = (offset.x / sqPx).toInt().coerceIn(0, 7)
            val row = (offset.y / sqPx).toInt().coerceIn(0, 7)
            val boardRank = if (orientationWhite) row else 7 - row
            val boardFile = if (orientationWhite) col else 7 - col
            return squareIndexToAlgebraic(boardRank * 8 + boardFile)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(fen, orientationWhite) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            if (pendingPromotion != null) return@detectDragGestures
                            val sq = offsetToSquare(startOffset) ?: return@detectDragGestures
                            val piece = position.getPieceAt(sq)
                            if (piece != null && piece.color == position.turn) {
                                selectedSquare = sq
                                draggingSquare = sq
                                dragPointerOffset = startOffset
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragPointerOffset += dragAmount
                        },
                        onDragEnd = {
                            val from = draggingSquare
                            val target = offsetToSquare(dragPointerOffset)
                            draggingSquare = null
                            if (from != null && target != null && from != target) {
                                tryCommitMove(from, target)
                            }
                        },
                        onDragCancel = {
                            draggingSquare = null
                        }
                    )
                }
        ) {
            // 8x8 Grid
            Column(modifier = Modifier.fillMaxSize()) {
                displayRanks.forEachIndexed { rowPos, boardRow ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        displayFiles.forEachIndexed { colPos, boardCol ->
                            val idx = boardRow * 8 + boardCol
                            val sq = squareIndexToAlgebraic(idx)
                            val isLight = (boardRow + boardCol) % 2 == 0
                            val piece = position.board[idx]
                            val isSelected = selectedSquare == sq
                            val isLast = lastMove?.from == sq || lastMove?.to == sq
                            val isCaptureTarget = legalTargets[sq]
                            val isCheck = kingInCheckSq == sq

                            val bgColor = when {
                                isSelected -> EmeraldPrimary
                                isLast -> if (isLight) theme.lastLight else theme.lastDark
                                else -> if (isLight) theme.light else theme.dark
                            }
                            val coordColor = (if (isLight) theme.dark else theme.light).copy(alpha = 0.85f)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(bgColor)
                                    .clickable { handleSquareTap(sq) }
                                    .semantics {
                                        contentDescription = "Square $sq${piece?.let { ", ${it.color.name.lowercase()} ${it.type.name.lowercase()}" } ?: ""}"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                // King in check radial glow
                                if (isCheck) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(
                                                        Color(0xD9EF4444),
                                                        Color(0x8CDC2626),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                    )
                                }

                                // Rank label on leftmost column
                                if (colPos == 0) {
                                    Text(
                                        text = "${8 - boardRow}",
                                        color = coordColor,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.sp,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 2.dp, top = 1.dp)
                                    )
                                }

                                // File label on bottom row
                                if (rowPos == 7) {
                                    Text(
                                        text = "${'a' + boardCol}",
                                        color = coordColor,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.sp,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 2.dp, bottom = 1.dp)
                                    )
                                }

                                // Legal move indicators
                                if (isCaptureTarget == false) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize(0.28f)
                                            .clip(CircleShape)
                                            .background(Color(0x47020617))
                                    )
                                } else if (isCaptureTarget == true) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                            .border(3.dp, Color(0x4D020617), CircleShape)
                                    )
                                }

                                // Piece graphic (dimmed on origin while actively dragging)
                                if (piece != null && draggingSquare != sq) {
                                    ChessPieceGraphic(
                                        pieceCode = piece.code,
                                        modifier = Modifier.fillMaxSize(0.86f)
                                    )
                                }

                                // Move classification badge on destination square
                                if (moveBadge != null && moveBadge.square == sq) {
                                    ClassificationBadge(
                                        classification = moveBadge.classification,
                                        size = BadgeSize.BOARD,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(1.5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Best-Move & Second-Move Arrow Overlay
            if (showArrows && (!bestMoveUci.isNullOrBlank() || !secondMoveUci.isNullOrBlank())) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = size.width / 8f
                    fun sqCenter(sq: String): Offset? {
                        val idx = algebraicToSquareIndex(sq)
                        if (idx !in 0..63) return null
                        val r = idx / 8
                        val f = idx % 8
                        val col = if (orientationWhite) f else 7 - f
                        val row = if (orientationWhite) r else 7 - r
                        return Offset((col + 0.5f) * cell, (row + 0.5f) * cell)
                    }

                    fun drawEngineArrow(uci: String?, color: Color, alpha: Float) {
                        if (uci == null || uci.length < 4) return
                        val start = sqCenter(uci.substring(0, 2)) ?: return
                        val end = sqCenter(uci.substring(2, 4)) ?: return
                        val dx = end.x - start.x
                        val dy = end.y - start.y
                        val len = hypot(dx, dy)
                        if (len < 1f) return
                        val ux = dx / len
                        val uy = dy / len
                        val shaftStart = Offset(start.x + ux * cell * 0.14f, start.y + uy * cell * 0.14f)
                        val tip = Offset(end.x - ux * cell * 0.08f, end.y - uy * cell * 0.08f)
                        val headLen = cell * 0.36f
                        val headHalfWidth = cell * 0.23f
                        val shaftEnd = Offset(tip.x - ux * headLen * 0.75f, tip.y - uy * headLen * 0.75f)
                        val angle = atan2(dy, dx)

                        val tint = color.copy(alpha = alpha)
                        drawLine(
                            color = tint,
                            start = shaftStart,
                            end = shaftEnd,
                            strokeWidth = cell * 0.16f,
                            cap = StrokeCap.Round
                        )
                        val headPath = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(
                                tip.x - headLen * cos(angle) + headHalfWidth * sin(angle),
                                tip.y - headLen * sin(angle) - headHalfWidth * cos(angle)
                            )
                            lineTo(
                                tip.x - headLen * cos(angle) - headHalfWidth * sin(angle),
                                tip.y - headLen * sin(angle) + headHalfWidth * cos(angle)
                            )
                            close()
                        }
                        drawPath(headPath, color = tint)
                    }

                    if (!secondMoveUci.isNullOrBlank() && secondMoveUci != bestMoveUci) {
                        drawEngineArrow(secondMoveUci, SkySecondary, 0.48f)
                    }
                    if (!bestMoveUci.isNullOrBlank()) {
                        drawEngineArrow(bestMoveUci, EmeraldPrimary, 0.85f)
                    }
                }
            }

            // Floating dragged piece
            val draggedSq = draggingSquare
            val draggedPiece = draggedSq?.let { position.getPieceAt(it) }
            if (draggedPiece != null) {
                val pieceSizeDp = boardWidthDp / 8f * 1.05f
                val halfPx = sqPx * 0.525f
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (dragPointerOffset.x - halfPx).roundToInt(),
                                (dragPointerOffset.y - halfPx).roundToInt()
                            )
                        }
                        .size(pieceSizeDp)
                ) {
                    ChessPieceGraphic(pieceCode = draggedPiece.code)
                }
            }

            // Pawn Promotion Overlay
            val promo = pendingPromotion
            if (promo != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xA6000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SlateSurface,
                        modifier = Modifier
                            .border(1.dp, SlateBorderStrong, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Promote pawn to",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf('q', 'r', 'b', 'n').forEach { pChar ->
                                    val code = "${promo.color.fenChar}${pChar.uppercaseChar()}"
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SlateSurfaceHigh)
                                            .border(1.dp, SlateBorderStrong, RoundedCornerShape(12.dp))
                                            .clickable {
                                                onMove(promo.from, promo.to, pChar)
                                                pendingPromotion = null
                                                selectedSquare = null
                                            }
                                            .padding(6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ChessPieceGraphic(pieceCode = code)
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = { pendingPromotion = null }) {
                                Text("Cancel", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
