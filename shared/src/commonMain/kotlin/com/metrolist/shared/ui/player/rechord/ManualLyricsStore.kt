/*
 * Elegant — Persistent Manual Lyrics Store & LRC/Plain-Text Parser (Musicolet-style).
 * Saves custom lyrics per track ID (works for both online & local tracks),
 * supporting both timestamped LRC and untimed plain text lyrics.
 * Licensed under GPL-3.0.
 */

package com.metrolist.shared.ui.player.rechord

import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

object ManualLyricsStore {
    private val json = Json { ignoreUnknownKeys = true }
    private val lrcLineRegex = Regex("""\[(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)""")

    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    @Volatile
    private var cachedMap: MutableMap<String, String>? = null

    private fun readMap(): MutableMap<String, String> {
        cachedMap?.let { return it }
        val raw = Settings.shared.manualLyricsJson
        val parsed =
            if (raw.isBlank()) {
                mutableMapOf()
            } else {
                try {
                    json.decodeFromString<Map<String, String>>(raw).toMutableMap()
                } catch (_: Exception) {
                    mutableMapOf()
                }
            }
        cachedMap = parsed
        return parsed
    }

    private fun persist(map: Map<String, String>) {
        Settings.shared.manualLyricsJson = if (map.isEmpty()) "" else json.encodeToString(map)
        _revision.value = _revision.value + 1
    }

    fun getRawLyrics(songId: String?): String? {
        if (songId.isNullOrBlank()) return null
        return readMap()[songId]?.takeIf { it.isNotBlank() }
    }

    fun saveRawLyrics(songId: String, rawText: String) {
        if (songId.isBlank()) return
        val map = readMap()
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            map.remove(songId)
        } else {
            map[songId] = trimmed
        }
        persist(map)
    }

    fun deleteLyrics(songId: String) {
        if (songId.isBlank()) return
        val map = readMap()
        if (map.remove(songId) != null) {
            persist(map)
        }
    }

    fun toLyricsEntries(
        rawText: String,
        durationMs: Long,
    ): Pair<List<LyricsEntry>, Boolean> {
        val lines = rawText.lines()
        val timed = mutableListOf<LyricsEntry>()
        for (line in lines) {
            val match = lrcLineRegex.matchEntire(line.trim()) ?: continue
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val fracStr = match.groupValues[3]
            val msPart =
                when (fracStr.length) {
                    0 -> 0L
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    else -> fracStr.take(3).toLongOrNull() ?: 0L
                }
            val timeMs = (min * 60_000L) + (sec * 1_000L) + msPart
            val text = match.groupValues[4].trim()
            if (text.isNotEmpty()) {
                timed += LyricsEntry(time = timeMs, text = text)
            }
        }
        if (timed.isNotEmpty()) {
            return timed.sortedBy { it.time } to true
        }
        // Plain untimed lyrics: preserve every non-empty line and distribute softly if duration is known
        val plainLines = lines.map { it.trim() }.filter { it.isNotEmpty() }
        if (plainLines.isEmpty()) return emptyList<LyricsEntry>() to false
        val stepMs = if (durationMs > 0L) (durationMs / plainLines.size.coerceAtLeast(1)).coerceAtLeast(2_000L) else 4_000L
        val entries = plainLines.mapIndexed { idx, line -> LyricsEntry(time = idx * stepMs, text = line) }
        return entries to false
    }
}
