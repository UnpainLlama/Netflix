package com.unpainllama.netflix.domain.model

/** Local profile identity; no account/authentication fields are in scope. */
data class Profile(
    val id: String,
    val displayName: String,
    val avatarKey: String?,
    val isKidsProfile: Boolean = false
) {
    init {
        require(id.isNotBlank()) { "Profile ID must not be blank." }
        require(displayName.isNotBlank()) { "Profile display name must not be blank." }
    }
}
