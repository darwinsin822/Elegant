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

package com.metrolist.android.local.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.android.local.model.LocalAlbum
import com.metrolist.android.local.model.LocalArtist
import com.metrolist.android.local.model.LocalAudioTrack
import com.metrolist.android.local.model.LocalFolder
import com.metrolist.android.local.model.LocalScanResult
import com.metrolist.android.local.model.LocalSortOrder
import com.metrolist.android.local.scanner.LocalMediaScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LocalMusicTab {
    FOLDERS,
    ARTISTS,
    ALBUMS,
    SONGS,
}

internal fun List<LocalAudioTrack>.sortedForPlayback(order: LocalSortOrder): List<LocalAudioTrack> {
    if (size < 2) return this
    when (order) {
        LocalSortOrder.DURATION_DESC -> return sortedByDescending { it.durationMs }
        LocalSortOrder.DATE_MODIFIED_DESC -> return sortedByDescending { it.dateModified }
        else -> Unit
    }
    // Normalize once per track rather than twice per comparator invocation.
    val keyed =
        map { track ->
            val text = if (order == LocalSortOrder.ARTIST_ASC) track.artist else track.title
            text.lowercase() to track
        }
    val sorted = if (order == LocalSortOrder.TITLE_DESC) keyed.sortedByDescending { it.first } else keyed.sortedBy { it.first }
    return sorted.map { it.second }
}

