// FilmViewModel.kt
// Holds the state for:
//  - the film lists (P4) and the random watchlist pick for shake / "Pick for me" (P9)
//  - the Add/Edit form with INSERT and UPDATE (P5; TMDB pre-fill P8, film choice P8a)
//  - Film Detail with DELETE (P6), and Undo after swipe-to-delete (P7)
// It turns the repository's Room Flows into StateFlows the screens collect.
// A ViewModel survives rotation, so lists aren't reloaded and typed form input isn't lost.
// Data flow: Room Flow -> FilmRepository -> FilmViewModel (StateFlow) -> Screen; events go the other way.
// Reference: GenAI see prompt (P4, P5, P6, P7, P8, P8a, P9) in report
package com.example.reellog.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.reellog.ReelLogApp
import com.example.reellog.data.local.Film
import com.example.reellog.data.remote.TmdbMovieDto
import com.example.reellog.data.repository.FilmRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What a list screen needs to draw itself.
 * isLoading is true only until Room delivers the first result, so the empty-state message
 * doesn't flash up for a moment before the films load.
 */
data class FilmListUiState(
    val films: List<Film> = emptyList(),
    val isLoading: Boolean = true
)

/**
 * What the Detail screen needs.
 * film is null while loading, or once the film has been deleted.
 * isDeleted becomes true after a DELETE, which tells the screen to go back.
 */
data class FilmDetailUiState(
    val film: Film? = null,
    val isLoading: Boolean = true,
    val isDeleted: Boolean = false
)

class FilmViewModel(private val repository: FilmRepository) : ViewModel() {

    /** Watched films for the Diary, newest first. */
    val diaryState: StateFlow<FilmListUiState> = repository.getDiary().toListState()

    /** Films to watch, most recently added first. */
    val watchlistState: StateFlow<FilmListUiState> = repository.getWatchlist().toListState()

    /**
     * Converts a Room Flow into a StateFlow owned by this ViewModel.
     *  - stateIn(viewModelScope, …): the flow runs in the ViewModel's scope and is cancelled
     *    automatically when the ViewModel is cleared.
     *  - WhileSubscribed(5_000): the database query stops 5 s after the screen stops collecting
     *    (e.g. app in background), but survives the brief gap during rotation.
     *  - FilmListUiState() is the initial value (isLoading = true) until Room emits.
     */
    private fun Flow<List<Film>>.toListState(): StateFlow<FilmListUiState> =
        map { films -> FilmListUiState(films = films, isLoading = false) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = FilmListUiState()
            )

    /**
     * Shake / "Pick for me" (P9): a random film from the watchlist currently on screen,
     * or null if the watchlist is empty.
     */
    fun randomWatchlistFilm(): Film? = watchlistState.value.films.randomOrNull()

    // ---------------------------------------------------------------------------------------------
    // Add/Edit form (P5)
    // Each screen gets its own FilmViewModel instance (scoped to its back-stack entry), so the
    // form state below belongs to one Add/Edit screen and survives rotation.
    // ---------------------------------------------------------------------------------------------

    private val _formState = MutableStateFlow<FilmFormState?>(null)

    /** The form's current values; null while an existing film is still loading. */
    val formState: StateFlow<FilmFormState?> = _formState.asStateFlow()

    /** The form as it was when opened, to detect unsaved changes. */
    private var initialForm: FilmFormState? = null

    /** The database row being edited; null when adding a new film. */
    private var editingFilm: Film? = null

    private var isSaving = false

    /**
     * Sets up the form from the route's arguments. The screen calls this every time it starts,
     * so the check at the top stops a rotation from wiping what the user has typed.
     */
    fun startForm(filmId: Int?, watchlistMode: Boolean, markAsWatched: Boolean) {
        if (_formState.value != null) return

        if (filmId == null) {
            showForm(FilmFormState(isWatchlistMode = watchlistMode))
            return
        }
        // Edit / mark as watched: read the film once (first() takes the current value of the Flow).
        viewModelScope.launch {
            val film = repository.getFilm(filmId).first() ?: return@launch
            editingFilm = film
            showForm(FilmFormState.fromFilm(film, markAsWatched))
        }
    }

