package com.unpainllama.netflix.navigation.graph

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.unpainllama.netflix.navigation.AppNavigator
import com.unpainllama.netflix.navigation.AppRoutes
import com.unpainllama.netflix.navigation.AppTab
import com.unpainllama.netflix.navigation.ui.DestinationContent
import com.unpainllama.netflix.navigation.ui.MainNavigationShell
import com.unpainllama.netflix.navigation.ui.MyNetflixPlaceholder
import com.unpainllama.netflix.profile.data.Profile

fun NavGraphBuilder.mainGraph(
    profile: Profile?,
    navigator: AppNavigator,
    onInitialCatalogReady: (String) -> Unit
) {
    composable(AppRoutes.HOME) {
        HomeDestination(profile, navigator, onInitialCatalogReady)
    }
    composable(AppRoutes.SEARCH) {
        MainNavigationShell(profile, AppTab.Search, navigator) {
            DestinationContent("Search", "Search experience is coming in a later slice.")
        }
    }
    composable(AppRoutes.MY_NETFLIX) {
        MainNavigationShell(profile, AppTab.MyNetflix, navigator) {
            MyNetflixPlaceholder(profile = profile, navigator = navigator)
        }
    }
}

/**
 * Slice 9 replaces the placeholder body with the Home feature. That feature receives
 * this callback and invokes it only after the hero and first catalog row are render-ready.
 */
@Composable
private fun HomeDestination(
    profile: Profile?,
    navigator: AppNavigator,
    onInitialCatalogReady: (String) -> Unit
) {
    MainNavigationShell(profile, AppTab.Home, navigator) {
        DestinationContent("Home", "Your home screen starts here.")
    }
}
