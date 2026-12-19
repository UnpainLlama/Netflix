package com.unpainllama.netflix.data.tmdb

import com.unpainllama.netflix.data.tmdb.dto.TmdbCastDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbContentRatingDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbContentRatingsDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbCreatedByDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbCrewDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbCreditsDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbMediaDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbGenreDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbGenreResponseDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbEpisodeDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbMovieDetailsDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbReleaseCountryDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbReleaseDateDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbReleaseDatesContainerDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbSeasonDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbTvDetailsDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbVideoDto
import com.unpainllama.netflix.data.tmdb.dto.TmdbVideosDto
import com.unpainllama.netflix.data.tmdb.mapping.TmdbDomainMapper
import com.unpainllama.netflix.data.tmdb.mapping.TmdbImageUrlFactory
import com.unpainllama.netflix.data.tmdb.network.FixedTmdbCredentialProvider
import com.unpainllama.netflix.data.tmdb.network.TmdbAuthenticationInterceptor
import com.unpainllama.netflix.data.tmdb.network.TmdbCredentialProvider
import com.unpainllama.netflix.data.tmdb.network.TmdbErrorMapper
import com.unpainllama.netflix.data.tmdb.query.CatalogQueryPolicy
import com.unpainllama.netflix.data.tmdb.query.KeywordLookupRequiredException
import com.unpainllama.netflix.data.tmdb.query.TmdbDiscoverQueryBuilder
import com.unpainllama.netflix.domain.catalog.CatalogFilter
import com.unpainllama.netflix.domain.catalog.CatalogMediaScope
import com.unpainllama.netflix.domain.catalog.CatalogQuery
import com.unpainllama.netflix.domain.catalog.CatalogSort
import com.unpainllama.netflix.domain.catalog.CatalogSource
import com.unpainllama.netflix.domain.model.ImageQuality
import com.unpainllama.netflix.domain.model.MediaType
import com.unpainllama.netflix.domain.model.TmdbCredentialInput
import com.unpainllama.netflix.domain.result.AppDataError
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate

class TmdbNetworkingTest {
    @Test
    fun v3AndV4CredentialsUseMutuallyExclusiveAuthMechanisms() {
        val request = Request.Builder()
            .url("https://api.themoviedb.org/3/configuration?api_key=stale&language=en-US")
            .header("Authorization", "Bearer stale")
            .build()

        val v3 = TmdbAuthenticationInterceptor(
            FixedTmdbCredentialProvider(TmdbCredentialInput.ApiKey("test-v3"))
        ).applyAuthentication(request)
        assertEquals("test-v3", v3.url.queryParameter("api_key"))
        assertNull(v3.header("Authorization"))
        assertEquals("en-US", v3.url.queryParameter("language"))

        val v4 = TmdbAuthenticationInterceptor(
            FixedTmdbCredentialProvider(TmdbCredentialInput.ReadAccessToken("test-v4"))
        ).applyAuthentication(request)
        assertNull(v4.url.queryParameter("api_key"))
        assertEquals("Bearer test-v4", v4.header("Authorization"))

        val missing = TmdbAuthenticationInterceptor(TmdbCredentialProvider { null })
            .applyAuthentication(request)
        assertNull(missing.url.queryParameter("api_key"))
        assertNull(missing.header("Authorization"))
    }

    @Test
    fun httpErrorsAndRetryAfterMapToSafeDomainErrors() {
        assertEquals(AppDataError.Unauthorized, errorMapper().map(httpError(401)))
        assertEquals(AppDataError.Forbidden, errorMapper().map(httpError(403)))
        assertEquals(AppDataError.NotFound, errorMapper().map(httpError(404)))
        assertEquals(AppDataError.RemoteUnavailable, errorMapper().map(httpError(503)))

        val body = "{}".toResponseBody("application/json".toMediaType())
        val raw = okhttp3.Response.Builder()
            .request(Request.Builder().url("https://api.themoviedb.org/3/test").build())
            .protocol(Protocol.HTTP_1_1)
            .code(429)
            .message("Too Many Requests")
            .header("Retry-After", "37")
            .body(body)
            .build()
        val response = Response.error<Any>(body, raw)
        assertEquals(AppDataError.RateLimited(37L), errorMapper().map(HttpException(response)))
    }

