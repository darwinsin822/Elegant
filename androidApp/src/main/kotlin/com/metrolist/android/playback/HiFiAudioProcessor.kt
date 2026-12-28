/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.android.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.metrolist.shared.hifi.HiFiDspChain
import com.metrolist.shared.hifi.HiFiDspSnapshot
import com.metrolist.shared.hifi.HiFiEngine
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Real-time Hi-Fi processor. Converts PCM16 or PCM_FLOAT into a preallocated Float32 working
 * buffer, applies the shared [HiFiDspChain], and writes back in the input encoding.
 * When the engine is disabled or Pure Hi-Fi is selected the input buffer is copied untouched.
 */
@OptIn(UnstableApi::class)
internal class HiFiAudioProcessor(
    private val snapshotProvider: () -> HiFiDspSnapshot = { HiFiEngine.dspSnapshot() },
) : BaseAudioProcessor() {
    private class Prepared(
        val snapshot: HiFiDspSnapshot,
        val chain: HiFiDspChain?,
    )

    @Volatile private var prepared: Prepared? = null
    private var current: Prepared? = null
    private var previous: HiFiDspChain? = null
    private var fadeRemaining = 0
    private var fadeFrames = 1
    private var working = FloatArray(0)
    private var fading = FloatArray(0)

    @Volatile private var lastActiveProfile: String = ""

    @Volatile private var configuredFormat = AudioProcessor.AudioFormat.NOT_SET

    @Volatile private var processingActive = false

    @Volatile private var gainReductionDb = 0f

    fun gainReductionDb(): Float = gainReductionDb

    fun diagnosticDetails(): Map<String, String> =
        mapOf(
            "hiFiSampleRate" to configuredFormat.sampleRate.toString(),
            "hiFiChannels" to configuredFormat.channelCount.toString(),
            "hiFiEncoding" to configuredFormat.encoding.toString(),
            "hiFiDspActive" to processingActive.toString(),
            "hiFiGainReductionDb" to gainReductionDb.toString(),
            "hiFiProfile" to lastActiveProfile,
        )

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val channels = inputAudioFormat.channelCount
        val rate = inputAudioFormat.sampleRate
        if (channels !in 1..8 || rate <= 0) return AudioProcessor.AudioFormat.NOT_SET
        return inputAudioFormat
    }

    // Called by the preference observer or at stream setup, never from queueInput.
    @Synchronized
    fun prepare() {
        val format = configuredFormat
        if (format == AudioProcessor.AudioFormat.NOT_SET) return
        val snapshot = snapshotProvider()
        if (prepared?.snapshot == snapshot) return
        val chain =
            snapshot.parameters?.takeIf { snapshot.dspActive }?.let {
                HiFiDspChain(format.sampleRate, format.channelCount).apply { update(it) }
            }
        prepared = Prepared(snapshot, chain)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val format = inputAudioFormat
        val bytesPerSample = if (format.encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val size = minOf(inputBuffer.remaining(), working.size * bytesPerSample)
        val count = size / format.bytesPerFrame * format.channelCount
        val next = prepared ?: return
        if (next !== current && (fadeRemaining == 0 || next.chain == null)) {
            previous = current?.chain
            fadeRemaining = if (next.chain == null) 0 else fadeFrames
            current = next
        }
        val active = current ?: return
        val dsp = active.chain
        lastActiveProfile = active.snapshot.profile.name
        val output = replaceOutputBuffer(size).order(ByteOrder.nativeOrder())
        if (dsp == null || count == 0) {
            processingActive = false
            gainReductionDb = 0f
            val limit = inputBuffer.limit()
            inputBuffer.limit(inputBuffer.position() + size)
            output.put(inputBuffer)
            inputBuffer.limit(limit)
            output.flip()
            return
        }
        val order = inputBuffer.order()
        inputBuffer.order(ByteOrder.nativeOrder())
        val base = inputBuffer.position()
        if (format.encoding == C.ENCODING_PCM_FLOAT) {
            for (i in 0 until count) {
                working[i] = inputBuffer.getFloat(base + i * 4)
            }
        } else {
            for (i in 0 until count) {
                working[i] = inputBuffer.getShort(base + i * 2) / 32768f
            }
        }
        // Any trailing partial sample is preserved byte-for-byte.
        val consumed = count * bytesPerSample
        inputBuffer.position(base + size)
        val mixCount = minOf(count, fadeRemaining * format.channelCount)
        if (mixCount > 0) {
            working.copyInto(fading, endIndex = mixCount)
            previous?.process(fading, mixCount)
        }
        dsp.process(working, count)
        for (i in 0 until mixCount) {
            val oldWeight = (fadeRemaining - i / format.channelCount).toFloat() / fadeFrames
            working[i] = working[i] * (1f - oldWeight) + fading[i] * oldWeight
        }
        fadeRemaining -= mixCount / format.channelCount
        if (fadeRemaining == 0) previous = null
        processingActive = true
        gainReductionDb = dsp.gainReductionDb.toFloat()
        if (format.encoding == C.ENCODING_PCM_FLOAT) {
            for (i in 0 until count) {
                output.putFloat(working[i])
            }
        } else {
            for (i in 0 until count) {
                val sample = (working[i].coerceIn(-1f, 1f) * 32768f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                output.putShort(sample.toShort())
            }
        }
        if (size > consumed) {
            // Defensive: copy unconsumed tail without allocating a view.
            val tailStart = base + consumed
            for (index in tailStart until base + size) output.put(inputBuffer.get(index))
        }
        output.flip()
        inputBuffer.order(order)
    }

    @Synchronized
    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        configuredFormat = if (isActive) inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET
        prepared = null
        current = null
        previous = null
        fadeRemaining = 0
        if (isActive) {
            val channels = inputAudioFormat.channelCount
            fadeFrames = maxOf(1, inputAudioFormat.sampleRate / 100)
            val capacity = maxOf(1, inputAudioFormat.sampleRate / 10) * channels
            if (working.size != capacity) {
                working = FloatArray(capacity)
                fading = FloatArray(capacity)
            }
            replaceOutputBuffer(capacity * inputAudioFormat.bytesPerFrame / channels)
            super.getOutput().clear()
            prepare()
            current = prepared
        }
        processingActive = false
        gainReductionDb = 0f
    }

    @Synchronized
    override fun onReset() {
        prepared = null
        current = null
        previous = null
        configuredFormat = AudioProcessor.AudioFormat.NOT_SET
        processingActive = false
        gainReductionDb = 0f
        lastActiveProfile = ""
    }
}
