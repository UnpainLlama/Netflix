package com.unpainllama.netflix.catalog.model

/**
 * UI-facing catalog item. Values are supplied by the catalog repository;
 * this model deliberately contains no TMDB/network concerns.
 */
data class CatalogTitle(
    val id: Int,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String? = null,
    val mediaType: MediaType,
    val subtitle: String? = null
)

enum class MediaType {
    Movie,
    Tv
}