    @Test
    fun cancellationIsNotSwallowedAndNetworkSerializationErrorsAreNormalized() {
        assertThrows(CancellationException::class.java) {
            errorMapper().map(CancellationException("cancelled"))
        }
        assertEquals(AppDataError.NetworkUnavailable, errorMapper().map(IOException("private URL")))
        assertEquals(AppDataError.InvalidResponse, errorMapper().map(SerializationException("bad json")))
    }

    @Test
    fun dtoFixtureDeserializesMixedMediaAndKeepsPagingMetadata() {
        val fixture = """
            {
              "page": 2, "total_pages": 4, "total_results": 75,
              "results": [
                {"id": 10, "media_type": "movie", "title": "Test movie"},
                {"id": 20, "media_type": "tv", "name": "Test show"},
                {"id": 30, "media_type": "person", "name": "Person"}
              ]
            }
        """.trimIndent()
        val json = Json { ignoreUnknownKeys = true }
        val page = json.decodeFromString<com.unpainllama.netflix.data.tmdb.dto.TmdbPageDto<TmdbMediaDto>>(fixture)
        assertEquals(2, page.page)
        assertEquals(4, page.totalPages)
        assertEquals(75, page.totalResults)
        assertEquals("tv", page.results[1].mediaType)
    }

    @Test
    fun mixedMapperExcludesPeopleAndKeepsCorrectMediaType() {
        val mapper = mapper()
        val movie = mapper.mapMultiMedia(TmdbMediaDto(id = 1, mediaType = "movie", title = "Film"), ImageQuality.Standard)
        val tv = mapper.mapMultiMedia(TmdbMediaDto(id = 2, mediaType = "tv", name = "Show"), ImageQuality.Standard)
        val person = mapper.mapMultiMedia(TmdbMediaDto(id = 3, mediaType = "person", name = "Person"), ImageQuality.Standard)
        assertEquals(MediaType.Movie, movie?.id?.type)
        assertEquals(MediaType.Tv, tv?.id?.type)
        assertNull(person)
    }

    @Test
    fun movieAndTvDetailsMapRegionCastCreatorsAndTrailerRules() {
        val mapper = mapper()
        val movie = mapper.mapMovieDetails(
            TmdbMovieDetailsDto(
                id = 603,
                title = "Movie",
                runtime = 115,
                credits = TmdbCreditsDto(
                    cast = listOf(TmdbCastDto(id = 5, name = "Actor")),
                    crew = listOf(TmdbCrewDto(id = 6, name = "Director", job = "Director"))
                ),
                releaseDates = TmdbReleaseDatesContainerDto(
                    listOf(TmdbReleaseCountryDto("ZA", listOf(TmdbReleaseDateDto("13"))))
                ),
                videos = TmdbVideosDto(
                    listOf(TmdbVideoDto("video", "Trailer", "key", "YouTube", "Trailer", true))
                )
            ),
            regionCode = "ZA",
            quality = ImageQuality.Standard
        )
        assertEquals("13", movie.certification)
        assertEquals("Director", movie.director)
        assertEquals(1, movie.cast.size)
        assertEquals("https://www.youtube.com/watch?v=key", movie.trailers.single().externalUrl)

        val tv = mapper.mapTvDetails(
            TmdbTvDetailsDto(
                id = 1399,
                name = "Series",
                createdBy = listOf(TmdbCreatedByDto(id = 7, name = "Creator")),
                contentRatings = TmdbContentRatingsDto(listOf(TmdbContentRatingDto("ZA", "16"))),
                seasons = listOf(
                    TmdbSeasonDto(id = 11, name = "Specials", seasonNumber = 0),
                    TmdbSeasonDto(id = 12, name = "Season 1", seasonNumber = 1)
                )
            ),
            regionCode = "ZA",
            quality = ImageQuality.High
        )
        assertEquals(listOf("Creator"), tv.creators)
        assertEquals(listOf(0, 1), tv.seasons.map { it.seasonNumber })
        assertEquals("16", tv.certification)
    }

