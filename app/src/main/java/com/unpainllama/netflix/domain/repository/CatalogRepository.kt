package com.unpainllama.netflix.domain.repository

import androidx.paging.PagingData
import com.unpainllama.netflix.domain.catalog.BrowseCategory
import com.unpainllama.netflix.domain.model.BrowseCatalog
import com.unpainllama.netflix.domain.model.CatalogSection
import com.unpainllama.netflix.domain.model.Episode
import com.unpainllama.netflix.domain.model.Genre
import com.unpainllama.netflix.domain.model.HomeCatalog
import com.unpainllama.netflix.domain.model.MediaId
import com.unpainllama.netflix.domain.model.MediaSummary
import com.unpainllama.netflix.domain.model.MediaType
import com.unpainllama.netflix.domain.model.MovieDetails
import com.unpainllama.netflix.domain.model.TvDetails
import kotlinx.coroutines.flow.Flow

/** TMDB-backed metadata contract. Implementations own transport, DTOs and mapping. */
interface CatalogRepository {
    /** Returns the Home hero plus the initial row(s) required for the first render. */
    suspend fun getHomeCatalog(): HomeCatalog

    /** Loads a Home row only when it approaches the viewport. */
    suspend fun getHomeSection(sectionId: String): CatalogSection

    suspend fun getShowsCatalog(category: BrowseCategory? = null): BrowseCatalog
    suspend fun getMoviesCatalog(category: BrowseCategory? = null): BrowseCatalog
    suspend fun getHolidayCatalog(): BrowseCatalog

    /** UI calls after two characters; debounce and cancellation are owned by the caller. */
    fun search(query: String): Flow<PagingData<MediaSummary>>

    /** Paging 3 is used only for Search and More Like This. */
    fun getRecommendations(mediaId: MediaId): Flow<PagingData<MediaSummary>>

    suspend fun getMovieDetails(id: MediaId): MovieDetails
    suspend fun getTvDetails(id: MediaId): TvDetails
    suspend fun getSeasonEpisodes(seriesId: MediaId, seasonNumber: Int): List<Episode>

    suspend fun getRecommendedTitles(): List<MediaSummary>
    suspend fun getGenres(mediaType: MediaType): List<Genre>
}
