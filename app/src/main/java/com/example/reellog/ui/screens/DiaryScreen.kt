// DiaryScreen.kt
// The Diary tab (start destination): will list the films the user has watched, newest first.
// P3: placeholder only. It has the real top bar and "+" button wired to navigation; the list
// from Room arrives in P4.
// Reference: GenAI see prompt (P3) in report
package com.example.reellog.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
fun DiaryScreen(
    onAddFilm: () -> Unit,
    onFilmClick: (filmId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_diary)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddFilm) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.cd_add_film))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(stringResource(R.string.stub_coming_soon))
            // Temporary (removed in P4): lets the Detail route be tested before real rows exist.
            TextButton(onClick = { onFilmClick(1) }) {
                Text(stringResource(R.string.stub_open_sample_detail))
            }
        }
    }
}
