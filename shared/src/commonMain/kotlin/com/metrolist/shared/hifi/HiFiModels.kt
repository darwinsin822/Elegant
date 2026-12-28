/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.hifi

import com.metrolist.shared.equalizer.EqualizerProfile
import com.metrolist.shared.equalizer.FilterType
import com.metrolist.shared.equalizer.ParametricEqBand
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val MAX_HIFI_BANDS = 10
const val MIN_HIFI_FREQUENCY_HZ = 20f
const val MAX_HIFI_FREQUENCY_HZ = 20_000f
const val MIN_HIFI_GAIN_DB = -24f
const val MAX_HIFI_GAIN_DB = 24f
const val MIN_HIFI_Q = 0.1f
const val MAX_HIFI_Q = 18f
const val MAX_HIFI_AUTO_HEADROOM_DB = 12f

@Serializable
enum class HiFiProfile {
    PURE_HIFI,
    SPEAKER_PRO,
    DEEP_BASS,
    STUDIO_PRO,
    SPATIAL_SOUND,
    BALANCED,
}

@Serializable
data class HiFiBandConfig(
    val frequencyHz: Float,
    val gainDb: Float = 0f,
    val q: Float = 1.41f,
    val type: FilterType = FilterType.PK,
    val enabled: Boolean = true,
) {
    fun sanitized(): HiFiBandConfig =
        HiFiBandConfig(
            frequencyHz = frequencyHz.safe().coerceIn(MIN_HIFI_FREQUENCY_HZ, MAX_HIFI_FREQUENCY_HZ),
            gainDb = gainDb.safe().coerceIn(MIN_HIFI_GAIN_DB, MAX_HIFI_GAIN_DB),
            q = q.safe(1.41f).coerceIn(MIN_HIFI_Q, MAX_HIFI_Q),
            type = type,
            enabled = enabled,
        )

    fun toEqBand(): ParametricEqBand =
        ParametricEqBand(
            frequency = frequencyHz.sanitizedFrequency().toDouble(),
            gain = gainDb.safe().coerceIn(MIN_HIFI_GAIN_DB, MAX_HIFI_GAIN_DB).toDouble(),
            q = q.safe(1.41f).coerceIn(MIN_HIFI_Q, MAX_HIFI_Q).toDouble(),
            filterType = type,
            enabled = enabled,
        )

    val isIdentity: Boolean
        get() =
            !enabled ||
                (
                    type != FilterType.LPQ && type != FilterType.HPQ &&
                        gainDb.safe() == 0f
                )

    private fun Float.safe(fallback: Float = 0f): Float = if (isFinite()) this else fallback

    private fun Float.sanitizedFrequency(): Float = safe(1_000f).coerceIn(MIN_HIFI_FREQUENCY_HZ, MAX_HIFI_FREQUENCY_HZ)
}

fun defaultHiFiBands(): List<HiFiBandConfig> {
    val centers = floatArrayOf(31f, 62.5f, 125f, 250f, 500f, 1_000f, 2_000f, 4_000f, 8_000f, 16_000f)
    return centers.map { HiFiBandConfig(frequencyHz = it) }
}

