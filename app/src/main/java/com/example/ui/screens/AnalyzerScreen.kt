package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.ChessPosition
import com.example.chess.computeMaterialDelta
import com.example.chess.formatEvalScore
import com.example.model.EngineModelTier
import com.example.model.PlyEvaluation
import com.example.ui.components.BadgeSize
import com.example.ui.components.BoardMoveBadge
import com.example.ui.components.BoardMoveHighlight
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.GameReviewPanel
import com.example.ui.components.HorizontalEvalBar
import com.example.ui.components.InteractiveChessBoard
import com.example.ui.components.VerticalEvalBar
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateBorderStrong
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceDeep
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.KnightLabUiState
import kotlinx.coroutines.delay

@Composable
fun AnalyzerScreen(
    state: KnightLabUiState,
    onSelectPly: (Int) -> Unit,
    onToggleAutoPlay: () -> Unit,
    onMakeMove: (String, String, Char?) -> Boolean,
    onPlayUciMove: (String) -> Unit,
    onFlipBoard: () -> Unit,
    onResetBoard: () -> Unit,
    onToggleAutoAnalyze: () -> Unit,
    onSwitchEngineTier: (EngineModelTier) -> Unit,
    onDeepenPosition: () -> Unit,
    onRunFullReview: () -> Unit,
    onCancelFullReview: () -> Unit,
    onTryBestMoveFromPrevious: (Int, String) -> Unit,
    onSaveToLibrary: () -> Unit,
    onExportPgn: (filename: String, pgn: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentFen = state.currentFen
    val primaryLine = state.engineSnapshot?.lines?.firstOrNull()
    val secondLine = state.engineSnapshot?.lines?.getOrNull(1)
    val matchingSnap = state.engineSnapshot?.takeIf { it.fen == currentFen }

    val activeEvalCp = if (matchingSnap != null && primaryLine != null) {
        primaryLine.scoreCp
    } else {
        state.evalHistory.getOrNull(state.currentPly)?.evalCp
    }
    val activeEvalMate = if (matchingSnap != null && primaryLine != null) {
        primaryLine.scoreMate
    } else {
        state.evalHistory.getOrNull(state.currentPly)?.evalMate
    }

    val lastMove = remember(state.currentPly, state.plies) {
        if (state.currentPly > 0) {
            state.plies.getOrNull(state.currentPly - 1)?.let { BoardMoveHighlight(it.from, it.to) }
        } else null
    }

    val activeMoveBadge = remember(state.currentPly, lastMove, state.evalHistory) {
        if (state.currentPly <= 0 || lastMove == null) return@remember null
        val cls = state.evalHistory.firstOrNull { it.ply == state.currentPly }?.classification ?: return@remember null
        BoardMoveBadge(lastMove.to, cls)
    }

    val positionStatus = remember(currentFen) {
        try {
            ChessPosition.fromFen(currentFen).positionStatusText()
        } catch (_: Exception) {
            "Invalid position"
        }
    }

    val materialDelta = remember(currentFen) { computeMaterialDelta(currentFen) }
    val topName = if (state.orientationWhite) state.headers.black else state.headers.white
    val topElo = if (state.orientationWhite) state.headers.blackElo else state.headers.whiteElo
    val topAdv = if (state.orientationWhite) (if (materialDelta < 0) -materialDelta else 0) else (if (materialDelta > 0) materialDelta else 0)

    val bottomName = if (state.orientationWhite) state.headers.white else state.headers.black
    val bottomElo = if (state.orientationWhite) state.headers.whiteElo else state.headers.blackElo
    val bottomAdv = if (state.orientationWhite) (if (materialDelta > 0) materialDelta else 0) else (if (materialDelta < 0) -materialDelta else 0)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 780.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                BoardColumnSection(
                    state = state,
                    topName = topName,
                    topElo = topElo,
                    topAdv = topAdv,
                    bottomName = bottomName,
                    bottomElo = bottomElo,
                    bottomAdv = bottomAdv,
                    positionStatus = positionStatus,
                    activeEvalCp = activeEvalCp,
                    activeEvalMate = activeEvalMate,
                    lastMove = lastMove,
                    activeMoveBadge = activeMoveBadge,
                    bestMoveUci = if (matchingSnap != null) primaryLine?.pvUci?.firstOrNull() else null,
                    secondMoveUci = if (matchingSnap != null) secondLine?.pvUci?.firstOrNull() else null,
                    useVerticalEvalBar = true,
                    onSelectPly = onSelectPly,
                    onToggleAutoPlay = onToggleAutoPlay,
                    onMakeMove = onMakeMove,
                    onFlipBoard = onFlipBoard,
                    onResetBoard = onResetBoard,
                    modifier = Modifier.weight(1.05f)
                )
                WorkbenchColumnSection(
                    state = state,
                    activeEvalCp = activeEvalCp,
                    activeEvalMate = activeEvalMate,
                    onPlayUciMove = onPlayUciMove,
                    onToggleAutoAnalyze = onToggleAutoAnalyze,
                    onSwitchEngineTier = onSwitchEngineTier,
                    onDeepenPosition = onDeepenPosition,
                    onRunFullReview = onRunFullReview,
                    onCancelFullReview = onCancelFullReview,
                    onSelectPly = onSelectPly,
                    onTryBestMoveFromPrevious = onTryBestMoveFromPrevious,
                    onSaveToLibrary = onSaveToLibrary,
                    onExportPgn = onExportPgn,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BoardColumnSection(
                    state = state,
                    topName = topName,
                    topElo = topElo,
                    topAdv = topAdv,
                    bottomName = bottomName,
                    bottomElo = bottomElo,
                    bottomAdv = bottomAdv,
                    positionStatus = positionStatus,
                    activeEvalCp = activeEvalCp,
                    activeEvalMate = activeEvalMate,
                    lastMove = lastMove,
                    activeMoveBadge = activeMoveBadge,
                    bestMoveUci = if (matchingSnap != null) primaryLine?.pvUci?.firstOrNull() else null,
                    secondMoveUci = if (matchingSnap != null) secondLine?.pvUci?.firstOrNull() else null,
                    useVerticalEvalBar = false,
                    onSelectPly = onSelectPly,
                    onToggleAutoPlay = onToggleAutoPlay,
                    onMakeMove = onMakeMove,
                    onFlipBoard = onFlipBoard,
                    onResetBoard = onResetBoard
                )
                WorkbenchColumnSection(
                    state = state,
                    activeEvalCp = activeEvalCp,
                    activeEvalMate = activeEvalMate,
                    onPlayUciMove = onPlayUciMove,
                    onToggleAutoAnalyze = onToggleAutoAnalyze,
                    onSwitchEngineTier = onSwitchEngineTier,
                    onDeepenPosition = onDeepenPosition,
                    onRunFullReview = onRunFullReview,
                    onCancelFullReview = onCancelFullReview,
                    onSelectPly = onSelectPly,
                    onTryBestMoveFromPrevious = onTryBestMoveFromPrevious,
                    onSaveToLibrary = onSaveToLibrary,
                    onExportPgn = onExportPgn
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BoardColumnSection(
    state: KnightLabUiState,
    topName: String,
    topElo: String?,
    topAdv: Int,
    bottomName: String,
    bottomElo: String?,
    bottomAdv: Int,
    positionStatus: String,
    activeEvalCp: Int?,
    activeEvalMate: Int?,
    lastMove: BoardMoveHighlight?,
    activeMoveBadge: BoardMoveBadge?,
    bestMoveUci: String?,
    secondMoveUci: String?,
    useVerticalEvalBar: Boolean,
    onSelectPly: (Int) -> Unit,
    onToggleAutoPlay: () -> Unit,
    onMakeMove: (String, String, Char?) -> Boolean,
    onFlipBoard: () -> Unit,
    onResetBoard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Player Row
        PlayerRow(
            name = topName,
            elo = topElo,
            materialAdv = topAdv,
            trailingText = positionStatus
        )

        if (!useVerticalEvalBar) {
            HorizontalEvalBar(
                scoreCp = activeEvalCp,
                scoreMate = activeEvalMate,
                orientationWhite = state.orientationWhite
            )
            InteractiveChessBoard(
                fen = state.currentFen,
                orientationWhite = state.orientationWhite,
                theme = state.settings.boardTheme,
                lastMove = lastMove,
                moveBadge = activeMoveBadge,
                bestMoveUci = bestMoveUci,
                secondMoveUci = secondMoveUci,
                showArrows = state.settings.showArrows && state.settings.autoAnalyze,
                onMove = onMakeMove
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val boardSize = (maxWidth - 38.dp).coerceAtMost(540.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerticalEvalBar(
                        scoreCp = activeEvalCp,
                        scoreMate = activeEvalMate,
                        orientationWhite = state.orientationWhite,
                        modifier = Modifier.height(boardSize)
                    )
                    InteractiveChessBoard(
                        fen = state.currentFen,
                        orientationWhite = state.orientationWhite,
                        theme = state.settings.boardTheme,
                        lastMove = lastMove,
                        moveBadge = activeMoveBadge,
                        bestMoveUci = bestMoveUci,
                        secondMoveUci = secondMoveUci,
                        showArrows = state.settings.showArrows && state.settings.autoAnalyze,
                        onMove = onMakeMove,
                        modifier = Modifier.size(boardSize)
                    )
                }
            }
        }

        // Bottom Player Row
        PlayerRow(
            name = bottomName,
            elo = bottomElo,
            materialAdv = bottomAdv,
            trailingText = state.headers.opening
        )

        // Thumb-Zone Move Transport Bar (7 buttons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SlateSurface)
                .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val canBack = state.currentPly > 0
            val canFwd = state.currentPly < state.plies.size

            IconButton(
                onClick = { onSelectPly(0) },
                enabled = canBack,
                modifier = Modifier.size(48.dp).testTag("btn_first_move")
            ) {
                Icon(Icons.Default.FirstPage, contentDescription = "First move", tint = if (canBack) TextPrimary else TextMuted)
            }
            IconButton(
                onClick = { onSelectPly((state.currentPly - 1).coerceAtLeast(0)) },
                enabled = canBack,
                modifier = Modifier.size(48.dp).testTag("btn_prev_move")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous move", tint = if (canBack) TextPrimary else TextMuted)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (state.isAutoPlaying) EmeraldPrimary else Color.Transparent)
                    .clickable(enabled = state.plies.isNotEmpty()) { onToggleAutoPlay() }
                    .testTag("btn_autoplay"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isAutoPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (state.isAutoPlaying) "Pause replay" else "Auto-play moves",
                    tint = when {
                        state.plies.isEmpty() -> TextMuted
                        state.isAutoPlaying -> EmeraldOnPrimary
                        else -> TextPrimary
                    }
                )
            }
            IconButton(
                onClick = { onSelectPly((state.currentPly + 1).coerceAtMost(state.plies.size)) },
                enabled = canFwd,
                modifier = Modifier.size(48.dp).testTag("btn_next_move")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next move", tint = if (canFwd) TextPrimary else TextMuted)
            }
            IconButton(
                onClick = { onSelectPly(state.plies.size) },
                enabled = canFwd,
                modifier = Modifier.size(48.dp).testTag("btn_last_move")
            ) {
                Icon(Icons.Default.LastPage, contentDescription = "Last move", tint = if (canFwd) TextPrimary else TextMuted)
            }
            IconButton(
                onClick = onFlipBoard,
                modifier = Modifier.size(48.dp).testTag("btn_flip_board")
            ) {
                Icon(Icons.Default.SwapVert, contentDescription = "Flip board", tint = TextSecondary)
            }
            IconButton(
                onClick = onResetBoard,
                modifier = Modifier.size(48.dp).testTag("btn_reset_board")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "New analysis board", tint = TextSecondary)
            }
        }
    }
}

@Composable
private fun PlayerRow(
    name: String,
    elo: String?,
    materialAdv: Int,
    trailingText: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = name,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!elo.isNullOrBlank() && elo != "—") {
                Text(
                    text = elo,
                    color = TextSecondary,
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp
                )
            }
            if (materialAdv > 0) {
                Text(
                    text = "+$materialAdv",
                    color = EmeraldBright,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                color = TextSecondary,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkbenchColumnSection(
    state: KnightLabUiState,
    activeEvalCp: Int?,
    activeEvalMate: Int?,
    onPlayUciMove: (String) -> Unit,
    onToggleAutoAnalyze: () -> Unit,
    onSwitchEngineTier: (EngineModelTier) -> Unit,
    onDeepenPosition: () -> Unit,
    onRunFullReview: () -> Unit,
    onCancelFullReview: () -> Unit,
    onSelectPly: (Int) -> Unit,
    onTryBestMoveFromPrevious: (Int, String) -> Unit,
    onSaveToLibrary: () -> Unit,
    onExportPgn: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var copiedType by remember { mutableStateOf<String?>(null) }
    var justSaved by remember { mutableStateOf(false) }
    var engineMenuExpanded by remember { mutableStateOf(false) }
    var showFull95Warning by remember { mutableStateOf(false) }

    if (showFull95Warning) {
        val isLowEnd = state.deviceProfile?.isLowEnd == true || state.settings.powerMode == com.example.model.PowerMode.ECO
        FullStockfishWarningDialog(
            isAlreadyDownloaded = state.installedBundles.containsKey(EngineModelTier.FULL),
            isLowEnd = isLowEnd,
            deviceSummary = state.deviceProfile?.summaryText(),
            onConfirm = {
                showFull95Warning = false
                onSwitchEngineTier(EngineModelTier.FULL)
            },
            onDismiss = { showFull95Warning = false }
        )
    }

    LaunchedEffect(copiedType) {
        if (copiedType != null) {
            delay(1600)
            copiedType = null
        }
    }
    LaunchedEffect(justSaved) {
        if (justSaved) {
            delay(1800)
            justSaved = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Engine Principal Variations Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SlateSurface)
                .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val engineTitle = state.engineSnapshot?.engineName ?: when (state.settings.engineTier) {
                            EngineModelTier.FULL -> "Stockfish 19 Full (95MB)"
                            EngineModelTier.LITE -> "Stockfish 19 Lite"
                            EngineModelTier.NATIVE -> "KnightLab Native"
                        }
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { engineMenuExpanded = true }
                                    .padding(end = 2.dp)
                                    .testTag("btn_quick_engine_swap")
                            ) {
                                Text(
                                    text = engineTitle,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    contentDescription = "Swap chess engine",
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = engineMenuExpanded,
                                onDismissRequest = { engineMenuExpanded = false },
                                containerColor = SlateSurfaceHigh
                            ) {
                                listOf(
                                    EngineModelTier.LITE,
                                    EngineModelTier.FULL,
                                    EngineModelTier.NATIVE
                                ).forEach { tier ->
                                    val selected = state.settings.engineTier == tier
                                    val installed = state.installedBundles[tier]
                                    val statusSuffix = when {
                                        !tier.isStockfishWasm -> "Built-in · 0 MB"
                                        installed != null -> "Cached · ${installed.tagName}"
                                        tier == EngineModelTier.FULL -> "~95 MB Warning"
                                        else -> "~2 MB GitHub"
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (tier == EngineModelTier.FULL) {
                                                        Icon(
                                                            Icons.Default.WarningAmber,
                                                            contentDescription = null,
                                                            tint = com.example.ui.theme.AmberWarning,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = tier.displayName,
                                                        color = if (selected) EmeraldBright else TextPrimary,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                Text(
                                                    text = statusSuffix,
                                                    color = TextSecondary,
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        },
                                        onClick = {
                                            engineMenuExpanded = false
                                            if (tier == EngineModelTier.FULL &&
                                                (!state.installedBundles.containsKey(EngineModelTier.FULL) ||
                                                    state.deviceProfile?.isLowEnd == true)
                                            ) {
                                                showFull95Warning = true
                                            } else {
                                                onSwitchEngineTier(tier)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        Text(
                            text = formatEvalScore(activeEvalCp, activeEvalMate),
                            color = EmeraldBright,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                    val snap = state.engineSnapshot
                    val depthStr = if (snap != null && snap.depth > 0) "Depth ${snap.depth}" else "Ready"
                    val speedStr = when {
                        state.downloadProgress != null -> "Downloading ${state.downloadProgress.tier.shortName} (${(state.downloadProgress.fraction * 100).toInt()}%)"
                        state.engineLoadingMessage != null -> state.engineLoadingMessage
                        snap?.isCloudStockfish == true -> "Lichess Cloud NNUE"
                        snap?.fromCache == true && !snap.isSearching -> "Cached (0% CPU)"
                        else -> formatNps(snap?.nps ?: 0L)
                    }
                    Text(
                        text = "$depthStr · $speedStr",
                        color = TextSecondary,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val snap = state.engineSnapshot
                    if (snap != null && !snap.isSearching && snap.fen == state.currentFen && !snap.isCloudStockfish) {
                        OutlinedButton(
                            onClick = onDeepenPosition,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 38.dp).testTag("btn_deepen")
                        ) {
                            Text("Deepen", fontSize = 12.sp, color = TextPrimary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (state.settings.autoAnalyze) EmeraldContainer else SlateSurfaceHigh,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .border(
                                1.dp,
                                if (state.settings.autoAnalyze) EmeraldPrimary.copy(alpha = 0.35f) else SlateBorderStrong,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onToggleAutoAnalyze() }
                            .testTag("btn_toggle_engine")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.settings.autoAnalyze) "Engine On" else "Engine Paused",
                                color = if (state.settings.autoAnalyze) EmeraldOnContainer else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (state.downloadProgress != null) {
                LinearProgressIndicator(
                    progress = { state.downloadProgress.fraction },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = EmeraldPrimary,
                    trackColor = SlateSurfaceDeep
                )
            }

            HorizontalDivider(color = SlateBorder)

            when {
                state.engineError != null -> {
                    Text(
                        text = state.engineError,
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                !state.settings.autoAnalyze -> {
                    Text(
                        text = "Real-time search is paused. Enable Engine to compute live MultiPV lines and best-move arrows.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                state.engineSnapshot == null || state.engineSnapshot.lines.isEmpty() -> {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldBright
                        )
                        Text("Calculating principal variations...", color = TextSecondary, fontSize = 12.sp)
                    }
                }
                else -> {
                    state.engineSnapshot.lines.forEachIndexed { idx, line ->
                        if (idx > 0) HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))
                        val whiteAdv = if (line.scoreMate != null) line.scoreMate > 0 else (line.scoreCp ?: 0) >= 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    line.pvUci.firstOrNull()?.let { onPlayUciMove(it) }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatEvalScore(line.scoreCp, line.scoreMate),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (whiteAdv) TextPrimary else TextSecondary,
                                modifier = Modifier.width(46.dp)
                            )
                            Text(
                                text = line.pvSan.joinToString(" "),
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Game Review Panel
        GameReviewPanel(
            whiteName = state.headers.white,
            blackName = state.headers.black,
            evalHistory = state.evalHistory,
            report = state.reviewReport,
            currentPly = state.currentPly,
            totalPlies = state.plies.size,
            isFullReviewRunning = state.isFullReviewRunning,
            reviewProgress = state.reviewProgress,
            onRunFullReview = onRunFullReview,
            onCancelFullReview = onCancelFullReview,
            onSelectPly = onSelectPly,
            onTryBestMoveFromPrevious = onTryBestMoveFromPrevious
        )

        // 3. Move Notation Sheet + Export Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SlateSurface)
                .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Moves", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    text = "Ply ${state.currentPly} / ${state.plies.size}",
                    color = TextSecondary,
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp
                )
            }
            HorizontalDivider(color = SlateBorder)

            if (state.plies.isEmpty()) {
                Text(
                    text = "Make a move on the board, tap an engine variation, or import a game from Lichess or Chess.com.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 22.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 230.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val rowCount = (state.plies.size + 1) / 2
                    for (r in 0 until rowCount) {
                        val wIdx = r * 2
                        val bIdx = wIdx + 1
                        val wPly = state.plies[wIdx]
                        val bPly = state.plies.getOrNull(bIdx)
                        val wEval = state.evalHistory.firstOrNull { it.ply == wIdx + 1 }
                        val bEval = if (bPly != null) state.evalHistory.firstOrNull { it.ply == bIdx + 1 } else null

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${r + 1}.",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                color = TextMuted,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(28.dp)
                            )
                            MoveSheetCell(
                                san = wPly.san,
                                eval = wEval,
                                isActive = state.currentPly == wIdx + 1,
                                onClick = { onSelectPly(wIdx + 1) },
                                modifier = Modifier.weight(1f)
                            )
                            if (bPly != null) {
                                MoveSheetCell(
                                    san = bPly.san,
                                    eval = bEval,
                                    isActive = state.currentPly == bIdx + 1,
                                    onClick = { onSelectPly(bIdx + 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = SlateBorder)

            // Save & Export Action Strip
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateSurfaceDeep)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallActionChip(
                    icon = if (justSaved) Icons.Default.Check else Icons.Default.BookmarkAdd,
                    label = if (justSaved) "Saved Offline" else "Save Offline",
                    accentIcon = true,
                    filled = true,
                    onClick = {
                        onSaveToLibrary()
                        justSaved = true
                    },
                    modifier = Modifier.testTag("btn_save_offline")
                )
                SmallActionChip(
                    icon = Icons.Default.Download,
                    label = "Export .pgn",
                    onClick = {
                        val safeName = "${state.headers.white}-vs-${state.headers.black}-${state.headers.date}.pgn"
                            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
                        onExportPgn(safeName, state.currentPgn)
                    },
                    modifier = Modifier.testTag("btn_export_pgn")
                )
                SmallActionChip(
                    icon = if (copiedType == "pgn") Icons.Default.Check else Icons.Default.ContentCopy,
                    label = if (copiedType == "pgn") "Copied PGN" else "Copy PGN",
                    accentIcon = copiedType == "pgn",
                    onClick = {
                        copyToClipboard(context, "KnightLab PGN", state.currentPgn)
                        copiedType = "pgn"
                    },
                    modifier = Modifier.testTag("btn_copy_pgn")
                )
                SmallActionChip(
                    icon = if (copiedType == "fen") Icons.Default.Check else Icons.Default.ContentCopy,
                    label = if (copiedType == "fen") "Copied FEN" else "Copy FEN",
                    accentIcon = copiedType == "fen",
                    onClick = {
                        copyToClipboard(context, "KnightLab FEN", state.currentFen)
                        copiedType = "fen"
                    },
                    modifier = Modifier.testTag("btn_copy_fen")
                )
            }
        }
    }
}

@Composable
private fun MoveSheetCell(
    san: String,
    eval: PlyEvaluation?,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) EmeraldContainer else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (eval?.classification != null) {
                ClassificationBadge(classification = eval.classification, size = BadgeSize.XS)
            }
            Text(
                text = san,
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isActive) EmeraldOnContainer else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (eval != null) {
            Text(
                text = formatEvalScore(eval.evalCp, eval.evalMate),
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun SmallActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentIcon: Boolean = false,
    filled: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (filled) SlateSurfaceHigh else Color.Transparent,
            contentColor = TextPrimary
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = modifier.heightIn(min = 40.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (accentIcon) EmeraldBright else TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(text = label, fontSize = 12.sp, color = TextPrimary)
    }
}

private fun formatNps(nps: Long): String = when {
    nps <= 0L -> "—"
    nps >= 1_000_000L -> String.format(java.util.Locale.US, "%.1fM n/s", nps / 1_000_000.0)
    nps >= 1_000L -> "${(nps / 1_000L)}k n/s"
    else -> "$nps n/s"
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
