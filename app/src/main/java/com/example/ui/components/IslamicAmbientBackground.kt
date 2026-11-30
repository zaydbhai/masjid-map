package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.LocalReadingTypography

/**
 * Wraps screen content with a serene, ultra-subtle Islamic geometric star-lattice watermark
 * background so every tab feels architecturally cohesive without ever interfering with text legibility.
 */
@Composable
fun IslamicAmbientBackground(
    modifier: Modifier = Modifier,
    patternAlpha: Float? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val reading = LocalReadingTypography.current
    val bgColor = MaterialTheme.colorScheme.background
    val isDarkSurface = bgColor.luminance() < 0.35f || isSystemInDarkTheme() && bgColor.luminance() < 0.5f

    val effectiveAlpha = when {
        reading.highContrastLargePrint -> 0.025f
        patternAlpha != null -> patternAlpha
        isDarkSurface -> 0.06f
        else -> 0.14f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_islamic_bg_pattern),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = if (isDarkSurface) {
                ColorFilter.tint(MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
            } else {
                null
            },
            modifier = Modifier
                .matchParentSize()
                .alpha(effectiveAlpha)
        )

        // Subtle atmospheric gradient glow near the top without muting text contrast
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkSurface) 0.06f else 0.03f),
                            Color.Transparent,
                            bgColor.copy(alpha = 0.28f)
                        )
                    )
                )
        )

        content()
    }
}

/**
 * Adds subtle architectural mosque arch & mashrabiya lattice depth inside dark emerald hero banners
 * (e.g., Prayer Hero Card, Listening Surah Banner, Continuous Mushaf Bismillah Header).
 */
@Composable
fun BoxScope.IslamicHeroBackdropOverlay(
    alpha: Float = 0.24f
) {
    Image(
        painter = painterResource(id = R.drawable.img_islamic_hero_arch),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .matchParentSize()
            .alpha(alpha)
    )
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.52f)
                    )
                )
            )
    )
}
