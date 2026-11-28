# KidFort build route, final scaffold

## RareVid UI clone, 27 Nov 2026

The user has GitHub collaboration access to the private repo callmeahmadnasir-ops/RareVid-UI (RareVid app UI, Kotlin 100 percent, Jetpack Compose, package com.raremind.studio) and asked to clone its UI design language into KidFort. Source files read via the GitHub connector: theme/Color.kt, Theme.kt, Type.kt, components/DreamVidCard.kt, DreamVidCommon.kt, screens/BottomNav.kt, SplashScreen.kt, HomeScreen.kt, SignInScreen.kt, AuthScreen.kt.

Design tokens taken from RareVid (Gemini Neon / Flow):
- Monochrome canvas and surfaces: dark canvas #09090B, card #121215, elevated #1A1A1E, high #242429, text #F5F5F7, grey #A1A1AA, muted #63636B; light canvas #F8F8FA, card white, elevated #F1F1F4, high #E4E4E9, text #09090B, grey #52525B, muted #71717A.
- Hairline border 8 percent (white on dark, black on light), active border 24 percent, zero drop shadows, zero tonal elevation.
- Shapes: small 12.dp, medium 16.dp, large 24.dp, extraLarge 28.dp; pills use CircleShape.
- Typography: SemiBold/Medium headings, never Bold, tight letter spacing; headlineMedium 26.sp SemiBold -0.5, titleLarge 20.sp SemiBold -0.3, titleMedium 16.sp Medium -0.1, bodyLarge 15.sp, bodyMedium 13.sp, labelLarge 14.sp Medium, labelSmall 11.sp Medium 0.3.
- TopBar 56.dp, 16.dp horizontal padding, headlineMedium title, optional back arrow.
- PrimaryButton: full-width pill, 54.dp height (56.dp for auth), labelLarge SemiBold.
- FilterChip: 36.dp pill, selected is primary bg with onPrimary text, unselected is surface container with muted text and a 1.dp hairline border.
- BottomNav: 68.dp height, nav bar background at 94 percent, 1.dp top hairline, outlined icons when inactive and filled when active, labelSmall 11.sp, unselected muted.
- Splash: canvas background, centred logo mark, name in headlineMedium, muted subtitle, about 2 seconds.
- One shared card (DreamVidCard): surface container, 16.dp radius, 1.dp hairline border, 16.dp padding.

