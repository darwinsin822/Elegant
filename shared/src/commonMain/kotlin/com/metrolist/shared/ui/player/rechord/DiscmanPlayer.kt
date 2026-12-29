package com.metrolist.shared.ui.player.rechord

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_favorites
import com.metrolist.shared.generated.resources.discman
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
import com.metrolist.shared.generated.resources.discman_studio
import com.metrolist.shared.generated.resources.discman_track
import com.metrolist.shared.generated.resources.elegant_player_skin
import com.metrolist.shared.generated.resources.elegant_skin_default
import com.metrolist.shared.generated.resources.elegant_skin_picture
import com.metrolist.shared.generated.resources.elegant_skin_poster
import com.metrolist.shared.generated.resources.elegant_skin_vinyl
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.remove_from_favorites
import com.metrolist.shared.generated.resources.repeat_mode_all
import com.metrolist.shared.generated.resources.repeat_mode_off
import com.metrolist.shared.generated.resources.repeat_mode_one
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.unknown_artist
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.player.LocalPlayerContentActive
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.exp

internal val MetroChordPlayerSkin.label: StringResource
    get() =
        when (this) {
            MetroChordPlayerSkin.DEFAULT -> Res.string.elegant_skin_default
            MetroChordPlayerSkin.VINYL -> Res.string.elegant_skin_vinyl
            MetroChordPlayerSkin.PICTURE_DISC -> Res.string.elegant_skin_picture
            MetroChordPlayerSkin.POSTER -> Res.string.elegant_skin_poster
            MetroChordPlayerSkin.DISCMAN -> Res.string.discman
        }

enum class DiscmanLight(
    val color: Color,
    val label: StringResource,
) {
    CYAN(Color(0xFF00E5FF), Res.string.discman_color_cyan),
    VIOLET(Color(0xFFA855F7), Res.string.discman_color_violet),
    PINK(Color(0xFFFF1493), Res.string.discman_color_pink),
    GREEN(Color(0xFF39FF14), Res.string.discman_color_green),
    BLUE(Color(0xFF2979FF), Res.string.discman_color_blue),
    ORANGE(Color(0xFFFF6D00), Res.string.discman_color_orange),
    YELLOW(Color(0xFFFFEA00), Res.string.discman_color_yellow),
    RED(Color(0xFFFF1744), Res.string.discman_color_red),
    TURQUOISE(Color(0xFF00FFB2), Res.string.discman_color_turquoise),
    MAGENTA(Color(0xFFF500FF), Res.string.discman_color_magenta),
}

internal data class DiscmanControls(
    val queueIndex: Int,
    val shuffle: Boolean,
    val repeatMode: Int,
    val seekable: Boolean,
    val onShuffle: () -> Unit,
    val onRepeat: () -> Unit,
)

internal val LocalDiscmanControls = compositionLocalOf<DiscmanControls?> { null }

