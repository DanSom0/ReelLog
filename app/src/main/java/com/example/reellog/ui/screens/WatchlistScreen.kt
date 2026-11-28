// WatchlistScreen.kt
// The Watchlist tab: will list films the user wants to watch, with "Shake to pick a film".
// P3: placeholder only. It has the real top bar and "+" button (opens Add Film in watchlist mode);
// the list arrives in P4 and shake-to-pick in P9.
// Reference: GenAI see prompt (P3) in report
package com.example.reellog.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
fun WatchlistScreen(
    onAddFilm: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onFilmClick: (filmId: Int) -> Unit, // used from P4 (list rows)
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_watchlist)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddFilm) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.cd_add_to_watchlist))
            }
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
