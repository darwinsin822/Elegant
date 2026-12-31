package com.metrolist.android.playback

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.metrolist.shared.playback.SeekableMediaSource
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal object DiscVault {
    private const val ALIAS = "disc.audio.v1"
    private const val PROVIDER = "AndroidKeyStore"
    private const val MODE = "AES/GCM/NoPadding"
    private const val MAGIC = 0x45444301
    private const val HEADER = 56
    const val BLOCK = 65536
    private const val IV = 12
    private const val TAG = 16

    val key: SecretKey by lazy {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        store.getKey(ALIAS, null) as? SecretKey ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
            init(
                KeyGenParameterSpec
                    .Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            generateKey()
        }
    }

    // Bind every block to a specific file, track, length and position.
    private fun Cipher.bind(
        header: ByteArray,
        id: String,
        index: Long,
    ) {
        updateAAD(header)
        updateAAD(ByteBuffer.allocate(8).putLong(index).array())
        updateAAD(id.toByteArray())
    }

    // Parallel range workers own disjoint blocks. The length is authenticated only
    // after the last worker finishes, so an unknown-length stream needs no plaintext staging.
    class Writer(
        private val target: File,
        private val id: String,
        private val secret: SecretKey,
    ) {
        private val identity = ByteArray(16).also { SecureRandom().nextBytes(it) }

        init {
            RandomAccessFile(target, "rw").use { it.setLength(0) }
        }

        fun stream(start: Long = 0L): OutputStream {
            require(start >= 0 && start % BLOCK == 0L)
            return object : OutputStream() {
                private val output = RandomAccessFile(target, "rw")
                private val buffer = ByteArray(BLOCK)
                private var index = start / BLOCK
                private var filled = 0

                override fun write(value: Int) {
                    buffer[filled++] = value.toByte()
                    if (filled == BLOCK) emitBlock()
                }

                override fun write(
                    bytes: ByteArray,
                    offset: Int,
                    length: Int,
                ) {
                    require(offset >= 0 && length >= 0 && offset <= bytes.size - length)
                    var copied = 0
                    while (copied < length) {
                        val count = minOf(length - copied, BLOCK - filled)
                        bytes.copyInto(buffer, filled, offset + copied, offset + copied + count)
                        filled += count
                        copied += count
                        if (filled == BLOCK) emitBlock()
                    }
                }

                private fun emitBlock() {
                    val cipher = Cipher.getInstance(MODE)
                    cipher.init(Cipher.ENCRYPT_MODE, secret)
                    cipher.bind(identity, id, index)
                    check(cipher.iv.size == IV)
                    output.seek(HEADER + index * (BLOCK + IV + TAG))
                    output.write(cipher.iv)
                    output.write(cipher.doFinal(buffer, 0, filled))
                    index++
                    filled = 0
                }

                override fun close() {
                    try {
                        if (filled != 0) emitBlock()
                    } finally {
                        buffer.fill(0)
                        output.close()
                    }
                }
            }
        }

        fun finish(): Long =
            RandomAccessFile(target, "rw").use { output ->
                val payload = output.length() - HEADER
                val blocks = (payload + BLOCK + IV + TAG - 1) / (BLOCK + IV + TAG)
                val length = payload - blocks * (IV + TAG)
                val metadata =
                    ByteBuffer
                        .allocate(28)
                        .putInt(MAGIC)
                        .putLong(length)
                        .put(identity)
                        .array()
                val cipher = Cipher.getInstance(MODE)
                cipher.init(Cipher.ENCRYPT_MODE, secret)
                cipher.bind(metadata, id, -1)
                output.write(metadata)
                output.write(cipher.iv)
                output.write(cipher.doFinal(ByteArray(0)))
                size(metadata, output.length())
            }
    }

    fun seal(
        source: File,
        target: File,
        id: String,
        secret: SecretKey = key,
    ) {
        val writer = Writer(target, id, secret)
        writer.stream().use { output -> source.inputStream().use { it.copyTo(output) } }
        check(writer.finish() == source.length())
    }

    private fun size(
        header: ByteArray,
        physical: Long,
    ): Long {
        val data = ByteBuffer.wrap(header)
        if (data.int != MAGIC) throw IOException()
        val length = data.long
        if (length !in 1..physical || physical - length != HEADER + ((length - 1) / BLOCK + 1) * (IV + TAG)) throw IOException()
        return length
    }

    fun length(file: File): Long = RandomAccessFile(file, "r").use { size(ByteArray(HEADER).also(it::readFully), it.length()) }

    class Reader(
        file: File,
        private val id: String,
        private val secret: SecretKey = key,
    ) : SeekableMediaSource {
        private val input = RandomAccessFile(file, "r")
        private val header = ByteArray(HEADER)
        private var block = ByteArray(0)
        private var cached = -1L
        override val mediaSize: Long
        override var mediaPosition = 0L
            private set

        init {
            try {
                input.readFully(header)
                mediaSize = size(header, input.length())
                val cipher = Cipher.getInstance(MODE)
                cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(TAG * 8, header, 28, IV))
                cipher.bind(header.copyOf(28), id, -1)
                cipher.doFinal(header, HEADER - TAG, TAG)
            } catch (error: GeneralSecurityException) {
                input.close()
                throw IOException(error)
            } catch (error: Exception) {
                input.close()
                throw error
            }
        }

        @Synchronized
        override fun readAtMediaPosition(
            position: Long,
            buffer: ByteArray,
            offset: Int,
            length: Int,
        ): Int {
            require(position >= 0 && offset >= 0 && length >= 0 && offset <= buffer.size - length)
            if (length == 0) return 0
            if (position >= mediaSize) return -1
            val index = position / BLOCK
            if (index != cached) {
                input.seek(HEADER + index * (BLOCK + IV + TAG))
                val nonce = ByteArray(IV).also(input::readFully)
                val count = minOf(mediaSize - index * BLOCK, BLOCK.toLong()).toInt()
                val encrypted = ByteArray(count + TAG).also(input::readFully)
                try {
                    val cipher = Cipher.getInstance(MODE)
                    cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(TAG * 8, nonce))
                    cipher.bind(header.copyOfRange(12, 28), id, index)
                    val plain = cipher.doFinal(encrypted)
                    block.fill(0)
                    block = plain
                    cached = index
                } catch (error: GeneralSecurityException) {
                    throw IOException(error)
                }
            }
            val start = (position % BLOCK).toInt()
            val count = minOf(length, block.size - start)
            block.copyInto(buffer, offset, start, start + count)
            return count
        }

        @Synchronized
        override fun read(
            buffer: ByteArray,
            offset: Int,
            length: Int,
        ): Int = readAtMediaPosition(mediaPosition, buffer, offset, length).also { if (it > 0) mediaPosition += it }

        @Synchronized
        override fun seekToMediaPosition(position: Long): Long = position.coerceIn(0L, mediaSize).also { mediaPosition = it }

        override fun updatePlaybackPosition(positionMs: Long) = Unit

        @Synchronized
        override fun close() {
            cached = -1
            block.fill(0)
            input.close()
        }
    }
}
