// DiaryScreen.kt
// The Diary tab (start destination): a LazyColumn of WATCHED films from Room, newest first,
// showing title, date, venue and rating. Tapping a row opens Film Detail; "+" opens Add Film.
// Shows an empty state when there are no watched films.
// The screen only reads state from FilmViewModel and reports clicks upwards; it never touches the database.
// Posters arrive in P8, the star rating in P7 and swipe-to-delete in P7.
// Reference: GenAI see prompt (P4) in report
package com.example.reellog.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reellog.R
import com.example.reellog.data.local.Film
import com.example.reellog.ui.components.EmptyState
import com.example.reellog.ui.components.formatWatchedDate
import com.example.reellog.ui.components.formatRating
import com.example.reellog.ui.components.labelRes
import com.example.reellog.viewmodel.FilmViewModel

@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in Material 3 1.4
@Composable
fun DiaryScreen(
    onAddFilm: () -> Unit,
    onFilmClick: (filmId: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilmViewModel = viewModel(factory = FilmViewModel.Factory)
) {
    // collectAsStateWithLifecycle stops collecting when the app is in the background (saves work).
    val uiState by viewModel.diaryState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_diary)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddFilm) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.cd_add_film))
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                // Until Room's first result arrives, draw nothing (avoids an empty-state flash).
                uiState.isLoading -> Unit
                uiState.films.isEmpty() -> EmptyState(
                    illustrationRes = R.drawable.ic_empty_diary,
                    titleRes = R.string.diary_empty_title,
                    messageRes = R.string.diary_empty_message
                )
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // key = id lets Compose keep track of each row when the list changes.
                    items(uiState.films, key = { it.id }) { film ->
                        DiaryRow(film = film, onClick = { onFilmClick(film.id) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** One watched film: title, "date · venue" underneath, and the rating on the right. */
@Composable
private fun DiaryRow(film: Film, onClick: () -> Unit) {
    val date = film.watchedDate?.let { formatWatchedDate(it) }
    val venue = film.watchedAt?.let { stringResource(it.labelRes()) }
    // Joins whichever of date and venue are present.
    val details = when {
        date != null && venue != null -> stringResource(R.string.diary_date_venue, date, venue)
        else -> date ?: venue
    }

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(film.title) },
        supportingContent = details?.let { { Text(it) } },
        trailingContent = film.rating?.let { rating ->
            { Text(stringResource(R.string.rating_value, formatRating(rating))) }
        }
    )
}
