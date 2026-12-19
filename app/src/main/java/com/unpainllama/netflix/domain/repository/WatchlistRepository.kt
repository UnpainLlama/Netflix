package com.unpainllama.netflix.domain.repository

import com.unpainllama.netflix.domain.model.MediaId
import com.unpainllama.netflix.domain.model.MediaSummary
import kotlinx.coroutines.flow.Flow

/** Local Room-backed My List contract; it does not represent a TMDB account list. */
interface WatchlistRepository {
    fun observeWatchlist(): Flow<List<MediaSummary>>
    suspend fun add(mediaId: MediaId)
    suspend fun remove(mediaId: MediaId)
    suspend fun contains(mediaId: MediaId): Boolean
}
