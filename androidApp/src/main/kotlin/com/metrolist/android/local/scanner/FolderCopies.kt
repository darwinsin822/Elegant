package com.metrolist.android.local.scanner

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.metrolist.android.local.model.LocalFolder
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

internal data class AudioFile(
    val path: String,
    val songId: String,
    val uri: String,
    val size: Long,
)

internal data class AudioCopy(
    val keep: AudioFile,
    val remove: AudioFile,
)

internal suspend fun identifyCopies(
    folder: String,
    files: List<AudioFile>,
    playing: String?,
    open: (AudioFile) -> InputStream,
): List<AudioCopy> {
    val candidates =
        files
            .filter { it.size > 0 && File(it.path).parent == folder }
            .distinctBy { it.path }
            .distinctBy { it.uri }
    val buffer = ByteArray(64 * 1024)
    val result = mutableListOf<AudioCopy>()
    for (group in candidates.groupBy { it.size }.values) {
        if (group.size < 2) continue
        val originals = mutableMapOf<List<Byte>, AudioFile>()
        for (file in group.sortedWith(compareBy<AudioFile> { it.songId != playing }.thenBy { it.path.length }.thenBy { it.path })) {
            val digest = MessageDigest.getInstance("SHA-256")
            var bytes = 0L
            open(file).use { stream ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = stream.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                    bytes += count
                }
            }
            check(bytes == file.size)
            val keep = originals.getOrPut(digest.digest().toList()) { file }
            if (keep != file) result += AudioCopy(keep, file)
        }
    }
    return result
}

internal suspend fun ContentResolver.findFolderCopies(
    folder: LocalFolder,
    playing: String?,
): List<AudioCopy> {
    val audio = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val fields =
        buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= 29) add(MediaStore.Audio.Media.VOLUME_NAME)
        }.toTypedArray()
    // Resolve by path, not the scanner's synthetic IDs for files found outside MediaStore.
    val tracks = folder.tracks.filter { File(it.path).parent == folder.path }.associateBy { it.path }
    val files = mutableListOf<AudioFile>()
    for (paths in tracks.keys.chunked(500)) {
        currentCoroutineContext().ensureActive()
        val selection = "${MediaStore.Audio.Media.DATA} IN (${paths.joinToString { "?" }})"
        checkNotNull(query(audio, fields, selection, paths.toTypedArray(), null)).use { rows ->
            while (rows.moveToNext()) {
                val track = tracks[rows.getString(2)] ?: continue
                val collection = if (Build.VERSION.SDK_INT >= 29) MediaStore.Audio.Media.getContentUri(rows.getString(3)) else audio
                val uri = ContentUris.withAppendedId(collection, rows.getLong(0))
                files += AudioFile(track.path, track.songId, uri.toString(), rows.getLong(1))
            }
        }
    }
    return identifyCopies(folder.path, files, playing) { checkNotNull(openInputStream(Uri.parse(it.uri))) }
}
