package com.unpainllama.netflix.profile

import com.unpainllama.netflix.domain.model.Profile
import com.unpainllama.netflix.domain.repository.ProfileRepository
import com.unpainllama.netflix.profile.ui.ProfileNavigationEvent
import com.unpainllama.netflix.profile.ui.ProfileStartupState
import com.unpainllama.netflix.profile.ui.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() { Dispatchers.setMain(dispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun selectingProfilePersistsSelectionAndEmitsHomeNavigation() = runTest(dispatcher) {
        val repository = FakeProfileRepository()
        val viewModel = ProfileViewModel(repository)
        val navigationEvent = async { viewModel.navigationEvents.first() }
        viewModel.selectProfile("profile-1")
        runCurrent()
        assertEquals("profile-1", repository.selectedProfileId.value)
        assertEquals(ProfileStartupState.Loading("profile-1"), viewModel.startupState.value)
        assertEquals(ProfileNavigationEvent.OpenHome, navigationEvent.await())
        assertFalse(viewModel.selectionError.value)
        viewModel.markInitialCatalogReady("profile-1")
        assertEquals(ProfileStartupState.Idle, viewModel.startupState.value)
    }

    @Test
    fun startupTimeoutReleasesOverlayAfterThreeSeconds() = runTest(dispatcher) {
        val viewModel = ProfileViewModel(FakeProfileRepository())
        viewModel.selectProfile("profile-1")
        runCurrent()
        assertTrue(viewModel.startupState.value is ProfileStartupState.Loading)
        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(ProfileStartupState.Idle, viewModel.startupState.value)
    }

    @Test
    fun staleReadinessSignalCannotDismissAnotherProfilesOverlay() = runTest(dispatcher) {
        val viewModel = ProfileViewModel(FakeProfileRepository())
        viewModel.selectProfile("profile-1")
        runCurrent()
        viewModel.selectProfile("profile-2")
        runCurrent()
        viewModel.markInitialCatalogReady("profile-1")
        assertEquals(ProfileStartupState.Loading("profile-2"), viewModel.startupState.value)
    }

    @Test
    fun failedProfileSelectionReturnsToPickerState() = runTest(dispatcher) {
        val viewModel = ProfileViewModel(FakeProfileRepository(failSelection = true))
        viewModel.selectProfile("profile-1")
        runCurrent()
        assertEquals(ProfileStartupState.Idle, viewModel.startupState.value)
        assertTrue(viewModel.selectionError.value)
    }
}

private class FakeProfileRepository(private val failSelection: Boolean = false) : ProfileRepository {
    private val profileList = (1..5).map { index ->
        Profile("profile-$index", "Profile $index", avatarKey = null)
    }
    override val profiles = MutableStateFlow(profileList)
    override val selectedProfileId = MutableStateFlow<String?>(null)

    override suspend fun selectProfile(profileId: String) {
        if (failSelection) error("selection failed")
        require(profileList.any { it.id == profileId })
        selectedProfileId.value = profileId
    }
}
