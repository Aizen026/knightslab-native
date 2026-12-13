package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.evalToWhitePercent
import com.example.chess.formatEvalScore
import com.example.model.MoveClassification
import com.example.model.PlyEvaluation
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EvalBlackFill
import com.example.ui.theme.EvalWhiteFill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceDeep
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

enum class BadgeSize(val dp: Dp, val fontSp: Int, val iconDp: Dp) {
    XS(16.dp, 9, 10.dp),
    SM(20.dp, 10, 12.dp),
    BOARD(22.dp, 10, 13.dp),
    MD(32.dp, 12, 16.dp)
}

@Composable
fun ClassificationBadge(
    classification: MoveClassification,
    size: BadgeSize = BadgeSize.SM,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(classification.bgColor)
            .then(
                if (size == BadgeSize.BOARD) Modifier.border(1.5.dp, ObsidianBackground, CircleShape)
                else Modifier
            )
            .semantics { contentDescription = classification.label },
        contentAlignment = Alignment.Center
    ) {
        if (classification == MoveClassification.BOOK) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = classification.label,
                tint = classification.textOnBadge,
                modifier = Modifier.size(size.iconDp)
            )
        } else {
            Text(
                text = classification.symbol,
                color = classification.textOnBadge,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = size.fontSp.sp,
                lineHeight = size.fontSp.sp
            )
        }
    }
}

@Composable
fun HorizontalEvalBar(
    scoreCp: Int?,
    scoreMate: Int?,
    orientationWhite: Boolean,
    modifier: Modifier = Modifier
) {
    val whitePct = evalToWhitePercent(scoreCp, scoreMate)
    val scoreText = formatEvalScore(scoreCp, scoreMate)
    val whiteAdvantage = if (scoreMate != null) scoreMate > 0 else (scoreCp ?: 0) >= 0
    val targetFraction = (if (orientationWhite) whitePct else 100f - whitePct) / 100f
    val animFraction by animateFloatAsState(
        targetValue = targetFraction.coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "evalBarFill"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(EvalBlackFill)
            .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
            .semantics { contentDescription = "Evaluation $scoreText" }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animFraction)
                .background(if (orientationWhite) EvalWhiteFill else Color(0xFF1D222B))
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (whiteAdvantage) scoreText else "",
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = if (orientationWhite && whitePct > 28f) ObsidianBackground else TextPrimary
            )
            Text(
                text = if (!whiteAdvantage) scoreText else "",
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = if (orientationWhite && whitePct > 72f) ObsidianBackground else TextPrimary
            )
        }
    }
}

@Composable
fun VerticalEvalBar(
    scoreCp: Int?,
    scoreMate: Int?,
    orientationWhite: Boolean,
    modifier: Modifier = Modifier
) {
    val whitePct = evalToWhitePercent(scoreCp, scoreMate)
    val scoreText = formatEvalScore(scoreCp, scoreMate)
    val whiteAdvantage = if (scoreMate != null) scoreMate > 0 else (scoreCp ?: 0) >= 0
    val animWhiteFraction by animateFloatAsState(
        targetValue = (whitePct / 100f).coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "verticalEvalFill"
    )

    Box(
        modifier = modifier
            .width(30.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(EvalBlackFill)
            .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
            .semantics { contentDescription = "Evaluation $scoreText" }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(animWhiteFraction)
                .align(if (orientationWhite) Alignment.BottomCenter else Alignment.TopCenter)
                .background(EvalWhiteFill)
        )
        // Midpoint tick
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.Center)
                .background(Color(0x6694A3B8))
        )
        val atBottom = (whiteAdvantage && orientationWhite) || (!whiteAdvantage && !orientationWhite)
        Text(
            text = scoreText,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = if (whiteAdvantage) ObsidianBackground else TextPrimary,
            modifier = Modifier
                .align(if (atBottom) Alignment.BottomCenter else Alignment.TopCenter)
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
fun EvalGraphCard(
    evaluations: List<PlyEvaluation>,
    currentPly: Int,
    onSelectPly: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (evaluations.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SlateSurfaceDeep)
                .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Run Game Review to map White and Black advantage across every move.",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateSurfaceDeep)
            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Advantage Graph", color = TextSecondary, fontSize = 11.sp)
            Text(
                text = "${evaluations.size - 1} plies evaluated",
                color = TextSecondary,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .pointerInput(evaluations) {
                    detectTapGestures { offset ->
                        if (evaluations.size >= 2 && size.width > 0) {
                            val stepX = size.width.toFloat() / (evaluations.size - 1)
                            val idx = (offset.x / stepX).roundToInt().coerceIn(0, evaluations.lastIndex)
                            onSelectPly(evaluations[idx].ply)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val midY = h * 0.5f
            val count = evaluations.size
            val stepX = w / (count - 1).coerceAtLeast(1)

            fun scoreToY(cp: Int?, mate: Int?): Float {
                if (mate != null) return if (mate > 0) h * 0.06f else h * 0.94f
                val clamped = (cp ?: 0).coerceIn(-700, 700)
                return midY - (clamped / 700f) * (h * 0.44f)
            }

            val pts = evaluations.mapIndexed { idx, ev ->
                Offset(idx * stepX, scoreToY(ev.evalCp, ev.evalMate))
            }

            val linePath = Path().apply {
                pts.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(w, midY)
                lineTo(0f, midY)
                close()
            }

            // White half fill (top)
            clipRect(0f, 0f, w, midY) {
                drawPath(areaPath, color = Color(0x38ECEFF4))
            }
            // Black half fill (bottom)
            clipRect(0f, midY, w, h) {
                drawPath(areaPath, color = Color(0x3810B981))
            }

            // Center zero dashed line
            drawLine(
                color = Color(0x4794A3B8),
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )

            // Trajectory stroke
            drawPath(
                path = linePath,
                color = Color(0xFFE2E8F0),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Key moment markers
            evaluations.forEachIndexed { idx, ev ->
                val cls = ev.classification
                if (cls != null && cls.isKeyMoment) {
                    val pt = pts[idx]
                    val radius = if (cls == MoveClassification.BRILLIANT || cls == MoveClassification.BLUNDER) 4.dp.toPx() else 3.2.dp.toPx()
                    drawCircle(color = ObsidianBackground, radius = radius + 1.dp.toPx(), center = pt)
                    drawCircle(color = cls.color, radius = radius, center = pt)
                }
            }

            // Active ply needle
            val activeIdx = evaluations.indexOfFirst { it.ply == currentPly }
                .takeIf { it >= 0 }
                ?: currentPly.coerceIn(0, pts.lastIndex)
            val activePt = pts[activeIdx]
            drawLine(
                color = EmeraldPrimary,
                start = Offset(activePt.x, 2f),
                end = Offset(activePt.x, h - 2f),
                strokeWidth = 1.5.dp.toPx()
            )
            drawCircle(color = ObsidianBackground, radius = 5.5.dp.toPx(), center = activePt)
            drawCircle(color = EmeraldPrimary, radius = 4.dp.toPx(), center = activePt)
        }
    }
}
