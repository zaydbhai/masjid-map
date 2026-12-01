package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReadingTypography
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * Wraps screen content with a serene, GPU-cached vector Islamic geometric star-lattice (Khatam)
 * watermark so every tab is architecturally cohesive with zero JPEG decoding or scroll jank.
 */
@Composable
fun IslamicAmbientBackground(
    modifier: Modifier = Modifier,
    patternAlpha: Float? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val reading = LocalReadingTypography.current
    val bgColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val isDarkSurface = bgColor.luminance() < 0.35f || (isSystemInDarkTheme() && bgColor.luminance() < 0.5f)

    val effectiveAlpha = when {
        reading.highContrastLargePrint -> 0.02f
        patternAlpha != null -> (patternAlpha * 0.45f).coerceIn(0.02f, 0.14f)
        isDarkSurface -> 0.065f
        else -> 0.055f
    }

    val lineColor = if (isDarkSurface) {
        primaryColor.copy(alpha = effectiveAlpha)
    } else {
        tertiaryColor.copy(alpha = effectiveAlpha)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val cellPx = 88.dp.toPx()
                    val half = cellPx * 0.5f
                    val starOuter = cellPx * 0.34f
                    val starInner = cellPx * 0.145f
                    val strokePx = 1.dp.toPx()

                    val cols = ceil(size.width / cellPx).toInt() + 1
                    val rows = ceil(size.height / cellPx).toInt() + 1

                    val latticePath = Path()
                    val accentPath = Path()

                    for (r in 0..rows) {
                        val cy = r * cellPx
                        for (c in 0..cols) {
                            val cx = c * cellPx
                            appendEightPointStar(latticePath, cx, cy, starOuter, starInner)
                            // Diagonal connecting lattice threads between adjacent star tips
                            if (c < cols && r < rows) {
                                val nx = cx + cellPx
                                val ny = cy + cellPx
                                accentPath.moveTo(cx + half, cy)
                                accentPath.lineTo(nx, cy + half)
                                accentPath.lineTo(cx + half, ny)
                                accentPath.lineTo(cx, cy + half)
                                accentPath.close()
                            }
                        }
                    }

                    val washBrush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (isDarkSurface) 0.06f else 0.03f),
                            Color.Transparent,
                            bgColor.copy(alpha = 0.22f)
                        )
                    )

                    onDrawBehind {
                        drawPath(
                            path = latticePath,
                            color = lineColor,
                            style = Stroke(width = strokePx)
                        )
                        drawPath(
                            path = accentPath,
                            color = lineColor.copy(alpha = lineColor.alpha * 0.65f),
                            style = Stroke(width = strokePx * 0.85f)
                        )
                        drawRect(brush = washBrush)
                    }
                }
        )

        content()
    }
}

/**
 * Adds crisp procedural pointed-arch mihrab and Rub el Hizb geometric linework inside emerald
 * hero banners with zero raster asset decoding.
 */
@Composable
fun BoxScope.IslamicHeroBackdropOverlay(
    alpha: Float = 0.24f
) {
    val lineColor = Color(0xFFF3D58A).copy(alpha = (alpha * 0.72f).coerceIn(0.06f, 0.28f))
    val primaryColor = MaterialTheme.colorScheme.primary

    Spacer(
        modifier = Modifier
            .matchParentSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val strokePx = 1.15.dp.toPx()

                // Pointed Islamic arch silhouette framing the hero
                val archPath = Path().apply {
                    val padX = w * 0.055f
                    val topY = h * 0.08f
                    val springY = h * 0.48f
                    val bottomY = h * 0.94f
                    val midX = w * 0.5f

                    moveTo(padX, bottomY)
                    lineTo(padX, springY)
                    cubicTo(
                        padX,
                        h * 0.24f,
                        midX - w * 0.14f,
                        h * 0.14f,
                        midX,
                        topY
                    )
                    cubicTo(
                        midX + w * 0.14f,
                        h * 0.14f,
                        w - padX,
                        h * 0.24f,
                        w - padX,
                        springY
                    )
                    lineTo(w - padX, bottomY)
                }

                // Subtle flanking Rub el Hizb star medallion on the right edge
                val starPath = Path()
                val starCx = w * 0.86f
                val starCy = h * 0.42f
                val starR = (h * 0.42f).coerceAtMost(72.dp.toPx())
                appendEightPointStar(starPath, starCx, starCy, starR, starR * 0.44f)

                val scrimBrush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.28f),
                        Color.Transparent,
                        primaryColor.copy(alpha = 0.40f)
                    )
                )

                onDrawBehind {
                    drawPath(
                        path = archPath,
                        color = lineColor,
                        style = Stroke(width = strokePx)
                    )
                    drawPath(
                        path = starPath,
                        color = lineColor.copy(alpha = lineColor.alpha * 0.75f),
                        style = Stroke(width = strokePx * 0.9f)
                    )
                    drawCircle(
                        color = lineColor.copy(alpha = lineColor.alpha * 0.55f),
                        radius = starR * 0.24f,
                        center = Offset(starCx, starCy),
                        style = Stroke(width = strokePx * 0.85f)
                    )
                    drawRect(brush = scrimBrush)
                }
            }
    )
}

private fun appendEightPointStar(
    path: Path,
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float
) {
    val points = 16
    val step = (Math.PI * 2.0 / points)
    for (i in 0 until points) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = i * step - Math.PI / 2.0
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}
