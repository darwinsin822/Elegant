package com.metrolist.shared.ui.player.rechord

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.player.LocalPlayerTrackArtwork

@Composable
internal fun ReChordCover(url: String?) {
    val bitmap = LocalPlayerTrackArtwork.current?.takeIf { it.url == url }?.bitmap
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        AsyncImage(
            url = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
