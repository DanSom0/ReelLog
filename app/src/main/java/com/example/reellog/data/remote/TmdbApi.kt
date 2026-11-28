// TmdbApi.kt
// The Retrofit interface for The Movie Database (TMDB). Retrofit generates the code that makes the
// HTTP request; this file only describes the endpoint.
// Also holds the TMDB URLs and the OkHttp interceptor that adds the API key to every request, so the
// key never appears in screen or ViewModel code. The key comes from BuildConfig (local.properties).
// Reference: GenAI see prompt (P8) in report
package com.example.reellog.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.http.GET
import retrofit2.http.Query

/** Base URL for API calls. Retrofit requires it to end with "/". */
const val TMDB_BASE_URL = "https://api.themoviedb.org/"

/** Poster images: this prefix + a poster_path like "/abc123.jpg". w342 = 342 px wide. */
const val TMDB_POSTER_BASE_URL = "https://image.tmdb.org/t/p/w342"

interface TmdbApi {

    /**
     * GET https://api.themoviedb.org/3/search/movie?query=…
     * suspend: called from a coroutine, and Retrofit runs the request off the main thread.
     * Throws IOException (no internet) or HttpException (e.g. 401 bad key) on failure.
     */
    @GET("3/search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbSearchResponse
}

/**
 * Adds the TMDB credentials to every request.
 * TMDB gives two kinds of key. The long "API Read Access Token" (it starts with "eyJ") goes in an
 * Authorization header; the short v3 "API Key" goes in an api_key query parameter. Either works.
 */
class TmdbAuthInterceptor(private val apiKey: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val request = if (apiKey.startsWith("eyJ")) {
            original.newBuilder().header("Authorization", "Bearer $apiKey").build()
        } else {
            val url = original.url.newBuilder().addQueryParameter("api_key", apiKey).build()
            original.newBuilder().url(url).build()
        }
        return chain.proceed(request)
    }
}
