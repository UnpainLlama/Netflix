package com.unpainllama.netflix.navigation

import android.net.Uri

/**
 * Route identifiers shared by navigation graphs and feature entry points.
 * Dynamic path segments are URI-encoded before being added to a route.
 */
object AppRoutes {
    const val PROFILES = "profiles"
    const val PROFILE_LOADING = "profile-loading/{profileId}"

    const val HOME = "home"
    const val SEARCH = "search"
    const val MY_NETFLIX = "my-netflix"

    const val HOLIDAYS = "holidays"
    const val SHOWS = "shows"
    const val MOVIES = "movies"
    const val SETTINGS = "settings"

    const val MOVIE_DETAILS = "movie-details/{mediaId}"
    const val TV_DETAILS = "tv-details/{mediaId}"
    const val MEDIA_ID_ARGUMENT = "mediaId"
    const val PROFILE_ID_ARGUMENT = "profileId"

    fun profileLoading(profileId: String): String =
        "profile-loading/${Uri.encode(profileId)}"

    fun movieDetails(mediaId: String): String =
        "movie-details/${Uri.encode(mediaId)}"

    fun tvDetails(mediaId: String): String =
        "tv-details/${Uri.encode(mediaId)}"
}
