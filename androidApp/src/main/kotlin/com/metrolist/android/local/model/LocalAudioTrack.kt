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

package com.metrolist.android.local.model

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import java.io.File
import java.io.Serializable

data class LocalAudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long = -1L,
    val durationMs: Long,
    val path: String,
    val folderName: String,
    val folderPath: String,
    val dateModified: Long = 0L,
    val albumArtUri: String? = null,
    val discNumber: Int? = null,
    val trackNumber: Int? = null,
    val indexedByMediaStore: Boolean = id > 0,
) : Serializable {
    val contentUriString: String
        get() =
            if (indexedByMediaStore) {
                ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString()
            } else {
                Uri.fromFile(File(path)).toString()
            }

    val songId: String
        get() = "local_${id}_${path.hashCode()}"

    fun toSongItem(): SongItem =
        SongItem(
            id = songId,
            title = title,
            thumbnail = albumArtUri,
            artists = listOf(ArtistTiny(id = null, name = artist)),
            album = AlbumTiny(id = null, name = album),
            duration = (durationMs / 1000L).coerceAtLeast(0L),
            endpointParams = contentUriString,
            isLocal = true,
        )
}
