// AddEditFilmScreen.kt
// The Add/Edit Film form (manual entry). One screen handles four cases, chosen by the route:
// add a watched film, add to the watchlist, edit an existing film, or mark a watchlist film as watched.
// Fields: title, release year, and for watched films only: date (DatePickerDialog), "Watched at"
// (ExposedDropdownMenuBox), rating, Rewatch (Switch); then notes.
// Save is enabled only when the form is valid; it INSERTs or UPDATEs via FilmViewModel.
// Back with unsaved changes asks "Discard changes?".
// The form values live in FilmViewModel (survive rotation); this file only draws them and sends changes.
// TMDB search is added above the form in P8; the custom StarRating replaces the slider in P7.
// Reference: GenAI see prompt (P5) in report
package com.example.reellog.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reellog.R
import com.example.reellog.data.local.WatchedAt
import com.example.reellog.ui.components.formatRating
import com.example.reellog.ui.components.formatWatchedDate
import com.example.reellog.ui.components.labelRes
import com.example.reellog.viewmodel.FilmFormState
import com.example.reellog.viewmodel.FilmViewModel
import com.example.reellog.viewmodel.MIN_RELEASE_YEAR
import com.example.reellog.viewmodel.maxReleaseYear
import com.example.reellog.viewmodel.todayUtcMillis
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental in Material 3 1.4
@Composable
fun AddEditFilmScreen(
    filmId: Int?,
    watchlistMode: Boolean,
    markAsWatched: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilmViewModel = viewModel(factory = FilmViewModel.Factory)
) {
    // Set up the form once from the route's arguments (startForm ignores repeat calls after rotation).
    LaunchedEffect(Unit) { viewModel.startForm(filmId, watchlistMode, markAsWatched) }

    val form by viewModel.formState.collectAsStateWithLifecycle()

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
                title = { Text(stringResource(titleRes)) },
                navigationIcon = {
                    IconButton(onClick = requestBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        // form is null only while an existing film is loading from Room (a split second).
        form?.let { current ->
            FilmForm(
                form = current,
                onChange = viewModel::updateForm,
                onSave = viewModel::saveForm,
                modifier = Modifier.padding(innerPadding)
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

/** The scrolling form. Every change is sent to the ViewModel as a copy() of the state. */
@Composable
private fun FilmForm(
    form: FilmFormState,
    onChange: ((FilmFormState) -> FilmFormState) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Only show "Title is required" after the user has typed in the field, not on a fresh form.
    var titleTouched by rememberSaveable { mutableStateOf(false) }
    val showTitleError = titleTouched && !form.isTitleValid

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()                         // keeps fields above the keyboard
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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
            RatingSlider(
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

        Button(
            onClick = onSave,
            enabled = form.canSave,
            modifier = Modifier.fillMaxWidth()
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
 * TEMPORARY (replaced by the custom StarRating in P7): a slider from 0 to 5 in half steps.
 * 0 means "not rated", which keeps Save disabled for watched films.
 */
@Composable
private fun RatingSlider(rating: Float, onRatingChange: (Float) -> Unit) {
    Column {
        val value = if (rating > 0f) formatRating(rating) else stringResource(R.string.rating_not_set)
        Text(
            text = stringResource(R.string.label_rating_value, value),
            style = MaterialTheme.typography.bodyLarge
        )
        Slider(
            value = rating,
            // Round to the nearest 0.5 (e.g. 3.3 -> 3.5).
            onValueChange = { onRatingChange((it * 2).roundToInt() / 2f) },
            valueRange = 0f..5f,
            steps = 9 // 9 stops between the ends -> 0, 0.5, 1, … 5
        )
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
