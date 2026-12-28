package com.metrolist.android.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.metrolist.shared.hifi.HiFiBandConfig
import com.metrolist.shared.hifi.HiFiDspSnapshot
import com.metrolist.shared.hifi.HiFiParameters
import com.metrolist.shared.hifi.HiFiProfile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class HiFiAudioProcessorTest {
    private val bypass =
        HiFiDspSnapshot(
            enabled = true,
            pureMode = true,
            dspActive = false,
            profile = HiFiProfile.PURE_HIFI,
            parameters = null,
        )

    private fun active(parameters: HiFiParameters = HiFiParameters(bands = listOf(HiFiBandConfig(1_000f, 6f)))) =
        HiFiDspSnapshot(
            enabled = true,
            pureMode = false,
            dspActive = true,
            profile = HiFiProfile.STUDIO_PRO,
            parameters = parameters,
        )

    @Test
    fun bypassPassesPcm16ThroughUntouched() {
        val processor = HiFiAudioProcessor { bypass }
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        val input = shortArrayOf(0, 1_000, -1_000, 32_000, -32_000, 12_345)
        val buffer = ByteBuffer.allocateDirect(input.size * 2).order(ByteOrder.nativeOrder())
        input.forEach { buffer.putShort(it) }
        buffer.flip()
        processor.queueInput(buffer)
        val output = processor.output
        val actual = ShortArray(input.size) { output.short }
        assertArrayEquals(input, actual)
        assertFalse(processor.diagnosticDetails()["hiFiDspActive"] == "true")
    }

    @Test
    fun activeProfileProcessesPcm16AndReportsGainReduction() {
        val processor = HiFiAudioProcessor { active() }
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        val frames = 8_192
        val input =
            ShortArray(frames * 2) { index ->
                (sin(2.0 * PI * 1_000.0 * (index / 2) / 48_000).toFloat() * 30_000f).toInt().toShort()
            }
        val buffer = ByteBuffer.allocateDirect(input.size * 2).order(ByteOrder.nativeOrder())
        input.forEach { buffer.putShort(it) }
        buffer.flip()
        processor.queueInput(buffer)
        val actual = ShortArray(input.size)
        var offset = 0
        while (true) {
            val output = processor.output
            assertTrue(output.hasRemaining())
            while (output.hasRemaining()) actual[offset++] = output.short
            if (!buffer.hasRemaining()) break
            processor.queueInput(buffer)
        }
        assertEquals(input.size, offset)
        assertFalse(input.contentEquals(actual))
        assertTrue(actual.any { it != 0.toShort() })
        assertTrue(processor.diagnosticDetails()["hiFiProfile"] == HiFiProfile.STUDIO_PRO.name)
        assertEquals("48000", processor.diagnosticDetails()["hiFiSampleRate"])
        assertEquals("2", processor.diagnosticDetails()["hiFiChannels"])
    }

    @Test
    fun floatPcmInputIsProcessedInFloatAndRemainsFinite() {
        val processor = HiFiAudioProcessor { active(HiFiParameters(bassBoostDb = 3f, spatialAmount = 0.5f)) }
        processor.configure(AudioProcessor.AudioFormat(96_000, 2, C.ENCODING_PCM_FLOAT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        val input = FloatArray(1_024) { index -> if (index % 2 == 0) 0.1f else -0.1f }
        val buffer = ByteBuffer.allocateDirect(input.size * 4).order(ByteOrder.nativeOrder())
        input.forEach { buffer.putFloat(it) }
        buffer.flip()
        processor.queueInput(buffer)
        val output = processor.output
        val actual = FloatArray(input.size) { output.float }
        assertTrue(actual.all { it.isFinite() })
        assertTrue(actual.all { abs(it) <= 1f })
        assertEquals(C.ENCODING_PCM_FLOAT.toString(), processor.diagnosticDetails()["hiFiEncoding"])
    }

    @Test
    fun unsupportedEncodingBypassesProcessorConfiguration() {
        val processor = HiFiAudioProcessor { active() }
        val result = processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_24BIT))
        assertEquals(AudioProcessor.AudioFormat.NOT_SET, result)
        assertFalse(processor.isActive)
    }

    @Test
    fun liveGainChangeIsRampedAcrossBuffers() {
        var snapshot = active(HiFiParameters(preampDb = -6f))
        val processor = HiFiAudioProcessor { snapshot }
        processor.configure(AudioProcessor.AudioFormat(48_000, 1, C.ENCODING_PCM_FLOAT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        fun block(): FloatArray {
            val input = ByteBuffer.allocateDirect(1024).order(ByteOrder.nativeOrder())
            repeat(256) { input.putFloat(0.5f) }
            input.flip()
            processor.queueInput(input)
            val output = processor.output
            return FloatArray(256) { output.float }
        }
        val before = block()
        snapshot = active(HiFiParameters(preampDb = 0f))
        processor.prepare()
        val transition = block() + block()
        assertEquals(before.last(), transition.first(), 0.0001f)
        assertEquals(0.5f, transition.last(), 0.0001f)
        assertTrue((1 until transition.size).all { abs(transition[it] - transition[it - 1]) < 0.001f })
    }

    @Test
    fun flushAndResetClearRealtimeState() {
        var snapshot = active()
        val processor = HiFiAudioProcessor { snapshot }
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        val buffer =
            ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder()).apply {
                repeat(4) { putShort(1_000) }
                flip()
            }
        processor.queueInput(buffer)
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        assertEquals("0.0", processor.diagnosticDetails()["hiFiGainReductionDb"])
        snapshot = bypass
        processor.prepare()
        val bypassBuffer =
            ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder()).apply {
                repeat(4) { putShort(1_000) }
                flip()
            }
        processor.queueInput(bypassBuffer)
        val output = processor.output
        repeat(4) { assertEquals(1_000.toShort(), output.short) }
        processor.reset()
        assertEquals(
            AudioProcessor.AudioFormat.NOT_SET.sampleRate
                .toString(),
            processor.diagnosticDetails()["hiFiSampleRate"],
        )
    }
}
