/*
 * Copyright (C) 2026 Metrolist Project & MetroSpot Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.settings

import com.metrolist.shared.ui.navigation.Screen

private val libraryStartupTabs = setOf("LIBRARY", "SONGS", "TRACKS", "FAVORITES", "ARTISTS", "ALBUMS", "PLAYLISTS")

fun defaultOpenTabRoot(current: String): String =
    when (current) {
        "SEARCH" -> "SEARCH"
        "LOCAL_MUSIC" -> "LOCAL_MUSIC"
        "DOWNLOADS" -> "DOWNLOADS"
        in libraryStartupTabs -> "LIBRARY"
        else -> "HOME"
    }

fun defaultOpenTabScreen(current: String): Screen =
    when (current) {
        "FAVORITES" -> {
            Screen.AutoPlaylist("liked")
        }

        "LOCAL_MUSIC" -> {
            Screen.LocalMusic
        }

        "DOWNLOADS" -> {
            Screen.AutoPlaylist("downloaded")
        }

        "MYSTERIOUS" -> {
            Screen.EasterEgg
        }

        else -> {
            when (defaultOpenTabRoot(current)) {
                "SEARCH" -> Screen.Search
                "LIBRARY" -> Screen.Library
                else -> Screen.Home
            }
        }
    }

fun normalizeDefaultOpenTab(
    current: String,
    showHome: Boolean,
    showSearch: Boolean,
    showLibrary: Boolean,
    showLocalMusic: Boolean = false,
    showDownloads: Boolean = false,
): String {
    val tab = current.takeUnless { it == "SONGS" } ?: "LIBRARY"
    val currentCategory =
        when (tab) {
            "HOME" -> 0
            "SEARCH" -> 1
            in libraryStartupTabs -> 2
            "LOCAL_MUSIC" -> 3
            "DOWNLOADS" -> 4
            else -> -1
        }
    val visible = listOf(showHome, showSearch, showLibrary, showLocalMusic, showDownloads)
    if (currentCategory in visible.indices && visible[currentCategory]) return tab

    repeat(visible.size) { offset ->
        val index = (currentCategory + offset + 1).mod(visible.size)
        if (visible[index]) {
            return when (index) {
                0 -> "HOME"
                1 -> "SEARCH"
                2 -> "LIBRARY"
                3 -> "LOCAL_MUSIC"
                else -> "DOWNLOADS"
            }
        }
    }
    return "MYSTERIOUS"
}

fun Settings.updateDefaultOpenTab(tab: String) {
    if (defaultOpenTab != tab) {
        defaultOpenTab = tab
        libraryFilter = LibraryFilterType.DEFAULT
    }
}

fun Settings.desktopSidebarNavItems(): List<NavItem> =
    try {
        sidebarNavItems.split(",").map { item ->
            val parts = item.split(":")
            NavItem(parts[0], parts[1].toBoolean())
        }
    } catch (_: Exception) {
        listOf(
            NavItem(NavigationId.HOME),
            NavItem(NavigationId.LIBRARY),
            NavItem(NavigationId.HISTORY),
            NavItem(NavigationId.STATISTICS),
            NavItem(NavigationId.LISTEN_TOGETHER),
        )
    }

fun Settings.desktopDefaultOpenTabs(): List<String> {
    val visibleIds = desktopSidebarNavItems().filter { it.visible }.map { it.id }
    return buildList {
        if (NavigationId.HOME in visibleIds) add("HOME")
        add("SEARCH")
        if (NavigationId.LIBRARY in visibleIds) addAll(libraryStartupTabs - "SONGS")
    }
}

fun Settings.desktopDefaultOpenTab(): String {
    val tabs = desktopDefaultOpenTabs()
    val current = defaultOpenTab.takeUnless { it == "SONGS" } ?: "LIBRARY"
    return current.takeIf { it in tabs } ?: tabs.first()
}

fun Settings.initialLibraryFilter(): LibraryFilterType =
    when (libraryFilter) {
        LibraryFilterType.DEFAULT -> {
            when (defaultOpenTab) {
                "TRACKS" -> LibraryFilterType.TRACKS
                "ARTISTS" -> LibraryFilterType.ARTISTS
                "ALBUMS" -> LibraryFilterType.ALBUMS
                "PLAYLISTS" -> LibraryFilterType.PLAYLISTS
                else -> LibraryFilterType.ALL
            }
        }

        else -> {
            libraryFilter
        }
    }
