// Converters.kt
// Room TypeConverters. SQLite can only store numbers, text and blobs, so these functions tell
// Room how to turn the FilmStatus and WatchedAt enums into text when writing a row, and back
// into enums when reading. The enum's name is stored (e.g. "WATCHED"), which is easy to read
// in Android Studio's Database Inspector and doesn't break if the enum's order changes.
// Reference: GenAI see prompt (P2) in report
package com.example.reellog.data.local

import androidx.room.TypeConverter

class Converters {

    @TypeConverter
    fun fromFilmStatus(status: FilmStatus): String = status.name

    @TypeConverter
    fun toFilmStatus(value: String): FilmStatus = FilmStatus.valueOf(value)

    // WatchedAt is nullable (watchlist films have no venue), so null maps to null.
    @TypeConverter
    fun fromWatchedAt(watchedAt: WatchedAt?): String? = watchedAt?.name

    @TypeConverter
    fun toWatchedAt(value: String?): WatchedAt? = value?.let { WatchedAt.valueOf(it) }
}
