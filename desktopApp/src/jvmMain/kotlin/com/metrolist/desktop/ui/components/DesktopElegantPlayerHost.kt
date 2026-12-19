/*
 * Copyright (C) 2026 DarwinSin (Darwin Pinargote Franco) — Elegant
 * Licencia: GPL-3.0
 */

package com.metrolist.desktop.ui.components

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
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.playback.LyricsState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.storage.DownloadManager
import com.metrolist.desktop.storage.DownloadState
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.ui.player.rechord.ABLoopState
import com.metrolist.shared.ui.player.rechord.ElegantNowPlayingScreen
import com.metrolist.shared.ui.player.rechord.LookAheadTrackStatus
import com.metrolist.shared.ui.player.rechord.MetroChordPlayerSkin
import com.metrolist.shared.ui.player.rechord.ReChordStudioState
import com.metrolist.shared.ui.player.rechord.VinylDiscFinish
import com.metrolist.shared.ui.player.rechord.buildElegantPipelineInfo
import com.metrolist.shared.ui.player.rechord.formatElegantTime
import com.metrolist.shared.ui.player.rechord.resolveActiveLyric
import kotlinx.coroutines.delay

/**
 * Detects the active Linux audio subsystem label for the ReChord Audio Pipeline dialog.
 */
private fun detectLinuxAudioServerLabel(): String {
    val runtimeDir = System.getenv("XDG_RUNTIME_DIR").orEmpty()
    val hasPipeWire =
        runtimeDir.isNotBlank() && java.io.File(runtimeDir, "pipewire-0").exists()
    val hasPulse =
        System.getenv("PULSE_SERVER")?.isNotBlank() == true ||
            (runtimeDir.isNotBlank() && java.io.File(runtimeDir, "pulse/native").exists())
    return when {
        hasPipeWire -> "PipeWire (Linux Mint)"
        hasPulse -> "PulseAudio (Linux Mint)"
        else -> "ALSA / Linux Audio"
    }
}

/**
 * Desktop (Linux Mint Cinnamon / JVM) host connecting [ElegantNowPlayingScreen]
 * and the full ReChord suite (Vinyl, Picture Disc, Poster, Audio Studio & Audio Pipeline)
 * directly to [PlayerState] and [LyricsState] with live 100ms progress/lyrics sync.
 */
