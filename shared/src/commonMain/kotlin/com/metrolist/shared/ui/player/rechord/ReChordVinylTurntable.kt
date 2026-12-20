/*
 * Copyright (C) 2026 ReChord / BitChord / Mochy Music / Auris Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.images.AsyncImage
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders the ReChord-inspired spinning vinyl disc positioned top-left (bleeding
 * gracefully off the left edge just like a classic hi-fi turntable) plus the
 * articulated brushed-silver metallic tonearm anchored top-right.
 */
@Composable
fun ReChordVinylTurntable(
    artworkUrl: Any?,
    isPlaying: Boolean,
    isPictureDisc: Boolean,
    finish: VinylDiscFinish,
    modifier: Modifier = Modifier,
    seedColor: Color = Color(0xFFE8C882),
    studioConfig: VinylStudioConfig = VinylStudioConfig(),
    currentProgress: Float = 0f,
    onScrub: ((Float) -> Unit)? = null,
) {
    // Accumulates smooth rotation controlled by Vinyl Studio RPM (33⅓ / 45 / 78)
    var rotationDegrees by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, studioConfig.rpm) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dtSec = (now - lastNanos) / 1_000_000_000f
                    rotationDegrees = (rotationDegrees + dtSec * studioConfig.rpm.degreesPerSecond) % 360f
                }
                lastNanos = now
            }
        }
    }

    val discScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.985f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "discScale",
    )

    val density = LocalDensity.current

    val latestProgress by rememberUpdatedState(currentProgress)
    val latestOnScrub by rememberUpdatedState(onScrub)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (onScrub != null) {
                    Modifier.pointerInput(Unit) {
                        var dragProgress = latestProgress
                        detectHorizontalDragGestures(
                            onDragStart = { dragProgress = latestProgress },
                            onHorizontalDrag = { _, dragAmount ->
                                val delta = dragAmount / size.width.coerceAtLeast(1) * 0.45f
                                dragProgress = (dragProgress + delta).coerceIn(0f, 1f)
                                rotationDegrees = (rotationDegrees + dragAmount * 0.35f) % 360f
                                latestOnScrub?.invoke(dragProgress)
                            },
                        )
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // Large disc sized to feel dramatic & bleed slightly past the left edge
        val discDiameterPx = minOf(widthPx * 1.18f, heightPx * 0.98f)
        val discRadiusPx = discDiameterPx / 2f
        val discCenterX = discRadiusPx * 0.44f
        val discCenterY = heightPx * 0.49f

        // Compute exact tonearm geometry so the stylus lands right on the playable vinyl grooves
        val pivotX = widthPx * 0.885f
        val pivotY = heightPx * 0.135f
        val grooveTargetX = discCenterX + discRadiusPx * 0.76f
        val grooveTargetY = discCenterY + discRadiusPx * 0.20f
        val armDx = (pivotX - grooveTargetX).coerceAtLeast(1f)
        val armDy = (grooveTargetY - pivotY).coerceAtLeast(1f)
        val targetArmLengthPx = hypot(armDx.toDouble(), armDy.toDouble()).toFloat() * 0.93f
        val playingAngle = Math.toDegrees(atan2(armDx.toDouble(), armDy.toDouble())).toFloat() + 2f

        val tonearmAngle by animateFloatAsState(
            targetValue = if (isPlaying) playingAngle else -8f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessVeryLow,
            ),
            label = "tonearmAngle",
        )

        val discSizeDp = with(density) { discDiameterPx.toDp() }
        val labelFactor = if (isPictureDisc) 0.96f else studioConfig.labelScale.coerceIn(0.38f, 0.72f)
        val centerLabelDiameterDp = with(density) { (discDiameterPx * labelFactor).toDp() }

        // Subtle Vinyl Studio RPM badge anchored top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 18.dp, top = 12.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.42f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = "${studioConfig.rpm.shortLabel} RPM",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Spinning Vinyl Container
        Box(
            modifier = Modifier
                .size(discSizeDp)
                .offset {
                    IntOffset(
                        x = (discCenterX - discRadiusPx).roundToInt(),
                        y = (discCenterY - discRadiusPx).roundToInt(),
                    )
                }
                .graphicsLayer {
                    scaleX = discScale
                    scaleY = discScale
                },
            contentAlignment = Alignment.Center,
        ) {
            // Drop shadow halo beneath record
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.65f),
                            Color.Black.copy(alpha = 0.25f),
                            Color.Transparent,
                        ),
                        center = center + Offset(6f, 12f),
                        radius = r * 1.03f,
                    ),
                    radius = r * 1.03f,
                    center = center + Offset(6f, 12f),
                )
            }

            if (isPictureDisc) {
                // Edge-to-edge rotating picture disc
                Box(
                    modifier = Modifier
                        .size(centerLabelDiameterDp)
                        .graphicsLayer { rotationZ = rotationDegrees }
                        .clip(CircleShape)
                        .background(Color(0xFF141416)),
                ) {
                    AsyncImage(
                        url = artworkUrl as? String,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // Translucent vinyl grooves + specular sheen layered over picture disc
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotationDegrees },
                ) {
                    drawPictureDiscGrooves()
                }
                // Stationary top-down anisotropic light sheen so lighting feels physically real
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawSpecularSheen(highlightColor = Color.White.copy(alpha = 0.20f))
                    drawCenterSpindle(outerColor = Color.White.copy(alpha = 0.22f))
                }
            } else {
                val (resolvedBase, resolvedGroove, resolvedHighlight) = finish.resolveColors(seedColor)
                // Classic metallic/obsidian/matte/dynamic vinyl disc with rotating grooves
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotationDegrees },
                ) {
                    drawClassicVinylSurface(resolvedBase, resolvedGroove, resolvedHighlight)
                }
                // Stationary anisotropic specular light sweep across the grooves
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawSpecularSheen(highlightColor = resolvedHighlight.copy(alpha = if (finish == VinylDiscFinish.MATTE_BLACK) 0.16f else 0.42f))
                }
                // Rotating center artwork label
                Box(
                    modifier = Modifier
                        .size(centerLabelDiameterDp)
                        .graphicsLayer { rotationZ = rotationDegrees }
                        .shadow(elevation = 6.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFF111113)),
                ) {
                    AsyncImage(
                        url = artworkUrl as? String,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // Label ring & spindle pin
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val labelRadius = size.minDimension * 0.28f
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = labelRadius,
                        style = Stroke(width = 2.5f),
                    )
                    drawCenterSpindle(outerColor = Color.Black.copy(alpha = 0.35f))
                }
            }
        }

        // Articulated Metallic Tonearm (top-right corner)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTonearm(angleDegrees = tonearmAngle, armLengthPx = targetArmLengthPx)
        }
    }
}