@Serializable
data class HiFiParameters(
    val bands: List<HiFiBandConfig> = defaultHiFiBands(),
    val preampDb: Float = 0f,
    val bassBoostDb: Float = 0f,
    val bassFrequencyHz: Float = 80f,
    val compressorEnabled: Boolean = false,
    val compressorThresholdDb: Float = -18f,
    val compressorRatio: Float = 2f,
    val compressorAttackMs: Float = 10f,
    val compressorReleaseMs: Float = 150f,
    val spatialAmount: Float = 0f,
    val limiterEnabled: Boolean = true,
    val limiterCeilingDb: Float = -0.1f,
) {
    fun sanitized(): HiFiParameters {
        val safeBands =
            bands
                .take(MAX_HIFI_BANDS)
                .map { it.sanitized() }
                .ifEmpty { defaultHiFiBands() }
        return HiFiParameters(
            bands = safeBands,
            preampDb = preampDb.safe().coerceIn(-18f, 6f),
            bassBoostDb = bassBoostDb.safe().coerceIn(0f, 12f),
            bassFrequencyHz = bassFrequencyHz.safe(80f).coerceIn(30f, 250f),
            compressorEnabled = compressorEnabled,
            compressorThresholdDb = compressorThresholdDb.safe(-18f).coerceIn(-48f, 0f),
            compressorRatio = compressorRatio.safe(2f).coerceIn(1f, 20f),
            compressorAttackMs = compressorAttackMs.safe(10f).coerceIn(0.5f, 200f),
            compressorReleaseMs = compressorReleaseMs.safe(150f).coerceIn(10f, 2_000f),
            spatialAmount = spatialAmount.safe().coerceIn(0f, 1f),
            limiterEnabled = limiterEnabled,
            limiterCeilingDb = limiterCeilingDb.safe(-0.1f).coerceIn(-6f, 0f),
        )
    }

    val autoPreampDb: Float
        get() {
            var bandBoost = 0f
            for (band in bands) {
                if (band.enabled && band.type != FilterType.LPQ && band.type != FilterType.HPQ) {
                    bandBoost += maxOf(0f, band.gainDb)
                }
            }
            val bassBoost = maxOf(0f, bassBoostDb)
            return (bandBoost + bassBoost).coerceIn(0f, MAX_HIFI_AUTO_HEADROOM_DB)
        }

    val effectivePreampDb: Float
        get() = (preampDb - autoPreampDb).coerceIn(-36f, 6f)

    val isIdentity: Boolean
        get() =
            bands.all { it.isIdentity } &&
                preampDb == 0f &&
                bassBoostDb == 0f &&
                !compressorEnabled &&
                spatialAmount == 0f &&
                !limiterEnabled

    fun toEqualizerProfile(): EqualizerProfile {
        val eqBands =
            buildList {
                bands.forEach { if (it.enabled) add(it.toEqBand()) }
                if (bassBoostDb > 0.001f) {
                    add(
                        ParametricEqBand(
                            frequency = bassFrequencyHz.toDouble(),
                            gain = bassBoostDb.toDouble(),
                            q = 0.707,
                            filterType = FilterType.LSC,
                            enabled = true,
                        ),
                    )
                }
            }
        return EqualizerProfile(
            id = "hifi_effective",
            name = "Elegant Hi-Fi Engine",
            bands = eqBands,
            preamp = effectivePreampDb.toDouble(),
        )
    }

    private fun Float.safe(fallback: Float = 0f): Float = if (isFinite()) this else fallback
}

@Serializable
data class HiFiPreset(
    val id: String,
    val name: String,
    val parameters: HiFiParameters,
)

@Serializable
data class HiFiConfig(
    val overrides: Map<String, HiFiParameters> = emptyMap(),
    val presets: List<HiFiPreset> = emptyList(),
    val deviceProfiles: Map<String, String> = emptyMap(),
) {
    fun sanitized(): HiFiConfig =
        HiFiConfig(
            overrides =
                overrides.entries
                    .filter { it.key in HiFiProfile.entries.map(HiFiProfile::name) }
                    .associate { it.key to it.value.sanitized() },
            presets =
                presets
                    .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                    .take(64)
                    .map { it.copy(name = it.name.trim().take(48), parameters = it.parameters.sanitized()) },
            deviceProfiles =
                deviceProfiles.entries
                    .filter { it.key.isNotBlank() && it.value in HiFiProfile.entries.map(HiFiProfile::name) }
                    .associate { it.key.take(120) to it.value },
        )
}

