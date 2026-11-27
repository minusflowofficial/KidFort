# KidFort, final scaffold, feature status

Honest status, PRD Section 13 method: a feature is Done only when its
screen, logic and callers are checked in code and exercised running.
Nothing in this scaffold has been run on a device or emulator, so
nothing here is claimed as tested running. Done in code means the
screen, the logic and the callers exist in code and were reviewed by
reading them. It does not mean verified running.

Project: KidFort, package kidfort.rarestudio.com, native Kotlin,
Play Store track only, visible and transparent.

## Cloud build status, 27 Nov 2026

Run #1 failed at Set up Android SDK (package tools not found), fixed
in commit 3330da2. Run #2 failed at :app:compileDebugKotlin in
3m 17s, no APK. Full audit found one real compile error: Navigation.kt
used Material Icons with no icons dependency declared; fixed by adding
material-icons-extended 1.7.2. The fix is NOT verified by a build yet.
A browser log report claiming AppInfo.kt / getTotalTimeSeconds /
com.kidfort.app was checked and is false: no such file, function, or
package exists locally or in the repo. See docs/BUILD.md.

## Status key

- Done in code: screen, logic and callers exist in code, reviewed by reading.
- Partial: logic or UI exists and is wired to real state, but a named
  piece is still missing, usually on-device enforcement or backend sync.
- UI-only: screen exists, the real action needs the backend, Play
  Billing, or a device service that is not wired yet.
- Missing: not in code in this scaffold.
- Excluded: deliberately not built for the Play track.

## Features reported missing by the user, 28 Nov 2026, implemented in code

The user tested the Run #6 APK on their own phone and reported:
control buttons missing or hidden, style not like RareVid, no real
installed-apps list, no app install and uninstall control, no Add
Child option, pairing must be code plus QR code, more than half the
features missing, no live view of what the child is doing now, and
no screen mirroring. Implemented in code on 28 Nov 2026, not yet
verified by a cloud build, emulator test, or on-device test.

| Item | Status | Note |
| --- | --- | --- |
| Force dark theme like RareVid | Done in code | KidFortTheme always uses the dark canvas #09090B scheme and ignores the system light mode. Light tokens stay in code, unused by default. Window background, status bar and nav bar are black. The screenshot was light grey because the theme followed the system; it no longer does |
| Home control buttons prominent | Done in code | Lock Now, Pause Internet and Bedtime Mode are a Controls card at the top of Home, directly under the top bar, always visible without scrolling. The old buried buttons below Top apps are removed |
| Real installed apps and app control | Done in code | AppsScreen loads the real installed-apps list from PackageManager on Dispatchers.IO, with label, package, minutes, system-app mark, Block and Allow switch per app, and per-app limits. The old screen only showed the 3 sample top apps |
| Install and uninstall control | Partial | Install approval Approve and Reject already existed and is kept. Uninstall opens the Android system uninstall prompt for the app, which the parent must confirm; a normal app cannot uninstall silently. Child-side install requests still need backend sync |
| Add Child | Done in code | Add Child button on Home (form with name and age, plan cap enforced) and a Children card in Settings. Both open the pairing code screen for the new child |
| Pairing code plus QR code | Done in code | PairingCodeScreen shows both: the 6 digit code and a scannable QR code for "KIDFORT:<code>", with a live expiry countdown. The QR code is drawn by a pure-Kotlin encoder written in this project (util/QrCode.kt, byte mode, EC level M, versions 1 to 4). No QR library was in the catalog and none was downloaded. First scan test must be done on a real phone camera |
| Live now, what the child is doing | Partial | Home has a Live now card: current foreground app from UsageStats, screen time used and left today, last known location, battery not reported yet, and last-seen time, each labelled live or last-known. Nothing is invented. Battery is not reported yet because no child battery sync exists |
| Screen mirroring, Live View | Partial | Parent can request Live View from Home, Location and Alerts. The child screen shows the request and starts screen sharing only after the child accepts the Android system screen-share prompt, through MediaProjection and a foreground service stub. Frame capture, encoding, transport and parent-side video are NOT implemented: there is no backend to stream to, so no live video reaches the parent in this build. The app never claims silent capture |
| Bottom nav overlapping system buttons | Done in code | Bottom nav uses navigationBarsPadding so it sits above the Android system navigation buttons. The screenshot showed the 5 tabs overlapping the system bar |

