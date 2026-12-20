/*
 * Copyright (C) 2026 DarwinSin (Darwin Pinargote Franco) — Elegant
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.playback.PlayerSession
import com.metrolist.shared.viewmodels.PlayerViewModel
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.coroutines.delay

/**
 * Computes the active lyric line, active word index (using true word-by-word
 * timestamps when available, or smooth proportional fallback), and secondary
 * translation/romanization line for the Poster & Vinyl skins.
 */
data class ActiveLyricSnapshot(
    val lineText: String = "",
    val activeWordIndex: Int = -1,
    val secondaryText: String? = null,
)

fun resolveActiveLyric(
    lyrics: List<LyricsEntry>,
    positionMs: Long,
    offsetMs: Int,
): ActiveLyricSnapshot {
    if (lyrics.isEmpty()) return ActiveLyricSnapshot()
    val adjusted = positionMs + offsetMs
    val idx = lyrics.indexOfLast { it.time <= adjusted }
    if (idx < 0) {
        return ActiveLyricSnapshot(
            lineText = lyrics.firstOrNull()?.text.orEmpty(),
            activeWordIndex = -1,
            secondaryText = lyrics.firstOrNull()?.let { it.romanizedText ?: it.translatedText },
        )
    }

    val entry = lyrics[idx]
    val nextTime = lyrics.getOrNull(idx + 1)?.time ?: entry.endTime ?: (entry.time + 4_000L)
    val wordCount = entry.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

    val activeWord =
        if (!entry.words.isNullOrEmpty()) {
            entry.words.indexOfLast { it.startTime <= adjusted }.coerceIn(-1, wordCount - 1)
        } else if (wordCount > 0 && nextTime > entry.time) {
            val fraction = ((adjusted - entry.time).toFloat() / (nextTime - entry.time)).coerceIn(0f, 0.999f)
            (fraction * wordCount).toInt()
        } else {
            -1
        }

    return ActiveLyricSnapshot(
        lineText = entry.text,
        activeWordIndex = activeWord,
        secondaryText = entry.romanizedText ?: entry.translatedText,
    )
}

fun formatElegantTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val secStr = if (seconds < 10) "0$seconds" else "$seconds"
    return "$minutes:$secStr"
}

/**
 * Builds accurate live AudioPipelineInfo from the track's real [PlaybackResource]
 * (codec, bitrate, sample rate, itag, lossless state) instead of static defaults.
 */
