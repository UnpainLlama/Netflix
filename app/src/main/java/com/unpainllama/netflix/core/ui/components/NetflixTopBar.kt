package com.unpainllama.netflix.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TopBarAction(
    val id: String,
    val contentDescription: String,
    val icon: TopBarIcon,
    val onClick: () -> Unit
)

enum class TopBarIcon { Search, Downloads, Notifications }

/** Shared app bar; title, actions, and action behavior are caller supplied. */
@Composable
fun NetflixTopBar(
    title: String,
    modifier: Modifier = Modifier,
    showBrandMark: Boolean = true,
    actions: List<TopBarAction> = emptyList(),
    onBrandClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().background(Color.Black),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showBrandMark) {
            Text(
                text = "N",
                color = Color(0xFFE50914),
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.clickable(enabled = onBrandClick != null) { onBrandClick?.invoke() }
            )
        }
        Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        actions.forEach { action ->
            IconButton(onClick = action.onClick) {
                Icon(
                    imageVector = when (action.icon) {
                        TopBarIcon.Search -> Icons.Default.Search
                        TopBarIcon.Downloads -> Icons.Default.SmartDownload
                        TopBarIcon.Notifications -> Icons.Default.NotificationsNone
                    },
                    contentDescription = action.contentDescription,
                    tint = Color.White
                )
            }
        }
    }
}
