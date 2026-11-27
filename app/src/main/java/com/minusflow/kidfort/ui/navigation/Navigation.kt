package com.minusflow.kidfort.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.graphics.vector.ImageVector

/** All destinations. Parent bottom nav uses exactly 5 buttons. */
sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object PinSetup : Screen("pin_setup")
    data object PinUnlock : Screen("pin_unlock")
    data object Pairing : Screen("pairing")
    data object Permissions : Screen("permissions")
    data object ParentHome : Screen("parent_home")
    data object ScreenTime : Screen("screen_time")
    data object Apps : Screen("apps")
    data object Location : Screen("location")
    data object Alerts : Screen("alerts")
    data object ChildHome : Screen("child_home")
    data object BlockScreen : Screen("block_screen")
    data object Settings : Screen("settings")
    data object Subscription : Screen("subscription")
}

/** The 5 parent bottom-navigation buttons, in order. */
enum class BottomNavItem(val route: String, val label: String, val icon: ImageVector) {
    HOME(Screen.ParentHome.route, "Home", Icons.Filled.Home),
    SCREEN_TIME(Screen.ScreenTime.route, "Screen Time", Icons.Filled.DateRange),
    APPS(Screen.Apps.route, "Apps", Icons.Filled.List),
    LOCATION(Screen.Location.route, "Location", Icons.Filled.LocationOn),
    ALERTS(Screen.Alerts.route, "Alerts", Icons.Filled.Notifications)
}
