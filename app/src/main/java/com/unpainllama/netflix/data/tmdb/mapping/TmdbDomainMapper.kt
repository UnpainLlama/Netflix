package com.unpainllama.netflix.data.tmdb.mapping

import com.unpainllama.netflix.data.tmdb.dto.TmdbAggregateCastDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbCastDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbEpisodeDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbMediaDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbGenreResponseDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbMovieDetailsDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbTvDetailsDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbVideoDto
import com.unpainllama.netflix.domain.model.CastMember
import com.unpainllama.netflix.domain.model.Episode
import com.unpainllama.netflix.domain.model.Genre
import com.unpainllama.netflix.domain.model.ImageQuality
import com.unpainllama.netflix.domain.model.MediaId
import com.unpainllama.netflix.domain.model.MediaSummary
import com.unpainllama.netflix.domain.model.MediaType
import com.unpainllama.netflix.domain.model.MovieDetails
import com.unpainllama.netflix.domain.model.SeasonSummary
import com.unpainllama.netflix.domain.model.TvDetails
import com.unpainllama.netflix.domain.model.VideoTrailer

/** Converts TMDB transport DTOs into canonical domain models. */
class TmdbDomainMapper(private val images: TmdbImageUrlFactory) {
    fun mapMedia(
        dto: TmdbMediaDto,
        mediaType: MediaType,
        quality: ImageQuality
    ): MediaSummary? {
        val title = when (mediaType) {
            MediaType.Movie -> dto.title
            MediaType.Tv -> dto.name
        }?.takeIf(String::isNotBlank) ?: return null
        if (dto.id <= 0L) return null

        return MediaSummary(
            id = MediaId(dto.id, mediaType),
            title = title,
            overview = dto.overview?.takeIf(String::isNotBlank),
            posterUrl = images.poster(dto.posterPath, quality),
            backdropUrl = images.backdrop(dto.backdropPath, quality),
            releaseDate = when (mediaType) {
                MediaType.Movie -> dto.releaseDate
                MediaType.Tv -> dto.firstAirDate
            }?.takeIf(String::isNotBlank),
            genreIds = if (dto.genreIds.isNotEmpty()) {
                dto.genreIds.filter { it > 0 }
            } else {
                dto.genres.mapNotNull { it.id.takeIf { id -> id > 0 } }
            },
            voteAverage = dto.voteAverage?.takeIf { it in 0.0..10.0 },
            voteCount = dto.voteCount?.takeIf { it >= 0 },
            popularity = dto.popularity?.takeIf { it >= 0.0 }
        )
    }

    fun mapGenres(dto: TmdbGenreResponseDto): List<Genre> =
        dto.genres.mapNotNull { genre ->
            val name = genre.name?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            if (genre.id <= 0) return@mapNotNull null
            Genre(id = genre.id, name = name)
        }

    /** Mixed search/trending responses include Movie/TV only, excluding person results. */
    fun mapMultiMedia(dto: TmdbMediaDto, quality: ImageQuality): MediaSummary? {
        val type = when (dto.mediaType) {
            "movie" -> MediaType.Movie
            "tv" -> MediaType.Tv
            else -> return null
        }
        return mapMedia(dto, type, quality)
    }

    fun mapMovieDetails(
        dto: TmdbMovieDetailsDto,
        regionCode: String,
        quality: ImageQuality
    ): MovieDetails {
        require(dto.id > 0L) { "TMDB movie ID must be positive." }
        val summary = MediaSummary(
            id = MediaId(dto.id, MediaType.Movie),
            title = requireNotNull(dto.title?.takeIf(String::isNotBlank)) {
                "TMDB movie details did not include a title."
            },
            overview = dto.overview?.takeIf(String::isNotBlank),
            posterUrl = images.poster(dto.posterPath, quality),
            backdropUrl = images.backdrop(dto.backdropPath, quality),
            releaseDate = dto.releaseDate?.takeIf(String::isNotBlank),
            genreIds = dto.genres.mapNotNull { it.id.takeIf { id -> id > 0 } },
            voteAverage = dto.voteAverage?.takeIf { it in 0.0..10.0 },
            voteCount = dto.voteCount?.takeIf { it >= 0 },
            popularity = dto.popularity?.takeIf { it >= 0.0 }
        )
        val certification = dto.releaseDates?.results
            ?.firstOrNull { it.countryCode == regionCode }
            ?.releaseDates
            ?.firstNotNullOfOrNull { it.certification?.takeIf(String::isNotBlank) }

        return MovieDetails(
            summary = summary,
            runtimeMinutes = dto.runtime?.takeIf { it >= 0 },
            certification = certification,
            cast = dto.credits?.cast.orEmpty().mapNotNull { mapCast(it, quality) },
            director = dto.credits?.crew.orEmpty()
                .firstOrNull { it.job.equals("Director", ignoreCase = true) }
                ?.name?.takeIf(String::isNotBlank),
            recommendations = dto.recommendations?.results.orEmpty().mapNotNull {
                mapMedia(it, MediaType.Movie, quality)
            },
            trailers = mapTrailers(dto.videos?.results.orEmpty()),
            tmdbPageUrl = "https://www.themoviedb.org/movie/${dto.id}"
        )
    }

