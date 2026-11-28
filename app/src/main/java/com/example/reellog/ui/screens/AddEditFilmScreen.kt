// AddEditFilmScreen.kt
// The Add/Edit Film form. One screen handles four cases, chosen by the route:
// add a watched film, add to the watchlist, edit an existing film, or mark a watchlist film as watched.
// Layout (P8a):
//  - Adding: at first only the TMDB search box. Picking a result shows a read-only film card (poster,
//    title, year, synopsis) with "Change film". "Can't find it? Enter manually" (or TMDB being unreachable)
//    reveals editable title, year and synopsis fields instead: the offline fallback.
//  - Editing / marking as watched: the read-only card if the film came from TMDB, otherwise the manual fields.
//  - Personal fields appear once there's a film: for watched films date (DatePickerDialog), "Watched at"
//    (ExposedDropdownMenuBox), rating (custom StarRating), Rewatch (Switch); then notes.
//  - Save sits in a fixed bottom bar, always visible, enabled only when the form is valid.
// Back with unsaved changes asks "Discard changes?".
// Form state lives in FilmViewModel and search state in SearchViewModel; this file only draws them and sends events.
// P11: title is a heading; manual and personal fields animate in (AnimatedVisibility); search states
// cross-fade (AnimatedContent) and "No films found" / offline messages are announced by TalkBack.
// Reference: GenAI see prompt (P5, P7, P8, P8a, P11) in report
package com.example.reellog.ui.screens

import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reellog.R
import com.example.reellog.data.local.WatchedAt
import com.example.reellog.data.remote.TmdbMovieDto
import com.example.reellog.ui.components.PosterImage
import com.example.reellog.ui.components.StarRating
import com.example.reellog.ui.components.formatRating
import com.example.reellog.ui.components.formatWatchedDate
import com.example.reellog.ui.components.labelRes
import com.example.reellog.viewmodel.FilmFormState
import com.example.reellog.viewmodel.FilmViewModel
import com.example.reellog.viewmodel.MIN_RELEASE_YEAR
import com.example.reellog.viewmodel.SearchUiState
import com.example.reellog.viewmodel.SearchViewModel
import com.example.reellog.viewmodel.maxReleaseYear
import com.example.reellog.viewmodel.todayUtcMillis

@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in Material 3 1.4
@Composable
fun AddEditFilmScreen(
    filmId: Int?,
    watchlistMode: Boolean,
    markAsWatched: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilmViewModel = viewModel(factory = FilmViewModel.Factory),
    searchViewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory)
) {
    // Set up the form once from the route's arguments (startForm ignores repeat calls after rotation).
    LaunchedEffect(Unit) { viewModel.startForm(filmId, watchlistMode, markAsWatched) }

    val form by viewModel.formState.collectAsStateWithLifecycle()
    val searchQuery by searchViewModel.query.collectAsStateWithLifecycle()
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()

    // Offline fallback: if TMDB can't be reached, open the manual fields automatically (P8a).
    LaunchedEffect(searchState) {
        if (searchState is SearchUiState.Error) viewModel.startManualEntry()
    }

    // After a successful save, leave the screen.
    LaunchedEffect(form?.isSaved) {
        if (form?.isSaved == true) onBack()
    }

    // rememberSaveable keeps the dialog open across rotation.
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val hasUnsavedChanges = form?.let { viewModel.hasUnsavedChanges(it) } == true

    // Back (top bar arrow or system back) asks first if there are unsaved changes.
    val requestBack = { if (hasUnsavedChanges) showDiscardDialog = true else onBack() }
    BackHandler(enabled = hasUnsavedChanges) { showDiscardDialog = true }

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
                title = { Text(stringResource(titleRes), modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = requestBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        },
        // Save is fixed at the bottom so it's always visible, however long the form is (P8a).
        bottomBar = {
            form?.let { current -> SaveBar(enabled = current.canSave, onSave = viewModel::saveForm) }
        }
    ) { innerPadding ->
        // form is null only while an existing film is loading from Room (a split second).
        form?.let { current ->
            val isAdding = filmId == null
            FilmForm(
                form = current,
                onChange = viewModel::updateForm,
                modifier = Modifier.padding(innerPadding),
                // Search and "Change film" are only offered when adding a new film.
                searchSection = if (isAdding) {
                    {
                        TmdbSearchSection(
                            query = searchQuery,
                            state = searchState,
                            showManualEntryButton = !current.isManualEntry,
                            onQueryChange = searchViewModel::onQueryChange,
                            onResultClick = { result ->
                                viewModel.applySearchResult(result)
                                searchViewModel.clear()
                            },
                            onEnterManually = viewModel::startManualEntry
                        )
                    }
                } else null,
                onChangeFilm = if (isAdding) viewModel::clearFilmChoice else null
            )
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_message)) },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onBack() }) {
                    Text(stringResource(R.string.action_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.action_keep_editing))
                }
            }
        )
    }
}

