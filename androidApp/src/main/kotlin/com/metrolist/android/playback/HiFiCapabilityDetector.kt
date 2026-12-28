/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.android.playback

import android.media.AudioDeviceInfo
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink.AudioTrackConfig
import com.metrolist.shared.equalizer.EqualizerProfiles
import com.metrolist.shared.hifi.DEFAULT_HIFI_DEVICE_KEY
import com.metrolist.shared.hifi.HiFiBitPerfectInput
import com.metrolist.shared.hifi.HiFiDspSnapshot
import com.metrolist.shared.hifi.HiFiEngine
import com.metrolist.shared.hifi.HiFiOutputDevice
import com.metrolist.shared.hifi.HiFiOutputRoute
import com.metrolist.shared.hifi.HiFiPcmEncoding
import com.metrolist.shared.hifi.HiFiRuntime
import com.metrolist.shared.hifi.HiFiSourceFormat
import com.metrolist.shared.hifi.HiFiStatusSnapshot
import com.metrolist.shared.hifi.assessHiFiBitPerfect
import com.metrolist.shared.hifi.classifyHiFiSource
import com.metrolist.shared.hifi.toHiFiSourceFormat
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.youtube.playback.PlaybackResource

internal data class HiFiStatusInputs(
    val resource: PlaybackResource?,
    val audioTrackConfig: AudioTrackConfig?,
    val routeType: Int?,
    val routeName: String?,
    val deviceKey: String?,
    val bluetooth: Boolean,
    val playerVolume: Float,
    val speed: Float,
    val pitch: Float,
    val crossfadeActive: Boolean = false,
    val settings: Settings = Settings.shared,
    val dspSnapshot: HiFiDspSnapshot = HiFiEngine.dspSnapshot(),
    val sourceFormat: Format? = null,
)

internal fun buildHiFiStatusSnapshot(inputs: HiFiStatusInputs): HiFiStatusSnapshot {
    val route = hifiRouteFor(inputs.routeType)
    val metadata = inputs.resource?.toHiFiSourceFormat() ?: HiFiSourceFormat()
    val source =
        inputs.sourceFormat?.let { format ->
            val raw = format.sampleMimeType == MimeTypes.AUDIO_RAW
            classifyHiFiSource(
                codec = if (metadata.known) metadata.codec else format.codecs,
                mimeType = format.sampleMimeType ?: metadata.mimeType,
                sampleRateHz = format.sampleRate.takeIf { it > 0 } ?: metadata.sampleRateHz,
                bitDepth = if (raw) hifiEncodingFor(format.pcmEncoding).bitDepth else null,
                channels = format.channelCount,
            )
        } ?: metadata
    val config = inputs.audioTrackConfig
    val output =
        HiFiOutputDevice(
            key = inputs.deviceKey?.takeIf { it.isNotBlank() } ?: DEFAULT_HIFI_DEVICE_KEY,
            name = inputs.routeName?.takeIf { it.isNotBlank() },
            route = route,
            sampleRateHz = config?.sampleRate?.takeIf { it > 0 },
            encoding = hifiEncodingFor(config?.encoding),
            channelCount = config?.channelConfig?.countOneBits()?.takeIf { it > 0 },
            offload = config?.offload == true,
        )
    val snapshot = inputs.dspSnapshot
    val legacyEqActive = !snapshot.enabled && !EqualizerProfiles.configuration.isIdentity
    val normalizationActive = inputs.settings.audioNormalization && !snapshot.pureMode
    val bluetooth = route.isBluetooth || inputs.bluetooth
    val bitPerfect =
        assessHiFiBitPerfect(
            HiFiBitPerfectInput(
                profileDspActive = snapshot.dspActive,
                legacyEqActive = legacyEqActive,
                normalizationActive = normalizationActive,
                skipSilenceActive = inputs.settings.skipSilence,
                speed = inputs.speed,
                pitch = inputs.pitch,
                crossfadeActive = inputs.crossfadeActive,
                outputVolume = inputs.playerVolume,
                bluetoothOutput = bluetooth,
                sourceLossless = source.lossless,
                sourceSampleRateHz = source.sampleRateHz,
                outputSampleRateHz = output.sampleRateHz,
                outputEncoding = output.encoding,
                // Offload describes decoder placement, not the mixer or DAC signal.
                directHardwarePathVerified = false,
                sourceKnown = source.known,
            ),
        )
    return HiFiStatusSnapshot(
        activeProfile = snapshot.profile,
        dspActive = snapshot.dspActive,
        pureBypass = snapshot.pureMode || !snapshot.enabled,
        legacyEqActive = legacyEqActive,
        normalizationActive = normalizationActive,
        source = source,
        output = output,
        bitPerfect = bitPerfect,
    )
}

internal fun publishHiFiStatus(inputs: HiFiStatusInputs) {
    HiFiRuntime.update(buildHiFiStatusSnapshot(inputs))
}

@OptIn(UnstableApi::class)
internal fun hifiEncodingFor(encoding: Int?): HiFiPcmEncoding =
    when (encoding) {
        C.ENCODING_PCM_8BIT -> HiFiPcmEncoding.PCM_8
        C.ENCODING_PCM_16BIT -> HiFiPcmEncoding.PCM_16
        C.ENCODING_PCM_24BIT -> HiFiPcmEncoding.PCM_24
        C.ENCODING_PCM_32BIT -> HiFiPcmEncoding.PCM_32
        C.ENCODING_PCM_FLOAT -> HiFiPcmEncoding.PCM_FLOAT
        else -> HiFiPcmEncoding.UNKNOWN
    }

internal fun hifiRouteFor(type: Int?): HiFiOutputRoute =
    when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> HiFiOutputRoute.BUILTIN_SPEAKER
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> HiFiOutputRoute.WIRED_HEADSET
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> HiFiOutputRoute.WIRED_HEADPHONES
        AudioDeviceInfo.TYPE_USB_HEADSET -> HiFiOutputRoute.USB_HEADSET
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_ACCESSORY -> HiFiOutputRoute.USB_DEVICE
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> HiFiOutputRoute.BLUETOOTH_A2DP
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> HiFiOutputRoute.BLUETOOTH_SCO
        AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER, AudioDeviceInfo.TYPE_BLE_BROADCAST -> HiFiOutputRoute.BLE
        AudioDeviceInfo.TYPE_HEARING_AID -> HiFiOutputRoute.HEARING_AID
        AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC -> HiFiOutputRoute.HDMI
        AudioDeviceInfo.TYPE_LINE_ANALOG, AudioDeviceInfo.TYPE_LINE_DIGITAL -> HiFiOutputRoute.LINE_OUT
        AudioDeviceInfo.TYPE_DOCK -> HiFiOutputRoute.DOCK
        else -> HiFiOutputRoute.UNKNOWN
    }

internal fun AudioDeviceInfo?.hifiDeviceKey(): String {
    if (this == null) return DEFAULT_HIFI_DEVICE_KEY
    val name =
        productName
            ?.toString()
            ?.trim()
            ?.lowercase()
            ?.take(80)
            .orEmpty()
    return if (name.isNotEmpty()) "type=$type:name=$name" else "type=$type:id=$id"
}

internal fun AudioDeviceInfo?.hifiDisplayName(): String? =
    this
        ?.productName
        ?.toString()
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.take(80)
