/*
 * Copyright (C) 2026 DarwinSin (Darwin Pinargote Franco) — Elegant
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.elegant_player_skin
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Complete Now Playing Screen for **Elegant** with portrait and dedicated landscape layouts,
 * Vinyl Studio, turntable scratch scrubbing, and the
 * ReChord Audio Studio hub.
 */
@Composable
fun ElegantNowPlayingScreen(
    skin: MetroChordPlayerSkin,
    vinylFinish: VinylDiscFinish,
    seedColor: Color,
    songId: String = "",
    title: String,
    artist: String,
    artworkUrl: Any?,
    isPlaying: Boolean,
    isLiked: Boolean,
    progress: Float,
    currentTimeText: String,
    totalTimeText: String,
    volume: Float,
    currentLyricLine: String,
    activeWordIndex: Int,
    secondaryLyricLine: String?,
    automixStatus: String?,
    outputDeviceName: String? = null,
    studioState: ReChordStudioState = ReChordStudioState(),
    lookAheadTracks: List<LookAheadTrackStatus> = emptyList(),
    onUpdateStudioState: (ReChordStudioState) -> Unit = {},
    onSwitchSkin: () -> Unit,
    onMoreClick: () -> Unit,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onLyricsClick: () -> Unit,
    onOutputClick: () -> Unit,
    onQueueClick: () -> Unit,
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    onDownloadClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = remember(seedColor) { ReChordPalette.fromSeed(seedColor) }
    val bgTop by animateColorAsState(palette.backgroundTop, tween(650), label = "bgTop")
    val bgBottom by animateColorAsState(palette.backgroundBottom, tween(650), label = "bgBottom")
    val accent by animateColorAsState(palette.accent, tween(550), label = "accent")
    val btnFill by animateColorAsState(palette.surfaceButton, tween(550), label = "btnFill")

    var showAudioStudio by remember { mutableStateOf(false) }
    var showManualLyricsEditor by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090A0D))
            .background(
                Brush.verticalGradient(
                    0.0f to bgTop.copy(alpha = 1f),
                    0.55f to bgBottom.copy(alpha = 1f),
                    1.0f to Color(0xFF090A0D),
                ),
            ),
    ) {
        val isLandscape = maxWidth > maxHeight

        if (skin == MetroChordPlayerSkin.DISCMAN) {
            val discmanControls =
                LocalDiscmanControls.current ?: DiscmanControls(
                    queueIndex = -1,
                    shuffle = false,
                    repeatMode = 0,
                    seekable = true,
                    onShuffle = {},
                    onRepeat = {},
                )
            DiscmanPlayer(
                controls = discmanControls,
                light = Settings.shared.discmanLight.color,
                artwork = artworkUrl as? String,
                title = title,
                artist = artist,
                playing = isPlaying,
                liked = isLiked,
                rpmDegreesPerSecond = studioState.vinyl.rpm.degreesPerSecond,
                progress = progress,
                elapsed = currentTimeText,
                duration = totalTimeText,
                onSeek = onSeek,
                onPrevious = onPrevious,
                onNext = onNext,
                onPlayPause = onTogglePlayPause,
                onLike = onToggleLike,
                onSkin = onSwitchSkin,
                onStudio = { showAudioStudio = true },
                onLyrics = onLyricsClick,
                onQueue = onQueueClick,
                onMore = onMoreClick,
            )
        } else if (isLandscape) {
            // ── Feature #9: Dedicated Landscape Mode Layout ──────────────────
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                ) {
                    if (skin == MetroChordPlayerSkin.POSTER) {
                        ReChordPosterHeader(
                            artworkUrl = artworkUrl,
                            progress = progress,
                            currentTimeText = currentTimeText,
                            totalTimeText = totalTimeText,
                            palette = palette,
                            onSeek = onSeek,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        ReChordVinylTurntable(
                            artworkUrl = artworkUrl,
                            isPlaying = isPlaying,
                            isPictureDisc = skin == MetroChordPlayerSkin.PICTURE_DISC,
                            finish = vinylFinish,
                            seedColor = seedColor,
                            studioConfig = studioState.vinyl,
                            currentProgress = progress,
                            onScrub = onSeek,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = title.ifBlank { "Elegant" },
                            color = accent,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = artist.ifBlank { "Artista desconocido" },
                            color = palette.onBackgroundMuted,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StudioActionsRow(
                            abLoop = studioState.abLoop,
                            accent = accent,
                            onStudioClick = { showAudioStudio = true },
                            onToggleAB = {
                                val nextLoop = when {
                                    studioState.abLoop.isActive -> ABLoopState()
                                    studioState.abLoop.pointA != null -> {
                                        val a = studioState.abLoop.pointA
                                        val b = progress.coerceIn((a + 0.02f).coerceAtMost(1f), 1f)
                                        ABLoopState(pointA = a, pointB = b)
                                    }
                                    else -> ABLoopState(pointA = progress.coerceIn(0f, 0.98f))
                                }
                                onUpdateStudioState(studioState.copy(abLoop = nextLoop))
                            },
                        )
                    }

                    if (currentLyricLine.isNotBlank()) {
                        Text(
                            text = currentLyricLine,
                            color = palette.onBackground.copy(alpha = 0.85f),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = onLyricsClick),
                        )
                    }

                    // Landscape Track Continuity Seekbar
                    TrackContinuitySeekbar(
                        progress = progress,
                        currentTimeText = currentTimeText,
                        totalTimeText = totalTimeText,
                        abLoop = studioState.abLoop,
                        accent = accent,
                        mutedColor = palette.onBackgroundMuted,
                        onSeek = onSeek,
                    )

                    // Landscape Transport Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FloatingControlButton(MetrolistIcons.Outlined.Sync, "Cambiar estilo", btnFill, accent, outlined = true, onClick = onSwitchSkin)
                        FloatingControlButton(MetrolistIcons.Rounded.SkipPrevious, "Anterior", btnFill, accent, onClick = onPrevious)
                        FloatingControlButton(
                            if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                            if (isPlaying) "Pausar" else "Reproducir",
                            btnFill,
                            accent,
                            onClick = onTogglePlayPause,
                        )
                        FloatingControlButton(MetrolistIcons.Rounded.SkipNext, "Siguiente", btnFill, accent, onClick = onNext)
                        FloatingControlButton(
                            if (isLiked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                            "Favorito",
                            btnFill,
                            accent,
                            onClick = onToggleLike,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        BottomActionIcon(MetrolistIcons.Outlined.Lyrics, "Letras", accent, onLyricsClick)
                        if (onDownloadClick != null) {
                            BottomActionIcon(
                                icon = if (isDownloaded) MetrolistIcons.Default.Check else MetrolistIcons.Outlined.Download,
                                contentDescription = when {
                                    isDownloaded -> "Descargada"
                                    isDownloading -> "Descargando…"
                                    else -> "Descargar canción"
                                },
                                tint = if (isDownloaded) Color(0xFF69F0AE) else accent,
                                onClick = onDownloadClick,
                            )
                        }
                        Slider(
                            value = volume.coerceIn(0f, 1f),
                            onValueChange = onVolumeChange,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = palette.onBackground.copy(alpha = 0.16f),
                            ),
                        )
                        BottomActionIcon(MetrolistIcons.AutoMirrored.Filled.QueueMusic, "Cola", accent, onQueueClick)
                    }
                }
            }
        } else {
            // ── Portrait Mode Layout ─────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    AnimatedContent(
                        targetState = skin,
                        transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(260)) },
                        label = "elegantSkinTransition",
                    ) { activeSkin ->
                        when (activeSkin) {
                            MetroChordPlayerSkin.DISCMAN -> Unit
                            MetroChordPlayerSkin.POSTER -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 112.dp),
                                ) {
                                    ReChordPosterHeader(
                                        artworkUrl = artworkUrl,
                                        progress = progress,
                                        currentTimeText = currentTimeText,
                                        totalTimeText = totalTimeText,
                                        palette = palette,
                                        onSeek = onSeek,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(310.dp),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ReChordExpressivePosterLyrics(
                                        currentLineText = currentLyricLine,
                                        activeWordIndex = activeWordIndex,
                                        secondaryLineText = secondaryLyricLine,
                                        palette = palette,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 24.dp),
                                    )
                                }
                            }

                            MetroChordPlayerSkin.VINYL,
                            MetroChordPlayerSkin.PICTURE_DISC,
                            MetroChordPlayerSkin.DEFAULT,
                            -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding(),
                                ) {
                                    ReChordVinylTurntable(
                                        artworkUrl = artworkUrl,
                                        isPlaying = isPlaying,
                                        isPictureDisc = activeSkin == MetroChordPlayerSkin.PICTURE_DISC,
                                        finish = vinylFinish,
                                        seedColor = seedColor,
                                        studioConfig = studioState.vinyl,
                                        currentProgress = progress,
                                        onScrub = onSeek,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(0.76f)
                                            .align(Alignment.TopCenter),
                                    )
                                }
                            }
                        }
                    }

                    // ── Right-Side Vertical Floating Circular Control Stack ──
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        FloatingControlButton(
                            icon = MetrolistIcons.Outlined.Sync,
                            contentDescription = stringResource(Res.string.elegant_player_skin),
                            containerColor = btnFill,
                            iconTint = accent,
                            outlined = true,
                            onClick = onSwitchSkin,
                        )
                        FloatingControlButton(
                            icon = MetrolistIcons.Rounded.MoreVert,
                            contentDescription = "Más opciones",
                            containerColor = btnFill,
                            iconTint = accent,
                            onClick = onMoreClick,
                        )
                        FloatingControlButton(
                            icon = if (isLiked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                            contentDescription = if (isLiked) "Quitar de favoritos" else "Añadir a favoritos",
                            containerColor = btnFill,
                            iconTint = accent,
                            onClick = onToggleLike,
                        )
                        FloatingControlButton(
                            icon = MetrolistIcons.Rounded.SkipPrevious,
                            contentDescription = "Anterior",
                            containerColor = btnFill,
                            iconTint = accent,
                            onClick = onPrevious,
                        )
                        FloatingControlButton(
                            icon = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                            containerColor = btnFill,
                            iconTint = accent,
                            onClick = onTogglePlayPause,
                        )
                        FloatingControlButton(
                            icon = MetrolistIcons.Rounded.SkipNext,
                            contentDescription = "Siguiente",
                            containerColor = btnFill,
                            iconTint = accent,
                            onClick = onNext,
                        )
                    }

                    // ── Track Title & Artist ─────────────────────────────────
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 24.dp, end = 88.dp, bottom = 18.dp),
                    ) {
                        Text(
                            text = title.ifBlank { "Elegant" },
                            color = accent,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 30.sp,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = artist.ifBlank { "Artista desconocido" },
                            color = palette.onBackgroundMuted,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (skin != MetroChordPlayerSkin.POSTER && currentLyricLine.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onLyricsClick)
                                    .padding(vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = palette.onBackgroundMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = currentLyricLine,
                                    color = palette.onBackgroundMuted,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = palette.onBackgroundMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                if (songId.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Editar",
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(accent.copy(alpha = 0.14f))
                                            .clickable { showManualLyricsEditor = true }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        } else if (skin != MetroChordPlayerSkin.POSTER && songId.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.12f))
                                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .clickable { showManualLyricsEditor = true }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Lyrics,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sin letras · Añadir manualmente",
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                StudioActionsRow(
                    abLoop = studioState.abLoop,
                    accent = accent,
                    onStudioClick = { showAudioStudio = true },
                    onToggleAB = {
                        val nextLoop = when {
                            studioState.abLoop.isActive -> ABLoopState()
                            studioState.abLoop.pointA != null -> {
                                val a = studioState.abLoop.pointA
                                val b = progress.coerceIn((a + 0.02f).coerceAtMost(1f), 1f)
                                ABLoopState(pointA = a, pointB = b)
                            }
                            else -> ABLoopState(pointA = progress.coerceIn(0f, 0.98f))
                        }
                        onUpdateStudioState(studioState.copy(abLoop = nextLoop))
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (!automixStatus.isNullOrBlank()) {
                    Text(
                        text = automixStatus,
                        color = palette.onBackground.copy(alpha = 0.44f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    )
                }

                // ── Track Continuity Progress Bar (Seekbar) ──────────────────
                TrackContinuitySeekbar(
                    progress = progress,
                    currentTimeText = currentTimeText,
                    totalTimeText = totalTimeText,
                    abLoop = studioState.abLoop,
                    accent = accent,
                    mutedColor = palette.onBackgroundMuted,
                    onSeek = onSeek,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )

                Spacer(modifier = Modifier.height(6.dp))

                // ── Horizontal Volume Slider ─────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.AutoMirrored.Filled.VolumeDown,
                        contentDescription = "Volumen bajo",
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Slider(
                        value = volume.coerceIn(0f, 1f),
                        onValueChange = onVolumeChange,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = palette.onBackground.copy(alpha = 0.16f),
                        ),
                    )
                    Icon(
                        imageVector = MetrolistIcons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Volumen alto",
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // ── Bottom Action Bar (Lyrics / Download / Output / Queue) ───
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BottomActionIcon(
                        icon = MetrolistIcons.Outlined.Lyrics,
                        contentDescription = "Letras",
                        tint = accent,
                        onClick = onLyricsClick,
                    )
                    if (onDownloadClick != null) {
                        BottomActionIcon(
                            icon = if (isDownloaded) MetrolistIcons.Default.Check else MetrolistIcons.Outlined.Download,
                            contentDescription = when {
                                isDownloaded -> "Descargada"
                                isDownloading -> "Descargando…"
                                else -> "Descargar canción"
                            },
                            tint = if (isDownloaded) Color(0xFF69F0AE) else accent,
                            onClick = onDownloadClick,
                        )
                    }
                    BottomActionIcon(
                        icon = MetrolistIcons.Outlined.Cast,
                        contentDescription = "Salida de audio",
                        tint = accent,
                        onClick = onOutputClick,
                    )
                    BottomActionIcon(
                        icon = MetrolistIcons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Cola de reproducción",
                        tint = accent,
                        onClick = onQueueClick,
                    )
                }

                if (!outputDeviceName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = outputDeviceName,
                        color = palette.onBackgroundMuted.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOutputClick)
                                .padding(bottom = 10.dp),
                    )
                }
            }
        }

        // ── ReChord Audio Studio Hub Modal ───────────────────────────────────
        if (showAudioStudio) {
            ReChordAudioStudioDialog(
                studioState = studioState,
                lookAheadTracks = lookAheadTracks,
                currentProgress = progress,
                accentColor = accent,
                onUpdateState = onUpdateStudioState,
                onDismiss = { showAudioStudio = false },
            )
        }

        // ── Musicolet-Style Manual Lyrics Editor Modal ───────────────────────
        if (showManualLyricsEditor && songId.isNotBlank()) {
            ReChordManualLyricsDialog(
                songTitle = title.ifBlank { "Pista actual" },
                artistName = artist.ifBlank { "Artista desconocido" },
                initialLyrics = ManualLyricsStore.getRawLyrics(songId).orEmpty(),
                accentColor = accent,
                onSave = { rawText ->
                    ManualLyricsStore.saveRawLyrics(songId, rawText)
                    showManualLyricsEditor = false
                },
                onClear = {
                    ManualLyricsStore.deleteLyrics(songId)
                    showManualLyricsEditor = false
                },
                onDismiss = { showManualLyricsEditor = false },
            )
        }
    }
}

