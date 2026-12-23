package com.habittracker.bitra.feature.photoframe.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.photoframe.PhotoFrameRoute

private const val PHOTO_FRAME_ROUTE = "photo-frame"

fun NavController.navigateToPhotoFrame() = navigate(PHOTO_FRAME_ROUTE)

fun NavGraphBuilder.photoFrameScreen(onBack: () -> Unit) {
    composable(route = PHOTO_FRAME_ROUTE) { PhotoFrameRoute(onBack = onBack) }
}
