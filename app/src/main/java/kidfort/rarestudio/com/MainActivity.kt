package kidfort.rarestudio.com

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kidfort.rarestudio.com.enforcement.BiometricUnlock
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.navigation.BottomNavItem
import kidfort.rarestudio.com.ui.navigation.Screen
import kidfort.rarestudio.com.ui.navigation.navigateToTab
import kidfort.rarestudio.com.ui.screens.AlertsScreen
import kidfort.rarestudio.com.ui.screens.AppsScreen
import kidfort.rarestudio.com.ui.screens.AuthScreen
import kidfort.rarestudio.com.ui.screens.ChildDetailScreen
import kidfort.rarestudio.com.ui.screens.ChildHomeScreen
import kidfort.rarestudio.com.ui.screens.ChildrenScreen
import kidfort.rarestudio.com.ui.screens.ControlsScreen
import kidfort.rarestudio.com.ui.screens.HomeScreen
import kidfort.rarestudio.com.ui.screens.LiveScreen
import kidfort.rarestudio.com.ui.screens.LocationScreen
import kidfort.rarestudio.com.ui.screens.MaintenanceScreen
import kidfort.rarestudio.com.ui.screens.LanguageScreen
import kidfort.rarestudio.com.ui.screens.ModeSelectScreen
import kidfort.rarestudio.com.ui.screens.OnboardingScreen
import kidfort.rarestudio.com.ui.screens.PairingCodeScreen
import kidfort.rarestudio.com.ui.screens.PairingScreen
import kidfort.rarestudio.com.ui.screens.ParentSelfieScreen
import kidfort.rarestudio.com.ui.screens.PermissionChecklistScreen
import kidfort.rarestudio.com.ui.screens.PinSetupScreen
import kidfort.rarestudio.com.ui.screens.PinUnlockScreen
import kidfort.rarestudio.com.ui.screens.ResetPinScreen
import kidfort.rarestudio.com.ui.screens.PrivacyPolicyScreen
import kidfort.rarestudio.com.ui.screens.ProfileScreen
import kidfort.rarestudio.com.ui.screens.ReelsScreen
import kidfort.rarestudio.com.ui.screens.ScreenTimeScreen
import kidfort.rarestudio.com.ui.screens.SettingsScreen
import kidfort.rarestudio.com.ui.screens.SplashScreen
import kidfort.rarestudio.com.ui.screens.SubscriptionScreen
import kidfort.rarestudio.com.ui.screens.TermsScreen
import kidfort.rarestudio.com.ui.screens.WeeklyReportScreen
import kidfort.rarestudio.com.util.LocaleHelper
import kidfort.rarestudio.com.ui.theme.KidFortTheme
import kidfort.rarestudio.com.ui.theme.KidFortThemePreference
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource

/**
 * Main entry. FragmentActivity, not ComponentActivity, so the
 * Android BiometricPrompt used for parent unlock can run.
 * Parent Mode uses exactly 5 bottom buttons:
 * Home, Screen Time, Apps, Location, Alerts.
 * Bottom nav is cloned from RareVid's BottomNav: 68.dp height,
 * nav bar background at 94 percent, 1.dp top hairline, outlined
 * icons when inactive and filled when active, labelSmall 11.sp,
 * unselected text muted. The nav also uses navigationBarsPadding
 * so it sits above the Android system navigation buttons instead
 * of overlapping them. No hidden mode, no SMS or call reading,
 * no telephony permissions in this build.
 */
