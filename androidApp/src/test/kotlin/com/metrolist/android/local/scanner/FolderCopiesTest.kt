package com.metrolist.android.local.scanner

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderCopiesTest {
    @Test
    fun keepsPlayingCopyAndIgnoresOtherFoldersAndDifferentContent() =
        runBlocking {
            val original = AudioFile("/music/a.mp3", "a", "1", 3)
            val playing = AudioFile("/music/copy.mp3", "b", "2", 3)
            val different = AudioFile("/music/c.mp3", "c", "3", 3)
            val nested = AudioFile("/music/live/a.mp3", "d", "4", 3)
            val unique = AudioFile("/music/e.mp3", "e", "5", 4)
            val opened = mutableListOf<AudioFile>()
            val copies =
                identifyCopies("/music", listOf(original, original, playing, different, nested, unique), playing.songId) {
                    opened += it
                    (if (it == different) "xyz" else "abc").byteInputStream()
                }
            assertEquals(listOf(AudioCopy(playing, original)), copies)
            assertEquals(listOf(playing, original, different), opened)
        }

    @Test(expected = IllegalStateException::class)
    fun truncatedReadAbortsReview() {
        runBlocking {
            val first = AudioFile("/music/a", "a", "1", 12)
            val second = AudioFile("/music/b", "b", "2", 12)
            identifyCopies("/music", listOf(first, second), null) { "partial".byteInputStream() }
        }
    }
}
