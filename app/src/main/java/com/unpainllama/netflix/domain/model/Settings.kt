package com.unpainllama.netflix.domain.model

data class AppSettings(
    val languageTag: String,
    val regionCode: String,
    val imageQuality: ImageQuality
) {
    init {
        require(languageTag.isNotBlank()) { "Language tag must not be blank." }
        require(regionCode.isNotBlank()) { "Region code must not be blank." }
    }
}

enum class ImageQuality {
    Low,
    Standard,
    High
}

enum class TmdbCredentialType {
    ApiKeyV3,
    ReadAccessTokenV4
}

/**
 * Credential input intentionally is not a data class: generated toString/copy
 * methods would make accidental secret disclosure easier.
 */
sealed class TmdbCredentialInput protected constructor(
    open val value: String
) {
    init {
        require(value.isNotBlank()) { "TMDB credential must not be blank." }
    }

    class ApiKey(override val value: String) : TmdbCredentialInput(value)

    class ReadAccessToken(override val value: String) : TmdbCredentialInput(value)

    final override fun toString(): String = when (this) {
        is ApiKey -> "ApiKey(value=[REDACTED])"
        is ReadAccessToken -> "ReadAccessToken(value=[REDACTED])"
    }

    val type: TmdbCredentialType
        get() = when (this) {
            is ApiKey -> TmdbCredentialType.ApiKeyV3
            is ReadAccessToken -> TmdbCredentialType.ReadAccessTokenV4
        }
}

sealed interface CredentialStatus {
    data object Missing : CredentialStatus
    data class Configured(val type: TmdbCredentialType) : CredentialStatus
    data object Invalid : CredentialStatus
}

enum class CredentialRejection {
    Unauthorized,
    Forbidden,
    NetworkUnavailable,
    RemoteUnavailable,
    InvalidResponse
}

sealed interface CredentialTestResult {
    data object Accepted : CredentialTestResult
    data class Rejected(val reason: CredentialRejection) : CredentialTestResult
}

data class DatabaseStatus(
    val isAvailable: Boolean,
    val tableCounts: Map<String, Long>
) {
    init {
        require(tableCounts.keys.all { it.isNotBlank() }) {
            "Database table names must not be blank."
        }
        require(tableCounts.values.all { it >= 0L }) {
            "Database table counts cannot be negative."
        }
    }

    val totalRecords: Long
        get() = tableCounts.values.sum()
}
