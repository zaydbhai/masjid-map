package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainTab
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun OnboardingSlideshowOverlay(
    tab: MainTab = MainTab.HOME,
    onStartWalkthrough: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slides = remember(tab) { WalkthroughCatalog.slidesFor(tab) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val safePadding = WindowInsets.safeDrawing.asPaddingValues()

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onSkip()
        }
    }

    val badgeLabel = when (tab) {
        MainTab.HOME -> "Masjid Map"
        MainTab.MASJIDS -> "Masjid Map · Masjids"
        MainTab.QURAN -> "Masjid Map · Al-Qur'an"
        MainTab.HADITH -> "Masjid Map · Hadith"
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("onboarding_slideshow_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(safePadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with subtle tab badge & Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("onboarding_skip_button")
                ) {
                    Text("Skip")
                }
            }

            // 3-Page Illustrated Slideshow
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) { page ->
                val slide = slides[page]
                OnboardingSlidePage(
                    tab = tab,
                    pageIndex = page,
                    slide = slide,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Bottom Pager Dots + Navigation Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(slides.size) { idx ->
                        val active = idx == pagerState.currentPage
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 28.dp else 8.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "dotWidth"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous slide",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val isLastPage = pagerState.currentPage == slides.lastIndex
                    Button(
                        onClick = {
                            if (isLastPage) {
                                onStartWalkthrough()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("onboarding_next_button")
                    ) {
                        Text(
                            text = if (isLastPage) "Start Guided Tour" else "Next",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingSlidePage(
    tab: MainTab,
    pageIndex: Int,
    slide: OnboardingSlideData,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OnboardingSlideIllustration(
            tab = tab,
            pageIndex = pageIndex,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = slide.kicker,
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = slide.description,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slide.highlights.forEach { tag ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingSlideIllustration(
    tab: MainTab,
    pageIndex: Int,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "onboardingIllustration")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val orbit by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbit"
    )

    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondary = MaterialTheme.colorScheme.secondary
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val outline = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.36f

            // Ambient layered architectural circles
            drawCircle(
                color = primaryContainer.copy(alpha = 0.48f - 0.14f * pulse),
                radius = baseR * (1.16f + 0.10f * pulse),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = surfaceLow,
                radius = baseR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = outline.copy(alpha = 0.5f),
                radius = baseR,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )

            when (tab) {
                MainTab.HOME -> when (pageIndex) {
                    0 -> {
                        val arcR = baseR * 0.68f
                        drawArc(
                            color = primary.copy(alpha = 0.25f),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(cx - arcR, cy - arcR + 10.dp.toPx()),
                            size = Size(arcR * 2f, arcR * 2f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        val sunAngle = (1.0 - (0.3 + 0.4 * pulse)) * PI
                        val sx = cx + (arcR * cos(sunAngle)).toFloat()
                        val sy = (cy + 10.dp.toPx()) - (arcR * sin(sunAngle)).toFloat()
                        drawCircle(color = secondaryContainer, radius = 11.dp.toPx(), center = Offset(sx, sy))
                        drawCircle(color = secondary, radius = 5.5.dp.toPx(), center = Offset(sx, sy))
                        rotate(degrees = orbit, pivot = Offset(cx, cy + 16.dp.toPx())) {
                            val needle = Path().apply {
                                moveTo(cx, cy - 18.dp.toPx())
                                lineTo(cx + 10.dp.toPx(), cy + 18.dp.toPx())
                                lineTo(cx, cy + 12.dp.toPx())
                                lineTo(cx - 10.dp.toPx(), cy + 18.dp.toPx())
                                close()
                            }
                            drawPath(path = needle, color = primary)
                        }
                    }
                    1 -> {
                        val cardW = baseR * 1.15f
                        val cardH = baseR * 0.85f
                        drawRoundRect(
                            color = primaryContainer,
                            topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f),
                            size = Size(cardW, cardH),
                            cornerRadius = CornerRadius(14.dp.toPx())
                        )
                        for (lineIdx in 0..2) {
                            val yLine = cy - cardH * 0.22f + lineIdx * 16.dp.toPx()
                            val halfSpan = cardW * (0.34f - lineIdx * 0.04f)
                            drawLine(
                                color = primary.copy(alpha = 0.78f),
                                start = Offset(cx - halfSpan, yLine),
                                end = Offset(cx + halfSpan, yLine),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        for (wave in 1..2) {
                            val waveR = baseR * (0.65f + wave * 0.18f + pulse * 0.06f)
                            drawArc(
                                color = secondary.copy(alpha = (0.75f - wave * 0.25f)),
                                startAngle = -135f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = Offset(cx - waveR, cy - waveR + 12.dp.toPx()),
                                size = Size(waveR * 2f, waveR * 2f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                    else -> {
                        for (node in 0..4) {
                            val theta = (node * 72f + orbit * 2f) * (PI / 180.0)
                            val rNode = baseR * 0.76f
                            val nx = cx + (rNode * cos(theta)).toFloat()
                            val ny = cy + (rNode * sin(theta)).toFloat()
                            drawLine(
                                color = primary.copy(alpha = 0.28f),
                                start = Offset(cx, cy),
                                end = Offset(nx, ny),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawCircle(
                                color = if (node % 2 == 0) primary else secondary,
                                radius = 6.dp.toPx(),
                                center = Offset(nx, ny)
                            )
                        }
                        drawCircle(color = primary, radius = baseR * 0.34f, center = Offset(cx, cy))
                    }
                }

                MainTab.MASJIDS -> when (pageIndex) {
                    0 -> {
                        // Subtle map grid + pulsing mosque radar beacon
                        for (i in -1..1) {
                            val delta = i * 24.dp.toPx()
                            drawLine(
                                color = outline.copy(alpha = 0.45f),
                                start = Offset(cx - baseR * 0.65f, cy + delta),
                                end = Offset(cx + baseR * 0.65f, cy + delta),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            drawLine(
                                color = outline.copy(alpha = 0.45f),
                                start = Offset(cx + delta, cy - baseR * 0.65f),
                                end = Offset(cx + delta, cy + baseR * 0.65f),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }
                        drawCircle(
                            color = primary.copy(alpha = 0.35f * (1f - pulse)),
                            radius = baseR * (0.28f + 0.45f * pulse),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                        drawCircle(color = primary, radius = 10.dp.toPx(), center = Offset(cx, cy))
                        drawCircle(color = secondary, radius = 5.dp.toPx(), center = Offset(cx + 30.dp.toPx(), cy - 22.dp.toPx()))
                        drawCircle(color = secondary, radius = 5.dp.toPx(), center = Offset(cx - 28.dp.toPx(), cy + 18.dp.toPx()))
                    }
                    1 -> {
                        // Masjid dome silhouette + Iqamah clock arc
                        drawArc(
                            color = primaryContainer,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(cx - 34.dp.toPx(), cy - 30.dp.toPx()),
                            size = Size(68.dp.toPx(), 60.dp.toPx())
                        )
                        drawRoundRect(
                            color = primary,
                            topLeft = Offset(cx - 38.dp.toPx(), cy),
                            size = Size(76.dp.toPx(), 26.dp.toPx()),
                            cornerRadius = CornerRadius(8.dp.toPx())
                        )
                        drawArc(
                            color = secondary,
                            startAngle = -90f,
                            sweepAngle = 180f + 90f * pulse,
                            useCenter = false,
                            topLeft = Offset(cx - baseR * 0.72f, cy - baseR * 0.72f),
                            size = Size(baseR * 1.44f, baseR * 1.44f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    else -> {
                        // Curved route path between user & masjid + rotating compass ring
                        val routePath = Path().apply {
                            moveTo(cx - 34.dp.toPx(), cy + 22.dp.toPx())
                            cubicTo(
                                cx - 10.dp.toPx(), cy - 32.dp.toPx(),
                                cx + 14.dp.toPx(), cy + 28.dp.toPx(),
                                cx + 34.dp.toPx(), cy - 20.dp.toPx()
                            )
                        }
                        drawPath(
                            path = routePath,
                            color = primary,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(color = secondary, radius = 7.dp.toPx(), center = Offset(cx - 34.dp.toPx(), cy + 22.dp.toPx()))
                        drawCircle(
                            color = primary.copy(alpha = 0.55f + 0.35f * pulse),
                            radius = 9.dp.toPx(),
                            center = Offset(cx + 34.dp.toPx(), cy - 20.dp.toPx())
                        )
                    }
                }

                MainTab.QURAN -> when (pageIndex) {
                    0 -> {
                        // Open twin Mushaf pages
                        val pageW = baseR * 0.54f
                        val pageH = baseR * 0.86f
                        drawRoundRect(
                            color = primaryContainer,
                            topLeft = Offset(cx - pageW - 4.dp.toPx(), cy - pageH / 2f),
                            size = Size(pageW, pageH),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                        drawRoundRect(
                            color = primaryContainer,
                            topLeft = Offset(cx + 4.dp.toPx(), cy - pageH / 2f),
                            size = Size(pageW, pageH),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                        for (row in 0..3) {
                            val y = cy - pageH * 0.28f + row * 12.dp.toPx()
                            drawLine(
                                color = primary.copy(alpha = 0.72f),
                                start = Offset(cx - pageW + 4.dp.toPx(), y),
                                end = Offset(cx - 10.dp.toPx(), y),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = primary.copy(alpha = 0.72f),
                                start = Offset(cx + 10.dp.toPx(), y),
                                end = Offset(cx + pageW - 4.dp.toPx(), y),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    1 -> {
                        // Tajwid color orbs + root prism ring
                        val ruleColors = listOf(primary, secondary, tertiary, primary.copy(alpha = 0.75f))
                        for (i in ruleColors.indices) {
                            val angle = (i * 90f + orbit * 2.5f) * (PI / 180.0)
                            val rx = cx + (baseR * 0.62f * cos(angle)).toFloat()
                            val ry = cy + (baseR * 0.62f * sin(angle)).toFloat()
                            drawCircle(color = ruleColors[i], radius = 8.dp.toPx(), center = Offset(rx, ry))
                        }
                        drawCircle(
                            color = primary.copy(alpha = 0.25f),
                            radius = baseR * 0.62f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(color = primaryContainer, radius = baseR * 0.30f, center = Offset(cx, cy))
                    }
                    else -> {
                        // Animated Qur'an audio equalizer bars
                        val heights = listOf(0.35f, 0.75f, 0.95f, 0.65f, 0.42f)
                        val barW = 7.dp.toPx()
                        val gap = 12.dp.toPx()
                        val startX = cx - ((heights.size - 1) * gap) / 2f
                        heights.forEachIndexed { idx, baseFrac ->
                            val dynamicFrac = (baseFrac + (if (idx % 2 == 0) 0.22f else -0.18f) * pulse)
                                .coerceIn(0.22f, 1.0f)
                            val barH = baseR * 0.82f * dynamicFrac
                            drawLine(
                                color = if (idx == 2) primary else secondary,
                                start = Offset(startX + idx * gap, cy - barH / 2f),
                                end = Offset(startX + idx * gap, cy + barH / 2f),
                                strokeWidth = barW,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                MainTab.HADITH -> when (pageIndex) {
                    0 -> {
                        // Stacked classical Hadith volumes
                        for (bookIdx in -1..1) {
                            val bx = cx + bookIdx * 18.dp.toPx()
                            val bh = baseR * (0.85f - kotlin.math.abs(bookIdx) * 0.1f)
                            drawRoundRect(
                                color = if (bookIdx == 0) primary else primaryContainer,
                                topLeft = Offset(bx - 7.dp.toPx(), cy - bh / 2f + orbit * bookIdx * 0.25f),
                                size = Size(14.dp.toPx(), bh),
                                cornerRadius = CornerRadius(5.dp.toPx())
                            )
                        }
                    }
                    1 -> {
                        // Narration card lines + animated magnifying ring
                        val cardW = baseR * 1.1f
                        val cardH = baseR * 0.8f
                        drawRoundRect(
                            color = primaryContainer,
                            topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f),
                            size = Size(cardW, cardH),
                            cornerRadius = CornerRadius(12.dp.toPx())
                        )
                        for (line in 0..2) {
                            val ly = cy - 14.dp.toPx() + line * 13.dp.toPx()
                            drawLine(
                                color = primary.copy(alpha = 0.65f),
                                start = Offset(cx - 26.dp.toPx(), ly),
                                end = Offset(cx + 22.dp.toPx(), ly),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        val lensCenter = Offset(cx + orbit * 1.1f, cy + 4.dp.toPx())
                        drawCircle(
                            color = secondary,
                            radius = 18.dp.toPx(),
                            center = lensCenter,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                    else -> {
                        // Orbiting Tasbeeh beads arc
                        val beadCount = 7
                        for (b in 0 until beadCount) {
                            val theta = ((b / beadCount.toFloat()) * 360f + orbit * 2f) * (PI / 180.0)
                            val bx = cx + (baseR * 0.68f * cos(theta)).toFloat()
                            val by = cy + (baseR * 0.68f * sin(theta)).toFloat()
                            drawCircle(
                                color = if (b == 0) secondary else primary.copy(alpha = 0.78f),
                                radius = if (b == 0) 7.5.dp.toPx() else 5.5.dp.toPx(),
                                center = Offset(bx, by)
                            )
                        }
                    }
                }
            }
        }

        // Crisp foreground Material icon anchor for instant legibility
        val badgeIcon = when (tab) {
            MainTab.HOME -> when (pageIndex) {
                0 -> Icons.Filled.Explore
                1 -> Icons.AutoMirrored.Filled.MenuBook
                else -> Icons.Filled.CloudDownload
            }
            MainTab.MASJIDS -> when (pageIndex) {
                0 -> Icons.Filled.LocationOn
                1 -> Icons.Outlined.Mosque
                else -> Icons.Filled.Explore
            }
            MainTab.QURAN -> when (pageIndex) {
                0 -> Icons.AutoMirrored.Filled.MenuBook
                1 -> Icons.Filled.Palette
                else -> Icons.Filled.GraphicEq
            }
            MainTab.HADITH -> when (pageIndex) {
                0 -> Icons.Filled.AutoStories
                1 -> Icons.Filled.Search
                else -> Icons.Filled.SelfImprovement
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-6).dp)
                .size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun InteractiveWalkthroughOverlay(
    steps: List<WalkthroughStep>,
    currentStepIndex: Int,
    registry: WalkthroughRegistry,
    onNextStep: () -> Unit,
    onPrevStep: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    val safeIndex = currentStepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val density = LocalDensity.current
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val rawTargetRect = registry.targetBounds[step.id]

    BackHandler {
        if (safeIndex > 0) onPrevStep() else onSkip()
    }

    val paddingPx = with(density) { 8.dp.toPx() }
    val paddedTarget = remember(rawTargetRect, paddingPx) {
        if (rawTargetRect != null) {
            Rect(
                left = (rawTargetRect.left - paddingPx).coerceAtLeast(0f),
                top = (rawTargetRect.top - paddingPx).coerceAtLeast(0f),
                right = rawTargetRect.right + paddingPx,
                bottom = rawTargetRect.bottom + paddingPx
            )
        } else {
            Rect(120f, 220f, 400f, 340f)
        }
    }

    val animatedRect by animateRectAsState(
        targetValue = paddedTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "spotlightRect"
    )

    val infinite = rememberInfiniteTransition(label = "walkthroughPulse")
    val pulseFrac by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseFrac"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    var cardHeightPx by remember { mutableStateOf(with(density) { 210.dp.roundToPx() }) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(safeIndex) {
                detectTapGestures { tapOffset ->
                    if (rawTargetRect != null && paddedTarget.contains(tapOffset)) {
                        if (safeIndex == steps.lastIndex) onFinish() else onNextStep()
                    }
                }
            }
            .testTag("walkthrough_overlay")
    ) {
        val totalW = with(density) { maxWidth.toPx() }
        val totalH = with(density) { maxHeight.toPx() }

        // Dimmed backdrop with smooth rounded spotlight cutout + pulsing animated halo
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.72f))

            if (rawTargetRect != null) {
                val cornerPx = 18.dp.toPx()
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animatedRect.left, animatedRect.top),
                    size = Size(animatedRect.width, animatedRect.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )

                // Expanding pulsing halo ring
                val expand = pulseFrac * 14.dp.toPx()
                drawRoundRect(
                    color = primaryColor.copy(alpha = (1f - pulseFrac) * 0.7f),
                    topLeft = Offset(animatedRect.left - expand, animatedRect.top - expand),
                    size = Size(animatedRect.width + expand * 2f, animatedRect.height + expand * 2f),
                    cornerRadius = CornerRadius(cornerPx + expand * 0.5f, cornerPx + expand * 0.5f),
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // Crisp primary highlight frame
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(animatedRect.left, animatedRect.top),
                    size = Size(animatedRect.width, animatedRect.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        // Place coach-mark card either below or above the spotlighted region cleanly
        val topMarginPx = with(density) { safeInsets.calculateTopPadding().toPx() + 12.dp.toPx() }
        val bottomMarginPx = with(density) { safeInsets.calculateBottomPadding().toPx() + 12.dp.toPx() }
        val gapPx = with(density) { 16.dp.toPx() }

        val spaceBelow = totalH - bottomMarginPx - (animatedRect.bottom + gapPx)
        val placeBelow = rawTargetRect == null || spaceBelow >= cardHeightPx
        val desiredY = if (rawTargetRect == null) {
            (totalH - cardHeightPx) / 2f
        } else if (placeBelow) {
            animatedRect.bottom + gapPx
        } else {
            animatedRect.top - gapPx - cardHeightPx
        }
        val maxY = (totalH - bottomMarginPx - cardHeightPx).coerceAtLeast(topMarginPx)
        val cardY = desiredY.coerceIn(topMarginPx, maxY).roundToInt()

        val cardHorizontalPadding = 20.dp
        val maxCardWidthPx = with(density) { 520.dp.toPx() }
        val cardOffsetX = ((totalW - totalW.coerceAtMost(maxCardWidthPx)) / 2f).roundToInt()

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .offset { IntOffset(cardOffsetX, cardY) }
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = cardHorizontalPadding)
                .onSizeChanged { sz -> cardHeightPx = sz.height }
                .pointerInput(Unit) { detectTapGestures { } }
                .testTag("walkthrough_coach_card")
        ) {
            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "coachContent"
            ) { idx ->
                val activeStep = steps[idx]
                val isLast = idx == steps.lastIndex
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${idx + 1} / ${steps.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = activeStep.badge.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.7.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("walkthrough_skip_button")
                        ) {
                            Text("Skip Tour")
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (idx + 1).toFloat() / steps.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                    )

                    Text(
                        text = activeStep.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = activeStep.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (idx > 0) {
                            OutlinedButton(
                                onClick = onPrevStep,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("walkthrough_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Previous tip",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Back")
                            }
                        }

                        Button(
                            onClick = { if (isLast) onFinish() else onNextStep() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("walkthrough_next_button")
                        ) {
                            Text(
                                text = if (isLast) "Finish Tour" else "Next",
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLast) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
