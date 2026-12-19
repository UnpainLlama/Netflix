package com.unpainllama.netflix.domain.fixtures

import com.unpainllama.netflix.domain.model.BrowseCatalog
import com.unpainllama.netflix.domain.model.CatalogSection
import com.unpainllama.netflix.domain.model.HomeCatalog
import com.unpainllama.netflix.domain.model.MediaId
import com.unpainllama.netflix.domain.model.MediaSummary
import com.unpainllama.netflix.domain.model.MediaType

/** Test-only fixtures. Never wire these samples into the production dependency graph. */
object DomainFixtures {
    val movie: MediaSummary
        get() = summary(603L, MediaType.Movie, "Fixture Movie")

    val tv: MediaSummary
        get() = summary(1399L, MediaType.Tv, "Fixture Series")

    fun summary(
        id: Long,
        type: MediaType,
        title: String,
        posterUrl: String? = null,
        backdropUrl: String? = null
    ): MediaSummary = MediaSummary(
        id = MediaId(id, type),
        title = title,
        overview = null,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        releaseDate = null,
        genreIds = emptyList(),
        voteAverage = null,
        voteCount = null,
        popularity = null
    )

    fun section(
        id: String,
        titleKey: String,
        vararg items: MediaSummary
    ): CatalogSection = CatalogSection(
        id = id,
        titleKey = titleKey,
        items = items.toList()
    )

    fun homeCatalog(): HomeCatalog = HomeCatalog(
        hero = tv,
        sections = listOf(
            section("fixture-trending", "test.row.trending", tv)
        )
    )

    fun browseCatalog(
        mediaType: MediaType,
        hero: MediaSummary,
        section: CatalogSection
    ): BrowseCatalog = BrowseCatalog(
        mediaType = mediaType,
        hero = hero,
        sections = listOf(section)
    )
}
