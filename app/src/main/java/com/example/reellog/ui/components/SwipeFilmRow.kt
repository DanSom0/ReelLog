// SwipeFilmRow.kt
// Wraps a list row so it can be swiped left (end to start) to delete it.
// As the row slides, the red background fades in and the bin icon grows, so it's clear what will happen.
// The screen that uses it shows the Undo snackbar (see DiaryScreen).
// Accessibility: swiping isn't possible with TalkBack, so the row also gets a "Delete" custom action
// (TalkBack's actions menu) that does the same thing.
// Reference: GenAI see prompt (P7) in report
package com.example.reellog.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.reellog.R

@Composable
fun SwipeFilmRow(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState()
    val deleteLabel = stringResource(R.string.action_delete)

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.semantics {
            customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
        },
        enableDismissFromStartToEnd = false,   // only "swipe left"
        enableDismissFromEndToStart = true,
        // Called once the row has been swiped past the threshold and released.
        onDismiss = { onDelete() },
        backgroundContent = { DeleteBackground(dismissState) }
    ) {
        content()
    }
}

/** The red "delete" area revealed behind the row while it's being swiped. */
@Composable
private fun DeleteBackground(state: SwipeToDismissBoxState) {
    // targetValue becomes EndToStart once the swipe is far enough that releasing will delete.
    val willDelete = state.targetValue == SwipeToDismissBoxValue.EndToStart

    // animate*AsState smoothly moves between the two values instead of jumping.
    val color by animateColorAsState(
        targetValue = if (willDelete) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        label = "swipe background colour"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (willDelete) 1.25f else 0.8f,
        label = "swipe icon scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_delete),
            contentDescription = null, // decorative: the custom action above is what TalkBack uses
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.scale(iconScale)
        )
    }
}
