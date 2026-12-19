package com.unpainllama.netflix.data.tmdb.query

import com.unpainllama.netflix.domain.catalog.CatalogFilter
import com.unpainllama.netflix.domain.catalog.CatalogMediaScope
import com.unpainllama.netflix.domain.catalog.CatalogQuery
import com.unpainllama.netflix.domain.catalog.CatalogSort
import com.unpainllama.netflix.domain.catalog.CatalogSource
import java.time.LocalDate

/** Product-specific quality/freshness values are injected, never guessed in the UI. */
data class CatalogQueryPolicy(
    val qualityMinimumAverage: Double,
    val qualityMinimumVoteCount: Int,
    val defaultFreshnessDays: Int
) {
    init {
        require(qualityMinimumAverage in 0.0..10.0)
        require(qualityMinimumVoteCount > 0)
        require(defaultFreshnessDays > 0)
    }
}

data class TmdbCatalogRequest(val path: String, val query: Map<String, String>)

class KeywordLookupRequiredException(val keyword: String) :
    IllegalStateException("Resolve this keyword through TMDB before building a Discover request.")

class TmdbDiscoverQueryBuilder(
    private val policy: CatalogQueryPolicy,
    private val today: () -> LocalDate = { LocalDate.now() }
) {
    fun build(
        catalogQuery: CatalogQuery,
        languageTag: String,
        regionCode: String
    ): TmdbCatalogRequest {
        require(languageTag.isNotBlank()) { "Language tag must not be blank." }
        require(regionCode.matches(Regex("^[A-Z]{2}$"))) {
            "Region code must be a two-letter ISO country code."
        }

        val path = when (catalogQuery.source) {
            CatalogSource.TrendingDay, CatalogSource.TrendingWeek ->
                "trending/${scopePath(catalogQuery.mediaScope)}/" +
                    if (catalogQuery.source == CatalogSource.TrendingDay) "day" else "week"
            CatalogSource.Popular -> when (catalogQuery.mediaScope) {
                CatalogMediaScope.Movie -> "movie/popular"
                CatalogMediaScope.Tv -> "tv/popular"
                CatalogMediaScope.All -> error("TMDB has no mixed-media popular endpoint.")
            }
            CatalogSource.Discover -> when (catalogQuery.mediaScope) {
                CatalogMediaScope.Movie -> "discover/movie"
                CatalogMediaScope.Tv -> "discover/tv"
                CatalogMediaScope.All -> error("TMDB Discover requires one media type.")
            }
        }

        val query = linkedMapOf(
            "page" to catalogQuery.page.toString(),
            "language" to languageTag
        )

        when (catalogQuery.source) {
            CatalogSource.TrendingDay, CatalogSource.TrendingWeek -> {
                require(catalogQuery.filters.isEmpty()) {
                    "Trending endpoints do not accept Discover filters."
                }
            }
            CatalogSource.Popular -> {
                require(catalogQuery.filters.isEmpty()) {
                    "Popular endpoints do not accept Discover filters."
                }
                if (catalogQuery.mediaScope == CatalogMediaScope.Movie) {
                    query["region"] = regionCode
                }
            }
            CatalogSource.Discover -> {
                query["region"] = regionCode
                addFilters(query, catalogQuery)
                query["sort_by"] = sortValue(catalogQuery)
            }
        }

        return TmdbCatalogRequest(path, query)
    }

    private fun addFilters(query: MutableMap<String, String>, catalogQuery: CatalogQuery) {
        catalogQuery.filters.forEach { filter ->
            when (filter) {
                is CatalogFilter.GenreIds ->
                    query.putUnique("with_genres", filter.ids.sorted().joinToString("|"))
                is CatalogFilter.KeywordIds ->
                    query.putUnique("with_keywords", filter.ids.sorted().joinToString("|"))
                is CatalogFilter.KeywordText ->
                    throw KeywordLookupRequiredException(filter.value)
                is CatalogFilter.OriginCountry ->
                    query.putUnique("with_origin_country", filter.countryCode)
                is CatalogFilter.OriginalLanguage ->
                    query.putUnique("with_original_language", filter.languageCode)
                is CatalogFilter.Certification -> {
                    query.putUnique("certification_country", filter.countryCode)
                    query.putUnique("certification", filter.rating)
                }
                is CatalogFilter.Quality -> {
                    query.putUnique(
                        "vote_average.gte",
                        (filter.minimumAverage ?: policy.qualityMinimumAverage).toString()
                    )
                    query.putUnique(
                        "vote_count.gte",
                        (filter.minimumVoteCount ?: policy.qualityMinimumVoteCount).toString()
                    )
                }
                is CatalogFilter.Freshness -> {
                    val lower = today().minusDays(
                        (filter.daysBack ?: policy.defaultFreshnessDays).toLong()
                    ).toString()
                    val upper = today().toString()
                    when (catalogQuery.mediaScope) {
                        CatalogMediaScope.Movie -> {
                            query.putUnique("primary_release_date.gte", lower)
                            query.putUnique("primary_release_date.lte", upper)
                        }
                        CatalogMediaScope.Tv -> {
                            query.putUnique("first_air_date.gte", lower)
                            query.putUnique("first_air_date.lte", upper)
                        }
                        CatalogMediaScope.All -> error("Freshness requires a single media type.")
                    }
                }
                is CatalogFilter.RuntimeRange -> {
                    require(catalogQuery.mediaScope == CatalogMediaScope.Movie) {
                        "Runtime filters are only supported for movie Discover."
                    }
                    filter.minimumMinutes?.let {
                        query.putUnique("with_runtime.gte", it.toString())
                    }
                    filter.maximumMinutes?.let {
                        query.putUnique("with_runtime.lte", it.toString())
                    }
                }
                is CatalogFilter.YearRange -> {
                    val prefix = when (catalogQuery.mediaScope) {
                        CatalogMediaScope.Movie -> "primary_release_date"
                        CatalogMediaScope.Tv -> "first_air_date"
                        CatalogMediaScope.All -> error("Year range requires a single media type.")
                    }
                    query.putUnique("${prefix}.gte", "${filter.firstYear}-01-01")
                    query.putUnique("${prefix}.lte", "${filter.lastYear}-12-31")
                }
            }
        }
    }

    private fun sortValue(query: CatalogQuery): String =
        when (query.sort) {
            CatalogSort.PopularityDescending -> "popularity.desc"
            CatalogSort.VoteAverageDescending -> "vote_average.desc"
            CatalogSort.ReleaseDateDescending -> when (query.mediaScope) {
                CatalogMediaScope.Movie -> "primary_release_date.desc"
                CatalogMediaScope.Tv -> "first_air_date.desc"
                CatalogMediaScope.All -> error("Release sorting requires a single media type.")
            }
            CatalogSort.FirstAirDateDescending -> {
                require(query.mediaScope == CatalogMediaScope.Tv)
                "first_air_date.desc"
            }
            CatalogSort.RuntimeAscending -> {
                require(query.mediaScope == CatalogMediaScope.Movie)
                "with_runtime.asc"
            }
            CatalogSort.RuntimeDescending -> {
                require(query.mediaScope == CatalogMediaScope.Movie)
                "with_runtime.desc"
            }
        }

    private fun scopePath(scope: CatalogMediaScope): String = when (scope) {
        CatalogMediaScope.Movie -> "movie"
        CatalogMediaScope.Tv -> "tv"
        CatalogMediaScope.All -> "all"
    }

    private fun MutableMap<String, String>.putUnique(key: String, value: String) {
        require(!containsKey(key)) { "Duplicate catalog filter: $key" }
        this[key] = value
    }
}
