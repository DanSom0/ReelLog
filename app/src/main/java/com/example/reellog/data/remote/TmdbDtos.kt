// TmdbDtos.kt
// Data Transfer Objects: Kotlin classes matching the JSON that TMDB's /3/search/movie returns.
// kotlinx.serialization (via the Retrofit converter) turns the JSON into these classes.
// Only the fields ReelLog uses are declared; the Json parser is set to ignore all other keys.
// Reference: GenAI see prompt (P8) in report
package com.example.reellog.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Top level of the search response: {"page": 1, "results": [ … ], …}. */
@Serializable
data class TmdbSearchResponse(
    val results: List<TmdbMovieDto> = emptyList()
)

/** One film in the search results. @SerialName maps TMDB's snake_case keys to Kotlin names. */
@Serializable
data class TmdbMovieDto(
    val id: Int,
    val title: String,
    @SerialName("release_date") val releaseDate: String? = null,   // "2021-10-22", sometimes ""
    @SerialName("poster_path") val posterPath: String? = null,     // "/abc123.jpg" or null
    val overview: String? = null
) {
    /** The year from release_date ("2021-10-22" -> 2021), or null if TMDB has no date. */
    val releaseYear: Int? get() = releaseDate?.take(4)?.toIntOrNull()
}
