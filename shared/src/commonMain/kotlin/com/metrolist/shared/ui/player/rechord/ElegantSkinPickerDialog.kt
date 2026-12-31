/*
 * Copyright (C) 2026 DarwinSin (Darwin Pinargote Franco) — Elegant
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.appearance_player_style
import com.metrolist.shared.generated.resources.discman_name
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

@Composable
fun ElegantSkinPickerDialog(
    currentSkin: MetroChordPlayerSkin,
    currentFinish: VinylDiscFinish,
    accentColor: Color,
    onSelectSkin: (MetroChordPlayerSkin) -> Unit,
    onSelectFinish: (VinylDiscFinish) -> Unit,
    onDismiss: () -> Unit,
    includeDiscman: Boolean = false,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF17171A))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(26.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
        ) {
            Text(
                text = stringResource(Res.string.appearance_player_style),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Elige la estética del reproductor y el acabado del vinilo",
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 12.5.sp,
            )

            Spacer(modifier = Modifier.height(16.dp))

            val skins: List<Pair<MetroChordPlayerSkin, ImageVector>> =
                buildList {
                    if (includeDiscman) add(MetroChordPlayerSkin.DISCMAN to MetrolistIcons.Outlined.Album)
                    add(MetroChordPlayerSkin.VINYL to MetrolistIcons.Outlined.Album)
                    add(MetroChordPlayerSkin.PICTURE_DISC to MetrolistIcons.Outlined.Radio)
                    add(MetroChordPlayerSkin.POSTER to MetrolistIcons.Outlined.Lyrics)
                    add(MetroChordPlayerSkin.DEFAULT to MetrolistIcons.Outlined.MusicNote)
                }

            skins.forEach { (skin, icon) ->
                val selected = skin == currentSkin
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                            .border(
                                width = 1.dp,
                                color = if (selected) accentColor.copy(alpha = 0.55f) else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                            ).clickable { onSelectSkin(skin) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) accentColor else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = skin.displayName ?: stringResource(Res.string.discman_name),
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.LibraryAddCheck,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (currentSkin == MetroChordPlayerSkin.VINYL || currentSkin == MetroChordPlayerSkin.DEFAULT) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "ACABADO DEL VINILO",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VinylDiscFinish.entries.forEach { finish ->
                        val active = finish == currentFinish
                        val (previewBase, _, _) = finish.resolveColors(accentColor)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onSelectFinish(finish) },
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(previewBase)
                                        .border(
                                            width = if (active) 2.5.dp else 1.dp,
                                            color = if (active) accentColor else Color.White.copy(alpha = 0.2f),
                                            shape = CircleShape,
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = MetrolistIcons.Outlined.LibraryAddCheck,
                                        contentDescription = finish.displayName,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text =
                                    when (finish) {
                                        VinylDiscFinish.MATTE_BLACK -> "Mate"
                                        VinylDiscFinish.DYNAMIC_COVER -> "Carátula"
                                        else -> finish.displayName.substringBefore(" ")
                                    },
                                color = if (active) accentColor else Color.White.copy(alpha = 0.62f),
                                fontSize = 10.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Listo",
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
