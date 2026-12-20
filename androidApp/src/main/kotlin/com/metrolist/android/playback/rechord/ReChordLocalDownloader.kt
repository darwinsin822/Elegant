/*
 * Copyright (C) 2026 ReChord / BitChord Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.android.playback.rechord

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.youtube.extraction.models.forAudioDownload
import com.metrolist.shared.youtube.extraction.models.toContentHints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.OutputStream
import java.util.concurrent.TimeUnit

data class ReChordDownloadProgress(
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val failedCount: Int = 0,
    val currentTitle: String? = null,
    val lastError: String? = null,
)

/**
 * ReChord-ported local audio file downloader for Elegant.
 *
 * Writes real playable audio files into `Music/Elegant`, a user-selected SAF folder,
 * or private app storage using ReChord path templates and quality tiers.
 */
object ReChordLocalDownloader {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _progress = MutableStateFlow(ReChordDownloadProgress())
    val progress: StateFlow<ReChordDownloadProgress> = _progress.asStateFlow()

    fun isWifiConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun enqueue(
        context: Context,
        songs: List<SongItem>,
        playlistTitle: String? = null,
        playlistId: String? = null,
    ): EnqueueResult {
        val appContext = context.applicationContext
        ReChordDownloadSettings.ensureInitialized(appContext)
        if (songs.isEmpty()) return EnqueueResult.Empty

        if (ReChordDownloadSettings.wifiOnly.value && !isWifiConnected(appContext)) {
            return EnqueueResult.WifiRequired
        }

        if (!playlistId.isNullOrBlank()) {
            ReChordDownloadSettings.trackPlaylist(appContext, playlistId)
        }

        val total = songs.size
        _progress.value = _progress.value.copy(
            activeCount = _progress.value.activeCount + total,
            lastError = null,
        )

        scope.launch {
            val quality = ReChordDownloadSettings.quality.value
            val template =
                if (!playlistTitle.isNullOrBlank()) {
                    ReChordDownloadSettings.playlistTemplate.value
                } else {
                    ReChordDownloadSettings.songTemplate.value
                }

            songs.forEachIndexed { idx, song ->
                _progress.value = _progress.value.copy(currentTitle = song.title)
                val ok = runCatching {
                    downloadOne(
                        context = appContext,
                        song = song,
                        quality = quality,
                        template = template,
                        playlistTitle = playlistTitle,
                        trackNumber = if (playlistTitle != null) idx + 1 else null,
                    )
                }.getOrElse { err ->
                    _progress.value = _progress.value.copy(lastError = err.message)
                    false
                }
                _progress.value = _progress.value.copy(
                    activeCount = (_progress.value.activeCount - 1).coerceAtLeast(0),
                    completedCount = _progress.value.completedCount + if (ok) 1 else 0,
                    failedCount = _progress.value.failedCount + if (ok) 0 else 1,
                )
            }
            _progress.value = _progress.value.copy(currentTitle = null)
        }

        return EnqueueResult.Queued(total)
    }

