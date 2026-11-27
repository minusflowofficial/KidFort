package com.minusflow.kidfort

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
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
import com.minusflow.kidfort.ui.screens.PairingCodeScreen
import com.minusflow.kidfort.ui.screens.PairingScreen
import com.minusflow.kidfort.ui.screens.PermissionChecklistScreen
import com.minusflow.kidfort.ui.screens.PinSetupScreen
import com.minusflow.kidfort.ui.screens.PinUnlockScreen
import com.minusflow.kidfort.ui.screens.ScreenTimeScreen
import com.minusflow.kidfort.ui.screens.SettingsScreen
import com.minusflow.kidfort.ui.screens.SplashScreen
import com.minusflow.kidfort.ui.screens.SubscriptionScreen
import com.minusflow.kidfort.ui.theme.KidFortTheme
import com.minusflow.kidfort.ui.theme.KidFortThemePreference
import com.minusflow.kidfort.ui.theme.LocalKidFortColors

/**
 * Main entry. Parent Mode uses exactly 5 bottom buttons:
 * Home, Screen Time, Apps, Location, Alerts.
 * Bottom nav is cloned from RareVid's BottomNav: 68.dp height,
 * nav bar background at 94 percent, 1.dp top hairline, outlined
 * icons when inactive and filled when active, labelSmall 11.sp,
 * unselected text muted. The nav also uses navigationBarsPadding
 * so it sits above the Android system navigation buttons instead
 * of overlapping them. No hidden mode, no SMS or call reading,
 * no telephony permissions in this build.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: KidFortViewModel = viewModel()
            val state by viewModel.state.collectAsState()
            val preference = KidFortThemePreference.fromString(state.themePreference)
            KidFortTheme(themePreference = preference) {
                // Keep the Android status and navigation bars in sync
                // with the chosen theme, so a light theme does not
                // keep black system bars (and vice versa).
                val systemDark = isSystemInDarkTheme()
                val isDark = when (preference) {
                    KidFortThemePreference.DARK -> true
                    KidFortThemePreference.LIGHT -> false
                    KidFortThemePreference.SYSTEM -> systemDark
                }
                val view = LocalView.current
                SideEffect {
                    val window = this.window
                    val barColor = if (isDark) {
                        android.graphics.Color.parseColor("#09090B")
                    } else {
                        android.graphics.Color.parseColor("#F8F8FA")
                    }
                    window.statusBarColor = barColor
                    window.navigationBarColor = barColor
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                    WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
                }
                KidFortNav(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun KidFortBottomNav(
    currentRoute: String?,
    onTabClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .background(LocalKidFortColors.current.navBarBackground)
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(68.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem.entries.forEach { item ->
                val selected = currentRoute == item.route
                val contentColor = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    LocalKidFortColors.current.textMuted
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabClick(item.route) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun KidFortNav(viewModel: KidFortViewModel = viewModel()) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val parentRoutes = BottomNavItem.entries.map { it.route }
    val showBottomBar = currentRoute in parentRoutes
    var backendUrl by remember { mutableStateOf("") }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                KidFortBottomNav(
                    currentRoute = currentRoute,
                    onTabClick = { route ->
                        navController.navigate(route) {
                            popUpTo(Screen.ParentHome.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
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
            composable(Screen.Splash.route) {
                SplashScreen(
                    onFinished = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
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
                    onBiometric = { navController.navigate(Screen.Permissions.route) },
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.PinUnlock.route) {
                PinUnlockScreen(
                    viewModel = viewModel,
                    onUnlocked = { navController.navigate(Screen.ParentHome.route) },
                    onBiometric = { navController.navigate(Screen.ParentHome.route) },
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.Pairing.route) {
                PairingScreen(onPaired = { navController.navigate(Screen.ChildHome.route) })
            }
            composable(Screen.PairingCode.route) {
                PairingCodeScreen(
                    viewModel = viewModel,
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.Permissions.route) {
                PermissionChecklistScreen(
                    items = emptyList(),
                    onOpenSettings = { /* Milestone 2: open the exact Android settings screen. */ },
                    onContinue = { navController.navigate(Screen.ParentHome.route) }
                )
            }
            composable(Screen.ParentHome.route) {
                HomeScreen(
                    viewModel,
                    onNavigate = { route -> navController.navigate(route) },
                    onSettingsClick = { navController.navigate(Screen.Settings.route) },
                    onAddChild = { navController.navigate(Screen.PairingCode.route) },
                    themePreference = state.themePreference,
                    onThemePreferenceChange = { viewModel.setThemePreference(it) }
                )
            }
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
                    onOpenSubscription = { navController.navigate(Screen.Subscription.route) },
                    onAddChild = { navController.navigate(Screen.PairingCode.route) },
                    themePreference = state.themePreference,
                    onThemePreferenceChange = { viewModel.setThemePreference(it) }
                )
            }
        }
    }
}
