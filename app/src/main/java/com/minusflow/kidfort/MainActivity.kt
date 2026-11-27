package com.minusflow.kidfort

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.minusflow.kidfort.ui.KidFortViewModel
import com.minusflow.kidfort.ui.navigation.BottomNavItem
import com.minusflow.kidfort.ui.navigation.Screen
import com.minusflow.kidfort.ui.screens.AlertsScreen
import com.minusflow.kidfort.ui.screens.AppsScreen
import com.minusflow.kidfort.ui.screens.ChildHomeScreen
import com.minusflow.kidfort.ui.screens.HomeScreen
import com.minusflow.kidfort.ui.screens.LocationScreen
import com.minusflow.kidfort.ui.screens.OnboardingScreen
import com.minusflow.kidfort.ui.screens.PairingScreen
import com.minusflow.kidfort.ui.screens.PermissionChecklistScreen
import com.minusflow.kidfort.ui.screens.PinSetupScreen
import com.minusflow.kidfort.ui.screens.PinUnlockScreen
import com.minusflow.kidfort.ui.screens.ScreenTimeScreen
import com.minusflow.kidfort.ui.screens.SettingsScreen
import com.minusflow.kidfort.ui.screens.SubscriptionScreen
import com.minusflow.kidfort.ui.theme.KidFortTheme

/**
 * Main entry. Parent Mode uses exactly 5 bottom buttons:
 * Home, Screen Time, Apps, Location, Alerts.
 * Screen transitions use a short slide and fade. No hidden mode,
 * no SMS or call reading, no telephony permissions in this build.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KidFortTheme {
                KidFortNav()
            }
        }
    }
}

@Composable
fun KidFortNav() {
    val navController = rememberNavController()
    val viewModel: KidFortViewModel = viewModel()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val parentRoutes = BottomNavItem.entries.map { it.route }
    val showBottomBar = currentRoute in parentRoutes
    var backendUrl by remember { mutableStateOf("") }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomNavItem.entries.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(Screen.ParentHome.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Onboarding.route,
            modifier = Modifier.padding(padding),
            enterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300)) + fadeIn(tween(300))
            },
            exitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300)) + fadeOut(tween(300))
            },
            popEnterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300)) + fadeIn(tween(300))
            },
            popExitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300)) + fadeOut(tween(300))
            }
        ) {
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    viewModel = viewModel,
                    onParent = { navController.navigate(Screen.PinSetup.route) },
                    onChild = { navController.navigate(Screen.Pairing.route) }
                )
            }
            composable(Screen.PinSetup.route) {
                PinSetupScreen(
                    viewModel = viewModel,
                    onDone = { navController.navigate(Screen.Permissions.route) },
                    onBiometric = { navController.navigate(Screen.Permissions.route) }
                )
            }
            composable(Screen.PinUnlock.route) {
                PinUnlockScreen(
                    viewModel = viewModel,
                    onUnlocked = { navController.navigate(Screen.ParentHome.route) },
                    onBiometric = { navController.navigate(Screen.ParentHome.route) }
                )
            }
            composable(Screen.Pairing.route) {
                PairingScreen(onPaired = { navController.navigate(Screen.ChildHome.route) })
            }
            composable(Screen.Permissions.route) {
                PermissionChecklistScreen(
                    items = emptyList(),
                    onOpenSettings = { /* Milestone 2: open the exact Android settings screen. */ },
                    onContinue = { navController.navigate(Screen.ParentHome.route) }
                )
            }
            composable(Screen.ParentHome.route) { HomeScreen(viewModel) }
            composable(Screen.ScreenTime.route) { ScreenTimeScreen(viewModel) }
            composable(Screen.Apps.route) { AppsScreen(viewModel) }
            composable(Screen.Location.route) { LocationScreen(viewModel) }
            composable(Screen.Alerts.route) { AlertsScreen(viewModel) }
            composable(Screen.ChildHome.route) { ChildHomeScreen(viewModel) }
            composable(Screen.Subscription.route) { SubscriptionScreen(viewModel) }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    backendUrl = backendUrl,
                    onBackendUrlChange = { backendUrl = it },
                    onDeleteAccount = { /* Milestone 2: backend deletion request plus local deletion. */ },
                    onOpenSubscription = { navController.navigate(Screen.Subscription.route) }
                )
            }
        }
    }
}