Adapted to KidFort, not copied wholesale:
- KidFort red #E11D2E stays the primary (RareVid primary is white on dark / dark on light); the primary pill is red with white text in both themes.
- No RareVid branding, names, video features, credits, flame icon, or violet glow copied. No Poppins font: KidFort has no font files, so FontFamily.Default is used with RareVid sizes, weights and letter spacing.
- The old KidFort glassmorphism is gone: pink gradient backgrounds, translucent white cards and drop shadows are replaced by the canvas, hairline-bordered cards and flat red pill buttons. The old GradientButton, OutlineButton and GlassCard names are kept as compatible wrappers so existing screens keep working, but their internals are now the RareVid-style pill and card.
- Bottom nav keeps KidFort's 5 tabs (Home, Screen Time, Apps, Location, Alerts); there is no centre create button as in RareVid.
- Files changed: ui/theme/Color.kt, Type.kt, Theme.kt, ui/components/Components.kt, ui/navigation/Navigation.kt (outlined/filled icon pairs), MainActivity.kt (custom 68.dp bottom nav), ui/screens/OnboardingScreens.kt, ParentScreens.kt, ChildScreens.kt, PairingPermissions.kt, SettingsScreens.kt, SubscriptionScreen.kt, res/values/colors.xml (window background #F8F8FA).
- All functionality, navigation and ViewModel calls are unchanged. No new dependencies, no new permissions, no hidden mode, no SMS/call reading.
- NOT verified visually: no JDK/Gradle in this sandbox, so this still needs a cloud build and an emulator screenshot check, including the starting screen and Home screen.

## Onboarding redesign, 27 Nov 2026

The user said the starting UI was extremely poor. OnboardingScreen was redesigned to premium quality in app/src/main/java/com/minusflow/kidfort/ui/screens/OnboardingScreens.kt, reusing Theme.kt colors and Components.kt GlassCard / GradientButton / OutlineButton, with no new dependencies and no new permissions. It now has a shield hero in a red gradient circle, the KidFort wordmark with the tagline "Keep your kids safe, every day.", a 2 by 2 staggered feature grid (Screen Time, App Control, Location, Safety Alerts, core Material icons only), a glass mode-choice card, and the honest line "KidFort does not read messages, calls, or photos." PinSetupScreen and PinUnlockScreen were polished to match: same gradient background and hero badge, large PIN dots, and number-password input. Functionality is unchanged: Parent Mode still goes to PinSetup, Child Mode still goes to Pairing. This redesign has NOT been verified visually: no JDK/Gradle in this sandbox, so it still needs a cloud build and an emulator screenshot check.

## Cloud build history, 27 Nov 2026

- Repo minusflowofficial/KidFort, branch main. All 67 scaffold files pushed, commit 9f825f27. Workflow .github/workflows/android.yml added via the GitHub website, commit e1656df.
- Run #1 failed in 23s at Set up Android SDK: android-actions/setup-android tried to install a package called tools that no longer exists. Fixed in commit 3330da2 by using the runner preinstalled SDK via sdkmanager.
- Run #2 failed at :app:compileDebugKotlin in 3m 17s, total run 3m 52s, no APK. A browser report of the log claimed the error was AppInfo.kt:20:22, function getTotalTimeSeconds missing from com.kidfort.app.data.model.AppInfo. That claim is NOT verified: no AppInfo.kt, no getTotalTimeSeconds, and no com.kidfort.app package exist in the local project or in the GitHub repo (code search returns 0 matches). Do not trust that path; it looks like a misread log.
- Real compile error found by full audit of all 44 Kotlin files: ui/navigation/Navigation.kt imports androidx.compose.material.icons.Icons and Icons.Filled.Home, Schedule, Apps, LocationOn, Notifications, but no Material Icons dependency existed in app/build.gradle.kts or the version catalog, and Material 3 1.3.0 (Compose BOM 2024.09.00) no longer bundles the icons library. That is an unresolved reference at compileDebugKotlin. Fixed by adding androidx.compose.material:material-icons-extended 1.7.2 to gradle/libs.versions.toml (materialIcons version) and implementation(libs.androidx.material.icons.extended) in app/build.gradle.kts. The fix was NOT verified by a build: no JDK or Gradle exists in this sandbox, so the next cloud build must confirm it.
- Other audit findings: no other undefined functions, properties, imports, Room DAO mismatches, or data-class field mismatches were found in the 44 Kotlin files or the 6 test files. Cross-package name collisions exist only as same names in different packages (PairingCode in util vs data.local, ScreenTime in util vs Screen in navigation, Subscription in util vs Screen in navigation); every use resolves unambiguously, and Repositories.kt aliases the util PairingCode as PairingRules. No fix needed there.
- Unverified without a build: whether material-icons-extended 1.7.2 resolves, whether the lambda CircularProgressIndicator overload in Components.kt is accepted by material3 1.3.0 (both overloads are listed in the current Material 3 API reference), and whether AGP 8.5.2 accepts compileSdk 36 (warning expected). Check the next run log for these.

## Final scaffold status

No GitHub, no cloud build, no APK build, no downloads, at the owner request.
Everything that could be finished in code without a build is finished in this
scaffold. The next step is a cloud build, which was not attempted here.
What is complete in code, what is UI-only, and what still needs a build,
a backend, and on-device testing is in docs/FEATURE_STATUS.md.

## Static checks run in this final scaffold

- File count: 66 files, 44 Kotlin files
- Unit tests: 40 tests in 6 files, reviewed by reading, not run
- Brace and parenthesis balance on all Kotlin files: none unbalanced
- Emoji and em-dash scan: none found
- Hardcoded backend and API key scan: none found, only https://api.example.com as a placeholder label in Settings
- Manifest permission scan: no SMS, call log, audio or contact permissions as uses-permission elements
- SafeKid leftover scan: only the deliberate README note, Formerly known as SafeKid in PRD v1.0


## What was NOT done locally, and why

No JDK, Android SDK, or Gradle distribution was downloaded or
installed in this environment, and no full Gradle build was run.
The sandbox has no Java installed, and Java network access is
blocked in this environment, so a local Gradle build cannot succeed
here. That is a blocker for local verification, not a code failure.

## Lightweight static checks run here

- File structure listing
- Search for forbidden copy: em dashes and emojis in strings and UI copy
- Search for forbidden Play-track features: hidden icon, SMS reading, call reading, telephony permissions
- Search for hardcoded backend URLs and API keys
- Brace balance check on Kotlin files
- Unit-test logic review by reading the tests against the code they test

## Cloud build route, next step, on hold at owner request

No GitHub repo was created in this final scaffold, and no cloud build was run.
When the owner approves it, the steps below are the next step.

1. Create a private GitHub repository in the owner account, install the Muse GitHub App on it, and push these text files.
2. Upload `gradle/wrapper/gradle-wrapper.jar` through the GitHub web upload page. It is a binary and is not committed in this scaffold.
3. Add a GitHub Actions workflow that sets up JDK 17 and the Android SDK on the runner, runs `./gradlew assembleDebug --stacktrace`, runs `./gradlew testDebugUnitTest`, and publishes the APK and logs to a `ci-reports` branch.
4. Read the build log, fix errors, push again, repeat until green.
5. Install the exact APK on the Vivo Y36 (Android 13) and run the PRD Section 14 test protocol: install and launch, two-phone pairing, one rule change, one install request, one SOS, one geofence event, and a reboot test. No build is delivered until that protocol has been run against the exact file.

## Owner-side blockers

- Backend deployment: pairing, sync, alerts and subscription status cannot work across devices until the backend is deployed. The app runs in local-only mode until then.
- Google Play Developer account: one-time 25 USD fee, in the owner name.
- Signing keystore: created and held by the owner, never shared in chat, never committed to a repository.
- Play Console subscription products: kidfort_basic_monthly, kidfort_basic_yearly, kidfort_premium_family_monthly, kidfort_premium_family_yearly, kidfort_premium_plus_monthly, kidfort_premium_plus_yearly. These exact IDs must be created in Play Console with prices set before a release build.
- Final product name: KidFort, chosen by the user on 27 Nov 2026. Package is `kidfort.rarestudio.com`, app name is KidFort in English and Urdu strings.

## RareVid structural clone, 28 Nov 2026

The user said the first clone was not a clone at all: it only changed
theme tokens and the layout stayed identical, so the app looked the
same as before. This change copies RareVid's LAYOUT STRUCTURE, not
just its colours.

Layout copied, by source screen:
- SplashScreen.kt: black background, centred 180.dp logo mark, app
  name in headlineMedium below it, muted subtitle below that, about
  2 seconds then auto-navigate. KidFort version: black canvas, 180.dp
  red rounded-square mark with a 90.dp white shield, "KidFort"
  headlineMedium white, subtitle "MinusFlow" in grey, auto-navigates
  after 2000 ms. A real Splash route is now the app start destination.
- SignInScreen.kt: 28.dp horizontal padding, back arrow top-left with
  a 28.dp icon, 48.dp spacer, headlineLarge Bold title, titleMedium
  muted subtitle, 32.dp spacer, OutlinedTextField with 28.dp radius
  and leading icon, 14.dp gaps, full-width 56.dp pill primary button,
  divider with "or", secondary pill button, bottom link row.
  Onboarding, PIN setup and PIN unlock now follow this layout. The
  old 2x2 feature grid and GlassCard mode-choice layout are removed
  from Onboarding: Parent Mode is the full-width 56.dp pill, then the
  "or" divider, then Child Mode as a secondary 56.dp pill, with the
  trust line at the bottom.
- HomeScreen.kt: 56.dp top bar with title and settings icon, banner
  slider with 3 slides auto-advancing every 4 seconds with dots,
  horizontal chips row of 36.dp pills with selected as primary bg,
  2x2 big cards with a tilted stacked icon visual on the right and
  label only, then a horizontal Trending-style row. KidFort Home now
  follows this: banner slides are Screen Time, App Control and
  Location; chips are All, Today, This Week; big cards are Screen
  Time, Apps, Location and Alerts, each opening that tab; the
  horizontal row is "Top apps today" from the real ViewModel data.
  The child name and time remaining stay as a summary row, and Lock
  Now and Pause internet stay as the bottom pill buttons.
- BottomNav.kt: verified as already in use in MainActivity.kt: 68.dp
  height, nav bar background at 94 percent alpha, 1.dp top hairline,
  outlined icons inactive and filled icons active, labelSmall 11.sp,
  unselected muted. Five tabs, Home, Screen Time, Apps, Location,
  Alerts, no centre create button.

Adapted, not copied: KidFort name, KidFort red #E11D2E primary,
parental-control function, all ViewModel calls and navigation. No
RareVid branding, video features, credits, Firebase, Google sign-in
or RareVid text. Core Material icons only. Theme tokens from the
first clone are kept (dark canvas #09090B, light #F8F8FA, hairline
borders, shapes 12/16/24/28). No pink gradients or drop shadows
were brought back.

Files changed: ui/screens/OnboardingScreens.kt (rewritten, Splash
added), ui/screens/ParentScreens.kt (Home rewritten), MainActivity.kt
(Splash start destination, PIN back buttons, Home navigation and
settings callbacks), ui/navigation/Navigation.kt (Splash route),
ui/components/Components.kt (56.dp height option for the primary and
secondary pill buttons), docs/BUILD.md (this section).

Still needs: a cloud build and emulator screenshots of Splash,
Onboarding, PIN setup, PIN unlock and Home to verify the new layout
visually. A static check cannot prove that. The previous run #4 APK
does not contain this redesign.

## Dark and Light themes, 28 Nov 2026

The user asked for both Dark and Light themes, not dark only.
The forced-dark change from the missing-features pass is undone;
both schemes are live and switchable.

- Preference: DataStore key "theme" in KidFortPreferences, values
  "dark", "light" or "system". Default is "dark" (RareVid black).
  KidFortViewModel holds it in state as themePreference and saves
  it with setThemePreference; MainActivity reads it and passes it
  to KidFortTheme, so the whole app switches at once.
- KidFortTheme now takes KidFortThemePreference (DARK, LIGHT,
  SYSTEM). Dark uses canvas #09090B, Light uses canvas #F8F8FA,
  both with KidFort red #E11D2E primary. System follows
  isSystemInDarkTheme(). Both schemes were already defined; the
  forced-dark code that ignored them is removed.
- Switching: Settings has a Theme section with Dark, Light and
  System options, each with a short description and a selected
  dot. Home has a quick toggle in the top bar (sun icon in dark,
  moon icon in light) that switches Dark and Light; System is
  chosen in Settings only.
- System bars: MainActivity sets the status and navigation bar
  colour and light/dark icon flags from the resolved theme on
  every change. The XML launch theme stays dark #09090B (the
  default), and Compose takes over as soon as the app starts.
  values-night colors.xml was corrected from #141014 to #09090B
  so the night launch background matches the dark canvas.

