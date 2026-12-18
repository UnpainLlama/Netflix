package com.unpainllama.netflix.profile.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.update

/**
 * Profile data boundary. Replace the local implementation with Room or an account API
 * without changing the profile picker or navigation UI.
 */
data class Profile(
    val id: String,
    val displayName: String,
    val avatarKey: String?,
    val isKidsProfile: Boolean = false
)

interface ProfileRepository {
    val profiles: StateFlow<List<Profile>>
    val selectedProfileId: StateFlow<String?>

    fun selectProfile(profileId: String)
}

/**
 * Temporary local source used until profile persistence/account services are connected.
 * Avatar keys intentionally resolve to neutral UI placeholders.
 */
@Singleton
class LocalProfileRepository @Inject constructor() : ProfileRepository {
    private val initialProfiles = (1..5).map { index ->
        Profile(
            id = "local-profile-$index",
            displayName = "Profile $index",
            avatarKey = null
        )
    }

    private val mutableProfiles = MutableStateFlow(initialProfiles)
    private val mutableSelectedProfileId = MutableStateFlow<String?>(null)

    override val profiles: StateFlow<List<Profile>> = mutableProfiles.asStateFlow()
    override val selectedProfileId: StateFlow<String?> = mutableSelectedProfileId.asStateFlow()

    override fun selectProfile(profileId: String) {
        if (mutableProfiles.value.any { it.id == profileId }) {
            mutableSelectedProfileId.value = profileId
        }
    }
}
