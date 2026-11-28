// WatchlistScreen.kt
// The Watchlist tab: a LazyColumn of WATCHLIST films from Room, most recently added first,
// showing poster thumbnail, title (year) and the date added. Tapping a row opens Film Detail;
// "+" opens Add Film in watchlist mode. Shows an empty state when the watchlist is empty.
// P9: shake the phone (or tap "Pick for me") to open a random watchlist film, with haptic feedback.
// The ShakeDetector only runs while this screen is resumed (DisposableEffect + lifecycle observer).
// Empty watchlist -> snackbar "Add films to your watchlist first". No accelerometer -> no shake hint,
// just the "Pick for me" button.
// P11: heading on the title, animateItem() rows, fading empty state, decorative row posters.
// Reference: GenAI see prompt (P4, P8, P9, P11) in report
package com.example.reellog.ui.screens

import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reellog.R
import com.example.reellog.data.local.Film
import com.example.reellog.sensor.ShakeDetector
import com.example.reellog.ui.components.EmptyState
import com.example.reellog.ui.components.PosterImage
import com.example.reellog.ui.components.formatDate
import com.example.reellog.viewmodel.FilmViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in Material 3 1.4
@Composable
fun WatchlistScreen(
    onAddFilm: () -> Unit,
    onFilmClick: (filmId: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilmViewModel = viewModel(factory = FilmViewModel.Factory)
) {
    val uiState by viewModel.watchlistState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current

    /** Shared by shake and "Pick for me": open a random film, or explain why there isn't one. */
    fun pickRandomFilm() {
        val film = viewModel.randomWatchlistFilm()
        if (film != null) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)   // short buzz to confirm the pick
            onFilmClick(film.id)
        } else if (snackbarHostState.currentSnackbarData == null) {     // don't queue one per shake
            scope.launch {
                snackbarHostState.showSnackbar(resources.getString(R.string.watchlist_pick_empty))
            }
        }
    }

    // ----- Shake detection, only while this screen is visible -----
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current   // inside NavHost this is the Watchlist back-stack entry
    // The detector is created once; rememberUpdatedState makes it always call the latest pickRandomFilm.
    val currentPick by rememberUpdatedState(::pickRandomFilm)
    val shakeDetector = remember { ShakeDetector(context) { currentPick() } }

    DisposableEffect(lifecycleOwner, shakeDetector) {
        // Resumed (on screen) -> listen; paused (another screen on top, or app in background) -> stop.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> shakeDetector.start()
                Lifecycle.Event.ON_PAUSE -> shakeDetector.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)   // also replays ON_RESUME if already resumed
        // Leaving the screen entirely (e.g. switching tab): remove the observer and stop the sensor.
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            shakeDetector.stop()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_watchlist), modifier = Modifier.semantics { heading() }) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddFilm) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.cd_add_to_watchlist))
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!uiState.isLoading) {
                AnimatedVisibility(visible = uiState.films.isEmpty(), enter = fadeIn(), exit = fadeOut()) {
                    EmptyState(
                        illustrationRes = R.drawable.ic_empty_watchlist,
                        titleRes = R.string.watchlist_empty_title,
                        messageRes = R.string.watchlist_empty_message
                    )
                }
                if (uiState.films.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        PickBanner(
                            showShakeHint = shakeDetector.isAvailable,
                            onPickForMe = ::pickRandomFilm
                        )
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(uiState.films, key = { it.id }) { film ->
                                Column(modifier = Modifier.animateItem()) {
                                    WatchlistRow(film = film, onClick = { onFilmClick(film.id) })
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Banner above the list: "Shake to pick a film" with a "Pick for me" button.
 * Without an accelerometer, the shake hint is hidden and only the button shows.
 */
@Composable
private fun PickBanner(showShakeHint: Boolean, onPickForMe: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showShakeHint) {
                Text(
                    text = stringResource(R.string.shake_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Box(modifier = Modifier.weight(1f))   // keeps the button on the right
            }
            FilledTonalButton(onClick = onPickForMe) {
                Text(stringResource(R.string.action_pick_for_me))
            }
        }
    }
}

/** One watchlist film: poster, "Title (year)" and "Added <date>". */
@Composable
private fun WatchlistRow(film: Film, onClick: () -> Unit) {
    val title = film.releaseYear?.let { stringResource(R.string.title_with_year, film.title, it) } ?: film.title

    ListItem(
        modifier = Modifier.clickable(onClickLabel = stringResource(R.string.action_open_details), onClick = onClick),
        leadingContent = {
            PosterImage(
                posterPath = film.posterPath,
                contentDescription = null,   // decorative here: the title is read from the headline
                modifier = Modifier.size(width = 48.dp, height = 72.dp)
            )
        },
        headlineContent = { Text(title) },
        supportingContent = { Text(stringResource(R.string.watchlist_date_added, formatDate(film.dateAdded))) }
    )
}