Files changed: ui/theme/Theme.kt, data/local/Preferences.kt,
ui/KidFortViewModel.kt, MainActivity.kt,
ui/screens/ParentScreens.kt (Home quick toggle),
ui/screens/SettingsScreens.kt (Theme section),
res/values/themes.xml (comment), res/values-night/colors.xml.

Still needs: a cloud build and emulator screenshots of Home and
Settings in Dark, Light and System to verify both themes visually.
A static check cannot prove that.

## Under Maintenance style and starting animations, 28 Nov 2026

The user asked if the starting screen has proper animations, and to
copy RareVid's Under Maintenance style too.

Maintenance screen, layout copied from RareVid's
MaintenanceScreen.kt, KidFort text only:
- New ui/screens/MaintenanceScreen.kt, route "maintenance" in
  Navigation.kt, wired in MainActivity.kt. Full-screen black canvas
  #09090B with a top-to-bottom vignette gradient (#141418 to
  #09090B). Back is blocked with BackHandler, like RareVid.
- Hero, 260.dp tall: two crossed caution-tape bands, back band
  +8 degrees, dim yellow #B89212, 42.dp tall; front band -9 degrees,
  bright hazard yellow #F5C518, 48.dp tall. Each band is a yellow
  ribbon with 45 degree black diagonal stripes and black trim lines
  top and bottom, with a soft drop shadow. Centred locked padlock
  medallion, 126.dp circle, yellow 2.dp border, dark inner circle,
  white Lock icon 52.dp.