Updated rows from the audit above: FR-10 Usage statistics is now
wired in code (loadUsageToday replaces sample data with real
UsageStats minutes when Usage Access is granted; sample stays,
labelled, when it is not). FR-15 Block and allow list is now Done
in code for the list and toggle. FR-34 Pairing is now code plus QR
code in code. FR-35 Multiple children now has a visible Add Child
flow in code. FR-29 Live location now has a Live now card in code.

## P0 features, Play track, audited

| ID | Feature | Status | Note |
| --- | --- | --- | --- |
| FR-02 | Visible protected mode | Done in code | Child screen, time remaining, SOS, works at limit |
| FR-03 | Uninstall protection | Partial | Device Admin force-lock only, tamper detection. Full block impossible on a normal Play install |
| FR-04 | Tamper alerts | Partial | Clock, admin, permission, force-stop detection logic, alert creation wired, delivery via sync queue placeholder |
| FR-05 | Parent lock, PIN plus biometrics | Partial | PIN salted hash, PIN first, BiometricPrompt separate. Not run |
| FR-07 | Remote lock and unlock | Partial | Lock state plus DevicePolicyManager lockNow, sync queue placeholder |
| FR-08 | Daily screen-time limit, enforced | Partial | Logic and restrictionNow wired. EnforcementWorker computes, does not force-stop apps yet |
| FR-10 | Usage statistics | Partial | UsageStatsHelper written. Dashboard top apps are still labelled sample until wired to Room on device |
| FR-11 | Usage history | Done in code | Room daily_usage, recentUsage, totals by day |
| FR-12 | Bedtime mode, enforced | Partial | Window logic plus toggle wired to real state. Enforcement action not yet |
| FR-13 | School mode, enforced | Partial | Window and allowed-apps logic wired to real state. Enforcement action not yet |
| FR-15 | Block and allow list | Partial | Toggle wired to state and Room AppRule. Foreground block not yet |
| FR-16 | Block screen | Done in code | Screen names the app. Caller is the foreground check, not yet wired |
| FR-17 | Install approval | Partial | Real app name and package model, approve and reject state, sync queue placeholder. Backend sync UI-only |
| FR-20 | Web filter, DNS VPN | Partial | Keyword and category logic done. VpnService skeleton only, no DNS parsing or forwarding |
| FR-21 | Keyword blocking | Partial | Hostname matching logic done. Enforcement via VPN missing |
| FR-23 | SafeSearch forcing | Partial | Logic done for Google, Bing, Yahoo. Enforcement via VPN missing |
| FR-24 | Internet pause | Partial | Pause state wired. Filter start with consent is stated, VPN missing |
| FR-26 | Safety alerts, honestly scoped | Done in code | Feed from KidFort rules only, no message scanning claim |
| FR-29 | Live location | Partial | Service skeleton, last known only. Background refresh not implemented |
| FR-30 | Safe zones | Done in code | Create, edit, delete with name, point, radius, enter and leave events. Map point picking is a later step |
| FR-32 | SOS button | Partial | Works at limit, alert plus sync queue. Delivery needs backend |
| FR-34 | Real pairing | Partial | Format, 10 minute expiry, single-use local check. Backend verify UI-only |
| FR-35 | Multiple children | Partial | Add with plan cap enforced in repository and ViewModel. Cap is 1, 3 or 5 by plan |
| FR-36 | Parent dashboard | Done in code | Ring matches the numbers, Lock Now, Internet Pause, sync status |
| FR-38 | Alerts feed | Done in code | SOS, geofence, blocked web, tamper, low-battery feed, mark as read |
| FR-39 | Feature on and off switches | Partial | Web filter, location, bedtime, school, study toggles in real state. Child honours via sync, sync UI-only |
| FR-40 | Subscription in the app | UI-only | Screen, 3 plans, product IDs, restore, Play management link. No Play Billing wiring yet |

## P1 features, Play track, audited

| ID | Feature | Status | Note |
| --- | --- | --- | --- |
| FR-06 | Forgot PIN | Partial | Reset after website verification is described in Settings, local reset path is a placeholder until the API is connected |
| FR-09 | Per-app time limits | Partial | Limit logic and UI wired to real state. Enforcement action not yet |
| FR-14 | Study mode and reward time | Partial | Reward minutes wired, study packages state wired. Real app picker is a later step |
| FR-22 | Category blocking | Partial | Logic done, server list needs backend. Hardcoded starter list is not used as the launch list |
| FR-25 | Blocked-attempt counter | Partial | Counter in state and in weekly reports. Counting from VPN traffic needs the VPN service |
| FR-31 | Location history | Done in code | Room location_history, trail grouped by day, UI shows the trail. Live points need a device |
| FR-33 | Low-battery alert | Partial | Logic at below 15 percent plus alert creation wired. System battery broadcast receiver is not wired yet |
| FR-37 | Weekly reports | Done in code | Real report from stored rows: totals by day, totals by app, blocked attempts, alerts. No sentence report |