class MainActivity : FragmentActivity() {
    /**
     * Applies the stored app language before anything is created,
     * so the first screen already shows the chosen language. The
     * language is picked at the very start, on Onboarding, and can
     * be changed again in Settings.
     */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Round 14 item 96: screenshots are allowed in KidFort,
        // so the parent can send a screenshot of any problem.
        // No FLAG_SECURE is set anywhere in the app; clear it
        // here as well, so it can never be on in this window.
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        // Milestone 2: enforcement must run even when the app is
        // not open. The watch service polls the foreground app and
        // shows the block screen; the location service records
        // points only when location permission is already granted.
        // Neither starts silently without its permission.
        try {
            kidfort.rarestudio.com.enforcement.ForegroundWatchService.start(this)
        } catch (e: Exception) { /* Watch service unavailable: the worker still enforces every 15 minutes. */ }
        try {
            if (kidfort.rarestudio.com.enforcement.PermissionActions.isGranted(
                    this, kidfort.rarestudio.com.enforcement.PermissionKey.LOCATION
                )
            ) {
                kidfort.rarestudio.com.enforcement.LocationTrackingService.start(this)
            }
        } catch (e: Exception) { /* Location not granted yet: the Location screen starts it later. */ }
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
                KidFortNav(
                    viewModel = viewModel,
                    // Round 10 item 72: the block screen bell
                    // opens Alerts. Read once here, at launch.
                    pendingOpenScreen = intent.getStringExtra("open_screen")
                )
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
            modifier = Modifier.fillMaxWidth().height(64.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (item in BottomNavItem.entries) {
                val selected = currentRoute == item.route
                val contentColor = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    LocalKidFortColors.current.textMuted
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabClick(item.route) }
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Item 37: the reference bottom nav is flat, no
                    // pink pill behind the selected tab and no icon
                    // pop. The Run #59 screenshot's pink pill and
                    // oversized icons are removed: 22.dp icons,
                    // labelSmall labels, red when selected.
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = stringResource(item.labelRes),
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(item.labelRes),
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
fun KidFortNav(viewModel: KidFortViewModel = viewModel(), pendingOpenScreen: String? = null) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val parentRoutes = BottomNavItem.entries.map { it.route }
    val showBottomBar = currentRoute in parentRoutes
    var backendUrl by remember { mutableStateOf("") }
    // Round 10 item 72: the block screen bell deep link. When
    // MainActivity was opened with open_screen=alerts, go to
    // Alerts once the parent is inside (Home is showing). Alerts
    // is a parent screen, so this only fires after the PIN
    // unlock. Consumed once, so later trips to Home stay Home.
    var alertsDeepLinkDone by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (!alertsDeepLinkDone && pendingOpenScreen == "alerts" &&
            currentRoute == Screen.ParentHome.route
        ) {
            alertsDeepLinkDone = true
            navController.navigateToTab(Screen.Alerts.route)
        }
    }
    // Round 12 item 86: Device Admin removal gate. When the
    // admin was removed in Android Settings, force a PIN plus
    // biometric sign in before Home can be used. Once per
    // warning episode, so unlocking does not loop back to the
    // PIN screen. The check runs every time Home is reached,
    // so a removal while the app was in the background is
    // caught on return.
    var adminGateDone by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (currentRoute == Screen.ParentHome.route) viewModel.checkDeviceAdminState()
    }
    LaunchedEffect(state.adminRemovedWarning, currentRoute) {
        if (state.adminRemovedWarning && !adminGateDone && currentRoute == Screen.ParentHome.route) {
            adminGateDone = true
            navController.navigate(Screen.PinUnlock.route)
        }
        if (!state.adminRemovedWarning) adminGateDone = false
    }
    // Real biometric unlock: only a successful system prompt
    // unlocks Parent Mode. A failed or cancelled prompt leaves
    // the user on the PIN screen. Never unlocks from a tap alone.
    val activity = LocalContext.current as? FragmentActivity
    // Round 14 item 95: always attempt the system prompt and
    // report its real error. The old code pre-checked
    // canUseBiometrics (BIOMETRIC_STRONG only) and showed a
    // Toast instead of the prompt, so on phones whose enrolled
    // fingerprint is class 2 the button looked completely dead
    // even though the prompt would have worked. The prompt
    // itself now accepts STRONG or WEAK, and a failed or
    // cancelled prompt leaves the user on the PIN screen.
    val promptBiometrics: (onSuccess: () -> Unit) -> Unit = { onSuccess ->
        val act = activity
        if (act != null) {
            BiometricUnlock.prompt(
                act,
                onSuccess = onSuccess,
                onError = { message ->
                    Toast.makeText(act, message, Toast.LENGTH_LONG).show()
                }
            )
        }
    }
    /** True when this install already has a parent unlock method. */
    val hasParentUnlock = state.pinSet || state.biometricUnlockEnabled

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                KidFortBottomNav(
                    currentRoute = currentRoute,
                    onTabClick = { route -> navController.navigateToTab(route) }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(padding),
            enterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(250)) + fadeIn(tween(250))
            },
            exitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(250)) + fadeOut(tween(250))
            },
            popEnterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(250)) + fadeIn(tween(250))
            },
            popExitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(250)) + fadeOut(tween(250))
            }
        ) {
            composable(Screen.Splash.route) {
                SplashScreen(
                    onFinished = {
                        // Maintenance flag on: show the Maintenance
                        // screen instead of Onboarding after Splash.
                        // A returning parent with a PIN or biometrics
                        // goes straight to PinUnlock, never to a
                        // fresh PIN setup. A first install goes to
                        // Onboarding. Read state here, at fire time,
                        // not from the composition that built Splash,
                        // because the stored PIN loads after first
                        // composition.
                        val destination = if (state.maintenanceMode) {
                            Screen.Maintenance.route
                        } else if (state.pinSet || state.biometricUnlockEnabled) {
                            Screen.PinUnlock.route
                        } else {
                            Screen.Onboarding.route
                        }
                        navController.navigate(destination) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Maintenance.route) {
                var isChecking by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                MaintenanceScreen(
                    isChecking = isChecking,
                    onRetry = {
                        if (isChecking) return@MaintenanceScreen
                        isChecking = true
                        scope.launch {
                            delay(1200)
                            isChecking = false
                            viewModel.setMaintenanceMode(false)
                            navController.navigate(Screen.Onboarding.route) {
                                popUpTo(Screen.Maintenance.route) { inclusive = true }
                            }
                        }
                    }
                )
            }
            composable(Screen.Onboarding.route) {
                // Item 15: language screen only. The mode choice
                // lives on its own screen (ModeSelect) reached by
                // Continue; onParent/onChild here are kept as the
                // callbacks ModeSelect uses, so the flow is
                // language -> mode -> sign-in / pairing.
                OnboardingScreen(
                    viewModel = viewModel,
                    onParent = {
                        navController.navigate(
                            if (!state.authSignedIn) Screen.Auth.route
                            else if (hasParentUnlock) Screen.PinUnlock.route
                            // Round 18 item 112: a signed-in parent
                            // with no PIN yet registers first: selfie,
                            // then PIN.
                            else Screen.ParentSelfie.route
                        )
                    },
                    onChild = { navController.navigate(Screen.Pairing.route) },
                    onOpenPrivacyPolicy = { navController.navigate(Screen.PrivacyPolicy.route) },
                    onOpenTerms = { navController.navigate(Screen.Terms.route) },
                    onContinue = { navController.navigate(Screen.Language.route) }
                )
            }
            // Item 24 (showcase): language is its own screen after
            // Welcome. Continue goes to the mode-select screen.
            composable(Screen.Language.route) {
                LanguageScreen(
                    viewModel = viewModel,
                    onContinue = { navController.navigate(Screen.ModeSelect.route) },
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.ModeSelect.route) {
                ModeSelectScreen(
                    viewModel = viewModel,
                    onParent = {
                        navController.navigate(
                            if (!state.authSignedIn) Screen.Auth.route
                            else if (hasParentUnlock) Screen.PinUnlock.route
                            // Round 18 item 112: a signed-in parent
                            // with no PIN yet registers first: selfie,
                            // then PIN.
                            else Screen.ParentSelfie.route
                        )
                    },
                    onChild = { navController.navigate(Screen.Pairing.route) },
                    onOpenPrivacyPolicy = { navController.navigate(Screen.PrivacyPolicy.route) },
                    onOpenTerms = { navController.navigate(Screen.Terms.route) },
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.Auth.route) {
                AuthScreen(
                    viewModel = viewModel,
                    onSignedIn = {
                        navController.navigate(
                            // Round 18 item 112: first sign-in goes
                            // to the registration selfie, then PIN
                            // setup. A returning parent with a PIN
                            // goes straight to unlock.
                            if (hasParentUnlock) Screen.PinUnlock.route else Screen.ParentSelfie.route
                        ) {
                            popUpTo(Screen.Auth.route) { inclusive = true }
                        }
                    },
                    onBack = { navController.navigateUp() }
                )
            }
            // Round 18 item 112: registration selfie, between
            // sign-in and PIN setup. First the selfie, then the
            // PIN. Skipping is allowed on the screen itself.
            composable(Screen.ParentSelfie.route) {
                ParentSelfieScreen(
                    viewModel = viewModel,
                    onDone = { navController.navigate(Screen.PinSetup.route) },
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.PinSetup.route) {
                PinSetupScreen(
                    viewModel = viewModel,
                    onDone = {
                        // Change PIN from Profile goes back to
                        // Profile; first setup continues to the
                        // permissions checklist.
                        if (navController.previousBackStackEntry?.destination?.route == Screen.Profile.route) {
                            navController.navigateUp()
                        } else {
                            navController.navigate(Screen.Permissions.route)
                        }
                    },
                    onBiometric = {
                        promptBiometrics {
                            viewModel.setBiometricUnlockEnabled(true)
                            navController.navigate(Screen.Permissions.route)
                        }
                    },
                    // Round 14 item 94: a PIN that is already set
                    // can be reset from the setup screen too.
                    onForgotPin = { navController.navigate(Screen.ResetPin.route) },
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.PinUnlock.route) {
                PinUnlockScreen(
                    viewModel = viewModel,
                    onUnlocked = {
                        navController.navigate(Screen.ParentHome.route) {
                            popUpTo(Screen.PinUnlock.route) { inclusive = true }
                        }
                    },
                    onBiometric = {
                        promptBiometrics {
                            viewModel.unlockWithBiometrics()
                            navController.navigate(Screen.ParentHome.route) {
                                popUpTo(Screen.PinUnlock.route) { inclusive = true }
                            }
                        }
                    },
                    onForgotPin = { navController.navigate(Screen.ResetPin.route) },
                    onBack = {
                        if (!navController.navigateUp()) {
                            navController.navigate(Screen.Onboarding.route)
                        }
                    }
                )
            }
            // Round 10 item 78: PIN reset. Biometrics pass straight
            // to PIN setup; the ID and selfie path waits for review.
            composable(Screen.ResetPin.route) {
                ResetPinScreen(
                    viewModel = viewModel,
                    onBiometricVerified = {
                        navController.navigate(Screen.PinSetup.route)
                    },
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.Pairing.route) {
                PairingScreen(
                    onPaired = { navController.navigate(Screen.ChildHome.route) },
                    viewModel = viewModel
                )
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
                    onBack = { navController.navigateUp() },
                    // The buttons open the real settings screens through
                    // PermissionActions inside the checklist. This lambda
                    // only exists so callers can log the tap if needed.
                    onOpenSettings = { },
                    onContinue = {
                        navController.navigate(Screen.ParentHome.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    // Skip for now: go to Parent Home, clearing the
                    // setup chain below it so system back from Home
                    // exits instead of returning to setup. Skipped
                    // permissions can be granted later in Settings.
                    onSkip = {
                        navController.navigate(Screen.ParentHome.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(Screen.ParentHome.route) {
                HomeScreen(
                    viewModel,
                    // Item 24 (showcase): the Home tiles open detail
                    // screens (Screen Time, Apps, Location, Reels)
                    // with a plain navigate, so they get a back
                    // arrow. Only the Children chip is a tab tap.
                    onNavigate = { route ->
                        if (route == Screen.Children.route) navController.navigateToTab(route)
                        else navController.navigate(route)
                    },
                    onSettingsClick = { navController.navigateToTab(Screen.Settings.route) },
                    onProfileClick = { navController.navigate(Screen.Profile.route) },
                    onChildrenClick = { navController.navigateToTab(Screen.Children.route) },
                    onReelsClick = { navController.navigate(Screen.Reels.route) },
                    // Item 24: the bell in the Home top bar opens Alerts.
                    onAlertsClick = { navController.navigate(Screen.Alerts.route) },
                    // Item 27: every screen is reachable from the Home
                    // hamburger menu, not only from the tiles.
                    onOpenScreenTime = { navController.navigate(Screen.ScreenTime.route) },
                    onOpenApps = { navController.navigate(Screen.Apps.route) },
                    onOpenLocation = { navController.navigate(Screen.Location.route) },
                    onOpenReports = { navController.navigateToTab(Screen.WeeklyReport.route) },
                    // Item 17: Controls and Live now live on their
                    // own screens; Home opens them from the menu,
                    // never embedded in Home.
                    onControlsClick = { navController.navigate(Screen.Controls.route) },
                    onLiveClick = { navController.navigate(Screen.Live.route) },
                    onOpenPermissions = { navController.navigate(Screen.Permissions.route) },
                    onOpenSubscription = { navController.navigate(Screen.Subscription.route) },
                    onOpenPrivacyPolicy = { navController.navigate(Screen.PrivacyPolicy.route) },
                    onOpenTerms = { navController.navigate(Screen.Terms.route) },
                    themePreference = state.themePreference,
                    onThemePreferenceChange = { viewModel.setThemePreference(it) }
                )
            }
            composable(Screen.ScreenTime.route) {
                ScreenTimeScreen(
                    viewModel,
                    onWeeklyReportClick = { navController.navigate(Screen.WeeklyReport.route) },
                    onBack = { navController.navigateUp() }
                )
            }
            composable(Screen.Apps.route) {
                AppsScreen(viewModel, onBack = { navController.navigateUp() })
            }
            composable(Screen.Location.route) {
                LocationScreen(viewModel, onBack = { navController.navigateUp() })
            }
            composable(Screen.Alerts.route) {
                AlertsScreen(
                    viewModel,
                    onBack = { navController.navigateUp() },
                    onOpenLive = { navController.navigate(Screen.Live.route) }
                )
            }
            composable(Screen.ChildHome.route) {
                ChildHomeScreen(
                    viewModel,
                    // Child Mode back to Parent Mode: lock first,
                    // then unlock with the parent PIN or biometrics,
                    // or register (selfie, then PIN) when no parent
                    // credentials exist yet.
                    onParentMode = {
                        viewModel.lockParentMode()
                        navController.navigate(
                            if (hasParentUnlock) Screen.PinUnlock.route else Screen.ParentSelfie.route
                        )
                    }
                )
            }
            composable(Screen.Subscription.route) { SubscriptionScreen(viewModel) }
            // Item 24 (showcase): Children is a bottom tab. Its back
            // arrow goes to the Home tab.
            composable(Screen.Children.route) {
                ChildrenScreen(
                    viewModel = viewModel,
                    onBack = { navController.navigateToTab(Screen.ParentHome.route) },
                    onAddChild = { navController.navigate(Screen.PairingCode.route) },
                    // Item 32: tapping a child opens its detail screen.
                    onOpenChild = { navController.navigate(Screen.ChildDetail.route) }
                )
            }
            composable(Screen.ChildDetail.route) {
                ChildDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.navigateUp() },
                    onOpenApps = { navController.navigate(Screen.Apps.route) },
                    onOpenScreenTime = { navController.navigate(Screen.ScreenTime.route) },
                    onOpenReels = { navController.navigate(Screen.Reels.route) },
                    onOpenLocation = { navController.navigate(Screen.Location.route) },
                    onOpenAlerts = { navController.navigate(Screen.Alerts.route) },
                    onOpenLive = { navController.navigate(Screen.Live.route) },
                    onOpenHome = { navController.navigateToTab(Screen.ParentHome.route) }
                )
            }
            composable(Screen.Reels.route) {
                ReelsScreen(viewModel = viewModel, onBack = { navController.navigateUp() })
            }
            // Item 17: Controls and Live screens, opened from Home
            // Quick actions and from Settings, never embedded in Home.
            composable(Screen.Controls.route) {
                ControlsScreen(
                    viewModel = viewModel,
                    onBack = { navController.navigateUp() },
                    onOpenReels = { navController.navigate(Screen.Reels.route) }
                )
            }
            composable(Screen.Live.route) {
                LiveScreen(viewModel = viewModel, onBack = { navController.navigateUp() })
            }
            // Item 24 (showcase): Reports is a bottom tab. Its back
            // arrow goes to the Home tab.
            composable(Screen.WeeklyReport.route) {
                WeeklyReportScreen(viewModel = viewModel, onBack = { navController.navigateToTab(Screen.ParentHome.route) })
            }
            composable(Screen.PrivacyPolicy.route) {
                PrivacyPolicyScreen(onBack = { navController.navigateUp() })
            }
            composable(Screen.Terms.route) {
                TermsScreen(onBack = { navController.navigateUp() })
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    backendUrl = backendUrl,
                    onBackendUrlChange = { backendUrl = it },
                    onDeleteAccount = { /* Milestone 2: backend deletion request plus local deletion. */ },
                    onOpenSubscription = { navController.navigate(Screen.Subscription.route) },
                    onAddChild = { navController.navigate(Screen.PairingCode.route) },
                    onOpenChildren = { navController.navigateToTab(Screen.Children.route) },
                    onOpenReels = { navController.navigate(Screen.Reels.route) },
                    onOpenPrivacyPolicy = { navController.navigate(Screen.PrivacyPolicy.route) },
                    onOpenTerms = { navController.navigate(Screen.Terms.route) },
                    onOpenProfile = { navController.navigate(Screen.Profile.route) },
                    // Item 24/26: the showcase Settings rows open the
                    // Language and Permissions screens.
                    onOpenLanguage = { navController.navigate(Screen.Language.route) },
                    onOpenPermissions = { navController.navigate(Screen.Permissions.route) },
                    parentName = state.parentName,
                    parentEmail = state.parentEmail,
                    planName = state.plan.name,
                    themePreference = state.themePreference,
                    onThemePreferenceChange = { viewModel.setThemePreference(it) },
                    maintenanceMode = state.maintenanceMode,
                    onMaintenanceModeChange = { viewModel.setMaintenanceMode(it) },
                    onOpenMaintenance = { navController.navigate(Screen.Maintenance.route) }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    viewModel = viewModel,
                    onBack = { navController.navigateUp() },
                    onOpenSubscription = { navController.navigate(Screen.Subscription.route) },
                    onChangePin = { navController.navigate(Screen.PinSetup.route) },
                    onOpenSettings = { navController.navigateToTab(Screen.Settings.route) },
                    onAddChild = { navController.navigate(Screen.PairingCode.route) },
                    onOpenChildren = { navController.navigateToTab(Screen.Children.route) },
                    onOpenScreenTime = { navController.navigate(Screen.ScreenTime.route) },
                    onOpenAlerts = { navController.navigate(Screen.Alerts.route) },
                    onOpenReels = { navController.navigate(Screen.Reels.route) },
                    onOpenPrivacyPolicy = { navController.navigate(Screen.PrivacyPolicy.route) },
                    onOpenTerms = { navController.navigate(Screen.Terms.route) },
                    onSignedOut = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.ParentHome.route) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
