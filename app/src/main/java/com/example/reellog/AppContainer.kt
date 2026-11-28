// AppContainer.kt
// Manual dependency injection. This class creates the app's long-lived objects once and hands
// them out, so nothing else has to know how to build them:
//   AppDatabase -> FilmDao -> FilmRepository
// In P8 the Retrofit/TMDB client is added here too.
// It is created once by ReelLogApp (the Application class), so it lives as long as the app.
// Reference: GenAI see prompt (P2) in report
package com.example.reellog

import android.content.Context
import androidx.room.Room
import com.example.reellog.data.local.AppDatabase
import com.example.reellog.data.repository.FilmRepository

class AppContainer(context: Context) {

    // applicationContext (not an Activity) so the database never holds on to a destroyed screen.
    private val appContext = context.applicationContext

    // "by lazy" builds the database the first time it is needed, not at app start-up.
    private val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .build()
    }

    /** The one FilmRepository shared by every ViewModel. */
    val filmRepository: FilmRepository by lazy {
        FilmRepository(database.filmDao())
    }
}
