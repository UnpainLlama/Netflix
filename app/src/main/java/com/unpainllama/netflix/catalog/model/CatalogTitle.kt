package com.unpainllama.netflix.catalog.model

import com.unpainllama.netflix.domain.model.MediaId
import com.unpainllama.netflix.domain.model.MediaSummary

/** Backwards-compatible name; MediaType is canonical in the domain package. */
typealias MediaType = com.unpainllama.netflix.domain.model.MediaType

/**
 * Presentation projection consumed by the existing poster/hero components.
 * Domain and repository code must use MediaSummary instead.
 */
data class CatalogTitle(
    val id: Long,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String? = null,
    val mediaType: MediaType,
    val subtitle: String? = null
) {
    val mediaId: MediaId
        get() = MediaId(id, mediaType)

    companion object {
        fun from(summary: MediaSummary, subtitle: String? = null): CatalogTitle =
            CatalogTitle(
                id = summary.id.value,
                title = summary.title,
                posterUrl = summary.posterUrl,
                backdropUrl = summary.backdropUrl,
                mediaType = summary.id.type,
                subtitle = subtitle
            )
    }
}
