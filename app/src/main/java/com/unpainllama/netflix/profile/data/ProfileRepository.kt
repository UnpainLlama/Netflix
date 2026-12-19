package com.unpainllama.netflix.profile.data

import com.unpainllama.netflix.domain.model.Profile as DomainProfile
import com.unpainllama.netflix.domain.repository.ProfileRepository as DomainProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Compatibility aliases; the canonical models/contracts live in domain/. */
typealias Profile = DomainProfile
typealias ProfileRepository = DomainProfileRepository

/** Temporary in-memory source until the Room-backed profile implementation is delivered. */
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
