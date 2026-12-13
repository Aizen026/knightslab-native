package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

/**
 * Crisp Staunton-style vector chess pieces matching KnightLab's exact 45x45 SVG geometry,
 * rendered natively via Compose Canvas for razor-sharp high-DPI Android displays offline.
 */
@Composable
fun ChessPieceGraphic(
    pieceCode: String,
    modifier: Modifier = Modifier
) {
    val isWhite = pieceCode.startsWith('w')
    val type = pieceCode.getOrNull(1) ?: 'P'

    val fillColor = if (isWhite) Color(0xFFF8FAFC) else Color(0xFF181C23)
    val strokeColor = if (isWhite) Color(0xFF1E242E) else Color(0xFF0B0D11)
    val detailColor = if (isWhite) Color(0xFF334155) else Color(0xFF94A3B8)
    val highlightColor = if (isWhite) Color.White else Color(0xFF323A48)

    val parsedPaths = remember(type) { parsePiecePaths(type) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val scaleFactor = minOf(size.width, size.height) / 45f
        val offsetX = (size.width - 45f * scaleFactor) / 2f
        val offsetY = (size.height - 45f * scaleFactor) / 2f

        translate(left = offsetX, top = offsetY) {
            scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
                val mainStroke = Stroke(
                    width = 1.55f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val detailStroke = Stroke(
                    width = 1.25f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                // Soft grounded shadow
                translate(left = 0f, top = 1.2f) {
                    parsedPaths.fillPaths.forEach { p ->
                        drawPath(p, color = Color(0x44000000), style = Fill)
                    }
                    parsedPaths.circles.forEach { c ->
                        drawCircle(Color(0x44000000), radius = c.r, center = Offset(c.cx, c.cy))
                    }
                }

                // Main piece fill & crisp outline
                parsedPaths.fillPaths.forEach { p ->
                    drawPath(p, color = fillColor, style = Fill)
                    drawPath(p, color = strokeColor, style = mainStroke)
                }

                parsedPaths.circles.forEach { c ->
                    drawCircle(fillColor, radius = c.r, center = Offset(c.cx, c.cy))
                    drawCircle(strokeColor, radius = c.r, center = Offset(c.cx, c.cy), style = mainStroke)
                }

                // Extra strokes (e.g. King cross)
                parsedPaths.heavyStrokePaths.forEach { p ->
                    drawPath(
                        p,
                        color = strokeColor,
                        style = Stroke(width = 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Detail lines & accents
                parsedPaths.detailPaths.forEach { p ->
                    drawPath(p, color = detailColor, style = detailStroke)
                }
                parsedPaths.detailDots.forEach { c ->
                    drawCircle(detailColor, radius = c.r, center = Offset(c.cx, c.cy))
                }
                parsedPaths.highlightPaths.forEach { p ->
                    drawPath(p, color = highlightColor.copy(alpha = 0.35f), style = Fill)
                }
            }
        }
    }
}

private data class CircleSpec(val cx: Float, val cy: Float, val r: Float)

private data class PieceVectorSet(
    val fillPaths: List<androidx.compose.ui.graphics.Path>,
    val detailPaths: List<androidx.compose.ui.graphics.Path> = emptyList(),
    val heavyStrokePaths: List<androidx.compose.ui.graphics.Path> = emptyList(),
    val highlightPaths: List<androidx.compose.ui.graphics.Path> = emptyList(),
    val circles: List<CircleSpec> = emptyList(),
    val detailDots: List<CircleSpec> = emptyList()
)

private fun svgPath(data: String): androidx.compose.ui.graphics.Path =
    PathParser().parsePathString(data).toPath()

private fun parsePiecePaths(type: Char): PieceVectorSet = when (type) {
    'P' -> PieceVectorSet(
        fillPaths = listOf(
            svgPath("M22.5 9c-2.21 0-4 1.79-4 4 0 .89.29 1.71.78 2.38C17.33 16.5 16 18.59 16 21c0 2.03.94 3.84 2.41 5.03-3 1.06-7.41 5.55-7.41 13.47h23c0-7.92-4.41-12.41-7.41-13.47 1.47-1.19 2.41-3 2.41-5.03 0-2.41-1.33-4.5-3.28-5.62.49-.67.78-1.49.78-2.38 0-2.21-1.79-4-4-4z")
        ),
        detailPaths = listOf(svgPath("M13 37.5h19"))
    )
    'R' -> PieceVectorSet(
        fillPaths = listOf(
            svgPath("M9 39h27v-3H9v3zM12 36v-4h21v4H12zM11 14V9h4v2h5V9h5v2h5V9h4v5"),
            svgPath("M34 14l-3 3H14l-3-3"),
            svgPath("M31 17v12.5H14V17"),
            svgPath("M31 29.5l1.5 2.5h-20l1.5-2.5")
        ),
        detailPaths = listOf(svgPath("M14 17h17M14 29.5h17"))
    )
    'N' -> PieceVectorSet(
        fillPaths = listOf(
            svgPath("M22 10c10.5 1 16.5 8 16 29H15c0-9 10-6.5 8-21"),
            svgPath("M24 18c.38 2.91-5.55 7.37-8 9-3 2-2.82 4.34-5 4-1.042-.94 1.41-3.04 0-3-1 0 .19 1.23-1 2-1 0-4.003 1-4-4 0-2 6-12 6-12s1.89-1.9 2-3.5c-.73-.994-.5-2-.5-3 1-1 3 2.5 3 2.5h2s.78-1.992 2.5-3c1 0 1 3 1 3")
        ),
        detailDots = listOf(CircleSpec(15f, 15.5f, 1.2f)),
        highlightPaths = listOf(
            svgPath("M24.55 10.4l-.45 1.45.5.15c3.15 1 5.65 2.49 7.9 6.75S35.75 29.06 35.25 39l-.05.5h2.25l.05-.5c.5-10.06-.88-16.85-3.25-21.34-2.37-4.49-5.79-6.64-9.19-7.16l-.51-.1z")
        )
    )
    'B' -> PieceVectorSet(
        fillPaths = listOf(
            svgPath("M9 36c3.39-.97 10.11.43 13.5-2 3.39 2.43 10.11 1.03 13.5 2 0 0 1.65.54 3 2-.68.97-1.65.99-3 .5-3.39-.97-10.11.46-13.5-1-3.39 1.46-10.11.03-13.5 1-1.35.49-2.32.47-3-.5 1.35-1.46 3-2 3-2z"),
            svgPath("M15 32c2.5 2.5 12.5 2.5 15 0 .5-1.5 0-2 0-2 0-2.5-2.5-4-2.5-4 5.5-1.5 6-11.5-5-15.5-11 4-10.5 14-5 15.5 0 0-2.5 1.5-2.5 4 0 0-.5.5 0 2z")
        ),
        circles = listOf(CircleSpec(22.5f, 8f, 2.5f)),
        detailPaths = listOf(svgPath("M17.5 26h10M15 30h15m-7.5-14.5v5M20 18h5"))
    )
    'Q' -> PieceVectorSet(
        fillPaths = listOf(
            svgPath("M9 26c8.5-1.5 21-1.5 27 0l2.5-12.5L31 25l-.3-14.1-5.2 13.6-3-14.5-3 14.5-5.2-13.6L14 25 6.5 13.5 9 26z"),
            svgPath("M9 26c0 2 1.5 2 2.5 4 1 1.5 1 1 .5 3.5-1.5 1-1.5 2.5-1.5 2.5-1.5 1.5.5 2.5.5 2.5 6.5 1 16.5 1 23 0 0 0 1.5-1 0-2.5 0 0 .5-1.5-1-2.5-.5-2.5-.5-2 .5-3.5 1-2 2.5-2 2.5-4-8.5-1.5-18.5-1.5-27 0z")
        ),
        circles = listOf(
            CircleSpec(6f, 12f, 2.2f),
            CircleSpec(14f, 9f, 2.2f),
            CircleSpec(22.5f, 8f, 2.2f),
            CircleSpec(31f, 9f, 2.2f),
            CircleSpec(39f, 12f, 2.2f)
        ),
        detailPaths = listOf(svgPath("M11.5 30c3.5-1 18.5-1 22 0M12 33.5c6-1 15-1 21 0"))
    )
    else -> PieceVectorSet(
        fillPaths = listOf(
            svgPath("M22.5 25s4.5-7.5 3-10.5c0 0-1-2.5-3-2.5s-3 2.5-3 2.5c-1.5 3 3 10.5 3 10.5"),
            svgPath("M11.5 37c5.5 3.5 15.5 3.5 21 0v-7s9-4.5 6-10.5c-4-6.5-13.5-3.5-16 4V27v-3.5c-3.5-7.5-13-10.5-16-4-3 6 5 10 5 10V37z")
        ),
        heavyStrokePaths = listOf(svgPath("M22.5 11.63V6M20 8h5")),
        detailPaths = listOf(svgPath("M11.5 30c5.5-3 15.5-3 21 0m-21 3.5c5.5-3 15.5-3 21 0m-21 3.5c5.5-3 15.5-3 21 0"))
    )
}
