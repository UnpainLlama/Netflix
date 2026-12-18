package com.unpainllama.netflix.navigation

import androidx.navigation.NavHostController
import com.unpainllama.netflix.core.ui.components.NavigationIcon

/** Navigation intent contract consumed by feature UI instead of NavController. */
interface AppNavigator {
    fun openProfileLoading(profileId: String)
    fun completeProfileLoading()
    fun openProfilePicker()
    fun navigateToTab(tab: AppTab)
    fun navigateToBrowse(destination: BrowseDestination)
    fun navigateToSettings()
    fun openMovieDetails(mediaId: String, origin: AppTab)
    fun openTvDetails(mediaId: String, origin: AppTab)
    fun navigateBack()
}

enum class AppTab(
    val route: String,
    val label: String,
    val icon: NavigationIcon
) {
    Home(AppRoutes.HOME, "Home", NavigationIcon.Home),
    Search(AppRoutes.SEARCH, "Search", NavigationIcon.Search),
    MyNetflix(AppRoutes.MY_NETFLIX, "My Netflix", NavigationIcon.Profile);

    companion object {
        fun fromRoute(route: String?): AppTab =
            entries.firstOrNull { it.route == route } ?: Home
    }
}

enum class BrowseDestination(val route: String) {
    Holidays(AppRoutes.HOLIDAYS),
    Shows(AppRoutes.SHOWS),
    Movies(AppRoutes.MOVIES)
}

/**
 * Production adapter. Only the navigation layer knows about NavController;
 * feature screens depend on AppNavigator so the graph can be changed independently.
 */
class NavControllerAppNavigator(
    private val navController: NavHostController
) : AppNavigator {

    override fun openProfileLoading(profileId: String) {
        navController.navigate(AppRoutes.profileLoading(profileId))
    }

    override fun completeProfileLoading() {
        navController.navigate(AppRoutes.HOME) {
            popUpTo(AppRoutes.PROFILES) { inclusive = true }
            launchSingleTop = true
        }
    }

    override fun openProfilePicker() {
        if (!navController.popBackStack(AppRoutes.PROFILES, inclusive = false)) {
            navController.navigate(AppRoutes.PROFILES) {
                popUpTo(AppRoutes.HOME) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    override fun navigateToTab(tab: AppTab) {
        navController.navigate(tab.route) {
            popUpTo(AppRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    override fun navigateToBrowse(destination: BrowseDestination) {
        navController.navigate(destination.route) {
            launchSingleTop = true
        }
    }

    override fun navigateToSettings() {
        navController.navigate(AppRoutes.SETTINGS) {
            launchSingleTop = true
        }
    }

    override fun openMovieDetails(mediaId: String, origin: AppTab) {
        navController.navigate(AppRoutes.movieDetails(mediaId, origin.route)) {
            launchSingleTop = true
        }
    }

    override fun openTvDetails(mediaId: String, origin: AppTab) {
        navController.navigate(AppRoutes.tvDetails(mediaId, origin.route)) {
            launchSingleTop = true
        }
    }

    override fun navigateBack() {
        navController.popBackStack()
    }
}
