/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

/**
 * MetroSpot Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.local.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.local.model.LocalAlbum
import com.metrolist.android.local.model.LocalArtist
import com.metrolist.android.local.model.LocalAudioTrack
import com.metrolist.android.local.rememberLocalCover
import com.metrolist.android.local.model.LocalFolder
import com.metrolist.android.local.model.LocalSortOrder
import com.metrolist.android.local.model.tracksMatching
import com.metrolist.android.local.viewmodel.LocalMusicTab
import com.metrolist.android.local.viewmodel.LocalMusicViewModel
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.ui.component.tabContentTopPadding
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_queue
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.details
import com.metrolist.shared.generated.resources.error_unknown
import com.metrolist.shared.generated.resources.filter_local
import com.metrolist.shared.generated.resources.local_album_meta
import com.metrolist.shared.generated.resources.local_albums
import com.metrolist.shared.generated.resources.local_artist_meta
import com.metrolist.shared.generated.resources.local_artists
import com.metrolist.shared.generated.resources.local_find_copies
import com.metrolist.shared.generated.resources.local_folders
import com.metrolist.shared.generated.resources.local_grant_permission
import com.metrolist.shared.generated.resources.local_music_empty
import com.metrolist.shared.generated.resources.local_path
import com.metrolist.shared.generated.resources.local_permission_required
import com.metrolist.shared.generated.resources.local_play_all
import com.metrolist.shared.generated.resources.local_rescan
import com.metrolist.shared.generated.resources.local_shuffle
import com.metrolist.shared.generated.resources.local_songs
import com.metrolist.shared.generated.resources.local_sort
import com.metrolist.shared.generated.resources.local_sort_artist
import com.metrolist.shared.generated.resources.local_sort_date_added
import com.metrolist.shared.generated.resources.local_sort_duration
import com.metrolist.shared.generated.resources.local_sort_title_asc
import com.metrolist.shared.generated.resources.local_sort_title_desc
import com.metrolist.shared.generated.resources.local_track_count
import com.metrolist.shared.generated.resources.ok
import com.metrolist.shared.generated.resources.play_next
import com.metrolist.shared.generated.resources.search
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.utils.formatDuration
import org.jetbrains.compose.resources.stringResource
import org.koin.androidx.compose.koinViewModel

private fun accentColorFromString(text: String): Color {
    val hash = text.hashCode()
    val hue = ((hash and 0xFF_FF_FF).toLong() * 360L / 0xFF_FF_FFL).toFloat()
    return Color.hsl(hue.coerceIn(0f, 359f), 0.55f, 0.42f)
}

@Composable
fun LocalMusicScreen(
    floatingActionsBottomInset: State<Dp>,
    viewModel: LocalMusicViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current

    val scanResult by viewModel.scanResult.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()

    val filteredTracks by viewModel.filteredTracks.collectAsState()
    val filteredFolders by viewModel.filteredFolders.collectAsState()
    val filteredArtists by viewModel.filteredArtists.collectAsState()
    val filteredAlbums by viewModel.filteredAlbums.collectAsState()

    val selectedFolder by viewModel.selectedFolder.collectAsState()
    val selectedAlbum by viewModel.selectedAlbum.collectAsState()
    val selectedArtist by viewModel.selectedArtist.collectAsState()

    val includedFolders by viewModel.includedFolders.collectAsState()
    val excludedFolders by viewModel.excludedFolders.collectAsState()
    val discoveredFolders by viewModel.discoveredFolders.collectAsState()
    val folderAliases by viewModel.folderAliases.collectAsState()
    val pinnedFolders by viewModel.pinnedFolders.collectAsState()

    var showFolderManagerDialog by remember { mutableStateOf(false) }
    var folderPendingExclusion by remember { mutableStateOf<LocalFolder?>(null) }
    var folderCheckingCopies by remember { mutableStateOf<LocalFolder?>(null) }
    var folderPendingRename by remember { mutableStateOf<LocalFolder?>(null) }
    var folderShowingPath by remember { mutableStateOf<LocalFolder?>(null) }

    val currentSong by playerConnection?.currentSong?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) }
    val isPlaying by playerConnection?.isPlaying?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) }
    val nowPlayingId = currentSong?.id

    val permissionRequiredText = stringResource(Res.string.local_permission_required)
    val localQueueTitle = stringResource(Res.string.filter_local)
    val miniPlayerInset = LocalMiniPlayerBottomInset.current
    val topPadding = tabContentTopPadding()
    val bottomPadding = maxOf(miniPlayerInset, floatingActionsBottomInset.value)

    var hasPermission by remember {
        mutableStateOf(LocalMusicViewModel.hasStoragePermission(context))
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) { isGranted ->
            hasPermission = isGranted
            if (isGranted) {
                viewModel.rescan()
            } else {
                Toast.makeText(context, permissionRequiredText, Toast.LENGTH_SHORT).show()
            }
        }

    BackHandler(enabled = selectedFolder != null || selectedAlbum != null || selectedArtist != null) {
        when {
            selectedFolder != null -> viewModel.selectFolder(null)
            selectedAlbum != null -> viewModel.selectAlbum(null)
            selectedArtist != null -> viewModel.selectArtist(null)
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(top = topPadding, bottom = miniPlayerInset),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = scanResult.isScanning) {
                LinearProgressIndicator(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }

            if (!hasPermission) {
                PermissionRequiredCard(
                    onRequest = {
                        val perm =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Manifest.permission.READ_MEDIA_AUDIO
                            } else {
                                Manifest.permission.READ_EXTERNAL_STORAGE
                            }
                        permissionLauncher.launch(perm)
                    },
                )
                return@Column
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text(stringResource(Res.string.search)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(
                                    imageVector = MetrolistIcons.Outlined.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        ),
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(8.dp))

                if (activeTab == LocalMusicTab.SONGS &&
                    selectedFolder == null &&
                    selectedAlbum == null &&
                    selectedArtist == null
                ) {
                    var showSort by remember { mutableStateOf(false) }
                    Box {
                        FilledTonalIconButton(
                            onClick = { showSort = true },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.Tune,
                                contentDescription = stringResource(Res.string.local_sort),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                            LocalSortOrder.entries.forEach { order ->
                                val label =
                                    when (order) {
                                        LocalSortOrder.TITLE_ASC -> stringResource(Res.string.local_sort_title_asc)
                                        LocalSortOrder.TITLE_DESC -> stringResource(Res.string.local_sort_title_desc)
                                        LocalSortOrder.ARTIST_ASC -> stringResource(Res.string.local_sort_artist)
                                        LocalSortOrder.DURATION_DESC -> stringResource(Res.string.local_sort_duration)
                                        LocalSortOrder.DATE_MODIFIED_DESC -> stringResource(Res.string.local_sort_date_added)
                                    }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            fontWeight = if (sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                                            color =
                                                if (sortOrder == order) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                        )
                                    },
                                    leadingIcon =
                                        if (sortOrder == order) {
                                            {
                                                Icon(
                                                    imageVector = MetrolistIcons.Outlined.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                    onClick = {
                                        viewModel.setSortOrder(order)
                                        showSort = false
                                    },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                FilledTonalIconButton(
                    onClick = { showFolderManagerDialog = true },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Folder,
                        contentDescription = "Gestionar carpetas",
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalIconButton(
                    onClick = { viewModel.rescan() },
                    modifier = Modifier.size(48.dp),
                ) {
                    if (scanResult.isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Sync,
                            contentDescription = stringResource(Res.string.local_rescan),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = Triple(selectedFolder, selectedAlbum, selectedArtist),
                transitionSpec = {
                    (slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(tween(220)))
                        .togetherWith(slideOutVertically(targetOffsetY = { -it / 5 }) + fadeOut(tween(180)))
                        .using(SizeTransform(clip = false))
                },
                label = "detail_transition",
            ) { (folder, album, artist) ->
                when {
                    folder != null -> {
                        FolderDetailView(
                            folder = folder,
                            searchQuery = searchQuery,
                            sortOrder = sortOrder,
                            nowPlayingId = nowPlayingId,
                            isPlaying = isPlaying,
                            bottomFabPadding = (bottomPadding - miniPlayerInset).coerceAtLeast(0.dp),
                            onBack = { viewModel.selectFolder(null) },
                            onPlaySong = { index, songs ->
                                playerConnection?.playQueue(
                                    songs = songs.map { it.toSongItem() },
                                    startIndex = index,
                                    queueTitle = folder.name,
                                    finite = true,
                                )
                            },
                            onShuffle = { tracksToShuffle ->
                                playerConnection?.shuffleQueue(
                                    songs = tracksToShuffle.map { it.toSongItem() },
                                    queueTitle = folder.name,
                                    finite = true,
                                )
                            },
                        )
                    }

                    album != null -> {
                        AlbumDetailView(
                            album = album,
                            searchQuery = searchQuery,
                            nowPlayingId = nowPlayingId,
                            isPlaying = isPlaying,
                            bottomFabPadding = (bottomPadding - miniPlayerInset).coerceAtLeast(0.dp),
                            onBack = { viewModel.selectAlbum(null) },
                            onPlaySong = { index, songs ->
                                playerConnection?.playQueue(
                                    songs = songs.map { it.toSongItem() },
                                    startIndex = index,
                                    queueTitle = album.title,
                                    finite = true,
                                )
                            },
                            onShuffle = { tracksToShuffle ->
                                playerConnection?.shuffleQueue(
                                    songs = tracksToShuffle.map { it.toSongItem() },
                                    queueTitle = album.title,
                                    finite = true,
                                )
                            },
                        )
                    }

                    artist != null -> {
                        ArtistDetailView(
                            artist = artist,
                            searchQuery = searchQuery,
                            nowPlayingId = nowPlayingId,
                            isPlaying = isPlaying,
                            bottomFabPadding = (bottomPadding - miniPlayerInset).coerceAtLeast(0.dp),
                            onBack = { viewModel.selectArtist(null) },
                            onPlaySong = { index, songs ->
                                playerConnection?.playQueue(
                                    songs = songs.map { it.toSongItem() },
                                    startIndex = index,
                                    queueTitle = artist.name,
                                    finite = true,
                                )
                            },
                            onShuffle = { tracksToShuffle ->
                                playerConnection?.shuffleQueue(
                                    songs = tracksToShuffle.map { it.toSongItem() },
                                    queueTitle = artist.name,
                                    finite = true,
                                )
                            },
                        )
                    }

                    else -> {
                        MainTabsContent(
                            activeTab = activeTab,
                            filteredFolders = filteredFolders,
                            filteredArtists = filteredArtists,
                            filteredAlbums = filteredAlbums,
                            filteredTracks = filteredTracks,
                            folderAliases = folderAliases,
                            pinnedFolders = pinnedFolders,
                            nowPlayingId = nowPlayingId,
                            isPlaying = isPlaying,
                            bottomFabPadding = (bottomPadding - miniPlayerInset).coerceAtLeast(0.dp),
                            onTabChange = { viewModel.setTab(it) },
                            onFolderClick = { viewModel.selectFolder(it) },
                            onPlayFolder = { fld ->
                                val ordered = sortTracksByOrder(fld.tracks, sortOrder)
                                playerConnection?.playQueue(
                                    songs = ordered.map { it.toSongItem() },
                                    startIndex = 0,
                                    queueTitle = folderAliases[fld.path] ?: fld.name,
                                    finite = true,
                                )
                            },
                            onShuffleFolder = { fld ->
                                playerConnection?.shuffleQueue(
                                    songs = fld.tracks.map { it.toSongItem() },
                                    queueTitle = folderAliases[fld.path] ?: fld.name,
                                    finite = true,
                                )
                            },
                            onExcludeFolder = { fld -> folderPendingExclusion = fld },
                            onFindCopies = { folderCheckingCopies = it },
                            onRenameFolder = { fld -> folderPendingRename = fld },
                            onTogglePinFolder = { fld -> viewModel.togglePinFolder(fld.path) },
                            onShowFolderPath = { fld -> folderShowingPath = fld },
                            onArtistClick = { viewModel.selectArtist(it) },
                            onPlayArtist = { art ->
                                playerConnection?.playQueue(
                                    songs = art.tracks.map { it.toSongItem() },
                                    startIndex = 0,
                                    queueTitle = art.name,
                                    finite = true,
                                )
                            },
                            onAlbumClick = { viewModel.selectAlbum(it) },
                            onPlaySong = { index, songs ->
                                playerConnection?.playQueue(
                                    songs = songs.map { it.toSongItem() },
                                    startIndex = index,
                                    queueTitle = localQueueTitle,
                                    finite = true,
                                )
                            },
                            onShuffleSongs = {
                                playerConnection?.shuffleQueue(
                                    songs = filteredTracks.map { it.toSongItem() },
                                    queueTitle = localQueueTitle,
                                    finite = true,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    folderCheckingCopies?.let { folder ->
        FolderCopiesDialog(
            folder = folder,
            nowPlayingId = nowPlayingId,
            onDismiss = { folderCheckingCopies = null },
            onRefresh = viewModel::rescan,
        )
    }
    folderPendingExclusion?.let { target ->
        AlertDialog(
            onDismissRequest = { folderPendingExclusion = null },
            title = { Text("Quitar carpeta de la lista") },
            text = {
                Text(
                    "Se ocultará \"${target.name}\" de Elegant y se excluirá de futuros re-escaneos selectivos.\n\nNo se borrará ningún archivo de audio de tu dispositivo.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.excludeFolder(target.path)
                        folderPendingExclusion = null
                    },
                ) {
                    Text("Ocultar carpeta")
                }
            },
            dismissButton = {
                TextButton(onClick = { folderPendingExclusion = null }) {
                    Text("Cancelar")
                }
            },
        )
    }

    folderPendingRename?.let { target ->
        var aliasDraft by remember(target.path) { mutableStateOf(folderAliases[target.path] ?: target.name) }
        AlertDialog(
            onDismissRequest = { folderPendingRename = null },
            title = { Text("Editar nombre de carpeta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Original: ${target.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = aliasDraft,
                        onValueChange = { aliasDraft = it },
                        singleLine = true,
                        label = { Text("Nombre visible en Elegant") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = aliasDraft.trim()
                        viewModel.renameFolderAlias(
                            target.path,
                            if (cleaned == target.name) "" else cleaned,
                        )
                        folderPendingRename = null
                    },
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (folderAliases.containsKey(target.path)) {
                        TextButton(
                            onClick = {
                                viewModel.renameFolderAlias(target.path, "")
                                folderPendingRename = null
                            },
                        ) {
                            Text("Restaurar")
                        }
                    }
                    TextButton(onClick = { folderPendingRename = null }) {
                        Text("Cancelar")
                    }
                }
            },
        )
    }

    folderShowingPath?.let { target ->
        AlertDialog(
            onDismissRequest = { folderShowingPath = null },
            title = { Text(folderAliases[target.path] ?: target.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Ruta completa:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = target.path,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = "${target.trackCount} pistas detectadas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { folderShowingPath = null }) {
                    Text("Cerrar")
                }
            },
        )
    }

    if (showFolderManagerDialog) {
        LocalFolderManagerDialog(
            discoveredFolders = (discoveredFolders + scanResult.folders.map { it.path }).toSortedSet(),
            includedFolders = includedFolders,
            excludedFolders = excludedFolders,
            onToggleIncluded = { viewModel.toggleFolderIncluded(it) },
            onRestoreExcluded = { viewModel.restoreFolder(it) },
            onExcludeFolder = { viewModel.excludeFolder(it) },
            onAddCustomFolder = { viewModel.addCustomFolder(it) },
            onRestoreAllExcluded = { viewModel.restoreAllExcludedFolders() },
            onClearIncludedFilter = { viewModel.clearIncludedFilter() },
            onRescanSelective = {
                showFolderManagerDialog = false
                viewModel.rescan()
            },
            onDismiss = { showFolderManagerDialog = false },
        )
    }
}

@Composable
private fun MainTabsContent(
    activeTab: LocalMusicTab,
    filteredFolders: List<LocalFolder>,
    filteredArtists: List<LocalArtist>,
    filteredAlbums: List<LocalAlbum>,
    filteredTracks: List<LocalAudioTrack>,
    folderAliases: Map<String, String>,
    pinnedFolders: Set<String>,
    nowPlayingId: String?,
    isPlaying: Boolean,
    bottomFabPadding: Dp,
    onTabChange: (LocalMusicTab) -> Unit,
    onFolderClick: (LocalFolder) -> Unit,
    onPlayFolder: (LocalFolder) -> Unit,
    onShuffleFolder: (LocalFolder) -> Unit,
    onExcludeFolder: (LocalFolder) -> Unit,
    onFindCopies: (LocalFolder) -> Unit,
    onRenameFolder: (LocalFolder) -> Unit,
    onTogglePinFolder: (LocalFolder) -> Unit,
    onShowFolderPath: (LocalFolder) -> Unit,
    onArtistClick: (LocalArtist) -> Unit,
    onPlayArtist: (LocalArtist) -> Unit,
    onAlbumClick: (LocalAlbum) -> Unit,
    onPlaySong: (Int, List<LocalAudioTrack>) -> Unit,
    onShuffleSongs: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(
            selectedTabIndex = activeTab.ordinal,
            edgePadding = 16.dp,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(activeTab.ordinal, matchContentSize = false),
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            divider = {},
            modifier = Modifier.fillMaxWidth(),
        ) {
            LocalMusicTab.entries.forEach { tab ->
                val count =
                    when (tab) {
                        LocalMusicTab.FOLDERS -> filteredFolders.size
                        LocalMusicTab.ARTISTS -> filteredArtists.size
                        LocalMusicTab.ALBUMS -> filteredAlbums.size
                        LocalMusicTab.SONGS -> filteredTracks.size
                    }
                val tabTitle =
                    when (tab) {
                        LocalMusicTab.FOLDERS -> stringResource(Res.string.local_folders)
                        LocalMusicTab.ARTISTS -> stringResource(Res.string.local_artists)
                        LocalMusicTab.ALBUMS -> stringResource(Res.string.local_albums)
                        LocalMusicTab.SONGS -> stringResource(Res.string.local_songs)
                    }
                Tab(
                    selected = activeTab == tab,
                    onClick = { onTabChange(tab) },
                    text = {
                        Text(
                            text = if (count > 0) "$tabTitle ($count)" else tabTitle,
                            fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp,
                        )
                    },
                )
            }
        }

        when (activeTab) {
            LocalMusicTab.FOLDERS -> {
                FoldersTabContent(
                    folders = filteredFolders,
                    folderAliases = folderAliases,
                    pinnedFolders = pinnedFolders,
                    onFolderClick = onFolderClick,
                    onPlayFolder = onPlayFolder,
                    onShuffleFolder = onShuffleFolder,
                    onExcludeFolder = onExcludeFolder,
                    onFindCopies = onFindCopies,
                    onRenameFolder = onRenameFolder,
                    onTogglePinFolder = onTogglePinFolder,
                    onShowFolderPath = onShowFolderPath,
                )
            }

            LocalMusicTab.ARTISTS -> {
                ArtistsTabContent(
                    artists = filteredArtists,
                    onArtistClick = onArtistClick,
                    onPlayArtist = onPlayArtist,
                )
            }

            LocalMusicTab.ALBUMS -> {
                AlbumsTabContent(
                    albums = filteredAlbums,
                    onAlbumClick = onAlbumClick,
                )
            }

            LocalMusicTab.SONGS -> {
                SongsTabContent(
                    tracks = filteredTracks,
                    nowPlayingId = nowPlayingId,
                    isPlaying = isPlaying,
                    bottomFabPadding = bottomFabPadding,
                    onPlaySong = onPlaySong,
                    onShuffleSongs = if (filteredTracks.isNotEmpty()) onShuffleSongs else null,
                )
            }
        }
    }
}

@Composable
private fun LocalEmptyPlaceholder(
    icon: ImageVector,
    text: String,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .fillMaxSize()
                .padding(32.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(56.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PlayingBarsIndicator(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(290, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            val h = if (isPlaying) frac else 0.35f
            Box(
                modifier =
                    Modifier
                        .width(3.dp)
                        .height((14 * h).dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(color),
            )
        }
    }
}

@Composable
private fun FoldersTabContent(
    folders: List<LocalFolder>,
    folderAliases: Map<String, String>,
    pinnedFolders: Set<String>,
    onFolderClick: (LocalFolder) -> Unit,
    onPlayFolder: (LocalFolder) -> Unit,
    onShuffleFolder: (LocalFolder) -> Unit,
    onExcludeFolder: (LocalFolder) -> Unit,
    onFindCopies: (LocalFolder) -> Unit,
    onRenameFolder: (LocalFolder) -> Unit,
    onTogglePinFolder: (LocalFolder) -> Unit,
    onShowFolderPath: (LocalFolder) -> Unit,
) {
    if (folders.isEmpty()) {
        LocalEmptyPlaceholder(
            icon = MetrolistIcons.Outlined.Folder,
            text = stringResource(Res.string.local_music_empty),
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(folders, key = { it.path }) { folder ->
            val displayName = folderAliases[folder.path] ?: folder.name
            val isPinned = folder.path in pinnedFolders
            val accent = remember(displayName) { accentColorFromString(displayName) }
            var menuExpanded by remember { mutableStateOf(false) }

            ElevatedCard(
                colors =
                    CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ),
                shape = RoundedCornerShape(16.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .clickable { onFolderClick(folder) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.18f)),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Folder,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isPinned) {
                                Icon(
                                    imageVector = MetrolistIcons.Default.PushPin,
                                    contentDescription = "Fijada",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        val subtitle = buildString {
                            append(stringResource(Res.string.local_track_count, folder.trackCount))
                            if (folderAliases.containsKey(folder.path)) {
                                append(" · ")
                                append(folder.name)
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.MoreVert,
                                contentDescription = "Opciones de carpeta",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Reproducir en orden") },
                                leadingIcon = {
                                    Icon(MetrolistIcons.Outlined.PlayArrow, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onPlayFolder(folder)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Reproducción aleatoria") },
                                leadingIcon = {
                                    Icon(MetrolistIcons.Outlined.Shuffle, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onShuffleFolder(folder)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Editar nombre") },
                                leadingIcon = {
                                    Icon(MetrolistIcons.Outlined.Edit, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRenameFolder(folder)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (isPinned) "Desfijar carpeta" else "Fijar arriba") },
                                leadingIcon = {
                                    Icon(MetrolistIcons.Default.PushPin, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePinFolder(folder)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Ver ruta completa") },
                                leadingIcon = {
                                    Icon(MetrolistIcons.Outlined.Info, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onShowFolderPath(folder)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.local_find_copies)) },
                                leadingIcon = { Icon(MetrolistIcons.Outlined.Delete, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onFindCopies(folder)
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Ocultar carpeta",
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        MetrolistIcons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExcludeFolder(folder)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsTabContent(
    artists: List<LocalArtist>,
    onArtistClick: (LocalArtist) -> Unit,
    onPlayArtist: (LocalArtist) -> Unit,
) {
    if (artists.isEmpty()) {
        LocalEmptyPlaceholder(
            icon = MetrolistIcons.Outlined.Person,
            text = stringResource(Res.string.local_music_empty),
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(artists, key = { it.name }) { artist ->
            val accent = remember(artist.name) { accentColorFromString(artist.name) }
            ElevatedCard(
                colors =
                    CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ),
                shape = RoundedCornerShape(16.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .clickable { onArtistClick(artist) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(accent.copy(alpha = 0.35f), accent.copy(alpha = 0.1f)),
                                    ),
                                ),
                    ) {
                        Text(
                            text = artist.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text =
                                stringResource(
                                    Res.string.local_artist_meta,
                                    artist.trackCount,
                                    artist.albums.size,
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                        )
                    }

                    FilledTonalIconButton(onClick = { onPlayArtist(artist) }) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.PlayArrow,
                            contentDescription = stringResource(Res.string.local_play_all),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumsTabContent(
    albums: List<LocalAlbum>,
    onAlbumClick: (LocalAlbum) -> Unit,
) {
    if (albums.isEmpty()) {
        LocalEmptyPlaceholder(
            icon = MetrolistIcons.Outlined.Album,
            text = stringResource(Res.string.local_music_empty),
        )
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(albums, key = { "${it.id}_${it.title}_${it.artist}" }) { album ->
            val fallbackColor = remember(album.title) { accentColorFromString(album.title) }
            ElevatedCard(
                colors =
                    CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ),
                shape = RoundedCornerShape(16.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .clickable { onAlbumClick(album) },
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(fallbackColor.copy(alpha = 0.18f)),
                    ) {
                        val coverModel = rememberLocalCover(album.tracks.firstOrNull(), album.albumArtUri)
                        if (coverModel != null) {
                            AsyncImage(
                                model = coverModel,
                                contentDescription = album.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = album.title.take(1).uppercase(),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = fallbackColor,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(Res.string.local_album_meta, album.artist, album.trackCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SongsTabContent(
    tracks: List<LocalAudioTrack>,
    nowPlayingId: String?,
    isPlaying: Boolean,
    bottomFabPadding: Dp,
    onPlaySong: (Int, List<LocalAudioTrack>) -> Unit,
    onShuffleSongs: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val playNextText = stringResource(Res.string.play_next)
    val addToQueueText = stringResource(Res.string.add_to_queue)
    val unknownErrorText = stringResource(Res.string.error_unknown)

    if (tracks.isEmpty()) {
        LocalEmptyPlaceholder(
            icon = MetrolistIcons.Outlined.MusicNote,
            text = stringResource(Res.string.local_music_empty),
        )
        return
    }

    var trackForDetails by remember { mutableStateOf<LocalAudioTrack?>(null) }

    trackForDetails?.let { tr ->
        TrackDetailsDialog(track = tr, onDismiss = { trackForDetails = null })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (onShuffleSongs != null) bottomFabPadding + 88.dp else 8.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(tracks, key = { _, t -> t.songId }) { index, track ->
                val isCurrentTrack = track.songId == nowPlayingId
                val bgColor by animateColorAsState(
                    targetValue =
                        if (isCurrentTrack) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                    animationSpec = tween(300),
                    label = "row_bg",
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .clickable { onPlaySong(index, tracks) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        val coverModel = rememberLocalCover(track, track.albumArtUri)
                        if (coverModel != null) {
                            AsyncImage(
                                model = coverModel,
                                contentDescription = track.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        if (isCurrentTrack) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.38f)),
                            )
                            PlayingBarsIndicator(
                                isPlaying = isPlaying,
                                color = Color.White,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold,
                            color =
                                if (isCurrentTrack) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${track.artist} • ${track.album}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = formatDuration(track.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color =
                            if (isCurrentTrack) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )

                    var showTrackMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { showTrackMenu = true },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.MoreVert,
                                contentDescription = stringResource(Res.string.details),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        DropdownMenu(
                            expanded = showTrackMenu,
                            onDismissRequest = { showTrackMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.play_next)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MetrolistIcons.AutoMirrored.Filled.PlaylistPlay,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    showTrackMenu = false
                                    playerConnection?.addToQueue(track.toSongItem(), playNext = true)
                                    Toast.makeText(context, playNextText, Toast.LENGTH_SHORT).show()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.add_to_queue)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MetrolistIcons.AutoMirrored.Outlined.PlaylistAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    showTrackMenu = false
                                    playerConnection?.addToQueue(track.toSongItem(), playNext = false)
                                    Toast.makeText(context, addToQueueText, Toast.LENGTH_SHORT).show()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.share)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MetrolistIcons.Outlined.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    showTrackMenu = false
                                    try {
                                        val shareIntent =
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "audio/*"
                                                putExtra(Intent.EXTRA_STREAM, track.contentUriString.toUri())
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                        context.startActivity(Intent.createChooser(shareIntent, track.title))
                                    } catch (e: Exception) {
                                        Toast.makeText(context, e.message ?: unknownErrorText, Toast.LENGTH_SHORT).show()
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.details)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MetrolistIcons.Outlined.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    showTrackMenu = false
                                    trackForDetails = track
                                },
                            )
                        }
                    }
                }
            }
        }

        if (onShuffleSongs != null) {
            val scale by animateFloatAsState(
                targetValue = 1f,
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                label = "fab_scale",
            )
            FloatingActionButton(
                onClick = onShuffleSongs,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = bottomFabPadding + 20.dp)
                        .scale(scale),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Shuffle,
                        contentDescription = stringResource(Res.string.local_shuffle),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.local_shuffle),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackDetailsDialog(
    track: LocalAudioTrack,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.ok))
            }
        },
        title = {
            Text(
                text = stringResource(Res.string.details),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailItemRow(label = stringResource(Res.string.local_sort_title_asc), value = track.title)
                DetailItemRow(label = stringResource(Res.string.local_sort_artist), value = track.artist)
                DetailItemRow(label = stringResource(Res.string.local_albums), value = track.album)
                DetailItemRow(label = stringResource(Res.string.local_folders), value = track.folderName)
                DetailItemRow(label = stringResource(Res.string.local_sort_duration), value = formatDuration(track.durationMs))
                DetailItemRow(label = stringResource(Res.string.local_path), value = track.path)
            }
        },
    )
}

@Composable
private fun DetailItemRow(
    label: String,
    value: String,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DetailHeader(
    title: String,
    subtitle: String,
    heroContent: (@Composable () -> Unit)? = null,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
) {
    Column {
        if (heroContent != null) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(200.dp),
            ) {
                heroContent()
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)),
                                    startY = 0f,
                                    endY = Float.POSITIVE_INFINITY,
                                ),
                            ),
                )
                IconButton(
                    onClick = onBack,
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back),
                        tint = Color.White,
                    )
                }
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Button(
                onClick = onPlayAll,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(Res.string.local_play_all))
            }
            OutlinedButton(
                onClick = onShuffle,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(Res.string.local_shuffle))
            }
        }
    }
}

private fun sortTracksByOrder(
    tracks: List<LocalAudioTrack>,
    order: LocalSortOrder,
): List<LocalAudioTrack> =
    when (order) {
        LocalSortOrder.TITLE_ASC -> tracks.sortedBy { it.title.lowercase() }
        LocalSortOrder.TITLE_DESC -> tracks.sortedByDescending { it.title.lowercase() }
        LocalSortOrder.ARTIST_ASC -> tracks.sortedBy { it.artist.lowercase() }
        LocalSortOrder.DURATION_DESC -> tracks.sortedByDescending { it.durationMs }
        LocalSortOrder.DATE_MODIFIED_DESC -> tracks.sortedByDescending { it.dateModified }
    }

@Composable
private fun FolderDetailView(
    folder: LocalFolder,
    searchQuery: String,
    sortOrder: LocalSortOrder,
    nowPlayingId: String?,
    isPlaying: Boolean,
    bottomFabPadding: Dp,
    onBack: () -> Unit,
    onPlaySong: (Int, List<LocalAudioTrack>) -> Unit,
    onShuffle: (List<LocalAudioTrack>) -> Unit,
) {
    val displayedTracks =
        remember(folder.tracks, searchQuery, sortOrder) {
            val base =
                if (searchQuery.isBlank()) {
                    folder.tracks
                } else {
                    folder.tracks.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                            it.artist.contains(searchQuery, ignoreCase = true)
                    }
                }
            sortTracksByOrder(base, sortOrder)
        }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = folder.name,
            subtitle = stringResource(Res.string.local_track_count, displayedTracks.size),
            heroContent = null,
            onBack = onBack,
            onPlayAll = { if (displayedTracks.isNotEmpty()) onPlaySong(0, displayedTracks) },
            onShuffle = { if (displayedTracks.isNotEmpty()) onShuffle(displayedTracks) },
        )
        SongsTabContent(
            tracks = displayedTracks,
            nowPlayingId = nowPlayingId,
            isPlaying = isPlaying,
            bottomFabPadding = bottomFabPadding,
            onPlaySong = onPlaySong,
            onShuffleSongs = null,
        )
    }
}

@Composable
private fun AlbumDetailView(
    album: LocalAlbum,
    searchQuery: String,
    nowPlayingId: String?,
    isPlaying: Boolean,
    bottomFabPadding: Dp,
    onBack: () -> Unit,
    onPlaySong: (Int, List<LocalAudioTrack>) -> Unit,
    onShuffle: (List<LocalAudioTrack>) -> Unit,
) {
    val fallbackColor = remember(album.title) { accentColorFromString(album.title) }
    val displayedTracks =
        remember(album, searchQuery) {
            album.tracksMatching(searchQuery)
        }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = album.title,
            subtitle = stringResource(Res.string.local_album_meta, album.artist, displayedTracks.size),
            heroContent = {
                val coverModel = rememberLocalCover(album.tracks.firstOrNull(), album.albumArtUri)
                if (coverModel != null) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = album.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors =
                                            listOf(
                                                fallbackColor.copy(alpha = 0.5f),
                                                fallbackColor.copy(alpha = 0.1f),
                                            ),
                                    ),
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = album.title.take(1).uppercase(),
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = fallbackColor,
                        )
                    }
                }
            },
            onBack = onBack,
            onPlayAll = { if (displayedTracks.isNotEmpty()) onPlaySong(0, displayedTracks) },
            onShuffle = { if (displayedTracks.isNotEmpty()) onShuffle(displayedTracks) },
        )
        SongsTabContent(
            tracks = displayedTracks,
            nowPlayingId = nowPlayingId,
            isPlaying = isPlaying,
            bottomFabPadding = bottomFabPadding,
            onPlaySong = onPlaySong,
            onShuffleSongs = null,
        )
    }
}

@Composable
private fun ArtistDetailView(
    artist: LocalArtist,
    searchQuery: String,
    nowPlayingId: String?,
    isPlaying: Boolean,
    bottomFabPadding: Dp,
    onBack: () -> Unit,
    onPlaySong: (Int, List<LocalAudioTrack>) -> Unit,
    onShuffle: (List<LocalAudioTrack>) -> Unit,
) {
    val accent = remember(artist.name) { accentColorFromString(artist.name) }
    val displayedTracks =
        remember(artist.tracks, searchQuery) {
            if (searchQuery.isBlank()) {
                artist.tracks
            } else {
                artist.tracks.filter {
                    it.title.contains(searchQuery, ignoreCase = true) ||
                        it.album.contains(searchQuery, ignoreCase = true)
                }
            }
        }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = artist.name,
            subtitle = stringResource(Res.string.local_artist_meta, displayedTracks.size, artist.albums.size),
            heroContent = {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.08f)),
                                ),
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = artist.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                    )
                }
            },
            onBack = onBack,
            onPlayAll = { if (displayedTracks.isNotEmpty()) onPlaySong(0, displayedTracks) },
            onShuffle = { if (displayedTracks.isNotEmpty()) onShuffle(displayedTracks) },
        )
        SongsTabContent(
            tracks = displayedTracks,
            nowPlayingId = nowPlayingId,
            isPlaying = isPlaying,
            bottomFabPadding = bottomFabPadding,
            onPlaySong = onPlaySong,
            onShuffleSongs = null,
        )
    }
}

@Composable
private fun PermissionRequiredCard(onRequest: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp),
    ) {
        ElevatedCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(Res.string.filter_local),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(Res.string.local_permission_required),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onRequest,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(Res.string.local_grant_permission),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalFolderManagerDialog(
    discoveredFolders: Set<String>,
    includedFolders: Set<String>,
    excludedFolders: Set<String>,
    onToggleIncluded: (String) -> Unit,
    onRestoreExcluded: (String) -> Unit,
    onExcludeFolder: (String) -> Unit,
    onAddCustomFolder: (String) -> Unit,
    onRestoreAllExcluded: () -> Unit,
    onClearIncludedFilter: () -> Unit,
    onRescanSelective: () -> Unit,
    onDismiss: () -> Unit,
) {
    var customPath by remember { mutableStateOf("") }
    val allPaths = (discoveredFolders + includedFolders + excludedFolders).toSortedSet()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Carpetas de almacenamiento") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Elige qué carpetas se escanean o excluye las que no quieras ver (no borra archivos).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customPath,
                        onValueChange = { customPath = it },
                        placeholder = { Text("/storage/emulated/0/Music", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (customPath.isNotBlank()) {
                                onAddCustomFolder(customPath)
                                customPath = ""
                            }
                        },
                    ) {
                        Text("Añadir")
                    }
                }

                HorizontalDivider()

                if (allPaths.isEmpty()) {
                    Text(
                        text = "No se han detectado carpetas aún. Ejecuta un escaneo.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    allPaths.forEach { path ->
                        val isExcluded = path in excludedFolders
                        val isActive = !isExcluded && (includedFolders.isEmpty() || path in includedFolders)
                        val folderName = path.substringAfterLast('/').ifBlank { path }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (isExcluded) {
                                        onRestoreExcluded(path)
                                    } else {
                                        onToggleIncluded(path)
                                    }
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isActive,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (isExcluded) onRestoreExcluded(path) else onToggleIncluded(path)
                                    } else {
                                        if (includedFolders.isEmpty()) onExcludeFolder(path) else onToggleIncluded(path)
                                    }
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folderName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isExcluded) "Excluida · $path" else path,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isExcluded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (excludedFolders.isNotEmpty() || includedFolders.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (excludedFolders.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onRestoreAllExcluded,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Restaurar excluidas", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                        if (includedFolders.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearIncludedFilter,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Escanear todas", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onRescanSelective) {
                Text("Re-escanear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        },
    )
}
