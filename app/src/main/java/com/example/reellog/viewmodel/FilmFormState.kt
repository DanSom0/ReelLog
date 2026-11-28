// FilmFormState.kt
// Everything the Add/Edit form shows, as one immutable data class held by FilmViewModel.
// It also holds the validation rules (canSave etc.) and converts to and from the Film entity,
// so this logic is in one testable place instead of inside the composable.
// P8: also holds the TMDB fields (id, poster, synopsis) filled in by choosing a search result.
// P8a: isManualEntry decides whether title/year are typed by hand (no TMDB film) or shown read-only.
// Reference: GenAI see prompt (P5, P8, P8a) in report
package com.example.reellog.viewmodel

import com.example.reellog.data.local.Film
import com.example.reellog.data.local.FilmStatus
import com.example.reellog.data.local.WatchedAt
import java.time.LocalDate
import java.time.ZoneOffset

/** Earliest valid release year (the first films date from 1888). */
const val MIN_RELEASE_YEAR = 1888

/** Latest valid release year: allows announced films to go on the watchlist. */
val maxReleaseYear: Int get() = LocalDate.now().year + 5

/**
 * Today's date as UTC midnight in epoch millis.
 * Material 3's DatePicker reads and returns dates as UTC midnight, so watchedDate is always stored
 * that way. It represents a calendar day, not a moment in time, and shows the same day in any time zone.
 */
fun todayUtcMillis(): Long =
    LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

data class FilmFormState(
    /** True = adding to/editing the watchlist: the watched-only fields are hidden and not saved. */
    val isWatchlistMode: Boolean = false,

    val title: String = "",
    /** Kept as text so the field can be empty or part-typed; converted to Int on save. */
    val releaseYear: String = "",

    // Filled in by choosing a TMDB search result (P8); stay null/empty for manual entry.
    val tmdbId: Int? = null,
    val posterPath: String? = null,
    /** Synopsis: from TMDB, or typed by the user. */
    val overview: String = "",

    /**
     * True when the film's details are typed by hand (no TMDB film): set by "Can't find it? Enter manually",
     * automatically when TMDB can't be reached, and when editing a film that has no tmdbId.
     */
    val isManualEntry: Boolean = false,

    // Watched-only fields
    val watchedDate: Long = todayUtcMillis(),
    val watchedAt: WatchedAt? = WatchedAt.HOME,
    /** 0 means "not rated yet"; valid ratings are 0.5 to 5 in half steps. */
    val rating: Float = 0f,
    val isRewatch: Boolean = false,

    val notes: String = "",

    /** Set to true once the database write finishes, which tells the screen to close. */
    val isSaved: Boolean = false
) {
    /** A film has been chosen from TMDB, or the user is entering one by hand. Until then only search shows. */
    val hasFilm: Boolean get() = tmdbId != null || isManualEntry

    val isTitleValid: Boolean get() = title.isNotBlank()

    /** The year is optional, but if typed it must be a sensible number. */
    val isYearValid: Boolean
        get() = releaseYear.isBlank() || releaseYear.toIntOrNull() in MIN_RELEASE_YEAR..maxReleaseYear

    /** A rating is required for watched films only. */
    val isRatingValid: Boolean get() = isWatchlistMode || rating in 0.5f..5f

    /** The Save button is enabled only when everything is valid. */
    val canSave: Boolean get() = isTitleValid && isYearValid && isRatingValid

    /**
     * Builds the Film to save. For an edit, [existing] is the row from the database and is copied, so
     * its id and dateAdded are kept. For a new film, Room generates the id.
     * Watched-only fields are cleared when saving to the watchlist.
     */
    fun toFilm(existing: Film?): Film {
        val watched = !isWatchlistMode
        val base = existing ?: Film(title = "", status = FilmStatus.WATCHLIST)
        return base.copy(
            title = title.trim(),
            releaseYear = releaseYear.toIntOrNull(),
            tmdbId = tmdbId,
            posterPath = posterPath,
            overview = overview.trim().ifBlank { null },
            status = if (watched) FilmStatus.WATCHED else FilmStatus.WATCHLIST,
            rating = if (watched) rating else null,
            watchedDate = if (watched) watchedDate else null,
            watchedAt = if (watched) watchedAt else null,
            isRewatch = watched && isRewatch,
            notes = notes.trim().ifBlank { null }
        )
    }

    companion object {
        /**
         * Fills the form from an existing film.
         * markAsWatched = true switches a watchlist film into watched mode (rating and date to fill in).
         */
        fun fromFilm(film: Film, markAsWatched: Boolean): FilmFormState = FilmFormState(
            isWatchlistMode = film.status == FilmStatus.WATCHLIST && !markAsWatched,
            title = film.title,
            releaseYear = film.releaseYear?.toString() ?: "",
            tmdbId = film.tmdbId,
            posterPath = film.posterPath,
            overview = film.overview ?: "",
            isManualEntry = film.tmdbId == null,
            watchedDate = film.watchedDate ?: todayUtcMillis(),
            watchedAt = film.watchedAt ?: WatchedAt.HOME,
            rating = film.rating ?: 0f,
            isRewatch = film.isRewatch,
            notes = film.notes ?: ""
        )
    }
}