fun buildElegantPipelineInfo(
    isLiveRadio: Boolean,
    isLocalFile: Boolean,
    outputDeviceName: String?,
    playbackResource: PlaybackResource? = null,
    platformLabel: String = "Android",
    decoderPrefix: String = "c2.android",
    outputFallbackLabel: String = "This phone",
    resamplerOverride: String? = null,
): AudioPipelineInfo {
    val resolvedDevice = outputDeviceName?.takeIf { it.isNotBlank() } ?: outputFallbackLabel
    val handledBy = "Handled by $platformLabel"

    val mime = playbackResource?.mimeType?.lowercase().orEmpty()
    val codecs = playbackResource?.codecs?.lowercase().orEmpty()
    val itag = playbackResource?.itag

    val rawFormat = when {
        "flac" in mime || "flac" in codecs -> "FLAC"
        "alac" in mime || "alac" in codecs -> "ALAC"
        "opus" in codecs || itag in setOf(249, 250, 251, 774) -> "OPUS"
        "mp4a.40.5" in codecs || "mp4a.40.29" in codecs -> "HE-AAC"
        "mp4a.40.2" in codecs || "aac" in mime || "mp4" in mime || itag in setOf(139, 140, 141) -> "AAC-LC"
        "vorbis" in codecs -> "VORBIS"
        "mpeg" in mime || "mp3" in mime -> "MP3"
        isLocalFile -> "FLAC"
        isLiveRadio -> "AAC / MP3"
        else -> "OPUS"
    }

    val isLossless = rawFormat == "FLAC" || rawFormat == "ALAC"

    val bitrateKbps = when {
        playbackResource?.bitrate != null && playbackResource.bitrate > 0 ->
            (playbackResource.bitrate / 1000).coerceAtLeast(1)
        itag == 774 || itag == 141 -> 256
        itag == 251 -> 160
        itag == 140 -> 128
        itag == 250 -> 70
        itag == 249 -> 50
        itag == 139 -> 48
        isLocalFile && isLossless -> 1411
        isLiveRadio -> 128
        else -> 160
    }

    val sampleRateHz = when {
        playbackResource?.sampleRate != null && playbackResource.sampleRate > 0 -> playbackResource.sampleRate
        rawFormat == "OPUS" -> 48_000
        rawFormat == "FLAC" || rawFormat == "ALAC" -> 48_000
        else -> 44_100
    }

    val bitDepth = when {
        isLossless && sampleRateHz >= 48_000 -> 24
        rawFormat == "OPUS" -> 24
        else -> 16
    }

    val decoderSuffix = when (rawFormat) {
        "FLAC" -> "flac"
        "ALAC" -> "alac"
        "OPUS" -> "opus"
        "VORBIS" -> "vorbis"
        "MP3" -> "mp3"
        else -> "aac"
    }

    val fidelityScore = when {
        isLossless && sampleRateHz >= 48_000 -> 100
        isLossless -> 96
        isLiveRadio && bitrateKbps >= 192 -> 78
        isLiveRadio && bitrateKbps >= 112 -> 70
        isLiveRadio -> 60
        rawFormat == "OPUS" && bitrateKbps >= 192 -> 90
        rawFormat == "OPUS" && bitrateKbps >= 128 -> 82
        (rawFormat == "AAC-LC" || rawFormat == "HE-AAC") && bitrateKbps >= 192 -> 82
        rawFormat == "MP3" && bitrateKbps >= 256 -> 78
        bitrateKbps >= 112 -> 72
        bitrateKbps >= 64 -> 62
        else -> 54
    }

    val qualityTitle = when {
        isLossless && sampleRateHz >= 48_000 -> "Hi-Res Lossless"
        isLossless -> "CD Lossless"
        isLiveRadio -> "Live Broadcast"
        fidelityScore >= 82 -> "High Quality"
        fidelityScore >= 70 -> "Standard Quality"
        else -> "Data Saver"
    }

    val outputBadge = when {
        isLossless -> "Lossless Audio"
        isLiveRadio -> "Live Radio"
        fidelityScore >= 90 -> "Hi-Res Stream"
        fidelityScore >= 80 -> "High Quality"
        fidelityScore >= 70 -> "Standard Stream"
        else -> "Low Bandwidth"
    }

    val sourceLabel = when {
        isLiveRadio -> "Radio en vivo"
        isLocalFile -> "Local Storage"
        itag != null -> "YouTube Music · itag $itag"
        else -> "YouTube Music"
    }

    val sampleKhz = if (sampleRateHz % 1000 == 0) "${sampleRateHz / 1000} kHz" else "${sampleRateHz / 1000.0} kHz"
    val qualitySubtitle = when {
        isLossless -> "Original lossless · $handledBy"
        isLiveRadio -> "Live broadcast ($bitrateKbps kbps) · $handledBy"
        else -> "$rawFormat $bitrateKbps kbps · $sampleKhz · $handledBy"
    }

    val losslessBadgeText = when {
        isLossless -> "Audio sin pérdida de alta resolución"
        isLiveRadio -> "Radio en vivo · $bitrateKbps kbps"
        fidelityScore >= 82 -> "Audio de alta calidad ($rawFormat)"
        else -> "Audio estándar ($rawFormat · $bitrateKbps kbps)"
    }

    return AudioPipelineInfo(
        source = sourceLabel,
        format = rawFormat,
        bitDepth = bitDepth,
        sampleRateHz = sampleRateHz,
        bitrateKbps = bitrateKbps,
        channelsLabel = "Estéreo",
        decoderName = "$decoderPrefix.$decoderSuffix.decoder",
        decoderFormat = if (rawFormat == "OPUS" || isLossless) "Float32" else "PCM 16-bit",
        resamplerStatus = resamplerOverride ?: "$sampleKhz · $handledBy",
        outputDeviceLabel = resolvedDevice,
        outputBadge = outputBadge,
        fidelityScore = fidelityScore,
        qualityTitle = qualityTitle,
        qualitySubtitle = qualitySubtitle,
        losslessBadgeText = losslessBadgeText,
        isLossless = isLossless,
        isLiveRadio = isLiveRadio,
    )
}

/**
 * Self-contained wrapper that connects [ElegantNowPlayingScreen] directly to
 * Elegant's [PlayerViewModel] and [PlayerSession] with live 100ms progress/lyrics sync.
 */