    @Test
    fun genreAndEpisodeMappingKeepsOnlyValidDataAndSelectedSeason() {
        val mapper = mapper()
        val genres = mapper.mapGenres(
            TmdbGenreResponseDto(
                listOf(
                    TmdbGenreDto(id = 28, name = "Action"),
                    TmdbGenreDto(id = 0, name = "Invalid"),
                    TmdbGenreDto(id = 35, name = " ")
                )
            )
        )
        assertEquals(listOf("Action"), genres.map { it.name })

        val episodes = mapper.mapEpisodes(
            seasonNumber = 2,
            dtos = listOf(
                TmdbEpisodeDto(
                    id = 55,
                    name = "Episode title",
                    seasonNumber = 99,
                    episodeNumber = 1,
                    overview = null,
                    runtime = null,
                    stillPath = null
                ),
                TmdbEpisodeDto(id = 0, name = "Invalid", episodeNumber = 2)
            ),
            quality = ImageQuality.Standard
        )
        assertEquals(1, episodes.size)
        assertEquals(2, episodes.single().seasonNumber)
        assertEquals(1, episodes.single().episodeNumber)
        assertNull(episodes.single().overview)
        assertNull(episodes.single().runtimeMinutes)
        assertNull(episodes.single().stillUrl)
    }

    @Test
    fun discoverRejectsUnsupportedRuntimeSorting() {
        val builder = TmdbDiscoverQueryBuilder(CatalogQueryPolicy(8.0, 200, 45))
        assertTrue(
            runCatching {
                builder.build(
                    CatalogQuery(
                        mediaScope = CatalogMediaScope.Movie,
                        sort = CatalogSort.RuntimeAscending
                    ),
                    languageTag = "en-US",
                    regionCode = "US"
                )
            }.isFailure
        )
    }

    @Test
    fun imageSizeMatrixAndNullArtworkAreConsistent() {
        val images = TmdbImageUrlFactory()
        assertEquals("https://image.tmdb.org/t/p/w185/p.jpg", images.poster("/p.jpg", ImageQuality.Low))
        assertEquals("https://image.tmdb.org/t/p/w342/p.jpg", images.poster("/p.jpg", ImageQuality.Standard))
        assertEquals("https://image.tmdb.org/t/p/w500/p.jpg", images.poster("/p.jpg", ImageQuality.High))
        assertEquals("https://image.tmdb.org/t/p/w780/b.jpg", images.backdrop("/b.jpg", ImageQuality.Low))
        assertEquals("https://image.tmdb.org/t/p/w1280/b.jpg", images.backdrop("/b.jpg", ImageQuality.High))
        assertNull(images.poster(null, ImageQuality.Standard))
    }

    @Test
    fun catalogQueriesUseTypedFiltersAndResolveKeywordsBeforeDiscover() {
        val builder = TmdbDiscoverQueryBuilder(
            CatalogQueryPolicy(8.0, 200, 45),
            today = { LocalDate.parse("2026-12-19") }
        )
        val request = builder.build(
            CatalogQuery(
                mediaScope = CatalogMediaScope.Movie,
                filters = listOf(
                    CatalogFilter.GenreIds(setOf(28, 12)),
                    CatalogFilter.OriginCountry("ZA"),
                    CatalogFilter.RuntimeRange(90, 150),
                    CatalogFilter.YearRange(2020, 2024),
                    CatalogFilter.Quality()
                ),
                sort = CatalogSort.ReleaseDateDescending
            ),
            languageTag = "en-ZA",
            regionCode = "ZA"
        )
        assertEquals("discover/movie", request.path)
        assertEquals("12|28", request.query["with_genres"])
        assertEquals("200", request.query["vote_count.gte"])
        assertEquals("primary_release_date.desc", request.query["sort_by"])

        assertThrows(KeywordLookupRequiredException::class.java) {
            builder.build(
                CatalogQuery(
                    mediaScope = CatalogMediaScope.Movie,
                    filters = listOf(CatalogFilter.KeywordText("Christmas"))
                ),
                "en-ZA",
                "ZA"
            )
        }
    }

    private fun mapper() = TmdbDomainMapper(TmdbImageUrlFactory())
    private fun errorMapper() = TmdbErrorMapper()
    private fun httpError(code: Int): HttpException {
        val body = "{}".toResponseBody("application/json".toMediaType())
        return HttpException(Response.error<Any>(code, body))
    }
}
