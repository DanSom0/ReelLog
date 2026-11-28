// SearchViewModel.kt
// State for the TMDB search box on the Add/Edit screen.
//  - Debounce: each keystroke cancels the previous search job and starts a new one that waits 400 ms
//    first, so TMDB is only called once the user pauses typing (not once per letter).
//  - The result is a sealed SearchUiState: Idle / Loading / Success / Empty / Error.
//  - Error covers "no internet" and TMDB errors (e.g. a bad API key). The screen then shows
//    "Can't reach TMDB: enter details manually", and the form keeps working offline.
// Reference: GenAI see prompt (P8) in report
package com.example.reellog.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.reellog.ReelLogApp
import com.example.reellog.data.remote.TmdbMovieDto
import com.example.reellog.data.repository.FilmRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** How long to wait after the last keystroke before searching. */
private const val DEBOUNCE_MILLIS = 500L

/** Searches shorter than this aren't sent (one letter matches far too much). */
private const val MIN_QUERY_LENGTH = 2

/** Every state the search area can be in. "sealed" means the screen's when() must handle all of them. */
sealed interface SearchUiState {
    data object Idle : SearchUiState                                     // nothing typed yet
    data object Loading : SearchUiState                                  // waiting for TMDB
    data class Success(val results: List<TmdbMovieDto>) : SearchUiState  // at least one film found
    data object Empty : SearchUiState                                    // TMDB answered, no matches
    data object Error : SearchUiState                                    // offline or TMDB error
}

class SearchViewModel(private val repository: FilmRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    /** The text in the search box. */
    val query: StateFlow<String> = _query.asStateFlow()

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    /** Called on every keystroke. */
    fun onQueryChange(text: String) {
        _query.value = text
        searchJob?.cancel()   // stop the previous wait (or request) - this is the debounce

        val trimmed = text.trim()
        if (trimmed.length < MIN_QUERY_LENGTH) {
            _uiState.value = SearchUiState.Idle
            return
        }

        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)            // if another key is pressed during this, we're cancelled here
            _uiState.value = SearchUiState.Loading
            _uiState.value = try {
                val results = repository.searchTmdb(trimmed)
                if (results.isEmpty()) SearchUiState.Empty else SearchUiState.Success(results)
            } catch (e: IOException) {
                SearchUiState.Error           // no internet, DNS failure, timeout
            } catch (e: HttpException) {
                SearchUiState.Error           // TMDB replied with an error code, e.g. 401 invalid key
            } catch (e: SerializationException) {
                SearchUiState.Error           // unexpected response format
            }
            // Only these exceptions are caught. A CancellationException (from searchJob.cancel())
            // must not be caught, so the coroutine can stop properly.
        }
    }

    /** Clears the box and results, e.g. after the user picks a film. */
    fun clear() {
        searchJob?.cancel()
        _query.value = ""
        _uiState.value = SearchUiState.Idle
    }

    companion object {
        /** Builds a SearchViewModel with the shared repository from AppContainer (manual DI). */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as ReelLogApp
                SearchViewModel(app.container.filmRepository)
            }
        }
    }
}
