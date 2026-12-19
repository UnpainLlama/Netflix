package com.unpainllama.netflix.domain

import com.unpainllama.netflix.domain.catalog.BrowseCategory
import com.unpainllama.netflix.domain.catalog.CatalogFilter
import com.unpainllama.netflix.domain.catalog.CatalogMediaScope
import com.unpainllama.netflix.domain.catalog.CatalogQuery
import com.unpainllama.netflix.domain.catalog.RowCatalog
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
        assertEquals(
            com.unpainllama.netflix.domain.catalog.CatalogSource.TrendingWeek,
            definition.query.source
        )
        assertFalse(definition.optional)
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
                CatalogQuery(mediaType = MediaType.Movie, page = 0)
            }.isFailure
        )
        assertTrue(
            runCatching { CatalogFilter.Quality(11.0, 50) }.isFailure
        )
        assertTrue(
            runCatching { CatalogFilter.Certification("USA", "PG-13") }.isFailure
        )
        assertEquals(
            CatalogMediaScope.All,
            requireNotNull(RowCatalog.get(RowCatalog.TRENDING_ALL_WEEK)).query.mediaScope
        )
    }
}
