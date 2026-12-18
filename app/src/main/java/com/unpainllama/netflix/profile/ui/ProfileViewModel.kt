package com.unpainllama.netflix.profile.ui

import androidx.lifecycle.ViewModel
import com.unpainllama.netflix.profile.data.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: ProfileRepository
) : ViewModel() {
    val profiles: StateFlow<List<com.unpainllama.netflix.profile.data.Profile>> =
        repository.profiles
    val selectedProfileId: StateFlow<String?> = repository.selectedProfileId

    fun selectProfile(profileId: String) {
        repository.selectProfile(profileId)
    }
}
