package com.unpainllama.netflix.domain.model

/**
 * TMDB media type. A media ID is only meaningful together with this type because
 * movie and TV endpoints use independent numeric ID spaces.
 */
enum class MediaType {
    Movie,
    Tv
}

/** A validated TMDB identifier that cannot be confused across media types. */
data class MediaId(
    val value: Long,
    val type: MediaType
) {
    init {
        require(value > 0L) { "TMDB IDs must be positive." }
    }

    fun requireType(expected: MediaType): MediaId {
        require(type == expected) { "Expected $expected ID but received $type." }
        return this
    }
}

data class Genre(
    val id: Int,
    val name: String
) {
    init {
        require(id > 0) { "Genre IDs must be positive." }
        require(name.isNotBlank()) { "Genre name must not be blank." }
    }
}

/**
 * Normalized list item shared by repository, presentation and local watchlist.
 * Optional TMDB fields remain nullable; formatting belongs in presentation.
 */
data class MediaSummary(
    val id: MediaId,
    val title: String,
    val overview: String?,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseDate: String?,
    val genreIds: List<Int>,
    val voteAverage: Double?,
    val voteCount: Int?,
    val popularity: Double?
) {
    init {
        require(title.isNotBlank()) { "Media title must not be blank." }
        require(genreIds.all { it > 0 }) { "Genre IDs must be positive." }
        require(voteAverage == null || voteAverage in 0.0..10.0) {
            "TMDB vote average must be between 0 and 10."
        }
        require(voteCount == null || voteCount >= 0) { "Vote count cannot be negative." }
        require(popularity == null || popularity >= 0.0) { "Popularity cannot be negative." }
    }
}

data class CatalogSection(
    val id: String,
    /** Resource key resolved by UI against screenshot-approved copy. */
    val titleKey: String,
    val items: List<MediaSummary>
) {
    init {
        require(id.isNotBlank()) { "Catalog section ID must not be blank." }
        require(titleKey.isNotBlank()) { "Catalog section title key must not be blank." }
    }
}

data class HomeCatalog(
    val hero: MediaSummary?,
    /** Initial section(s) ready for first render. Additional rows load on demand. */
    val sections: List<CatalogSection>
) {
    init {
        require(hero == null || hero.id.type == MediaType.Tv) {
            "The Home hero is sourced from trending TV."
        }
    }
}

data class BrowseCatalog(
    val mediaType: MediaType,
    val hero: MediaSummary?,
    val sections: List<CatalogSection>
) {
    init {
        require(hero == null || hero.id.type == mediaType) {
            "Browse hero media type must match the selected browse mode."
        }
        require(sections.all { section -> section.items.all { it.id.type == mediaType } }) {
            "Browse sections must contain only the selected media type."
        }
    }
}

data class CastMember(
    val id: Long,
    val name: String,
    val character: String?,
    val profileUrl: String?
) {
    init {
        require(id > 0L) { "Person IDs must be positive." }
        require(name.isNotBlank()) { "Cast member name must not be blank." }
    }
}

data class VideoTrailer(
    val id: String,
    val name: String,
    val youtubeKey: String,
    val isOfficial: Boolean
) {
    init {
        require(id.isNotBlank()) { "Video ID must not be blank." }
        require(name.isNotBlank()) { "Video name must not be blank." }
        require(youtubeKey.isNotBlank()) { "YouTube key must not be blank." }
    }

    val externalUrl: String
        get() = "https://www.youtube.com/watch?v=$youtubeKey"
}

data class MovieDetails(
    val summary: MediaSummary,
    val runtimeMinutes: Int?,
    val certification: String?,
    val cast: List<CastMember>,
    val director: String?,
    val recommendations: List<MediaSummary>,
    val trailers: List<VideoTrailer>,
    val tmdbPageUrl: String
) {
    init {
        require(summary.id.type == MediaType.Movie) {
            "Movie details must contain a movie summary."
        }
        require(runtimeMinutes == null || runtimeMinutes >= 0) {
            "Runtime cannot be negative."
        }
    }
}

data class TvDetails(
    val summary: MediaSummary,
    val seasonCount: Int?,
    val certification: String?,
    val cast: List<CastMember>,
    val creators: List<String>,
    val seasons: List<SeasonSummary>,
    val recommendations: List<MediaSummary>,
    val trailers: List<VideoTrailer>,
    val tmdbPageUrl: String
) {
    init {
        require(summary.id.type == MediaType.Tv) {
            "TV details must contain a TV summary."
        }
        require(seasonCount == null || seasonCount >= 0) {
            "Season count cannot be negative."
        }
    }
}

data class SeasonSummary(
    val seasonNumber: Int,
    val name: String,
    val posterUrl: String?,
    val airDate: String?
) {
    init {
        require(seasonNumber >= 0) { "Season number cannot be negative." }
        require(name.isNotBlank()) { "Season name must not be blank." }
    }
}

data class Episode(
    val id: Long,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String?,
    val runtimeMinutes: Int?,
    val stillUrl: String?,
    val airDate: String?
) {
    init {
        require(id > 0L) { "Episode IDs must be positive." }
        require(seasonNumber >= 0) { "Season number cannot be negative." }
        require(episodeNumber > 0) { "Episode number must be positive." }
        require(title.isNotBlank()) { "Episode title must not be blank." }
        require(runtimeMinutes == null || runtimeMinutes >= 0) {
            "Episode runtime cannot be negative."
        }
    }
}
