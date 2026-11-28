// AddEditFilmScreen.kt
// The Add/Edit Film form. One screen handles four cases, chosen by the route's arguments:
// add a watched film, add to the watchlist, edit an existing film, or mark a watchlist film as watched.
// P3: placeholder only. It shows the correct title for the case and a working Back button;
// the form, validation and saving arrive in P5.
// Reference: GenAI see prompt (P3) in report
package com.example.reellog.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.reellog.R

@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in Material 3 1.4
@Composable
fun AddEditFilmScreen(
    filmId: Int?,
    watchlistMode: Boolean,
    markAsWatched: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Pick the title from the route's arguments.
    val titleRes = when {
        markAsWatched -> R.string.title_mark_watched
        filmId != null -> R.string.title_edit_film
        watchlistMode -> R.string.title_add_to_watchlist
        else -> R.string.title_add_film
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(titleRes)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.stub_coming_soon))
        }
    }
}
