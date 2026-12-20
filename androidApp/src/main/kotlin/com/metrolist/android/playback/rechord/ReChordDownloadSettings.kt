/*
 * Copyright (C) 2026 ReChord / BitChord Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.android.playback.rechord

import android.content.Context
import android.content.SharedPreferences
import com.metrolist.innertubex.extraction.AudioQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ReChordDownloadQuality(
    val title: String,
    val description: String,
    val shortSummary: String,
    val targetAudioQuality: AudioQuality,
) {
    LOSSLESS(
        title = "Sin pérdida",
        description = "Bit-exact if a source has it, best Opus if not · ~35 MB por canción",
        shortSummary = "~35 MB por pista, sin importar la conexión",
        targetAudioQuality = AudioQuality.AUTO,
    ),
    HIGH(
        title = "Alta",
        description = "Best audio on offer; source quality first · ~8 MB por canción",
        shortSummary = "~8 MB por pista, sin importar la conexión",
        targetAudioQuality = AudioQuality.AUTO,
    ),
    STANDARD(
        title = "Estándar",
        description = "~128 kbps Opus · fits more on the device · ~4 MB por canción",
        shortSummary = "~4 MB por pista, sin importar la conexión",
        targetAudioQuality = AudioQuality.LOW,
    ),
}

enum class ReChordSaveMode(
    val label: String,
) {
    MUSIC("Music/Elegant"),
    CUSTOM("Carpeta personalizada"),
    PRIVATE("Almacenamiento privado"),
}

/**
 * Persistent settings store for the ReChord-ported local download engine in Elegant.
 */
object ReChordDownloadSettings {
    private const val PREFS_NAME = "rechord_downloads_prefs"
    private const val KEY_QUALITY = "download_quality"
    private const val KEY_WIFI_ONLY = "wifi_only"
    private const val KEY_SAVE_MODE = "save_mode"
    private const val KEY_FOLDER_URI = "folder_uri"
    private const val KEY_SONG_TEMPLATE = "song_template"
    private const val KEY_PLAYLIST_TEMPLATE = "playlist_template"
    private const val KEY_KEEP_PLAYLISTS_UPDATED = "keep_playlists_updated"
    private const val KEY_TRACKED_PLAYLISTS = "tracked_playlists"

    @Volatile
    private var initialized = false

    private val _quality = MutableStateFlow(ReChordDownloadQuality.HIGH)
    val quality: StateFlow<ReChordDownloadQuality> = _quality.asStateFlow()

    private val _wifiOnly = MutableStateFlow(true)
    val wifiOnly: StateFlow<Boolean> = _wifiOnly.asStateFlow()

    private val _saveMode = MutableStateFlow(ReChordSaveMode.MUSIC)
    val saveMode: StateFlow<ReChordSaveMode> = _saveMode.asStateFlow()

    private val _folderUri = MutableStateFlow<String?>(null)
    val folderUri: StateFlow<String?> = _folderUri.asStateFlow()

    private val _songTemplate = MutableStateFlow(ReChordDownloadPathTemplate.DEFAULT_TEMPLATE)
    val songTemplate: StateFlow<String> = _songTemplate.asStateFlow()

    private val _playlistTemplate = MutableStateFlow(ReChordDownloadPathTemplate.DEFAULT_PLAYLIST_TEMPLATE)
    val playlistTemplate: StateFlow<String> = _playlistTemplate.asStateFlow()

    private val _keepPlaylistsUpdated = MutableStateFlow(false)
    val keepPlaylistsUpdated: StateFlow<Boolean> = _keepPlaylistsUpdated.asStateFlow()

    private val _trackedPlaylistIds = MutableStateFlow<Set<String>>(emptySet())
    val trackedPlaylistIds: StateFlow<Set<String>> = _trackedPlaylistIds.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val p = prefs(context)
            _quality.value =
                p.getString(KEY_QUALITY, null)
                    ?.let { name -> ReChordDownloadQuality.entries.firstOrNull { it.name == name } }
                    ?: ReChordDownloadQuality.HIGH
            _wifiOnly.value = p.getBoolean(KEY_WIFI_ONLY, true)
            _saveMode.value =
                p.getString(KEY_SAVE_MODE, null)
                    ?.let { name -> ReChordSaveMode.entries.firstOrNull { it.name == name } }
                    ?: ReChordSaveMode.MUSIC
            _folderUri.value = p.getString(KEY_FOLDER_URI, null)
            _songTemplate.value =
                p.getString(KEY_SONG_TEMPLATE, null)?.takeIf { it.isNotBlank() }
                    ?: ReChordDownloadPathTemplate.DEFAULT_TEMPLATE
            _playlistTemplate.value =
                p.getString(KEY_PLAYLIST_TEMPLATE, null)?.takeIf { it.isNotBlank() }
                    ?: ReChordDownloadPathTemplate.DEFAULT_PLAYLIST_TEMPLATE
            _keepPlaylistsUpdated.value = p.getBoolean(KEY_KEEP_PLAYLISTS_UPDATED, false)
            _trackedPlaylistIds.value = p.getStringSet(KEY_TRACKED_PLAYLISTS, emptySet())?.toSet() ?: emptySet()
            initialized = true
        }
    }

    fun setQuality(context: Context, value: ReChordDownloadQuality) {
        ensureInitialized(context)
        _quality.value = value
        prefs(context).edit().putString(KEY_QUALITY, value.name).apply()
    }

    fun setWifiOnly(context: Context, enabled: Boolean) {
        ensureInitialized(context)
        _wifiOnly.value = enabled
        prefs(context).edit().putBoolean(KEY_WIFI_ONLY, enabled).apply()
    }

    fun setSaveMode(context: Context, mode: ReChordSaveMode) {
        ensureInitialized(context)
        _saveMode.value = mode
        prefs(context).edit().putString(KEY_SAVE_MODE, mode.name).apply()
    }

    fun setFolderUri(context: Context, uri: String?) {
        ensureInitialized(context)
        _folderUri.value = uri
        prefs(context).edit().putString(KEY_FOLDER_URI, uri).apply()
    }

    fun setSongTemplate(context: Context, template: String) {
        ensureInitialized(context)
        _songTemplate.value = template
        prefs(context).edit().putString(KEY_SONG_TEMPLATE, template).apply()
    }

    fun setPlaylistTemplate(context: Context, template: String) {
        ensureInitialized(context)
        _playlistTemplate.value = template
        prefs(context).edit().putString(KEY_PLAYLIST_TEMPLATE, template).apply()
    }

    fun setKeepPlaylistsUpdated(context: Context, enabled: Boolean) {
        ensureInitialized(context)
        _keepPlaylistsUpdated.value = enabled
        prefs(context).edit().putBoolean(KEY_KEEP_PLAYLISTS_UPDATED, enabled).apply()
    }

    fun trackPlaylist(context: Context, playlistId: String) {
        ensureInitialized(context)
        val updated = _trackedPlaylistIds.value + playlistId
        _trackedPlaylistIds.value = updated
        prefs(context).edit().putStringSet(KEY_TRACKED_PLAYLISTS, updated).apply()
    }
}
