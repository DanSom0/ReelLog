// DiaryScreen.kt
// The Diary tab (start destination): a LazyColumn of WATCHED films from Room, newest first,
// showing poster thumbnail, title, date, venue and star rating. Tapping a row opens Film Detail; "+" opens Add Film.
// Swipe a row left to delete it; a snackbar offers Undo, which re-INSERTs the same row (P7).
// Shows an empty state when there are no watched films.
// The screen only reads state from FilmViewModel and reports events upwards; it never touches the database.
// Posters are loaded with Coil via PosterImage (P8).
// P11: heading on the title, animateItem() rows, fading empty state, decorative row posters.
// Reference: GenAI see prompt (P4, P7, P8, P11) in report
package com.example.reellog.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reellog.R
import com.example.reellog.data.local.Film
import com.example.reellog.ui.components.EmptyState
import com.example.reellog.ui.components.PosterImage
import com.example.reellog.ui.components.StarRating
import com.example.reellog.ui.components.SwipeFilmRow
import com.example.reellog.ui.components.formatWatchedDate
import com.example.reellog.ui.components.labelRes
import com.example.reellog.viewmodel.FilmViewModel
import kotlinx.coroutines.launch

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

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    /**
     * Swipe-to-delete: DELETE straight away, then show a snackbar. showSnackbar() suspends until the
     * snackbar closes and says whether Undo was tapped; if so, the same Film is INSERTed again.
     */
    fun deleteWithUndo(film: Film) {
        viewModel.deleteFilm(film)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.film_deleted, film.title),
                actionLabel = resources.getString(R.string.action_undo),
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restoreFilm(film)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_diary), modifier = Modifier.semantics { heading() }) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddFilm) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.cd_add_film))
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Until Room's first result arrives, draw nothing (avoids an empty-state flash).
            if (!uiState.isLoading) {
                // The empty state fades in when the last film is deleted, and out when one is added (P11).
                AnimatedVisibility(visible = uiState.films.isEmpty(), enter = fadeIn(), exit = fadeOut()) {
                    EmptyState(
                        illustrationRes = R.drawable.ic_empty_diary,
                        titleRes = R.string.diary_empty_title,
                        messageRes = R.string.diary_empty_message
                    )
                }
                if (uiState.films.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        // key = id lets Compose keep track of each row when the list changes.
                        items(uiState.films, key = { it.id }) { film ->
                            // animateItem(): rows fade in/out and slide into place on insert, delete and Undo (P11).
                            Column(modifier = Modifier.animateItem()) {
                                SwipeFilmRow(onDelete = { deleteWithUndo(film) }) {
                                    DiaryRow(film = film, onClick = { onFilmClick(film.id) })
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One watched film: poster, title, "date · venue" underneath, and the rating on the right. */
@Composable
private fun DiaryRow(film: Film, onClick: () -> Unit) {
    val date = film.watchedDate?.let { formatWatchedDate(it) }
    val venue = film.watchedAt?.let { stringResource(it.labelRes()) }
    // Joins whichever of date and venue are present.
    val details = when {
        date != null && venue != null -> stringResource(R.string.diary_date_venue, date, venue)
        else -> date ?: venue
    }

    // clickable merges the row into one TalkBack item ("Dune, 28 Nov 2026 · Cinema, Rating: 4 out of 5"),
    // and onClickLabel makes TalkBack say "Double-tap to open details" (P11).
    ListItem(
        modifier = Modifier.clickable(onClickLabel = stringResource(R.string.action_open_details), onClick = onClick),
        leadingContent = {
            PosterImage(
                posterPath = film.posterPath,
                contentDescription = null,   // decorative here: the title is read from the headline
                modifier = Modifier.size(width = 48.dp, height = 72.dp)
            )
        },
        headlineContent = { Text(film.title) },
        supportingContent = details?.let { { Text(it) } },
        trailingContent = film.rating?.let { rating ->
            { StarRating(rating = rating) } // display mode: small, read-only stars
        }
    )
}
