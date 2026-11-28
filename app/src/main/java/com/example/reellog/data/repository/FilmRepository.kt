// FilmRepository.kt
// The single source of truth for film data. ViewModels talk only to this class, never to the
// DAO or the network directly. That keeps the screens and ViewModels unaware of where data
// comes from (Room on the phone, or TMDB online), and gives one place to change it.
// Data flow: Room Flow -> FilmRepository -> ViewModel StateFlow -> Screen.
// Reference: GenAI see prompt (P2, P8) in report
package com.example.reellog.data.repository

import com.example.reellog.data.local.Film
import com.example.reellog.data.local.FilmDao
import com.example.reellog.data.local.FilmStatus
import com.example.reellog.data.remote.TmdbApi
import com.example.reellog.data.remote.TmdbMovieDto
import kotlinx.coroutines.flow.Flow

class FilmRepository(
    private val filmDao: FilmDao,
    private val tmdbApi: TmdbApi
) {

    // ----- Local database (Room) -----

    /** Watched films for the Diary, newest watch first. */
    fun getDiary(): Flow<List<Film>> = filmDao.getByStatus(FilmStatus.WATCHED)

    /** Films to watch, most recently added first. */
    fun getWatchlist(): Flow<List<Film>> = filmDao.getByStatus(FilmStatus.WATCHLIST)

    /** One film for the Detail and Edit screens; emits null if it has been deleted. */
    fun getFilm(id: Int): Flow<Film?> = filmDao.getById(id)

    /** Saves a new film and returns its generated id. Also used by Undo to re-insert a deleted row. */
    suspend fun insert(film: Film): Long = filmDao.insert(film)

    /** Saves changes to an existing film (edit, or "Mark as watched"). */
    suspend fun update(film: Film) = filmDao.update(film)

    /** Removes a film. */
    suspend fun delete(film: Film) = filmDao.delete(film)

    // ----- Network (TMDB, P8) -----

    /**
     * Searches TMDB by title. Throws if there's no internet or TMDB returns an error;
     * SearchViewModel catches that and shows the offline message.
     */
    suspend fun searchTmdb(query: String): List<TmdbMovieDto> =
        tmdbApi.searchMovies(query).results
}
