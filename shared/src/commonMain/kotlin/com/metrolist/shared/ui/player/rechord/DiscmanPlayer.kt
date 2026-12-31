package com.metrolist.shared.ui.player.rechord

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.appearance_player_style
import com.metrolist.shared.generated.resources.discman_color
import com.metrolist.shared.generated.resources.discman_color_blue
import com.metrolist.shared.generated.resources.discman_color_cyan
import com.metrolist.shared.generated.resources.discman_color_green
import com.metrolist.shared.generated.resources.discman_color_magenta
import com.metrolist.shared.generated.resources.discman_color_orange
import com.metrolist.shared.generated.resources.discman_color_pink
import com.metrolist.shared.generated.resources.discman_color_red
import com.metrolist.shared.generated.resources.discman_color_turquoise
import com.metrolist.shared.generated.resources.discman_color_violet
import com.metrolist.shared.generated.resources.discman_color_yellow
import com.metrolist.shared.generated.resources.discman_name
import com.metrolist.shared.generated.resources.discman_studio
import com.metrolist.shared.generated.resources.discman_track
import com.metrolist.shared.generated.resources.live
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.unlike
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.viewmodels.PlayerViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val accents =
    listOf(
        Color(0xFF00E5FF) to Res.string.discman_color_cyan,
        Color(0xFFA855F7) to Res.string.discman_color_violet,
        Color(0xFFFF1493) to Res.string.discman_color_pink,
        Color(0xFF39FF14) to Res.string.discman_color_green,
        Color(0xFF2979FF) to Res.string.discman_color_blue,
        Color(0xFFFF6D00) to Res.string.discman_color_orange,
        Color(0xFFFFEA00) to Res.string.discman_color_yellow,
        Color(0xFFFF1744) to Res.string.discman_color_red,
        Color(0xFF00FFB2) to Res.string.discman_color_turquoise,
        Color(0xFFF500FF) to Res.string.discman_color_magenta,
    )

private val buttonFace = Brush.verticalGradient(listOf(Color(0xFF45464D), Color(0xFF16171B), Color.Black))
private val panelShape = RoundedCornerShape(32.dp)

