package com.unpainllama.netflix.data.tmdb.api

import com.unpainllama.netflix.data.tmdb.dto.TmdbConfigurationDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbGenreResponseDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbKeywordResponseDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbMediaDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbMovieDetailsDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbPageDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbSeasonDetailsDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbTvDetailsDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/** Retrofit declarations for the TMDB v3 JSON API. DTOs remain in the data layer. */
interface TmdbService {
    @GET("configuration")
    suspend fun getConfiguration(): TmdbConfigurationDto

    @GET("trending/{media_type}/{time_window}")
    suspend fun getTrending(
        @Path("media_type") mediaType: String,
        @Path("time_window") timeWindow: String,
        @Query("language") language: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>

    @GET("movie/popular")
    suspend fun getPopularMovies(
        @Query("language") language: String? = null,
        @Query("region") region: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>

    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(
        @Query("language") language: String? = null,
        @Query("region") region: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>

    @GET("tv/popular")
    suspend fun getPopularTv(
        @Query("language") language: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>

    @GET("tv/airing_today")
    suspend fun getAiringTodayTv(
        @Query("language") language: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>

    @GET("discover/{media_type}")
    suspend fun discover(
        @Path("media_type") mediaType: String,
        @QueryMap query: Map<String, String>
    ): TmdbPageDto<TmdbMediaDto>

    @GET("genre/movie/list")
    suspend fun getMovieGenres(
        @Query("language") language: String? = null
    ): TmdbGenreResponseDto

    @GET("genre/tv/list")
    suspend fun getTvGenres(
        @Query("language") language: String? = null
    ): TmdbGenreResponseDto

    @GET("search/keyword")
    suspend fun searchKeywords(
        @Query("query") query: String,
        @Query("page") page: Int = 1
    ): TmdbKeywordResponseDto

    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("language") language: String? = null,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbPageDto<TmdbMediaDto>

    @GET("movie/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Long,
        @Query("append_to_response") appendToResponse: String =
            "credits,release_dates,recommendations,videos",
        @Query("language") language: String? = null
    ): TmdbMovieDetailsDto

    @GET("tv/{series_id}")
    suspend fun getTvDetails(
        @Path("series_id") seriesId: Long,
        @Query("append_to_response") appendToResponse: String =
            "aggregate_credits,content_ratings,recommendations,videos",
        @Query("language") language: String? = null
    ): TmdbTvDetailsDto

    @GET("tv/{series_id}/season/{season_number}")
    suspend fun getSeasonDetails(
        @Path("series_id") seriesId: Long,
        @Path("season_number") seasonNumber: Int,
        @Query("language") language: String? = null
    ): TmdbSeasonDetailsDto

    @GET("movie/{movie_id}/recommendations")
    suspend fun getMovieRecommendations(
        @Path("movie_id") movieId: Long,
        @Query("language") language: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>

    @GET("movie/{movie_id}/similar")
    suspend fun getSimilarMovies(
        @Path("movie_id") movieId: Long,
        @Query("language") language: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>

    @GET("tv/{series_id}/recommendations")
    suspend fun getTvRecommendations(
        @Path("series_id") seriesId: Long,
        @Query("language") language: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>

    @GET("tv/{series_id}/similar")
    suspend fun getSimilarTv(
        @Path("series_id") seriesId: Long,
        @Query("language") language: String? = null,
        @Query("page") page: Int = 1
    ): TmdbPageDto<TmdbMediaDto>
}
