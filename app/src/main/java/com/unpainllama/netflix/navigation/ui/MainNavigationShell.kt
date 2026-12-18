package com.unpainllama.netflix.navigation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unpainllama.netflix.core.ui.components.AppNavigationItem
import com.unpainllama.netflix.core.ui.components.FloatingBottomNavigation
import com.unpainllama.netflix.core.ui.components.NetflixTopBar
import com.unpainllama.netflix.core.ui.components.TopBarAction
import com.unpainllama.netflix.core.ui.components.TopBarIcon
import com.unpainllama.netflix.navigation.AppNavigator
import com.unpainllama.netflix.navigation.AppTab
import com.unpainllama.netflix.profile.data.Profile

private val ScreenBlack = Color(0xFF050505)
private val MutedWhite = Color(0xFFB3B3B3)
private val PlaceholderAvatar = Color(0xFF3B3B3B)

@Composable
fun MainNavigationShell(
    profile: Profile?,
    selectedTab: AppTab,
    navigator: AppNavigator,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(ScreenBlack)) {
        NetflixTopBar(
            title = "Netflix",
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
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
            modifier = Modifier.navigationBarsPadding(),
            items = AppTab.entries.map { tab ->
                AppNavigationItem(
                    route = tab.route,
                    label = tab.label,
                    selected = tab == selectedTab,
                    icon = tab.icon
                )
            },
            onItemSelected = { item ->
                navigator.navigateToTab(AppTab.fromRoute(item.route))
            }
        )
    }
}

@Composable
fun DestinationContent(title: String, message: String) {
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
fun MyNetflixPlaceholder(profile: Profile?, navigator: AppNavigator) {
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
                modifier = Modifier.clickable { navigator.openProfilePicker() }
            )
        }
    }
}

@Composable
fun DestinationScreen(
    profile: Profile?,
    selectedTab: AppTab,
    navigator: AppNavigator,
    title: String,
    message: String
) {
    MainNavigationShell(
        profile = profile,
        selectedTab = selectedTab,
        navigator = navigator
    ) {
        DestinationContent(title = title, message = message)
    }
}
