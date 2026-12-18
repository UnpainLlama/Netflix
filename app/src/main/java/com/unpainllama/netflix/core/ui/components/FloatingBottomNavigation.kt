package com.unpainllama.netflix.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AppNavigationItem(
    val route: String,
    val label: String,
    val selected: Boolean,
    val icon: NavigationIcon
)

enum class NavigationIcon { Home, Search, Profile }

@Composable
fun FloatingBottomNavigation(
    items: List<AppNavigationItem>,
    onItemSelected: (AppNavigationItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xCC242424)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onItemSelected(item) }
                        .padding(vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = when (item.icon) {
                            NavigationIcon.Home -> Icons.Default.Home
                            NavigationIcon.Search -> Icons.Default.Search
                            NavigationIcon.Profile -> Icons.Default.Person
                        },
                        contentDescription = item.label,
                        tint = if (item.selected) Color.White else Color(0xFFB3B3B3)
                    )
                    Text(
                        text = item.label,
                        color = if (item.selected) Color.White else Color(0xFFB3B3B3),
                        fontSize = 11.sp,
                        fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Normal
                    )
                    if (item.selected) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.size(width = 14.dp, height = 3.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE50914))
                        )
                    }
                }
            }
        }
    }
}