@Composable
private fun StudioActionsRow(
    abLoop: ABLoopState,
    accent: Color,
    onStudioClick: () -> Unit,
    onToggleAB: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Quick Studio Hub pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                .clickable(onClick = onStudioClick)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = "STUDIO",
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
        }

        // Quick A-B Loop pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (abLoop.pointA != null) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
                .border(
                    width = 1.dp,
                    color = if (abLoop.isActive) accent else Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50),
                )
                .clickable(onClick = onToggleAB)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = abLoop.summaryLabel(),
                color = if (abLoop.pointA != null) accent else Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun TrackContinuitySeekbar(
    progress: Float,
    currentTimeText: String,
    totalTimeText: String,
    abLoop: ABLoopState,
    accent: Color,
    mutedColor: Color,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = clamped,
                onValueChange = onSeek,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                ),
            )
            // Subtle A-B loop bracket indicators along the continuity bar
            if (abLoop.pointA != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(abLoop.pointA.coerceIn(0.01f, 0.99f))
                        .align(Alignment.CenterStart),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(2.dp)
                            .height(14.dp)
                            .background(Color(0xFFFFD166), RoundedCornerShape(1.dp)),
                    )
                }
            }
            if (abLoop.pointB != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(abLoop.pointB.coerceIn(0.01f, 0.99f))
                        .align(Alignment.CenterStart),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(2.dp)
                            .height(14.dp)
                            .background(Color(0xFFFF8C69), RoundedCornerShape(1.dp)),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = currentTimeText,
                color = mutedColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Text(
                text = totalTimeText,
                color = mutedColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FloatingControlButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    outlined: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(containerColor)
            .then(
                if (outlined) {
                    Modifier.border(
                        width = 1.dp,
                        color = iconTint.copy(alpha = 0.32f),
                        shape = CircleShape,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(23.dp),
        )
    }
}

@Composable
private fun BottomActionIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}
