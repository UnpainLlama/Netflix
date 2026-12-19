package com.unpainllama.netflix.home.ui

import androidx.annotation.StringRes
import com.unpainllama.netflix.R

/** Maps stable domain title keys to screenshot-approved Android string resources. */
@StringRes
fun homeRowTitleResource(titleKey: String): Int? = when (titleKey) {
    "home.row.trending.tv.week" -> R.string.home_row_trending_tv_week
    "home.row.popular.tv" -> R.string.home_row_popular_tv
    "home.row.trending.movies.week" -> R.string.home_row_trending_movies_week
    "home.row.trending.all.week" -> R.string.home_row_trending_all_week
    "home.row.quality.movies" -> R.string.home_row_quality_movies
    "home.row.quality.tv" -> R.string.home_row_quality_tv
    "home.row.recent.movies" -> R.string.home_row_recent_movies
    "home.row.recent.tv" -> R.string.home_row_recent_tv
    "home.row.holiday.movies" -> R.string.home_row_holiday_movies
    "home.row.holiday.tv" -> R.string.home_row_holiday_tv
    else -> null
}
