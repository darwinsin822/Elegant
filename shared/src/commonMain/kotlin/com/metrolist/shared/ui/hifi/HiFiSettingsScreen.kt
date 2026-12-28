/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */
@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@file:Suppress("ktlint:standard:no-wildcard-imports")

package com.metrolist.shared.ui.hifi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.metrolist.shared.equalizer.AudioSpectrumMeter
import com.metrolist.shared.equalizer.FilterType
import com.metrolist.shared.equalizer.ParametricEqualizer
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.hifi.HiFiBandConfig
import com.metrolist.shared.hifi.HiFiBitPerfectReason
import com.metrolist.shared.hifi.HiFiBitPerfectState
import com.metrolist.shared.hifi.HiFiConfigCodec
import com.metrolist.shared.hifi.HiFiEngine
import com.metrolist.shared.hifi.HiFiOutputRoute
import com.metrolist.shared.hifi.HiFiParameters
import com.metrolist.shared.hifi.HiFiPcmEncoding
import com.metrolist.shared.hifi.HiFiPreset
import com.metrolist.shared.hifi.HiFiProfile
import com.metrolist.shared.hifi.HiFiProfiles
import com.metrolist.shared.hifi.HiFiRuntime
import com.metrolist.shared.hifi.HiFiSourceFormat
import com.metrolist.shared.hifi.HiFiStatusSnapshot
import com.metrolist.shared.hifi.MAX_HIFI_FREQUENCY_HZ
import com.metrolist.shared.hifi.MAX_HIFI_GAIN_DB
import com.metrolist.shared.hifi.MIN_HIFI_FREQUENCY_HZ
import com.metrolist.shared.hifi.MIN_HIFI_GAIN_DB
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.ExpressiveSwitch
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.LocalSettingsPageBottomPadding
import com.metrolist.shared.ui.settings.SettingsChoice
import com.metrolist.shared.ui.settings.SettingsConfirmDialog
import com.metrolist.shared.ui.settings.SettingsControl
import com.metrolist.shared.ui.settings.SettingsGroupRegistration
import com.metrolist.shared.ui.settings.SettingsItemGroup
import com.metrolist.shared.ui.settings.SettingsItemRegistration
import com.metrolist.shared.ui.settings.SettingsMainSwitch
import com.metrolist.shared.ui.settings.settingsRowContainerColor
import com.metrolist.shared.ui.utils.segmentedGroupShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

