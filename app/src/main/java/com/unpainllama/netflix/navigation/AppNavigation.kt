package com.unpainllama.netflix.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.unpainllama.netflix.navigation.graph.browseGraph
import com.unpainllama.netflix.navigation.graph.detailsGraph
import com.unpainllama.netflix.navigation.graph.mainGraph
import com.unpainllama.netflix.navigation.graph.profileGraph
import com.unpainllama.netflix.navigation.graph.settingsGraph
import com.unpainllama.netflix.navigation.ui.ProfileLoadingScreen
import com.unpainllama.netflix.profile.ui.ProfileStartupState
import com.unpainllama.netflix.profile.ui.ProfileViewModel

@Composable
fun AppNavigation(profileViewModel: ProfileViewModel = hiltViewModel()) {
    val profiles by profileViewModel.profiles.collectAsState()
    val selectedProfileId by profileViewModel.selectedProfileId.collectAsState()
    val startupState by profileViewModel.startupState.collectAsState()
    val selectionError by profileViewModel.selectionError.collectAsState()
    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }
    val loadingProfile = (startupState as? ProfileStartupState.Loading)
        ?.let { state -> profiles.firstOrNull { it.id == state.profileId } }

    val navController = rememberNavController()
    val navigator = remember(navController) { NavControllerAppNavigator(navController) }

    LaunchedEffect(profileViewModel, navigator) {
        profileViewModel.navigationEvents.collect { navigator.openHomeFromProfileSelection() }
    }

    BackHandler(enabled = loadingProfile != null) {
        // Startup is non-interruptible; the ViewModel enforces the three-second cap.
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        NavHost(
            navController = navController,
            startDestination = AppRoutes.PROFILES,
            modifier = Modifier.fillMaxSize().background(Color.Black)
        ) {
            profileGraph(
                profiles = profiles,
                selectionError = selectionError,
                onProfileSelected = profileViewModel::selectProfile
            )
            mainGraph(
                profile = selectedProfile,
                navigator = navigator,
                onInitialCatalogReady = profileViewModel::markInitialCatalogReady
            )
            browseGraph(profile = selectedProfile, navigator = navigator)
            detailsGraph(profile = selectedProfile, navigator = navigator)
            settingsGraph(profile = selectedProfile, navigator = navigator)
        }
        // Home is active underneath the overlay and can load/report catalog readiness.
        if (loadingProfile != null) ProfileLoadingScreen(profile = loadingProfile)
    }
}
