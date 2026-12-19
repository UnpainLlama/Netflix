package com.unpainllama.netflix.domain.result

/** Stable, transport-independent errors that may be translated into user-facing copy. */
sealed interface AppDataError {
    data object CredentialRequired : AppDataError
    data object Unauthorized : AppDataError
    data object Forbidden : AppDataError
    data object NotFound : AppDataError
    data class RateLimited(val retryAfterSeconds: Long?) : AppDataError
    data object NetworkUnavailable : AppDataError
    data object RemoteUnavailable : AppDataError
    data object InvalidResponse : AppDataError
    data class Unexpected(val code: String?) : AppDataError
}

/** Repository exception wrapper. Its message never contains request or credential data. */
class AppDataException(
    val error: AppDataError
) : Exception("Application data request failed.")
