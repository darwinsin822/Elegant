/*
 * Copyright (C) 2026 DarwinSin (Darwin Pinargote Franco) — Elegant
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.playback.PlayerSession
import com.metrolist.shared.viewmodels.PlayerViewModel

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
    val wordCount =
        entry.text
            .trim()
            .split(Regex("\\s+"))
            .count { it.isNotEmpty() }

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
 * Self-contained wrapper that connects [ElegantNowPlayingScreen] directly to
 * Elegant's [PlayerViewModel] and [PlayerSession] with playback-driven progress and lyrics.
 */
@Composable
fun ElegantPlayerHost(
    skin: MetroChordPlayerSkin,
    studioState: ReChordStudioState,
    onStudioChange: (ReChordStudioState) -> Unit,
    vinylFinish: VinylDiscFinish,
    viewModel: PlayerViewModel,
    uiState: PlayerViewModel.PlayerUiState,
    currentSong: PlayerViewModel.SongUiModel?,
    isLiked: Boolean,
    volume: Float,
    playerSession: PlayerSession?,
    onSwitchSkin: () -> Unit,
    onMoreClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onOutputClick: () -> Unit,
    onQueueClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val position by viewModel.currentPosition.collectAsState()
    val livePositionMs = position.coerceAtLeast(0L)
    val durationMs = (if (currentSong?.id == uiState.currentSong?.id) uiState.duration else currentSong?.duration ?: 0L).coerceAtLeast(0L)
    val loop = studioState.abLoop
    if (!uiState.isResourceLive && durationMs > 0 && loop.isActive) {
        LaunchedEffect(currentSong?.id, loop, durationMs, viewModel) {
            val endMs = (checkNotNull(loop.pointB) * durationMs).toLong()
            val startMs = (checkNotNull(loop.pointA) * durationMs).toLong()
            viewModel.currentPosition.collect { if (it >= endMs) viewModel.seekToPosition(startMs) }
        }
    }

    val progress = if (durationMs > 0L) (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val lookAheadTracks =
        remember(currentSong?.id, currentSong?.title, uiState.isPlaying) {
            buildList {
                currentSong?.let {
                    add(LookAheadTrackStatus(title = it.title, isReady = true, label = if (uiState.isPlaying) "ACTIVA" else "LISTA"))
                }
            }
        }

    val artistLine =
        remember(currentSong?.artists) {
            currentSong?.artists?.joinToString(", ") { it.name }.orEmpty()
        }

    if (skin == MetroChordPlayerSkin.DISCMAN) {
        DiscmanPlayer(
            uiState = uiState,
            viewModel = viewModel,
            song = currentSong,
            artist = artistLine,
            liked = isLiked,
            position = livePositionMs,
            duration = durationMs,
            studio = studioState,
            tracks = lookAheadTracks,
            onStudioChange = onStudioChange,
            onSwitchSkin = onSwitchSkin,
            onLyrics = onLyricsClick,
            onQueue = onQueueClick,
            onMore = onMoreClick,
            modifier = modifier,
        )
        return
    }

    val manualLyricsRev by ManualLyricsStore.revision.collectAsState()
    val effectiveLyrics =
        remember(uiState.lyrics, currentSong?.id, durationMs, manualLyricsRev) {
            val raw = ManualLyricsStore.getRawLyrics(currentSong?.id)
            if (!raw.isNullOrBlank()) {
                ManualLyricsStore.toLyricsEntries(raw, durationMs).first
            } else {
                uiState.lyrics
            }
        }

    val lyricSnapshot =
        remember(effectiveLyrics, livePositionMs, uiState.lyricsOffsetMs) {
            resolveActiveLyric(effectiveLyrics, livePositionMs, uiState.lyricsOffsetMs)
        }

    ElegantNowPlayingScreen(
        skin = skin,
        vinylFinish = vinylFinish,
        seedColor = uiState.dominantColor,
        songId = currentSong?.id.orEmpty(),
        title = currentSong?.title.orEmpty(),
        artist = artistLine,
        artworkUrl = currentSong?.displayThumbnail,
        isPlaying = uiState.isPlaying,
        isLiked = isLiked,
        progress = progress,
        currentTimeText = if (uiState.isResourceLive) "LIVE" else formatElegantTime(livePositionMs),
        totalTimeText = if (uiState.isResourceLive) "∞" else formatElegantTime(durationMs),
        volume = volume,
        currentLyricLine = lyricSnapshot.lineText,
        activeWordIndex = lyricSnapshot.activeWordIndex,
        secondaryLyricLine = lyricSnapshot.secondaryText,
        studioState = studioState,
        lookAheadTracks = lookAheadTracks,
        onUpdateStudioState = onStudioChange,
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
            val maxAllowed =
                if (studioState.dac.perDeviceMemoryEnabled) {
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
