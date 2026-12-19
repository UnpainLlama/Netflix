package com.unpainllama.netflix.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unpainllama.netflix.domain.model.Profile
import com.unpainllama.netflix.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

private const val PROFILE_STARTUP_TIMEOUT_MS = 3_000L

sealed interface ProfileStartupState {
    data object Idle : ProfileStartupState
    data class Loading(val profileId: String) : ProfileStartupState
}

sealed interface ProfileNavigationEvent {
    data object OpenHome : ProfileNavigationEvent
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: ProfileRepository
) : ViewModel() {
    val profiles: StateFlow<List<Profile>> = repository.profiles
    val selectedProfileId: StateFlow<String?> = repository.selectedProfileId

    private val mutableStartupState =
        MutableStateFlow<ProfileStartupState>(ProfileStartupState.Idle)
    val startupState: StateFlow<ProfileStartupState> = mutableStartupState.asStateFlow()

    private val mutableSelectionError = MutableStateFlow(false)
    val selectionError: StateFlow<Boolean> = mutableSelectionError.asStateFlow()

    private val navigationEventChannel =
        Channel<ProfileNavigationEvent>(capacity = Channel.BUFFERED)
    val navigationEvents: Flow<ProfileNavigationEvent> =
        navigationEventChannel.receiveAsFlow()

    private var selectionJob: Job? = null
    private var startupTimeoutJob: Job? = null

    fun selectProfile(profileId: String) {
        if (profiles.value.none { it.id == profileId }) return
        selectionJob?.cancel()
        startupTimeoutJob?.cancel()
        mutableSelectionError.value = false
        mutableStartupState.value = ProfileStartupState.Loading(profileId)

        startupTimeoutJob = viewModelScope.launch {
            delay(PROFILE_STARTUP_TIMEOUT_MS)
            finishStartup(profileId)
        }
        selectionJob = viewModelScope.launch {
            try {
                repository.selectProfile(profileId)
                navigationEventChannel.send(ProfileNavigationEvent.OpenHome)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                startupTimeoutJob?.cancel()
                if (mutableStartupState.value == ProfileStartupState.Loading(profileId)) {
                    mutableStartupState.value = ProfileStartupState.Idle
                }
                mutableSelectionError.value = true
            }
        }
    }

    /** Called by Home only after its hero and first catalog row are render-ready. */
    fun markInitialCatalogReady(profileId: String) {
        finishStartup(profileId)
    }

    private fun finishStartup(profileId: String) {
        if (mutableStartupState.value == ProfileStartupState.Loading(profileId)) {
            startupTimeoutJob?.cancel()
            mutableStartupState.value = ProfileStartupState.Idle
        }
    }
}
