package com.unpainllama.netflix.domain

import com.unpainllama.netflix.domain.catalog.BrowseCategory
import com.unpainllama.netflix.domain.catalog.CatalogFilter
import com.unpainllama.netflix.domain.catalog.CatalogMediaScope
import com.unpainllama.netflix.domain.catalog.CatalogQuery
import com.unpainllama.netflix.domain.catalog.CatalogSource
import com.unpainllama.netflix.domain.catalog.RowCatalog
import com.unpainllama.netflix.domain.fixtures.DomainFixtures
import com.unpainllama.netflix.domain.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogContractTest {
    @Test
    fun browseCategoryLabelsMatchTheProductContract() {
        assertEquals(
            listOf(
                "Action", "Anime", "Asian", "Award-Winning", "British", "Classics",
                "Comedies", "Crime", "Documentaries", "Dramas", "European", "Fantasy",
                "Holidays", "Hollywood", "Horror", "Independent", "Kids", "Reality & Talk"
            ),
            BrowseCategory.entries.map(BrowseCategory::displayName)
        )
        assertFalse(BrowseCategory.entries.any { it.displayName == "Available for Download" })
    }

    @Test
    fun rowCatalogIdsAreUniqueAndResolvable() {
        val ids = RowCatalog.definitions.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        ids.forEach { id -> assertNotNull(RowCatalog.get(id)) }
    }

    @Test
    fun trendingHeroRecipeUsesWeeklyTvTrending() {
        val definition = requireNotNull(RowCatalog.get(RowCatalog.TRENDING_TV_WEEK))
        assertEquals(CatalogMediaScope.Tv, definition.query.mediaScope)
        assertEquals(CatalogSource.TrendingWeek, definition.query.source)
        assertFalse(definition.optional)
    }

    @Test
    fun mixedTrendingRecipeIsAvailableWithoutLosingItemMediaTypes() {
        val definition = requireNotNull(RowCatalog.get(RowCatalog.TRENDING_ALL_WEEK))
        assertEquals(CatalogMediaScope.All, definition.query.mediaScope)
        assertEquals(
            listOf(MediaType.Movie, MediaType.Tv),
            listOf(DomainFixtures.movie, DomainFixtures.tv).map { it.id.type }
        )
    }

    @Test
    fun unresolvedHolidayKeywordRowsAreOptionalAndUseTextForResolution() {
        val definition = requireNotNull(RowCatalog.get(RowCatalog.HOLIDAY_MOVIES))
        assertTrue(definition.optional)
        assertTrue(definition.query.filters.single() is CatalogFilter.KeywordText)
        assertEquals(
            "Christmas",
            (definition.query.filters.single() as CatalogFilter.KeywordText).value
        )
    }

    @Test
    fun catalogQueryRejectsInvalidPageAndFilters() {
        assertTrue(
            runCatching {
                CatalogQuery(mediaScope = CatalogMediaScope.Movie, page = 0)
            }.isFailure
        )
        assertTrue(runCatching { CatalogFilter.Quality(11.0, 50) }.isFailure)
        assertTrue(
            runCatching { CatalogFilter.Certification("USA", "PG-13") }.isFailure
        )
    }

    @Test
    fun rowCatalogProvidesStableOptionalTitleKeys() {
        RowCatalog.definitions.forEach { definition ->
            assertTrue(definition.id.isNotBlank())
            assertTrue(definition.titleKey.startsWith("home.row."))
        }
        listOf(MediaType.Movie, MediaType.Tv).forEach { type ->
            assertTrue(RowCatalog.forMediaType(type).any {
                it.query.mediaScope == CatalogMediaScope.All
            })
        }
    }

    @Test
    fun browseCatalogRejectsHeroOrSectionsOfTheWrongMediaType() {
        val movieSection = DomainFixtures.section(
            "movie-row", "test.row.movies", DomainFixtures.movie
        )
        assertTrue(
            runCatching {
                DomainFixtures.browseCatalog(MediaType.Movie, DomainFixtures.tv, movieSection)
            }.isFailure
        )

        val tvSection = DomainFixtures.section(
            "tv-row", "test.row.tv", DomainFixtures.tv
        )
        assertTrue(
            runCatching {
                DomainFixtures.browseCatalog(MediaType.Movie, DomainFixtures.movie, tvSection)
            }.isFailure
        )
    }

    @Test
    fun sectionUsesStableTitleResourceKeyAndHomeFixtureIsValid() {
        val home = DomainFixtures.homeCatalog()
        assertEquals(MediaType.Tv, home.hero?.id?.type)
        assertEquals("test.row.trending", home.sections.single().titleKey)
    }
}