@Composable
fun DesktopElegantPlayerHost(
    skin: MetroChordPlayerSkin,
    vinylFinish: VinylDiscFinish,
    currentTrack: SongItem?,
    seedColor: Color,
    onSwitchSkin: () -> Unit,
    onMoreClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onOutputClick: () -> Unit,
    onQueueClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPlaying = PlayerState.isPlaying
    val isLive = PlayerState.isLiveStream
    val isLiked = currentTrack?.let { PlayerState.isLiked(it.id) } ?: false
    val downloadStates by DownloadManager.downloadStates.collectAsState()
    val currentDownloadState = currentTrack?.id?.let { downloadStates[it] }
    val isDownloaded = currentDownloadState == DownloadState.DOWNLOADED
    val isDownloading = currentDownloadState == DownloadState.DOWNLOADING || currentDownloadState == DownloadState.QUEUED

    var livePositionMs by remember(currentTrack?.id) {
        mutableLongStateOf(PlayerState.player.currentPlaybackPositionMs().coerceAtLeast(0L))
    }

    var studioState by remember { mutableStateOf(ReChordStudioState()) }
    // Clear any stale A-B loop when switching tracks while preserving EQ/Vinyl/DAC preferences
    LaunchedEffect(currentTrack?.id) {
        if (studioState.abLoop.pointA != null || studioState.abLoop.pointB != null) {
            studioState = studioState.copy(abLoop = ABLoopState())
        }
    }
    val latestStudioState by rememberUpdatedState(studioState)
    val latestDurationMs by rememberUpdatedState(
        PlayerState.player.duration.value
            .takeIf { it > 0L }
            ?: ((currentTrack?.duration ?: 0L) * 1000L).coerceAtLeast(0L),
    )
    val latestIsLive by rememberUpdatedState(isLive)

    // Live 100ms sync for Vinyl/Poster lyrics, progress bar & A-B loop
    LaunchedEffect(currentTrack?.id, isPlaying) {
        while (true) {
            val pos = PlayerState.player.currentPlaybackPositionMs().coerceAtLeast(0L)
            livePositionMs = pos
            val loop = latestStudioState.abLoop
            val dur = latestDurationMs
            if (!latestIsLive && dur > 0L && loop.isActive) {
                val endMs = (loop.pointB!! * dur).toLong()
                if (pos >= endMs) {
                    PlayerState.seekToPosition((loop.pointA!! * dur).toLong())
                }
            }
            delay(if (isPlaying) 100L else 450L)
        }
    }

    val durationMs = latestDurationMs
    val progress = if (durationMs > 0L) (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val lookAheadTracks =
        remember(currentTrack?.id, currentTrack?.title, isPlaying) {
            buildList {
                currentTrack?.let {
                    add(
                        LookAheadTrackStatus(
                            title = it.title,
                            isReady = true,
                            label = if (isPlaying) "ACTIVA" else "LISTA",
                        ),
                    )
                }
                PlayerState.queue.peekNext()?.let { next ->
                    add(
                        LookAheadTrackStatus(
                            title = next.title,
                            isReady = true,
                            label = "LISTA",
                        ),
                    )
                }
            }
        }

    val lyricSnapshot =
        remember(LyricsState.currentLyricsEntries, livePositionMs, LyricsState.currentLyricsOffsetMs) {
            resolveActiveLyric(LyricsState.currentLyricsEntries, livePositionMs, LyricsState.currentLyricsOffsetMs)
        }

    val audioServer = remember { detectLinuxAudioServerLabel() }
    val isLocalFile = currentTrack?.id?.startsWith("local:") == true
    val pipelineInfo =
        remember(isLive, isLocalFile, audioServer) {
            buildElegantPipelineInfo(
                isLiveRadio = isLive,
                isLocalFile = isLocalFile,
                outputDeviceName = audioServer,
                platformLabel = "Linux ($audioServer)",
                decoderPrefix = "ffmpeg.linux",
                outputFallbackLabel = audioServer,
                streamBadge = "InnerTubeX · $audioServer",
                localBadge = "FLAC Direct · $audioServer",
                radioBadge = "Live Radio · $audioServer",
                resamplerOverride =
                    when {
                        isLive -> "Live Stream · $audioServer"
                        isLocalFile -> "Original rate · $audioServer"
                        else -> "48 kHz Native · $audioServer"
                    },
            )
        }

    val artistLine =
        remember(currentTrack?.artists) {
            currentTrack?.artists?.joinToString(", ") { it.name }.orEmpty()
        }

    val remainingSec = ((durationMs - livePositionMs).coerceAtLeast(0L) / 1000L).toInt()
    val automixStatus =
        when {
            isLive -> "Radio en vivo · Elegant Audio Engine"
            durationMs > 0L && remainingSec in 1..20 -> "Automix · crossfading in $remainingSec s"
            isPlaying && durationMs > 0L -> "Automix · analysing both tracks..."
            else -> null
        }

    ElegantNowPlayingScreen(
        skin = skin,
        vinylFinish = vinylFinish,
        seedColor = if (seedColor != Color.Unspecified) seedColor else Color(0xFFE8C882),
        title = currentTrack?.title.orEmpty(),
        artist = artistLine,
        artworkUrl = currentTrack?.previewThumbnailUrl,
        isPlaying = isPlaying,
        isLiked = isLiked,
        progress = progress,
        currentTimeText = if (isLive) "LIVE" else formatElegantTime(livePositionMs),
        totalTimeText = if (isLive) "∞" else formatElegantTime(durationMs),
        volume = PlayerState.volume,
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
        onToggleLike = { currentTrack?.let { PlayerState.toggleLike(it) } },
        onPrevious = { PlayerState.skipPrevious() },
        onTogglePlayPause = { PlayerState.togglePlay() },
        onNext = { PlayerState.skipNext() },
        onSeek = { fraction ->
            if (durationMs > 0L && !isLive) {
                PlayerState.seekToPosition((fraction * durationMs).toLong())
            }
        },
        onVolumeChange = { newVolume ->
            val maxAllowed =
                if (studioState.dac.perDeviceMemoryEnabled) {
                    studioState.dac.activeSafeCapPercent / 100f
                } else {
                    1f
                }
            PlayerState.setVolumeLevel(newVolume.coerceIn(0f, maxAllowed))
        },
        onLyricsClick = onLyricsClick,
        onOutputClick = onOutputClick,
        onQueueClick = onQueueClick,
        isDownloaded = isDownloaded,
        isDownloading = isDownloading,
        onDownloadClick =
            currentTrack
                ?.takeIf { !isLive && !it.isLocal && !it.isUnavailable && !isDownloaded && !isDownloading }
                ?.let { track ->
                    { DownloadManager.download(track) }
                },
        modifier = modifier,
    )
}
