package com.unpainllama.netflix.navigation.graph

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.unpainllama.netflix.navigation.AppRoutes
import com.unpainllama.netflix.navigation.ui.ProfilePickerScreen
import com.unpainllama.netflix.profile.data.Profile

fun NavGraphBuilder.profileGraph(
    profiles: List<Profile>,
    selectionError: Boolean,
    onProfileSelected: (String) -> Unit
) {
    composable(AppRoutes.PROFILES) {
        ProfilePickerScreen(
            profiles = profiles,
            selectionError = selectionError,
            onProfileSelected = { profile -> onProfileSelected(profile.id) },
            onEditClick = {}
        )
    }
}
