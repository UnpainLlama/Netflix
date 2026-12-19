package com.unpainllama.netflix.domain.result

/** Shared immutable screen loading state. Compose receives no raw transport exceptions. */
sealed interface UiLoadState<out T> {
    data object Loading : UiLoadState<Nothing>
    data class Content<T>(val value: T) : UiLoadState<T>
    data object Empty : UiLoadState<Nothing>
    data class CredentialRequired(val message: String) : UiLoadState<Nothing>
    data class Error(
        val message: String,
        val retryable: Boolean,
        val cause: AppDataError
    ) : UiLoadState<Nothing>
}
