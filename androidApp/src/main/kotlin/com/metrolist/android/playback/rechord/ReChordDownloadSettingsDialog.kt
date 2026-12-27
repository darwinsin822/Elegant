/*
 * Copyright (C) 2026 ReChord / BitChord Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.android.playback.rechord

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metrolist.shared.ui.icons.MetrolistIcons

private enum class ReChordDownloadSubPage {
    MAIN,
    QUALITY,
    SAVE_LOCATION,
    SONG_TEMPLATE,
    PLAYLIST_TEMPLATE,
}

/**
 * Full-screen ReChord-style Download Settings UI matching Screenshots #1 & #2,
 * adapted to Elegant's Obsidian & Champagne Gold aesthetic.
 */
@Composable
fun ReChordDownloadSettingsDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { ReChordDownloadSettings.ensureInitialized(context) }

    val quality by ReChordDownloadSettings.quality.collectAsState()
    val wifiOnly by ReChordDownloadSettings.wifiOnly.collectAsState()
    val saveMode by ReChordDownloadSettings.saveMode.collectAsState()
    val folderUri by ReChordDownloadSettings.folderUri.collectAsState()
    val songTemplate by ReChordDownloadSettings.songTemplate.collectAsState()
    val playlistTemplate by ReChordDownloadSettings.playlistTemplate.collectAsState()
    val keepPlaylistsUpdated by ReChordDownloadSettings.keepPlaylistsUpdated.collectAsState()

    var subPage by remember { mutableStateOf(ReChordDownloadSubPage.MAIN) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Top Back Button + Title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                if (subPage == ReChordDownloadSubPage.MAIN) {
                                    onDismiss()
                                } else {
                                    subPage = ReChordDownloadSubPage.MAIN
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Atrás",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                val headerTitle = when (subPage) {
                    ReChordDownloadSubPage.MAIN -> "Descargas"
                    ReChordDownloadSubPage.QUALITY -> "Calidad de descarga"
                    ReChordDownloadSubPage.SAVE_LOCATION -> "Guardar en"
                    ReChordDownloadSubPage.SONG_TEMPLATE -> "Plantilla de archivos y carpetas"
                    ReChordDownloadSubPage.PLAYLIST_TEMPLATE -> "Plantilla de lista de reproducción"
                }

                Text(
                    text = headerTitle,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )

                Spacer(modifier = Modifier.height(6.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    when (subPage) {
                        ReChordDownloadSubPage.MAIN -> {
                            DownloadSettingsRow(
                                icon = MetrolistIcons.Outlined.Download,
                                title = "Calidad de descarga",
                                subtitle = quality.shortSummary,
                                trailingText = quality.title,
                                onClick = { subPage = ReChordDownloadSubPage.QUALITY },
                            )

                            DownloadSettingsSwitchRow(
                                icon = MetrolistIcons.Outlined.Shield,
                                title = "Descargar solo mediante Wi-Fi",
                                subtitle = "Evita consumo de datos móviles al descargar localmente",
                                checked = wifiOnly,
                                onCheckedChange = { ReChordDownloadSettings.setWifiOnly(context, it) },
                            )

                            DownloadSettingsRow(
                                icon = MetrolistIcons.Outlined.Folder,
                                title = "Guardar en",
                                subtitle = "Las descargas existentes permanecen donde están. Los nuevos archivos locales se guardan aquí.",
                                trailingText = if (saveMode == ReChordSaveMode.CUSTOM && !folderUri.isNullOrBlank()) {
                                    "Personalizada"
                                } else {
                                    saveMode.label
                                },
                                onClick = { subPage = ReChordDownloadSubPage.SAVE_LOCATION },
                            )

                            DownloadSettingsRow(
                                icon = MetrolistIcons.Outlined.Description,
                                title = "Plantilla de archivos y carpetas",
                                subtitle = songTemplate,
                                onClick = { subPage = ReChordDownloadSubPage.SONG_TEMPLATE },
                            )

                            DownloadSettingsRow(
                                icon = MetrolistIcons.AutoMirrored.Filled.QueueMusic,
                                title = "Plantilla de lista de reproducción",
                                subtitle = playlistTemplate,
                                onClick = { subPage = ReChordDownloadSubPage.PLAYLIST_TEMPLATE },
                            )

                            DownloadSettingsSwitchRow(
                                icon = MetrolistIcons.Outlined.Sync,
                                title = "Mantener playlists actualizadas",
                                subtitle = "Comprueba dos veces al día y descarga las canciones nuevas de tus playlists descargadas",
                                checked = keepPlaylistsUpdated,
                                onCheckedChange = { ReChordDownloadSettings.setKeepPlaylistsUpdated(context, it) },
                            )
                        }

                        ReChordDownloadSubPage.QUALITY -> {
                            ReChordDownloadQuality.entries.forEachIndexed { idx, option ->
                                val selected = option == quality
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            ReChordDownloadSettings.setQuality(context, option)
                                            subPage = ReChordDownloadSubPage.MAIN
                                        }
                                        .padding(horizontal = 12.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.title,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = option.description,
                                            fontSize = 13.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (selected) {
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Icon(
                                            imageVector = MetrolistIcons.Outlined.LibraryAddCheck,
                                            contentDescription = "Seleccionado",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                if (idx < ReChordDownloadQuality.entries.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Para archivos guardados en este dispositivo",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }

                        ReChordDownloadSubPage.SAVE_LOCATION -> {
                            SaveLocationChoiceContent(
                                currentMode = saveMode,
                                currentUri = folderUri,
                                onDone = { subPage = ReChordDownloadSubPage.MAIN },
                            )
                        }

                        ReChordDownloadSubPage.SONG_TEMPLATE -> {
                            TemplateEditorContent(
                                initialValue = songTemplate,
                                presets = ReChordDownloadPathTemplate.SONG_PRESETS,
                                isPlaylist = false,
                                onSave = {
                                    ReChordDownloadSettings.setSongTemplate(context, it)
                                    subPage = ReChordDownloadSubPage.MAIN
                                },
                            )
                        }

                        ReChordDownloadSubPage.PLAYLIST_TEMPLATE -> {
                            TemplateEditorContent(
                                initialValue = playlistTemplate,
                                presets = ReChordDownloadPathTemplate.PLAYLIST_PRESETS,
                                isPlaylist = true,
                                onSave = {
                                    ReChordDownloadSettings.setPlaylistTemplate(context, it)
                                    subPage = ReChordDownloadSubPage.MAIN
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
    }
}

@Composable
private fun DownloadSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = MetrolistIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun DownloadSettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF22C55E),
            ),
        )
    }
}

@Composable
private fun SaveLocationChoiceContent(
    currentMode: ReChordSaveMode,
    currentUri: String?,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { picked: Uri? ->
        if (picked == null) return@rememberLauncherForActivityResult
        val granted = runCatching {
            context.contentResolver.takePersistableUriPermission(
                picked,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            true
        }.getOrDefault(false)
        if (!granted) {
            Toast.makeText(context, "No se pudo obtener permiso en esa carpeta", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        ReChordDownloadSettings.setFolderUri(context, picked.toString())
        ReChordDownloadSettings.setSaveMode(context, ReChordSaveMode.CUSTOM)
        onDone()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReChordSaveMode.entries.forEach { mode ->
            val selected = mode == currentMode
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (mode == ReChordSaveMode.CUSTOM) {
                            picker.launch(null)
                        } else {
                            ReChordDownloadSettings.setSaveMode(context, mode)
                            onDone()
                        }
                    },
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mode.label,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        if (mode == ReChordSaveMode.CUSTOM && !currentUri.isNullOrBlank()) {
                            Text(
                                text = currentUri,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (selected) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.LibraryAddCheck,
                            contentDescription = "Seleccionado",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateEditorContent(
    initialValue: String,
    presets: List<String>,
    isPlaylist: Boolean,
    onSave: (String) -> Unit,
) {
    var draft by remember(initialValue) { mutableStateOf(initialValue) }
    val error = remember(draft) { ReChordDownloadPathTemplate.validate(draft) }
    val preview = remember(draft) {
        ReChordDownloadPathTemplate.render(
            template = draft,
            metadata = ReChordDownloadPathTemplate.Metadata(
                title = "Alexandra",
                artist = "Aventura",
                albumArtist = "Aventura",
                album = "The Last",
                trackNumber = 1,
                playlist = if (isPlaylist) "Clásicos" else null,
                id = "demo",
            ),
        ).relativePath + ".m4a"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text("Plantilla") },
            isError = error != null,
            supportingText = {
                Text(error?.message() ?: "Vista previa: $preview")
            },
            modifier = Modifier.fillMaxWidth(),
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ReChordDownloadPathTemplate.ALLOWED_TAGS.forEach { tag ->
                FilterChip(
                    selected = false,
                    onClick = { draft = "$draft{$tag}" },
                    label = { Text("{$tag}", fontFamily = FontFamily.Monospace) },
                )
            }
        }

        Text(
            text = "Plantillas sugeridas",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        presets.forEach { preset ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 1.dp,
                        color = if (draft == preset) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { draft = preset },
            ) {
                Text(
                    text = preset,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        OutlinedButton(
            onClick = { if (error == null) onSave(draft.trim()) },
            enabled = error == null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Guardar plantilla")
        }
    }
}
