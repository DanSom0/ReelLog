// Routes.kt
// Type-safe navigation destinations. Each screen is a @Serializable object or class; Navigation
// Compose serialises it into the back stack, so arguments (like filmId) are checked by the compiler
// instead of being built into "detail/{id}" strings by hand.
// Reference: GenAI see prompt (P3) in report
package com.example.reellog.ui.navigation

import kotlinx.serialization.Serializable

/** Diary tab: watched films. The start destination. */
@Serializable
data object DiaryRoute

/** Watchlist tab: films to watch. */
@Serializable
data object WatchlistRoute

/**
 * Add/Edit Film form. One screen covers four cases:
 *  - add a watched film:      filmId = null, watchlistMode = false
 *  - add to the watchlist:    filmId = null, watchlistMode = true
 *  - edit an existing film:   filmId = id
 *  - mark a watchlist film as watched: filmId = id, markAsWatched = true
 */
@Serializable
data class AddEditRoute(
    val filmId: Int? = null,
    val watchlistMode: Boolean = false,
    val markAsWatched: Boolean = false
)

/** Film Detail for one film. */
@Serializable
data class DetailRoute(val filmId: Int)
