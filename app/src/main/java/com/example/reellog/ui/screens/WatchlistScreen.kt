// WatchlistScreen.kt
// The Watchlist tab: a LazyColumn of WATCHLIST films from Room, most recently added first,
// showing poster thumbnail, title (year) and the date added. Tapping a row opens Film Detail; "+" opens
// Add Film in watchlist mode. Shows an empty state when the watchlist is empty.
// The "Shake to pick a film" banner and "Pick for me" button arrive in P9.
// Reference: GenAI see prompt (P4, P8) in report
package com.example.reellog.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reellog.R
import com.example.reellog.data.local.Film
import com.example.reellog.ui.components.EmptyState
import com.example.reellog.ui.components.PosterImage
import com.example.reellog.ui.components.formatDate
import com.example.reellog.viewmodel.FilmViewModel

@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in Material 3 1.4
@Composable
fun WatchlistScreen(
    onAddFilm: () -> Unit,
    onFilmClick: (filmId: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilmViewModel = viewModel(factory = FilmViewModel.Factory)
) {
    val uiState by viewModel.watchlistState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_watchlist)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddFilm) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.cd_add_to_watchlist))
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                uiState.isLoading -> Unit
                uiState.films.isEmpty() -> EmptyState(
                    illustrationRes = R.drawable.ic_empty_watchlist,
                    titleRes = R.string.watchlist_empty_title,
                    messageRes = R.string.watchlist_empty_message
                )
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(uiState.films, key = { it.id }) { film ->
                        WatchlistRow(film = film, onClick = { onFilmClick(film.id) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** One watchlist film: poster, "Title (year)" and "Added <date>". */
@Composable
private fun WatchlistRow(film: Film, onClick: () -> Unit) {
    val title = film.releaseYear?.let { stringResource(R.string.title_with_year, film.title, it) } ?: film.title

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            PosterImage(
                posterPath = film.posterPath,
                title = film.title,
                modifier = Modifier.size(width = 48.dp, height = 72.dp)
            )
        },
        headlineContent = { Text(title) },
        supportingContent = { Text(stringResource(R.string.watchlist_date_added, formatDate(film.dateAdded))) }
    )
}