private fun DrawScope.drawClassicVinylSurface(
    baseColor: Color,
    grooveTint: Color,
    highlightColor: Color,
) {
    val radius = size.minDimension / 2f
    // Outer metallic rim + vinyl base
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to grooveTint,
            0.54f to grooveTint,
            0.56f to baseColor,
            0.84f to baseColor.copy(alpha = 0.92f),
            0.96f to grooveTint.copy(alpha = 0.95f),
            1.0f to highlightColor.copy(alpha = 0.55f),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )

    // Micro-grooves from label edge to outer rim
    val innerR = radius * 0.575f
    val outerR = radius * 0.965f
    val grooveCount = 56
    for (i in 0 until grooveCount) {
        val t = i.toFloat() / grooveCount
        val r = innerR + (outerR - innerR) * t
        // Subtle track-break gaps every ~12 grooves for authentic LP look
        val isTrackGap = i == 14 || i == 29 || i == 43
        drawCircle(
            color = if (isTrackGap) {
                Color.Black.copy(alpha = 0.48f)
            } else if (i % 2 == 0) {
                Color.Black.copy(alpha = 0.24f)
            } else {
                highlightColor.copy(alpha = 0.14f)
            },
            radius = r,
            center = center,
            style = Stroke(width = if (isTrackGap) 3.4f else 1.25f),
        )
    }

    // Fine outer bevel edge
    drawCircle(
        color = Color.White.copy(alpha = 0.28f),
        radius = radius * 0.985f,
        center = center,
        style = Stroke(width = 1.6f),
    )
}

private fun DrawScope.drawPictureDiscGrooves() {
    val radius = size.minDimension / 2f
    val innerR = radius * 0.22f
    val outerR = radius * 0.965f
    val grooveCount = 46
    for (i in 0 until grooveCount) {
        val t = i.toFloat() / grooveCount
        val r = innerR + (outerR - innerR) * t
        val isTrackGap = i == 15 || i == 31
        drawCircle(
            color = if (isTrackGap) {
                Color.Black.copy(alpha = 0.32f)
            } else if (i % 2 == 0) {
                Color.Black.copy(alpha = 0.11f)
            } else {
                Color.White.copy(alpha = 0.08f)
            },
            radius = r,
            center = center,
            style = Stroke(width = if (isTrackGap) 2.2f else 0.9f),
        )
    }
    // Clean dark edge ring
    drawCircle(
        color = Color.White.copy(alpha = 0.24f),
        radius = radius * 0.975f,
        center = center,
        style = Stroke(width = 2.0f),
    )
}

private fun DrawScope.drawSpecularSheen(highlightColor: Color) {
    val radius = size.minDimension / 2f
    drawCircle(
        brush = Brush.sweepGradient(
            0.0f to Color.Transparent,
            0.08f to highlightColor,
            0.16f to Color.Transparent,
            0.44f to Color.Transparent,
            0.54f to highlightColor.copy(alpha = highlightColor.alpha * 0.85f),
            0.64f to Color.Transparent,
            0.84f to Color.Transparent,
            0.91f to highlightColor.copy(alpha = highlightColor.alpha * 0.5f),
            1.0f to Color.Transparent,
            center = center,
        ),
        radius = radius * 0.97f,
        center = center,
    )
}

