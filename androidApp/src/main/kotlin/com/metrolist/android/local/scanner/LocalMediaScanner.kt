/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

/**
 * Elegant Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.local.scanner

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.SharedPreferences
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.net.toUri
import com.metrolist.android.local.model.LocalAlbum
import com.metrolist.android.local.model.LocalArtist
import com.metrolist.android.local.model.LocalAudioTrack
import com.metrolist.android.local.model.LocalFolder
import com.metrolist.android.local.model.LocalScanResult
import com.metrolist.android.local.model.albumPosition
import com.metrolist.android.local.model.albumTrackOrder
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.local_folders
import com.metrolist.shared.generated.resources.unknown_artist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.json.JSONObject
import java.io.File

object LocalMediaScanner {
    private val _scanState = MutableStateFlow(LocalScanResult())
    val scanState: StateFlow<LocalScanResult> = _scanState.asStateFlow()

    private const val PREFS_NAME = "elegant_local_folders"
    private const val KEY_INCLUDED = "included_folders"
    private const val KEY_EXCLUDED = "excluded_folders"
    private const val KEY_DISCOVERED = "discovered_folders"
    private const val KEY_ALIASES = "folder_aliases"
    private const val KEY_PINNED = "pinned_folders"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getIncludedFolders(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_INCLUDED, emptySet())?.toSet() ?: emptySet()

    fun setIncludedFolders(context: Context, paths: Set<String>) {
        prefs(context).edit().putStringSet(KEY_INCLUDED, paths).apply()
    }

    fun getExcludedFolders(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_EXCLUDED, emptySet())?.toSet() ?: emptySet()

    fun setExcludedFolders(context: Context, paths: Set<String>) {
        prefs(context).edit().putStringSet(KEY_EXCLUDED, paths).apply()
    }

    fun getDiscoveredFolders(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_DISCOVERED, emptySet())?.toSet() ?: emptySet()

    private fun recordDiscoveredFolders(context: Context, paths: Set<String>) {
        if (paths.isEmpty()) return
        val merged = getDiscoveredFolders(context) + paths
        prefs(context).edit().putStringSet(KEY_DISCOVERED, merged).apply()
    }

    fun excludeFolder(context: Context, folderPath: String) {
        val excluded = getExcludedFolders(context).toMutableSet().apply { add(folderPath) }
        setExcludedFolders(context, excluded)
        val included = getIncludedFolders(context)
        if (included.isNotEmpty() && folderPath in included) {
            setIncludedFolders(context, included - folderPath)
        }
        // Immediately drop this folder's tracks from in-memory state without touching disk files
        val remaining = _scanState.value.tracks.filter { it.folderPath != folderPath }
        _scanState.value = buildResultFromTracks(remaining)
    }

    fun restoreFolder(context: Context, folderPath: String) {
        val excluded = getExcludedFolders(context) - folderPath
        setExcludedFolders(context, excluded)
    }

    fun restoreAllExcludedFolders(context: Context) {
        setExcludedFolders(context, emptySet())
    }

    fun getFolderAliases(context: Context): Map<String, String> {
        val raw = prefs(context).getString(KEY_ALIASES, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = json.optString(key).trim()
                    if (value.isNotEmpty()) put(key, value)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun setFolderAlias(context: Context, folderPath: String, alias: String) {
        val current = getFolderAliases(context).toMutableMap()
        val clean = alias.trim()
        if (clean.isEmpty()) {
            current.remove(folderPath)
        } else {
            current[folderPath] = clean
        }
        val json = JSONObject()
        current.forEach { (k, v) -> json.put(k, v) }
        prefs(context).edit().putString(KEY_ALIASES, json.toString()).apply()
    }

    fun getPinnedFolders(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_PINNED, emptySet())?.toSet() ?: emptySet()

    fun togglePinnedFolder(context: Context, folderPath: String): Set<String> {
        val current = getPinnedFolders(context).toMutableSet()
        if (folderPath in current) {
            current.remove(folderPath)
        } else {
            current.add(folderPath)
        }
        prefs(context).edit().putStringSet(KEY_PINNED, current).apply()
        return current
    }

    private fun isFolderAllowed(folderPath: String, included: Set<String>, excluded: Set<String>): Boolean {
        if (folderPath in excluded) return false
        if (included.isNotEmpty() && folderPath !in included) return false
        return true
    }

    private val supportedExtensions =
        setOf(
            "mp3",
            "flac",
            "wav",
            "ogg",
            "m4a",
            "aac",
            "opus",
            "wma",
        )

    suspend fun scanDeviceAudio(context: Context): LocalScanResult =
        withContext(Dispatchers.IO) {
            _scanState.value = _scanState.value.copy(isScanning = true, error = null)

            val unknownArtistLabel = getString(Res.string.unknown_artist)
            val fallbackStorageLabel = getString(Res.string.local_folders)
            val includedFolders = getIncludedFolders(context)
            val excludedFolders = getExcludedFolders(context)
            val discoveredFolderPaths = mutableSetOf<String>()
            val tracks = mutableListOf<LocalAudioTrack>()
            val seenPaths = HashSet<String>()
            val resolver: ContentResolver = context.contentResolver

            // 1. MediaStore query
            try {
                val uri: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                val projection =
                    mutableListOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.TITLE,
                        MediaStore.Audio.Media.ARTIST,
                        MediaStore.Audio.Media.ALBUM,
                        MediaStore.Audio.Media.ALBUM_ID,
                        MediaStore.Audio.Media.DATA,
                        MediaStore.Audio.Media.DURATION,
                        MediaStore.Audio.Media.DATE_MODIFIED,
                        MediaStore.Audio.Media.TRACK,
                    )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    projection.add(MediaStore.MediaColumns.DISC_NUMBER)
                    projection.add(MediaStore.MediaColumns.CD_TRACK_NUMBER)
                }

                val selection = "${MediaStore.Audio.Media.DURATION} > 3000"
                val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

                resolver.query(uri, projection.toTypedArray(), selection, null, sortOrder)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                    val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                    val dateModCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
                    val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                    val (discTagCol, trackTagCol) =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            cursor.getColumnIndex(MediaStore.MediaColumns.DISC_NUMBER) to
                                cursor.getColumnIndex(MediaStore.MediaColumns.CD_TRACK_NUMBER)
                        } else {
                            -1 to -1
                        }

                    while (cursor.moveToNext()) {
                        val id = if (idCol >= 0) cursor.getLong(idCol) else -1L
                        val path = if (dataCol >= 0) cursor.getString(dataCol) else null
                        if (path.isNullOrBlank()) continue

                        val file = File(path)
                        val parentFolder = file.parentFile
                        val folderName = parentFolder?.name ?: fallbackStorageLabel
                        val folderPath = parentFolder?.absolutePath ?: "/storage/emulated/0"
                        discoveredFolderPaths.add(folderPath)
                        if (!isFolderAllowed(folderPath, includedFolders, excludedFolders)) continue

                        val titleRaw = if (titleCol >= 0) cursor.getString(titleCol) else null
                        val artistRaw = if (artistCol >= 0) cursor.getString(artistCol) else null
                        val albumRaw = if (albumCol >= 0) cursor.getString(albumCol) else null
                        val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else -1L
                        val duration = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                        val dateModified = if (dateModCol >= 0) cursor.getLong(dateModCol) else 0L

                        val cleanTitle =
                            if (!titleRaw.isNullOrBlank() && titleRaw != "<unknown>") {
                                titleRaw.trim()
                            } else {
                                file.nameWithoutExtension
                            }

                        val cleanArtist =
                            if (!artistRaw.isNullOrBlank() && artistRaw != "<unknown>") {
                                artistRaw.trim()
                            } else {
                                unknownArtistLabel
                            }

                        val cleanAlbum =
                            if (!albumRaw.isNullOrBlank() && albumRaw != "<unknown>") {
                                albumRaw.trim()
                            } else {
                                folderName
                            }

                        val albumArtUri =
                            if (albumId > 0) {
                                ContentUris
                                    .withAppendedId(
                                        "content://media/external/audio/albumart".toUri(),
                                        albumId,
                                    ).toString()
                            } else {
                                null
                            }

                        val position =
                            albumPosition(
                                discTag = if (discTagCol >= 0) cursor.getString(discTagCol) else null,
                                trackTag = if (trackTagCol >= 0) cursor.getString(trackTagCol) else null,
                                fileName = file.nameWithoutExtension,
                                title = cleanTitle,
                                mediaStoreTrack = if (trackCol >= 0) cursor.getString(trackCol)?.toIntOrNull() ?: 0 else 0,
                            )
                        seenPaths.add(path)
                        tracks.add(
                            LocalAudioTrack(
                                id = id,
                                title = cleanTitle,
                                artist = cleanArtist,
                                album = cleanAlbum,
                                albumId = albumId,
                                durationMs = duration,
                                path = path,
                                folderName = folderName,
                                folderPath = folderPath,
                                dateModified = dateModified,
                                albumArtUri = albumArtUri,
                                discNumber = position.disc,
                                trackNumber = position.track,
                            ),
                        )
                    }
                }
            } catch (_: Exception) {
                // Fallback to directory scan below
            }

            // 2. Selective complementary directory scan
            val candidateDirs =
                if (includedFolders.isNotEmpty()) {
                    includedFolders.map { File(it) }
                } else {
                    listOfNotNull(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PODCASTS),
                        File("/storage/emulated/0/Music"),
                        File("/storage/emulated/0/Download"),
                        File("/storage/emulated/0/Audio"),
                        File("/storage/emulated/0/Recordings"),
                        File("/storage/emulated/0/Documents/Elegant"),
                    )
                }

            for (dir in candidateDirs) {
                if (dir.exists() && dir.isDirectory && dir.absolutePath !in excludedFolders) {
                    scanDirectoryRecursively(
                        dir = dir,
                        tracks = tracks,
                        seenPaths = seenPaths,
                        unknownArtistLabel = unknownArtistLabel,
                        includedFolders = includedFolders,
                        excludedFolders = excludedFolders,
                        discoveredFolders = discoveredFolderPaths,
                        depth = 0,
                    )
                }
            }

            recordDiscoveredFolders(context, discoveredFolderPaths)

            val result = buildResultFromTracks(tracks)
            _scanState.value = result
            result
        }

    private fun buildResultFromTracks(tracks: List<LocalAudioTrack>): LocalScanResult {
        val sortedTracks = tracks.sortedBy { it.title.lowercase() }

        val folderMap = mutableMapOf<String, MutableList<LocalAudioTrack>>()
        for (track in sortedTracks) {
            folderMap.getOrPut(track.folderPath) { mutableListOf() }.add(track)
        }
        val folders =
            folderMap
                .map { (path, folderTracks) ->
                    LocalFolder(
                        name = folderTracks.firstOrNull()?.folderName ?: File(path).name,
                        path = path,
                        tracks = folderTracks,
                    )
                }.sortedBy { it.name.lowercase() }

        val albumMap = mutableMapOf<String, MutableList<LocalAudioTrack>>()
        for (track in sortedTracks) {
            val key = "${track.album}_${track.artist}"
            albumMap.getOrPut(key) { mutableListOf() }.add(track)
        }
        val albums =
            albumMap
                .map { (_, albumTracks) ->
                    val first = albumTracks.first()
                    LocalAlbum(
                        id = first.albumId,
                        title = first.album,
                        artist = first.artist,
                        albumArtUri = first.albumArtUri,
                        tracks = albumTracks.sortedWith(albumTrackOrder),
                    )
                }.sortedBy { it.title.lowercase() }

        val artistMap = mutableMapOf<String, MutableList<LocalAudioTrack>>()
        for (track in sortedTracks) {
            artistMap.getOrPut(track.artist) { mutableListOf() }.add(track)
        }
        val artists =
            artistMap
                .map { (artistName, artistTracks) ->
                    val artistAlbumList = albums.filter { it.artist.equals(artistName, ignoreCase = true) }
                    LocalArtist(
                        name = artistName,
                        tracks = artistTracks,
                        albums = artistAlbumList,
                    )
                }.sortedBy { it.name.lowercase() }

        return LocalScanResult(
            tracks = sortedTracks,
            folders = folders,
            artists = artists,
            albums = albums,
            isScanning = false,
            error = null,
        )
    }

    fun findTrackBySongId(songId: String): LocalAudioTrack? =
        _scanState.value.tracks.firstOrNull { it.songId == songId }

    private fun scanDirectoryRecursively(
        dir: File,
        tracks: MutableList<LocalAudioTrack>,
        seenPaths: MutableSet<String>,
        unknownArtistLabel: String,
        includedFolders: Set<String>,
        excludedFolders: Set<String>,
        discoveredFolders: MutableSet<String>,
        depth: Int,
    ) {
        if (depth > 4) return
        if (dir.absolutePath in excludedFolders) return
        val files = dir.listFiles() ?: return

        for (file in files) {
            if (file.isDirectory && !file.name.startsWith(".")) {
                if (file.absolutePath !in excludedFolders) {
                    scanDirectoryRecursively(
                        dir = file,
                        tracks = tracks,
                        seenPaths = seenPaths,
                        unknownArtistLabel = unknownArtistLabel,
                        includedFolders = includedFolders,
                        excludedFolders = excludedFolders,
                        discoveredFolders = discoveredFolders,
                        depth = depth + 1,
                    )
                }
            } else if (file.isFile) {
                val path = file.absolutePath
                if (seenPaths.contains(path)) continue

                val ext = file.extension.lowercase()
                if (ext in supportedExtensions) {
                    discoveredFolders.add(dir.absolutePath)
                    if (!isFolderAllowed(dir.absolutePath, includedFolders, excludedFolders)) continue
                    seenPaths.add(path)
                    var title = file.nameWithoutExtension
                    var artist = unknownArtistLabel
                    var album = dir.name
                    var durationMs = 0L
                    var discTag: String? = null
                    var trackTag: String? = null

                    try {
                        MediaMetadataRetriever().use { mmr ->
                            mmr.setDataSource(path)
                            val metaTitle = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                            val metaArtist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                            val metaAlbum = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                            val metaDur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)

                            if (!metaTitle.isNullOrBlank()) title = metaTitle.trim()
                            if (!metaArtist.isNullOrBlank()) artist = metaArtist.trim()
                            if (!metaAlbum.isNullOrBlank()) album = metaAlbum.trim()
                            if (!metaDur.isNullOrBlank()) durationMs = metaDur.toLongOrNull() ?: 0L
                            discTag = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
                            trackTag = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                        }
                    } catch (_: Exception) {
                    }

                    val position = albumPosition(discTag, trackTag, file.nameWithoutExtension, title)
                    tracks.add(
                        LocalAudioTrack(
                            id = file.hashCode().toLong(),
                            indexedByMediaStore = false,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = -1L,
                            durationMs = durationMs,
                            path = path,
                            folderName = dir.name,
                            folderPath = dir.absolutePath,
                            dateModified = file.lastModified() / 1000L,
                            albumArtUri = null,
                            discNumber = position.disc,
                            trackNumber = position.track,
                        ),
                    )
                }
            }
        }
    }
}
