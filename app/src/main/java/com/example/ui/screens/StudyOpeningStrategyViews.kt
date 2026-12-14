package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ChessSoundPlayer
import com.example.audio.ChessSoundType
import com.example.chess.ChessPosition
import com.example.chess.PieceType
import com.example.chess.STANDARD_START_FEN
import com.example.chess.algebraicToSquareIndex
import com.example.model.BoardThemeId
import com.example.model.LichessExplorerResult
import com.example.model.OpeningLine
import com.example.model.OpeningSide
import com.example.model.StrategyLesson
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
import com.example.ui.theme.SlateBorderStrong
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceDeep
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal data class BuiltLinePly(
    val plyIndex: Int,
    val uci: String,
    val san: String,
    val from: String,
    val to: String,
    val fenAfter: String,
    val isCapture: Boolean,
    val isCheck: Boolean,
    val isCastle: Boolean
)

internal fun buildLinePlies(startFen: String, uciMoves: List<String>): List<BuiltLinePly> {
    var pos = try {
        ChessPosition.fromFen(startFen)
    } catch (_: Exception) {
        ChessPosition.startPosition()
    }
    val out = mutableListOf<BuiltLinePly>()
    uciMoves.forEachIndexed { idx, uci ->
        val legal = pos.generateLegalMoves()
        val move = pos.findMoveByUci(uci) ?: return out
        val san = pos.formatSan(move, legal)
        val next = pos.applyMove(move)
        out.add(
            BuiltLinePly(
                plyIndex = idx + 1,
                uci = move.uci,
                san = san,
                from = move.fromAlgebraic,
                to = move.toAlgebraic,
                fenAfter = next.toFen(),
                isCapture = move.captured != null,
                isCheck = next.isInCheck(),
                isCastle = move.isCastleKing || move.isCastleQueen
            )
        )
        pos = next
    }
    return out
}

