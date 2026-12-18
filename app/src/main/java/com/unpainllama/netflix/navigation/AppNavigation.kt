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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val NetflixRed = Color(0xFFE50914)
private val ScreenBlack = Color(0xFF050505)
private val MutedWhite = Color(0xFFB3B3B3)

private data class ProfileChoice(
    val name: String,
    val initials: String,
    val color: Color
)

private val profileChoices = listOf(
    ProfileChoice("Cedric", "C", Color(0xFF2475A8)),
    ProfileChoice("Gg", "G", Color(0xFF5B8C55)),
    ProfileChoice("Chemsa", "Ch", Color(0xFFB66A36)),
    ProfileChoice("Ly", "L", Color(0xFF7B5AA6)),
    ProfileChoice("welsaaa", "W", Color(0xFFB34D67))
)

private enum class AppStage { Profiles, Loading, Main }

@Composable
fun AppNavigation() {
    var stage by remember { mutableStateOf(AppStage.Profiles) }
    var selectedProfile by remember { mutableStateOf(profileChoices.first()) }

    when (stage) {
        AppStage.Profiles -> ProfilePickerScreen(
            onProfileSelected = { profile ->
                selectedProfile = profile
                stage = AppStage.Loading
            }
        )
        AppStage.Loading -> ProfileLoadingScreen(profile = selectedProfile) {
            stage = AppStage.Main
        }
        AppStage.Main -> MainShell(
            profile = selectedProfile,
            onSwitchProfile = { stage = AppStage.Profiles }
        )
    }
}

@Composable
private fun ProfilePickerScreen(onProfileSelected: (ProfileChoice) -> Unit) {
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

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            profileChoices.chunked(2).forEach { rowProfiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
                ) {
                    rowProfiles.forEach { profile ->
                        ProfileTile(profile = profile, onClick = { onProfileSelected(profile) })
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                EditProfileTile()
            }
        }
    }
}

@Composable
private fun ProfileTile(profile: ProfileChoice, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(112.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ProfileAvatar(profile = profile, size = 88.dp)
        Spacer(Modifier.height(9.dp))
        Text(
            text = profile.name,
            color = MutedWhite,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileAvatar(profile: ProfileChoice, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(profile.color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = profile.initials,
            color = Color.White,
            fontSize = (size.value * 0.34f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EditProfileTile() {
    Column(
        modifier = Modifier.width(112.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF262626)),
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = MutedWhite, fontSize = 42.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(9.dp))
        Text("Edit", color = MutedWhite, fontSize = 14.sp)
    }
}

@Composable
private fun ProfileLoadingScreen(profile: ProfileChoice, onFinished: () -> Unit) {
    LaunchedEffect(profile.name) {
        // Placeholder until the first TMDB hero and catalog row are loaded.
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
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(NetflixRed.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(NetflixRed)
                )
            }
        }
    }
}

@Composable
private fun MainShell(profile: ProfileChoice, onSwitchProfile: () -> Unit) {
    var selectedTab by remember { mutableStateOf("Home") }
    Column(
        modifier = Modifier.fillMaxSize().background(ScreenBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 16.dp),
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
                    .background(profile.color)
                    .clickable(onClick = onSwitchProfile),
                contentAlignment = Alignment.Center
            ) {
                Text(profile.initials, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selectedTab,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (selectedTab == "Home") "Your home screen starts here" else "$selectedTab is coming in the next implementation slice.",
                    color = MutedWhite,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xCC242424)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Home", "Clips", "Search", "My Netflix").forEach { tab ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedTab = tab }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab,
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
