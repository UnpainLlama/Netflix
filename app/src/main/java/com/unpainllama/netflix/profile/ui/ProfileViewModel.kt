package com.unpainllama.netflix.profile.ui

import androidx.lifecycle.ViewModel
import com.unpainllama.netflix.profile.data.Profile
import com.unpainllama.netflix.profile.data.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: ProfileRepository
) : ViewModel() {
    val profiles: StateFlow<List<Profile>> = repository.profiles
    val selectedProfileId: StateFlow<String?> = repository.selectedProfileId

    private val mutableInitialCatalogReady = MutableStateFlow(false)
    val initialCatalogReady: StateFlow<Boolean> = mutableInitialCatalogReady.asStateFlow()

    fun selectProfile(profileId: String) {
        mutableInitialCatalogReady.value = false
        repository.selectProfile(profileId)
    }

    /**
     * Called by the Home feature after its first hero and first content row are ready.
     * The profile loading route also has a hard three-second upper bound.
     */
    fun markInitialCatalogReady() {
        mutableInitialCatalogReady.value = true
    }
}
