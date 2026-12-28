/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.hifi

import androidx.compose.runtime.mutableStateOf
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlin.math.abs

const val DEFAULT_HIFI_DEVICE_KEY = "default"

enum class HiFiOutputRoute {
    BUILTIN_SPEAKER,
    WIRED_HEADSET,
    WIRED_HEADPHONES,
    USB_HEADSET,
    USB_DEVICE,
    BLUETOOTH_A2DP,
    BLUETOOTH_SCO,
    BLE,
    HEARING_AID,
    HDMI,
    LINE_OUT,
    DOCK,
    UNKNOWN,
    ;

    val isBluetooth: Boolean
        get() =
            this == BLUETOOTH_A2DP ||
                this == BLUETOOTH_SCO ||
                this == BLE ||
                this == HEARING_AID
}

enum class HiFiPcmEncoding(
    val bitDepth: Int,
) {
    PCM_8(8),
    PCM_16(16),
    PCM_24(24),
    PCM_32(32),
    PCM_FLOAT(32),
    UNKNOWN(0),
}

data class HiFiSourceFormat(
    val codec: String? = null,
    val mimeType: String? = null,
    val sampleRateHz: Int? = null,
    val bitDepth: Int? = null,
    val channels: Int? = null,
    val lossless: Boolean = false,
    val hiRes: Boolean = false,
    val known: Boolean = false,
)

data class HiFiOutputDevice(
    val key: String = DEFAULT_HIFI_DEVICE_KEY,
    val name: String? = null,
    val route: HiFiOutputRoute = HiFiOutputRoute.UNKNOWN,
    val sampleRateHz: Int? = null,
    val encoding: HiFiPcmEncoding = HiFiPcmEncoding.UNKNOWN,
    val channelCount: Int? = null,
    val offload: Boolean = false,
)

fun classifyHiFiSource(
    codec: String?,
    mimeType: String?,
    sampleRateHz: Int?,
    bitDepth: Int? = null,
    channels: Int? = null,
): HiFiSourceFormat {
    val normalizedCodec = codec?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    val normalizedMime = mimeType?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    val kind = audioCodecKind(normalizedCodec, normalizedMime)
    val known = kind != AudioCodecKind.UNKNOWN
    val lossless = kind == AudioCodecKind.LOSSLESS
    val validRate = sampleRateHz?.takeIf { it in 1..768_000 }
    val validDepth = bitDepth?.takeIf { it in 8..64 }
    return HiFiSourceFormat(
        codec = normalizedCodec,
        mimeType = normalizedMime,
        sampleRateHz = validRate,
        bitDepth = validDepth,
        channels = channels?.takeIf { it > 0 },
        lossless = lossless,
        // Hi-Res requires a lossless source above CD resolution; lossy streams never qualify.
        hiRes = lossless && ((validRate ?: 0) > 48_000 || (validDepth ?: 0) > 16),
        known = known,
    )
}

private enum class AudioCodecKind { LOSSLESS, LOSSY, UNKNOWN }

private fun audioCodecKind(
    codec: String?,
    mimeType: String?,
): AudioCodecKind {
    // WAV and Ogg are containers. Never infer a codec from their extensions.
    fun kind(value: String?) =
        when (
            value
                ?.substringBefore(';')
                ?.trim()
                ?.removePrefix("audio/")
                ?.removePrefix("x-")
                ?.substringBefore('.')
        ) {
            "flac", "alac", "lpcm", "pcm", "raw", "dsd" -> AudioCodecKind.LOSSLESS
            "aac", "mp4a", "mp3", "mpeg", "opus", "vorbis", "amr", "ac3", "eac3" -> AudioCodecKind.LOSSY
            else -> AudioCodecKind.UNKNOWN
        }
    val explicit = kind(codec)
    return if (explicit != AudioCodecKind.UNKNOWN) explicit else kind(mimeType)
}

fun PlaybackResource.toHiFiSourceFormat(): HiFiSourceFormat =
    classifyHiFiSource(
        codec = codecs ?: mimeType,
        mimeType = mimeType,
        sampleRateHz = sampleRate,
    )

enum class HiFiBitPerfectState {
    CONFIRMED,
    NOT_VERIFIABLE,
    UNAVAILABLE,
    DSP_ACTIVE,
}

enum class HiFiBitPerfectReason {
    CONFIRMED_HARDWARE_PATH,
    DSP_PROFILE_ACTIVE,
    LEGACY_DSP_ACTIVE,
    NORMALIZATION_ACTIVE,
    SILENCE_SKIP_ACTIVE,
    SPEED_PITCH_ACTIVE,
    CROSSFADE_ACTIVE,
    VOLUME_SCALING,
    BLUETOOTH_OUTPUT,
    LOSSY_SOURCE,
    OUTPUT_FORMAT_MISMATCH,
    HARDWARE_PATH_UNVERIFIED,
}

data class HiFiBitPerfectAssessment(
    val state: HiFiBitPerfectState,
    val reason: HiFiBitPerfectReason,
)

