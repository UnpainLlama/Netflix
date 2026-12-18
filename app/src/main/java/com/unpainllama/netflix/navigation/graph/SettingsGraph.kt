package com.unpainllama.netflix.navigation.graph

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.unpainllama.netflix.navigation.AppNavigator
import com.unpainllama.netflix.navigation.AppRoutes
import com.unpainllama.netflix.navigation.AppTab
import com.unpainllama.netflix.navigation.ui.DestinationScreen
import com.unpainllama.netflix.profile.data.Profile

fun NavGraphBuilder.settingsGraph(
    profile: Profile?,
    navigator: AppNavigator
) {
    composable(AppRoutes.SETTINGS) {
        DestinationScreen(
            profile = profile,
            selectedTab = AppTab.MyNetflix,
            navigator = navigator,
            title = "App Settings",
            message = "Application preferences and TMDB configuration."
        )
    }
}
