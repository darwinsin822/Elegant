package com.metrolist.android.playback

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import javax.crypto.KeyGenerator

class DiscVaultTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    @Test
    fun seeksAcrossAuthenticatedBlocksAndRejectsDamagedAudio() {
        val bytes = ByteArray(140003) { (it % 223).toByte() }
        val source = folder.newFile().apply { writeBytes(bytes) }
        val file = folder.newFile()
        DiscVault.seal(source, file, "track", key)
        val first = file.readBytes()
        val writer = DiscVault.Writer(file, "track", key)
        writer.stream(65536).use { it.write(bytes, 65536, bytes.size - 65536) }
        writer.stream().use { it.write(bytes, 0, 65536) }
        assertEquals(bytes.size.toLong(), writer.finish())
        assertFalse(first.contentEquals(file.readBytes()))
        assertEquals(bytes.size.toLong(), DiscVault.length(file))
        val reader = DiscVault.Reader(file, "track", key)
        try {
            val actual = ByteArray(bytes.size)
            var position = 0
            while (position < actual.size) {
                val count = reader.read(actual, position, minOf(8191, actual.size - position))
                check(count > 0)
                position += count
            }
            assertEquals(-1, reader.read(actual, 0, 1))
            assertArrayEquals(bytes, actual)
            reader.seekToMediaPosition(65000)
            assertEquals(536, reader.read(actual, 0, 1024))
            assertArrayEquals(bytes.copyOfRange(65000, 65536), actual.copyOf(536))
        } finally {
            reader.close()
        }
        assertThrows(IOException::class.java) { DiscVault.Reader(file, "other", key) }
        RandomAccessFile(file, "rw").use {
            it.seek(100)
            val value = it.read()
            it.seek(100)
            it.write(value xor 1)
        }
        val damaged = DiscVault.Reader(file, "track", key)
        try {
            assertThrows(IOException::class.java) { damaged.read(ByteArray(1), 0, 1) }
        } finally {
            damaged.close()
        }
        RandomAccessFile(file, "rw").use { it.setLength(it.length() - 1) }
        assertThrows(IOException::class.java) { DiscVault.Reader(file, "track", key) }
    }
}

internal val testVaultKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

internal fun File.readDownload(id: String): ByteArray {
    val reader = DiscVault.Reader(this, id, testVaultKey)
    try {
        val result = ByteArray(reader.mediaSize.toInt())
        var offset = 0
        while (offset < result.size) {
            val read = reader.read(result, offset, result.size - offset)
            check(read > 0)
            offset += read
        }
        return result
    } finally {
        reader.close()
    }
}
