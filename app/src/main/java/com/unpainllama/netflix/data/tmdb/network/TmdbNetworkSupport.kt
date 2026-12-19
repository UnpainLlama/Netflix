package com.unpainllama.netflix.data.tmdb.network

import com.unpainllama.netflix.domain.model.TmdbCredentialInput
import com.unpainllama.netflix.domain.model.TmdbCredentialType
import com.unpainllama.netflix.domain.result.AppDataError
import com.unpainllama.netflix.domain.result.AppDataException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OkHttp reads a synchronous in-memory snapshot. The encrypted DataStore/Keystore
 * implementation in Slice 7 updates this snapshot after credential reads/mutations.
 */
fun interface TmdbCredentialProvider {
    fun currentCredential(): TmdbCredentialInput?
}

@Singleton
class MissingTmdbCredentialProvider @Inject constructor() : TmdbCredentialProvider {
    override fun currentCredential(): TmdbCredentialInput? = null
}

/** Provider used by a temporary client to test an unsaved credential. */
class FixedTmdbCredentialProvider(
    private val credential: TmdbCredentialInput
) : TmdbCredentialProvider {
    override fun currentCredential(): TmdbCredentialInput = credential
}

/**
 * v3 credentials use the api_key query parameter; v4 credentials use Bearer auth.
 * Stale credentials supplied by callers are always removed before applying the current one.
 * This interceptor never logs URLs, headers, or credential contents.
 */
class TmdbAuthenticationInterceptor(
    private val credentialProvider: TmdbCredentialProvider
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(applyAuthentication(chain.request()))

    internal fun applyAuthentication(request: Request): Request {
        val credential = credentialProvider.currentCredential()
        val urlBuilder = request.url.newBuilder().removeAllQueryParameters(API_KEY_PARAMETER)
        val builder = request.newBuilder()
            .removeHeader(AUTHORIZATION_HEADER)
            .header(ACCEPT_HEADER, "application/json")

        if (credential == null) return builder.url(urlBuilder.build()).build()

        return when (credential.type) {
            TmdbCredentialType.ApiKeyV3 -> builder
                .url(urlBuilder.setQueryParameter(API_KEY_PARAMETER, credential.value).build())
                .build()
            TmdbCredentialType.ReadAccessTokenV4 -> builder
                .url(urlBuilder.build())
                .header(AUTHORIZATION_HEADER, "Bearer ${credential.value}")
                .build()
        }
    }

    private companion object {
        const val API_KEY_PARAMETER = "api_key"
        const val AUTHORIZATION_HEADER = "Authorization"
        const val ACCEPT_HEADER = "Accept"
    }
}

/** Converts transport errors into stable, safe errors for domain repositories. */
class TmdbErrorMapper {
    fun map(throwable: Throwable): AppDataError {
        if (throwable is CancellationException) throw throwable

        return when (throwable) {
            is HttpException -> mapHttpException(throwable)
            is SerializationException -> AppDataError.InvalidResponse
            is IOException -> AppDataError.NetworkUnavailable
            is IllegalArgumentException -> AppDataError.InvalidResponse
            else -> AppDataError.Unexpected(throwable::class.simpleName)
        }
    }

    fun asAppDataException(throwable: Throwable): AppDataException =
        AppDataException(map(throwable))

    private fun mapHttpException(exception: HttpException): AppDataError =
        when (exception.code()) {
            401 -> AppDataError.Unauthorized
            403 -> AppDataError.Forbidden
            404 -> AppDataError.NotFound
            429 -> AppDataError.RateLimited(
                exception.response()?.headers()?.get("Retry-After")?.toLongOrNull()
            )
            in 500..599 -> AppDataError.RemoteUnavailable
            else -> AppDataError.Unexpected("HTTP_${exception.code()}")
        }
}