private fun DrawScope.drawCenterSpindle(outerColor: Color) {
    drawCircle(color = outerColor, radius = 14f, center = center)
    drawCircle(color = Color(0xFFD8D8DC), radius = 6.5f, center = center)
    drawCircle(color = Color(0xFF424248), radius = 2.5f, center = center)
}

private fun DrawScope.drawTonearm(
    angleDegrees: Float,
    armLengthPx: Float = size.height * 0.72f,
) {
    val pivot = Offset(x = size.width * 0.885f, y = size.height * 0.135f)
    val armLength = armLengthPx

    // Base mounting plinth (stationary dark rounded housing)
    drawRoundRect(
        color = Color(0xFF14151A).copy(alpha = 0.92f),
        topLeft = Offset(pivot.x - 36f, pivot.y - 44f),
        size = Size(72f, 118f),
        cornerRadius = CornerRadius(36f, 36f),
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.12f),
        topLeft = Offset(pivot.x - 36f, pivot.y - 44f),
        size = Size(72f, 118f),
        cornerRadius = CornerRadius(36f, 36f),
        style = Stroke(width = 1.5f),
    )

    // Small tonearm lock lever nub on right side of plinth
    drawLine(
        color = Color(0xFFC8CCD2),
        start = Offset(pivot.x + 12f, pivot.y + 42f),
        end = Offset(pivot.x + 32f, pivot.y + 52f),
        strokeWidth = 3f,
        cap = StrokeCap.Round,
    )
    drawCircle(
        color = Color(0xFFE6E9EE),
        radius = 4.5f,
        center = Offset(pivot.x + 32f, pivot.y + 52f),
    )

    // Rotating tonearm assembly around pivot
    rotate(degrees = angleDegrees, pivot = pivot) {
        // Soft shadow cast below arm
        val armEnd = Offset(pivot.x - armLength * 0.04f, pivot.y + armLength)
        drawLine(
            color = Color.Black.copy(alpha = 0.42f),
            start = pivot + Offset(6f, 10f),
            end = armEnd + Offset(8f, 14f),
            strokeWidth = 10f,
            cap = StrokeCap.Round,
        )

        // Counterweight cylinder behind pivot
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF8A8E96), Color(0xFFE8ECF2), Color(0xFF6B6F76)),
                startX = pivot.x - 16f,
                endX = pivot.x + 16f,
            ),
            topLeft = Offset(pivot.x - 16f, pivot.y - 68f),
            size = Size(32f, 36f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // Brushed metallic arm tube with realistic gentle bend toward headshell
        val armPath = Path().apply {
            moveTo(pivot.x, pivot.y - 34f)
            lineTo(pivot.x, pivot.y + armLength * 0.78f)
            quadraticTo(
                pivot.x,
                pivot.y + armLength * 0.87f,
                pivot.x - 24f,
                pivot.y + armLength * 0.94f,
            )
        }
        // Tube outer edge shadow
        drawPath(
            path = armPath,
            color = Color(0xFF565A62),
            style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Tube silver core highlight
        drawPath(
            path = armPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFB4B9C2), Color(0xFFF4F6F9), Color(0xFF8D929A)),
            ),
            style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Collar ring joining tube to headshell
        val neckCenter = Offset(pivot.x - 24f, pivot.y + armLength * 0.94f)
        rotate(degrees = 20f, pivot = neckCenter) {
            // Black metallic headshell
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF282A30), Color(0xFF101114)),
                    startY = neckCenter.y,
                    endY = neckCenter.y + 62f,
                ),
                topLeft = Offset(neckCenter.x - 14f, neckCenter.y - 2f),
                size = Size(28f, 56f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            // White stylus mounting screws
            drawCircle(
                color = Color(0xFFE0E2E6),
                radius = 2.6f,
                center = Offset(neckCenter.x - 5.5f, neckCenter.y + 18f),
            )
            drawCircle(
                color = Color(0xFFE0E2E6),
                radius = 2.6f,
                center = Offset(neckCenter.x + 5.5f, neckCenter.y + 18f),
            )
            // Curved finger-lift hook
            drawLine(
                color = Color(0xFFD8DCE2),
                start = Offset(neckCenter.x - 14f, neckCenter.y + 38f),
                end = Offset(neckCenter.x - 32f, neckCenter.y + 54f),
                strokeWidth = 3f,
                cap = StrokeCap.Round,
            )
        }

        // Gimbal pivot housing (top cap)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFE8ECF2), Color(0xFF9EA4AE), Color(0xFF60656E)),
                start = Offset(pivot.x - 22f, pivot.y - 26f),
                end = Offset(pivot.x + 22f, pivot.y + 26f),
            ),
            topLeft = Offset(pivot.x - 22f, pivot.y - 24f),
            size = Size(44f, 48f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawCircle(
            color = Color(0xFF3E424A),
            radius = 9f,
            center = pivot,
        )
        drawCircle(
            color = Color(0xFFC8CDD5),
            radius = 4f,
            center = pivot,
        )
    }
}
