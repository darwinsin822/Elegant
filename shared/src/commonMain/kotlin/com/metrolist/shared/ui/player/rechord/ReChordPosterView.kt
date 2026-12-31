/*
 * Copyright (C) 2026 ReChord / BitChord / Mochy Music / Auris Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.images.AsyncImage
import kotlin.math.roundToInt

/**
 * Clips the top full-bleed artwork with the exact sweeping concave upward curve
 * seen in the ReChord Poster skin (Screenshots #2 & #4).
 */
private class CurvedCoverBottomShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.72f)
            // Smooth upward sweeping bezier matching Screenshots #2 & #4
            cubicTo(
                x1 = w * 0.72f,
                y1 = h * 0.87f,
                x2 = w * 0.36f,
                y2 = h * 0.99f,
                x3 = 0f,
                y3 = h * 1.0f,
            )
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Poster skin artwork header + interactive curved seekbar.
 */
@Composable
fun ReChordPosterHeader(
    artworkUrl: Any?,
    progress: Float,
    currentTimeText: String,
    totalTimeText: String,
    palette: ReChordPalette,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val curveShape = remember { CurvedCoverBottomShape() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(370.dp),
    ) {
        // Full-bleed curved album art
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(curveShape)
                .background(palette.backgroundTop),
        ) {
            AsyncImage(
                url = artworkUrl as? String,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle bottom atmospheric gradient so curved bar pops
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.25f),
                            0.55f to Color.Transparent,
                            1.0f to palette.posterTintOverlay.copy(alpha = 0.45f),
                        ),
                    ),
            )
        }

        // Curved Seekbar Track hugging the exact bezier contour
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(onSeek) {
                    detectTapGestures { offset ->
                        val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek(fraction)
                    }
                }
                .pointerInput(onSeek) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek(fraction)
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            val padY = 10.dp.toPx()

            fun curvePoint(t: Float): Offset {
                val u = 1f - t
                // Match CurvedCoverBottomShape reversed (left -> right)
                val p0 = Offset(0f, h * 1.0f + padY)
                val p1 = Offset(w * 0.36f, h * 0.99f + padY)
                val p2 = Offset(w * 0.72f, h * 0.87f + padY)
                val p3 = Offset(w, h * 0.72f + padY)
                val x = u * u * u * p0.x + 3 * u * u * t * p1.x + 3 * u * t * t * p2.x + t * t * t * p3.x
                val y = u * u * u * p0.y + 3 * u * u * t * p1.y + 3 * u * t * t * p2.y + t * t * t * p3.y
                return Offset(x, y)
            }

            // Inactive background rail
            val trackPath = Path().apply {
                val p0 = curvePoint(0f)
                moveTo(p0.x, p0.y)
                val steps = 40
                for (i in 1..steps) {
                    val p = curvePoint(i.toFloat() / steps)
                    lineTo(p.x, p.y)
                }
            }
            drawPath(
                path = trackPath,
                color = palette.onBackground.copy(alpha = 0.24f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
            )

            // Active progress segment
            if (clampedProgress > 0.005f) {
                val activePath = Path().apply {
                    val p0 = curvePoint(0f)
                    moveTo(p0.x, p0.y)
                    val steps = (40 * clampedProgress).roundToInt().coerceAtLeast(1)
                    for (i in 1..steps) {
                        val t = (i.toFloat() / steps) * clampedProgress
                        val p = curvePoint(t)
                        lineTo(p.x, p.y)
                    }
                }
                drawPath(
                    path = activePath,
                    color = palette.accent,
                    style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Left & right timestamps tucked neatly clear of the right control stack
        Text(
            text = currentTimeText,
            color = palette.onBackgroundMuted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 10.dp),
        )
        Text(
            text = totalTimeText,
            color = palette.onBackgroundMuted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 82.dp, bottom = 10.dp),
        )
    }
}

/**
 * Large expressive word-by-word glowing synced lyrics matching Screenshots #2 & #4.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReChordExpressivePosterLyrics(
    currentLineText: String,
    activeWordIndex: Int,
    secondaryLineText: String?,
    palette: ReChordPalette,
    modifier: Modifier = Modifier,
) {
    val words = remember(currentLineText) {
        currentLineText
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 82.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        if (words.isEmpty()) {
            Text(
                text = "Las palabras están en camino",
                color = palette.onBackgroundMuted,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                words.forEachIndexed { index, word ->
                    val isPast = index < activeWordIndex
                    val isActive = index == activeWordIndex
                    val wordColor by animateColorAsState(
                        targetValue = when {
                            isActive -> Color.White
                            isPast -> palette.onBackground.copy(alpha = 0.88f)
                            else -> palette.onBackground.copy(alpha = 0.34f)
                        },
                        animationSpec = tween(durationMillis = 220),
                        label = "lyricWordColor",
                    )
                    val wordScale by animateFloatAsState(
                        targetValue = if (isActive) 1.07f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
                        label = "lyricWordScale",
                    )

                    Text(
                        text = word,
                        style = TextStyle(
                            color = wordColor,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            shadow = if (isActive) {
                                Shadow(
                                    color = palette.accent.copy(alpha = 0.85f),
                                    offset = Offset.Zero,
                                    blurRadius = 22f,
                                )
                            } else {
                                null
                            },
                        ),
                        modifier = Modifier.graphicsLayer {
                            scaleX = wordScale
                            scaleY = wordScale
                        },
                    )
                }
            }
        }

        if (!secondaryLineText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = secondaryLineText,
                color = palette.onBackground.copy(alpha = 0.72f),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
