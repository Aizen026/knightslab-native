package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ChessSoundPlayer
import com.example.audio.ChessSoundType
import com.example.chess.ChessPosition
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.algebraicToSquareIndex
import com.example.model.BoardThemeId
import com.example.model.EndgameGoal
import com.example.model.SparringStrength
import com.example.model.TacticPuzzle
import com.example.ui.components.BoardMoveHighlight
import com.example.ui.components.InteractiveChessBoard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class SparringConfig(
    val id: String? = null,
    val title: String,
    val subtitle: String,
    val initialFen: String,
    val playerIsWhite: Boolean,
    val goal: EndgameGoal? = null,
    val keyIdea: String? = null,
    val checklist: List<String> = emptyList()
)

@Composable
fun TacticsTrainerView(
    puzzle: TacticPuzzle,
    boardTheme: BoardThemeId,
    soundEnabled: Boolean,
    currentStreak: Int,
    hasNextPuzzle: Boolean,
    onBack: () -> Unit,
    onSolved: (puzzleId: String, cleanSolve: Boolean) -> Unit,
    onMistake: () -> Unit,
    onNextPuzzle: () -> Unit,
    onOpenInAnalyzer: (title: String, initialFen: String, uciMoves: List<String>, orientationWhite: Boolean) -> Unit
) {
    val startPos = remember(puzzle.id) {
        try {
            ChessPosition.fromFen(puzzle.fen)
        } catch (_: Exception) {
            ChessPosition.startPosition()
        }
    }
    val playerIsWhite = startPos.turn == PieceColor.WHITE
    val solutionPlies = remember(puzzle.id) { buildLinePlies(puzzle.fen, puzzle.solutionUci) }

    var step by remember(puzzle.id) { mutableIntStateOf(0) }
    var solved by remember(puzzle.id) { mutableStateOf(false) }
    var madeMistake by remember(puzzle.id) { mutableStateOf(false) }
    var usedSolution by remember(puzzle.id) { mutableStateOf(false) }
    var showHintArrow by remember(puzzle.id) { mutableStateOf(false) }
    var feedbackText by remember(puzzle.id) {
        mutableStateOf("${if (playerIsWhite) "White" else "Black"} to move — find the winning tactic!")
    }
    var feedbackIsError by remember(puzzle.id) { mutableStateOf(false) }

    val currentFen = if (step <= 0) puzzle.fen else solutionPlies.getOrNull(step - 1)?.fenAfter ?: puzzle.fen
    val lastMove = solutionPlies.getOrNull(step - 1)?.let { BoardMoveHighlight(it.from, it.to) }
    val scope = rememberCoroutineScope()

    // Auto-play opponent replies (odd indices: 1, 3, 5...)
    LaunchedEffect(step, puzzle.id) {
        if (solved) return@LaunchedEffect
        if (step >= solutionPlies.size && solutionPlies.isNotEmpty()) {
            solved = true
            feedbackIsError = false
            feedbackText = if (usedSolution) "Solution demonstrated. Review the tactical motif below." else "Brilliant! Puzzle solved."
            if (!usedSolution) {
                onSolved(puzzle.id, !madeMistake)
            }
            ChessSoundPlayer.play(ChessSoundType.GAME_END, soundEnabled)
            return@LaunchedEffect
        }
        if (step % 2 == 1) {
            delay(380)
            val reply = solutionPlies[step]
            step += 1
            showHintArrow = false
            ChessSoundPlayer.play(
                when {
                    reply.isCheck -> ChessSoundType.CHECK
                    reply.isCapture -> ChessSoundType.CAPTURE
                    else -> ChessSoundType.MOVE
                },
                soundEnabled
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("tactics_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = puzzle.motif.uppercase(),
                            color = AmberWarning,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        )
                        Text(
                            text = "· ${puzzle.rating}",
                            color = TextSecondary,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp
                        )
                    }
                    Text(puzzle.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldContainer
                ) {
                    Text(
                        text = "Streak $currentStreak",
                        color = EmeraldBright,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Board
            InteractiveChessBoard(
                fen = currentFen,
                orientationWhite = playerIsWhite,
                theme = boardTheme,
                lastMove = lastMove,
                moveBadge = null,
                bestMoveUci = if (showHintArrow && !solved) solutionPlies.getOrNull(step)?.uci else null,
                secondMoveUci = null,
                showArrows = showHintArrow && !solved,
                onMove = { from, to, promo ->
                    if (solved || step % 2 == 1 || step >= solutionPlies.size) return@InteractiveChessBoard false
                    val expected = solutionPlies[step]
                    val attempted = "$from$to${promo?.lowercaseChar() ?: ""}"

                    // Also accept any legal checkmate move if the puzzle ends in mate-in-1!
                    val isDirectMatch = expected.uci == attempted ||
                        (expected.uci.length == 4 && expected.uci == "$from$to")
                    val isAlternateImmediateMate = if (!isDirectMatch && step == solutionPlies.lastIndex) {
                        val pos = ChessPosition.fromFen(currentFen)
                        val move = pos.findMoveByUci(attempted)
                        move != null && pos.applyMove(move).isCheckmate()
                    } else false

                    if (isDirectMatch || isAlternateImmediateMate) {
                        step += 1
                        showHintArrow = false
                        feedbackIsError = false
                        feedbackText = if (step < solutionPlies.size) "Great move (${expected.san})! Keep calculating..." else "Solved!"
                        ChessSoundPlayer.play(
                            when {
                                expected.isCheck -> ChessSoundType.CHECK
                                expected.isCapture -> ChessSoundType.CAPTURE
                                else -> ChessSoundType.MOVE
                            },
                            soundEnabled
                        )
                        true
                    } else {
                        madeMistake = true
                        feedbackIsError = true
                        feedbackText = "Not the strongest move. Look closely at checks, captures, and forcing threats!"
                        onMistake()
                        ChessSoundPlayer.play(ChessSoundType.ILLEGAL, soundEnabled)
                        false
                    }
                }
            )

            // Feedback Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    solved -> EmeraldContainer
                    feedbackIsError -> AmberWarningBg
                    else -> SlateSurface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        when {
                            solved -> EmeraldPrimary.copy(alpha = 0.5f)
                            feedbackIsError -> AmberWarning.copy(alpha = 0.4f)
                            else -> SlateBorder
                        },
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = feedbackText,
                        color = when {
                            solved -> EmeraldOnContainer
                            feedbackIsError -> AmberWarning
                            else -> TextPrimary
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (showHintArrow && !solved) {
                        Text(text = "Hint: ${puzzle.hint}", color = TextSecondary, fontSize = 12.sp)
                    }
                    if (solved) {
                        Text(text = puzzle.explanation, color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }

            // Action Buttons
            if (!solved) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showHintArrow = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tactics_hint")
                    ) {
                        Icon(Icons.Default.Lightbulb, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hint", color = TextPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            usedSolution = true
                            showHintArrow = false
                            scope.launch {
                                while (step < solutionPlies.size) {
                                    delay(450)
                                    step += 1
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tactics_show_solution")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Solution", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onOpenInAnalyzer(puzzle.title, puzzle.fen, puzzle.solutionUci, playerIsWhite)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tactics_open_analyzer")
                    ) {
                        Icon(Icons.Default.Analytics, contentDescription = null, tint = SkySecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analyze", color = TextPrimary, fontSize = 12.sp)
                    }
                    if (hasNextPuzzle) {
                        Button(
                            onClick = onNextPuzzle,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tactics_next_puzzle")
                        ) {
                            Text("Next Puzzle", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SparringStudioView(
    config: SparringConfig,
    boardTheme: BoardThemeId,
    soundEnabled: Boolean,
    activeEngineName: String,
    isCompleted: Boolean,
    onBack: () -> Unit,
    onComputeEngineMove: suspend (String, SparringStrength) -> String?,
    onComputeHintMove: suspend (String) -> String?,
    onMarkCompleted: (String) -> Unit,
    onOpenInAnalyzer: (title: String, initialFen: String, uciMoves: List<String>, orientationWhite: Boolean) -> Unit
) {
    var strength by remember { mutableStateOf(SparringStrength.INTERMEDIATE) }
    var orientationWhite by remember(config.initialFen) { mutableStateOf(config.playerIsWhite) }
    var fenHistory by remember(config.initialFen) { mutableStateOf(listOf(config.initialFen)) }
    var uciHistory by remember(config.initialFen) { mutableStateOf(emptyList<String>()) }
    var lastMoveHighlight by remember(config.initialFen) { mutableStateOf<BoardMoveHighlight?>(null) }
    var engineThinking by remember(config.initialFen) { mutableStateOf(false) }
    var hintUci by remember(config.initialFen) { mutableStateOf<String?>(null) }
    var hintLoading by remember(config.initialFen) { mutableStateOf(false) }
    var statusBanner by remember(config.initialFen) { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val currentFen = fenHistory.last()
    val currentPos = remember(currentFen) {
        try {
            ChessPosition.fromFen(currentFen)
        } catch (_: Exception) {
            ChessPosition.startPosition()
        }
    }
    val isGameOver = currentPos.isCheckmate() || currentPos.isDraw()
    val isPlayerTurn = (currentPos.turn == PieceColor.WHITE) == config.playerIsWhite

    fun resetSparring() {
        fenHistory = listOf(config.initialFen)
        uciHistory = emptyList()
        lastMoveHighlight = null
        hintUci = null
        statusBanner = null
        engineThinking = false
    }

    // Trigger engine reply whenever it is engine's turn and game isn't over
    LaunchedEffect(currentFen, strength, isGameOver) {
        if (isGameOver) {
            val outcome = when {
                currentPos.isCheckmate() -> {
                    val whiteWon = currentPos.turn == PieceColor.BLACK
                    val playerWon = whiteWon == config.playerIsWhite
                    if (playerWon) {
                        config.id?.let { onMarkCompleted(it) }
                        "Checkmate! You defeated ${strength.label}."
                    } else {
                        "Checkmate — engine won this round. Reset or lower strength to retry."
                    }
                }
                else -> {
                    if (config.goal == EndgameGoal.DRAW) {
                        config.id?.let { onMarkCompleted(it) }
                        "Draw achieved! You held the fortress against ${strength.label}."
                    } else {
                        "Game drawn (stalemate / insufficient material / 50-move rule)."
                    }
                }
            }
            statusBanner = outcome
            ChessSoundPlayer.play(ChessSoundType.GAME_END, soundEnabled)
            return@LaunchedEffect
        }

        if (!isPlayerTurn) {
            engineThinking = true
            hintUci = null
            delay(260)
            val engineUci = onComputeEngineMove(currentFen, strength)
            engineThinking = false
            if (engineUci != null) {
                val pos = ChessPosition.fromFen(currentFen)
                val mv = pos.findMoveByUci(engineUci)
                if (mv != null) {
                    val after = pos.applyMove(mv)
                    fenHistory = fenHistory + after.toFen()
                    uciHistory = uciHistory + mv.uci
                    lastMoveHighlight = BoardMoveHighlight(mv.fromAlgebraic, mv.toAlgebraic)
                    ChessSoundPlayer.play(
                        when {
                            after.isCheckmate() || after.isDraw() -> ChessSoundType.GAME_END
                            after.isInCheck() -> ChessSoundType.CHECK
                            mv.captured != null -> ChessSoundType.CAPTURE
                            mv.isCastleKing || mv.isCastleQueen -> ChessSoundType.CASTLE
                            else -> ChessSoundType.MOVE
                        },
                        soundEnabled
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("sparring_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        config.goal?.let { g ->
                            Text(
                                text = g.label.uppercase(),
                                color = if (g == EndgameGoal.WIN) EmeraldBright else SkySecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            )
                        }
                        if (isCompleted) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = EmeraldBright, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(config.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(config.subtitle, color = TextSecondary, fontSize = 11.sp)
                }
                IconButton(onClick = { orientationWhite = !orientationWhite }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SwapVert, contentDescription = "Flip board", tint = TextSecondary)
                }
            }

            // Strength Selector Row (Adjustable Elo)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ENGINE STRENGTH", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text(activeEngineName, color = EmeraldBright, fontSize = 10.sp, fontFamily = JetBrainsMono)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SparringStrength.entries.forEach { level ->
                        val selected = strength == level
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) EmeraldContainer else SlateSurface)
                                .border(
                                    1.dp,
                                    if (selected) EmeraldPrimary.copy(alpha = 0.6f) else SlateBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { strength = level }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("sparring_elo_${level.name.lowercase()}")
                        ) {
                            Text(
                                text = level.label,
                                color = if (selected) EmeraldOnContainer else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Interactive Board
            InteractiveChessBoard(
                fen = currentFen,
                orientationWhite = orientationWhite,
                theme = boardTheme,
                lastMove = lastMoveHighlight,
                moveBadge = null,
                bestMoveUci = hintUci,
                secondMoveUci = null,
                showArrows = hintUci != null,
                onMove = { from, to, promo ->
                    if (engineThinking || isGameOver || !isPlayerTurn) return@InteractiveChessBoard false
                    val fromIdx = algebraicToSquareIndex(from)
                    val toIdx = algebraicToSquareIndex(to)
                    val promoType = promo?.let { PieceType.fromChar(it) }
                    val legal = currentPos.generateLegalMoves()
                    val mv = legal.firstOrNull {
                        it.from == fromIdx && it.to == toIdx && (promoType == null || it.promotion == promoType)
                    } ?: return@InteractiveChessBoard false

                    val after = currentPos.applyMove(mv)
                    fenHistory = fenHistory + after.toFen()
                    uciHistory = uciHistory + mv.uci
                    lastMoveHighlight = BoardMoveHighlight(mv.fromAlgebraic, mv.toAlgebraic)
                    hintUci = null
                    statusBanner = null
                    ChessSoundPlayer.play(
                        when {
                            after.isCheckmate() || after.isDraw() -> ChessSoundType.GAME_END
                            after.isInCheck() -> ChessSoundType.CHECK
                            mv.captured != null -> ChessSoundType.CAPTURE
                            mv.isCastleKing || mv.isCastleQueen -> ChessSoundType.CASTLE
                            else -> ChessSoundType.MOVE
                        },
                        soundEnabled
                    )
                    true
                }
            )

            // Status bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (statusBanner != null) EmeraldContainer else SlateSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (statusBanner != null) EmeraldPrimary.copy(alpha = 0.5f) else SlateBorder,
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (engineThinking || hintLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldBright)
                    } else if (statusBanner != null) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = statusBanner ?: when {
                            engineThinking -> "${strength.label} is thinking..."
                            hintLoading -> "Calculating best hint..."
                            else -> "Your move (${if (config.playerIsWhite) "White" else "Black"}) · Move ${(uciHistory.size / 2) + 1}"
                        },
                        color = if (statusBanner != null) EmeraldOnContainer else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Controls: Hint, Undo, Reset, Open in Analyzer
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (hintLoading || engineThinking || isGameOver) return@OutlinedButton
                        scope.launch {
                            hintLoading = true
                            hintUci = onComputeHintMove(currentFen)
                            hintLoading = false
                        }
                    },
                    enabled = !engineThinking && !isGameOver && isPlayerTurn,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sparring_hint")
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hint", color = TextPrimary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        if (engineThinking || fenHistory.size <= 1) return@OutlinedButton
                        // Step back 2 plies (player + engine reply) if possible, else 1 ply
                        val dropCount = if (fenHistory.size >= 3 && isPlayerTurn) 2 else 1
                        fenHistory = fenHistory.dropLast(dropCount)
                        uciHistory = uciHistory.dropLast(dropCount)
                        lastMoveHighlight = null
                        hintUci = null
                        statusBanner = null
                    },
                    enabled = !engineThinking && fenHistory.size > 1,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sparring_undo")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo", color = TextPrimary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { resetSparring() },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sparring_reset")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", color = TextPrimary, fontSize = 12.sp)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onOpenInAnalyzer(config.title, config.initialFen, uciHistory, config.playerIsWhite)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sparring_open_analyzer")
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open in Stockfish Analyzer", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Key Idea & Endgame Checklist
            config.keyIdea?.let { idea ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateSurface,
                    modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("KEY TECHNIQUE", color = EmeraldBright, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        Text(idea, color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }
            if (config.checklist.isNotEmpty()) {
                StudyBulletCard(
                    title = "WINNING / DEFENSIVE CHECKLIST",
                    accent = SkySecondary,
                    items = config.checklist
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
