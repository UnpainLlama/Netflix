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
import org.junit.Assert.assertThrows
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
                        navArgument(AppRoutes.MEDIA_ID_ARGUMENT) { type = NavType.LongType },
                        navArgument(AppRoutes.ORIGIN_ARGUMENT) {
                            type = NavType.StringType
                            defaultValue = AppRoutes.HOME
                        }
                    )
                ) {}
                composable(
                    AppRoutes.TV_DETAILS,
                    arguments = listOf(
                        navArgument(AppRoutes.MEDIA_ID_ARGUMENT) { type = NavType.LongType },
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
    fun profileSelectionOpensHomeAndRemovesPickerFromBackStack() {
        val controller = createController()
        NavControllerAppNavigator(controller).openHomeFromProfileSelection()
        assertEquals(AppRoutes.HOME, controller.currentDestination?.route)
        assertFalse(controller.popBackStack())
    }

    @Test
    fun tabNavigationKeepsHomeAsTheMainBackStackRoot() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)
        navigator.openHomeFromProfileSelection()
        navigator.navigateToTab(AppTab.Search)
        assertEquals(AppRoutes.SEARCH, controller.currentDestination?.route)
        navigator.navigateToTab(AppTab.MyNetflix)
        assertEquals(AppRoutes.MY_NETFLIX, controller.currentDestination?.route)
        navigator.navigateToTab(AppTab.Home)
        assertEquals(AppRoutes.HOME, controller.currentDestination?.route)
    }

    @Test
    fun switchingTabsRestoresThePreviousTabNavigationStack() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)
        navigator.openHomeFromProfileSelection()
        navigator.navigateToTab(AppTab.Search)
        navigator.openMovieDetails(42L, AppTab.Search)
        navigator.navigateToTab(AppTab.MyNetflix)
        navigator.navigateToTab(AppTab.Search)
        assertEquals(AppRoutes.MOVIE_DETAILS, controller.currentDestination?.route)
        assertEquals(42L, controller.currentBackStackEntry?.arguments?.getLong(AppRoutes.MEDIA_ID_ARGUMENT))
    }

    @Test
    fun backFromDetailsReturnsToTheOriginatingTabDestination() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)
        navigator.openHomeFromProfileSelection()
        navigator.navigateToTab(AppTab.Search)
        navigator.openTvDetails(81L, AppTab.Search)
        navigator.navigateBack()
        assertEquals(AppRoutes.SEARCH, controller.currentDestination?.route)
    }

    @Test
    fun openingProfilePickerClearsAllMainAndDetailDestinations() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)
        navigator.openHomeFromProfileSelection()
        navigator.navigateToTab(AppTab.Search)
        navigator.openMovieDetails(42L, AppTab.Search)
        navigator.openProfilePicker()
        assertEquals(AppRoutes.PROFILES, controller.currentDestination?.route)
        assertFalse(controller.popBackStack())
    }

    @Test
    fun detailRoutesKeepNumericMediaIdsAndOriginatingTab() {
        val controller = createController()
        val navigator = NavControllerAppNavigator(controller)
        navigator.openHomeFromProfileSelection()
        navigator.navigateToTab(AppTab.Search)
        navigator.openMovieDetails(42L, AppTab.Search)
        assertEquals(AppRoutes.MOVIE_DETAILS, controller.currentDestination?.route)
        assertEquals(42L, controller.currentBackStackEntry?.arguments?.getLong(AppRoutes.MEDIA_ID_ARGUMENT))
        assertEquals(
            AppRoutes.SEARCH,
            controller.currentBackStackEntry?.arguments?.getString(AppRoutes.ORIGIN_ARGUMENT)
        )
        assertNotNull(controller.previousBackStackEntry)
        assertEquals(AppRoutes.SEARCH, controller.previousBackStackEntry?.destination?.route)
    }

    @Test
    fun routeBuildersEncodeStringArgumentsAndRejectInvalidMediaIds() {
        assertEquals("movie-details/42?origin=search%2Fdetails", AppRoutes.movieDetails(42L, "search/details"))
        assertEquals("tv-details/81?origin=home", AppRoutes.tvDetails(81L))
        assertThrows(IllegalArgumentException::class.java) { AppRoutes.movieDetails(0L) }
    }
}
