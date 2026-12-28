package com.metrolist.shared.hifi

import com.metrolist.shared.equalizer.FilterType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HiFiDspTest {
    @Test
    fun limiterReleasesGraduallyAcrossSupportedSampleRates() {
        for (rate in listOf(44_100, 48_000, 88_200, 96_000, 176_400, 192_000)) {
            val chain = HiFiDspChain(rate, 2)
            chain.update(HiFiParameters(limiterCeilingDb = 0f))
            chain.process(floatArrayOf(2f, 0f))
            val tail = FloatArray(rate / 5) { 0.25f }
            chain.process(tail)
            assertEquals(0.125f, tail.first(), 0.001f)
            assertTrue(tail.last() in 0.15f..0.23f)
        }
    }

    private fun sine(
        frequencyHz: Double,
        sampleRate: Int,
        frames: Int,
        channels: Int = 2,
        amplitude: Float = 0.5f,
        side: Boolean = false,
    ): FloatArray =
        FloatArray(frames * channels) { index ->
            val frame = index / channels
            val channel = index % channels
            val base = sin(2.0 * PI * frequencyHz * frame / sampleRate).toFloat() * amplitude
            if (side && channels == 2) {
                if (channel == 0) base else -base
            } else {
                base
            }
        }

    @Test
    fun equalizerShapesResponseAndReportsHeadroom() {
        val bands = defaultHiFiBands().mapIndexed { index, band -> if (index == 5) band.copy(gainDb = 6f) else band }
        val parameters = HiFiParameters(bands = bands, limiterEnabled = false).sanitized()
        assertEquals(6f, parameters.autoPreampDb, 0.001f)
        assertEquals(-6f, parameters.effectivePreampDb, 0.001f)

        val chain = HiFiDspChain(48_000, 2)
        chain.update(parameters)
        val boosted = chain.responseDb(1_000.0)
        val reference = chain.responseDb(100.0)
        assertTrue(boosted - reference > 5.0, "Expected peaking boost near 1 kHz, got $boosted vs $reference")
    }

    @Test
    fun bassBoostUsesLowShelfWithoutChangingHighFrequencies() {
        val parameters = HiFiParameters(bassBoostDb = 6f, bassFrequencyHz = 80f, limiterEnabled = false).sanitized()
        val profile = parameters.toEqualizerProfile()
        assertTrue(profile.bands.any { it.filterType == FilterType.LSC })
        val chain = HiFiDspChain(48_000, 2)
        chain.update(parameters)
        assertTrue(chain.responseDb(50.0) - chain.responseDb(10_000.0) > 5.0)
    }

    @Test
    fun limiterKeepsOutputWithinCeilingForHotSignal() {
        val parameters =
            HiFiParameters(
                limiterEnabled = true,
                limiterCeilingDb = -1f,
                bands = defaultHiFiBands(),
            ).sanitized()
        val chain = HiFiDspChain(48_000, 2)
        chain.update(parameters)
        val samples = sine(1_000.0, 48_000, 24_000, amplitude = 1.8f)
        chain.process(samples)
        val ceiling = 10.0.pow(-1.0 / 20.0)
        assertTrue(samples.all { it.isFinite() })
        val peak = samples.maxOf { abs(it) }
        assertTrue(peak <= ceiling + 0.001f, "Peak $peak exceeded ceiling $ceiling")
        assertTrue(chain.gainReductionDb > 1.0)
    }

    @Test
    fun nonFiniteInputsAreSanitizedAndBounded() {
        for (limiter in listOf(true, false)) {
            val chain = HiFiDspChain(48_000, 2)
            chain.update(
                HiFiParameters(
                    bands = listOf(HiFiBandConfig(1_000f, 6f)),
                    limiterEnabled = limiter,
                ).sanitized(),
            )
            val samples = floatArrayOf(Float.NaN, 2f, Float.POSITIVE_INFINITY, -2f, Float.NEGATIVE_INFINITY, Float.NaN)
            chain.process(samples)
            assertTrue(samples.all { it.isFinite() }, "Non-finite output for limiter=$limiter")
            assertTrue(samples.all { abs(it) <= 1f }, "Unbounded output for limiter=$limiter")
            // A following finite block must stay finite as well: NaN must not poison biquad state.
            val next = sine(1_000.0, 48_000, 512, amplitude = 0.25f)
            chain.process(next)
            assertTrue(next.all { it.isFinite() }, "Filter state poisoned for limiter=$limiter")
            assertTrue(next.any { abs(it) > 0.05f }, "Filter state muted after non-finite input for limiter=$limiter")
        }
    }

    @Test
    fun compressorReducesLoudSignalsAndRespectsQuietOnes() {
        val parameters =
            HiFiParameters(
                compressorEnabled = true,
                compressorThresholdDb = -24f,
                compressorRatio = 6f,
                compressorAttackMs = 1f,
                compressorReleaseMs = 80f,
                limiterEnabled = false,
            ).sanitized()
        val chain = HiFiDspChain(48_000, 2)
        chain.update(parameters)
        val loud = sine(440.0, 48_000, 48_000, amplitude = 0.8f)
        chain.process(loud)
        val tail = loud.copyOfRange(loud.size - 8_000, loud.size)
        val rms = sqrt(tail.sumOf { (it * it).toDouble() } / tail.size)
        assertTrue(rms < 0.55, "Compressor did not attenuate loud signal; rms=$rms")
        assertTrue(chain.gainReductionDb > 2.0)

        val quiet = sine(440.0, 48_000, 16_000, amplitude = 0.02f)
        chain.process(quiet)
        val quietTail = quiet.copyOfRange(quiet.size - 4_000, quiet.size)
        val quietRms = sqrt(quietTail.sumOf { (it * it).toDouble() } / quietTail.size)
        assertTrue(quietRms > 0.008, "Compressor attenuated quiet signal; rms=$quietRms")
    }

    @Test
    fun spatialStageIsMonoSafeAndLeavesLowSideMostlyIntact() {
        val monoChain = HiFiDspChain(48_000, 1)
        monoChain.update(HiFiParameters(spatialAmount = 1f, limiterEnabled = false).sanitized())
        val monoInput = sine(2_000.0, 48_000, 2_048, channels = 1, amplitude = 0.4f)
        val monoExpected = monoInput.copyOf()
        monoChain.process(monoInput)
        assertTrue(monoInput.contentEquals(monoExpected))

        val stereoChain = HiFiDspChain(48_000, 2)
        stereoChain.update(HiFiParameters(spatialAmount = 1f, limiterEnabled = false).sanitized())
        val highSide = sine(6_000.0, 48_000, 8_192, amplitude = 0.2f, side = true)
        val highExpected = highSide.copyOf()
        stereoChain.process(highSide)
        val tailStart = highSide.size - 4_000

        // Compare amplitudes, not instantaneous ratios at phase-shifted zero crossings.
        fun peakRatio(
            actual: FloatArray,
            original: FloatArray,
            start: Int,
        ): Float {
            val tail = start until actual.size
            return tail.maxOf { abs(actual[it]) } / tail.maxOf { abs(original[it]) }
        }
        val highRatio = peakRatio(highSide, highExpected, tailStart)
        assertTrue(highRatio > 1.05f, "High-frequency side was not widened; ratio=$highRatio")

        val lowSide = sine(50.0, 48_000, 48_000, amplitude = 0.2f, side = true)
        val lowExpected = lowSide.copyOf()
        stereoChain.reset()
        stereoChain.process(lowSide)
        val lowTailStart = lowSide.size - 8_000
        val lowRatio = peakRatio(lowSide, lowExpected, lowTailStart)
        assertTrue(lowRatio < 1.25f, "Low-frequency side was excessively widened; ratio=$lowRatio")
    }

    @Test
    fun identityParametersDoNotAlterAudio() {
        val chain = HiFiDspChain(48_000, 2)
        val parameters = HiFiProfile.PURE_HIFI.let { HiFiProfiles.defaults(it).sanitized() }
        assertTrue(parameters.isIdentity)
        chain.update(parameters)
        val samples = sine(1_000.0, 48_000, 1_024, amplitude = 0.5f)
        val expected = samples.copyOf()
        chain.process(samples)
        assertTrue(samples.contentEquals(expected))
        assertFalse(chain.gainReductionDb > 0.0)
    }

    @Test
    fun profileSwitchKeepsProcessingFiniteAndSmooth() {
        val chain = HiFiDspChain(48_000, 2)
        chain.update(HiFiProfiles.defaults(HiFiProfile.BALANCED).sanitized())
        val samples = sine(440.0, 48_000, 4_096, amplitude = 0.3f)
        val expected = samples.copyOf()
        chain.process(samples)
        chain.update(HiFiProfiles.defaults(HiFiProfile.DEEP_BASS).sanitized())
        val second = sine(440.0, 48_000, 4_096, amplitude = 0.3f)
        chain.process(second)
        assertTrue(samples.all { it.isFinite() } && second.all { it.isFinite() })
        // A parameter switch must not introduce a discontinuity larger than a normal zero crossing.
        val maxStep = (1 until second.size).maxOf { abs(second[it] - second[it - 1]) }
        assertTrue(maxStep < 1.5f, "Unexpected discontinuity after profile switch: $maxStep")
        assertFalse(expected.contentEquals(samples) && expected.contentEquals(second))
    }
}