@Composable
fun ElegantPlayerHost(
    skin: MetroChordPlayerSkin,
    vinylFinish: VinylDiscFinish,
    viewModel: PlayerViewModel,
    uiState: PlayerViewModel.PlayerUiState,
    currentSong: PlayerViewModel.SongUiModel?,
    isLiked: Boolean,
    volume: Float,
    playerSession: PlayerSession?,
    outputDeviceName: String?,
    onSwitchSkin: () -> Unit,
    onMoreClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onOutputClick: () -> Unit,
    onQueueClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var livePositionMs by remember(currentSong?.id) {
        mutableLongStateOf(viewModel.currentPosition.value.coerceAtLeast(0L))
    }

    var studioState by remember { mutableStateOf(ReChordStudioState()) }
    val latestStudioState by rememberUpdatedState(studioState)
    val latestDurationMs by rememberUpdatedState(
        (if (currentSong?.id == uiState.currentSong?.id) uiState.duration else currentSong?.duration ?: 0L)
            .coerceAtLeast(0L),
    )
    val latestIsLive by rememberUpdatedState(uiState.isResourceLive)

    LaunchedEffect(currentSong?.id, uiState.isPlaying) {
        while (true) {
            val pos = viewModel.currentPosition.value.coerceAtLeast(0L)
            livePositionMs = pos
            val loop = latestStudioState.abLoop
            val dur = latestDurationMs
            if (!latestIsLive && dur > 0L && loop.isActive) {
                val endMs = (loop.pointB!! * dur).toLong()
                if (pos >= endMs) {
                    viewModel.seekToPosition((loop.pointA!! * dur).toLong())
                }
            }
            delay(if (uiState.isPlaying) 100L else 450L)
        }
    }

    val durationMs = latestDurationMs
    val progress = if (durationMs > 0L) (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val lookAheadTracks = remember(currentSong?.id, currentSong?.title, uiState.isPlaying) {
        buildList {
            currentSong?.let {
                add(LookAheadTrackStatus(title = it.title, isReady = true, label = if (uiState.isPlaying) "ACTIVA" else "LISTA"))
            }
        }
    }

    val manualLyricsRev by ManualLyricsStore.revision.collectAsState()
    val effectiveLyrics = remember(uiState.lyrics, currentSong?.id, durationMs, manualLyricsRev) {
        val raw = ManualLyricsStore.getRawLyrics(currentSong?.id)
        if (!raw.isNullOrBlank()) {
            ManualLyricsStore.toLyricsEntries(raw, durationMs).first
        } else {
            uiState.lyrics
        }
    }

    val lyricSnapshot = remember(effectiveLyrics, livePositionMs, uiState.lyricsOffsetMs) {
        resolveActiveLyric(effectiveLyrics, livePositionMs, uiState.lyricsOffsetMs)
    }

    val playbackResource by playerSession?.currentPlaybackResource?.collectAsState()
        ?: remember { mutableStateOf<PlaybackResource?>(null) }
    val isLocalFile = currentSong?.id?.startsWith("local:") == true
    val pipelineInfo = remember(uiState.isResourceLive, isLocalFile, outputDeviceName, playbackResource) {
        buildElegantPipelineInfo(
            isLiveRadio = uiState.isResourceLive,
            isLocalFile = isLocalFile,
            outputDeviceName = outputDeviceName,
            playbackResource = playbackResource,
        )
    }

    val artistLine = remember(currentSong?.artists) {
        currentSong?.artists?.joinToString(", ") { it.name }.orEmpty()
    }

    val remainingSec = ((durationMs - livePositionMs).coerceAtLeast(0L) / 1000L).toInt()
    val automixStatus =
        when {
            uiState.isResourceLive -> "Radio en vivo · Elegant Audio Engine"
            durationMs > 0L && remainingSec in 1..20 -> "Automix · crossfading in $remainingSec s"
            uiState.isPlaying -> "Automix · analysing both tracks..."
            else -> null
        }

    ElegantNowPlayingScreen(
        skin = skin,
        vinylFinish = vinylFinish,
        seedColor = if (uiState.dominantColor != Color.Unspecified) uiState.dominantColor else Color(0xFFC4A767),
        songId = currentSong?.id.orEmpty(),
        title = currentSong?.title.orEmpty(),
        artist = artistLine,
        artworkUrl = currentSong?.thumbnail,
        isPlaying = uiState.isPlaying,
        isLiked = isLiked,
        progress = progress,
        currentTimeText = if (uiState.isResourceLive) "LIVE" else formatElegantTime(livePositionMs),
        totalTimeText = if (uiState.isResourceLive) "∞" else formatElegantTime(durationMs),
        volume = volume,
        currentLyricLine = lyricSnapshot.lineText,
        activeWordIndex = lyricSnapshot.activeWordIndex,
        secondaryLyricLine = lyricSnapshot.secondaryText,
        automixStatus = automixStatus,
        pipelineInfo = pipelineInfo,
        studioState = studioState,
        lookAheadTracks = lookAheadTracks,
        onUpdateStudioState = { studioState = it },
        onSwitchSkin = onSwitchSkin,
        onMoreClick = onMoreClick,
        onToggleLike = { viewModel.toggleLike() },
        onPrevious = { viewModel.previous() },
        onTogglePlayPause = { viewModel.togglePlayPause() },
        onNext = { viewModel.next() },
        onSeek = { fraction ->
            if (durationMs > 0L && !uiState.isResourceLive) {
                viewModel.seekToPosition((fraction * durationMs).toLong())
            }
        },
        onVolumeChange = { newVolume ->
            val maxAllowed = if (studioState.dac.perDeviceMemoryEnabled) {
                studioState.dac.activeSafeCapPercent / 100f
            } else {
                1f
            }
            playerSession?.setVolume(newVolume.coerceIn(0f, maxAllowed))
        },
        onLyricsClick = onLyricsClick,
        onOutputClick = onOutputClick,
        onQueueClick = onQueueClick,
        modifier = modifier,
    )
}