/**
 * The scrolling form. Every change is sent to the ViewModel as a copy() of the state.
 * Top part: the read-only film card (TMDB film), or the search box and/or manual fields.
 * Bottom part: the personal fields, shown once there's a film.
 */
@Composable
private fun FilmForm(
    form: FilmFormState,
    onChange: ((FilmFormState) -> FilmFormState) -> Unit,
    modifier: Modifier = Modifier,
    searchSection: (@Composable () -> Unit)? = null,
    onChangeFilm: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (form.tmdbId != null) {
            // A TMDB film: title, year and synopsis come from TMDB and can't be edited.
            FilmCard(form = form, onChangeFilm = onChangeFilm)
        } else {
            searchSection?.invoke()
            AnimatedVisibility(visible = form.isManualEntry) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    ManualFilmFields(form = form, onChange = onChange)
                }
            }
        }

        // Personal fields slide in once there's a film (P11: AnimatedVisibility).
        AnimatedVisibility(visible = form.hasFilm) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Watched-only fields are hidden in watchlist mode.
                if (!form.isWatchlistMode) {
                    WatchedDateField(
                        dateMillis = form.watchedDate,
                        onDateChange = { date -> onChange { it.copy(watchedDate = date) } }
                    )
                    VenueDropdown(
                        selected = form.watchedAt,
                        onSelect = { venue -> onChange { it.copy(watchedAt = venue) } }
                    )
                    RatingInput(
                        rating = form.rating,
                        onRatingChange = { rating -> onChange { it.copy(rating = rating) } }
                    )
                    RewatchSwitch(
                        checked = form.isRewatch,
                        onCheckedChange = { checked -> onChange { it.copy(isRewatch = checked) } }
                    )
                }

                OutlinedTextField(
                    value = form.notes,
                    onValueChange = { text -> onChange { it.copy(notes = text) } },
                    label = { Text(stringResource(R.string.label_notes)) },
                    minLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Read-only card for a TMDB film: poster, title, year and synopsis, plus "Change film" when adding. */
@Composable
private fun FilmCard(form: FilmFormState, onChangeFilm: (() -> Unit)?) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PosterImage(
                    posterPath = form.posterPath,
                    contentDescription = null,   // decorative: the title is right next to it
                    modifier = Modifier.width(96.dp).aspectRatio(2f / 3f)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(form.title, style = MaterialTheme.typography.titleLarge)
                    if (form.releaseYear.isNotBlank()) {
                        Text(
                            form.releaseYear,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (form.overview.isNotBlank()) {
                Text(form.overview, style = MaterialTheme.typography.bodyMedium)
            }
            if (onChangeFilm != null) {
                TextButton(onClick = onChangeFilm, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.action_change_film))
                }
            }
        }
    }
}

