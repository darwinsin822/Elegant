package com.metrolist.android.local.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumTrackOrderTest {
    @Test
    fun parsesRawTagsAndLegacyMediaStoreValues() {
        assertEquals(AlbumPosition(2, 3), albumPosition(" 02/3", "03 /12", "09 intro", "", 1004))
        assertEquals(AlbumPosition(2, 3), albumPosition(null, null, "", "", 2003))
        assertEquals(AlbumPosition(null, 10), albumPosition(null, null, "", "", 10))
        assertEquals(AlbumPosition(2, 4), albumPosition(null, "04/10", "", "", 2000))
    }

    @Test
    fun fallsBackToFileThenTitleForMissingOrInvalidNumbers() {
        assertEquals(AlbumPosition(2, 3), albumPosition("0", "?", "2-03 Intro", "01 Title"))
        assertEquals(AlbumPosition(1, 10), albumPosition("1", "-2", "Intro", "10. Title"))
        assertEquals(AlbumPosition(null, null), albumPosition(null, "0/3", "1984", "Song 2"))
    }

    @Test
    fun preservesDiscAndTrackOrderInFilteredPlaybackList() {
        val tracks =
            listOf(
                track("A live", 2, 1),
                track("B", 1, 10),
                track("Z live", null, 2),
                track("A bonus", 1, null),
            ).sortedWith(albumTrackOrder)
        val album = LocalAlbum(1, "Concert", "Band", null, tracks)
        assertEquals(listOf("Z live", "B", "A bonus", "A live"), album.tracksMatching("").map { it.title })
        assertEquals(tracks, album.tracksMatching("CONCERT"))
        assertEquals(tracks, album.tracksMatching("band"))
        assertEquals(listOf("Z live", "A live"), album.tracksMatching("Live").map { it.title })
    }

    @Test
    fun breaksTiesByTitleThenPath() {
        val a = track("alpha", null, null)
        val copy = a.copy(path = "copy")
        val b = track("Beta", null, null)
        assertEquals(listOf(a, copy, b), listOf(b, copy, a).sortedWith(albumTrackOrder))
    }

    private fun track(
        title: String,
        disc: Int?,
        number: Int?,
    ) = LocalAudioTrack(
        id = 1,
        title = title,
        artist = "Band",
        album = "Concert",
        durationMs = 5000,
        path = title,
        folderName = "Music",
        folderPath = "/Music",
        discNumber = disc,
        trackNumber = number,
    )
}
