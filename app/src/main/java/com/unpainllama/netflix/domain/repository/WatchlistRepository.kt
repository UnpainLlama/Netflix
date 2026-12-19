package com.unpainllama.netflix.domain.repository

import com.unpainllama.netflix.domain.model.MediaId
import com.unpainllama.netflix.domain.model.MediaSummary
import kotlinx.coroutines.flow.Flow

/** Local Room-backed My List contract; it does not represent a TMDB account list. */
interface WatchlistRepository {
    fun observeWatchlist(): Flow<List<MediaSummary>>
    /**
     * Persists a local metadata snapshot with the typed ID so My Netflix can render
     * saved titles offline without relying on a TMDB account list.
     */
    suspend fun add(media: MediaSummary)
    suspend fun remove(mediaId: MediaId)
    suspend fun contains(mediaId: MediaId): Boolean
}