- Bottom card: full width, 20.dp horizontal padding, 24.dp radius,
  card #121215, 1.dp hairline border #14FFFFFF, 24.dp horizontal and
  28.dp vertical padding, centred title "Under Maintenance"
  headlineSmall SemiBold white, message bodyMedium grey #A1A1AA,
  24.dp spacer, then a 52.dp white pill Retry button with black
  titleMedium SemiBold text, or a checking state with a 20.dp
  CircularProgressIndicator and "Checking status" muted text.
  Footer: "KidFort", muted #63636B, 12.sp Medium, 0.6 letter
  spacing.
- Entrance animations, all 250 ms or less: tape bands slide in
  from opposite sides (250 ms, 0 and 50 ms delay), padlock scales
  in with a spring from 0.8x, card fades and slides up at 150 ms,
  footer fades in at 300 ms.
- Preview: DataStore key "maintenance_mode" in KidFortPreferences,
  maintenanceMode in KidFortUiState, setMaintenanceMode in the
  ViewModel, default false. Settings has a "Maintenance mode
  (preview)" Switch card; turning it on opens the Maintenance
  screen at once. Splash also routes to Maintenance instead of
  Onboarding when the flag is true. Retry shows the checking state
  for 1.2 seconds, turns the flag off, and goes to Onboarding.

