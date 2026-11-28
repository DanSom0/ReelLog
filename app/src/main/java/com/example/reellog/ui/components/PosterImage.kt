// PosterImage.kt
// Shows a film poster from TMDB using Coil 3. Coil downloads the image, caches it in memory and on
// disk (so posters still show offline once seen), and shows a vector placeholder while loading,
// or if the film has no poster or the download fails.
// contentDescription is the film title, as the design asks (P11: callers pass null where the title is
// already shown as text next to the poster, so TalkBack doesn't read it twice).
// Reference: GenAI see prompt (P8, P11) in report
package com.example.reellog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.reellog.R
import com.example.reellog.data.remote.TMDB_POSTER_BASE_URL

@Composable
fun PosterImage(
    posterPath: String?,
    /** The film title, or null when the poster is decorative (title already read from the row's text). */
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val placeholder = painterResource(R.drawable.ic_poster_placeholder)
    AsyncImage(
        // Full URL, e.g. https://image.tmdb.org/t/p/w342/abc123.jpg. null = no poster (manual entry).
        model = posterPath?.let { TMDB_POSTER_BASE_URL + it },
        contentDescription = contentDescription,
        placeholder = placeholder,                                   // while downloading
        error = painterResource(R.drawable.ic_poster_error),         // download failed (e.g. offline, never cached)
        fallback = placeholder,                                      // model is null: film has no poster
        contentScale = ContentScale.Crop,                            // fill the 2:3 box, trimming edges
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)    // behind the placeholder vector
    )
}
