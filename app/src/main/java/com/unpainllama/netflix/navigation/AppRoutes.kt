package com.unpainllama.netflix.navigation

import android.net.Uri

/** Route identifiers and typed builders shared by navigation graphs and feature entry points. */
object AppRoutes {
    const val PROFILES = "profiles"
    const val HOME = "home"
    const val SEARCH = "search"
    const val MY_NETFLIX = "my-netflix"
    const val HOLIDAYS = "holidays"
    const val SHOWS = "shows"
    const val MOVIES = "movies"
    const val SETTINGS = "settings"

    const val MOVIE_DETAILS = "movie-details/{mediaId}?origin={origin}"
    const val TV_DETAILS = "tv-details/{mediaId}?origin={origin}"
    const val MEDIA_ID_ARGUMENT = "mediaId"
    const val ORIGIN_ARGUMENT = "origin"

    fun movieDetails(mediaId: Long, origin: String = HOME): String {
        require(mediaId > 0L) { "TMDB media IDs must be positive." }
        return "movie-details/$mediaId?origin=${Uri.encode(origin)}"
    }

    fun tvDetails(mediaId: Long, origin: String = HOME): String {
        require(mediaId > 0L) { "TMDB media IDs must be positive." }
        return "tv-details/$mediaId?origin=${Uri.encode(origin)}"
    }
}