Starting animations, verified and tightened:
- Screen transitions in MainActivity: 250 ms slide plus fade.
- Splash: logo scales in with a spring from 0.8x; name and
  "MinusFlow" subtitle fade plus slide up, 250 ms at 100 ms delay;
  auto-navigates after 2000 ms.
- Onboarding: title and subtitle fade in at 0 ms, buttons and
  "or" divider at 150 ms, trust line at 300 ms. The shared
  fadeEnter was 400 ms and is now 250 ms, matching the fast
  animation style used everywhere else.
- PIN setup and unlock: title and subtitle at 0 ms, PIN dots and
  field and buttons at 150 ms (250 ms fades); back arrow now fades
  plus slides in at 250 ms instead of appearing as a hard cut.
- PIN dots pop to 1.25x with a spring when a digit is entered;
  bottom-nav icons scale to 1.15x when selected; primary buttons
  press to 0.96.

Files changed: new ui/screens/MaintenanceScreen.kt,
ui/navigation/Navigation.kt (Maintenance route),
MainActivity.kt (Maintenance destination, Splash routing,
Settings wiring), data/local/Preferences.kt (maintenance_mode
key), ui/KidFortViewModel.kt (maintenanceMode state),
ui/screens/SettingsScreens.kt (Maintenance preview Switch),
ui/screens/OnboardingScreens.kt (fadeEnter 400 ms to 250 ms,
back-arrow entrance).

Still needs: a cloud build and emulator screenshots of the
Maintenance screen (tape bands, padlock, card, Retry, checking
state), Splash, Onboarding and the PIN screens to verify the
animations and the new layout visually. A static check cannot
prove that.

## Package rename, animations, working permissions, Profile, 28 Nov 2026

Package renamed at the user's request from `com.minusflow.kidfort` to
`kidfort.rarestudio.com`: namespace and applicationId in
app/build.gradle.kts (debug builds are now
`kidfort.rarestudio.com.debug`), every Kotlin package declaration and
import, AndroidManifest activity names (relative names, so they follow
the new package), proguard rules, emulator-test.yml adb commands, and
the docs. Source trees moved to
app/src/main/java/kidfort/rarestudio/com/ and
app/src/test/java/kidfort/rarestudio/com/. The 6 unit test files were
restored from the GitHub repo after the move (the first copy dropped
them) and re-written under the new package. No `com.minusflow.kidfort`
remains anywhere except the README line noting the former package.
This changes the installed app identity: an old install will not
update to the new package, it is a different app and must be installed
fresh.

Animations, all fast (250 ms or less, no blur): screen transitions in
MainActivity are now 250 ms slide plus fade; a shared
AnimatedCardEntrance helper (fade plus slide up, 250 ms, per-card
delay) staggers the Home Controls, Live now and banner sections; the
Home banner now slides visibly with AnimatedContent (slide plus fade,
250 ms) instead of cutting; the Splash logo scales in with a spring
from 0.8x and its texts fade in; PIN dots pop to 1.25x with a spring
when a digit is entered; bottom-nav icons scale to 1.15x when selected;
press scale 0.96 moved inside KidFortPrimaryButton so every primary
button animates (GradientButton no longer scales twice). The progress
ring was already animated with a spring.