@Composable
fun OpeningStudioView(
    opening: OpeningLine,
    boardTheme: BoardThemeId,
    soundEnabled: Boolean,
    isOnline: Boolean,
    isDrilled: Boolean,
    onBack: () -> Unit,
    onMarkStudied: (String) -> Unit,
    onMarkDrilled: (String) -> Unit,
    onFetchExplorer: suspend (String, Boolean) -> Result<LichessExplorerResult>,
    onOpenInAnalyzer: (title: String, initialFen: String, uciMoves: List<String>, orientationWhite: Boolean) -> Unit,
    onSparFromPosition: (title: String, subtitle: String, fen: String, playerIsWhite: Boolean, plans: List<String>) -> Unit
) {
    val linePlies = remember(opening.id) { buildLinePlies(STANDARD_START_FEN, opening.uciMoves) }
    val playerIsWhite = opening.side == OpeningSide.WHITE
    var orientationWhite by remember(opening.id) { mutableStateOf(playerIsWhite) }

    // 0 = Study mode, 1 = Drill mode
    var drillMode by remember(opening.id) { mutableStateOf(false) }
    var currentPly by remember(opening.id) { mutableIntStateOf(0) }
    var drillMistakes by remember(opening.id) { mutableIntStateOf(0) }
    var drillFeedback by remember(opening.id) { mutableStateOf<String?>(null) }
    var drillHintUci by remember(opening.id) { mutableStateOf<String?>(null) }
    var drillCompleted by remember(opening.id) { mutableStateOf(false) }

    // Lichess Explorer state
    var explorerMasters by remember { mutableStateOf(true) }
    var explorerLoading by remember { mutableStateOf(false) }
    var explorerResult by remember { mutableStateOf<LichessExplorerResult?>(null) }
    var explorerError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val currentFen = if (currentPly <= 0) STANDARD_START_FEN else linePlies.getOrNull(currentPly - 1)?.fenAfter ?: STANDARD_START_FEN
    val lastMoveHighlight = linePlies.getOrNull(currentPly - 1)?.let { BoardMoveHighlight(it.from, it.to) }

    LaunchedEffect(opening.id) {
        onMarkStudied(opening.id)
    }

    // Auto-play opponent's book moves in Drill Mode
    LaunchedEffect(drillMode, currentPly, opening.id) {
        if (!drillMode || drillCompleted) return@LaunchedEffect
        if (currentPly >= linePlies.size) {
            drillCompleted = true
            onMarkDrilled(opening.id)
            ChessSoundPlayer.play(ChessSoundType.GAME_END, soundEnabled)
            return@LaunchedEffect
        }
        val nextMoveIsWhite = (currentPly % 2 == 0)
        val isPlayerTurn = nextMoveIsWhite == playerIsWhite
        if (!isPlayerTurn) {
            delay(420)
            val oppPly = linePlies[currentPly]
            currentPly += 1
            drillHintUci = null
            ChessSoundPlayer.play(
                when {
                    oppPly.isCheck -> ChessSoundType.CHECK
                    oppPly.isCapture -> ChessSoundType.CAPTURE
                    oppPly.isCastle -> ChessSoundType.CASTLE
                    else -> ChessSoundType.MOVE
                },
                soundEnabled
            )
        }
    }

    // Fetch Lichess Opening Explorer stats for current FEN when in Study Mode & online
    LaunchedEffect(currentFen, explorerMasters, isOnline, drillMode) {
        if (drillMode || !isOnline) return@LaunchedEffect
        explorerLoading = true
        explorerError = null
        delay(220)
        val res = onFetchExplorer(currentFen, explorerMasters)
        explorerLoading = false
        res.onSuccess { explorerResult = it }
            .onFailure { explorerError = it.message ?: "Explorer unavailable" }
    }

    fun startDrill() {
        drillMode = true
        currentPly = 0
        drillMistakes = 0
        drillFeedback = null
        drillHintUci = null
        drillCompleted = false
        orientationWhite = playerIsWhite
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
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("opening_studio_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Study Hub", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = opening.eco,
                            color = EmeraldBright,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(EmeraldContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "${opening.side.label} · ${opening.difficulty}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        if (isDrilled) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Drilled", tint = EmeraldBright, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = "${opening.name}: ${opening.variation}",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { orientationWhite = !orientationWhite },
                    modifier = Modifier.size(48.dp).testTag("opening_flip_board")
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = "Flip board", tint = TextSecondary)
                }
            }

            // Mode toggle: Study vs Interactive Drill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SlateSurface)
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModePill(
                    label = "Study & Explorer",
                    selected = !drillMode,
                    modifier = Modifier.weight(1f).testTag("opening_mode_study"),
                    onClick = {
                        drillMode = false
                        drillHintUci = null
                        drillFeedback = null
                    }
                )
                ModePill(
                    label = "Interactive Drill",
                    selected = drillMode,
                    modifier = Modifier.weight(1f).testTag("opening_mode_drill"),
                    onClick = { startDrill() }
                )
            }

            // Interactive Board
            InteractiveChessBoard(
                fen = currentFen,
                orientationWhite = orientationWhite,
                theme = boardTheme,
                lastMove = lastMoveHighlight,
                moveBadge = null,
                bestMoveUci = if (drillMode) drillHintUci else linePlies.getOrNull(currentPly)?.uci,
                secondMoveUci = null,
                showArrows = (drillMode && drillHintUci != null) || (!drillMode && currentPly < linePlies.size),
                onMove = { from, to, promo ->
                    if (!drillMode) {
                        val expected = linePlies.getOrNull(currentPly)
                        if (expected != null && expected.uci.startsWith("$from$to")) {
                            currentPly += 1
                            ChessSoundPlayer.play(
                                if (expected.isCapture) ChessSoundType.CAPTURE else ChessSoundType.MOVE,
                                soundEnabled
                            )
                            true
                        } else {
                            false
                        }
                    } else {
                        if (drillCompleted || currentPly >= linePlies.size) return@InteractiveChessBoard false
                        val nextMoveIsWhite = (currentPly % 2 == 0)
                        if (nextMoveIsWhite != playerIsWhite) return@InteractiveChessBoard false
                        val expected = linePlies[currentPly]
                        val attempted = "$from$to${promo?.lowercaseChar() ?: ""}"
                        val matches = expected.uci == attempted ||
                            (expected.uci.length == 4 && expected.uci == "$from$to")
                        if (matches) {
                            currentPly += 1
                            drillHintUci = null
                            drillFeedback = "Correct! ${expected.san} is the main book move."
                            ChessSoundPlayer.play(
                                when {
                                    expected.isCheck -> ChessSoundType.CHECK
                                    expected.isCapture -> ChessSoundType.CAPTURE
                                    expected.isCastle -> ChessSoundType.CASTLE
                                    else -> ChessSoundType.MOVE
                                },
                                soundEnabled
                            )
                            true
                        } else {
                            drillMistakes += 1
                            drillFeedback = "Not the repertoire line — try again or tap Hint."
                            ChessSoundPlayer.play(ChessSoundType.ILLEGAL, soundEnabled)
                            false
                        }
                    }
                }
            )

            // Playback controls (Study) or Drill bar (Drill)
            if (!drillMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateSurface)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { currentPly = 0 }, enabled = currentPly > 0, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.FirstPage, contentDescription = "Start", tint = if (currentPly > 0) TextPrimary else TextMuted)
                    }
                    IconButton(onClick = { if (currentPly > 0) currentPly-- }, enabled = currentPly > 0, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous", tint = if (currentPly > 0) TextPrimary else TextMuted)
                    }
                    Text(
                        text = "Move $currentPly / ${linePlies.size}",
                        color = TextPrimary,
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { if (currentPly < linePlies.size) currentPly++ }, enabled = currentPly < linePlies.size, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next", tint = if (currentPly < linePlies.size) TextPrimary else TextMuted)
                    }
                    IconButton(onClick = { currentPly = linePlies.size }, enabled = currentPly < linePlies.size, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.LastPage, contentDescription = "End", tint = if (currentPly < linePlies.size) TextPrimary else TextMuted)
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (drillCompleted) EmeraldContainer else SlateSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (drillCompleted) EmeraldPrimary.copy(alpha = 0.5f) else SlateBorder,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (drillCompleted) "Line Mastered!" else "Play ${opening.side.label}'s book moves ($currentPly/${linePlies.size})",
                                color = if (drillCompleted) EmeraldOnContainer else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Mistakes: $drillMistakes",
                                color = if (drillMistakes == 0) EmeraldBright else AmberWarning,
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp
                            )
                        }
                        drillFeedback?.let { fb ->
                            Text(text = fb, color = TextSecondary, fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    linePlies.getOrNull(currentPly)?.let { next ->
                                        drillHintUci = next.uci
                                        drillFeedback = "Hint: Play ${next.san}"
                                    }
                                },
                                enabled = !drillCompleted && currentPly < linePlies.size,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("opening_drill_hint")
                            ) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp), tint = AmberWarning)
                                Spacer(Modifier.width(6.dp))
                                Text("Hint", color = TextPrimary, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { startDrill() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("opening_drill_restart")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                                Spacer(Modifier.width(6.dp))
                                Text("Restart", color = TextPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Coaching Note Card for current ply
            val noteText = opening.moveNotes[currentPly] ?: if (currentPly == 0) opening.summary else {
                val p = linePlies.getOrNull(currentPly - 1)
                "After ${p?.san ?: "this move"}: ${opening.summary}"
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateSurface,
                modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (currentPly == 0) "OVERVIEW" else "MOVE $currentPly COACHING NOTE",
                        color = EmeraldBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(text = noteText, color = TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }

            // Action handoffs: Open in Stockfish Analyzer + Spar vs Stockfish
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onOpenInAnalyzer(
                            "${opening.name}: ${opening.variation}",
                            STANDARD_START_FEN,
                            opening.uciMoves.take(if (currentPly > 0) currentPly else opening.uciMoves.size),
                            playerIsWhite
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("opening_open_analyzer")
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stockfish Lab", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        val sparFen = linePlies.lastOrNull()?.fenAfter ?: currentFen
                        onSparFromPosition(
                            "Spar: ${opening.name}",
                            "${opening.variation} · Play as ${opening.side.label}",
                            sparFen,
                            playerIsWhite,
                            opening.keyPlans
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("opening_spar_stockfish")
                ) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp), tint = SkySecondary)
                    Spacer(Modifier.width(6.dp))
                    Text("Spar vs Engine", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Key Strategic Plans & Common Traps (Study Mode)
            if (!drillMode) {
                StudyBulletCard(
                    title = "STRATEGIC PLANS",
                    accent = EmeraldBright,
                    items = opening.keyPlans
                )
                StudyBulletCard(
                    title = "COMMON TRAPS & PITFALLS",
                    accent = AmberWarning,
                    items = opening.commonTraps,
                    warningIcon = true
                )

                // Live Lichess Opening Explorer Card
                LichessExplorerCard(
                    isOnline = isOnline,
                    masters = explorerMasters,
                    loading = explorerLoading,
                    result = explorerResult,
                    error = explorerError,
                    onToggleDatabase = { useMasters -> explorerMasters = useMasters },
                    onTapMove = { uci ->
                        val nextExpected = linePlies.getOrNull(currentPly)
                        if (nextExpected != null && nextExpected.uci == uci) {
                            currentPly += 1
                        } else {
                            scope.launch {
                                onOpenInAnalyzer(
                                    "${opening.name} (Explorer)",
                                    STANDARD_START_FEN,
                                    opening.uciMoves.take(currentPly) + uci,
                                    playerIsWhite
                                )
                            }
                        }
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LichessExplorerCard(
    isOnline: Boolean,
    masters: Boolean,
    loading: Boolean,
    result: LichessExplorerResult?,
    error: String?,
    onToggleDatabase: (Boolean) -> Unit,
    onTapMove: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateSurface,
        modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (isOnline) Icons.Default.Public else Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = if (isOnline) SkySecondary else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "OPENING EXPLORER",
                        color = SkySecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SmallToggleChip("Masters", masters) { onToggleDatabase(true) }
                    SmallToggleChip("Lichess", !masters) { onToggleDatabase(false) }
                }
            }

            if (!isOnline) {
                Text(
                    text = "Offline — connect to view real Master & Lichess win-rate statistics for this position.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            } else if (loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SkySecondary)
                    Text("Loading opening statistics...", color = TextSecondary, fontSize = 12.sp)
                }
            } else if (error != null) {
                Text(text = error, color = TextSecondary, fontSize = 12.sp)
            } else if (result != null && result.moves.isNotEmpty()) {
                result.openingName?.let { name ->
                    Text(
                        text = "${result.openingEco ?: ""} $name · ${formatGameCount(result.totalGames)} games",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                result.moves.take(5).forEach { mv ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SlateSurfaceDeep)
                            .clickable { onTapMove(mv.uci) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = mv.san,
                            color = TextPrimary,
                            fontFamily = JetBrainsMono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(52.dp)
                        )
                        Text(
                            text = formatGameCount(mv.totalGames),
                            color = TextMuted,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            modifier = Modifier.width(46.dp)
                        )
                        // White / Draw / Black stacked bar
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(SlateSurfaceHigh)
                        ) {
                            if (mv.whitePct > 0.01f) {
                                Box(Modifier.weight(mv.whitePct).fillMaxSize().background(Color(0xFFE2E8F0)))
                            }
                            if (mv.drawPct > 0.01f) {
                                Box(Modifier.weight(mv.drawPct).fillMaxSize().background(Color(0xFF64748B)))
                            }
                            if (mv.blackPct > 0.01f) {
                                Box(Modifier.weight(mv.blackPct).fillMaxSize().background(Color(0xFF1E293B)))
                            }
                        }
                        Text(
                            text = "${(mv.whitePct * 100).toInt()}%",
                            color = TextSecondary,
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp
                        )
                    }
                }
            } else {
                Text("No master games recorded from this exact move order.", color = TextMuted, fontSize = 12.sp)
            }
        }
    }
}

private fun formatGameCount(n: Long): String = when {
    n >= 1_000_000 -> String.format("%.1fM", n / 1_000_000.0)
    n >= 1_000 -> String.format("%.1fk", n / 1_000.0)
    else -> n.toString()
}

@Composable
fun StrategyStudioView(
    lesson: StrategyLesson,
    boardTheme: BoardThemeId,
    soundEnabled: Boolean,
    isCompleted: Boolean,
    onBack: () -> Unit,
    onMarkCompleted: (String) -> Unit,
    onOpenInAnalyzer: (title: String, initialFen: String, uciMoves: List<String>, orientationWhite: Boolean) -> Unit,
    onSparFromPosition: (title: String, subtitle: String, fen: String, playerIsWhite: Boolean, checklist: List<String>) -> Unit
) {
    val plies = remember(lesson.id) { buildLinePlies(lesson.fen, lesson.demonstrationUci) }
    var step by remember(lesson.id) { mutableIntStateOf(0) }
    var autoPlay by remember(lesson.id) { mutableStateOf(false) }
    var orientationWhite by remember(lesson.id) { mutableStateOf(lesson.orientationWhite) }

    val currentFen = if (step <= 0) lesson.fen else plies.getOrNull(step - 1)?.fenAfter ?: lesson.fen
    val lastMove = plies.getOrNull(step - 1)?.let { BoardMoveHighlight(it.from, it.to) }
    val currentNote = lesson.stepNotes.getOrNull(step) ?: lesson.stepNotes.lastOrNull() ?: lesson.subtitle

    LaunchedEffect(step, lesson.id) {
        if (step >= plies.size && plies.isNotEmpty()) {
            onMarkCompleted(lesson.id)
        }
    }

    LaunchedEffect(autoPlay, step) {
        if (!autoPlay) return@LaunchedEffect
        if (step >= plies.size) {
            autoPlay = false
            return@LaunchedEffect
        }
        delay(1350)
        val next = plies[step]
        step += 1
        ChessSoundPlayer.play(if (next.isCapture) ChessSoundType.CAPTURE else ChessSoundType.MOVE, soundEnabled)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("strategy_studio_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(lesson.topic.uppercase(), color = SkySecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                        if (isCompleted) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = EmeraldBright, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(lesson.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { orientationWhite = !orientationWhite }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SwapVert, contentDescription = "Flip board", tint = TextSecondary)
                }
            }

            InteractiveChessBoard(
                fen = currentFen,
                orientationWhite = orientationWhite,
                theme = boardTheme,
                lastMove = lastMove,
                moveBadge = null,
                bestMoveUci = plies.getOrNull(step)?.uci,
                secondMoveUci = null,
                showArrows = step < plies.size,
                onMove = { from, to, _ ->
                    val next = plies.getOrNull(step)
                    if (next != null && next.uci.startsWith("$from$to")) {
                        autoPlay = false
                        step += 1
                        ChessSoundPlayer.play(if (next.isCapture) ChessSoundType.CAPTURE else ChessSoundType.MOVE, soundEnabled)
                        true
                    } else false
                }
            )

            // Playback controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SlateSurface)
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { autoPlay = false; step = 0 }, enabled = step > 0, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.FirstPage, contentDescription = "Reset", tint = if (step > 0) TextPrimary else TextMuted)
                }
                IconButton(onClick = { autoPlay = false; if (step > 0) step-- }, enabled = step > 0, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev", tint = if (step > 0) TextPrimary else TextMuted)
                }
                IconButton(
                    onClick = {
                        if (step >= plies.size) step = 0
                        autoPlay = !autoPlay
                    },
                    modifier = Modifier.size(48.dp).testTag("strategy_autoplay")
                ) {
                    Icon(
                        imageVector = if (autoPlay) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (autoPlay) "Pause" else "Auto-play",
                        tint = EmeraldBright
                    )
                }
                IconButton(onClick = { autoPlay = false; if (step < plies.size) step++ }, enabled = step < plies.size, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next", tint = if (step < plies.size) TextPrimary else TextMuted)
                }
                Text(
                    text = "$step/${plies.size}",
                    color = TextSecondary,
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            // Commentary card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateSurface,
                modifier = Modifier.fillMaxWidth().border(1.dp, EmeraldPrimary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val moveLabel = plies.getOrNull(step - 1)?.san?.let { "STEP $step · $it" } ?: "STARTING CONCEPT"
                    Text(moveLabel, color = EmeraldBright, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text(currentNote, color = TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }

            // Action handoffs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onOpenInAnalyzer(lesson.title, lesson.fen, lesson.demonstrationUci, lesson.orientationWhite)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("strategy_open_analyzer")
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stockfish Lab", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        onSparFromPosition(
                            "Practice: ${lesson.title}",
                            lesson.subtitle,
                            lesson.fen,
                            lesson.orientationWhite,
                            lesson.takeaways
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("strategy_spar")
                ) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp), tint = SkySecondary)
                    Spacer(Modifier.width(6.dp))
                    Text("Practice vs Engine", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            StudyBulletCard(
                title = "GRANDMASTER TAKEAWAYS",
                accent = SkySecondary,
                items = lesson.takeaways
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun ModePill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) EmeraldContainer else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) EmeraldPrimary.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) EmeraldOnContainer else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
internal fun SmallToggleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) EmeraldContainer else SlateSurfaceDeep)
            .border(1.dp, if (selected) EmeraldPrimary.copy(alpha = 0.5f) else SlateBorder, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) EmeraldBright else TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun StudyBulletCard(
    title: String,
    accent: Color,
    items: List<String>,
    warningIcon: Boolean = false
) {
    if (items.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateSurface,
        modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (warningIcon) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                }
                Text(title, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }
            items.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(text = item, color = TextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}
