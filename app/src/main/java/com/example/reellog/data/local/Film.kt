// Film.kt
// The Room entity for the app's single table, "films". Each Film is one row: either a film
// the user has watched (shown in the Diary) or one they want to watch (the Watchlist).
// The FilmStatus and WatchedAt enums keep these fixed choices type-safe in Kotlin; Converters.kt
// stores them in the database as plain text.
// Reference: GenAI see prompt (P2) in report
package com.example.reellog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Which list a film belongs to. Stored as the text "WATCHED" or "WATCHLIST". */
enum class FilmStatus { WATCHED, WATCHLIST }

/** Where a watched film was seen. Stored as "CINEMA", "HOME" or "STREAMING". */
enum class WatchedAt { CINEMA, HOME, STREAMING }

@Entity(tableName = "films")
data class Film(
    // 0 tells Room "no id yet": on INSERT, SQLite generates the next id.
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    // TMDB's id for the film; null if the user typed the details in manually.
    val tmdbId: Int? = null,

    val title: String,
    val releaseYear: Int? = null,

    // Only the TMDB path (e.g. "/abc123.jpg") is stored, not the image itself.
    // Coil builds the full URL, downloads and caches the poster.
    val posterPath: String? = null,

    // Synopsis, from TMDB or typed by the user.
    val overview: String? = null,

    val status: FilmStatus,

    // The fields below are only used when status == WATCHED.
    val rating: Float? = null,        // 0.5 to 5.0 in half-star steps
    val watchedDate: Long? = null,    // epoch milliseconds
    val watchedAt: WatchedAt? = null,
    val isRewatch: Boolean = false,

    val notes: String? = null,

    // When the row was created (epoch millis); the Watchlist is sorted by this.
    val dateAdded: Long = System.currentTimeMillis()
)