object HiFiProfiles {
    fun defaults(profile: HiFiProfile): HiFiParameters =
        when (profile) {
            HiFiProfile.PURE_HIFI -> {
                HiFiParameters(
                    bands = defaultHiFiBands(),
                    compressorEnabled = false,
                    spatialAmount = 0f,
                    limiterEnabled = false,
                    limiterCeilingDb = 0f,
                )
            }

            HiFiProfile.BALANCED -> {
                HiFiParameters(
                    bands =
                        defaultHiFiBands().map { band ->
                            val gain =
                                when (band.frequencyHz) {
                                    62.5f -> 1.5f
                                    125f -> 0.5f
                                    250f -> -0.5f
                                    4_000f -> 0.5f
                                    8_000f -> 1f
                                    else -> 0f
                                }
                            band.copy(gainDb = gain)
                        },
                    limiterEnabled = true,
                    limiterCeilingDb = -0.1f,
                )
            }

            HiFiProfile.SPEAKER_PRO -> {
                HiFiParameters(
                    bands =
                        defaultHiFiBands().map { band ->
                            when (band.frequencyHz) {
                                31f -> band.copy(frequencyHz = 60f, gainDb = 0f, q = 0.707f, type = FilterType.HPQ)
                                62.5f -> band.copy(gainDb = -1.5f)
                                250f -> band.copy(gainDb = -1f)
                                1_000f -> band.copy(gainDb = 0.5f)
                                2_000f -> band.copy(gainDb = 1.5f)
                                4_000f -> band.copy(gainDb = 1.5f)
                                8_000f -> band.copy(gainDb = 0.5f)
                                else -> band
                            }
                        },
                    preampDb = -1f,
                    compressorEnabled = true,
                    compressorThresholdDb = -20f,
                    compressorRatio = 2.5f,
                    compressorAttackMs = 15f,
                    compressorReleaseMs = 180f,
                    spatialAmount = 0f,
                    limiterEnabled = true,
                    limiterCeilingDb = -0.5f,
                )
            }

            HiFiProfile.DEEP_BASS -> {
                HiFiParameters(
                    bands =
                        defaultHiFiBands().map { band ->
                            when (band.frequencyHz) {
                                62.5f -> band.copy(gainDb = 3f, q = 1.1f)
                                125f -> band.copy(gainDb = 1f)
                                250f -> band.copy(gainDb = -1f)
                                2_000f -> band.copy(gainDb = 0.5f)
                                8_000f -> band.copy(gainDb = 0.5f)
                                else -> band
                            }
                        },
                    preampDb = -1f,
                    bassBoostDb = 3.5f,
                    bassFrequencyHz = 55f,
                    compressorEnabled = false,
                    spatialAmount = 0f,
                    limiterEnabled = true,
                    limiterCeilingDb = -0.5f,
                )
            }

            HiFiProfile.STUDIO_PRO -> {
                HiFiParameters(
                    bands = defaultHiFiBands(),
                    compressorEnabled = false,
                    spatialAmount = 0f,
                    limiterEnabled = true,
                    limiterCeilingDb = -0.1f,
                )
            }

            HiFiProfile.SPATIAL_SOUND -> {
                HiFiParameters(
                    bands =
                        defaultHiFiBands().map { band ->
                            when (band.frequencyHz) {
                                62.5f -> band.copy(gainDb = 0.5f)
                                250f -> band.copy(gainDb = -0.5f)
                                4_000f -> band.copy(gainDb = 0.5f)
                                else -> band
                            }
                        },
                    preampDb = -1f,
                    compressorEnabled = false,
                    spatialAmount = 0.35f,
                    limiterEnabled = true,
                    limiterCeilingDb = -0.5f,
                )
            }
        }

    fun parametersFor(
        profile: HiFiProfile,
        config: HiFiConfig,
    ): HiFiParameters {
        if (profile == HiFiProfile.PURE_HIFI) return defaults(profile)
        return (config.overrides[profile.name] ?: defaults(profile)).sanitized()
    }
}

object HiFiConfigCodec {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun decode(raw: String): HiFiConfig {
        if (raw.isBlank()) return HiFiConfig()
        return runCatching { json.decodeFromString<HiFiConfig>(raw).sanitized() }.getOrElse { HiFiConfig() }
    }

    fun encode(config: HiFiConfig): String = json.encodeToString(config.sanitized())
}
