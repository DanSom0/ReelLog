// FilmViewModel.kt
// Holds the state for the film lists and (from P5/P6) the create/update/delete actions.
// It turns the repository's Room Flows into StateFlows the screens can collect.
// A ViewModel survives rotation, so the lists aren't reloaded when the screen is recreated.
// Data flow: Room Flow -> FilmRepository -> FilmViewModel (StateFlow) -> Screen.
// Reference: GenAI see prompt (P4) in report
package com.example.reellog.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.reellog.ReelLogApp
import com.example.reellog.data.local.Film
import com.example.reellog.data.repository.FilmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * What a list screen needs to draw itself.
 * isLoading is true only until Room delivers the first result, so the empty-state message
 * doesn't flash up for a moment before the films load.
 */
data class FilmListUiState(
    val films: List<Film> = emptyList(),
    val isLoading: Boolean = true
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
