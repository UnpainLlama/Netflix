package com.unpainllama.netflix.navigation.graph

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.unpainllama.netflix.navigation.AppNavigator
import com.unpainllama.netflix.navigation.AppRoutes
import com.unpainllama.netflix.navigation.ui.ProfileLoadingScreen
import com.unpainllama.netflix.navigation.ui.ProfilePickerScreen
import com.unpainllama.netflix.profile.data.Profile
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val MAX_PROFILE_STARTUP_WAIT_MS = 3_000L

fun NavGraphBuilder.profileGraph(
    profiles: List<Profile>,
    initialCatalogReady: StateFlow<Boolean>,
    navigator: AppNavigator,
    onProfileSelected: (String) -> Unit
) {
    composable(AppRoutes.PROFILES) {
        ProfilePickerScreen(
            profiles = profiles,
            onProfileSelected = { profile ->
                onProfileSelected(profile.id)
                navigator.openProfileLoading(profile.id)
            }
        )
    }

    composable(
        route = AppRoutes.PROFILE_LOADING,
        arguments = listOf(
            navArgument(AppRoutes.PROFILE_ID_ARGUMENT) {
                type = NavType.StringType
            }
        )
    ) { entry ->
        val profileId = entry.arguments?.getString(AppRoutes.PROFILE_ID_ARGUMENT).orEmpty()
        val profile = profiles.firstOrNull { it.id == profileId }

        LaunchedEffect(profileId, profile?.id) {
            if (profile == null) {
                navigator.openProfilePicker()
            } else {
                // Home will signal readiness after its hero and first row are laid out.
                // The timeout prevents a missing/slow catalog request from trapping the user.
                withTimeoutOrNull(MAX_PROFILE_STARTUP_WAIT_MS) {
                    initialCatalogReady.first { ready -> ready }
                }
                navigator.completeProfileLoading()
            }
        }

        if (profile != null) {
            ProfileLoadingScreen(profile = profile)
        }
    }
}
