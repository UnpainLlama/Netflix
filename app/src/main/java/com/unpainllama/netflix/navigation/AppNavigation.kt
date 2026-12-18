package com.unpainllama.netflix.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.unpainllama.netflix.core.ui.components.AppNavigationItem
import com.unpainllama.netflix.core.ui.components.FloatingBottomNavigation
import com.unpainllama.netflix.core.ui.components.NavigationIcon
import com.unpainllama.netflix.core.ui.components.NetflixTopBar
import com.unpainllama.netflix.core.ui.components.TopBarAction
import com.unpainllama.netflix.core.ui.components.TopBarIcon
import com.unpainllama.netflix.profile.data.Profile
import com.unpainllama.netflix.profile.ui.ProfileViewModel
import kotlinx.coroutines.delay

private val NetflixRed = Color(0xFFE50914)
private val ScreenBlack = Color(0xFF050505)
private val MutedWhite = Color(0xFFB3B3B3)
private val PlaceholderAvatar = Color(0xFF3B3B3B)

private enum class MainTab(
    val route: String,
    val label: String,
    val icon: NavigationIcon
) {
    Home(AppRoutes.HOME, "Home", NavigationIcon.Home),
    Search(AppRoutes.SEARCH, "Search", NavigationIcon.Search),
    MyNetflix(AppRoutes.MY_NETFLIX, "My Netflix", NavigationIcon.Profile);

    companion object {
        fun fromRoute(route: String?): MainTab =
            entries.firstOrNull { it.route == route } ?: Home
    }
}

/**
 * Root navigation entry point. Profile state is supplied by a Hilt ViewModel;
 * screens no longer construct data repositories or own navigation-stage state.
 */
@Composable
fun AppNavigation(
    profileViewModel: ProfileViewModel = hiltViewModel()
) {
    val profiles by profileViewModel.profiles.collectAsState()
    val selectedProfileId by profileViewModel.selectedProfileId.collectAsState()
    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = AppRoutes.PROFILES,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(AppRoutes.PROFILES) {
            ProfilePickerScreen(
                profiles = profiles,
                onProfileSelected = { profile ->
                    profileViewModel.selectProfile(profile.id)
                    navController.navigate(AppRoutes.profileLoading(profile.id))
                }
            )
        }

        composable(
            route = AppRoutes.PROFILE_LOADING,
            arguments = listOf(
                navArgument(AppRoutes.PROFILE_ID_ARGUMENT) {
                    type = NavType.StringType
                }
            )
        ) { entry ->
            val profileId = entry.arguments?.getString(AppRoutes.PROFILE_ID_ARGUMENT).orEmpty()
            val profile = profiles.firstOrNull { it.id == profileId }

            LaunchedEffect(profileId, profile?.id) {
                if (profile == null) {
                    navController.navigate(AppRoutes.PROFILES) {
                        popUpTo(AppRoutes.PROFILE_LOADING) { inclusive = true }
                        launchSingleTop = true
                    }
                } else {
                    // Temporary transition; a later slice will wait for initial catalog data.
                    delay(900)
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.PROFILES) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            if (profile != null) {
                ProfileLoadingScreen(profile = profile)
            } else {
                LoadingPlaceholder()
            }
        }

        composable(AppRoutes.HOME) {
            MainShell(
                profile = selectedProfile,
                selectedTab = MainTab.Home,
                navController = navController,
                onSwitchProfile = { navController.returnToProfiles() }
            ) {
                DestinationContent(
                    title = "Home",
                    message = "Your home screen starts here."
                )
            }
        }

        composable(AppRoutes.SEARCH) {
            MainShell(
                profile = selectedProfile,
                selectedTab = MainTab.Search,
                navController = navController,
                onSwitchProfile = { navController.returnToProfiles() }
            ) {
                DestinationContent(
                    title = "Search",
                    message = "Search experience is coming in a later slice."
                )
            }
        }

        composable(AppRoutes.MY_NETFLIX) {
            MainShell(
                profile = selectedProfile,
                selectedTab = MainTab.MyNetflix,
                navController = navController,
                onSwitchProfile = { navController.returnToProfiles() }
            ) {
                MyNetflixPlaceholder(
                    profile = selectedProfile,
                    onSwitchProfile = { navController.returnToProfiles() }
                )
            }
        }

        composable(AppRoutes.HOLIDAYS) {
            DestinationRoute(
                profile = selectedProfile,
                selectedTab = MainTab.Home,
                navController = navController,
                title = "Holiday Wonderland",
                message = "Holiday browsing destination."
            )
        }

        composable(AppRoutes.SHOWS) {
            DestinationRoute(
                profile = selectedProfile,
                selectedTab = MainTab.Home,
                navController = navController,
                title = "Shows",
                message = "TV browsing destination."
            )
        }

        composable(AppRoutes.MOVIES) {
            DestinationRoute(
                profile = selectedProfile,
                selectedTab = MainTab.Home,
                navController = navController,
                title = "Movies",
                message = "Movie browsing destination."
            )
        }

        composable(AppRoutes.SETTINGS) {
            DestinationRoute(
                profile = selectedProfile,
                selectedTab = MainTab.MyNetflix,
                navController = navController,
                title = "App Settings",
                message = "Application preferences and TMDB configuration."
            )
        }

        composable(
            route = AppRoutes.MOVIE_DETAILS,
            arguments = listOf(
                navArgument(AppRoutes.MEDIA_ID_ARGUMENT) { type = NavType.StringType },
                navArgument(AppRoutes.ORIGIN_ARGUMENT) {
                    type = NavType.StringType
                    defaultValue = AppRoutes.HOME
                }
            )
        ) { entry ->
            DestinationRoute(
                profile = selectedProfile,
                selectedTab = MainTab.fromRoute(entry.arguments?.getString(AppRoutes.ORIGIN_ARGUMENT)),
                navController = navController,
                title = "Movie details",
                message = "TMDB movie ID: ${entry.arguments?.getString(AppRoutes.MEDIA_ID_ARGUMENT).orEmpty()}"
            )
        }

        composable(
            route = AppRoutes.TV_DETAILS,
            arguments = listOf(
                navArgument(AppRoutes.MEDIA_ID_ARGUMENT) { type = NavType.StringType },
                navArgument(AppRoutes.ORIGIN_ARGUMENT) {
                    type = NavType.StringType
                    defaultValue = AppRoutes.HOME
                }
            )
        ) { entry ->
            DestinationRoute(
                profile = selectedProfile,
                selectedTab = MainTab.fromRoute(entry.arguments?.getString(AppRoutes.ORIGIN_ARGUMENT)),
                navController = navController,
                title = "TV details",
                message = "TMDB TV ID: ${entry.arguments?.getString(AppRoutes.MEDIA_ID_ARGUMENT).orEmpty()}"
            )
        }
    }
}

