/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.hifi

import com.metrolist.shared.equalizer.ParametricEqualizer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Result of the non-realtime configuration step; hot loops only read primitives. */
private class HiFiRuntimeCoefficients(
    val compressorEnabled: Boolean,
    val thresholdLinear: Double,
    val ratio: Double,
    val attackCoefficient: Double,
    val releaseCoefficient: Double,
    val spatialAmount: Double,
    val spatialSideGain: Double,
    val spatialLowPassCoefficient: Double,
    val limiterEnabled: Boolean,
    val limiterCeiling: Double,
    val limiterReleaseCoefficient: Double,
)

/**
 * Float32 DSP chain: EQ + bass shelf + preamp -> optional RMS compressor -> optional mono-safe
 * stereo widener -> optional zero-latency peak-hold limiter. All buffers are allocated on configure/update,
 * never inside the per-frame loop.
 */
class HiFiDspChain(
    val sampleRate: Int,
    val channelCount: Int,
) {
    init {
        require(sampleRate > 0) { "sampleRate must be positive" }
        require(channelCount in 1..8) { "channelCount must be 1..8" }
    }

    private val equalizer = ParametricEqualizer(sampleRate, channelCount, limiterEnabled = false)

    private var appliedParameters: HiFiParameters? = null
    private var coefficients: HiFiRuntimeCoefficients? = null

    private var compressorInterval = 16
    private var compressorSamples = 0
    private var compressorSumSquares = 0.0
    private var compressorGain = 1.0
    private var compressorReductionDb = 0.0

    private var spatialLowPassState = 0.0

    private var limiterHoldFrames = 1
    private var limiterPeakEnvelope = 0.0
    private var limiterPeakHoldFrames = 0
    private var limiterAppliedGain = 1.0
    private var limiterReductionDb = 0.0

    var gainReductionDb: Double = 0.0
        private set

    val isConfigured: Boolean get() = coefficients != null

    /** Returns true when the DSP parameters changed and filter state was updated. */
    fun update(parameters: HiFiParameters?): Boolean {
        if (parameters == null) {
            if (appliedParameters == null) return false
            appliedParameters = null
            coefficients = null
            equalizer.update(null)
            reset()
            return true
        }
        if (parameters == appliedParameters) return false
        val sanitized = parameters.sanitized()
        if (sanitized == appliedParameters) return false
        appliedParameters = sanitized
        equalizer.update(sanitized.toEqualizerProfile())
        configureDynamics(sanitized)
        return true
    }

    private fun configureDynamics(parameters: HiFiParameters) {
        limiterHoldFrames = max(1, (sampleRate * LIMITER_HOLD_MS / 1000.0).roundToInt())
        compressorInterval = max(1, (sampleRate / CONTROL_RATE_HZ).roundToInt())
        val controlPeriodSeconds = compressorInterval.toDouble() / sampleRate
        val attackSeconds = parameters.compressorAttackMs / 1000.0
        val releaseSeconds = parameters.compressorReleaseMs / 1000.0
        val attackCoefficient = 1.0 - exp(-controlPeriodSeconds / max(attackSeconds, 0.0005))
        val compressorRelease = 1.0 - exp(-controlPeriodSeconds / max(releaseSeconds, 0.001))
        val limiterRelease = exp(-1.0 / (sampleRate * 0.08))
        val spatialLowPass = 1.0 - exp(-2.0 * PI * SPATIAL_BASS_CUTOFF_HZ / sampleRate)
        val amount = parameters.spatialAmount.toDouble().coerceIn(0.0, 1.0)
        coefficients =
            HiFiRuntimeCoefficients(
                compressorEnabled = parameters.compressorEnabled && parameters.compressorRatio > 1.0001f,
                thresholdLinear = 10.0.pow(parameters.compressorThresholdDb / 20.0),
                ratio = parameters.compressorRatio.toDouble().coerceIn(1.0, 20.0),
                attackCoefficient = attackCoefficient,
                releaseCoefficient = compressorRelease,
                spatialAmount = amount,
                spatialSideGain = 1.0 + amount * SPATIAL_WIDTH * 0.8,
                spatialLowPassCoefficient = spatialLowPass,
                limiterEnabled = parameters.limiterEnabled,
                limiterCeiling = 10.0.pow(parameters.limiterCeilingDb / 20.0).coerceIn(0.05, 1.0),
                limiterReleaseCoefficient = limiterRelease,
            )
        if (!parameters.compressorEnabled) {
            compressorGain = 1.0
            compressorReductionDb = 0.0
        }
        if (!parameters.spatialAmount.isFinite() || parameters.spatialAmount <= 0f) spatialLowPassState = 0.0
    }

    fun process(
        samples: FloatArray,
        count: Int = samples.size,
    ) {
        val coefficients = coefficients ?: return
        if (count <= 0) return
        // Scrub non-finite samples before the biquads so NaN/Inf can never poison filter state.
        for (index in 0 until count) {
            val value = samples[index]
            if (!value.isFinite()) samples[index] = 0f
        }
        equalizer.processPcmFloat(samples, count, 0.0)
        if (coefficients.compressorEnabled) processCompressor(samples, count, coefficients)
        if (channelCount == 2 && coefficients.spatialAmount > 0.0) processSpatial(samples, count, coefficients)
        if (coefficients.limiterEnabled) {
            processLimiter(samples, count, coefficients)
        } else {
            sanitizeAndClamp(samples, count)
            limiterAppliedGain = 1.0
            limiterReductionDb = 0.0
        }
        updateGainReduction()
    }

    private fun processCompressor(
        samples: FloatArray,
        count: Int,
        coefficients: HiFiRuntimeCoefficients,
    ) {
        val frames = count / channelCount
        var frame = 0
        while (frame < frames) {
            val frameEnd = minOf(frame + compressorInterval, frames)
            val startSample = frame * channelCount
            val endSample = frameEnd * channelCount
            var index = startSample
            while (index < endSample) {
                val value = sanitize(samples[index])
                samples[index] = value.toFloat()
                compressorSumSquares += value * value
                compressorSamples++
                index++
            }
            // Update the gain at control rate to avoid transcendental math per frame.
            val rms = sqrt(compressorSumSquares / max(1, compressorSamples))
            val targetGain =
                if (rms > coefficients.thresholdLinear && coefficients.thresholdLinear > 0.0) {
                    (coefficients.thresholdLinear / rms).pow(1.0 - 1.0 / coefficients.ratio)
                } else {
                    1.0
                }
            val smoothing = if (targetGain < compressorGain) coefficients.attackCoefficient else coefficients.releaseCoefficient
            compressorGain += (targetGain - compressorGain) * smoothing
            if (compressorGain < 0.0001) compressorGain = 0.0001
            val gain = compressorGain
            index = startSample
            while (index < endSample) {
                samples[index] = (samples[index] * gain).toFloat()
                index++
            }
            compressorSumSquares = 0.0
            compressorSamples = 0
            compressorReductionDb = (-20.0 * log10(gain)).coerceAtLeast(0.0)
            frame = frameEnd
        }
    }

    private fun processSpatial(
        samples: FloatArray,
        count: Int,
        coefficients: HiFiRuntimeCoefficients,
    ) {
        val frames = count / 2
        val sideGain = coefficients.spatialSideGain
        val lowPass = coefficients.spatialLowPassCoefficient
        var previous = spatialLowPassState
        for (frame in 0 until frames) {
            val offset = frame * 2
            val left = sanitize(samples[offset])
            val right = sanitize(samples[offset + 1])
            val mid = (left + right) * 0.5
            val side = (left - right) * 0.5
            previous += lowPass * (side - previous)
            val highSide = side - previous
            val widenedSide = previous + highSide * sideGain
            samples[offset] = (mid + widenedSide).toFloat()
            samples[offset + 1] = (mid - widenedSide).toFloat()
        }
        spatialLowPassState = previous
    }

    private fun processLimiter(
        samples: FloatArray,
        count: Int,
        coefficients: HiFiRuntimeCoefficients,
    ) {
        val frames = count / channelCount
        if (frames <= 0) return
        val ceiling = coefficients.limiterCeiling
        val holdFrames = limiterHoldFrames
        var envelope = limiterPeakEnvelope
        var hold = limiterPeakHoldFrames
        var lastGain = 1.0
        for (frame in 0 until frames) {
            val offset = frame * channelCount
            var peak = 0.0
            for (channel in 0 until channelCount) {
                val value = sanitize(samples[offset + channel])
                val magnitude = abs(value)
                if (magnitude > peak) peak = magnitude
            }
            if (peak >= envelope) {
                envelope = peak
                hold = holdFrames
            } else if (hold > 0) {
                hold--
            } else {
                envelope = peak + (envelope - peak) * coefficients.limiterReleaseCoefficient
            }
            val gain = if (envelope > ceiling && envelope > 0.0) ceiling / envelope else 1.0
            lastGain = gain
            for (channel in 0 until channelCount) {
                val value = sanitize(samples[offset + channel]) * gain
                samples[offset + channel] = value.coerceIn(-1.0, 1.0).toFloat()
            }
        }
        limiterPeakEnvelope = envelope
        limiterPeakHoldFrames = hold
        limiterAppliedGain = lastGain
        limiterReductionDb = if (lastGain > 0.0) (-20.0 * log10(lastGain)).coerceAtLeast(0.0) else 120.0
    }

    private fun sanitizeAndClamp(
        samples: FloatArray,
        count: Int,
    ) {
        for (i in 0 until count) {
            val value = sanitize(samples[i])
            samples[i] = value.coerceIn(-1.0, 1.0).toFloat()
        }
    }

    private fun sanitize(value: Float): Double {
        if (!value.isFinite()) return 0.0
        return value.toDouble()
    }

    private fun updateGainReduction() {
        val total = compressorReductionDb + limiterReductionDb
        gainReductionDb = total
    }

    fun responseDb(frequencyHz: Double): Double = equalizer.responseDb(frequencyHz)

    fun reset() {
        equalizer.reset()
        compressorSumSquares = 0.0
        compressorSamples = 0
        compressorGain = 1.0
        compressorReductionDb = 0.0
        spatialLowPassState = 0.0
        limiterPeakEnvelope = 0.0
        limiterPeakHoldFrames = 0
        limiterAppliedGain = 1.0
        limiterReductionDb = 0.0
        gainReductionDb = 0.0
    }

    private companion object {
        const val LIMITER_HOLD_MS = 50.0
        const val CONTROL_RATE_HZ = 3_000.0
        const val SPATIAL_BASS_CUTOFF_HZ = 160.0
        const val SPATIAL_WIDTH = 0.65
    }
}
