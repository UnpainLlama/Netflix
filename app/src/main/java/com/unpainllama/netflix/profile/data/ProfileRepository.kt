package com.unpainllama.netflix.profile.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** UI observes profile state and selects a profile through a suspendable repository operation. */
data class Profile(
    val id: String,
    val displayName: String,
    val avatarKey: String?,
    val isKidsProfile: Boolean = false
)

interface ProfileRepository {
    val profiles: StateFlow<List<Profile>>
    val selectedProfileId: StateFlow<String?>
    suspend fun selectProfile(profileId: String)
}

/** Temporary local source until Room-backed profile persistence is connected. */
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

    override suspend fun selectProfile(profileId: String) {
        require(mutableProfiles.value.any { it.id == profileId }) {
            "Cannot select a profile that is not present in the repository."
        }
        mutableSelectedProfileId.value = profileId
    }
}