/** Editable title, year and synopsis for a film that isn't from TMDB (manual entry / offline fallback). */
@Composable
private fun ManualFilmFields(form: FilmFormState, onChange: ((FilmFormState) -> FilmFormState) -> Unit) {
    // Only show "Title is required" after the user has typed in the field, not when it first appears.
    var titleTouched by rememberSaveable { mutableStateOf(false) }
    val showTitleError = titleTouched && !form.isTitleValid

    OutlinedTextField(
        value = form.title,
        onValueChange = { text -> titleTouched = true; onChange { it.copy(title = text) } },
        label = { Text(stringResource(R.string.label_title)) },
        isError = showTitleError,
        supportingText = if (showTitleError) {
            { Text(stringResource(R.string.error_title_required)) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = form.releaseYear,
        // Accept digits only, at most 4.
        onValueChange = { text ->
            if (text.length <= 4 && text.all { it.isDigit() }) onChange { it.copy(releaseYear = text) }
        },
        label = { Text(stringResource(R.string.label_release_year)) },
        isError = !form.isYearValid,
        supportingText = if (!form.isYearValid) {
            { Text(stringResource(R.string.error_year_invalid, MIN_RELEASE_YEAR, maxReleaseYear)) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
        value = form.overview,
        onValueChange = { text -> onChange { it.copy(overview = text) } },
        label = { Text(stringResource(R.string.label_overview)) },
        minLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Fixed bottom bar with the Save button (Scaffold bottomBar).
 * imePadding lifts it above the on-screen keyboard so Save stays reachable while typing.
 */
@Composable
private fun SaveBar(enabled: Boolean, onSave: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
        Button(
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier
                .imePadding()
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(stringResource(R.string.action_save))
        }
    }
}

/** Read-only date field; the calendar button opens a DatePickerDialog (today by default, no future dates). */
@OptIn(ExperimentalMaterial3Api::class) // DatePicker APIs are experimental in Material 3 1.4
@Composable
private fun WatchedDateField(dateMillis: Long, onDateChange: (Long) -> Unit) {
    var showPicker by rememberSaveable { mutableStateOf(false) }

    OutlinedTextField(
        value = formatWatchedDate(dateMillis),
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(R.string.label_watched_date)) },
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Icon(painterResource(R.drawable.ic_calendar), contentDescription = stringResource(R.string.cd_choose_date))
            }
        },
        modifier = Modifier.fillMaxWidth()
    )

    if (showPicker) {
        val today = todayUtcMillis()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = dateMillis,
            // You can't have watched a film in the future.
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let(onDateChange)
                    showPicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** "Watched at" dropdown: Cinema / Home / Streaming. */
@OptIn(ExperimentalMaterial3Api::class) // ExposedDropdownMenuBox is experimental in Material 3 1.4
@Composable
private fun VenueDropdown(selected: WatchedAt?, onSelect: (WatchedAt) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.let { stringResource(it.labelRes()) } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.label_watched_at)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            // menuAnchor links the text field to the menu; PrimaryNotEditable = tap opens the menu, no typing.
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            WatchedAt.entries.forEach { venue ->
                DropdownMenuItem(
                    text = { Text(stringResource(venue.labelRes())) },
                    onClick = { onSelect(venue); expanded = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

/**
 * Rating input: a "Rating: 3.5" label above the custom StarRating (tap or drag, half stars).
 * 0 means "not rated", which keeps Save disabled for watched films.
 */
@Composable
private fun RatingInput(rating: Float, onRatingChange: (Float) -> Unit) {
    Column {
        val value = if (rating > 0f) formatRating(rating) else stringResource(R.string.rating_not_set)
        Text(
            text = stringResource(R.string.label_rating_value, value),
            style = MaterialTheme.typography.bodyLarge
        )
        StarRating(rating = rating, onRatingChange = onRatingChange)
        if (rating == 0f) {
            Text(
                text = stringResource(R.string.error_rating_required),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** "Rewatch" label + Switch. The whole row is tappable, and TalkBack reads it as one switch. */
@Composable
private fun RewatchSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.label_rewatch), modifier = Modifier.weight(1f))
        // onCheckedChange = null: the Row handles the tap, so the Switch is display-only.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Most results to show; the first few are almost always the film the user means. */
private const val MAX_SEARCH_RESULTS = 8

/**
 * TMDB search box plus whatever the search state says to show underneath:
 * nothing (Idle), a progress bar (Loading), result rows (Success), "No films found" (Empty),
 * or the offline message (Error). Underneath: "Can't find it? Enter manually", which reveals the
 * editable fields (hidden once they're showing).
 */
@Composable
private fun TmdbSearchSection(
    query: String,
    state: SearchUiState,
    showManualEntryButton: Boolean,
    onQueryChange: (String) -> Unit,
    onResultClick: (TmdbMovieDto) -> Unit,
    onEnterManually: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(stringResource(R.string.label_search_tmdb)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            singleLine = true,
            // The keyboard's search key just hides the keyboard; searching already happens as you type.
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth()
        )

        // AnimatedContent cross-fades between search states and animates the height change (P11).
        // contentKey = the state's type, so new results while typing update in place instead of re-fading.
        AnimatedContent(targetState = state, contentKey = { it::class }, label = "search state") { current ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (current) {
                    SearchUiState.Idle -> Unit
                    SearchUiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    // liveRegion: TalkBack announces these messages when they appear, without moving focus.
                    SearchUiState.Empty -> Text(
                        text = stringResource(R.string.search_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    SearchUiState.Error -> Text(
                        text = stringResource(R.string.search_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    is SearchUiState.Success -> current.results.take(MAX_SEARCH_RESULTS).forEach { result ->
                        SearchResultRow(
                            result = result,
                            onClick = {
                                focusManager.clearFocus()   // hide the keyboard
                                onResultClick(result)
                            }
                        )
                    }
                }
            }
        }

        if (showManualEntryButton) {
            TextButton(onClick = onEnterManually) {
                Text(stringResource(R.string.action_enter_manually))
            }
        }
    }
}

/** One TMDB result: small poster, title and year. Tapping it pre-fills the form. */
@Composable
private fun SearchResultRow(result: TmdbMovieDto, onClick: () -> Unit) {
    ListItem(
        // TalkBack: "Dune, 2021, Double-tap to choose this film" (P11)
        modifier = Modifier.clickable(onClickLabel = stringResource(R.string.action_choose_film), onClick = onClick),
        leadingContent = {
            PosterImage(
                posterPath = result.posterPath,
                contentDescription = null,   // decorative: the title is read from the headline
                modifier = Modifier.size(width = 40.dp, height = 60.dp)
            )
        },
        headlineContent = { Text(result.title) },
        supportingContent = result.releaseYear?.let { year -> { Text(year.toString()) } }
    )
}
