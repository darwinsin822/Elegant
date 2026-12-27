package com.metrolist.android.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.metrolist.android.local.model.LocalAudioTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

private val artworkDispatcher = Dispatchers.IO.limitedParallelism(2)

internal suspend fun localArtwork(
    context: Context,
    track: LocalAudioTrack,
): String? =
    withContext(artworkDispatcher) {
        val directory = File(context.cacheDir, "local-player-art")
        val target = File(directory, "${track.songId}-${track.dateModified}-${File(track.path).length()}")
        val uri = Uri.parse(track.contentUriString)
        if (target.isFile) return@withContext Uri.fromFile(target).toString()
        try {
            val retriever = MediaMetadataRetriever()
            val picture =
                try {
                    try {
                        retriever.setDataSource(track.path)
                    } catch (_: RuntimeException) {
                        retriever.setDataSource(context, uri)
                    }
                    retriever.embeddedPicture
                } finally {
                    retriever.release()
                }
            currentCoroutineContext().ensureActive()
            if (picture == null || picture.isEmpty() || picture.size > 12 * 1024 * 1024) {
                val parent = File(track.path).parentFile
                val sidecar = listOf("cover.jpg", "folder.jpg", "cover.png").map { File(parent, it) }.firstOrNull { it.isFile }
                return@withContext sidecar?.let { Uri.fromFile(it).toString() }
            }
            directory.mkdirs()
            val temp = File.createTempFile("cover", ".tmp", directory)
            try {
                temp.writeBytes(picture)
                if (!temp.renameTo(target)) return@withContext null
            } finally {
                temp.delete()
            }
            val files = directory.listFiles()?.filterNot { it.name.endsWith(".tmp") || it == target }.orEmpty()
            if (files.size >= 64 || files.sumOf { it.length() } + target.length() > 32L * 1024 * 1024) {
                var used = target.length()
                files.sortedByDescending { it.lastModified() }.forEachIndexed { index, file ->
                    used += file.length()
                    if (index >= 47 || used > 32L * 1024 * 1024) file.delete()
                }
            }
            Uri.fromFile(target).toString()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

@Composable
internal fun rememberLocalCover(
    track: LocalAudioTrack?,
    fallback: String?,
): Any? {
    if (track == null) return fallback
    val context = LocalContext.current
    return key(track.songId, track.dateModified) {
        val model by produceState<Any?>(fallback) {
            val embedded = localArtwork(context, track)
            if (embedded != null) {
                value = embedded
            } else if (Build.VERSION.SDK_INT >= 29 && track.indexedByMediaStore) {
                value =
                    withContext(artworkDispatcher) {
                        try {
                            context.contentResolver.loadThumbnail(Uri.parse(track.contentUriString), Size(320, 320), null)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                    } ?: fallback
            }
        }
        model
    }
}
