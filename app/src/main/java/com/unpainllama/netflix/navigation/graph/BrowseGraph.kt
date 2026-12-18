package com.unpainllama.netflix.navigation.graph

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.unpainllama.netflix.navigation.AppNavigator
import com.unpainllama.netflix.navigation.AppRoutes
import com.unpainllama.netflix.navigation.AppTab
import com.unpainllama.netflix.navigation.ui.DestinationScreen
import com.unpainllama.netflix.profile.data.Profile

fun NavGraphBuilder.browseGraph(
    profile: Profile?,
    navigator: AppNavigator
) {
    composable(AppRoutes.HOLIDAYS) {
        DestinationScreen(
            profile = profile,
            selectedTab = AppTab.Home,
            navigator = navigator,
            title = "Holiday Wonderland",
            message = "Holiday browsing destination."
        )
    }

    composable(AppRoutes.SHOWS) {
        DestinationScreen(
            profile = profile,
            selectedTab = AppTab.Home,
            navigator = navigator,
            title = "Shows",
            message = "TV browsing destination."
        )
    }

    composable(AppRoutes.MOVIES) {
        DestinationScreen(
            profile = profile,
            selectedTab = AppTab.Home,
            navigator = navigator,
            title = "Movies",
            message = "Movie browsing destination."
        )
    }
}
