package com.unpainllama.netflix.navigation.graph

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
    navigator: AppNavigator
) {
    composable(AppRoutes.HOME) {
        MainNavigationShell(profile, AppTab.Home, navigator) {
            DestinationContent(
                title = "Home",
                message = "Your home screen starts here."
            )
        }
    }

    composable(AppRoutes.SEARCH) {
        MainNavigationShell(profile, AppTab.Search, navigator) {
            DestinationContent(
                title = "Search",
                message = "Search experience is coming in a later slice."
            )
        }
    }

    composable(AppRoutes.MY_NETFLIX) {
        MainNavigationShell(profile, AppTab.MyNetflix, navigator) {
            MyNetflixPlaceholder(profile = profile, navigator = navigator)
        }
    }
}
