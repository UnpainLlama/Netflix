package com.unpainllama.netflix.domain

import com.unpainllama.netflix.domain.fixtures.DomainFixtures
import com.unpainllama.netflix.domain.model.MediaId
import com.unpainllama.netflix.domain.model.MediaType
import com.unpainllama.netflix.domain.model.MovieDetails
import com.unpainllama.netflix.domain.model.TmdbCredentialInput
import com.unpainllama.netflix.domain.model.TmdbCredentialType
import com.unpainllama.netflix.domain.model.VideoTrailer
import com.unpainllama.netflix.domain.result.AppDataError
import com.unpainllama.netflix.domain.result.AppDataException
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
        val summary = DomainFixtures.summary(42L, MediaType.Movie, "Nullable fixture")
        assertNull(summary.overview)
        assertNull(summary.posterUrl)
        assertNull(summary.releaseDate)
    }

    @Test
    fun movieDetailsRejectsTvSummary() {
        assertThrows(IllegalArgumentException::class.java) {
            MovieDetails(
                summary = DomainFixtures.tv,
                runtimeMinutes = null,
                certification = null,
                cast = emptyList(),
                director = null,
                recommendations = emptyList(),
                trailers = emptyList(),
                tmdbPageUrl = "https://www.themoviedb.org/tv/1399"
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
    fun credentialInputsConstructAndRedactForBothSupportedTypes() {
        val apiKey = TmdbCredentialInput.ApiKey("secret-api-key")
        val readToken = TmdbCredentialInput.ReadAccessToken("secret-read-token")

        listOf(apiKey, readToken).forEach { credential ->
            assertFalse(credential.toString().contains(credential.value))
            assertTrue(credential.toString().contains("REDACTED"))
        }
        assertEquals(TmdbCredentialType.ApiKeyV3, apiKey.type)
        assertEquals(TmdbCredentialType.ReadAccessTokenV4, readToken.type)
        assertThrows(IllegalArgumentException::class.java) {
            TmdbCredentialInput.ApiKey(" ")
        }
    }
}
