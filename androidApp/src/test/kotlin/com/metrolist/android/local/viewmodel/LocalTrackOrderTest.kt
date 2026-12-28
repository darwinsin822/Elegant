package com.metrolist.android.local.viewmodel

import com.metrolist.android.local.model.LocalAudioTrack
import com.metrolist.android.local.model.LocalSortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalTrackOrderTest {
    @Test
    fun sortingPreservesTiesAndDoesNotReorderTheScannerList() {
        val first =
            LocalAudioTrack(
                id = 1L,
                title = "Zebra",
                artist = "Éva",
                album = "Album",
                durationMs = 3000L,
                path = "/Music/1.wav",
                folderName = "Music",
                folderPath = "/Music",
            )
        val tracks =
            listOf(
                first,
                first.copy(id = 2L, title = "abc", artist = "Ada", durationMs = 4000L),
                first.copy(id = 3L, title = "ABC", artist = "éva", dateModified = 100L),
            )

        fun ids(order: LocalSortOrder) = tracks.sortedForPlayback(order).map { it.id }

        assertEquals(listOf(2L, 3L, 1L), ids(LocalSortOrder.TITLE_ASC))
        assertEquals(listOf(1L, 2L, 3L), ids(LocalSortOrder.TITLE_DESC))
        assertEquals(listOf(2L, 1L, 3L), ids(LocalSortOrder.ARTIST_ASC))
        assertEquals(listOf(2L, 1L, 3L), ids(LocalSortOrder.DURATION_DESC))
        assertEquals(listOf(3L, 1L, 2L), ids(LocalSortOrder.DATE_MODIFIED_DESC))
        assertEquals(listOf(1L, 2L, 3L), tracks.map { it.id })
    }
}
