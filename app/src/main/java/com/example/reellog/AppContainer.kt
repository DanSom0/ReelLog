// AppContainer.kt
// Manual dependency injection. This class creates the app's long-lived objects once and hands
// them out, so nothing else has to know how to build them:
//   AppDatabase -> FilmDao ----------------------\
//   OkHttpClient -> Retrofit -> TmdbApi (P8) -----+-> FilmRepository
// It is created once by ReelLogApp (the Application class), so it lives as long as the app.
// Reference: GenAI see prompt (P2, P8) in report
package com.example.reellog

import android.content.Context
import androidx.room.Room
import com.example.reellog.data.local.AppDatabase
import com.example.reellog.data.remote.TMDB_BASE_URL
import com.example.reellog.data.remote.TmdbApi
import com.example.reellog.data.remote.TmdbAuthInterceptor
import com.example.reellog.data.repository.FilmRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AppContainer(context: Context) {

    // applicationContext (not an Activity) so the database never holds on to a destroyed screen.
    private val appContext = context.applicationContext

    // "by lazy" builds each object the first time it is needed, not at app start-up.
    private val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .build()
    }

    /**
     * HTTP client for TMDB. The interceptor adds the API key to each request.
     * No logging interceptor on purpose: it would print the key to Logcat.
     */
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(TmdbAuthInterceptor(BuildConfig.TMDB_API_KEY))
            .build()
    }

    /** ignoreUnknownKeys: TMDB sends many fields we don't declare in TmdbDtos; skip them. */
    private val json = Json { ignoreUnknownKeys = true }

    private val tmdbApi: TmdbApi by lazy {
        Retrofit.Builder()
            .baseUrl(TMDB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TmdbApi::class.java)   // Retrofit generates the implementation of the interface
    }

    /** The one FilmRepository shared by every ViewModel. */
    val filmRepository: FilmRepository by lazy {
        FilmRepository(database.filmDao(), tmdbApi)
    }
}
