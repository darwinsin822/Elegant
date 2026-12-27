/*
 * Copyright (C) 2026 DarwinSin (Darwin Pinargote Franco) — Elegant
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.runtime.Immutable

// ── Feature 1: Vinyl Studio ──────────────────────────────────────────────────

enum class TurntableRpm(
    val label: String,
    val shortLabel: String,
    val degreesPerSecond: Float,
) {
    RPM_33("33⅓ RPM · LP", "33⅓", 22f),
    RPM_45("45 RPM · Single", "45", 30f),
    RPM_78("78 RPM · Shellac", "78", 48f),
}

@Immutable
data class VinylStudioConfig(
    val rpm: TurntableRpm = TurntableRpm.RPM_33,
    val labelScale: Float = 0.56f,       // 0.38f..0.72f
    val grooveIntensity: Float = 0.85f,  // 0.2f..1.0f
    val sheenIntensity: Float = 0.78f,   // 0.1f..1.0f
)

// ── Feature 4: 12-Band Audiophile Equalizer + Preamp + Limiter ───────────────

val Equalizer12Frequencies: List<String> = listOf(
    "32", "64", "125", "250", "500", "1k", "2k", "4k", "6k", "8k", "12k", "16k",
)

enum class EqualizerPreset(
    val displayName: String,
    val bandsDb: List<Float>,
    val preampDb: Float = 0f,
) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f),
    VINYL_WARMTH("Vinyl Warmth", listOf(2.5f, 3f, 2f, 1f, 0.5f, 0f, -0.5f, -1f, -1.5f, -1f, -0.5f, -1f), -1f),
    BASS_BOOST("Bass Boost", listOf(5.5f, 5f, 3.5f, 1.5f, 0f, 0f, 0f, 0.5f, 1f, 1.5f, 1f, 0.5f), -3f),
    VOCAL_CLARITY("Vocal Clarity", listOf(-1f, -0.5f, 0f, 1f, 2.5f, 3.5f, 3f, 2f, 1f, 0.5f, 0f, -0.5f), -1.5f),
    STUDIO_REF("Studio Ref", listOf(0.5f, 0.5f, 0f, -0.5f, 0f, 0f, 0.5f, 1f, 1f, 1.5f, 1f, 0.5f), -0.5f),
    ROCK("Rock", listOf(3.5f, 2.5f, 1f, -0.5f, -1f, 0f, 1.5f, 2.5f, 3f, 3f, 2f, 1.5f), -2f),
    ELECTRONIC("Electronic", listOf(4.5f, 4f, 2f, 0f, -1f, 0f, 1f, 2f, 3f, 4f, 3.5f, 3f), -2.5f),
    LATE_NIGHT("Late Night", listOf(3f, 2.5f, 1f, 0f, 0f, 0.5f, 1f, 0.5f, -0.5f, -1f, -1.5f, -2f), -1.5f),
}

@Immutable
data class EqualizerStudioState(
    val enabled: Boolean = false,
    val activePreset: EqualizerPreset = EqualizerPreset.FLAT,
    val bandsDb: List<Float> = EqualizerPreset.FLAT.bandsDb,
    val preampDb: Float = 0f,
    val limiterEnabled: Boolean = true,
)

// ── Feature 5: ReplayGain & Volume Normalization ─────────────────────────────

enum class ReplayGainMode(
    val displayName: String,
    val shortLabel: String,
    val description: String,
) {
    OFF("Desactivado", "Off", "Sin ajuste de ganancia entre pistas"),
    TRACK("Pista", "Track", "Nivela cada canción al volumen objetivo"),
    ALBUM("Álbum", "Album", "Preserva la dinámica dentro de cada álbum"),
    SMART_AUTO("Smart Auto", "Auto", "Usa Álbum en cola secuencial y Pista en aleatorio"),
}

@Immutable
data class ReplayGainState(
    val mode: ReplayGainMode = ReplayGainMode.OFF,
    val fallbackGainDb: Float = -2.0f, // -12..+6 dB
)

// ── Feature 6: Per-DAC / Output Device Volume Memory & Safe Cap ──────────────

enum class OutputDeviceKind(
    val displayName: String,
    val defaultSafeCapPercent: Int,
) {
    PHONE("Altavoz del teléfono", 100),
    WIRED("Auriculares con cable", 85),
    BLUETOOTH("Bluetooth", 90),
    USB_DAC("USB DAC Direct", 75),
}

@Immutable
data class DacVolumeMemoryState(
    val perDeviceMemoryEnabled: Boolean = true,
    val activeKind: OutputDeviceKind = OutputDeviceKind.PHONE,
    val safeCapByKind: Map<OutputDeviceKind, Int> = mapOf(
        OutputDeviceKind.PHONE to 100,
        OutputDeviceKind.WIRED to 85,
        OutputDeviceKind.BLUETOOTH to 90,
        OutputDeviceKind.USB_DAC to 75,
    ),
    val usbDirectPreferred: Boolean = false,
) {
    val activeSafeCapPercent: Int
        get() = safeCapByKind[activeKind] ?: activeKind.defaultSafeCapPercent
}

// ── Feature 7: 3-Track Lossless Look-Ahead Buffer Monitor ────────────────────

@Immutable
data class LookAheadTrackStatus(
    val title: String,
    val isReady: Boolean,
    val label: String,
)

// ── Feature 8: Lead-In Silence & Gapless Precision ───────────────────────────

val LeadInSilenceOptionsMs: List<Int> = listOf(0, 150, 300, 500)

@Immutable
data class PrecisionPlaybackState(
    val gaplessEnabled: Boolean = true,
    val sampleRateSwitching: Boolean = true,
    val leadInSilenceMs: Int = 0,
)

// ── Feature 10: Interactive A-B Loop & Session Fade-Out Timer ────────────────

@Immutable
data class ABLoopState(
    val pointA: Float? = null,
    val pointB: Float? = null,
) {
    val isActive: Boolean
        get() = pointA != null && pointB != null && pointB > pointA

    fun summaryLabel(): String =
        when {
            isActive -> "A-B ${(pointA!! * 100).toInt()}%–${(pointB!! * 100).toInt()}%"
            pointA != null -> "A ${(pointA * 100).toInt()}% · Toca B"
            else -> "A-B"
        }
}

val SessionTimerOptionsMinutes: List<Int> = listOf(0, 15, 30, 45, 60, 90)

@Immutable
data class ReChordStudioState(
    val vinyl: VinylStudioConfig = VinylStudioConfig(),
    val eq: EqualizerStudioState = EqualizerStudioState(),
    val replayGain: ReplayGainState = ReplayGainState(),
    val dac: DacVolumeMemoryState = DacVolumeMemoryState(),
    val precision: PrecisionPlaybackState = PrecisionPlaybackState(),
    val abLoop: ABLoopState = ABLoopState(),
    val sleepTimerMinutes: Int = 0,
)