Permissions that work: new enforcement/PermissionActions.kt. Every
permission row opens the exact Android settings screen: Usage Access
to ACTION_USAGE_ACCESS_SETTINGS, Device Admin to
ACTION_ADD_DEVICE_ADMIN with the KidFort receiver, VPN consent through
VpnService.prepare, Location to the app details page, Notifications to
ACTION_APP_NOTIFICATION_SETTINGS, Battery optimisation to
ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, Overlay to
ACTION_MANAGE_OVERLAY_PERMISSION, Accessibility to
ACTION_ACCESSIBILITY_SETTINGS. Granted state is re-read from the
system on every "Check again" tap, never from a stored flag. The
checklist also has "Skip for now", which goes to Parent Home, and
Settings has a Permissions card with the same live rows, so skipped
permissions can be granted later. One real bug fixed on the way:
UsageStatsHelper.hasUsageAccess returned true whenever the query
returned a list, and without access Android returns an empty list,
not null. It now checks for a non-empty result.

Profile: new ui/screens/ProfileScreen.kt and the "profile" route.
Settings has a Profile card at the top (initial avatar, name, email,
plan) that opens it, and the Home top bar has an initial-avatar button
that opens it too. Profile shows the initial avatar, editable name and
email (saved to DataStore through the ViewModel), verification status,
children list with Add Child, plan with Open subscription, Change PIN,
Sign out (locks Parent Mode and returns to onboarding), and Delete my
account behind a confirmation dialog (local deletion only; backend
deletion is still pending and the UI says so).

Files changed: app/build.gradle.kts, AndroidManifest.xml,
proguard-rules.pro, .github/workflows/emulator-test.yml, all Kotlin
sources moved to kidfort/rarestudio/com, new
enforcement/PermissionActions.kt and ui/screens/ProfileScreen.kt,
ui/components/Components.kt, ui/screens/OnboardingScreens.kt,
ui/screens/ParentScreens.kt, ui/screens/PairingPermissions.kt,
ui/screens/SettingsScreens.kt, MainActivity.kt,
ui/navigation/Navigation.kt, data/local/Preferences.kt,
ui/KidFortViewModel.kt, enforcement/UsageStatsHelper.kt, README.md.

Still needs: a cloud build, then emulator and on-device tests. The
package rename must be verified first (a wrong package breaks the
build and the install), then the real permission screens on a real
phone, the Skip and add-later flow, Profile edit/save/sign out/delete,
and the animations seen on screen. A static check cannot prove any
of that.

## Milestone 2: controls that actually control, 28 Nov 2026

The functional audit (docs/FUNCTIONAL_TEST_AUDIT_2026-11-28.md) found the
headline controls changed local state only. This pass wires them to real
enforcement. Not pushed, not built, not emulator tested yet.

- Lock Now: KidFortViewModel.lockNow() now calls
  UninstallProtection.lockDeviceNow(), which calls
  DevicePolicyManager.lockNow() when Device Admin is active and returns
  false otherwise. When Device Admin is off the flag is NOT flipped; the
  Home screen shows the error and an "Open Device Admin settings" button.
  The old flag-only lockNow is gone.
- Pause / Resume Internet: KidFortVpnService is a real VpnService now.
  Paused mode adds the 0.0.0.0/0 route and drops every packet, so the
  phone has no internet until Resume. Filter mode routes only the
  well-known DNS servers, parses plain DNS queries, drops blocked
  hostnames with no answer, and forwards allowed queries to 8.8.8.8
  through a protected socket, writing the real answer back into the
  tunnel. The Home screen asks for VPN consent through the system
  dialog first; a declined consent is shown as an error, never stored
  as a working pause. What it does NOT do: DNS over HTTPS, hardcoded
  DNS to unlisted servers, cached records, IPv6, or SafeSearch forcing
  at the network level.
- App blocking, limits, bedtime, school, study: new
  enforcement/EnforcementRules.kt loads one snapshot from Room AppRule
  rows, ChildProfile limits and windows, DataStore mode switches and
  allowed package sets, and real UsageStats minutes. New
  enforcement/ForegroundWatchService.kt polls the foreground app every
  3 seconds and shows BlockScreenActivity (with the reason) when a rule
  is hit; enforcement/EnforcementWorker.kt does the same check every 15
  minutes as a backstop. Both use enforcement/EnforcementActions.kt.
  The block screen needs Usage Access plus "Display over other apps";
  without overlay the fallback is a notification plus an alert row.
  Mode switches and the internet pause are now persisted in DataStore,
  so rules survive a restart. KidFortApp and BootReceiver enqueue the
  worker and restart the watch service.
- Live location: enforcement/LocationTrackingService.kt now runs as a
  foreground service, reads the last known location at once, requests
  GPS and network updates every 60 seconds or 10 metres, stores every
  point in Room, and posts geofence enter/leave alerts. The Location
  screen loads the stored trail and shows the real last point. Cross
  device live location still needs the backend, which does not exist.
