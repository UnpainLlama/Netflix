package com.unpainllama.netflix.domain.repository

import com.unpainllama.netflix.domain.model.Profile
import kotlinx.coroutines.flow.StateFlow

/** Shared profile contract; persistence implementation remains in the data layer. */
interface ProfileRepository {
    val profiles: StateFlow<List<Profile>>
    val selectedProfileId: StateFlow<String?>

    suspend fun selectProfile(profileId: String)
}
