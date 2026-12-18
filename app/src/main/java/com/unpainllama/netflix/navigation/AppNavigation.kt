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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unpainllama.netflix.profile.data.LocalProfileRepository
import com.unpainllama.netflix.profile.data.Profile
import com.unpainllama.netflix.profile.data.ProfileRepository
import kotlinx.coroutines.delay

private val NetflixRed = Color(0xFFE50914)
private val ScreenBlack = Color(0xFF050505)
private val MutedWhite = Color(0xFFB3B3B3)
private val PlaceholderAvatar = Color(0xFF3B3B3B)

private enum class AppStage { Profiles, Loading, Main }
private enum class MainTab(val label: String) {
    Home("Home"),
    Search("Search"),
    MyNetflix("My Netflix")
}

@Composable
fun AppNavigation(
    profileRepository: ProfileRepository = remember { LocalProfileRepository() }
) {
    val profiles by profileRepository.profiles.collectAsState()
    val selectedProfileId by profileRepository.selectedProfileId.collectAsState()
    var stage by remember { mutableStateOf(AppStage.Profiles) }

    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }

    when (stage) {
        AppStage.Profiles -> ProfilePickerScreen(
            profiles = profiles,
            onProfileSelected = { profile ->
                profileRepository.selectProfile(profile.id)
                stage = AppStage.Loading
            }
        )
        AppStage.Loading -> selectedProfile?.let { profile ->
            ProfileLoadingScreen(profile = profile) {
                stage = AppStage.Main
            }
        } ?: ProfilePickerScreen(profiles = profiles, onProfileSelected = {
            profileRepository.selectProfile(it.id)
            stage = AppStage.Loading
        })
        AppStage.Main -> selectedProfile?.let { profile ->
            MainShell(profile = profile, onSwitchProfile = { stage = AppStage.Profiles })
        } ?: ProfilePickerScreen(profiles = profiles, onProfileSelected = {
            profileRepository.selectProfile(it.id)
            stage = AppStage.Loading
        })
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
                repeat(3 - profileRow.size) { Spacer(Modifier.width(112.dp)) }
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
private fun ProfileAvatar(profile: Profile, size: Dp) {
    Box(
        modifier = Modifier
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
private fun ProfileLoadingScreen(profile: Profile, onFinished: () -> Unit) {
    LaunchedEffect(profile.id) {
        // Temporary transition; later wait for the selected profile's initial catalog data.
        delay(900)
        onFinished()
    }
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
private fun MainShell(profile: Profile, onSwitchProfile: () -> Unit) {
    var selectedTab by remember { mutableStateOf(MainTab.Home) }
    Column(modifier = Modifier.fillMaxSize().background(ScreenBlack)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("N", color = NetflixRed, fontSize = 34.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(10.dp))
            Text("Netflix", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PlaceholderAvatar)
                    .clickable(onClick = onSwitchProfile),
                contentAlignment = Alignment.Center
            ) {
                Text(profile.displayName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(selectedTab.label, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when (selectedTab) {
                        MainTab.Home -> "Your home screen starts here"
                        MainTab.Search -> "Search experience is coming in the next slice."
                        MainTab.MyNetflix -> "Your profile and saved titles will appear here."
                    },
                    color = MutedWhite,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xCC242424)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedTab = tab }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selectedTab == tab) Color.White else MutedWhite,
                            fontSize = 11.sp,
                            fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal
                        )
                        if (selectedTab == tab) {
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.size(4.dp).clip(CircleShape).background(NetflixRed))
                        }
                    }
                }
            }
        }
    }
}