@Composable
internal fun DiscmanPlayer(
    controls: DiscmanControls,
    light: Color,
    artwork: String?,
    title: String,
    artist: String,
    playing: Boolean,
    liked: Boolean,
    rpmDegreesPerSecond: Float,
    progress: Float,
    elapsed: String,
    duration: String,
    onSeek: (Float) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPlayPause: () -> Unit,
    onLike: () -> Unit,
    onSkin: () -> Unit,
    onStudio: () -> Unit,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    onMore: () -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val wide = maxWidth > maxHeight && maxWidth >= 584.dp && maxHeight >= 248.dp
        val compact = !wide && (maxHeight < 660.dp || maxWidth < 350.dp)
        val deckWidth = if (wide) maxWidth * 0.49f else maxWidth - 32.dp
        // Room for the skin button, the control panel and the gaps around the deck.
        val deckHeight = if (wide) maxHeight else (maxHeight - 400.dp).coerceAtLeast(260.dp)
        val viewportHeight = maxHeight
        val diameter = minOf(deckWidth, deckHeight, 620.dp)
        val skinButton = @Composable { modifier: Modifier ->
            IconButton(
                onClick = onSkin,
                modifier = modifier.size(48.dp).background(charcoal, CircleShape).border(1.dp, light, CircleShape),
            ) {
                Icon(MetrolistIcons.Outlined.Palette, stringResource(Res.string.elegant_player_skin), tint = light)
            }
        }
        val deck = @Composable {
            DiscmanDeck(diameter, light, artwork, playing, rpmDegreesPerSecond, elapsed, controls, onStudio, onMore)
        }
        val panel = @Composable {
            Column(
                Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 8.dp else 12.dp)
                    .background(Brush.verticalGradient(listOf(charcoal, Color.Black)), RoundedCornerShape(30.dp))
                    .border(1.dp, steel.copy(alpha = 0.45f), RoundedCornerShape(30.dp))
                    .padding(if (compact) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(if (compact) 56.dp else 64.dp).clip(RoundedCornerShape(12.dp))) { ReChordCover(artwork) }
                    Column(Modifier.weight(1f).padding(horizontal = if (compact) 8.dp else 12.dp)) {
                        Text(
                            title,
                            color = Color.White,
                            fontSize = if (compact) 18.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            artist.ifBlank { stringResource(Res.string.unknown_artist) },
                            color = Color.LightGray,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onLike) {
                        Icon(
                            if (liked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                            stringResource(if (liked) Res.string.remove_from_favorites else Res.string.add_to_favorites),
                            tint = if (liked) light else Color.White,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = progress,
                    onValueChange = onSeek,
                    enabled = controls.seekable,
                    colors = SliderDefaults.colors(thumbColor = light, activeTrackColor = light, inactiveTrackColor = Color.DarkGray),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(elapsed, color = light, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    Text(duration, color = Color.LightGray, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
                Row(
                    Modifier.fillMaxWidth().height(84.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DiscmanKey(MetrolistIcons.Outlined.Lyrics, Res.string.lyrics, onLyrics)
                    DiscmanKey(MetrolistIcons.Rounded.SkipPrevious, Res.string.previous, onPrevious)
                    DiscmanKey(
                        if (playing) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                        if (playing) Res.string.pause else Res.string.play,
                        onPlayPause,
                        size = 72.dp,
                        glow = light,
                    )
                    DiscmanKey(MetrolistIcons.Rounded.SkipNext, Res.string.next, onNext)
                    DiscmanKey(MetrolistIcons.AutoMirrored.Filled.QueueMusic, Res.string.queue, onQueue)
                }
            }
        }
        if (wide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(deckWidth, diameter), contentAlignment = Alignment.Center) {
                    deck()
                    skinButton(Modifier.align(Alignment.TopEnd).padding(end = 8.dp))
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    panel()
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(top = if (compact) 0.dp else 8.dp, bottom = if (compact) 8.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().padding(end = 16.dp), contentAlignment = Alignment.CenterEnd) {
                    skinButton(Modifier)
                }
                Box(Modifier.padding(top = 4.dp, bottom = 24.dp)) { deck() }
                panel()
            }
        }
    }
}

private val steel = Color(0xFF555961)
private val charcoal = Color(0xFF16171A)
private val rim = Brush.sweepGradient(listOf(charcoal, steel, Color.Black, Color.LightGray, charcoal, steel, charcoal))

@Composable
private fun DiscmanDeck(
    diameter: Dp,
    light: Color,
    artwork: String?,
    playing: Boolean,
    rpmDegreesPerSecond: Float,
    elapsed: String,
    controls: DiscmanControls,
    onStudio: () -> Unit,
    onMore: () -> Unit,
) {
    Box(
        Modifier.size(diameter).drawWithCache {
            val r = size.minDimension / 2
            val shell =
                Brush.linearGradient(
                    0f to charcoal,
                    0.23f to steel,
                    0.45f to charcoal,
                    0.77f to Color.Black,
                    1f to steel,
                )
            val lid = Brush.verticalGradient(listOf(steel, charcoal, Color.Transparent), endY = r * 0.45f)
            val neon =
                Brush.radialGradient(
                    0.64f to Color.Transparent,
                    0.78f to light.copy(alpha = 0.35f),
                    1f to Color.Transparent,
                    radius = r * 0.84f,
                )
            onDrawBehind {
                drawCircle(rim, r * 0.995f)
                drawCircle(Color.Black, r * 0.974f)
                drawCircle(shell, r * 0.955f)
                drawCircle(rim, r * 0.92f, style = Stroke(r * 0.006f))
                drawArc(lid, 216f, 108f, false, Offset(r * 0.07f, r * 0.07f), size * 0.93f)
                drawCircle(rim, r * 0.713f)
                drawCircle(Color.Black, r * 0.699f)
                drawCircle(neon, r * 0.84f)
                drawCircle(light, r * 0.658f, style = Stroke(r * 0.026f))
                drawCircle(lerp(light, Color.White, 0.65f), r * 0.66f, style = Stroke(r * 0.006f))
                drawCircle(Color.Black, r * 0.63f)
                drawCircle(rim, r * 0.617f)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(Res.string.discman),
            Modifier.align(Alignment.TopCenter).padding(top = diameter * 0.061f),
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            fontSize = (diameter.value * 0.056f).sp,
            letterSpacing = 1.sp,
            maxLines = 1,
        )
        DiscmanDisc(diameter * 0.604f, artwork, playing && LocalPlayerContentActive.current, rpmDegreesPerSecond)
        val x = diameter * 0.37f
        val y = diameter * 0.19f
        Box(Modifier.offset(-x, -y)) {
            DiscmanKey(
                MetrolistIcons.Rounded.Shuffle,
                Res.string.shuffle,
                controls.onShuffle,
                tint = if (controls.shuffle) light else Color.White,
            )
        }
        Box(Modifier.offset(-x, y)) {
            DiscmanKey(
                if (controls.repeatMode == 1) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                when (controls.repeatMode) {
                    1 -> Res.string.repeat_mode_one
                    2 -> Res.string.repeat_mode_all
                    else -> Res.string.repeat_mode_off
                },
                controls.onRepeat,
                tint = if (controls.repeatMode == 0) Color.White else light,
            )
        }
        Box(Modifier.offset(x, -y)) { DiscmanKey(MetrolistIcons.Outlined.Equalizer, Res.string.discman_studio, onStudio) }
        Box(Modifier.offset(x, y)) { DiscmanKey(MetrolistIcons.Rounded.MoreVert, Res.string.more_options, onMore) }
        // The inset LCD scales with the shell; the panel below uses system text scaling.
        val lcdScale = (diameter.value / 340f).coerceAtMost(1.3f) / LocalDensity.current.fontScale
        Column(
            Modifier
                .offset(x = -diameter * 0.395f)
                .background(rim, RoundedCornerShape(6.dp))
                .padding(2.dp)
                .background(Color.Black, RoundedCornerShape(4.dp))
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (controls.queueIndex >= 0) {
                Text(
                    stringResource(Res.string.discman_track, (controls.queueIndex + 1).toString().padStart(2, '0')),
                    fontFamily = FontFamily.Monospace,
                    color = light,
                    fontSize = (10 * lcdScale).sp,
                    lineHeight = (12 * lcdScale).sp,
                )
            }
            Text(
                elapsed,
                fontFamily = FontFamily.Monospace,
                color = light,
                fontSize = (minOf(14f, 88f / elapsed.length.coerceAtLeast(1)) * lcdScale).sp,
                lineHeight = (16 * lcdScale).sp,
            )
        }
    }
}

@Composable
private fun DiscmanDisc(
    size: Dp,
    artwork: String?,
    spinning: Boolean,
    rpmDegreesPerSecond: Float,
) {
    var angle by remember(artwork) { mutableFloatStateOf(0f) }
    var velocity by remember(artwork) { mutableFloatStateOf(0f) }
    LaunchedEffect(artwork, spinning, rpmDegreesPerSecond) {
        if (!spinning && abs(velocity) < 0.05f) {
            velocity = 0f
            return@LaunchedEffect
        }
        var previous = withFrameNanos { it }
        while (spinning || abs(velocity) >= 0.05f) {
            val now = withFrameNanos { it }
            val elapsedSeconds = ((now - previous) / 1_000_000_000f).coerceIn(0f, 0.05f)
            previous = now
            val target = if (spinning) rpmDegreesPerSecond else 0f
            val response = if (spinning) 2.6f else 2.1f
            val blend = 1f - exp(-elapsedSeconds * response)
            velocity += (target - velocity) * blend
            angle = (angle + velocity * elapsedSeconds) % 360f
        }
        velocity = 0f
    }
    Box(Modifier.size(size).clip(CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = angle }) { ReChordCover(artwork) }
        Box(
            Modifier.fillMaxSize().background(
                Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.19f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.White.copy(alpha = 0.15f),
                        Color.Transparent,
                    ),
                ),
            ),
        )
        Box(
            Modifier
                .size(size * 0.32f)
                .background(Color.Black.copy(alpha = 0.72f), CircleShape)
                .border(1.dp, rim, CircleShape),
        )
        Box(Modifier.size(size * 0.24f).background(Color.Black, CircleShape).border(2.dp, rim, CircleShape))
    }
}

@Composable
private fun DiscmanKey(
    icon: ImageVector,
    label: StringResource,
    onClick: () -> Unit,
    tint: Color = Color.White,
    size: Dp = 48.dp,
    glow: Color? = null,
) {
    Box(
        Modifier
            .size(size)
            .drawWithCache {
                val halo = glow?.let { Brush.radialGradient(listOf(it, it.copy(alpha = 0f)), radius = this.size.width * 0.75f) }
                onDrawBehind {
                    if (halo != null) drawCircle(halo, radius = this.size.width * 0.75f)
                }
            }.clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(3.dp)
            .background(Brush.verticalGradient(listOf(steel, charcoal, Color.Black)), CircleShape)
            .border(1.dp, rim, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (glow != null) {
            Box(Modifier.fillMaxSize().border(2.dp, glow, CircleShape))
        }
        Icon(icon, stringResource(label), tint = glow ?: tint, modifier = Modifier.size(size * 0.52f))
    }
}