private fun NavHostController.returnToProfiles() {
    navigate(AppRoutes.PROFILES) {
        popUpTo(AppRoutes.HOME) { inclusive = true }
        launchSingleTop = true
    }
}

@Composable
private fun DestinationRoute(
    profile: Profile?,
    selectedTab: MainTab,
    navController: NavHostController,
    title: String,
    message: String
) {
    MainShell(
        profile = profile,
        selectedTab = selectedTab,
        navController = navController,
        onSwitchProfile = { navController.returnToProfiles() }
    ) {
        DestinationContent(title = title, message = message)
    }
}

@Composable
private fun MainShell(
    profile: Profile?,
    selectedTab: MainTab,
    navController: NavHostController,
    onSwitchProfile: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(ScreenBlack)) {
        NetflixTopBar(
            title = "Netflix",
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
            actions = listOf(
                TopBarAction(
                    id = "downloads",
                    contentDescription = "Downloads",
                    icon = TopBarIcon.Downloads,
                    onClick = {}
                ),
                TopBarAction(
                    id = "notifications",
                    contentDescription = "Notifications",
                    icon = TopBarIcon.Notifications,
                    onClick = {}
                )
            )
        )

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            content()
        }

        FloatingBottomNavigation(
            items = MainTab.entries.map { tab ->
                AppNavigationItem(
                    route = tab.route,
                    label = tab.label,
                    selected = tab == selectedTab,
                    icon = tab.icon
                )
            },
            onItemSelected = { item ->
                navController.navigate(item.route) {
                    popUpTo(AppRoutes.HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        )
    }
}

@Composable
private fun DestinationContent(title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            color = MutedWhite,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MyNetflixPlaceholder(
    profile: Profile?,
    onSwitchProfile: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DestinationContent(
            title = "My Netflix",
            message = "Your profile and saved titles will appear here."
        )
        if (profile != null) {
            Spacer(Modifier.height(18.dp))
            ProfileAvatar(
                profile = profile,
                size = 48.dp,
                modifier = Modifier.clickable(onClick = onSwitchProfile)
            )
        }
    }
}

@Composable
private fun ProfilePickerScreen(
    profiles: List<Profile>,
    onProfileSelected: (Profile) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBlack)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "NETFLIX",
            color = NetflixRed,
            fontSize = 25.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.height(42.dp))
        Text(
            text = "Who's watching?",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(30.dp))

        profiles.chunked(3).forEach { profileRow ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 26.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                profileRow.forEach { profile ->
                    ProfileTile(profile = profile, onClick = { onProfileSelected(profile) })
                }
                repeat(3 - profileRow.size) {
                    Spacer(Modifier.width(112.dp))
                }
            }
        }

        if (profiles.size < 5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                AddProfilePlaceholder()
            }
        }
    }
}

@Composable
private fun ProfileTile(profile: Profile, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(112.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ProfileAvatar(profile = profile, size = 88.dp)
        Spacer(Modifier.height(9.dp))
        Text(
            text = profile.displayName,
            color = MutedWhite,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileAvatar(
    profile: Profile,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(PlaceholderAvatar),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = profile.displayName.trim().take(1).uppercase().ifBlank { "?" },
            color = Color.White,
            fontSize = (size.value * 0.34f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AddProfilePlaceholder() {
    Column(
        modifier = Modifier.width(112.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(88.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF262626)),
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = MutedWhite, fontSize = 42.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(9.dp))
        Text("Add Profile", color = MutedWhite, fontSize = 14.sp)
    }
}

@Composable
private fun ProfileLoadingScreen(profile: Profile) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ProfileAvatar(profile = profile, size = 104.dp)
            Spacer(Modifier.height(26.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(34.dp),
                color = NetflixRed,
                trackColor = Color(0xFF333333),
                strokeWidth = 3.dp
            )
        }
    }
}

@Composable
private fun LoadingPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = NetflixRed)
    }
}
