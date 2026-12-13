package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.EngineModelTier
import com.example.model.GameReviewReport
import com.example.model.MoveClassification
import com.example.model.PlyEvaluation
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorBg
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateBorderStrong
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceDeep
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.SlateSurfaceHigher
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.ceil

@Composable
fun GameReviewPanel(
    whiteName: String,
    blackName: String,
    evalHistory: List<PlyEvaluation>,
    report: GameReviewReport?,
    currentPly: Int,
    totalPlies: Int,
    isFullReviewRunning: Boolean,
    reviewProgress: Int,
    onRunFullReview: () -> Unit,
    onCancelFullReview: () -> Unit,
    onSelectPly: (Int) -> Unit,
    onTryBestMoveFromPrevious: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableStateOf("coach") }
    val activeEval = remember(currentPly, evalHistory) {
        if (currentPly > 0) evalHistory.firstOrNull { it.ply == currentPly } else null
    }
    val activeCls = activeEval?.classification
    val isImprovable = activeCls in setOf(
        MoveClassification.INACCURACY,
        MoveClassification.MISTAKE,
        MoveClassification.MISS,
        MoveClassification.BLUNDER
    ) && !activeEval?.bestMoveBeforeUci.isNullOrBlank()

    fun jumpToKeyMoment(next: Boolean) {
        val list = report?.keyMomentPlies ?: return
        if (list.isEmpty()) return
        val target = if (next) {
            list.firstOrNull { it > currentPly } ?: list.first()
        } else {
            list.lastOrNull { it < currentPly } ?: list.last()
        }
        onSelectPly(target)
    }

    fun jumpToCategory(cls: MoveClassification) {
        val matches = evalHistory.filter { it.ply > 0 && it.classification == cls }.map { it.ply }
        if (matches.isEmpty()) return
        onSelectPly(matches.firstOrNull { it > currentPly } ?: matches.first())
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateSurface)
            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Review CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Game Review",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                if (report != null) {
                    Text(
                        text = String.format(
                            java.util.Locale.US,
                            "White %.1f%% · Black %.1f%%",
                            report.whiteAccuracy,
                            report.blackAccuracy
                        ),
                        color = TextSecondary,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp
                    )
                } else {
                    Text(
                        text = "Classify Brilliant, Great, Miss, Mistake & Blunder moves offline",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (isFullReviewRunning) {
                Button(
                    onClick = onCancelFullReview,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonErrorBg,
                        contentColor = Color(0xFFFECACA)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("cancel_review_button")
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop review", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Analyzing $reviewProgress%", fontFamily = JetBrainsMono, fontSize = 12.sp)
                }
            } else {
                Button(
                    onClick = onRunFullReview,
                    enabled = totalPlies > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = EmeraldOnPrimary,
                        disabledContainerColor = EmeraldPrimary.copy(alpha = 0.35f),
                        disabledContentColor = EmeraldOnPrimary.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("run_game_review_button")
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (report != null) "Re-Run Review" else "Game Review",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (isFullReviewRunning) {
            LinearProgressIndicator(
                progress = { (reviewProgress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = EmeraldBright,
                trackColor = Color(0x14FFFFFF)
            )
        }

        // Sub-tabs once report exists
        if (report != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBackground)
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("coach" to "Move Coach", "report" to "Accuracy & Breakdown").forEach { (id, label) ->
                    val selected = subTab == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) SlateSurfaceHigher else Color.Transparent)
                            .clickable { subTab = id }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) TextPrimary else TextSecondary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (report == null || subTab == "coach") {
            if (activeEval != null && activeCls != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateSurfaceDeep)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ClassificationBadge(classification = activeCls, size = BadgeSize.MD)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val moveLabel = "${ceil(activeEval.ply / 2.0).toInt()}${if (activeEval.ply % 2 == 1) "." else "..."} ${activeEval.san}"
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = moveLabel,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "is ${activeCls.label}",
                                        fontWeight = FontWeight.SemiBold,
                                        color = activeCls.color,
                                        fontSize = 13.sp
                                    )
                                }
                                if ((activeEval.winLoss ?: 0.0) > 0.0) {
                                    Text(
                                        text = String.format(java.util.Locale.US, "-%.1f%% win", activeEval.winLoss),
                                        fontFamily = JetBrainsMono,
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = activeEval.comment.orEmpty(),
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    if (isImprovable && activeEval.bestMoveBeforeUci != null) {
                        HorizontalDivider(color = SlateBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row {
                                Text("Best move: ", color = TextSecondary, fontFamily = JetBrainsMono, fontSize = 12.sp)
                                Text(
                                    text = activeEval.bestMoveBeforeSan ?: activeEval.bestMoveBeforeUci,
                                    color = EmeraldBright,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldContainer,
                                modifier = Modifier
                                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        onTryBestMoveFromPrevious(activeEval.ply, activeEval.bestMoveBeforeUci)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = null,
                                        tint = EmeraldOnContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Play ${activeEval.bestMoveBeforeSan ?: "Best"}",
                                        color = EmeraldOnContainer,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (report != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateSurfaceDeep)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Select any move or step through Key Moments to inspect Brilliant, Great, Miss, Mistake, and Blunder insights.",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
                }
            }

            // Key moments stepper
            if (report != null && report.keyMomentPlies.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${report.keyMomentPlies.size} Key Moments",
                        fontFamily = JetBrainsMono,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { jumpToKeyMoment(false) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 38.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Prev Key", fontSize = 12.sp, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { jumpToKeyMoment(true) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 38.dp)
                        ) {
                            Text("Next Key", fontSize = 12.sp, color = TextPrimary)
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            EvalGraphCard(
                evaluations = evalHistory,
                currentPly = currentPly,
                onSelectPly = onSelectPly
            )
        } else {
            // Accuracy & Breakdown tab
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccuracyCard(
                    playerName = whiteName,
                    accuracy = report.whiteAccuracy,
                    estElo = report.whiteEstElo,
                    modifier = Modifier.weight(1f)
                )
                AccuracyCard(
                    playerName = blackName,
                    accuracy = report.blackAccuracy,
                    estElo = report.blackEstElo,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SlateSurfaceDeep)
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("White", color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    Text("Classification", color = TextSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
                    Text("Black", color = TextSecondary, fontSize = 11.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                HorizontalDivider(color = SlateBorder)

                MoveClassification.entries.forEach { cls ->
                    val wCount = report.whiteCounts[cls] ?: 0
                    val bCount = report.blackCounts[cls] ?: 0
                    val hasAny = wCount > 0 || bCount > 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasAny) { jumpToCategory(cls) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = wCount.toString(),
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (wCount > 0) cls.color else TextMuted,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClassificationBadge(classification = cls, size = BadgeSize.XS)
                            Text(
                                text = cls.label,
                                color = if (hasAny) TextPrimary else TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(82.dp)
                            )
                        }
                        Text(
                            text = bCount.toString(),
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (bCount > 0) cls.color else TextMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = SlateBorder.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
private fun AccuracyCard(
    playerName: String,
    accuracy: Double,
    estElo: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SlateSurfaceDeep)
            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = playerName,
            color = TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = String.format(java.util.Locale.US, "%.1f%%", accuracy),
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = TextPrimary
            )
            Text(
                text = "Est. $estElo",
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun GameAnalysisLoaderDialog(
    white: String,
    black: String,
    opening: String?,
    engineTier: EngineModelTier,
    reviewDepth: Int,
    progress: Int,
    analyzedCount: Int,
    totalPlies: Int,
    currentMoveLabel: String,
    evalHistory: List<PlyEvaluation>,
    onSkip: () -> Unit
) {
    val highlightTypes = listOf(
        MoveClassification.BRILLIANT,
        MoveClassification.GREAT,
        MoveClassification.MISTAKE,
        MoveClassification.MISS,
        MoveClassification.BLUNDER
    )
    val counts = remember(evalHistory) {
        highlightTypes.associateWith { cls -> evalHistory.count { it.classification == cls } }
    }

    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SlateSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorderStrong, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Memory, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(16.dp))
                            Text(
                                text = when (engineTier) {
                                    EngineModelTier.FULL -> "Stockfish 19 Full (95 MB) · Depth $reviewDepth"
                                    EngineModelTier.LITE -> "Stockfish 19 Lite · Depth $reviewDepth"
                                    EngineModelTier.NATIVE -> "KnightLab Native · Depth $reviewDepth"
                                },
                                color = EmeraldBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "$white vs $black",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!opening.isNullOrBlank()) {
                            Text(
                                text = opening,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$progress%",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = EmeraldBright
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(
                        progress = { (progress.coerceAtLeast(4) / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = EmeraldPrimary,
                        trackColor = ObsidianBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = EmeraldBright
                            )
                            Text(
                                text = currentMoveLabel.ifBlank { "Evaluating opening position..." },
                                color = TextSecondary,
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${analyzedCount.coerceAtMost(totalPlies)} / $totalPlies plies",
                            color = TextSecondary,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp
                        )
                    }
                }

                // Live key moments tally
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBackground)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    highlightTypes.forEach { cls ->
                        val count = counts[cls] ?: 0
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ClassificationBadge(classification = cls, size = BadgeSize.SM)
                            Text(
                                text = count.toString(),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (count > 0) cls.color else TextMuted
                            )
                            Text(
                                text = cls.label,
                                fontSize = 9.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Text(
                    text = "Pre-analyzing every move once and caching evaluations locally so stepping forward and backward afterward uses 0% CPU.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                Button(
                    onClick = onSkip,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SlateSurfaceHigh,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("skip_review_button")
                ) {
                    Text("Skip & Review Manually", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
