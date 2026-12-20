/*
 * Copyright (C) 2026 ReChord / BitChord Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.android.playback.rechord

import com.metrolist.shared.model.SongItem
import java.util.Locale

/**
 * Pure parser, validator, and renderer for ReChord-style download folder/file path templates.
 */
object ReChordDownloadPathTemplate {

    const val DEFAULT_TEMPLATE = "{albumartist}/{album}/{artist} - {title}"
    const val DEFAULT_PLAYLIST_TEMPLATE = "Playlists/{playlist}/{tracknumber} - {artist} - {title}"

    val SONG_PRESETS: List<String> = listOf(
        DEFAULT_TEMPLATE,
        "{artist} - {title}",
        "{albumartist}/{album}/{title}",
        "{albumartist}/{artist} - {album}/{artist} - {title}",
    )

    val PLAYLIST_PRESETS: List<String> = listOf(
        DEFAULT_PLAYLIST_TEMPLATE,
        "Playlists/{playlist}/{artist} - {title}",
    )

    val ALLOWED_TAGS: List<String> = listOf(
        "artist",
        "albumartist",
        "title",
        "album",
        "tracknumber",
        "playlist",
    )

    private val ALLOWED_TAG_SET = ALLOWED_TAGS.toSet()

    private const val MAX_FOLDER_BYTES = 100
    private const val MAX_STEM_BYTES = 180

    private val ILLEGAL_CHARS = Regex("""[\\/:*?"<>|\x00-\x1F]""")
    private val WHITESPACE = Regex("""\s+""")
    private val SEPARATOR_ONLY = Regex("""^[\s\-–—_.,]+$""")
    private val DRIVE_OR_SCHEME = Regex("""^[A-Za-z][A-Za-z0-9+.\-]*:""")
    private val RESERVED_DEVICE_NAMES = setOf(
        "CON", "PRN", "AUX", "NUL",
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9",
    )

    data class Metadata(
        val title: String,
        val artist: String,
        val albumArtist: String? = null,
        val album: String? = null,
        val trackNumber: Int? = null,
        val playlist: String? = null,
        val id: String = "",
    )

    data class RenderedPath(
        val folders: List<String>,
        val fileName: String,
    ) {
        val relativeFolder: String get() = folders.joinToString("/")
        val relativePath: String get() = if (folders.isEmpty()) fileName else "$relativeFolder/$fileName"
    }

    sealed interface ValidationError {
        data object Empty : ValidationError
        data object LeadingSlash : ValidationError
        data object TrailingSlash : ValidationError
        data object EmptySegment : ValidationError
        data object ParentTraversal : ValidationError
        data object DriveOrSchemePrefix : ValidationError
        data object UnclosedBrace : ValidationError
        data object StrayClosingBrace : ValidationError
        data object NestedBrace : ValidationError
        data object EmptyTag : ValidationError
        data class UnknownTag(val found: String) : ValidationError
        data class IllegalCharacter(val char: Char) : ValidationError
        data object MissingUniqueTag : ValidationError

        fun message(): String = when (this) {
            Empty -> "La plantilla no puede estar vacía."
            LeadingSlash -> "La plantilla no puede empezar con /."
            TrailingSlash -> "La plantilla no puede terminar con /."
            EmptySegment -> "La plantilla no puede contener segmentos vacíos (//)."
            ParentTraversal -> "La plantilla no puede contener .."
            DriveOrSchemePrefix -> "La plantilla no puede empezar con letra de unidad o URI."
            UnclosedBrace -> "Llave { sin cerrar en la plantilla."
            StrayClosingBrace -> "Llave } inesperada."
            NestedBrace -> "No se permiten llaves anidadas."
            EmptyTag -> "No se permiten etiquetas vacías {}."
            is UnknownTag -> "Etiqueta desconocida {$found}."
            is IllegalCharacter -> "El carácter '$char' no está permitido."
            MissingUniqueTag -> "El nombre del archivo debe incluir {title}."
        }
    }

    private sealed interface Token {
        data class Literal(val text: String) : Token
        data class Tag(val name: String) : Token
    }

    fun validate(rawTemplate: String): ValidationError? {
        val template = rawTemplate.trim()
        if (template.isEmpty()) return ValidationError.Empty
        if (template.startsWith('/')) return ValidationError.LeadingSlash
        if (template.endsWith('/')) return ValidationError.TrailingSlash
        if (DRIVE_OR_SCHEME.containsMatchIn(template)) return ValidationError.DriveOrSchemePrefix

        val segments = template.split('/')
        if (segments.any { it.isEmpty() }) return ValidationError.EmptySegment
        if (segments.any { it == "." || it == ".." }) return ValidationError.ParentTraversal

        var lastSegmentHasTitle = false
        segments.forEachIndexed { index, segment ->
            val tokens = parseSegment(segment) ?: return parseSegmentError(segment)
            for (token in tokens) {
                when (token) {
                    is Token.Literal -> {
                        val illegal = token.text.firstOrNull { ILLEGAL_CHARS.containsMatchIn(it.toString()) }
                        if (illegal != null) return ValidationError.IllegalCharacter(illegal)
                    }
                    is Token.Tag -> {
                        if (token.name !in ALLOWED_TAG_SET) return ValidationError.UnknownTag(token.name)
                        if (index == segments.lastIndex && token.name == "title") {
                            lastSegmentHasTitle = true
                        }
                    }
                }
            }
        }
        return if (!lastSegmentHasTitle) ValidationError.MissingUniqueTag else null
    }