- SOS and tamper alerts: new enforcement/AlertNotifier.kt stores every
  alert in Room and posts a system notification on this phone. SOS,
  tamper (including Device Admin disabled in the receiver) and geofence
  alerts all use it. Remote delivery to another phone still needs the
  backend. TamperMonitor.isDeviceAdminActive now really checks the
  DevicePolicyManager instead of returning false.
- Splash: the wide logo is gone from starting screens. Splash and
  Onboarding use only the shield icon (R.drawable.ic_launcher_foreground).
  A short soft intro jingle (generated in code by util/IntroJingle,
  AudioTrack sine arpeggio C5 E5 G5 C6, 2.4 seconds) plays once on
  Splash when the ringer is normal, stops when Splash leaves, and
  has a speaker mute button. No audio file: Run 30 failed in
  :app:mergeDebugResources on res/raw/intro_jingle.wav, so the file
  was removed and the chime is synthesised in code instead.
  No new permissions for audio.
- New files: enforcement/AlertNotifier.kt, EnforcementRules.kt,
  EnforcementActions.kt, ForegroundWatchService.kt,
  util/IntroJingle.kt. Changed: enforcement/VpnFilterService.kt,
  EnforcementWorker.kt, LocationTrackingService.kt, DeviceAdmin.kt,
  UninstallProtection.kt, TamperMonitor.kt, BootReceiver.kt,
  data/local/Preferences.kt, ui/KidFortViewModel.kt, MainActivity.kt,
  KidFortApp.kt, ui/screens/ParentScreens.kt, ChildScreens.kt,
  BlockScreenActivity.kt, OnboardingScreens.kt, AndroidManifest.xml
  (ForegroundWatchService, dataSync; no new permissions).
- Out of scope, not built here: Play Billing purchase wiring, Live View
  frame capture/encoding/transport, parent selfie/face verification,
  backend sync and the Cloudflare admin panel. Google login is
  now built: see Firebase Auth login below.
- Still needs: a cloud build, then the six decisive runtime checks on
  an emulator or the Vivo Y36: block an app and open it, Lock Now,
  Pause Internet then browse, a 1-minute limit, Live View, and a
  subscription purchase attempt. Checks 1 to 4 should now pass when
  their permissions are granted; 5 and 6 still fail by design.

## Firebase Auth login (28 Nov 2026)
- Project: KidFort, project ID kidfort-dac9d, Spark plan, Google Analytics off.
  app/google-services.json is the config downloaded from that project
  (package kidfort.rarestudio.com). Google services plugin applied in
  app/build.gradle.kts; Firebase BOM 33.7.0 and firebase-auth-ktx only,
  no Analytics, no other Firebase products.
- Both providers are enabled in the Firebase Console: Email/Password
  and Google, support email wendywilliams0786@gmail.com.
- New: data/auth/FirebaseAuthRepository.kt (email sign in, sign up,
  password reset, Google sign in through Credential Manager with a
  Google ID token verified by Firebase, plain-language errors, sign
  out) and ui/screens/AuthScreen.kt (SignIn layout, 28.dp padding,
  28.dp-radius fields, 56.dp pill buttons, show/hide password,
  loading state, forgot password, sign in / create account toggle).
- Flow: Onboarding Parent Mode goes to the Auth screen first when no
  parent is signed in; after sign in the parent sets or unlocks the
  PIN as before. Child Mode never asks for an account. A signed-in
  parent stays signed in across restarts through the Firebase
  session. Profile shows the signed-in Firebase email and Sign out
  signs out of Firebase Auth too. The PIN plus BiometricPrompt
  unlock is unchanged: Auth is login, PIN is the local unlock.
- Google sign in needs the web client ID from google-services.json
  (generated string default_web_client_id). The google-services.json
  in the repo was downloaded before Google sign in was enabled and
  has an empty oauth_client list, so it has no web client ID. Until
  a refreshed google-services.json is downloaded from the Firebase
  Console and put in app/, the Google button shows a clear setup
  error instead of signing anyone in. Email sign in works with the
  current file. Re-download after enabling Google, replace
  app/google-services.json, and rebuild.
- Not built here: parent selfie/face verification, Play Billing
  purchase wiring, Live View streaming, backend sync.