    private suspend fun downloadOne(
        context: Context,
        song: SongItem,
        quality: ReChordDownloadQuality,
        template: String,
        playlistTitle: String?,
        trackNumber: Int?,
    ): Boolean {
        val resolver = GlobalYouTubeRepository.streamResolver ?: return false
        val hints = song.toContentHints().forAudioDownload(preferSabr = false)
        val resource = resolver.resolveRemote(
            song.id,
            hints,
            quality.targetAudioQuality,
            sourceSong = song,
            refresh = false,
        ) ?: return false

        val (ext, mime) = resolveExtensionAndMime(resource.mimeType, resource.codecs)
        val rendered = ReChordDownloadPathTemplate.render(
            template = template,
            song = song,
            playlistTitle = playlistTitle,
            trackNumber = trackNumber,
        )
        val fileNameWithExt = "${rendered.fileName}.$ext"

        val reqBuilder = Request.Builder().url(resource.url)
        resource.headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return false
            val body = resp.body ?: return false

            return when (ReChordDownloadSettings.saveMode.value) {
                ReChordSaveMode.MUSIC -> writeToPublicMusic(
                    context = context,
                    folders = rendered.folders,
                    fileNameWithExt = fileNameWithExt,
                    mimeType = mime,
                    artist = song.artists.joinToString(", ") { it.name },
                    title = song.title,
                    album = song.album?.name,
                ) { out -> body.byteStream().use { it.copyTo(out) } }

                ReChordSaveMode.CUSTOM -> {
                    val treeUri = ReChordDownloadSettings.folderUri.value?.let(Uri::parse)
                    if (treeUri != null) {
                        writeToSafTree(
                            context = context,
                            treeUri = treeUri,
                            folders = rendered.folders,
                            fileNameWithExt = fileNameWithExt,
                            mimeType = mime,
                        ) { out -> body.byteStream().use { it.copyTo(out) } }
                    } else {
                        writeToPrivateMusic(context, rendered.folders, fileNameWithExt) { out ->
                            body.byteStream().use { it.copyTo(out) }
                        }
                    }
                }

                ReChordSaveMode.PRIVATE -> writeToPrivateMusic(
                    context = context,
                    folders = rendered.folders,
                    fileNameWithExt = fileNameWithExt,
                ) { out -> body.byteStream().use { it.copyTo(out) } }
            }
        }
    }

    private fun resolveExtensionAndMime(mimeType: String?, codecs: String?): Pair<String, String> {
        val m = mimeType?.lowercase().orEmpty()
        val c = codecs?.lowercase().orEmpty()
        return when {
            "flac" in m || "flac" in c -> "flac" to "audio/flac"
            "webm" in m || "opus" in c -> "opus" to "audio/ogg"
            "mp4" in m || "mp4a" in c -> "m4a" to "audio/mp4"
            "mpeg" in m || "mp3" in m -> "mp3" to "audio/mpeg"
            else -> "m4a" to "audio/mp4"
        }
    }

    private inline fun writeToPublicMusic(
        context: Context,
        folders: List<String>,
        fileNameWithExt: String,
        mimeType: String,
        artist: String,
        title: String,
        album: String?,
        writer: (OutputStream) -> Unit,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val subPath = buildString {
                append(Environment.DIRECTORY_MUSIC)
                append("/Elegant")
                if (folders.isNotEmpty()) {
                    append('/')
                    append(folders.joinToString("/"))
                }
            }
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileNameWithExt)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, subPath)
                put(MediaStore.Audio.Media.TITLE, title)
                if (artist.isNotBlank()) put(MediaStore.Audio.Media.ARTIST, artist)
                if (!album.isNullOrBlank()) put(MediaStore.Audio.Media.ALBUM, album)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            return try {
                resolver.openOutputStream(uri)?.use(writer) ?: return false
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                false
            }
        } else {
            @Suppress("DEPRECATION")
            val base = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Elegant")
            val dir = folders.fold(base) { acc, seg -> File(acc, seg) }
            if (!dir.exists() && !dir.mkdirs()) return false
            val target = File(dir, fileNameWithExt)
            target.outputStream().use(writer)
            MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(mimeType), null)
            return true
        }
    }

    private inline fun writeToPrivateMusic(
        context: Context,
        folders: List<String>,
        fileNameWithExt: String,
        writer: (OutputStream) -> Unit,
    ): Boolean {
        val root = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        val base = File(root, "Elegant")
        val dir = folders.fold(base) { acc, seg -> File(acc, seg) }
        if (!dir.exists() && !dir.mkdirs()) return false
        val target = File(dir, fileNameWithExt)
        target.outputStream().use(writer)
        return true
    }

    private inline fun writeToSafTree(
        context: Context,
        treeUri: Uri,
        folders: List<String>,
        fileNameWithExt: String,
        mimeType: String,
        writer: (OutputStream) -> Unit,
    ): Boolean {
        val resolver = context.contentResolver
        var currentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        for (segment in folders) {
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, currentDocId)
            val created = DocumentsContract.createDocument(
                resolver,
                parentUri,
                DocumentsContract.Document.MIME_TYPE_DIR,
                segment,
            ) ?: return false
            currentDocId = DocumentsContract.getDocumentId(created)
        }
        val finalParentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, currentDocId)
        val fileUri = DocumentsContract.createDocument(resolver, finalParentUri, mimeType, fileNameWithExt)
            ?: return false
        resolver.openOutputStream(fileUri)?.use(writer) ?: return false
        return true
    }

    sealed interface EnqueueResult {
        data class Queued(val count: Int) : EnqueueResult
        data object WifiRequired : EnqueueResult
        data object Empty : EnqueueResult
    }
}
