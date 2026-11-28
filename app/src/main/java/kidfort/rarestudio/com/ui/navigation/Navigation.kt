package kidfort.rarestudio.com.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController

/**
 * Bottom-tab navigation. Every tab tap must land directly, including
 * Home from a deep tab.
 *
 * Home is popped to with popBackStack, not navigate(). The old code
 * navigated to Home with popUpTo(Home) plus launchSingleTop plus
 * restoreState, the same call as the other tabs. When the target is
 * the popUpTo target itself, that navigate collapses into a single
 * top re-navigation to the Home entry already at the base of the
 * stack, so from a tab the tap changed nothing visible and only a
 * system back (a real pop) revealed Home. popBackStack is a real
 * pop: it removes every entry above Home and makes Home current.
 * If Home is not on the stack at all, fall back to a clean navigate
 * that clears the graph first.
 *
 * Other tabs navigate with popUpTo(Home) plus launchSingleTop plus
 * restoreState, so only one tab entry ever sits above Home.
 */
fun NavHostController.navigateToTab(route: String) {
    if (route == Screen.ParentHome.route) {
        if (!popBackStack(Screen.ParentHome.route, inclusive = false)) {
            navigate(route) {
                popUpTo(graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
        return
    }
    navigate(route) {
        popUpTo(Screen.ParentHome.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** All destinations. Parent bottom nav uses exactly 5 buttons. */
sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Onboarding : Screen("onboarding")
    data object Auth : Screen("auth")
    data object PinSetup : Screen("pin_setup")
    data object PinUnlock : Screen("pin_unlock")
    data object Pairing : Screen("pairing")
    data object PairingCode : Screen("pairing_code")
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
    data object Profile : Screen("profile")
    data object Maintenance : Screen("maintenance")
}

/**
 * The 5 parent bottom-navigation buttons, in order.
 * RareVid style: outlined icon when inactive, filled icon when active.
 * `icon` is the filled icon, kept for backwards compatibility.
 */
enum class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(
        Screen.ParentHome.route, "Home",
        Icons.Filled.Home, Icons.Filled.Home, Icons.Outlined.Home
    ),
    SCREEN_TIME(
        Screen.ScreenTime.route, "Screen Time",
        Icons.Filled.DateRange, Icons.Filled.DateRange, Icons.Outlined.DateRange
    ),
    APPS(
        Screen.Apps.route, "Apps",
        Icons.Filled.List, Icons.Filled.List, Icons.Outlined.List
    ),
    LOCATION(
        Screen.Location.route, "Location",
        Icons.Filled.LocationOn, Icons.Filled.LocationOn, Icons.Outlined.LocationOn
    ),
    ALERTS(
        Screen.Alerts.route, "Alerts",
        Icons.Filled.Notifications, Icons.Filled.Notifications, Icons.Outlined.Notifications
    )
}
