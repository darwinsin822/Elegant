package com.metrolist.android.local.model

internal data class AlbumPosition(
    val disc: Int?,
    val track: Int?,
)

private val numberedPrefix = Regex("""^\s*(?:(\d{1,2})[-.])?(\d{1,3})(?=[\s._-]|$)""")

private fun String?.tagNumber(): Int? =
    this
        ?.substringBefore('/')
        ?.trim()
        ?.toIntOrNull()
        ?.takeIf { it > 0 }

internal fun albumPosition(
    discTag: String?,
    trackTag: String?,
    fileName: String,
    title: String,
    mediaStoreTrack: Int = 0,
): AlbumPosition {
    // Legacy MediaStore TRACK packs the disc in the thousands place.
    val disc = discTag.tagNumber() ?: (mediaStoreTrack / 1000).takeIf { it > 0 }
    val track = trackTag.tagNumber() ?: (mediaStoreTrack % 1000).takeIf { it > 0 }
    if (disc != null && track != null) return AlbumPosition(disc, track)

    val prefix = numberedPrefix.find(fileName) ?: numberedPrefix.find(title)
    return AlbumPosition(
        disc ?: prefix?.groupValues?.get(1).tagNumber(),
        track ?: prefix?.groupValues?.get(2).tagNumber(),
    )
}

internal val albumTrackOrder =
    compareBy<LocalAudioTrack> { it.discNumber ?: 1 }
        .thenBy { it.trackNumber ?: Int.MAX_VALUE }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        .thenBy { it.path }

internal fun LocalAlbum.tracksMatching(query: String): List<LocalAudioTrack> =
    if (query.isBlank() || title.contains(query, ignoreCase = true)) {
        tracks
    } else {
        tracks.filter { it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true) }
    }
