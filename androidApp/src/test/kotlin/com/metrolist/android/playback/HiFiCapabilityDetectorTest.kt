package com.metrolist.android.playback

import android.media.AudioDeviceInfo
import androidx.media3.common.C
import androidx.media3.exoplayer.audio.AudioSink.AudioTrackConfig
import com.metrolist.shared.hifi.DEFAULT_HIFI_DEVICE_KEY
import com.metrolist.shared.hifi.HiFiBitPerfectReason
import com.metrolist.shared.hifi.HiFiBitPerfectState
import com.metrolist.shared.hifi.HiFiDspSnapshot
import com.metrolist.shared.hifi.HiFiOutputRoute
import com.metrolist.shared.hifi.HiFiPcmEncoding
import com.metrolist.shared.hifi.HiFiProfile
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.youtube.playback.PlaybackResource
import com.russhwolf.settings.MapSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class HiFiCapabilityDetectorTest {
    private val settings =
        Settings(MapSettings()).apply {
            audioNormalization = false
            skipSilence = false
        }

    private val lossless =
        PlaybackResource(
            videoId = "flac",
            url = "https://example.test/audio.flac",
            headers = emptyMap(),
            loudnessDb = null,
            expiresAt = null,
            mimeType = "audio/flac",
            codecs = "flac",
            sampleRate = 96_000,
        )

    private val bypass =
        HiFiDspSnapshot(
            enabled = true,
            pureMode = true,
            dspActive = false,
            profile = HiFiProfile.PURE_HIFI,
            parameters = null,
        )

    private fun inputs(
        resource: PlaybackResource? = lossless,
        snapshot: HiFiDspSnapshot = bypass,
        routeType: Int? = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
        volume: Float = 1f,
    ) = HiFiStatusInputs(
        resource = resource,
        audioTrackConfig = null,
        routeType = routeType,
        routeName = "Speaker",
        deviceKey = "type=2:name=speaker",
        bluetooth = false,
        playerVolume = volume,
        speed = 1f,
        pitch = 1f,
        settings = settings,
        dspSnapshot = snapshot,
    )

    @Test
    fun routeAndEncodingMappingIsExplicit() {
        assertEquals(HiFiOutputRoute.BLUETOOTH_A2DP, hifiRouteFor(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
        assertEquals(HiFiOutputRoute.USB_DEVICE, hifiRouteFor(AudioDeviceInfo.TYPE_USB_DEVICE))
        assertEquals(HiFiOutputRoute.UNKNOWN, hifiRouteFor(null))
        assertEquals(HiFiPcmEncoding.PCM_16, hifiEncodingFor(C.ENCODING_PCM_16BIT))
        assertEquals(HiFiPcmEncoding.PCM_FLOAT, hifiEncodingFor(C.ENCODING_PCM_FLOAT))
        assertEquals(HiFiPcmEncoding.PCM_24, hifiEncodingFor(C.ENCODING_PCM_24BIT))
        assertEquals(HiFiPcmEncoding.UNKNOWN, hifiEncodingFor(null))
        assertEquals(DEFAULT_HIFI_DEVICE_KEY, (null as AudioDeviceInfo?).hifiDeviceKey())
    }

    @Test
    fun matchingOffloadDoesNotProveBitPerfect() {
        val track = AudioTrackConfig(C.ENCODING_PCM_24BIT, 96_000, 12, false, true, 4096)
        val status = buildHiFiStatusSnapshot(inputs().copy(audioTrackConfig = track))
        assertEquals(2, status.output.channelCount)
        assertEquals(true, status.output.offload)
        assertEquals(HiFiBitPerfectState.NOT_VERIFIABLE, status.bitPerfect.state)
        assertEquals(HiFiBitPerfectState.NOT_VERIFIABLE, buildHiFiStatusSnapshot(inputs(resource = null)).bitPerfect.state)
    }

    @Test
    fun sharedMixerOutputWithPureProfileIsReportedAsNotVerifiable() {
        val status = buildHiFiStatusSnapshot(inputs())
        assertEquals(HiFiProfile.PURE_HIFI, status.activeProfile)
        assertEquals(HiFiBitPerfectState.NOT_VERIFIABLE, status.bitPerfect.state)
        assertEquals(HiFiBitPerfectReason.HARDWARE_PATH_UNVERIFIED, status.bitPerfect.reason)
        assertEquals(HiFiOutputRoute.BUILTIN_SPEAKER, status.output.route)
        assertEquals("Speaker", status.output.name)
        assertEquals(true, status.source.lossless)
        assertEquals(true, status.source.hiRes)
        assertEquals(96_000, status.source.sampleRateHz)
    }

    @Test
    fun activeProfileAndLossyOrBluetoothSourcesAreReportedHonestly() {
        val active =
            HiFiDspSnapshot(
                enabled = true,
                pureMode = false,
                dspActive = true,
                profile = HiFiProfile.STUDIO_PRO,
                parameters = null,
            )
        assertEquals(
            HiFiBitPerfectState.DSP_ACTIVE,
            buildHiFiStatusSnapshot(inputs(snapshot = active)).bitPerfect.state,
        )

        val lossy = lossless.copy(codecs = "opus", mimeType = "audio/webm", sampleRate = 48_000)
        val lossyStatus = buildHiFiStatusSnapshot(inputs(resource = lossy))
        assertEquals(HiFiBitPerfectState.UNAVAILABLE, lossyStatus.bitPerfect.state)
        assertEquals(HiFiBitPerfectReason.LOSSY_SOURCE, lossyStatus.bitPerfect.reason)
        assertEquals(false, lossyStatus.source.lossless)
        assertEquals(false, lossyStatus.source.hiRes)

        val bluetooth = buildHiFiStatusSnapshot(inputs(routeType = AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
        assertEquals(HiFiBitPerfectState.UNAVAILABLE, bluetooth.bitPerfect.state)
        assertEquals(HiFiBitPerfectReason.BLUETOOTH_OUTPUT, bluetooth.bitPerfect.reason)

        val scaled = buildHiFiStatusSnapshot(inputs(volume = 0.5f))
        assertEquals(HiFiBitPerfectState.DSP_ACTIVE, scaled.bitPerfect.state)
        assertEquals(HiFiBitPerfectReason.VOLUME_SCALING, scaled.bitPerfect.reason)
    }
}