## P2 features

FR-18 uninstall requests and FR-19 in-app purchase block are Missing
in this scaffold. FR-27 social and message monitoring and FR-28 call
and SMS safety are deliberately excluded from the Play track, as in
the PRD. FR-01 hidden child mode is deliberately excluded from the
Play track.

## What is complete in code in this final scaffold

- Project scaffold, version catalog, Gradle wrapper properties, minSdk 26, target and compileSdk 36
- Onboarding, Parent PIN setup and unlock scaffold, Child pairing-code entry
- Permission checklist UI
- 5-button parent bottom navigation: Home, Screen Time, Apps, Location, Alerts, with 300 ms slide and fade transitions
- Home dashboard, Screen Time, Apps, Location, Alerts screens, Child protected screen, Block screen, Settings, Subscription screen
- Room database v2: children, daily_usage, alerts, safe_zones, app_rules, pairing_codes, location_history, install_requests, sync_queue
- Usage history storage and real weekly report generation
- Location history storage and trail by day
- Safe zones create, edit, delete, enter and leave events
- Per-app limits, bedtime, school and study modes wired to real state, reward time
- Install approval model and approve and reject state, with sync queue placeholder
- Parent registration: profile photo placeholder, ID verification consent, status and deletion path, PIN plus BiometricPrompt
- Subscription screen: Basic 1 child, Premium Family 3, Premium Plus 5, product IDs kidfort_basic_monthly and yearly, and the premium family and plus IDs, restore button, Play management link, owner API settings placeholder
- Alerts feed, tamper alerts, low-battery logic, SOS queueing
- Glassmorphism polish: frosted cards, red gradient buttons, spring progress ring, card entrance, button press scale to 0.96
- Unit tests: 40 tests in 6 files, reviewed by reading, not run

## What is UI-only or missing, and why

- Cross-device pairing verification: needs POST /v1/pairing/verify on a deployed backend
- Rule, request and alert sync: queue exists in Room, delivery needs the backend
- VPN DNS filter: service and consent exist, DNS parsing and forwarding are not implemented
- Live location background refresh: service exists, refresh is not implemented
- Enforcement force-stop and foreground block: worker computes the state, the action is not wired until on-device verification
- UsageStats wiring to the dashboard: helper is written, dashboard top apps are still labelled sample
- QR code scan test: the encoder is written in code and not yet scanned by a real phone camera
- Live View streaming: MediaProjection prompt and foreground service stub exist, frame capture, encoding, transport and parent-side video are not implemented, and need a backend
- Subscription purchase: no Play Billing wiring, products do not exist in Play Console yet
- Map point picking for safe zones: name and radius are stored, map picking is a later step
- Profile photo picker: button is present, picker wiring is a later step
- Battery broadcast receiver: low-battery logic exists, the system trigger is not wired yet

## Deliberately excluded, Play track

- Hidden child mode (FR-01), hidden icon, disguised name, secret dial code
- SMS, call content, and social-media message reading (FR-27, FR-28)
- Telephony permissions
- Full uninstall blocking on a normal install, see UninstallProtection.kt

## Visibility split

- Play: always visible, VisibilityPolicy.isChildVisible(PLAY, *) returns true
- Direct APK only: parent-controlled visibility flag, default visible, explicit consent, never merged into the Play build

## Package rename, animations, working permissions, Profile, 28 Nov 2026

- Package is now `kidfort.rarestudio.com` (debug: `kidfort.rarestudio.com.debug`), formerly `com.minusflow.kidfort`. Old installs do not update to it.
- Animations: 250 ms screen transitions, staggered card entrance on Home, sliding Home banner, Splash logo scale-in, PIN dot pop, bottom-nav icon scale on selection, press scale 0.96 on primary buttons. All under 300 ms, no blur.
- Permissions: every checklist and Settings row opens the exact Android settings screen and re-reads the real granted state on "Check again". Skip for now goes to Parent Home; skipped permissions can be granted later in Settings, Permissions.
- Profile: Settings Profile card and Home avatar button open the Profile screen (edit name and email, verification status, children, plan, Change PIN, Sign out, Delete account with confirmation and local deletion only).
- Still missing: QR code scan test with a real camera; Live View streaming; backend deletion for account delete; profile photo picker (initial avatar only); on-device verification of the package rename and the real permission screens.
