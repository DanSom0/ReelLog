// AppDatabase.kt
// The Room database. It lists the tables (entities), the schema version, and the type converters,
// and gives access to the DAO. Room generates the implementation (AppDatabase_Impl) at build time.
// Only one instance is created for the whole app; AppContainer builds and holds it.
// Reference: GenAI see prompt (P2) in report
package com.example.reellog.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Film::class],
    version = 1,
    // Writes the schema to app/schemas/ (set in app/build.gradle.kts) so schema changes can be
    // reviewed in git and checked when writing future migrations.
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun filmDao(): FilmDao

    companion object {
        /** Name of the SQLite file stored in the app's private storage. */
        const val DATABASE_NAME = "reellog.db"
    }
}
