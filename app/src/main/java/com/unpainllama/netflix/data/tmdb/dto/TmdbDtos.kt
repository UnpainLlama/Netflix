package com.unpainllama.netflix.data.tmdb.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TmdbPageDto<T>(
    val page: Int = 1,
    val results: List<T> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
    @SerialName("total_results") val totalResults: Int = 0
)

@Serializable
data class TmdbConfigurationDto(
    val images: TmdbImageConfigurationDto? = null,
    @SerialName("change_keys") val changeKeys: List<String> = emptyList()
)

@Serializable
data class TmdbImageConfigurationDto(
    @SerialName("base_url") val baseUrl: String? = null,
    @SerialName("secure_base_url") val secureBaseUrl: String? = null,
    @SerialName("poster_sizes") val posterSizes: List<String> = emptyList(),
    @SerialName("backdrop_sizes") val backdropSizes: List<String> = emptyList(),
    @SerialName("profile_sizes") val profileSizes: List<String> = emptyList()
)

@Serializable
data class TmdbMediaDto(
    val id: Long = 0L,
    @SerialName("media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    val genres: List<TmdbGenreDto> = emptyList(),
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val popularity: Double? = null
)

@Serializable
data class TmdbGenreResponseDto(val genres: List<TmdbGenreDto> = emptyList())

@Serializable
data class TmdbGenreDto(
    val id: Int = 0,
    val name: String? = null
)

@Serializable
data class TmdbKeywordResponseDto(
    val page: Int = 1,
    val results: List<TmdbKeywordDto> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
    @SerialName("total_results") val totalResults: Int = 0
)

@Serializable
data class TmdbKeywordDto(
    val id: Long = 0L,
    val name: String? = null
)

@Serializable
data class TmdbMovieDetailsDto(
    val id: Long = 0L,
    val title: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val popularity: Double? = null,
    val runtime: Int? = null,
    val credits: TmdbCreditsDto? = null,
    @SerialName("release_dates") val releaseDates: TmdbReleaseDatesContainerDto? = null,
    val recommendations: TmdbPageDto<TmdbMediaDto>? = null,
    val videos: TmdbVideosDto? = null
)

@Serializable
data class TmdbTvDetailsDto(
    val id: Long = 0L,
    val name: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("number_of_seasons") val numberOfSeasons: Int? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val popularity: Double? = null,
    @SerialName("created_by") val createdBy: List<TmdbCreatedByDto> = emptyList(),
    @SerialName("aggregate_credits") val aggregateCredits: TmdbAggregateCreditsDto? = null,
    @SerialName("content_ratings") val contentRatings: TmdbContentRatingsDto? = null,
    val seasons: List<TmdbSeasonDto> = emptyList(),
    val recommendations: TmdbPageDto<TmdbMediaDto>? = null,
    val videos: TmdbVideosDto? = null
)

@Serializable
data class TmdbCreditsDto(
    val cast: List<TmdbCastDto> = emptyList(),
    val crew: List<TmdbCrewDto> = emptyList()
)

@Serializable
data class TmdbCastDto(
    val id: Long = 0L,
    val name: String? = null,
    val character: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    val order: Int? = null
)

@Serializable
data class TmdbCrewDto(
    val id: Long = 0L,
    val name: String? = null,
    val job: String? = null
)

@Serializable
data class TmdbAggregateCreditsDto(val cast: List<TmdbAggregateCastDto> = emptyList())

@Serializable
data class TmdbAggregateCastDto(
    val id: Long = 0L,
    val name: String? = null,
    val roles: List<TmdbCastRoleDto> = emptyList(),
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("total_episode_count") val totalEpisodeCount: Int? = null
)

@Serializable
data class TmdbCastRoleDto(
    val character: String? = null,
    @SerialName("episode_count") val episodeCount: Int? = null
)

@Serializable
data class TmdbCreatedByDto(
    val id: Long = 0L,
    val name: String? = null,
    @SerialName("profile_path") val profilePath: String? = null
)

@Serializable
data class TmdbReleaseDatesContainerDto(val results: List<TmdbReleaseCountryDto> = emptyList())

@Serializable
data class TmdbReleaseCountryDto(
    @SerialName("iso_3166_1") val countryCode: String? = null,
    @SerialName("release_dates") val releaseDates: List<TmdbReleaseDateDto> = emptyList()
)

@Serializable
data class TmdbReleaseDateDto(
    val certification: String? = null,
    val type: Int? = null
)

@Serializable
data class TmdbContentRatingsDto(val results: List<TmdbContentRatingDto> = emptyList())

@Serializable
data class TmdbContentRatingDto(
    @SerialName("iso_3166_1") val countryCode: String? = null,
    val rating: String? = null
)

@Serializable
data class TmdbVideosDto(val results: List<TmdbVideoDto> = emptyList())

@Serializable
data class TmdbVideoDto(
    val id: String? = null,
    val name: String? = null,
    val key: String? = null,
    val site: String? = null,
    val type: String? = null,
    val official: Boolean? = null
)

@Serializable
data class TmdbSeasonDto(
    val id: Long = 0L,
    val name: String? = null,
    @SerialName("season_number") val seasonNumber: Int = 0,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("air_date") val airDate: String? = null
)

@Serializable
data class TmdbSeasonDetailsDto(
    val id: Long = 0L,
    val name: String? = null,
    val overview: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("season_number") val seasonNumber: Int = 0,
    val episodes: List<TmdbEpisodeDto> = emptyList()
)

@Serializable
data class TmdbEpisodeDto(
    val id: Long = 0L,
    val name: String? = null,
    val overview: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("episode_number") val episodeNumber: Int = 0,
    @SerialName("season_number") val seasonNumber: Int = 0,
    val runtime: Int? = null,
    @SerialName("still_path") val stillPath: String? = null
)