    private fun showForm(form: FilmFormState) {
        initialForm = form
        _formState.value = form
    }

    /** Applies one change from the screen, e.g. updateForm { it.copy(title = newTitle) }. */
    fun updateForm(change: (FilmFormState) -> FilmFormState) {
        _formState.update { current -> current?.let(change) }
    }

    /**
     * Pre-fills the form from a TMDB search result (P8): title, year, poster and synopsis.
     * The user's other fields (date, venue, rating, notes) are left as they are.
     */
    fun applySearchResult(result: TmdbMovieDto) {
        updateForm {
            it.copy(
                title = result.title,
                releaseYear = result.releaseYear?.toString() ?: "",
                tmdbId = result.id,
                posterPath = result.posterPath,
                overview = result.overview ?: "",
                isManualEntry = false   // a TMDB film replaces manual entry (P8a)
            )
        }
    }

    /** "Can't find it? Enter manually", or TMDB unreachable: reveal the editable title and year (P8a). */
    fun startManualEntry() {
        updateForm { it.copy(isManualEntry = true) }
    }

    /** "Change film": forget the chosen TMDB film and go back to the search box (P8a). */
    fun clearFilmChoice() {
        updateForm {
            it.copy(title = "", releaseYear = "", tmdbId = null, posterPath = null, overview = "")
        }
    }

    /**
     * True if the user has changed anything since the form opened (used for "Discard changes?").
     * isManualEntry is left out of the comparison: just opening the manual fields isn't a change.
     */
    fun hasUnsavedChanges(form: FilmFormState): Boolean {
        val initial = initialForm ?: return false
        return form.copy(isManualEntry = initial.isManualEntry) != initial
    }

    /** INSERTs a new film or UPDATEs the existing one, then marks the form as saved. */
    fun saveForm() {
        val form = _formState.value ?: return
        if (!form.canSave || isSaving) return   // ignore double taps
        isSaving = true

        viewModelScope.launch {
            val existing = editingFilm
            val film = form.toFilm(existing)
            if (existing == null) repository.insert(film) else repository.update(film)
            _formState.update { it?.copy(isSaved = true) }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Film Detail (P6)
    // ---------------------------------------------------------------------------------------------

    private val _detailState = MutableStateFlow(FilmDetailUiState())

    /** The film shown on the Detail screen, kept up to date while the screen exists. */
    val detailState: StateFlow<FilmDetailUiState> = _detailState.asStateFlow()

    private var detailJob: Job? = null

    /**
     * Starts watching one film. The query keeps running (collect never finishes), so after
     * Edit or "Mark as watched" the Detail screen shows the new values as soon as you come back.
     * The job is cancelled automatically with viewModelScope when the screen is popped.
     */
    fun startDetail(filmId: Int) {
        if (detailJob != null) return   // already watching (e.g. after rotation)
        detailJob = viewModelScope.launch {
            repository.getFilm(filmId).collect { film ->
                _detailState.update { it.copy(film = film, isLoading = false) }
            }
        }
    }

    /** DELETEs the film, then marks it deleted so the Detail screen closes. */
    fun deleteFilm(film: Film) {
        viewModelScope.launch {
            repository.delete(film)
            _detailState.update { it.copy(isDeleted = true) }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Undo after swipe-to-delete (P7)
    // ---------------------------------------------------------------------------------------------

    /**
     * Puts a deleted film back by INSERTing the same object again. Because film.id isn't 0, Room
     * inserts it with its original id, so it's the same row (same date added, notes, etc.).
     */
    fun restoreFilm(film: Film) {
        viewModelScope.launch { repository.insert(film) }
    }

    companion object {
        /**
         * Tells Compose's viewModel() how to build a FilmViewModel, because its constructor needs a
         * repository. The repository comes from the AppContainer held by ReelLogApp (manual DI).
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as ReelLogApp
                FilmViewModel(app.container.filmRepository)
            }
        }
    }
}