@Composable
internal fun DiscmanPlayer(
    uiState: PlayerViewModel.PlayerUiState,
    viewModel: PlayerViewModel,
    song: PlayerViewModel.SongUiModel?,
    artist: String,
    liked: Boolean,
    position: Long,
    duration: Long,
    studio: ReChordStudioState,
    tracks: List<LookAheadTrackStatus>,
    onStudioChange: (ReChordStudioState) -> Unit,
    onSwitchSkin: () -> Unit,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = Settings.shared.discmanAccent.takeIf { it in accents.indices } ?: 0
    val accent = accents[selected].first
    var paletteOpen by remember { mutableStateOf(false) }
    var studioOpen by remember { mutableStateOf(false) }
    val live = uiState.isResourceLive
    val progress = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    var seeking by remember(song?.id) { mutableStateOf<Float?>(null) }
    val elapsed = if (live) stringResource(Res.string.live) else formatElegantTime(seeking?.let { (it * duration).toLong() } ?: position)
    val deck: @Composable (Dp) -> Unit = { diameter ->
        Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
            DiscHousing(accent, song?.thumbnail, song?.id, uiState.isPlaying, studio.vinyl.rpm.degreesPerSecond)
            Text(
                stringResource(Res.string.discman_name),
                color = Color.White,
                fontSize = (diameter.value * 0.056f).sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.offset(y = -diameter * 0.405f),
            )
            DeckButton(MetrolistIcons.Outlined.Palette, Res.string.discman_color, Modifier.align(Alignment.TopEnd), accent, true) {
                paletteOpen = true
            }
            val x = diameter * 0.37f
            val y = diameter * 0.205f
            DeckButton(
                MetrolistIcons.Filled.Shuffle,
                Res.string.shuffle,
                Modifier.offset(-x, -y),
                if (uiState.isShuffleOn) accent else Color.White,
                uiState.isShuffleOn,
                viewModel::toggleShuffle,
            )
            DeckButton(MetrolistIcons.Rounded.SkipPrevious, Res.string.previous, Modifier.offset(x, -y), onClick = viewModel::previous)
            DeckButton(MetrolistIcons.Rounded.SkipNext, Res.string.next, Modifier.offset(x, y), onClick = viewModel::next)
            DeckButton(
                if (uiState.repeatMode == 1) MetrolistIcons.Filled.RepeatOne else MetrolistIcons.Filled.Repeat,
                Res.string.repeat,
                Modifier.offset(-x, y),
                if (uiState.repeatMode != 0) accent else Color.White,
                uiState.repeatMode != 0,
                viewModel::toggleRepeat,
            )
            Column(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 3.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black)
                    .border(1.dp, Color.DarkGray, RoundedCornerShape(6.dp))
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (uiState.currentQueueIndex >= 0) {
                    Text(
                        stringResource(Res.string.discman_track, (uiState.currentQueueIndex + 1).toString().padStart(2, '0')),
                        color = accent,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Text(elapsed, color = accent, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
    val controls: @Composable (Modifier) -> Unit = { panel ->
        Column(
            panel
                .clip(panelShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF18181B), Color.Black)))
                .border(1.dp, Color(0xFF35353B), panelShape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    url = song?.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                )
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        song?.title.orEmpty(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(artist, color = Color.LightGray, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(
                    if (liked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Outlined.FavoriteBorder,
                    stringResource(if (liked) Res.string.unlike else Res.string.action_like),
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = viewModel::toggleLike)
                        .padding(10.dp),
                    tint = if (liked) accent else Color.White,
                )
            }
            Slider(
                value = seeking ?: progress,
                enabled = !live && duration > 0,
                onValueChange = { seeking = it },
                onValueChangeFinished = {
                    seeking?.let { viewModel.seekToPosition((it * duration).toLong()) }
                    seeking = null
                },
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.DarkGray),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(elapsed, color = accent, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                if (!live) Text(formatElegantTime(duration), color = Color.LightGray, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeckButton(MetrolistIcons.Filled.Lyrics, Res.string.lyrics, onClick = onLyrics)
                DeckButton(MetrolistIcons.Rounded.SkipPrevious, Res.string.previous, onClick = viewModel::previous)
                DeckButton(
                    if (uiState.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                    if (uiState.isPlaying) Res.string.pause else Res.string.play,
                    Modifier.size(64.dp).drawWithCache {
                        val radius = size.width * 0.89f
                        val glow = Brush.radialGradient(listOf(accent.copy(alpha = 0.75f), Color.Transparent), radius = radius)
                        onDrawBehind { drawCircle(glow, radius) }
                    },
                    accent,
                    true,
                    viewModel::togglePlayPause,
                )
                DeckButton(MetrolistIcons.Rounded.SkipNext, Res.string.next, onClick = viewModel::next)
                DeckButton(MetrolistIcons.AutoMirrored.Filled.QueueMusic, Res.string.queue, onClick = onQueue)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                DeckButton(MetrolistIcons.Outlined.Equalizer, Res.string.discman_studio, onClick = { studioOpen = true })
                DeckButton(MetrolistIcons.Outlined.Album, Res.string.appearance_player_style, onClick = onSwitchSkin)
                DeckButton(MetrolistIcons.Outlined.MoreVert, Res.string.more_options, onClick = onMore)
            }
        }
    }
    BoxWithConstraints(
        modifier
            .background(Color.Black)
            .pointerInput(Unit) {}
            .safeDrawingPadding()
            .padding(8.dp),
    ) {
        val wide = maxWidth > maxHeight && maxWidth >= 560.dp
        val gap = if (maxHeight < 540.dp) 16.dp else 24.dp
        val diameter =
            minOf(
                if (wide) minOf((maxWidth - gap) / 2, maxWidth - gap - 280.dp) else maxWidth,
                (if (wide) maxHeight else maxHeight - gap - 272.dp).coerceIn(236.dp, 520.dp),
            )
        if (wide) {
            Row(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                deck(diameter)
                Spacer(Modifier.width(gap))
                controls(Modifier.weight(1f).widthIn(max = 480.dp))
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                deck(diameter)
                Spacer(Modifier.height(gap))
                controls(Modifier.widthIn(max = 480.dp).fillMaxWidth())
            }
        }
    }
    if (paletteOpen) {
        DiscmanColors(selected) { choice ->
            if (choice != null) Settings.shared.discmanAccent = choice
            paletteOpen = false
        }
    }
    if (studioOpen) {
        ReChordAudioStudioDialog(
            studioState = studio,
            lookAheadTracks = tracks,
            currentProgress = progress,
            accentColor = accent,
            onUpdateState = onStudioChange,
            onDismiss = { studioOpen = false },
        )
    }
}

@Composable
private fun DiscHousing(
    accent: Color,
    url: String?,
    id: String?,
    playing: Boolean,
    speed: Float,
) {
    var angle by remember(id) { mutableFloatStateOf(0f) }
    LaunchedEffect(id, playing, speed) {
        if (playing) {
            var previous = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    angle = (angle + (now - previous).coerceAtMost(80_000_000L) / 1_000_000_000f * speed) % 360f
                    previous = now
                }
            }
        }
    }
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val radius = size.minDimension / 2
            val metal =
                Brush.sweepGradient(
                    listOf(Color.Black, Color(0xFF31313A), Color.Black, Color(0xFF585A62), Color(0xFF17181E), Color.Black),
                )
            val ring =
                Brush.radialGradient(
                    0f to Color.Black,
                    0.58f to Color.Black,
                    0.66f to accent,
                    0.72f to accent.copy(alpha = 0.45f),
                    0.89f to Color.Transparent,
                    radius = radius,
                )
            onDrawBehind {
                drawCircle(metal, radius)
                drawCircle(Color.Black, radius * 0.975f, style = Stroke(radius * 0.024f))
                drawCircle(Color.White.copy(alpha = 0.15f), radius * 0.95f, style = Stroke(1.dp.toPx()))
                drawCircle(ring, radius)
                drawCircle(accent, radius * 0.66f, style = Stroke(4.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.8f), radius * 0.66f, style = Stroke(1.dp.toPx()))
                drawCircle(Color.Black, radius * 0.635f)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            url = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .fillMaxSize(0.61f)
                    .graphicsLayer {
                        rotationZ =
                            angle
                    }.clip(CircleShape),
        )
        Box(
            Modifier.fillMaxSize(0.19f).background(Color.Black.copy(alpha = 0.65f), CircleShape).border(1.dp, Color.DarkGray, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxSize(0.72f).background(Color.Black, CircleShape).border(2.dp, Color.DarkGray, CircleShape))
        }
    }
}

@Composable
private fun DeckButton(
    icon: ImageVector,
    label: StringResource,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(
                48.dp,
            ).clip(
                CircleShape,
            ).background(
                buttonFace,
            ).border(1.dp, if (highlighted) tint else Color(0xFF343438), CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, stringResource(label), Modifier.fillMaxSize(0.56f), tint = tint)
    }
}

@Composable
private fun DiscmanColors(
    selected: Int,
    onDismiss: (Int?) -> Unit,
) {
    Dialog(onDismissRequest = { onDismiss(null) }) {
        Column(
            Modifier
                .clip(panelShape)
                .background(Color(0xFF18181B))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(Res.string.discman_color), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            FlowRow(maxItemsInEachRow = 5, horizontalArrangement = Arrangement.Center) {
                accents.forEachIndexed { index, (color, label) ->
                    val description = stringResource(label)
                    val outline = if (index == selected) Color.White else Color.Transparent
                    Box(
                        Modifier
                            .size(48.dp)
                            .semantics {
                                contentDescription = description
                            }.selectable(index == selected, role = Role.RadioButton, onClick = { onDismiss(index) })
                            .padding(4.dp)
                            .border(2.dp, outline, CircleShape)
                            .padding(4.dp)
                            .background(color, CircleShape),
                    )
                }
            }
            Text(stringResource(accents[selected].second), color = Color.White, textAlign = TextAlign.Center)
        }
    }
}
