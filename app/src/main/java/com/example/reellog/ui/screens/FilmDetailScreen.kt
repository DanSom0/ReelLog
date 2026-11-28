// FilmDetailScreen.kt
// Film Detail: one film's large poster, title (year), and for watched films the rating, date, venue and rewatch flag;
// for watchlist films the date added and a "Mark as watched" button. Then synopsis and notes.
// Top bar: Back, Edit, and Delete (asks for confirmation in an AlertDialog, then DELETEs and goes back).
// The film is read live from Room through FilmViewModel, so changes made in Edit show on return.
// The rating is shown with the StarRating component (P7); the poster is loaded with Coil (P8).
// P11: the screen title and film title are headings; the poster's contentDescription is the film title.
// Reference: GenAI see prompt (P6, P7, P8, P11) in report
package com.example.reellog.ui.screens

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reellog.R
import com.example.reellog.data.local.Film
import com.example.reellog.data.local.FilmStatus
import com.example.reellog.ui.components.formatDate
import com.example.reellog.ui.components.PosterImage
import com.example.reellog.ui.components.StarRating
import com.example.reellog.ui.components.formatWatchedDate
import com.example.reellog.ui.components.labelRes
import com.example.reellog.viewmodel.FilmViewModel

@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in Material 3 1.4
@Composable
fun FilmDetailScreen(
    filmId: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onMarkWatched: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilmViewModel = viewModel(factory = FilmViewModel.Factory)
) {
    LaunchedEffect(filmId) { viewModel.startDetail(filmId) }
    val uiState by viewModel.detailState.collectAsStateWithLifecycle()
    val film = uiState.film

    // After the DELETE finishes, go back to the list.
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onBack()
    }

    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_film_detail), modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    // Only offer Edit/Delete once the film has loaded.
                    if (film != null) {
                        IconButton(onClick = onEdit) {
                            Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.action_edit))
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.cd_delete_film))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        // Nothing to draw while loading, or in the moment between DELETE and going back.
        if (film != null) {
            FilmDetails(
                film = film,
                onMarkWatched = onMarkWatched,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showDeleteDialog && film != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_message, film.title)) },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteFilm(film)
                    }
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

/** The scrolling body: title, the status-specific details, then synopsis and notes. */
@Composable
private fun FilmDetails(film: Film, onMarkWatched: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Large poster, centred (a placeholder for films added manually).
        PosterImage(
            posterPath = film.posterPath,
            contentDescription = film.title,   // the main poster image: TalkBack reads the film title
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(180.dp)
                .aspectRatio(2f / 3f)
        )

        Text(
            text = film.releaseYear?.let { stringResource(R.string.title_with_year, film.title, it) } ?: film.title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() }
        )

        if (film.status == FilmStatus.WATCHED) {
            // Display-mode stars; TalkBack reads "Rating: 3.5 out of 5".
            film.rating?.let { StarRating(rating = it, starSize = 28.dp) }
            film.watchedDate?.let { DetailItem(stringResource(R.string.label_watched_date), formatWatchedDate(it)) }
            film.watchedAt?.let { DetailItem(stringResource(R.string.label_watched_at), stringResource(it.labelRes())) }
            if (film.isRewatch) {
                Text(stringResource(R.string.detail_rewatch), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            Text(stringResource(R.string.watchlist_date_added, formatDate(film.dateAdded)), style = MaterialTheme.typography.bodyLarge)
            // Opens Add/Edit pre-filled; saving there UPDATEs the status to WATCHED with rating and date.
            Button(onClick = onMarkWatched, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.title_mark_watched))
            }
        }

        film.overview?.takeIf { it.isNotBlank() }?.let { DetailItem(stringResource(R.string.detail_synopsis), it) }
        film.notes?.takeIf { it.isNotBlank() }?.let { DetailItem(stringResource(R.string.detail_notes), it) }
    }
}

/** A small label above its value, e.g. "Date watched" / "28 November 2026". */
@Composable
private fun DetailItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
