// FilmDao.kt
// Data Access Object for the "films" table. It declares the app's database operations
// (SELECT, INSERT, UPDATE, DELETE); Room generates the implementing class with KSP at build time.
// Read queries return Flow, so Room automatically re-emits a fresh list whenever the table
// changes and the UI updates without manual refreshing.
// Write operations are suspend functions so they run off the main thread inside a coroutine.
// Reference: GenAI see prompt (P2) in report
package com.example.reellog.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FilmDao {

    /**
     * SELECT all films with the given status.
     * Diary (WATCHED) is ordered by the date watched, newest first.
     * Watchlist (WATCHLIST) is ordered by the date added, newest first.
     * The CASE picks which column to sort by; :status is converted to text by Converters.
     */
    @Query(
        """
        SELECT * FROM films
        WHERE status = :status
        ORDER BY CASE WHEN :status = 'WATCHED' THEN watchedDate ELSE dateAdded END DESC
        """
    )
    fun getByStatus(status: FilmStatus): Flow<List<Film>>

    /** SELECT one film by id. Emits null if the film doesn't exist (e.g. after it is deleted). */
    @Query("SELECT * FROM films WHERE id = :id")
    fun getById(id: Int): Flow<Film?>

    /** INSERT a film and return the id SQLite generated for it. */
    @Insert
    suspend fun insert(film: Film): Long

    /** UPDATE the row whose id matches film.id. */
    @Update
    suspend fun update(film: Film)

    /** DELETE the row whose id matches film.id. */
    @Delete
    suspend fun delete(film: Film)
}
