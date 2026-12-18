package com.unpainllama.netflix.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import com.unpainllama.netflix.profile.ui.ProfileViewModel

@Composable
fun AppNavigation(
    profileViewModel: ProfileViewModel = hiltViewModel()
) {
    val profiles by profileViewModel.profiles.collectAsState()
    val selectedProfileId by profileViewModel.selectedProfileId.collectAsState()
    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }
    val navController = rememberNavController()
    val navigator = remember(navController) {
        NavControllerAppNavigator(navController)
    }

    NavHost(
        navController = navController,
        startDestination = AppRoutes.PROFILES,
        modifier = Modifier.fillMaxSize().background(Color.Black)
    ) {
        profileGraph(
            profiles = profiles,
            initialCatalogReady = profileViewModel.initialCatalogReady,
            navigator = navigator,
            onProfileSelected = profileViewModel::selectProfile
        )
        mainGraph(profile = selectedProfile, navigator = navigator)
        browseGraph(profile = selectedProfile, navigator = navigator)
        detailsGraph(profile = selectedProfile, navigator = navigator)
        settingsGraph(profile = selectedProfile, navigator = navigator)
    }
}
