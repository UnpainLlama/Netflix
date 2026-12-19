package com.unpainllama.netflix.domain

import com.unpainllama.netflix.domain.result.AppDataError
import com.unpainllama.netflix.domain.result.AppDataException
import com.unpainllama.netflix.domain.model.MediaId
import com.unpainllama.netflix.domain.model.MediaSummary
import com.unpainllama.netflix.domain.model.MediaType
import com.unpainllama.netflix.domain.model.MovieDetails
import com.unpainllama.netflix.domain.model.TmdbCredentialInput
import com.unpainllama.netflix.domain.model.VideoTrailer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainModelTest {
    @Test
    fun mediaIdRequiresPositiveValueAndCarriesItsType() {
        assertThrows(IllegalArgumentException::class.java) {
            MediaId(0L, MediaType.Movie)
        }
        assertEquals(MediaType.Tv, MediaId(123L, MediaType.Tv).type)
        assertThrows(IllegalArgumentException::class.java) {
            MediaId(123L, MediaType.Movie).requireType(MediaType.Tv)
        }
        assertEquals(
            MediaType.Movie,
            MediaId(123L, MediaType.Movie).requireType(MediaType.Movie).type
        )
    }

    @Test
    fun mediaSummaryKeepsOptionalTmdbFieldsNullable() {
        val summary = MediaSummary(
            id = MediaId(42L, MediaType.Movie),
            title = "Example",
            overview = null,
            posterUrl = null,
            backdropUrl = null,
            releaseDate = null,
            genreIds = emptyList(),
            voteAverage = null,
            voteCount = null,
            popularity = null
        )
        assertNull(summary.overview)
        assertNull(summary.posterUrl)
        assertNull(summary.releaseDate)
    }

    @Test
    fun movieDetailsRejectsTvSummary() {
        val tvSummary = summary(MediaType.Tv)
        assertThrows(IllegalArgumentException::class.java) {
            MovieDetails(
                summary = tvSummary,
                runtimeMinutes = null,
                certification = null,
                cast = emptyList(),
                director = null,
                recommendations = emptyList(),
                trailers = emptyList(),
                tmdbPageUrl = "https://www.themoviedb.org/tv/42"
            )
        }
    }

    @Test
    fun trailerBuildsAnExternalYoutubeUrl() {
        val trailer = VideoTrailer(
            id = "video-1",
            name = "Official trailer",
            youtubeKey = "abc123",
            isOfficial = true
        )
        assertEquals("https://www.youtube.com/watch?v=abc123", trailer.externalUrl)
    }

    @Test
    fun repositoryExceptionMessageDoesNotExposeInternalErrorCodes() {
        val exception = AppDataException(AppDataError.Unexpected("private-code"))
        assertFalse(exception.message.orEmpty().contains("private-code"))
    }

    @Test
    fun credentialValueIsRedactedFromStringRepresentation() {
        val credentials = listOf(
            TmdbCredentialInput.ApiKey("secret-api-key"),
            TmdbCredentialInput.ReadAccessToken("secret-read-token")
        )
        credentials.forEach { credential ->
            assertFalse(credential.toString().contains(credential.value))
            assertTrue(credential.toString().contains("REDACTED"))
        }
        assertEquals(
            com.unpainllama.netflix.domain.model.TmdbCredentialType.ApiKeyV3,
            credentials[0].type
        )
        assertEquals(
            com.unpainllama.netflix.domain.model.TmdbCredentialType.ReadAccessTokenV4,
            credentials[1].type
        )
        assertThrows(IllegalArgumentException::class.java) {
            TmdbCredentialInput.ApiKey(" ")
        }
    }

    private fun summary(type: MediaType) = MediaSummary(
        id = MediaId(42L, type),
        title = "Example",
        overview = null,
        posterUrl = null,
        backdropUrl = null,
        releaseDate = null,
        genreIds = emptyList(),
        voteAverage = null,
        voteCount = null,
        popularity = null
    )
}