    fun render(
        template: String,
        song: SongItem,
        playlistTitle: String? = null,
        trackNumber: Int? = null,
    ): RenderedPath {
        val artistText = song.artists.joinToString(", ") { it.name }.ifBlank { "Artista desconocido" }
        val meta = Metadata(
            title = song.title,
            artist = artistText,
            albumArtist = song.artists.firstOrNull()?.name ?: artistText,
            album = song.album?.name,
            trackNumber = trackNumber,
            playlist = playlistTitle,
            id = song.id,
        )
        return render(template, meta)
    }

    fun render(
        template: String,
        metadata: Metadata,
    ): RenderedPath {
        val effective = if (validate(template) == null) template.trim() else DEFAULT_TEMPLATE
        val segments = effective.split('/')
        val folderSegments = mutableListOf<String>()
        for (i in 0 until segments.lastIndex) {
            val rendered = renderSegment(segments[i], metadata, isFileStem = false)
            val safe = sanitizeSegment(rendered, maxBytes = MAX_FOLDER_BYTES)
            if (safe.isNotEmpty()) folderSegments += safe
        }
        val rawStem = renderSegment(segments.last(), metadata, isFileStem = true)
        val safeStem = sanitizeSegment(rawStem, maxBytes = MAX_STEM_BYTES)
            .ifEmpty { sanitizeSegment(metadata.title, MAX_STEM_BYTES) }
            .ifEmpty { metadata.id.ifBlank { "track" } }
        return RenderedPath(folders = folderSegments, fileName = safeStem)
    }

    private fun renderSegment(segment: String, metadata: Metadata, isFileStem: Boolean): String {
        val tokens = parseSegment(segment) ?: return ""
        val sb = StringBuilder()
        var pendingLiteral = ""
        var emittedSomething = false

        for (token in tokens) {
            when (token) {
                is Token.Literal -> pendingLiteral += token.text
                is Token.Tag -> {
                    val value = resolveTag(token.name, metadata)
                    if (value.isNullOrBlank()) {
                        if (!emittedSomething && isSeparatorLike(pendingLiteral)) {
                            pendingLiteral = ""
                        }
                    } else {
                        if (emittedSomething || !isSeparatorLike(pendingLiteral)) {
                            sb.append(pendingLiteral)
                        }
                        pendingLiteral = ""
                        sb.append(value)
                        emittedSomething = true
                    }
                }
            }
        }
        if (pendingLiteral.isNotEmpty() && (emittedSomething || !isSeparatorLike(pendingLiteral))) {
            if (!isFileStem || !isSeparatorLike(pendingLiteral)) {
                sb.append(pendingLiteral)
            }
        }
        return sb.toString()
    }

    private fun resolveTag(name: String, m: Metadata): String? = when (name) {
        "title" -> m.title.trim().takeIf { it.isNotEmpty() }
        "artist" -> m.artist.trim().takeIf { it.isNotEmpty() }
        "albumartist" -> (m.albumArtist ?: m.artist).trim().takeIf { it.isNotEmpty() }
        "album" -> m.album?.trim()?.takeIf { it.isNotEmpty() }
        "tracknumber" -> m.trackNumber?.takeIf { it > 0 }?.let { String.format(Locale.US, "%02d", it) }
        "playlist" -> m.playlist?.trim()?.takeIf { it.isNotEmpty() }
        else -> null
    }

    private fun isSeparatorLike(text: String): Boolean = text.isNotEmpty() && SEPARATOR_ONLY.matches(text)

    private fun sanitizeSegment(raw: String, maxBytes: Int): String {
        var s = ILLEGAL_CHARS.replace(raw, " ")
        s = WHITESPACE.replace(s, " ").trim().trim('.')
        if (s.isEmpty() || s == "." || s == "..") return ""
        if (s.uppercase(Locale.US) in RESERVED_DEVICE_NAMES) s = "_$s"
        return truncateUtf8(s, maxBytes).trimEnd('.', ' ')
    }

    private fun truncateUtf8(s: String, maxBytes: Int): String {
        val bytes = s.toByteArray(Charsets.UTF_8)
        if (bytes.size <= maxBytes) return s
        var end = s.length
        while (end > 0 && s.substring(0, end).toByteArray(Charsets.UTF_8).size > maxBytes) {
            end--
        }
        return s.substring(0, end)
    }

    private fun parseSegment(segment: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var i = 0
        val literal = StringBuilder()
        while (i < segment.length) {
            when (val ch = segment[i]) {
                '{' -> {
                    if (literal.isNotEmpty()) {
                        tokens += Token.Literal(literal.toString())
                        literal.clear()
                    }
                    val close = segment.indexOf('}', i + 1)
                    if (close == -1) return null
                    val inner = segment.substring(i + 1, close)
                    if (inner.isEmpty() || '{' in inner) return null
                    tokens += Token.Tag(inner.lowercase(Locale.US))
                    i = close + 1
                }
                '}' -> return null
                else -> {
                    literal.append(ch)
                    i++
                }
            }
        }
        if (literal.isNotEmpty()) tokens += Token.Literal(literal.toString())
        return tokens
    }

    private fun parseSegmentError(segment: String): ValidationError {
        var i = 0
        while (i < segment.length) {
            when (segment[i]) {
                '{' -> {
                    val close = segment.indexOf('}', i + 1)
                    if (close == -1) return ValidationError.UnclosedBrace
                    val inner = segment.substring(i + 1, close)
                    if (inner.isEmpty()) return ValidationError.EmptyTag
                    if ('{' in inner) return ValidationError.NestedBrace
                    i = close + 1
                }
                '}' -> return ValidationError.StrayClosingBrace
                else -> i++
            }
        }
        return ValidationError.EmptyTag
    }
}
