/*
 * Copyright (C) 2026 ReChord / BitChord / Mochy Music / Auris Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.metrolist.shared.ui.icons.MetrolistIcons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val PipelineGold = Color(0xFFE8C882)
private val PipelineGoldGlow = Color(0xFFFFE7AD)
private val PipelineSurface = Color(0xFF0D0E12)
private val PipelineCard = Color(0xFF16181F)

/**
 * Displays the live Audio Pipeline modal exactly mirroring Screenshot #1:
 * animated Fidelity score ring + Track Info / Decoder / Resampler / Output
 * timeline with a travelling luminous pulse.
 */
@Composable
fun AudioPipelineDialog(
    info: AudioPipelineInfo,
    onDismiss: () -> Unit,
) {
    val scoreColor = when {
        info.fidelityScore >= 90 -> PipelineGold
        info.fidelityScore >= 70 -> Color(0xFFFFD166)
        else -> Color(0xFFFF8C69)
    }

    val animatedScore by animateFloatAsState(
        targetValue = info.fidelityScore.coerceIn(0, 100) / 100f,
        animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing),
        label = "fidelitySweep",
    )

    val pulseTransition = rememberInfiniteTransition(label = "signalPulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulsePos",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(PipelineSurface.copy(alpha = 0.96f))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(28.dp),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header
                Text(
                    text = "Audio Pipeline",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ruta de la señal en vivo, del decodificador a la salida",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                ) {
                    // Fidelity Score Hero Card
                    FidelityScoreCard(
                        info = info,
                        sweepFraction = animatedScore,
                        accentColor = scoreColor,
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // TRACK INFO Stage
                    PipelineStageRow(
                        icon = MetrolistIcons.Outlined.Description,
                        title = "TRACK INFO",
                        pulseProgress = pulseProgress,
                        isLast = false,
                        rows = buildList {
                            add("Source" to info.source)
                            add("Format" to info.format)
                            add("Bit Depth" to "${info.bitDepth}-bit")
                            add("Sample Rate" to info.sampleRateLabel)
                            add("Bitrate" to "${info.bitrateKbps} kbps")
                            add("PCM Data Rate" to "${info.pcmDataRateKbps} kbps")
                            add("Channels" to info.channelsLabel)
                        },
                    )

                    // DECODER Stage
                    PipelineStageRow(
                        icon = MetrolistIcons.Outlined.Info,
                        title = "DECODER",
                        pulseProgress = (pulseProgress + 0.35f) % 1f,
                        isLast = false,
                        rows = listOf(
                            "Decoder Name" to info.decoderName,
                            "Format" to info.decoderFormat,
                        ),
                    )

                    // RESAMPLER Stage
                    PipelineStageRow(
                        icon = MetrolistIcons.Outlined.Tune,
                        title = "RESAMPLER",
                        pulseProgress = (pulseProgress + 0.68f) % 1f,
                        isLast = false,
                        rows = listOf(
                            "Clock" to info.resamplerStatus,
                        ),
                    )

                    // OUTPUT Stage
                    PipelineStageRow(
                        icon = MetrolistIcons.Outlined.Headphones,
                        title = "OUTPUT",
                        pulseProgress = 0f,
                        isLast = true,
                        rows = listOf(
                            "Device" to info.outputDeviceLabel,
                            "Mode" to info.outputBadge,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Bottom "Listo" button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Listo",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun FidelityScoreCard(
    info: AudioPipelineInfo,
    sweepFraction: Float,
    accentColor: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(PipelineCard.copy(alpha = 0.92f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(22.dp),
            )
            .padding(18.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Animated Fidelity Arc Gauge
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(92.dp)) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2f + 2f
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)

                    // Background track arc
                    drawArc(
                        color = Color.White.copy(alpha = 0.10f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    // Soft glow behind active arc
                    drawArc(
                        color = accentColor.copy(alpha = 0.28f),
                        startAngle = 135f,
                        sweepAngle = 270f * sweepFraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke + 6.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Crisp glowing active arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(accentColor, PipelineGoldGlow, accentColor),
                        ),
                        startAngle = 135f,
                        sweepAngle = 270f * sweepFraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = info.fidelityScore.toString(),
                        color = accentColor,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 28.sp,
                    )
                    Text(
                        text = "/ 100",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FIDELITY",
                    color = Color.White.copy(alpha = 0.50f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = info.qualityTitle,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(
                            width = 1.dp,
                            color = accentColor.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(50),
                        )
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = info.outputBadge,
                        color = accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = info.qualitySubtitle,
            color = Color.White.copy(alpha = 0.68f),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PipelineStageRow(
    icon: ImageVector,
    title: String,
    pulseProgress: Float,
    isLast: Boolean,
    rows: List<Pair<String, String>>,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top,
    ) {
        // Left timeline column (circular icon node + dynamic-height vertical rail + luminous pulse)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(38.dp)
                .fillMaxHeight(),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PipelineGold.copy(alpha = 0.10f))
                    .border(
                        width = 1.dp,
                        color = PipelineGold.copy(alpha = 0.35f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = PipelineGold,
                    modifier = Modifier.size(17.dp),
                )
            }

            if (!isLast) {
                Canvas(
                    modifier = Modifier
                        .width(6.dp)
                        .weight(1f)
                        .padding(vertical = 4.dp),
                ) {
                    val x = size.width / 2f
                    drawLine(
                        color = PipelineGold.copy(alpha = 0.22f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    val pulseY = size.height * pulseProgress
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, PipelineGoldGlow.copy(alpha = 0.65f), Color.Transparent),
                            center = Offset(x, pulseY),
                            radius = 12f,
                        ),
                        radius = 12f,
                        center = Offset(x, pulseY),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Right metadata content — crisp two-column aligned key/value rows
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = if (isLast) 8.dp else 18.dp),
        ) {
            Text(
                text = title,
                color = PipelineGold.copy(alpha = 0.80f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            rows.forEach { (label, value) ->
                if (value.length > 18) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                    ) {
                        Text(
                            text = label,
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = value,
                            color = Color.White.copy(alpha = 0.94f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = value,
                            color = Color.White.copy(alpha = 0.94f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (!isLast) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            }
        }
    }
}
