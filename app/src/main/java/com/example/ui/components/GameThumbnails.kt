package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.GameDefinition
import com.example.data.GameThumbStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameThumbnailArt(
    game: GameDefinition,
    modifier: Modifier = Modifier
) {
    val p = game.primaryColor
    val s = game.secondaryColor
    val seed = game.id.hashCode()

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    p.copy(alpha = 0.28f),
                    Color(0xFF0E1326),
                    s.copy(alpha = 0.22f)
                )
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val minDim = minOf(w, h)

            // Subtle ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = minDim * 0.65f
                ),
                radius = minDim * 0.65f,
                center = Offset(cx, cy)
            )

            // Subtle diagonal arcade grid lines
            val step = minDim * 0.25f
            var x = 0f
            while (x < w) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(x, 0f), Offset(x, h), 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(w, y), 1f)
                y += step
            }

            when (game.thumbStyle) {
                GameThumbStyle.GRID -> {
                    val cell = minDim * 0.16f
                    val gap = minDim * 0.03f
                    val total = cell * 3 + gap * 2
                    val sx = cx - total / 2f
                    val sy = cy - total / 2f
                    for (r in 0..2) for (c in 0..2) {
                        val active = ((r * 3 + c + seed) % 3) != 0
                        drawRoundRect(
                            color = if (active) (if ((r + c) % 2 == 0) p else s).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f),
                            topLeft = Offset(sx + c * (cell + gap), sy + r * (cell + gap)),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }
                GameThumbStyle.BLOCKS -> {
                    val u = minDim * 0.15f
                    drawRoundRect(p, Offset(cx - u * 1.5f, cy - u * 0.5f), Size(u * 3f, u * 0.9f), CornerRadius(5f, 5f))
                    drawRoundRect(s, Offset(cx - u * 0.45f, cy - u * 1.45f), Size(u * 0.9f, u * 0.9f), CornerRadius(5f, 5f))
                    drawRoundRect(Color.White.copy(alpha = 0.7f), Offset(cx - u * 1.1f, cy + u * 0.55f), Size(u * 2.2f, u * 0.75f), CornerRadius(5f, 5f))
                }
                GameThumbStyle.CARDS -> {
                    drawRoundRect(Color(0xFF1B2340), Offset(cx - minDim * 0.34f, cy - minDim * 0.25f), Size(minDim * 0.34f, minDim * 0.48f), CornerRadius(8f, 8f))
                    drawRoundRect(s, Offset(cx - minDim * 0.34f, cy - minDim * 0.25f), Size(minDim * 0.34f, minDim * 0.48f), CornerRadius(8f, 8f), style = Stroke(2.5f))
                    drawRoundRect(Color(0xFF11182F), Offset(cx - minDim * 0.04f, cy - minDim * 0.2f), Size(minDim * 0.36f, minDim * 0.5f), CornerRadius(8f, 8f))
                    drawRoundRect(p, Offset(cx - minDim * 0.04f, cy - minDim * 0.2f), Size(minDim * 0.36f, minDim * 0.5f), CornerRadius(8f, 8f), style = Stroke(3f))
                    drawCircle(p, minDim * 0.07f, Offset(cx + minDim * 0.14f, cy + minDim * 0.05f))
                }
                GameThumbStyle.RACER -> {
                    drawLine(Color.White.copy(alpha = 0.18f), Offset(cx - minDim * 0.22f, 0f), Offset(cx - minDim * 0.42f, h), 3f)
                    drawLine(Color.White.copy(alpha = 0.18f), Offset(cx + minDim * 0.22f, 0f), Offset(cx + minDim * 0.42f, h), 3f)
                    drawLine(s.copy(alpha = 0.6f), Offset(cx, h * 0.1f), Offset(cx, h * 0.9f), 3f)
                    drawRoundRect(p, Offset(cx - minDim * 0.14f, cy - minDim * 0.2f), Size(minDim * 0.28f, minDim * 0.44f), CornerRadius(10f, 10f))
                    drawRoundRect(Color.White.copy(alpha = 0.8f), Offset(cx - minDim * 0.09f, cy - minDim * 0.12f), Size(minDim * 0.18f, minDim * 0.13f), CornerRadius(4f, 4f))
                }
                GameThumbStyle.BALL -> {
                    drawCircle(p, minDim * 0.26f, Offset(cx, cy))
                    drawCircle(Color.White.copy(alpha = 0.3f), minDim * 0.26f, Offset(cx, cy), style = Stroke(3f))
                    drawCircle(Color.White.copy(alpha = 0.45f), minDim * 0.09f, Offset(cx - minDim * 0.09f, cy - minDim * 0.09f))
                    drawArc(s, -20f, 150f, false, Offset(cx - minDim * 0.38f, cy - minDim * 0.38f), Size(minDim * 0.76f, minDim * 0.76f), style = Stroke(3f, cap = StrokeCap.Round))
                }
                GameThumbStyle.SHIP -> {
                    val path = Path().apply {
                        moveTo(cx, cy - minDim * 0.30f)
                        lineTo(cx + minDim * 0.24f, cy + minDim * 0.22f)
                        lineTo(cx, cy + minDim * 0.09f)
                        lineTo(cx - minDim * 0.24f, cy + minDim * 0.22f)
                        close()
                    }
                    drawPath(path, p)
                    drawPath(path, Color.White.copy(alpha = 0.65f), style = Stroke(2.5f))
                    drawCircle(s, minDim * 0.07f, Offset(cx, cy + minDim * 0.32f))
                }
                GameThumbStyle.SNAKE -> {
                    val pts = listOf(
                        Offset(cx - minDim * 0.3f, cy + minDim * 0.15f),
                        Offset(cx - minDim * 0.1f, cy + minDim * 0.15f),
                        Offset(cx - minDim * 0.1f, cy - minDim * 0.15f),
                        Offset(cx + minDim * 0.15f, cy - minDim * 0.15f),
                        Offset(cx + minDim * 0.15f, cy + minDim * 0.02f)
                    )
                    for (i in 0 until pts.lastIndex) {
                        drawLine(p, pts[i], pts[i + 1], strokeWidth = minDim * 0.13f, cap = StrokeCap.Round)
                    }
                    drawCircle(s, minDim * 0.08f, Offset(cx + minDim * 0.3f, cy + minDim * 0.12f))
                }
                GameThumbStyle.TOWER -> {
                    val bars = listOf(0.56f, 0.44f, 0.32f, 0.22f)
                    bars.forEachIndexed { idx, frac ->
                        val bw = minDim * frac
                        val bh = minDim * 0.12f
                        drawRoundRect(
                            if (idx % 2 == 0) p else s,
                            Offset(cx - bw / 2f, cy + minDim * 0.22f - idx * (bh + 4f)),
                            Size(bw, bh),
                            CornerRadius(4f, 4f)
                        )
                    }
                }
                GameThumbStyle.MAZE -> {
                    val r = minDim * 0.28f
                    drawRect(p.copy(alpha = 0.85f), Offset(cx - r, cy - r), Size(r * 2, r * 2), style = Stroke(4f))
                    drawLine(s, Offset(cx - r, cy), Offset(cx, cy), 4f)
                    drawLine(s, Offset(cx, cy - r), Offset(cx, cy + r * 0.4f), 4f)
                    drawCircle(Color.White, minDim * 0.06f, Offset(cx - r * 0.5f, cy - r * 0.5f))
                    drawCircle(s, minDim * 0.06f, Offset(cx + r * 0.5f, cy + r * 0.5f))
                }
                GameThumbStyle.BRAIN -> {
                    drawCircle(p, minDim * 0.21f, Offset(cx - minDim * 0.1f, cy))
                    drawCircle(s, minDim * 0.21f, Offset(cx + minDim * 0.1f, cy))
                    drawCircle(Color.White.copy(alpha = 0.8f), minDim * 0.06f, Offset(cx, cy - minDim * 0.05f))
                }
                GameThumbStyle.TARGET -> {
                    drawCircle(p, minDim * 0.30f, Offset(cx, cy), style = Stroke(4f))
                    drawCircle(s, minDim * 0.19f, Offset(cx, cy), style = Stroke(4f))
                    drawCircle(Color.White, minDim * 0.08f, Offset(cx, cy))
                }
                GameThumbStyle.DICE -> {
                    drawRoundRect(Color(0xFF1A2240), Offset(cx - minDim * 0.24f, cy - minDim * 0.24f), Size(minDim * 0.48f, minDim * 0.48f), CornerRadius(10f, 10f))
                    drawRoundRect(p, Offset(cx - minDim * 0.24f, cy - minDim * 0.24f), Size(minDim * 0.48f, minDim * 0.48f), CornerRadius(10f, 10f), style = Stroke(3f))
                    val d = minDim * 0.11f
                    listOf(Offset(cx - d, cy - d), Offset(cx + d, cy - d), Offset(cx, cy), Offset(cx - d, cy + d), Offset(cx + d, cy + d)).forEach {
                        drawCircle(s, minDim * 0.045f, it)
                    }
                }
                GameThumbStyle.CHESS -> {
                    val c = minDim * 0.15f
                    for (r in 0..2) for (col in 0..2) {
                        drawRect(
                            if ((r + col) % 2 == 0) p.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f),
                            Offset(cx - c * 1.5f + col * c, cy - c * 1.5f + r * c),
                            Size(c, c)
                        )
                    }
                    drawCircle(Color.White, minDim * 0.09f, Offset(cx, cy - minDim * 0.06f))
                }
                GameThumbStyle.WAVE -> {
                    val path = Path().apply {
                        val pts = 24
                        for (i in 0..pts) {
                            val t = i / pts.toFloat()
                            val px = w * (0.14f + 0.72f * t)
                            val py = cy + sin(t * 2f * PI.toFloat() * 1.5f) * minDim * 0.2f
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                    drawPath(path, p, style = Stroke(5f, cap = StrokeCap.Round))
                    drawCircle(s, minDim * 0.08f, Offset(cx, cy - minDim * 0.04f))
                }
                GameThumbStyle.LOCK -> {
                    drawCircle(p, minDim * 0.26f, Offset(cx, cy), style = Stroke(5f))
                    val angle = -0.9f
                    drawLine(Color.White, Offset(cx, cy), Offset(cx + cos(angle) * minDim * 0.2f, cy + sin(angle) * minDim * 0.2f), 5f, StrokeCap.Round)
                    drawCircle(s, minDim * 0.07f, Offset(cx + minDim * 0.18f, cy - minDim * 0.18f))
                }
                GameThumbStyle.ROCKET -> {
                    drawCircle(s.copy(alpha = 0.45f), minDim * 0.15f, Offset(cx - minDim * 0.16f, cy + minDim * 0.16f))
                    val path = Path().apply {
                        moveTo(cx + minDim * 0.22f, cy - minDim * 0.22f)
                        lineTo(cx + minDim * 0.08f, cy + minDim * 0.12f)
                        lineTo(cx - minDim * 0.12f, cy - minDim * 0.08f)
                        close()
                    }
                    drawPath(path, p)
                    drawCircle(Color.White, minDim * 0.06f, Offset(cx + minDim * 0.08f, cy - minDim * 0.08f))
                }
                GameThumbStyle.GEM -> {
                    val path = Path().apply {
                        moveTo(cx, cy - minDim * 0.28f)
                        lineTo(cx + minDim * 0.24f, cy)
                        lineTo(cx, cy + minDim * 0.28f)
                        lineTo(cx - minDim * 0.24f, cy)
                        close()
                    }
                    drawPath(path, p)
                    drawPath(path, Color.White.copy(alpha = 0.7f), style = Stroke(2.5f))
                }
                GameThumbStyle.CLOCK -> {
                    drawCircle(p, minDim * 0.27f, Offset(cx, cy), style = Stroke(4f))
                    drawLine(Color.White, Offset(cx, cy), Offset(cx, cy - minDim * 0.17f), 4f, StrokeCap.Round)
                    drawLine(s, Offset(cx, cy), Offset(cx + minDim * 0.14f, cy + minDim * 0.06f), 4f, StrokeCap.Round)
                }
                GameThumbStyle.TEXT, GameThumbStyle.TROPHY -> {
                    drawRoundRect(p.copy(alpha = 0.85f), Offset(cx - minDim * 0.28f, cy - minDim * 0.18f), Size(minDim * 0.56f, minDim * 0.10f), CornerRadius(5f, 5f))
                    drawRoundRect(s.copy(alpha = 0.85f), Offset(cx - minDim * 0.22f, cy), Size(minDim * 0.44f, minDim * 0.10f), CornerRadius(5f, 5f))
                    drawRoundRect(Color.White.copy(alpha = 0.7f), Offset(cx - minDim * 0.14f, cy + minDim * 0.18f), Size(minDim * 0.28f, minDim * 0.08f), CornerRadius(5f, 5f))
                }
            }
        }
    }
}
