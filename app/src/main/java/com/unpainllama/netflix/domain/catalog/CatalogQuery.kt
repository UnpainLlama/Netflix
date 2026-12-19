package com.unpainllama.netflix.domain.catalog

/** Product category names are stable; TMDB-specific mappings live in the data layer. */
enum class BrowseCategory(val displayName: String) {
    Action("Action"),
    Anime("Anime"),
    Asian("Asian"),
    AwardWinning("Award-Winning"),
    British("British"),
    Classics("Classics"),
    Comedies("Comedies"),
    Crime("Crime"),
    Documentaries("Documentaries"),
    Dramas("Dramas"),
    European("European"),
    Fantasy("Fantasy"),
    Holidays("Holidays"),
    Hollywood("Hollywood"),
    Horror("Horror"),
    Independent("Independent"),
    Kids("Kids"),
    RealityAndTalk("Reality & Talk")
}

enum class CatalogMediaScope { Movie, Tv, All }

enum class CatalogSource { Discover, TrendingDay, TrendingWeek, Popular }

enum class CatalogSort {
    PopularityDescending,
    VoteAverageDescending,
    ReleaseDateDescending,
    FirstAirDateDescending,
    RuntimeAscending,
    RuntimeDescending
}

/** Typed filters prevent screens from assembling arbitrary TMDB query strings. */
sealed interface CatalogFilter {
    data class GenreIds(val ids: Set<Int>) : CatalogFilter {
        init { require(ids.isNotEmpty() && ids.all { it > 0 }) }
    }

    data class KeywordIds(val ids: Set<Long>) : CatalogFilter {
        init { require(ids.isNotEmpty() && ids.all { it > 0L }) }
    }

    data class KeywordText(val value: String) : CatalogFilter {
        init { require(value.isNotBlank()) }
    }

    data class OriginCountry(val countryCode: String) : CatalogFilter {
        init { require(countryCode.matches(Regex("^[A-Z]{2}$"))) }
    }

    data class OriginalLanguage(val languageCode: String) : CatalogFilter {
        init { require(languageCode.matches(Regex("^[a-z]{2,3}(-[A-Z]{2})?$"))) }
    }

    data class Certification(val countryCode: String, val rating: String) : CatalogFilter {
        init {
            require(countryCode.matches(Regex("^[A-Z]{2}$")))
            require(rating.isNotBlank())
        }
    }

    /**
     * Null thresholds delegate to shared data-layer defaults. Avoid arbitrary
     * quality cut-offs in presentation or static row definitions.
     */
    data class Quality(
        val minimumAverage: Double? = null,
        val minimumVoteCount: Int? = null
    ) : CatalogFilter {
        init {
            require(minimumAverage == null || minimumAverage in 0.0..10.0)
            require(minimumVoteCount == null || minimumVoteCount >= 0)
        }
    }

    /** Null duration delegates the rolling window to data-layer defaults. */
    data class Freshness(val daysBack: Int? = null) : CatalogFilter {
        init { require(daysBack == null || daysBack > 0) }
    }

    data class RuntimeRange(val minimumMinutes: Int?, val maximumMinutes: Int?) : CatalogFilter {
        init {
            require(minimumMinutes == null || minimumMinutes >= 0)
            require(maximumMinutes == null || maximumMinutes >= 0)
            require(
                minimumMinutes == null || maximumMinutes == null ||
                    minimumMinutes <= maximumMinutes
            )
        }
    }

    data class YearRange(val firstYear: Int, val lastYear: Int) : CatalogFilter {
        init {
            require(firstYear in 1800..3000)
            require(lastYear in firstYear..3000)
        }
    }
}

data class CatalogQuery(
    val mediaScope: CatalogMediaScope,
    val source: CatalogSource = CatalogSource.Discover,
    val filters: List<CatalogFilter> = emptyList(),
    val sort: CatalogSort = CatalogSort.PopularityDescending,
    val page: Int = 1
) {
    init { require(page >= 1) { "Catalog page must be one or greater." } }
}