    fun mapTvDetails(
        dto: TmdbTvDetailsDto,
        regionCode: String,
        quality: ImageQuality
    ): TvDetails {
        require(dto.id > 0L) { "TMDB TV ID must be positive." }
        val summary = MediaSummary(
            id = MediaId(dto.id, MediaType.Tv),
            title = requireNotNull(dto.name?.takeIf(String::isNotBlank)) {
                "TMDB TV details did not include a name."
            },
            overview = dto.overview?.takeIf(String::isNotBlank),
            posterUrl = images.poster(dto.posterPath, quality),
            backdropUrl = images.backdrop(dto.backdropPath, quality),
            releaseDate = dto.firstAirDate?.takeIf(String::isNotBlank),
            genreIds = dto.genres.mapNotNull { it.id.takeIf { id -> id > 0 } },
            voteAverage = dto.voteAverage?.takeIf { it in 0.0..10.0 },
            voteCount = dto.voteCount?.takeIf { it >= 0 },
            popularity = dto.popularity?.takeIf { it >= 0.0 }
        )
        val certification = dto.contentRatings?.results
            ?.firstNotNullOfOrNull { rating ->
                if (rating.countryCode == regionCode) {
                    rating.rating?.takeIf(String::isNotBlank)
                } else null
            }

        return TvDetails(
            summary = summary,
            seasonCount = dto.numberOfSeasons?.takeIf { it >= 0 },
            certification = certification,
            cast = dto.aggregateCredits?.cast.orEmpty().mapNotNull {
                mapAggregateCast(it, quality)
            },
            creators = dto.createdBy.mapNotNull { it.name?.takeIf(String::isNotBlank) },
            seasons = dto.seasons.mapNotNull { season ->
                val name = season.name?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                if (season.seasonNumber < 0) return@mapNotNull null
                SeasonSummary(
                    seasonNumber = season.seasonNumber,
                    name = name,
                    posterUrl = images.poster(season.posterPath, quality),
                    airDate = season.airDate?.takeIf(String::isNotBlank)
                )
            },
            recommendations = dto.recommendations?.results.orEmpty().mapNotNull {
                mapMedia(it, MediaType.Tv, quality)
            },
            trailers = mapTrailers(dto.videos?.results.orEmpty()),
            tmdbPageUrl = "https://www.themoviedb.org/tv/${dto.id}"
        )
    }

    /** The requested season is authoritative; special season zero is retained for UI filtering. */
    fun mapEpisodes(
        seasonNumber: Int,
        dtos: List<TmdbEpisodeDto>,
        quality: ImageQuality
    ): List<Episode> {
        require(seasonNumber >= 0) { "Season number cannot be negative." }
        return dtos.mapNotNull { dto ->
            val title = dto.name?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            if (dto.id <= 0L || dto.episodeNumber <= 0) return@mapNotNull null
            Episode(
                id = dto.id,
                seasonNumber = seasonNumber,
                episodeNumber = dto.episodeNumber,
                title = title,
                overview = dto.overview?.takeIf(String::isNotBlank),
                runtimeMinutes = dto.runtime?.takeIf { it >= 0 },
                stillUrl = images.thumbnail(dto.stillPath, quality),
                airDate = dto.airDate?.takeIf(String::isNotBlank)
            )
        }
    }

    private fun mapCast(dto: TmdbCastDto, quality: ImageQuality): CastMember? {
        val name = dto.name?.takeIf(String::isNotBlank) ?: return null
        if (dto.id <= 0L) return null
        return CastMember(
            id = dto.id,
            name = name,
            character = dto.character?.takeIf(String::isNotBlank),
            profileUrl = images.thumbnail(dto.profilePath, quality)
        )
    }

    private fun mapAggregateCast(dto: TmdbAggregateCastDto, quality: ImageQuality): CastMember? {
        val name = dto.name?.takeIf(String::isNotBlank) ?: return null
        if (dto.id <= 0L) return null
        return CastMember(
            id = dto.id,
            name = name,
            character = dto.roles.firstNotNullOfOrNull {
                it.character?.takeIf(String::isNotBlank)
            },
            profileUrl = images.thumbnail(dto.profilePath, quality)
        )
    }

    private fun mapTrailers(videos: List<TmdbVideoDto>): List<VideoTrailer> =
        videos.asSequence()
            .filter { it.site.equals("YouTube", ignoreCase = true) }
            .filter { it.type.equals("Trailer", ignoreCase = true) }
            .mapNotNull { dto ->
                val id = dto.id?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val name = dto.name?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val key = dto.key?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                VideoTrailer(id, name, key, dto.official == true)
            }
            .sortedByDescending(VideoTrailer::isOfficial)
            .take(3)
            .toList()
}
