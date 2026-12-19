package com.unpainllama.netflix.home.ui

import com.unpainllama.netflix.domain.model.HomeCatalog

/**
 * UI projection for the Home catalogue.
 *
 * The repository remains the source of truth for catalogue records. This projection
 * only adds resolved genre names for the hero tagline.
 */
data class HomeContentState(
    val catalog: HomeCatalog,
    val genreNamesById: Map<Int, String>
)
