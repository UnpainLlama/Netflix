package com.unpainllama.netflix.navigation.graph

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.unpainllama.netflix.navigation.AppNavigator
import com.unpainllama.netflix.navigation.AppRoutes
import com.unpainllama.netflix.navigation.AppTab
import com.unpainllama.netflix.navigation.ui.DestinationScreen
import com.unpainllama.netflix.profile.data.Profile

fun NavGraphBuilder.detailsGraph(profile: Profile?, navigator: AppNavigator) {
    composable(
        route = AppRoutes.MOVIE_DETAILS,
        arguments = listOf(
            navArgument(AppRoutes.MEDIA_ID_ARGUMENT) { type = NavType.LongType },
            navArgument(AppRoutes.ORIGIN_ARGUMENT) {
                type = NavType.StringType
                defaultValue = AppRoutes.HOME
            }
        )
    ) { entry ->
        val mediaId = entry.arguments?.getLong(AppRoutes.MEDIA_ID_ARGUMENT)
        DestinationScreen(
            profile = profile,
            selectedTab = AppTab.fromRoute(entry.arguments?.getString(AppRoutes.ORIGIN_ARGUMENT)),
            navigator = navigator,
            title = "Movie details",
            message = "TMDB movie ID: ${mediaId ?: "unavailable"}"
        )
    }
    composable(
        route = AppRoutes.TV_DETAILS,
        arguments = listOf(
            navArgument(AppRoutes.MEDIA_ID_ARGUMENT) { type = NavType.LongType },
            navArgument(AppRoutes.ORIGIN_ARGUMENT) {
                type = NavType.StringType
                defaultValue = AppRoutes.HOME
            }
        )
    ) { entry ->
        val mediaId = entry.arguments?.getLong(AppRoutes.MEDIA_ID_ARGUMENT)
        DestinationScreen(
            profile = profile,
            selectedTab = AppTab.fromRoute(entry.arguments?.getString(AppRoutes.ORIGIN_ARGUMENT)),
            navigator = navigator,
            title = "TV details",
            message = "TMDB TV ID: ${mediaId ?: "unavailable"}"
        )
    }
}
