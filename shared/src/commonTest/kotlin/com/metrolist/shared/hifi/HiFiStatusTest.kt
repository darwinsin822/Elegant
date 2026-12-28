package com.metrolist.shared.hifi

import com.metrolist.shared.equalizer.FilterType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HiFiStatusTest {
    private fun baseBitPerfect(
        sourceRate: Int? = 96_000,
        outputRate: Int? = 96_000,
        encoding: HiFiPcmEncoding = HiFiPcmEncoding.PCM_24,
        direct: Boolean = true,
    ) = HiFiBitPerfectInput(
        profileDspActive = false,
        legacyEqActive = false,
        normalizationActive = false,
        skipSilenceActive = false,
        speed = 1f,
        pitch = 1f,
        crossfadeActive = false,
        bluetoothOutput = false,
        sourceLossless = true,
        sourceSampleRateHz = sourceRate,
        outputSampleRateHz = outputRate,
        outputEncoding = encoding,
        directHardwarePathVerified = direct,
    )

    @Test
    fun losslessSourceClassificationDoesNotPromoteLossyStreams() {
        val flac = classifyHiFiSource("flac", "audio/flac", 96_000, 24, 2)
        assertTrue(flac.lossless && flac.hiRes && flac.known)
        val cd = classifyHiFiSource("flac", "audio/flac", 44_100, 16, 2)
        assertTrue(cd.lossless)
        assertFalse(cd.hiRes)
        val aac = classifyHiFiSource("mp4a.40.2", "audio/mp4", 96_000, 24, 2)
        assertFalse(aac.lossless)
        assertFalse(aac.hiRes)
        val unknown = classifyHiFiSource(null, null, null)
        assertFalse(unknown.known)
        assertFalse(unknown.lossless)
        assertFalse(classifyHiFiSource("adpcm", "audio/wav", 96_000).lossless)
        assertFalse(classifyHiFiSource("opus", "audio/raw", 96_000).hiRes)
        assertFalse(classifyHiFiSource(null, "audio/wav", 96_000).known)
    }

    @Test
    fun bitPerfectRequiresVerifiedDirectHardwarePath() {
        assertEquals(HiFiBitPerfectState.CONFIRMED, assessHiFiBitPerfect(baseBitPerfect()).state)
        assertEquals(
            HiFiBitPerfectState.NOT_VERIFIABLE,
            assessHiFiBitPerfect(baseBitPerfect(direct = false)).state,
        )
        assertEquals(
            HiFiBitPerfectState.UNAVAILABLE,
            assessHiFiBitPerfect(baseBitPerfect(sourceRate = 96_000, outputRate = 48_000)).state,
        )
        assertEquals(
            HiFiBitPerfectState.UNAVAILABLE,
            assessHiFiBitPerfect(baseBitPerfect().copy(bluetoothOutput = true)).state,
        )
        assertEquals(
            HiFiBitPerfectState.UNAVAILABLE,
            assessHiFiBitPerfect(baseBitPerfect().copy(sourceLossless = false)).state,
        )
        assertEquals(
            HiFiBitPerfectState.NOT_VERIFIABLE,
            assessHiFiBitPerfect(baseBitPerfect(encoding = HiFiPcmEncoding.UNKNOWN)).state,
        )
    }

    @Test
    fun anyProcessingMakesBitPerfectDspActive() {
        val mutations =
            listOf(
                baseBitPerfect().copy(profileDspActive = true),
                baseBitPerfect().copy(legacyEqActive = true),
                baseBitPerfect().copy(normalizationActive = true),
                baseBitPerfect().copy(skipSilenceActive = true),
                baseBitPerfect().copy(speed = 1.1f),
                baseBitPerfect().copy(pitch = 0.95f),
                baseBitPerfect().copy(crossfadeActive = true),
                baseBitPerfect().copy(outputVolume = 0.8f),
                baseBitPerfect().copy(sleepTimerGain = 0.5f),
                baseBitPerfect().copy(transitionGain = 0.9f),
            )
        mutations.forEach { input ->
            assertTrue(
                assessHiFiBitPerfect(input).state == HiFiBitPerfectState.DSP_ACTIVE,
                "Expected DSP_ACTIVE for $input",
            )
        }
    }

    @Test
    fun sanitizerClampsRangesAndDropsNonFiniteValues() {
        val parameters =
            HiFiParameters(
                bands =
                    listOf(
                        HiFiBandConfig(Float.NaN, Float.POSITIVE_INFINITY, Float.NaN, FilterType.PK, true),
                    ),
                preampDb = 99f,
                bassBoostDb = Float.NaN,
                compressorRatio = -4f,
                spatialAmount = 5f,
                limiterCeilingDb = -40f,
            ).sanitized()
        val band = parameters.bands.single()
        assertTrue(band.frequencyHz in MIN_HIFI_FREQUENCY_HZ..MAX_HIFI_FREQUENCY_HZ)
        assertEquals(0f, band.gainDb)
        assertEquals(1.41f, band.q)
        assertEquals(6f, parameters.preampDb)
        assertEquals(0f, parameters.bassBoostDb)
        assertEquals(1f, parameters.compressorRatio)
        assertEquals(1f, parameters.spatialAmount)
        assertEquals(-6f, parameters.limiterCeilingDb)
        val encoded = HiFiConfigCodec.encode(HiFiConfig(overrides = mapOf(HiFiProfile.DEEP_BASS.name to parameters)))
        val decoded = HiFiConfigCodec.decode(encoded)
        assertNotNull(decoded.overrides[HiFiProfile.DEEP_BASS.name])
        assertTrue(HiFiConfigCodec.decode("not json").overrides.isEmpty())
    }
}