@Composable
fun HiFiSettingsScreen(modifier: Modifier = Modifier) {
    val enabled = Settings.shared.hiFiEnabled
    val configRaw = Settings.shared.hiFiConfigJson
    val activePreference = Settings.shared.hiFiActiveProfile
    LaunchedEffect(enabled, configRaw, activePreference) { HiFiEngine.refresh() }
    val status = HiFiRuntime.state.value
    val config = remember(configRaw) { HiFiConfigCodec.decode(configRaw) }
    val profile = status.activeProfile
    val parameters = remember(profile, configRaw) { HiFiProfiles.parametersFor(profile, config).sanitized() }
    val editable = enabled && profile != HiFiProfile.PURE_HIFI
    val bottomPadding = LocalSettingsPageBottomPadding.current

    val meterLevels = remember { mutableStateOf(FloatArray(AudioSpectrumMeter.bandCount)) }
    val gainReduction = remember { mutableFloatStateOf(0f) }
    var sampleRate by remember { mutableIntStateOf(AudioSpectrumMeter.sampleRate) }
    DisposableEffect(Unit) {
        AudioSpectrumMeter.addConsumer()
        onDispose { AudioSpectrumMeter.removeConsumer() }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val currentReduction = AudioSpectrumMeter.gainReductionDb
            val levels = withContext(Dispatchers.Default) { AudioSpectrumMeter.levels() }
            if (!levels.contentEquals(meterLevels.value)) meterLevels.value = levels
            gainReduction.floatValue = maxOf(currentReduction, (gainReduction.floatValue - 0.3f).coerceAtLeast(0f))
            sampleRate = AudioSpectrumMeter.sampleRate
            delay(100)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsMainSwitch(
            title = stringResource(Res.string.hifi_engine_enabled),
            checked = enabled,
            onCheckedChange = { HiFiEngine.setEnabled(it) },
        )
        Text(
            text = stringResource(Res.string.hifi_engine_enabled_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (!enabled) {
            InfoBanner(Res.string.hifi_engine_off_summary)
        } else if (profile == HiFiProfile.PURE_HIFI) {
            InfoBanner(Res.string.hifi_pure_bypass_summary)
        }
        HiFiChoice(
            id = "hifi_profile",
            title = stringResource(Res.string.hifi_profiles),
            description = profileDescription(profile),
            footer = stringResource(Res.string.hifi_device_profiles),
            choices = HiFiProfile.entries.map { SettingsChoice(it.name, profileLabel(it)) },
            selected = profile.name,
            onSelect = { HiFiEngine.selectProfile(HiFiProfile.valueOf(it)) },
        )
        StatusCards(status)
        SpectrumCard(
            levels = meterLevels,
            gainReductionDb = gainReduction,
            sampleRate = sampleRate,
        )
        EqualizerSection(
            profile = profile,
            parameters = parameters,
            enabled = editable,
            levels = meterLevels,
            sampleRate = sampleRate.coerceAtLeast(8_000),
            onEditBand = { index, transform -> HiFiEngine.editBand(profile, index, transform) },
            onResetBand = { index ->
                val fallback = HiFiProfiles.defaults(profile).bands.getOrNull(index)
                if (fallback != null) HiFiEngine.editBand(profile, index) { fallback }
            },
        )
        AdvancedSection(
            profile = profile,
            parameters = parameters,
            enabled = editable,
            onUpdate = { transform -> HiFiEngine.updateSettings(profile, transform) },
        )
        PresetsSection(
            profile = profile,
            presets = config.presets,
            enabled = editable,
            onSave = { name -> HiFiEngine.savePreset(name, profile) },
            onApply = { id -> HiFiEngine.applyPreset(id, profile) },
            onDelete = { id -> HiFiEngine.deletePreset(id) },
        )
        ResetSection(
            enabled = enabled && profile != HiFiProfile.PURE_HIFI,
            canResetAll = enabled || configRaw.isNotEmpty(),
            onResetProfile = { HiFiEngine.resetProfile(profile) },
            onResetAll = { HiFiEngine.resetAllDefaults() },
        )
        Text(
            text = stringResource(Res.string.hifi_processing_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HiFiChoice(
    id: String,
    title: String,
    choices: List<SettingsChoice>,
    selected: String,
    description: String? = null,
    footer: String? = null,
    onSelect: (String) -> Unit,
) {
    val item =
        SettingsItemRegistration(
            id = id,
            title = title,
            description = description,
            control = SettingsControl.CHOICE,
            choices = choices,
            selectedChoiceId = selected,
            valueLabel = choices.first { it.id == selected }.label,
            onChoiceSelected = onSelect,
        )
    SettingsItemGroup(
        group = SettingsGroupRegistration(id, title, items = listOf(item), footer = footer),
        highlightedItemId = null,
        onSettingValueChanged = {},
        onItemClick = {},
        horizontalPadding = 0.dp,
        showHeading = false,
    )
}

@Composable
private fun InfoBanner(message: StringResource) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun StatusCards(status: HiFiStatusSnapshot) {
    val listSeparator = " " + stringResource(Res.string.hifi_list_separator) + " "
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionCard(last = false) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.hifi_status),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(if (status.dspActive) Res.string.hifi_dsp_active else Res.string.hifi_dsp_bypass),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.hifi_bit_perfect),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = bitPerfectStateLabel(status.bitPerfect.state),
                        style = MaterialTheme.typography.titleSmall,
                        color =
                            when (status.bitPerfect.state) {
                                HiFiBitPerfectState.CONFIRMED -> MaterialTheme.colorScheme.primary
                                HiFiBitPerfectState.DSP_ACTIVE -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                }
                Text(
                    text = bitPerfectReasonLabel(status.bitPerfect.reason),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SectionCard(first = false, last = false) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.hifi_source),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = sourceHeadline(status.source),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = sourceDetails(status.source, listSeparator),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val qualityLabel =
                    when {
                        !status.source.known -> stringResource(Res.string.hifi_source_unknown_quality)
                        status.source.lossless && status.source.hiRes -> stringResource(Res.string.hifi_source_hi_res)
                        status.source.lossless -> stringResource(Res.string.hifi_source_lossless)
                        else -> stringResource(Res.string.hifi_source_lossy)
                    }
                val hiResLabel =
                    when {
                        !status.source.known || status.source.hiRes -> qualityLabel
                        else -> qualityLabel + listSeparator + stringResource(Res.string.hifi_source_not_hi_res)
                    }
                Text(
                    text = hiResLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        SectionCard(first = false) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.hifi_output),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = status.output.name ?: stringResource(routeLabel(status.output.route)),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = outputDetails(status, listSeparator),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(if (status.output.offload) Res.string.hifi_offload_on else Res.string.hifi_offload_off),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SpectrumCard(
    levels: State<FloatArray>,
    gainReductionDb: State<Float>,
    sampleRate: Int,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.surfaceContainer
    val active by remember(levels) { derivedStateOf { levels.value.any { it > 0.001f } } }
    val weights =
        remember(sampleRate) {
            val span = ln(sampleRate.coerceAtLeast(8000) / 80.0)
            FloatArray(AudioSpectrumMeter.bandCount) { index ->
                0.55f + 0.45f * (ln(AudioSpectrumMeter.frequencies[index] / 40.0) / span).coerceIn(0.0, 1.0).toFloat()
            }
        }
    SectionCard(color = backgroundColor) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.hifi_spectrum),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.hifi_gain_reduction, formatDb(-gainReductionDb.value)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(backgroundColor),
            ) {
                val values = levels.value
                val count = values.size
                val gap = size.width * 0.01f
                val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
                for (index in 0 until count) {
                    val level = (values[index] * weights[index]).coerceIn(0f, 1f)
                    val x = index * (barWidth + gap)
                    val barHeight = (size.height * level).coerceAtLeast(1f)
                    drawRect(
                        color = barColor.copy(alpha = 0.35f + level * 0.55f),
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                    )
                }
            }
            if (!active) {
                Text(
                    text = stringResource(Res.string.hifi_spectrum_inactive),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EqualizerSection(
    profile: HiFiProfile,
    parameters: HiFiParameters,
    enabled: Boolean,
    levels: State<FloatArray>,
    sampleRate: Int,
    onEditBand: (Int, (HiFiBandConfig) -> HiFiBandConfig) -> Unit,
    onResetBand: (Int) -> Unit,
) {
    val bands = parameters.bands
    var selectedBand by remember { mutableIntStateOf(0) }
    LaunchedEffect(profile) { selectedBand = selectedBand.coerceIn(0, (bands.size - 1).coerceAtLeast(0)) }
    val safeSelected = selectedBand.coerceIn(0, (bands.size - 1).coerceAtLeast(0))
    val selected = bands.getOrNull(safeSelected) ?: return
    val preamp = parameters.effectivePreampDb
    var responsePoints by remember { mutableStateOf(emptyList<Pair<Float, Float>>()) }
    LaunchedEffect(parameters, sampleRate) {
        responsePoints =
            withContext(Dispatchers.Default) {
                val preview = ParametricEqualizer(sampleRate, 1, limiterEnabled = false)
                preview.update(parameters.toEqualizerProfile())
                val minFrequency = MIN_HIFI_FREQUENCY_HZ.toDouble()
                val maxFrequency = MAX_HIFI_FREQUENCY_HZ.toDouble()
                val span = ln(maxFrequency / minFrequency)
                List(160) { index ->
                    val fraction = index / 159.0
                    val frequency = minFrequency * exp(fraction * span)
                    val queryFrequency = frequency.coerceAtMost(sampleRate / 2.0 - 1.0).coerceAtLeast(1.0)
                    fraction.toFloat() to preview.responseDb(queryFrequency).toFloat()
                }
            }
    }
    val latestParameters by rememberUpdatedState(parameters)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val khzSuffix = stringResource(Res.string.hifi_unit_khz)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val backgroundColor = MaterialTheme.colorScheme.surfaceContainer
    val range = 30f
    val left = with(density) { 34.dp.toPx() }
    val right = with(density) { 8.dp.toPx() }
    val top = with(density) { 12.dp.toPx() }
    val bottom = with(density) { 22.dp.toPx() }
    val currentLeft by rememberUpdatedState(left)
    val currentRight by rememberUpdatedState(right)
    val currentTop by rememberUpdatedState(top)
    val currentBottom by rememberUpdatedState(bottom)
    val logSpan = (ln(MAX_HIFI_FREQUENCY_HZ / MIN_HIFI_FREQUENCY_HZ)).toFloat()
    val currentSpan by rememberUpdatedState(logSpan)
    val graphDescription = stringResource(Res.string.hifi_equalizer)

    fun xOf(
        frequencyHz: Float,
        width: Int,
    ): Float {
        val graphWidth = (width - currentLeft - currentRight).coerceAtLeast(1f)
        return currentLeft + (ln(frequencyHz.toDouble() / MIN_HIFI_FREQUENCY_HZ.toDouble()) / currentSpan.toDouble() * graphWidth).toFloat()
    }

    fun nearestBand(
        x: Float,
        width: Int,
    ): Int? {
        val current = latestParameters.bands
        if (current.isEmpty()) return null
        return current.indices.minByOrNull { index -> abs(xOf(current[index].frequencyHz, width) - x) }
    }

    fun updateBand(
        index: Int,
        gain: Float,
        frequency: Float,
    ) {
        if (!enabled) return
        val current = latestParameters.bands.getOrNull(index) ?: return
        val nextGain = gain.coerceIn(MIN_HIFI_GAIN_DB, MAX_HIFI_GAIN_DB)
        val nextFrequency = frequency.coerceIn(MIN_HIFI_FREQUENCY_HZ, MAX_HIFI_FREQUENCY_HZ)
        if (abs(current.gainDb - nextGain) < 0.005f && abs(current.frequencyHz - nextFrequency) < 0.5f) return
        onEditBand(index) { it.copy(gainDb = quantizeGain(nextGain), frequencyHz = quantizeFrequency(nextFrequency)) }
    }

    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.hifi_equalizer),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.hifi_auto_headroom, formatDb(-parameters.autoPreampDb)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!enabled) {
                Text(
                    text = stringResource(Res.string.hifi_equalizer_locked),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(232.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(backgroundColor)
                    .semantics { contentDescription = graphDescription }
                    .pointerInput(enabled, bands.size) {
                        detectTapGestures { position ->
                            if (enabled) nearestBand(position.x, size.width)?.let { selectedBand = it }
                        }
                    }.pointerInput(enabled, bands.size) {
                        if (!enabled) return@pointerInput
                        var dragIndex: Int? = null
                        var dragGain = 0f
                        var dragFrequency = 0f
                        detectDragGestures(
                            onDragStart = { position ->
                                dragIndex = nearestBand(position.x, size.width)
                                dragIndex?.let { index ->
                                    selectedBand = index
                                    val band = latestParameters.bands.getOrNull(index)
                                    dragGain = band?.gainDb ?: 0f
                                    dragFrequency = band?.frequencyHz ?: 1_000f
                                }
                            },
                            onDrag = { change, drag ->
                                val index = dragIndex ?: return@detectDragGestures
                                if (!enabled) return@detectDragGestures
                                change.consume()
                                val graphHeight = (size.height - currentTop - currentBottom).coerceAtLeast(1f)
                                val graphWidth = (size.width - currentLeft - currentRight).coerceAtLeast(1f)
                                val nextGain = (dragGain - drag.y * (2f * range / graphHeight)).coerceIn(MIN_HIFI_GAIN_DB, MAX_HIFI_GAIN_DB)
                                val factor = exp(drag.x / graphWidth * currentSpan)
                                val nextFrequency = (dragFrequency * factor).coerceIn(MIN_HIFI_FREQUENCY_HZ, MAX_HIFI_FREQUENCY_HZ)
                                dragGain = quantizeGain(nextGain)
                                dragFrequency = quantizeFrequency(nextFrequency)
                                updateBand(index, dragGain, dragFrequency)
                            },
                        )
                    },
            ) {
                val width = (size.width - left - right).coerceAtLeast(1f)
                val height = (size.height - top - bottom).coerceAtLeast(1f)

                fun x(frequency: Double): Float =
                    left +
                        (
                            ln(frequency / MIN_HIFI_FREQUENCY_HZ.toDouble()) /
                                ln(MAX_HIFI_FREQUENCY_HZ.toDouble() / MIN_HIFI_FREQUENCY_HZ.toDouble())
                        ).toFloat() *
                        width

                fun y(db: Float): Float = top + ((range - db) / (range * 2f) * height)

                listOf(31.25, 62.5, 125.0, 250.0, 500.0, 1_000.0, 2_000.0, 4_000.0, 8_000.0, 16_000.0).forEach { frequency ->
                    val px = x(frequency)
                    drawLine(gridColor, Offset(px, top), Offset(px, top + height))
                    val labelText = formatFrequencyLabel(frequency.toFloat(), khzSuffix)
                    val label = textMeasurer.measure(labelText, labelStyle)
                    drawText(label, topLeft = Offset(px - label.size.width / 2, top + height + 2.dp.toPx()))
                }
                listOf(range, 0f, -range).forEach { db ->
                    val py = y(db)
                    drawLine(gridColor, Offset(left, py), Offset(left + width, py), if (db == 0f) 2.dp.toPx() else 1.dp.toPx())
                    val label = textMeasurer.measure(formatSignedDb(db), labelStyle)
                    drawText(label, topLeft = Offset(0f, py - label.size.height / 2))
                }
                clipRect(left, top, left + width, top + height) {
                    val barWidth = 3.dp.toPx()
                    levels.value.forEachIndexed { index, level ->
                        val frequency = AudioSpectrumMeter.frequencies.getOrElse(index) { 1_000.0 }
                        val px = x(frequency)
                        if (level > 0.001f) {
                            drawRect(
                                color = lineColor.copy(alpha = 0.14f + level * 0.10f),
                                topLeft = Offset(px - barWidth / 2, top + height * (1 - level)),
                                size = Size(barWidth, height * level),
                            )
                        }
                    }
                    for (index in 1 until responsePoints.size) {
                        val start = responsePoints[index - 1]
                        val end = responsePoints[index]
                        drawLine(
                            color = lineColor,
                            start = Offset(left + start.first * width, y(start.second)),
                            end = Offset(left + end.first * width, y(end.second)),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                    bands.forEachIndexed { index, band ->
                        val px = x(band.frequencyHz.toDouble())
                        val py = y(band.gainDb + preamp)
                        val selectedBandOnGraph = index == safeSelected
                        if (band.enabled) {
                            if (selectedBandOnGraph) {
                                drawLine(lineColor.copy(alpha = 0.22f), Offset(left, py), Offset(left + width, py), 1.dp.toPx())
                                drawCircle(lineColor.copy(alpha = 0.18f), 12.dp.toPx(), Offset(px, py))
                            }
                            drawCircle(backgroundColor, if (selectedBandOnGraph) 8.dp.toPx() else 6.dp.toPx(), Offset(px, py))
                            drawCircle(
                                color = if (selectedBandOnGraph) lineColor else lineColor.copy(alpha = 0.65f),
                                radius = if (selectedBandOnGraph) 8.dp.toPx() else 6.dp.toPx(),
                                center = Offset(px, py),
                                style = Stroke(2.dp.toPx()),
                            )
                        } else {
                            drawCircle(gridColor, 5.dp.toPx(), Offset(px, py), style = Stroke(1.5.dp.toPx()))
                        }
                    }
                }
            }
            Text(
                text = stringResource(Res.string.hifi_band_selected, formatBandFrequency(selected.frequencyHz)),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                bands.forEachIndexed { index, band ->
                    val selectedChip = index == safeSelected
                    FilterChip(
                        selected = selectedChip,
                        onClick = { selectedBand = index },
                        label = {
                            Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(formatFrequencyLabel(band.frequencyHz, khzSuffix), style = MaterialTheme.typography.labelMedium)
                                Text(formatDb(band.gainDb), style = MaterialTheme.typography.labelSmall)
                            }
                        },
                    )
                }
            }
            if (enabled) {
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_band_gain),
                    valueLabel = stringResource(Res.string.hifi_value_db, formatDb(selected.gainDb)),
                    value = selected.gainDb,
                    range = MIN_HIFI_GAIN_DB..MAX_HIFI_GAIN_DB,
                    steps = 95,
                    onValueChange = { gain ->
                        onEditBand(safeSelected) { it.copy(gainDb = quantizeGain(gain)) }
                    },
                )
                val frequencyPosition = remember(selected.frequencyHz) { frequencyToSlider(selected.frequencyHz) }
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_band_frequency),
                    valueLabel = stringResource(Res.string.hifi_value_hz, formatBandFrequency(selected.frequencyHz)),
                    value = frequencyPosition,
                    range = 0f..1f,
                    onValueChange = { position ->
                        val frequency = sliderToFrequency(position)
                        onEditBand(safeSelected) { it.copy(frequencyHz = quantizeFrequency(frequency)) }
                    },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_band_q),
                    valueLabel = stringResource(Res.string.hifi_value_q, formatDecimal(selected.q)),
                    value = selected.q,
                    range = 0.1f..18f,
                    onValueChange = { q ->
                        onEditBand(safeSelected) { it.copy(q = (q.coerceIn(0.1f, 18f) * 10f).roundToInt() / 10f) }
                    },
                )
                SwitchRow(
                    title = stringResource(Res.string.hifi_band_enabled),
                    checked = selected.enabled,
                    enabled = enabled,
                ) { checked ->
                    onEditBand(safeSelected) { it.copy(enabled = checked) }
                }
                HiFiChoice(
                    id = "hifi_band_type",
                    title = stringResource(Res.string.hifi_band_type),
                    choices = FilterType.entries.map { SettingsChoice(it.name, stringResource(filterTypeLabel(it))) },
                    selected = selected.type.name,
                ) { type ->
                    onEditBand(safeSelected) { it.copy(type = FilterType.valueOf(type)) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = { onResetBand(safeSelected) },
                        shapes = ButtonDefaults.shapes(),
                    ) { Text(stringResource(Res.string.hifi_band_reset)) }
                }
            }
        }
    }
}

