package com.unpainllama.netflix.navigation

import android.content.Context
import androidx.navigation.NavType
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.createGraph
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppNavigatorTest {

    private fun createController(): TestNavHostController {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return TestNavHostController(context).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
            graph = createGraph(startDestination = AppRoutes.PROFILES) {
                composable(AppRoutes.PROFILES) {}
                composable(
                    AppRoutes.PROFILE_LOADING,
                    arguments = listOf(
                        navArgument(AppRoutes.PROFILE_ID_ARGUMENT) { type = NavType.StringType }
                    )
                ) {}
                composable(AppRoutes.HOME) {}
                composable(AppRoutes.SEARCH) {}
                composable(AppRoutes.MY_NETFLIX) {}
                composable(AppRoutes.HOLIDAYS) {}
                composable(AppRoutes.SHOWS) {}
                composable(AppRoutes.MOVIES) {}
                composable(AppRoutes.SETTINGS) {}
                composable(
                    AppRoutes.MOVIE_DETAILS,
                    arguments = listOf(
                        navArgument(AppRoutes.MEDIA_ID_ARGUMENT) { type = NavType.StringType },
                        navArgument(AppRoutes.ORIGIN_ARGUMENT) {
                            type = NavType.StringType
                            defaultValue = AppRoutes.HOME
                        }
                    )
                ) {}
                composable(
                    AppRoutes.TV_DETAILS,
                    arguments = listOf(
                        navArgument(AppRoutes.MEDIA_ID_ARGUMENT) { type = NavType.StringType },
                        navArgument(AppRoutes.ORIGIN_ARGUMENT) {
                            type = NavType.StringType
                            defaultValue = AppRoutes.HOME
                        }
                    )
                ) {}
            }
        }
    }

    @Test
    fun completingProfileLoadingMakesHomeTheRootDestination() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)

        navigator.openProfileLoading("profile-1")
        navigator.completeProfileLoading()

        assertEquals(AppRoutes.HOME, controller.currentDestination?.route)
        assertFalse(controller.popBackStack())
    }

    @Test
    fun tabNavigationChangesDestinationAndRetainsHomeAsBackStackRoot() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)
        navigator.completeProfileLoading()

        navigator.navigateToTab(AppTab.Search)
        assertEquals(AppRoutes.SEARCH, controller.currentDestination?.route)

        navigator.navigateToTab(AppTab.MyNetflix)
        assertEquals(AppRoutes.MY_NETFLIX, controller.currentDestination?.route)

        navigator.navigateToTab(AppTab.Home)
        assertEquals(AppRoutes.HOME, controller.currentDestination?.route)
    }

    @Test
    fun openingProfilePickerClearsTheMainTabBackStack() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)
        navigator.completeProfileLoading()
        navigator.navigateToTab(AppTab.Search)

        navigator.openProfilePicker()

        assertEquals(AppRoutes.PROFILES, controller.currentDestination?.route)
        assertFalse(controller.popBackStack())
    }

    @Test
    fun detailNavigationCarriesOriginatingTabAndMediaIdentifier() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)
        navigator.completeProfileLoading()
        navigator.navigateToTab(AppTab.Search)

        navigator.openMovieDetails("movie-42", AppTab.Search)

        assertEquals(AppRoutes.MOVIE_DETAILS, controller.currentDestination?.route)
        assertEquals(
            "movie-42",
            controller.currentBackStackEntry?.arguments?.getString(AppRoutes.MEDIA_ID_ARGUMENT)
        )
        assertEquals(
            AppRoutes.SEARCH,
            controller.currentBackStackEntry?.arguments?.getString(AppRoutes.ORIGIN_ARGUMENT)
        )
        assertNotNull(controller.previousBackStackEntry)
        assertEquals(AppRoutes.SEARCH, controller.previousBackStackEntry?.destination?.route)
    }

    @Test
    fun routeBuildersEncodeDynamicValues() {
        assertEquals(
            "profile-loading/profile%2Fone",
            AppRoutes.profileLoading("profile/one")
        )
        assertEquals(
            "movie-details/movie%2Fone?origin=search",
            AppRoutes.movieDetails("movie/one", AppRoutes.SEARCH)
        )
    }
}