class LocalMusicViewModel(
    private val application: Application,
) : ViewModel() {
    val scanResult: StateFlow<LocalScanResult> = LocalMediaScanner.scanState

    private val _activeTab = MutableStateFlow(LocalMusicTab.FOLDERS)
    val activeTab: StateFlow<LocalMusicTab> = _activeTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(LocalSortOrder.TITLE_ASC)
    val sortOrder: StateFlow<LocalSortOrder> = _sortOrder.asStateFlow()

    private val _selectedFolder = MutableStateFlow<LocalFolder?>(null)
    val selectedFolder: StateFlow<LocalFolder?> = _selectedFolder.asStateFlow()

    private val _selectedAlbum = MutableStateFlow<LocalAlbum?>(null)
    val selectedAlbum: StateFlow<LocalAlbum?> = _selectedAlbum.asStateFlow()

    private val _selectedArtist = MutableStateFlow<LocalArtist?>(null)
    val selectedArtist: StateFlow<LocalArtist?> = _selectedArtist.asStateFlow()

    private val _includedFolders = MutableStateFlow(LocalMediaScanner.getIncludedFolders(application))
    val includedFolders: StateFlow<Set<String>> = _includedFolders.asStateFlow()

    private val _excludedFolders = MutableStateFlow(LocalMediaScanner.getExcludedFolders(application))
    val excludedFolders: StateFlow<Set<String>> = _excludedFolders.asStateFlow()

    private val _discoveredFolders = MutableStateFlow(LocalMediaScanner.getDiscoveredFolders(application))
    val discoveredFolders: StateFlow<Set<String>> = _discoveredFolders.asStateFlow()

    private val _folderAliases = MutableStateFlow(LocalMediaScanner.getFolderAliases(application))
    val folderAliases: StateFlow<Map<String, String>> = _folderAliases.asStateFlow()

    private val _pinnedFolders = MutableStateFlow(LocalMediaScanner.getPinnedFolders(application))
    val pinnedFolders: StateFlow<Set<String>> = _pinnedFolders.asStateFlow()

    val filteredTracks: StateFlow<List<LocalAudioTrack>> =
        combine(scanResult, searchQuery, sortOrder) { res, query, sort ->
            val list =
                if (query.isBlank()) {
                    res.tracks
                } else {
                    res.tracks.filter {
                        it.title.contains(query, ignoreCase = true) ||
                            it.artist.contains(query, ignoreCase = true) ||
                            it.album.contains(query, ignoreCase = true)
                    }
                }
            list.sortedForPlayback(sort)
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val filteredFolders: StateFlow<List<LocalFolder>> =
        combine(scanResult, searchQuery, folderAliases, pinnedFolders) { res, query, aliases, pinned ->
            val matching = if (query.isBlank()) {
                res.folders
            } else {
                res.folders.filter { folder ->
                    val alias = aliases[folder.path].orEmpty()
                    folder.name.contains(query, ignoreCase = true) ||
                        alias.contains(query, ignoreCase = true) ||
                        folder.tracks.any { t -> t.title.contains(query, ignoreCase = true) }
                }
            }
            matching.sortedWith(
                compareByDescending<LocalFolder> { it.path in pinned }
                    .thenBy { (aliases[it.path] ?: it.name).lowercase() }
            )
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val filteredArtists: StateFlow<List<LocalArtist>> =
        combine(scanResult, searchQuery) { res, query ->
            if (query.isBlank()) {
                res.artists
            } else {
                res.artists.filter { it.name.contains(query, ignoreCase = true) }
            }
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val filteredAlbums: StateFlow<List<LocalAlbum>> =
        combine(scanResult, searchQuery) { res, query ->
            if (query.isBlank()) {
                res.albums
            } else {
                res.albums.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.artist.contains(query, ignoreCase = true)
                }
            }
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    init {
        if (hasStoragePermission(application)) {
            rescan()
        }
    }

    fun rescan() {
        viewModelScope.launch {
            LocalMediaScanner.scanDeviceAudio(application)
            refreshFolderPrefs()
        }
    }

    private fun refreshFolderPrefs() {
        _includedFolders.value = LocalMediaScanner.getIncludedFolders(application)
        _excludedFolders.value = LocalMediaScanner.getExcludedFolders(application)
        _discoveredFolders.value = LocalMediaScanner.getDiscoveredFolders(application)
        _folderAliases.value = LocalMediaScanner.getFolderAliases(application)
        _pinnedFolders.value = LocalMediaScanner.getPinnedFolders(application)
    }

    fun renameFolderAlias(folderPath: String, alias: String) {
        LocalMediaScanner.setFolderAlias(application, folderPath, alias)
        _folderAliases.value = LocalMediaScanner.getFolderAliases(application)
    }

    fun togglePinFolder(folderPath: String) {
        _pinnedFolders.value = LocalMediaScanner.togglePinnedFolder(application, folderPath)
    }

    fun excludeFolder(folderPath: String) {
        LocalMediaScanner.excludeFolder(application, folderPath)
        if (_selectedFolder.value?.path == folderPath) {
            _selectedFolder.value = null
        }
        refreshFolderPrefs()
    }

    fun restoreFolder(folderPath: String) {
        LocalMediaScanner.restoreFolder(application, folderPath)
        refreshFolderPrefs()
        rescan()
    }

    fun restoreAllExcludedFolders() {
        LocalMediaScanner.restoreAllExcludedFolders(application)
        refreshFolderPrefs()
        rescan()
    }

    fun toggleFolderIncluded(folderPath: String) {
        val current = _includedFolders.value
        val next =
            if (current.isEmpty()) {
                // Switching from "All discovered" to explicit selection: include all discovered except toggled if active, or add toggled
                val all = _discoveredFolders.value - _excludedFolders.value
                if (folderPath in all) all - folderPath else all + folderPath
            } else if (folderPath in current) {
                current - folderPath
            } else {
                current + folderPath
            }
        LocalMediaScanner.setIncludedFolders(application, next)
        if (folderPath in _excludedFolders.value && folderPath in next) {
            LocalMediaScanner.restoreFolder(application, folderPath)
        }
        refreshFolderPrefs()
    }

    fun addCustomFolder(path: String) {
        val clean = path.trim()
        if (clean.isEmpty()) return
        val current = _includedFolders.value
        val next = if (current.isEmpty()) (_discoveredFolders.value - _excludedFolders.value) + clean else current + clean
        LocalMediaScanner.restoreFolder(application, clean)
        LocalMediaScanner.setIncludedFolders(application, next)
        refreshFolderPrefs()
        rescan()
    }

    fun clearIncludedFilter() {
        LocalMediaScanner.setIncludedFolders(application, emptySet())
        refreshFolderPrefs()
        rescan()
    }

    fun setTab(tab: LocalMusicTab) {
        _activeTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: LocalSortOrder) {
        _sortOrder.value = order
    }

    fun selectFolder(folder: LocalFolder?) {
        _selectedFolder.value = folder
    }

    fun selectAlbum(album: LocalAlbum?) {
        _selectedAlbum.value = album
    }

    fun selectArtist(artist: LocalArtist?) {
        _selectedArtist.value = artist
    }

    companion object {
        fun hasStoragePermission(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                ) == PackageManager.PERMISSION_GRANTED
            }
    }
}