@Composable
private fun AdvancedSection(
    profile: HiFiProfile,
    parameters: HiFiParameters,
    enabled: Boolean,
    onUpdate: ((HiFiParameters) -> HiFiParameters) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(text = stringResource(Res.string.hifi_advanced), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(Res.string.hifi_dsp_chain_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) MetrolistIcons.Outlined.KeyboardArrowUp else MetrolistIcons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                )
            }
            if (expanded) {
                HorizontalDivider()
                if (!enabled) {
                    Text(
                        text = stringResource(Res.string.hifi_equalizer_locked),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_preamp),
                    valueLabel = stringResource(Res.string.hifi_value_db, formatDb(parameters.preampDb)),
                    value = parameters.preampDb,
                    range = -18f..6f,
                    steps = 47,
                    enabled = enabled,
                    onValueChange = { value -> onUpdate { it.copy(preampDb = quantizeGain(value)) } },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_bass_boost),
                    valueLabel = stringResource(Res.string.hifi_value_db, formatDb(parameters.bassBoostDb)),
                    value = parameters.bassBoostDb,
                    range = 0f..12f,
                    steps = 23,
                    enabled = enabled,
                    onValueChange = { value -> onUpdate { it.copy(bassBoostDb = quantizeGain(value)) } },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_bass_frequency),
                    valueLabel = stringResource(Res.string.hifi_value_hz, parameters.bassFrequencyHz.roundToInt().toString()),
                    value = parameters.bassFrequencyHz,
                    range = 30f..250f,
                    enabled = enabled,
                    onValueChange = { value -> onUpdate { it.copy(bassFrequencyHz = value.roundToInt().toFloat()) } },
                )
                SwitchRow(
                    title = stringResource(Res.string.hifi_compressor),
                    checked = parameters.compressorEnabled,
                    enabled = enabled,
                    onCheckedChange = { value -> onUpdate { it.copy(compressorEnabled = value) } },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_compressor_threshold),
                    valueLabel = stringResource(Res.string.hifi_value_db, formatDb(parameters.compressorThresholdDb)),
                    value = parameters.compressorThresholdDb,
                    range = -48f..0f,
                    enabled = enabled && parameters.compressorEnabled,
                    onValueChange = { value -> onUpdate { it.copy(compressorThresholdDb = formatHalfStep(value)) } },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_compressor_ratio),
                    valueLabel = stringResource(Res.string.hifi_value_ratio, formatDecimal(parameters.compressorRatio)),
                    value = parameters.compressorRatio,
                    range = 1f..10f,
                    enabled = enabled && parameters.compressorEnabled,
                    onValueChange = { value -> onUpdate { it.copy(compressorRatio = formatHalfStep(value)) } },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_compressor_attack),
                    valueLabel = stringResource(Res.string.hifi_value_ms, formatDecimal(parameters.compressorAttackMs)),
                    value = parameters.compressorAttackMs,
                    range = 0.5f..200f,
                    enabled = enabled && parameters.compressorEnabled,
                    onValueChange = { value -> onUpdate { it.copy(compressorAttackMs = formatHalfStep(value)) } },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_compressor_release),
                    valueLabel = stringResource(Res.string.hifi_value_ms, formatDecimal(parameters.compressorReleaseMs)),
                    value = parameters.compressorReleaseMs,
                    range = 10f..1_000f,
                    enabled = enabled && parameters.compressorEnabled,
                    onValueChange = { value -> onUpdate { it.copy(compressorReleaseMs = formatHalfStep(value)) } },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_spatial_amount),
                    valueLabel =
                        stringResource(
                            Res.string.hifi_value_percent,
                            (parameters.spatialAmount * 100f).roundToInt().toString(),
                            stringResource(Res.string.percent_symbol),
                        ),
                    value = parameters.spatialAmount,
                    range = 0f..1f,
                    enabled = enabled,
                    onValueChange = { value ->
                        onUpdate { it.copy(spatialAmount = (value.coerceIn(0f, 1f) * 100f).roundToInt() / 100f) }
                    },
                )
                SwitchRow(
                    title = stringResource(Res.string.hifi_limiter),
                    checked = parameters.limiterEnabled,
                    enabled = enabled,
                    onCheckedChange = { value -> onUpdate { it.copy(limiterEnabled = value) } },
                )
                HiFiSliderRow(
                    title = stringResource(Res.string.hifi_limiter_ceiling),
                    valueLabel = stringResource(Res.string.hifi_value_db, formatDb(parameters.limiterCeilingDb)),
                    value = parameters.limiterCeilingDb,
                    range = -6f..0f,
                    enabled = enabled && parameters.limiterEnabled,
                    onValueChange = { value -> onUpdate { it.copy(limiterCeilingDb = formatHalfStep(value).coerceIn(-6f, 0f)) } },
                )
                Text(
                    text = stringResource(Res.string.hifi_dsp_chain),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PresetsSection(
    profile: HiFiProfile,
    presets: List<HiFiPreset>,
    enabled: Boolean,
    onSave: (String) -> Unit,
    onApply: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var presetName by remember { mutableStateOf("") }
    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = stringResource(Res.string.hifi_presets), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(48) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = enabled,
                    label = { Text(stringResource(Res.string.hifi_preset_name)) },
                )
                FilledTonalButton(
                    onClick = {
                        if (presetName.isNotBlank()) {
                            onSave(presetName)
                            presetName = ""
                        }
                    },
                    enabled = enabled && presetName.isNotBlank(),
                    shapes = ButtonDefaults.shapes(),
                ) { Text(stringResource(Res.string.hifi_preset_save)) }
            }
            if (presets.isEmpty()) {
                Text(
                    text = stringResource(Res.string.hifi_no_presets),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            presets.forEach { preset ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { onApply(preset.id) },
                        enabled = enabled,
                        shapes = ButtonDefaults.shapes(),
                    ) { Text(stringResource(Res.string.hifi_preset_apply)) }
                    IconButton(onClick = { onDelete(preset.id) }) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Delete,
                            contentDescription = stringResource(Res.string.hifi_preset_delete),
                        )
                    }
                }
            }
            if (profile == HiFiProfile.PURE_HIFI) {
                Text(
                    text = stringResource(Res.string.hifi_equalizer_locked),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResetSection(
    enabled: Boolean,
    canResetAll: Boolean,
    onResetProfile: () -> Unit,
    onResetAll: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onResetProfile,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            shapes = ButtonDefaults.shapes(),
        ) { Text(stringResource(Res.string.hifi_reset_profile)) }
        OutlinedButton(
            onClick = { confirmReset = true },
            enabled = canResetAll,
            modifier = Modifier.weight(1f),
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) { Text(stringResource(Res.string.hifi_reset_all)) }
    }
    if (confirmReset) {
        SettingsConfirmDialog(
            title = stringResource(Res.string.hifi_reset_all),
            message = stringResource(Res.string.hifi_reset_all_confirm),
            confirmLabel = stringResource(Res.string.hifi_reset_all),
            onConfirm = onResetAll,
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun SectionCard(
    color: Color = MaterialTheme.colorScheme.settingsRowContainerColor(),
    first: Boolean = true,
    last: Boolean = true,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = segmentedGroupShape(first, last, pressed = false),
        color = color,
    ) {
        Box(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun HiFiSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptics = rememberMetrolistHaptics()
    Row(
        modifier =
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    haptics.toggle(it)
                    onCheckedChange(it)
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        ExpressiveSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun profileLabel(profile: HiFiProfile): String =
    stringResource(
        when (profile) {
            HiFiProfile.PURE_HIFI -> Res.string.hifi_profile_pure_hifi
            HiFiProfile.SPEAKER_PRO -> Res.string.hifi_profile_speaker_pro
            HiFiProfile.DEEP_BASS -> Res.string.hifi_profile_deep_bass
            HiFiProfile.STUDIO_PRO -> Res.string.hifi_profile_studio_pro
            HiFiProfile.SPATIAL_SOUND -> Res.string.hifi_profile_spatial_sound
            HiFiProfile.BALANCED -> Res.string.hifi_profile_balanced
        },
    )

@Composable
private fun profileDescription(profile: HiFiProfile): String =
    stringResource(
        when (profile) {
            HiFiProfile.PURE_HIFI -> Res.string.hifi_profile_pure_hifi_desc
            HiFiProfile.SPEAKER_PRO -> Res.string.hifi_profile_speaker_pro_desc
            HiFiProfile.DEEP_BASS -> Res.string.hifi_profile_deep_bass_desc
            HiFiProfile.STUDIO_PRO -> Res.string.hifi_profile_studio_pro_desc
            HiFiProfile.SPATIAL_SOUND -> Res.string.hifi_profile_spatial_sound_desc
            HiFiProfile.BALANCED -> Res.string.hifi_profile_balanced_desc
        },
    )

@Composable
private fun bitPerfectStateLabel(state: HiFiBitPerfectState): String =
    stringResource(
        when (state) {
            HiFiBitPerfectState.CONFIRMED -> Res.string.hifi_bit_perfect_confirmed
            HiFiBitPerfectState.NOT_VERIFIABLE -> Res.string.hifi_bit_perfect_not_verifiable
            HiFiBitPerfectState.UNAVAILABLE -> Res.string.hifi_bit_perfect_unavailable
            HiFiBitPerfectState.DSP_ACTIVE -> Res.string.hifi_bit_perfect_dsp_active
        },
    )

@Composable
private fun bitPerfectReasonLabel(reason: HiFiBitPerfectReason): String =
    stringResource(
        when (reason) {
            HiFiBitPerfectReason.CONFIRMED_HARDWARE_PATH -> Res.string.hifi_reason_confirmed_hardware_path
            HiFiBitPerfectReason.DSP_PROFILE_ACTIVE -> Res.string.hifi_reason_dsp_profile_active
            HiFiBitPerfectReason.LEGACY_DSP_ACTIVE -> Res.string.hifi_reason_legacy_dsp_active
            HiFiBitPerfectReason.NORMALIZATION_ACTIVE -> Res.string.hifi_reason_normalization_active
            HiFiBitPerfectReason.SILENCE_SKIP_ACTIVE -> Res.string.hifi_reason_silence_skip_active
            HiFiBitPerfectReason.SPEED_PITCH_ACTIVE -> Res.string.hifi_reason_speed_pitch_active
            HiFiBitPerfectReason.CROSSFADE_ACTIVE -> Res.string.hifi_reason_crossfade_active
            HiFiBitPerfectReason.VOLUME_SCALING -> Res.string.hifi_reason_volume_scaling
            HiFiBitPerfectReason.BLUETOOTH_OUTPUT -> Res.string.hifi_reason_bluetooth_output
            HiFiBitPerfectReason.LOSSY_SOURCE -> Res.string.hifi_reason_lossy_source
            HiFiBitPerfectReason.OUTPUT_FORMAT_MISMATCH -> Res.string.hifi_reason_output_format_mismatch
            HiFiBitPerfectReason.HARDWARE_PATH_UNVERIFIED -> Res.string.hifi_reason_hardware_path_unverified
        },
    )

@Composable
private fun routeLabel(route: HiFiOutputRoute): StringResource =
    when (route) {
        HiFiOutputRoute.BUILTIN_SPEAKER -> Res.string.hifi_route_builtin_speaker
        HiFiOutputRoute.WIRED_HEADSET -> Res.string.hifi_route_wired_headset
        HiFiOutputRoute.WIRED_HEADPHONES -> Res.string.hifi_route_wired_headphones
        HiFiOutputRoute.USB_HEADSET -> Res.string.hifi_route_usb_headset
        HiFiOutputRoute.USB_DEVICE -> Res.string.hifi_route_usb_device
        HiFiOutputRoute.BLUETOOTH_A2DP -> Res.string.hifi_route_bluetooth_a2dp
        HiFiOutputRoute.BLUETOOTH_SCO -> Res.string.hifi_route_bluetooth_sco
        HiFiOutputRoute.BLE -> Res.string.hifi_route_ble
        HiFiOutputRoute.HEARING_AID -> Res.string.hifi_route_hearing_aid
        HiFiOutputRoute.HDMI -> Res.string.hifi_route_hdmi
        HiFiOutputRoute.LINE_OUT -> Res.string.hifi_route_line_out
        HiFiOutputRoute.DOCK -> Res.string.hifi_route_dock
        HiFiOutputRoute.UNKNOWN -> Res.string.hifi_route_unknown
    }

@Composable
private fun filterTypeLabel(type: FilterType): StringResource =
    when (type) {
        FilterType.PK -> Res.string.hifi_filter_pk
        FilterType.LSC -> Res.string.hifi_filter_lsc
        FilterType.HSC -> Res.string.hifi_filter_hsc
        FilterType.LPQ -> Res.string.hifi_filter_lpq
        FilterType.HPQ -> Res.string.hifi_filter_hpq
    }

@Composable
private fun sourceHeadline(source: HiFiSourceFormat): String {
    if (!source.known && source.codec == null) return stringResource(Res.string.hifi_source_unknown)
    return source.codec?.uppercase() ?: source.mimeType ?: stringResource(Res.string.hifi_source_unknown)
}

@Composable
private fun sourceDetails(
    source: HiFiSourceFormat,
    separator: String,
): String {
    val parts = mutableListOf<String>()
    source.sampleRateHz?.let { parts.add(stringResource(Res.string.hifi_rate_khz, formatRate(it))) }
    source.bitDepth?.let { parts.add(stringResource(Res.string.hifi_bit_depth, it.toString())) }
    source.channels?.let { parts.add(stringResource(Res.string.hifi_channels, it.toString())) }
    return if (parts.isEmpty()) stringResource(Res.string.hifi_value_none) else parts.joinToString(separator)
}

@Composable
private fun outputDetails(
    status: HiFiStatusSnapshot,
    separator: String,
): String {
    val parts = mutableListOf<String>()
    parts.add(stringResource(routeLabel(status.output.route)))
    status.output.sampleRateHz?.let { parts.add(stringResource(Res.string.hifi_rate_khz, formatRate(it))) }
    if (status.output.encoding != HiFiPcmEncoding.UNKNOWN) {
        parts.add(
            stringResource(
                Res.string.hifi_bit_depth,
                status.output.encoding.bitDepth
                    .toString(),
            ),
        )
    }
    status.output.channelCount?.let { parts.add(stringResource(Res.string.hifi_channels, it.toString())) }
    return parts.joinToString(separator)
}

private fun formatRate(rateHz: Int): String {
    val khz = rateHz / 1000f
    return if (abs(khz - khz.roundToInt()) < 0.005f) khz.roundToInt().toString() else formatDecimal(khz)
}

private fun formatDecimal(value: Float): String {
    val rounded = (value * 10f).roundToInt() / 10f
    return if (abs(rounded - rounded.roundToInt()) < 0.001f) rounded.roundToInt().toString() else rounded.toString()
}

private fun formatDb(value: Float): String {
    val rounded = (value * 10f).roundToInt() / 10f
    val text = if (abs(rounded - rounded.roundToInt()) < 0.001f) rounded.roundToInt().toString() else rounded.toString()
    return if (rounded > 0f) "+$text" else text
}

private fun formatSignedDb(value: Float): String {
    val rounded = value.roundToInt()
    return if (rounded > 0) "+$rounded" else rounded.toString()
}

private fun formatBandFrequency(value: Float): String {
    val rounded = (value * 10f).roundToInt() / 10f
    return if (abs(rounded - rounded.roundToInt()) < 0.001f) rounded.roundToInt().toString() else rounded.toString()
}

private fun formatFrequencyLabel(
    value: Float,
    khzSuffix: String,
): String {
    if (value >= 1_000f) {
        val khz = value / 1_000f
        return formatDecimal(khz) + khzSuffix
    }
    return formatBandFrequency(value)
}

private fun quantizeGain(value: Float): Float = (value.coerceIn(MIN_HIFI_GAIN_DB, MAX_HIFI_GAIN_DB) * 2f).roundToInt() / 2f

private fun quantizeFrequency(value: Float): Float {
    val clamped = value.coerceIn(MIN_HIFI_FREQUENCY_HZ, MAX_HIFI_FREQUENCY_HZ)
    return if (clamped >= 1_000f) (clamped / 10f).roundToInt() * 10f else (clamped * 10f).roundToInt() / 10f
}

private fun formatHalfStep(value: Float): Float = (value * 2f).roundToInt() / 2f

private fun frequencyToSlider(frequencyHz: Float): Float {
    val minFrequency = MIN_HIFI_FREQUENCY_HZ.toDouble()
    val maxFrequency = MAX_HIFI_FREQUENCY_HZ.toDouble()
    val clamped = frequencyHz.coerceIn(MIN_HIFI_FREQUENCY_HZ, MAX_HIFI_FREQUENCY_HZ).toDouble()
    return (ln(clamped / minFrequency) / ln(maxFrequency / minFrequency)).toFloat().coerceIn(0f, 1f)
}

private fun sliderToFrequency(position: Float): Float {
    val clamped = position.coerceIn(0f, 1f).toDouble()
    val minFrequency = MIN_HIFI_FREQUENCY_HZ.toDouble()
    val maxFrequency = MAX_HIFI_FREQUENCY_HZ.toDouble()
    return (minFrequency * exp(clamped * ln(maxFrequency / minFrequency))).toFloat()
}
