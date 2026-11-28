// StarRating.kt
// Custom half-star rating component (the app's extra UI feature).
//  - Input mode (onRatingChange given): five 48dp touch targets; tap or drag across the stars to pick
//    0.5–5 in half steps. Tapping the left half of a star gives x.5, the right half gives a whole number.
//  - Display mode (onRatingChange = null): small, non-interactive stars for lists and Detail.
// Accessibility: TalkBack reads it as one item, "Rating: 3.5 out of 5". In input mode it acts like a
// slider, so TalkBack's adjust gestures (swipe up/down, volume keys) change the rating by half a star.
// Star images are vector drawables (ic_star, ic_star_half, ic_star_outline) made in Vector Asset Studio.
// Reference: GenAI see prompt (P7) in report
package com.example.reellog.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.reellog.R
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val MAX_STARS = 5

/** Size of each star's touch area in input mode: 48dp is the minimum recommended touch target. */
private val TouchTargetSize = 48.dp

@Composable
fun StarRating(
    rating: Float,
    modifier: Modifier = Modifier,
    onRatingChange: ((Float) -> Unit)? = null,
    starSize: Dp = if (onRatingChange != null) 40.dp else 16.dp
) {
    // What TalkBack says, e.g. "Rating: 3.5 out of 5" or "Rating: not rated yet".
    val spoken = if (rating > 0f) {
        stringResource(R.string.rating_spoken, formatRating(rating))
    } else {
        stringResource(R.string.rating_spoken_none)
    }

    if (onRatingChange == null) {
        // Display mode: the stars are one image to TalkBack, described by the sentence above.
        Row(modifier = modifier.clearAndSetSemantics { contentDescription = spoken }) {
            repeat(MAX_STARS) { index -> StarIcon(starIconFor(index, rating), starSize) }
        }
        return
    }

    // rememberUpdatedState: the pointer handlers below are created once, but always call the latest lambda.
    val currentOnChange by rememberUpdatedState(onRatingChange)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Row(
        modifier = modifier
            // Tap: set the rating from where the finger touched.
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnChange(ratingAt(offset.x, size.width.toFloat(), isRtl))
                }
            }
            // Drag: update continuously as the finger slides across the stars.
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    currentOnChange(ratingAt(change.position.x, size.width.toFloat(), isRtl))
                }
            }
            // One adjustable item for TalkBack, like a slider from 0 to 5 in 10 half steps.
            .clearAndSetSemantics {
                stateDescription = spoken
                progressBarRangeInfo = ProgressBarRangeInfo(current = rating, range = 0f..5f, steps = 9)
                setProgress { target ->
                    currentOnChange(roundToHalf(target).coerceIn(0.5f, 5f))
                    true
                }
            }
    ) {
        repeat(MAX_STARS) { index ->
            Box(modifier = Modifier.size(TouchTargetSize), contentAlignment = Alignment.Center) {
                StarIcon(starIconFor(index, rating), starSize)
            }
        }
    }
}

@Composable
private fun StarIcon(@DrawableRes iconRes: Int, size: Dp) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null, // the whole Row is described for TalkBack instead
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(size)
    )
}

/** Full, half or empty star for the star at [index] (0-based). E.g. rating 3.5: ★★★⯪☆. */
@DrawableRes
private fun starIconFor(index: Int, rating: Float): Int {
    val starNumber = index + 1
    return when {
        rating >= starNumber -> R.drawable.ic_star
        rating >= starNumber - 0.5f -> R.drawable.ic_star_half
        else -> R.drawable.ic_star_outline
    }
}

/**
 * Converts a touch position into a rating.
 * x / starWidth = how many stars across the finger is (e.g. 2.3); rounding that UP to the next half
 * gives 2.5, so touching anywhere in the left half of star 3 gives 2.5 and the right half gives 3.
 * Clamped to 0.5–5 so a touch can't produce 0 or more than 5. Mirrored for right-to-left languages.
 */
private fun ratingAt(x: Float, width: Float, isRtl: Boolean): Float {
    val position = if (isRtl) width - x else x
    val starsAcross = position / (width / MAX_STARS)
    return (ceil(starsAcross * 2) / 2f).coerceIn(0.5f, 5f)
}

/** Rounds to the nearest half, e.g. 3.3 -> 3.5. Used for TalkBack's adjust actions. */
private fun roundToHalf(value: Float): Float = (value * 2).roundToInt() / 2f
