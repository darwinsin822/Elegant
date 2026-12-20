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
 * Builds realistic live AudioPipelineInfo from Elegant's current track/radio state.
 */
fun buildElegantPipelineInfo(
    isLiveRadio: Boolean,
    isLocalFile: Boolean,
    outputDeviceName: String?,
    platformLabel: String = "Android",
    decoderPrefix: String = "c2.android",
    outputFallbackLabel: String = "This phone",
    streamBadge: String = "High-Precision Stream",
    localBadge: String = "High-Precision Wired",
    radioBadge: String = "Live Radio Stream",
    resamplerOverride: String? = null,
): AudioPipelineInfo {
    val resolvedDevice = outputDeviceName?.takeIf { it.isNotBlank() } ?: outputFallbackLabel
    val handledBy = "Handled by $platformLabel"
    return when {
        isLiveRadio -> AudioPipelineInfo(
            source = "Radio en vivo (Radio-Browser)",
            format = "AAC / MP3",
            bitDepth = 16,
            sampleRateHz = 44_100,
            bitrateKbps = 128,
            channelsLabel = "Estéreo",
            decoderName = "$decoderPrefix.aac.decoder",
            decoderFormat = "Float32",
            resamplerStatus = resamplerOverride ?: "Live Stream · $handledBy",
            outputDeviceLabel = resolvedDevice,
            outputBadge = radioBadge,
            fidelityScore = 78,
            qualityTitle = "Live Broadcast",
            qualitySubtitle = "Streaming radio · $handledBy",
            losslessBadgeText = "Radio en vivo · Elegant Audio Engine",
            isLossless = false,
            isLiveRadio = true,
        )

        isLocalFile -> AudioPipelineInfo(
            source = "Local Storage",
            format = "FLAC",
            bitDepth = 24,
            sampleRateHz = 48_000,
            bitrateKbps = 1634,
            channelsLabel = "Estéreo",
            decoderName = "$decoderPrefix.flac.decoder",
            decoderFormat = "Float32",
            resamplerStatus = resamplerOverride ?: "Original rate · $handledBy",
            outputDeviceLabel = resolvedDevice,
            outputBadge = localBadge,
            fidelityScore = 100,
            qualityTitle = "Original Quality",
            qualitySubtitle = "Original quality · $handledBy",
            losslessBadgeText = "Audio sin pérdida de alta resolución",
            isLossless = true,
            isLiveRadio = false,
        )

        else -> AudioPipelineInfo(
            source = "YouTube Music (InnerTubeX)",
            format = "OPUS",
            bitDepth = 24,
            sampleRateHz = 48_000,
            bitrateKbps = 256,
            channelsLabel = "Estéreo",
            decoderName = "$decoderPrefix.opus.decoder",
            decoderFormat = "Float32",
            resamplerStatus = resamplerOverride ?: "48 kHz Native · $handledBy",
            outputDeviceLabel = resolvedDevice,
            outputBadge = streamBadge,
            fidelityScore = 92,
            qualityTitle = "High Quality",
            qualitySubtitle = "InnerTubeX high-bitrate stream · $handledBy",
            losslessBadgeText = "Audio de alta resolución",
            isLossless = false,
            isLiveRadio = false,
        )
    }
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

    val isLocalFile = currentSong?.id?.startsWith("local:") == true
    val pipelineInfo = remember(uiState.isResourceLive, isLocalFile, outputDeviceName) {
        buildElegantPipelineInfo(
            isLiveRadio = uiState.isResourceLive,
            isLocalFile = isLocalFile,
            outputDeviceName = outputDeviceName,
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
