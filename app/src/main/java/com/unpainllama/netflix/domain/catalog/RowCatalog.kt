package com.unpainllama.netflix.domain.catalog

import com.unpainllama.netflix.domain.model.MediaType

/**
 * Stable IDs and query recipes for Home. titleKey is a resource key, not visible copy.
 * Optional rows with unresolved keywords/no useful results must be omitted.
 */
data class HomeRowDefinition(
    val id: String,
    val titleKey: String,
    val query: CatalogQuery,
    val optional: Boolean
) {
    init {
        require(id.isNotBlank())
        require(titleKey.isNotBlank())
    }
}

object RowCatalog {
    const val TRENDING_TV_WEEK = "trending-tv-week"
    const val POPULAR_TV = "popular-tv"
    const val TRENDING_MOVIES_WEEK = "trending-movies-week"
    const val TRENDING_ALL_WEEK = "trending-all-week"
    const val QUALITY_MOVIES = "quality-movies"
    const val QUALITY_TV = "quality-tv"
    const val RECENT_MOVIES = "recent-movies"
    const val RECENT_TV = "recent-tv"
    const val HOLIDAY_MOVIES = "holiday-movies"
    const val HOLIDAY_TV = "holiday-tv"

    val definitions: List<HomeRowDefinition> = listOf(
        HomeRowDefinition(
            TRENDING_TV_WEEK, "home.row.trending.tv.week",
            CatalogQuery(CatalogMediaScope.Tv, CatalogSource.TrendingWeek), optional = false
        ),
        HomeRowDefinition(
            POPULAR_TV, "home.row.popular.tv",
            CatalogQuery(CatalogMediaScope.Tv, CatalogSource.Popular), optional = true
        ),
        HomeRowDefinition(
            TRENDING_MOVIES_WEEK, "home.row.trending.movies.week",
            CatalogQuery(CatalogMediaScope.Movie, CatalogSource.TrendingWeek), optional = true
        ),
        HomeRowDefinition(
            TRENDING_ALL_WEEK, "home.row.trending.all.week",
            CatalogQuery(CatalogMediaScope.All, CatalogSource.TrendingWeek), optional = true
        ),
        HomeRowDefinition(
            QUALITY_MOVIES, "home.row.quality.movies",
            CatalogQuery(
                mediaScope = CatalogMediaScope.Movie,
                filters = listOf(CatalogFilter.Quality()),
                sort = CatalogSort.VoteAverageDescending
            ),
            optional = true
        ),
        HomeRowDefinition(
            QUALITY_TV, "home.row.quality.tv",
            CatalogQuery(
                mediaScope = CatalogMediaScope.Tv,
                filters = listOf(CatalogFilter.Quality()),
                sort = CatalogSort.VoteAverageDescending
            ),
            optional = true
        ),
        HomeRowDefinition(
            RECENT_MOVIES, "home.row.recent.movies",
            CatalogQuery(
                mediaScope = CatalogMediaScope.Movie,
                filters = listOf(CatalogFilter.Freshness()),
                sort = CatalogSort.ReleaseDateDescending
            ),
            optional = true
        ),
        HomeRowDefinition(
            RECENT_TV, "home.row.recent.tv",
            CatalogQuery(
                mediaScope = CatalogMediaScope.Tv,
                filters = listOf(CatalogFilter.Freshness()),
                sort = CatalogSort.FirstAirDateDescending
            ),
            optional = true
        ),
        HomeRowDefinition(
            HOLIDAY_MOVIES, "home.row.holiday.movies",
            CatalogQuery(
                mediaScope = CatalogMediaScope.Movie,
                filters = listOf(CatalogFilter.KeywordText("Christmas"))
            ),
            optional = true
        ),
        HomeRowDefinition(
            HOLIDAY_TV, "home.row.holiday.tv",
            CatalogQuery(
                mediaScope = CatalogMediaScope.Tv,
                filters = listOf(CatalogFilter.KeywordText("Christmas"))
            ),
            optional = true
        )
    )

    private val definitionsById = definitions.associateBy(HomeRowDefinition::id)

    fun get(id: String): HomeRowDefinition? = definitionsById[id]

    fun forMediaType(mediaType: MediaType): List<HomeRowDefinition> =
        definitions.filter { when (it.query.mediaScope) {
                CatalogMediaScope.Movie -> mediaType == MediaType.Movie
                CatalogMediaScope.Tv -> mediaType == MediaType.Tv
                CatalogMediaScope.All -> true
            } }
}
