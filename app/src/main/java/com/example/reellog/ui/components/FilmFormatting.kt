// FilmFormatting.kt
// Small helpers that turn Film data into display text: dates in the user's language,
// ratings as "3.5", and the venue as a translated label. Kept in one place so every screen
// shows these values the same way.
// Reference: GenAI see prompt (P4) in report
package com.example.reellog.ui.components

import androidx.annotation.StringRes
import com.example.reellog.R
import com.example.reellog.data.local.WatchedAt
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Epoch millis -> a medium date for the current locale, e.g. "28 Nov 2026" (English) or the Irish form. */
fun formatDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))

/** 4.0 -> "4", 3.5 -> "3.5", using the locale's decimal separator. */
fun formatRating(rating: Float): String =
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }.format(rating)

/** The string resource for each venue, so it's translated (Cinema / Pictiúrlann, …). */
@StringRes
fun WatchedAt.labelRes(): Int = when (this) {
    WatchedAt.CINEMA -> R.string.venue_cinema
    WatchedAt.HOME -> R.string.venue_home
    WatchedAt.STREAMING -> R.string.venue_streaming
}