data class HiFiBitPerfectInput(
    val profileDspActive: Boolean,
    val legacyEqActive: Boolean,
    val normalizationActive: Boolean,
    val skipSilenceActive: Boolean,
    val speed: Float,
    val pitch: Float,
    val crossfadeActive: Boolean,
    val outputVolume: Float = 1f,
    val sleepTimerGain: Float = 1f,
    val transitionGain: Float = 1f,
    val bluetoothOutput: Boolean,
    val sourceLossless: Boolean,
    val sourceSampleRateHz: Int?,
    val outputSampleRateHz: Int?,
    val outputEncoding: HiFiPcmEncoding,
    val directHardwarePathVerified: Boolean,
    val sourceKnown: Boolean = true,
)

fun assessHiFiBitPerfect(input: HiFiBitPerfectInput): HiFiBitPerfectAssessment {
    fun result(
        state: HiFiBitPerfectState,
        reason: HiFiBitPerfectReason,
    ) = HiFiBitPerfectAssessment(state, reason)

    if (input.profileDspActive) return result(HiFiBitPerfectState.DSP_ACTIVE, HiFiBitPerfectReason.DSP_PROFILE_ACTIVE)
    if (input.legacyEqActive) return result(HiFiBitPerfectState.DSP_ACTIVE, HiFiBitPerfectReason.LEGACY_DSP_ACTIVE)
    if (input.normalizationActive) return result(HiFiBitPerfectState.DSP_ACTIVE, HiFiBitPerfectReason.NORMALIZATION_ACTIVE)
    if (input.skipSilenceActive) return result(HiFiBitPerfectState.DSP_ACTIVE, HiFiBitPerfectReason.SILENCE_SKIP_ACTIVE)
    if (abs(input.speed - 1f) > 0.0001f || abs(input.pitch - 1f) > 0.0001f) {
        return result(HiFiBitPerfectState.DSP_ACTIVE, HiFiBitPerfectReason.SPEED_PITCH_ACTIVE)
    }
    if (input.crossfadeActive) return result(HiFiBitPerfectState.DSP_ACTIVE, HiFiBitPerfectReason.CROSSFADE_ACTIVE)
    if (abs(input.outputVolume - 1f) > 0.0001f ||
        abs(input.sleepTimerGain - 1f) > 0.0001f ||
        abs(input.transitionGain - 1f) > 0.0001f
    ) {
        return result(HiFiBitPerfectState.DSP_ACTIVE, HiFiBitPerfectReason.VOLUME_SCALING)
    }
    if (input.bluetoothOutput) return result(HiFiBitPerfectState.UNAVAILABLE, HiFiBitPerfectReason.BLUETOOTH_OUTPUT)
    if (!input.sourceKnown) return result(HiFiBitPerfectState.NOT_VERIFIABLE, HiFiBitPerfectReason.HARDWARE_PATH_UNVERIFIED)
    if (!input.sourceLossless) return result(HiFiBitPerfectState.UNAVAILABLE, HiFiBitPerfectReason.LOSSY_SOURCE)
    val sourceRate = input.sourceSampleRateHz
    val outputRate = input.outputSampleRateHz
    if (sourceRate != null && outputRate != null && sourceRate != outputRate) {
        return result(HiFiBitPerfectState.UNAVAILABLE, HiFiBitPerfectReason.OUTPUT_FORMAT_MISMATCH)
    }
    if (input.outputEncoding == HiFiPcmEncoding.UNKNOWN || outputRate == null || sourceRate == null) {
        return result(HiFiBitPerfectState.NOT_VERIFIABLE, HiFiBitPerfectReason.HARDWARE_PATH_UNVERIFIED)
    }
    if (!input.directHardwarePathVerified) {
        return result(HiFiBitPerfectState.NOT_VERIFIABLE, HiFiBitPerfectReason.HARDWARE_PATH_UNVERIFIED)
    }
    return result(HiFiBitPerfectState.CONFIRMED, HiFiBitPerfectReason.CONFIRMED_HARDWARE_PATH)
}

data class HiFiStatusSnapshot(
    val activeProfile: HiFiProfile = HiFiProfile.BALANCED,
    val dspActive: Boolean = false,
    val pureBypass: Boolean = false,
    val legacyEqActive: Boolean = false,
    val normalizationActive: Boolean = false,
    val source: HiFiSourceFormat = HiFiSourceFormat(),
    val output: HiFiOutputDevice = HiFiOutputDevice(),
    val bitPerfect: HiFiBitPerfectAssessment =
        HiFiBitPerfectAssessment(HiFiBitPerfectState.NOT_VERIFIABLE, HiFiBitPerfectReason.HARDWARE_PATH_UNVERIFIED),
)

/** Observable status consumed by the shared settings UI; Android playback updates it on the main thread. */
object HiFiRuntime {
    val state = mutableStateOf(HiFiStatusSnapshot())

    fun update(snapshot: HiFiStatusSnapshot) {
        state.value = snapshot
    }
}
