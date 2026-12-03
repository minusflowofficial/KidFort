package kidfort.rarestudio.com.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import kidfort.rarestudio.com.R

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

/** All destinations. Parent bottom nav uses exactly 4 buttons (item 24 showcase). */
sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Onboarding : Screen("onboarding")
    data object Auth : Screen("auth")
    // Round 18 item 112: registration selfie, between sign-in
    // and PIN setup. First the selfie, then the PIN.
    data object ParentSelfie : Screen("parent_selfie")
    data object PinSetup : Screen("pin_setup")
    data object PinUnlock : Screen("pin_unlock")
    // Round 10 item 78: PIN reset after biometric or ID and
    // selfie verification. Next to PinUnlock.
    data object ResetPin : Screen("reset_pin")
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
    // Required by MainActivity destinations. Do not remove: the
    // Children, Reels, PrivacyPolicy and Terms screens are routed
    // from MainActivity, and the CI build fails with unresolved
    // references if these entries are missing from this file.
    // This file must be pushed together with MainActivity.kt.
    data object Children : Screen("children")
    data object Reels : Screen("reels")
    data object PrivacyPolicy : Screen("privacy_policy")
    data object Terms : Screen("terms")
    data object WeeklyReport : Screen("weekly_report")
    // Item 15: mode selection is its own screen after the language
    // screen, never a long scroll below it.
    data object ModeSelect : Screen("mode_select")
    // Item 24 (showcase): language is its own screen after the
    // Welcome screen. Flow: Welcome -> Language -> Mode Select.
    data object Language : Screen("language")
    // Item 17: Controls and Live now live on their own screens, not
    // on Home. Home stays clean; these open from its Quick actions
    // menu and from Settings.
    data object Controls : Screen("controls")
    data object Live : Screen("live")
    // Item 32: tapping a child opens its detail screen with all
    // of that child's controls.
    data object ChildDetail : Screen("child_detail")
}

/**
 * Item 24 (showcase): the parent bottom navigation has exactly 4
 * buttons, in order: Home, Children, Reports, Settings. Screen
 * Time, Apps, Location and Alerts are no longer tabs: they open
 * from the Home tiles and the bell, as detail screens with a back
 * arrow. RareVid style: outlined icon when inactive, filled icon
 * when active. Labels are string resources so the bottom nav
 * follows the selected language. The showcase shows the labels
 * under the icons, so the labels are drawn here: item 24 wins
 * over item 22 for the bottom nav.
 */
enum class BottomNavItem(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(
        Screen.ParentHome.route, R.string.home,
        Icons.Filled.Home, Icons.Filled.Home, Icons.Outlined.Home
    ),
    CHILDREN(
        Screen.Children.route, R.string.children,
        Icons.Filled.People, Icons.Filled.People, Icons.Outlined.People
    ),
    REPORTS(
        Screen.WeeklyReport.route, R.string.reports,
        Icons.Filled.Assessment, Icons.Filled.Assessment, Icons.Outlined.Assessment
    ),
    SETTINGS(
        Screen.Settings.route, R.string.settings,
        Icons.Filled.Settings, Icons.Filled.Settings, Icons.Outlined.Settings
    )
}
