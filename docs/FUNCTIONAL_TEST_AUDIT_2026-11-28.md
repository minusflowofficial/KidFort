# KidFort functional test, code audit, 28 Nov 2026 (updated)

Updated 28 Nov 2026, midday PKT. This version supersedes the 11:35 PKT
audit in this same file. It re-audits the code at the head named in the
workstream brief (repo minusflowofficial/KidFort, main, commit 7a31446)
after the Milestone 2 changes, and it records the pricing and child-name
fixes made in this same workstream. Read the method box first: several
verdicts from the morning audit are now wrong, because the code changed,
and one new critical finding was not in the morning audit at all.

## Method, and what this is NOT

- This is a static code audit of the local project at
  `~/workspace/projects/kidfort/` (package `kidfort.rarestudio.com`),
  read file by file and cross-checked by searching for every caller of
  every function that matters. It is NOT a runtime test: no APK was
  launched and no emulator booted in this audit. No build was run, no
  build result is claimed, and no APK link is given here.
- Runtime testing is still blocked on this VM and on GitHub for the
  same reason: no KVM (`/dev/kvm` absent, no vmx/svm CPU flags).
  GitHub Emulator Tests #1 to #4 all failed on runner infra, not on
  the app, and the local x86_64 AVD exits with "x86_64 emulation
  currently requires hardware acceleration". The Vivo Y36 (Android 13,
  the reference device) remains the only route that can confirm what
  actually appears on screen. But the findings below are already
  decided by the code, and no emulator run can make a state-only
  button enforce anything, or make a function with no caller run.
- The local folder has no `.git`, so the head commit 7a31446 could not
  be verified locally against GitHub. Line numbers below are as read
  on 28 Nov 2026 around midday PKT. Another workstream owns
  MainActivity.kt, Navigation.kt, OnboardingScreens.kt and
  IntroJingle.kt, and those files moved during this audit (the PIN
  call sites in OnboardingScreens.kt were at lines 425 and 515 in the
  morning and at 449 and 539 by midday), so treat line numbers as
  pointers, not as fixed addresses.
- Verdicts. "Works in code" means the full path exists in code and is
  called from the UI or from a service. It does NOT mean verified
  running. Nothing in this app has been verified running in this
  audit. "State-only" means the UI changes local state or a Room row
  but no on-device action follows. "UI-only" means the screen exists
  but the action needs Play Billing, a backend, or a device service
  that is not wired. "Not built" means no code path exists at all.

## Verdict in one line

The app opens, navigates, stores settings and shows real data in
several places, and Milestone 2 made the headline controls real in
code (Lock Now locks through Device Admin, Pause Internet runs a real
TUN VPN, the foreground watch and the worker check rules and show the
block screen, location tracking is a real foreground service, and the
PIN is a real salted hash). But the background enforcement chain is
dead in practice, because no child profile ever reaches Room and every
background check reads its child from Room (Section 2). Child Mode
cannot be opened at all, because the pairing screen never calls its
own success callback (Section 3.14). Subscription still cannot be
bought, Live View still streams nothing, and there is still no backend,
so nothing syncs between two phones.

## Changes made in this workstream, 28 Nov 2026 midday

- Pricing: SubscriptionScreen.kt was rewritten. "Choose plan" no longer
  calls any plan setter and no longer grants a plan. Tapping a plan,
  Restore, or Manage in Play only shows a message that Play Billing is
  not wired yet, that no payment was taken, and that the plan has not
  changed. The screen states up front that purchases are not available
  yet, that the products do not exist in Play Console yet, and that no
  price is set. The three plans are unchanged: Basic 1 child, Premium
  Family 3 children, Premium Plus 5 children.
- Plan grant path removed: KidFortViewModel.setPlan was deleted
  (KidFortViewModel.kt:933 now holds a comment explaining why it must
  not come back as a local setter). A plan must only change when Play
  Billing confirms a real purchase or the owner API confirms a real
  grant. The plan id stays "basic" and is not persisted, which is
  honest while no purchase exists.
- Sample child removed: KidFortViewModel no longer seeds "Ayesha", age
  10, 120 minute limit, and no longer seeds sample top apps or a sample
  blocked-website alert. Children, top apps and alerts all start empty,
  and used minutes today starts at 0 (KidFortViewModel.kt:63).
  selectChild now ignores unknown ids (KidFortViewModel.kt:890).
- Child-name presentation: ParentScreens.kt now shows a proper empty
  state instead of a fake child. Home says "No child added yet" with
  "Tap Add Child above to add your first child" (ParentScreens.kt:411),
  the title row says "Add a child to start" instead of "0m left today"
  (ParentScreens.kt:538), the "Last seen" line no longer claims sample
  usage when there is no data (ParentScreens.kt:435), the Top apps
  subtitle says "No usage yet today" when the list is empty
  (ParentScreens.kt:562), and Screen Time shows a "No child added
  yet" card instead of limit fields with default values for a child
  that does not exist (ParentScreens.kt:592).

## Summary table

| Feature | Verdict | Evidence, short form (detail in Section 3) |
| --- | --- | --- |
| Firebase email/password sign in, sign up, password reset | Works in code | FirebaseAuthRepository.kt:75, 121 area |
| Google sign in | Works in code, setup caveat | FirebaseAuthRepository.kt:121, Credential Manager |
| PIN salted hash, lockout, biometrics | Works in code | KidFortViewModel.kt:400, 426; OnboardingScreens.kt:449, 539 |
| Lock Now, one shot, Device Admin | Works in code | KidFortViewModel.kt:490; UninstallProtection.kt:36 |
| Pause Internet, TUN VPN drop-all | Works in code | KidFortViewModel.kt:529; VpnFilterService.kt:64, 101 |
| Web filter matching logic | Works in code | WebFilter.kt:19, 28; VpnFilterService.kt:135 |
| Web filter enforcement, filter mode | Not built as a running path | No caller starts the VPN in filter mode |
| SafeSearch forcing | Not built as a running path | WebFilter.kt:32, never called by the VPN |
| Screen-time, per-app, bedtime, school, study enforcement | Works in code, blocked in practice | Section 2; EnforcementRules.kt:74; ForegroundWatchService.kt; EnforcementWorker.kt:23 |
| Block screen | Works in code | EnforcementActions.kt:41; needs overlay, else notification |
| Installed apps list, Block/Allow, per-app limits | Works in code for list and toggle | KidFortViewModel.kt:643, 679; enforcement blocked, Section 2 |
| Uninstall an app | Works in code, system prompt only | ParentScreens.kt AppsScreen; silent uninstall impossible |
| Install approval Approve/Reject | State-only | KidFortViewModel.kt approve/reject; child side needs backend |
| Live location, foreground service, Room trail | Works in code, blocked in practice | LocationTrackingService.kt:89; Section 2 |
| Safe zones create/edit/delete, geofence maths | Works in code; service alerts blocked | KidFortViewModel.kt:796 area; GeofenceLogic.kt; Section 2 |
| SOS | Works in code locally; remote Not built | KidFortViewModel.kt:941; ChildScreens.kt:90 |
| Tamper alerts | State-only in practice | Only Device Admin disable posts; detectors uncalled |
| Low battery alert | Logic works in code; trigger Not built | KidFortViewModel.kt:919; no caller, no receiver |
| Pairing code plus QR, countdown | Works in code for display | KidFortViewModel.kt:746; PairingPermissions.kt:183; QrCode.kt:112 |
| Pairing verification across devices | Not built | PairingRepository.verifyLocal has no caller |
| Pairing screen, child side | UI-only | PairingPermissions.kt:53; onPaired never called |
| Add Child | State-only | KidFortViewModel.kt:878; in-memory only, no Room write |
| Child switcher | Not built | selectChild has no UI caller |
| Live View / screen mirroring | UI-only | ScreenMirror.kt; request state only, no frames |
| Subscription purchase | UI-only, now honest | SubscriptionScreen.kt; no BillingClient use anywhere |
| Themes Dark / Light / System | Works in code | Theme.kt; KidFortViewModel.kt setThemePreference |
| Profile edit name/email | Works in code | DataStore; ProfileScreen.kt |
| Profile photo picker | Not built | Initial avatar only |
| Change PIN, Sign out | Works in code | ProfileScreen.kt:208, onChangePin route |
| Delete account | State-only | KidFortViewModel.kt:366; local only, Firebase user and Room rows remain |
| Settings delete-my-data button | Not built | MainActivity.kt:459 passes an empty lambda |
| Backend URL setting | State-only | MainActivity.kt remember state; never persisted, never used |
| Permissions rows | Works in code | PermissionActions.kt; exact settings screens, real state |
| Maintenance screen | Works in code | MaintenanceScreen.kt; Retry goes to Onboarding |
| Weekly reports | Works in code, empty in practice | Reports.kt:27; recordUsage has no caller |
| Usage stats | Works in code, Home never calls it | UsageStatsHelper.kt:28; only AppsScreen calls loadUsageToday |
| Sync queue / backend | Not built | queueSync writes only; no drain, no HTTP client |
| Forgot PIN | Not built | Placeholder text only |
| Parent ID + photo / face verification on login | Not built | Photo is display only; ID is backend gated |
| Child Mode, reachable flow | Not built | Screen exists; entry is dead, Section 3.14 |
| Home tab bug, user report 28 Nov | Cannot confirm from code | Needs a runtime repro, Section 3.18 |

## 1. What the 11:35 PKT audit got wrong, fixed in Milestone 2

The morning audit was written against the Milestone 1 scaffold. The
code below it changed, so these morning claims are no longer true.
Each item names the code that replaced it.

- PIN. Morning: PinSecurity was never called, any 4 digits unlocked,
  and the unlock route was unreachable. Now false. PinSetup calls
  viewModel.setPin (OnboardingScreens.kt:449), which hashes with a
  fresh random salt (KidFortViewModel.kt:400, PinSecurity.kt). PinUnlock
  calls viewModel.verifyPin (OnboardingScreens.kt:539), which verifies
  against the stored salted hash, locks PIN entry for 60 seconds after
  5 wrong attempts (KidFortViewModel.kt:426), and never unlocks on a
  wrong PIN. Splash routes a returning parent with a PIN straight to
  PinUnlock (MainActivity.kt:283). Biometrics go through the Android
  BiometricPrompt and only unlock on prompt success (MainActivity.kt
  promptBiometrics, BiometricUnlock.kt).
- Lock Now. Morning: flag-only, no DevicePolicyManager call. Now
  lockNow calls UninstallProtection.lockDeviceNow
  (KidFortViewModel.kt:490, UninstallProtection.kt:36), which calls
  DevicePolicyManager.lockNow only when Device Admin is active and
  returns false otherwise. When Device Admin is off the button does
  not flip the flag: it shows an error and offers the Device Admin
  settings screen.
- Pause Internet. Morning: the VPN onStartCommand did nothing. Now
  KidFortVpnService establishes a real TUN interface
  (VpnFilterService.kt:64), and in pause mode adds the 0.0.0.0/0 route
  and drops every packet in the packet loop (VpnFilterService.kt:101).
  Home asks for VPN consent through the system dialog before starting
  it, and a declined consent is reported instead of stored as a pause
  (ParentScreens.kt Home, KidFortViewModel.kt:529).
- EnforcementWorker. Morning: it computed a limit, stored it unused,
  and returned success. Now doWork loads the stored rules and real
  UsageStats, checks the foreground app, shows the block screen when
  overlay is granted or posts a notification when it is not, and
  records the attempt (EnforcementWorker.kt:23). It is enqueued every
  15 minutes from KidFortApp and from BootReceiver.
- Foreground watch. Morning: the block screen had no caller. Now
  ForegroundWatchService polls the foreground app every 3 seconds and
  runs the same check as the worker (ForegroundWatchService.kt:71,
  POLL_MILLIS 3000 at line 108). It is started from MainActivity
  onCreate (MainActivity.kt:104) and from BootReceiver.
- Location. Morning: the location service did nothing and the screen
  showed last-known only. Now LocationTrackingService is a real
  foreground service requesting GPS and network updates every 60
  seconds or 10 metres, storing every point in Room and checking safe
  zones on every point (LocationTrackingService.kt:89). It starts from
  MainActivity when location permission is already granted
  (MainActivity.kt:111) and from BootReceiver.
- Google login. Morning: no Google login code existed in the app. Now
  signInWithGoogle exists through Credential Manager with a Google ID
  token verified by Firebase (FirebaseAuthRepository.kt:121), and
  app/google-services.json now carries an oauth client of type 3 (web
  client). Runtime is still not verified: the web client id is looked
  up from the generated string resource, and a missing value produces
  a clear setup error instead of a sign in.
- Splash. Morning: wide logo on both Splash and Onboarding, no sound
  at all. Now both use the shield icon drawable
  (OnboardingScreens.kt:163, 284, R.drawable.ic_launcher_foreground),
  and Splash plays a synthesized 2.4 second chime generated in code
  (OnboardingScreens.kt:115, IntroJingle.kt). This area belongs to
  another workstream; it is recorded here only so the audit stays
  accurate.
- What the morning audit still gets right: subscription cannot be
  bought, Live View streams nothing, there is no backend, pairing is
  not verified across devices, Forgot PIN is a placeholder, the
  profile photo picker is not wired, and no emulator has ever booted.

## 2. Critical finding: children never reach Room, so background enforcement does nothing

This is the most important finding in this audit. The enforcement
pieces are each real in isolation, but they never meet, because the
child profile lives only in ViewModel memory while every background
check reads its child from Room.

- ViewModel.addChild only updates in-memory state. It creates the
  ChildProfile and appends it to the state list, and it never calls
  any Room insert (KidFortViewModel.kt:878). The sample child that
  shipped before this workstream was also in-memory only, and this
  workstream removed it, so a fresh install now has zero children in
  both state and Room.
- ChildRepository.addChild and addChildWithPlan do write a child to
  Room (Repositories.kt:26, 38), but ChildRepository is never
  instantiated anywhere in the app. A search for its constructor
  returns only its own class definition. The Room write path exists
  and is dead.
- The ViewModel never loads Room children on start. Its init block
  collects PIN, theme, maintenance, profile and enforcement switches
  from DataStore, but it never observes ChildDao. A child added in a
  previous run is therefore gone after a restart, and the app starts
  empty again.
- Every background consumer returns early when Room has no child.
  EnforcementRules.load returns null when the first Room child is
  null (EnforcementRules.kt:74), so both ForegroundWatchService and
  EnforcementWorker stop before checking anything. The watch service
  starts and polls, but every poll loads rules, gets null, and
  returns. The worker runs every 15 minutes and does the same.
  LocationTrackingService.handleLocation returns without storing a
  point when the first Room child is null, so no location trail is
  ever written and no geofence transition is ever checked.
  KidFortDeviceAdminReceiver.onDisabled also returns when Room has no
  child, so the Device Admin tamper alert is not stored either
  (DeviceAdmin.kt:19).
- The Room writes that do happen are keyed to ids Room has never
  seen. toggleInstalledAppBlocked and setPerAppLimit upsert AppRule
  rows for the in-memory child id, and addZone upserts SafeZone rows
  for the same id, but EnforcementRules.load fails on the missing
  child row before it ever reads those rules. The rules are stored
  and never enforced.
- The Room updates in the ViewModel are no-ops for the same reason.
  lockNow, unlockChild and setInternetPaused each call
  db.childDao().update on the selected child, but Room @Update on a
  row that does not exist changes nothing. The in-memory flag and the
  DataStore switch still change, so the Home toggle looks right, but
  the Room child flags never persist.
- Three more state-only deletions follow the same pattern.
  deleteZone filters state only and leaves the Room zone row behind
  (KidFortViewModel.kt:796). removePerAppLimit deletes from state
  only, so a Room AppRule with a limit keeps existing and would keep
  enforcing once a child row exists (KidFortViewModel.kt:586).
  markAlertRead flips state only and never calls AlertDao.markRead,
  so read state resets after a restart (KidFortViewModel.kt:896).
- Net effect. On a fresh install, and after every restart, the
  background enforcement chain does nothing: no app is blocked in
  the background, no limit is enforced by the worker, no location
  point is stored, and no geofence alert fires. The direct on-device
  actions still work, because they do not go through Room: Lock Now
  calls DevicePolicyManager directly, and Pause Internet starts the
  VPN directly. The plan id has no DataStore key either, so any plan
  would reset to Basic on restart; that is moot now that the local
  plan setter is removed.
- Fix direction, not done here. Persist addChild through
  ChildRepository or childDao upsert, load Room children in the
  ViewModel init, and make deleteZone, removePerAppLimit and
  markAlertRead write through to Room. This was not done in this
  workstream because the task limited ViewModel edits to the sample
  child, selectChild and plan logic.

## 3. Feature by feature

### 3.1 Auth, Firebase, project KidFort

Works in code. FirebaseAuthRepository wraps Firebase Auth for project
kidfort-dac9d: signIn, signUp and sendPasswordReset call the Firebase
SDK and report friendly errors (FirebaseAuthRepository.kt:75 and
following). Google sign in opens the system Google account sheet
through Credential Manager and verifies the ID token with Firebase
(FirebaseAuthRepository.kt:121). An AuthStateListener in the ViewModel
restores the session after a restart and fills the parent email
(KidFortViewModel.kt, authStateListener). AuthScreen wires all three
paths plus the reset flow and shows the error or the success message
(AuthScreen.kt). Sign out signs out of Firebase and locks Parent Mode
(KidFortViewModel.kt:350, ProfileScreen.kt:208). Caveats: nothing here
has run, so the Google web client id lookup and the Firebase project
configuration are unverified at runtime. Delete account is local only,
see Section 3.13.

### 3.2 PIN, lockout, biometrics

Works in code. PinSecurity is a salted SHA-256 hash with a fresh
16-byte random salt per PIN, and the plain PIN is never stored
(PinSecurity.kt, KidFortViewModel.kt:400). verifyPin checks the hash,
counts wrong attempts, and locks PIN entry for 60 seconds after 5
wrong attempts (KidFortViewModel.kt:426). The PIN hash and salt are
restored from DataStore, so a returning parent is asked to unlock,
never to create a new PIN (KidFortViewModel.kt init). Splash routes to
PinUnlock when a PIN or biometrics exist (MainActivity.kt:283), and
Child Mode back to Parent Mode locks first and then asks for the PIN
or biometrics (MainActivity.kt:449). Biometrics are a separate action
through the system BiometricPrompt, and only a successful prompt
unlocks (BiometricUnlock.kt, MainActivity.kt promptBiometrics).
Forgot PIN is not built: the PIN screens only carry the text that a
reset comes after website verification once the backend is connected.

### 3.3 Lock Now

Works in code, one shot, on this phone. lockNow calls
UninstallProtection.lockDeviceNow (KidFortViewModel.kt:490), which
calls DevicePolicyManager.lockNow only when Device Admin is active
(UninstallProtection.kt:36). When Device Admin is off, the flag is not
flipped, an error is shown, and the Home card offers the Device Admin
settings screen. Limits: this locks the device once, at the moment the
button is pressed. There is no remote lock from a parent on another
phone, because that needs the backend and the sync queue is never
drained (Section 3.16). The Room isLocked flag is written with
childDao().update on a child row that does not exist, so it does not
persist (Section 2).

### 3.4 Pause Internet, TUN VPN

Works in code, pause mode only. setInternetPaused persists the switch
in DataStore, then starts KidFortVpnService in pause mode or stops it
(KidFortViewModel.kt:529). The service builds a real TUN interface,
adds the 0.0.0.0/0 route in pause mode, and drops every packet
(VpnFilterService.kt:64, 101). Home requests VPN consent through the
system dialog first, and a declined consent is reported as an error
instead of stored as a pause. The pause state survives a restart
through DataStore, but the VPN service itself is not restarted on
launch when the persisted switch says paused: MainActivity starts the
watch and location services, not the VPN. A paused phone that
restarts comes back unpaused until the parent taps Pause again.

### 3.5 Web filter, SafeSearch, keyword and category blocking

Matching logic works in code; enforcement as a running path is not
built. WebFilter.isBlocked matches hostnames against keywords and
blocked hosts, and forceSafeSearch appends the SafeSearch parameter
for Google, Bing and Yahoo (WebFilter.kt:19, 28, 32). The VPN service
in filter mode routes only well-known DNS servers through the tunnel,
parses plain DNS queries on UDP port 53, drops blocked hostnames with
no answer, and forwards allowed queries to 8.8.8.8
(VpnFilterService.kt:135). But no caller ever starts the service in
filter mode: the only KidFortVpnService.start call in the app passes
paused=true, from setInternetPaused (KidFortViewModel.kt:529). Resume
stops the service outright instead of switching it to filter mode.
So keyword blocking, category blocking and SafeSearch never run, and
forceSafeSearch is never called by the VPN at all. The service file
itself states the honest limits: no DNS over HTTPS, no hardcoded DNS
to an unlisted server, no cached records, IPv4 only, and SafeSearch
cannot be applied at the DNS level. A blocked site in filter mode
would fail to resolve rather than show a KidFort page.

### 3.6 Screen-time limit, per-app limits, Bedtime, School, Study

The decision logic works in code and the enforcement path is wired,
but it is blocked in practice by Section 2. Modes and ScreenTime are
pure, unit-tested logic: windows handle overnight ranges, limits
account for reward minutes, and restrictionNow reports the current
restriction (Modes.kt, ScreenTime.kt). EnforcementRules loads one
snapshot from Room AppRule rows, the Room child, DataStore switches
and real UsageStats, and blockReason covers blocked apps, per-app
limits, school, study, bedtime and the daily limit in that order
(EnforcementRules.kt:56, 74). Both the 3-second watch service and
the 15-minute worker use it (ForegroundWatchService.kt,
EnforcementWorker.kt:23). In practice none of it runs, because load
returns null with no Room child. Two further gaps are independent of
Section 2. First, the school and study app pickers do not exist: no
UI calls setAllowedLearningPackages or setStudyPackages, so both sets
stay empty, and with school or study mode on, blockReason rejects
every non-KidFort app, because no package is in the allowed set.
Second, setDailyLimit and grantRewardMinutes only change in-memory
state for the selected child and never persist to Room, so a limit
set on Screen Time is lost on restart and is never what the worker
reads (the worker reads the Room child default of 120 minutes).
Bedtime defaults to on in both state and DataStore, and hasAnyRule
treats bedtime-on as a rule, so the watch and worker consider
themselves active even with no other rule set.

### 3.7 App blocking, Block screen, installed apps, uninstall

List and toggle work in code; enforcement is blocked by Section 2.
loadInstalledApps reads PackageManager on IO, lists only apps with a
launcher intent, marks system apps, and merges real minutes and
blocked state (KidFortViewModel.kt:643). loadUsageToday replaces the
top-apps list with real UsageStats minutes when Usage Access is
granted (KidFortViewModel.kt:679). toggleInstalledAppBlocked flips
the rule and persists the AppRule in Room (KidFortViewModel.kt
toggleInstalledAppBlocked). The block screen itself is a real
activity that names the app and the reason
(BlockScreenActivity.kt, ChildScreens.kt BlockScreenContent), and
EnforcementActions shows it over the blocked app when overlay
permission is granted, or posts a notification plus an alert row when
it is not (EnforcementActions.kt:41). Uninstall opens the Android
system uninstall prompt, which the parent must confirm; a normal app
cannot uninstall silently (ParentScreens.kt AppsScreen). Full
uninstall blocking is impossible on a normal Play install without
Device Owner provisioning, and the code says so in
UninstallProtection.kt. One dead function: toggleAppBlocked only
flips the in-memory top-apps list and has no caller; the Apps screen
uses toggleInstalledAppBlocked instead (KidFortViewModel.kt:628).

### 3.8 Live location, safe zones, location history

The service works in code; storage and alerts are blocked by
Section 2. LocationTrackingService is a foreground service with a
visible notification, requesting GPS and network updates every 60
seconds or 10 metres, reading the last known location at once, and
checking safe zones on every point (LocationTrackingService.kt:89).
It starts from MainActivity when location permission is already
granted, and from BootReceiver after a reboot. The Location screen
"Start location tracking" button only opens the location settings
screen; it never starts the service after the permission is granted,
so tracking only starts on the next app launch (ParentScreens.kt:851).
Safe zones can be created, edited and deleted in state and Room, and
the geofence maths is pure and unit tested (GeofenceLogic.kt).
Editing a zone only changes its radius to 300 m in this build, and
map point picking is not built: zones are created at latitude 0,
longitude 0 unless the caller passes coordinates, and no screen
passes real coordinates. The location history trail groups stored
points by day (KidFortViewModel.kt:962, LocationScreen). Because the
service stores nothing without a Room child, the trail stays empty in
practice. Cross-device live location is not built: points stay on
this phone until the backend exists.

### 3.9 SOS and tamper alerts

SOS works in code locally; remote delivery is not built. The child
SOS button creates an SOS alert, stores it in Room, posts a system
notification on this phone, and queues it for sync
(KidFortViewModel.kt:941, ChildScreens.kt:90). AlertNotifier.postAlert
stores the Room row and posts the notification on IO, and states
plainly that remote delivery needs the backend
(AlertNotifier.kt:67). Tamper is state-only in practice. The
detection pieces exist: TamperMonitor has a clock-moved-backwards
check and permission and Device Admin checks (TamperMonitor.kt:15,
18, 29), and KidFortDeviceAdminReceiver.onDisabled posts a tamper
alert when Device Admin is turned off (DeviceAdmin.kt:19). But the
TamperMonitor functions have no callers, addTamperAlert has no
callers (KidFortViewModel.kt:900), there is no receiver for clock
changes or force-stops, and there is no uninstall-attempt detection.
So the only tamper path that can fire is Device Admin being disabled,
and even that path returns early when Room has no child (Section 2).

### 3.10 Low battery alert

Logic works in code; the trigger is not built. Battery.shouldAlert
fires once per episode below 15 percent (Battery.kt), and
ViewModel.checkBattery creates the alert (KidFortViewModel.kt:919).
But checkBattery has no caller anywhere, and the manifest declares
no battery receiver. The Home Live now card shows the hardcoded text
"Battery: Not reported yet" (ParentScreens.kt:433). No battery level
is ever read or reported.

### 3.11 Pairing code plus QR

Display works in code; verification is not built. generatePairingCode
issues a random 6 digit code with a 10 minute expiry and stores it in
state (KidFortViewModel.kt:746). PairingCodeScreen shows the code,
a live expiry countdown, and a scannable QR code for the payload
"KIDFORT:<code>" drawn by a pure-Kotlin encoder, byte mode, error
correction level M, versions 1 to 4 (PairingPermissions.kt:183,
QrCode.kt:112). The QR encoder has never been scan-tested with a real
phone camera. Verification across devices is not built: the code is
never stored in Room (generatePairingCode only sets state, it does
not call PairingRepository.createLocalCode), PairingRepository
verifyLocal has no caller, and the single-use and expiry rules are
therefore never enforced anywhere. The format and expiry rules
themselves are pure and unit tested (PairingCode.kt).

### 3.12 Add Child, plan cap, child switcher

State-only. Add Child on Home shows a form with name and age, checks
the plan cap in state (1, 3 or 5 by plan), and appends the child to
in-memory state, selecting it (KidFortViewModel.kt:878). It does not
write to Room, so the child is lost on restart (Section 2), and the
repository cap check in ChildRepository is dead code because the
repository is never used. There is no child switcher UI anywhere:
selectChild has no caller except the addChild path, so a parent with
two children cannot switch between them, and Home, Screen Time,
Location and Alerts all silently use the first child. Profile already
handles the empty case honestly ("No children added yet.",
ProfileScreen.kt:165), which matches the empty state introduced by
this workstream.

### 3.13 Profile, sign out, delete account

Mostly works in code, deletion is state-only. The Profile screen
edits name and email into DataStore, shows verification status,
children, plan, Change PIN (which routes to PinSetup), Sign out and
Delete account (ProfileScreen.kt). Sign out signs out of Firebase and
locks Parent Mode. Delete account clears the parent profile and PIN
from DataStore and clears the in-memory lists
(KidFortViewModel.kt:366), but it does not delete the Firebase user
(it only signs out), and it does not delete any Room rows, so
children, zones, rules, alerts and location history remain in the
database. The Settings "Request deletion of my data" button does
nothing at all: MainActivity passes an empty lambda with a comment
(MainActivity.kt:459, SettingsScreens.kt:283). The profile photo is
an initial avatar only; the photo picker is not built. Parent ID
verification is backend gated: canSubmitId requires a backend URL and
consent (ParentRegistration.kt:44), and with no backend the status
stays pending.

### 3.14 Pairing screen and Child Mode reachability

UI-only, and the entry to Child Mode is dead. PairingScreen asks for
the 6 digit code, checks only its format, and on a valid format shows
a notice that the backend is not connected and the code cannot be
verified across devices (PairingPermissions.kt:53). It never calls
its onPaired callback, and no other code calls it either: the only
reference to onPaired outside its own definition is MainActivity
passing the navigation lambda (MainActivity.kt:388). The only
navigation to ChildHome in the app is that lambda, so the ChildHome
screen exists but cannot be reached through the UI. Onboarding "Child
Mode" goes to Pairing, and Pairing goes nowhere. Everything on the
child screen (protected screen, progress ring, SOS button, Live View
prompt flow, Parent Mode return through PIN) is therefore unreachable
until the pairing screen is given a working success path.

### 3.15 Live View / screen mirroring

UI-only. The parent can request Live View from Home, Location and
Alerts, which stores the request state and queues it for sync
(KidFortViewModel.kt:763). The child screen shows the request and
starts screen sharing only after the child accepts the Android system
screen-share prompt, through MediaProjection and a foreground service
(ChildScreens.kt, ScreenMirror.kt). Frame capture, encoding,
transport and parent-side video are not implemented, and the service
file says so plainly. No live video reaches the parent in this build.
Silent capture is not claimed and is not possible without the prompt.

### 3.16 Sync, backend, owner API

Not built. queueSync writes every sync item to Room and to state
(KidFortViewModel.kt:865), but nothing ever reads the pending queue:
SyncQueueRepository.pending and markSynced have no callers, and there
is no HTTP client anywhere in the app (no Retrofit, no OkHttp, no
HttpURLConnection, no base URL). Rule sync, alert delivery to another
phone, SOS remote delivery, install requests to the child phone, Live
View requests and owner API grants are all queued and never sent.
The backend URL field in Settings is remember-state in MainActivity
only: it is never persisted (Preferences.setBackendUrl has no
callers) and never read by any network code, because none exists.
The app correctly reports "Local only mode" on Home.

### 3.17 Subscription

UI-only, and honest since this workstream. The screen shows the three
plans with child caps and states that purchases are not available yet
(SubscriptionScreen.kt). The Play Billing dependency is declared
(billing 7.0.0, app/build.gradle.kts:74), but no Kotlin file imports
or uses BillingClient, queryProductDetails or launchBillingFlow, so
no purchase flow exists. The six products do not exist in Play Console
yet and no price is set (docs/PLAY_STORE_PACK.md lists all six prices
as to fill). The old free-grant path is removed: ViewModel.setPlan no
longer exists, and choosing a plan only shows a message (Section
"Changes made in this workstream"). Restore and Play management show
the same honest message. The plan id is not persisted. The
Subscription utility holds the entitlement rule (entitled when Play
is active or the API is active), but nothing calls it from the app
state (Subscription.kt).

### 3.18 Themes, animations, permissions, maintenance

Themes work in code. Dark, Light and System all exist, Dark is the
default, the choice is saved in DataStore, and Home has a sun/moon
toggle plus the Settings switcher (Theme.kt, KidFortViewModel.kt
setThemePreference). The RareVid monochrome tokens are in code
(#09090B dark canvas, #F8F8FA light canvas, KidFort red #E11D2E).
Animations are 250 ms transitions with staggered Home entrance and
PIN dot pop. Permissions work in code: every checklist and Settings
row opens the exact Android settings screen for that permission and
re-reads the real granted state on "Check again"
(PermissionActions.kt). Maintenance works in code as a preview
screen: the Settings switch turns it on, Splash shows it instead of
Onboarding, and Retry waits 1.2 seconds, clears the flag and
navigates to Onboarding (MainActivity.kt:304). Note that Retry goes
to Onboarding even for a returning parent with a PIN, instead of to
PinUnlock or Home. Home filter chips ("All", "Today", "This Week")
and the Screen Time filter chips ("Daily limit", "Weekly report")
are decorative: they change local chip state and filter nothing.
The user reported on 28 Nov, after testing the Run #34 APK on his
phone, that after opening the 3rd or 4th bottom menu and then tapping
Home, Home does not work and only the system back button helps. This
audit cannot confirm a cause from code. The bottom nav handler uses
popUpTo(ParentHome) with saveState, launchSingleTop and restoreState
(MainActivity.kt KidFortBottomNav), while the Home big cards navigate
with a plain navigate call that stacks a new copy of each destination
every time it is tapped, so duplicate entries in the back stack are a
plausible contributor. That is a guess, not a finding: it needs a
runtime reproduction on the Vivo Y36, with the back stack observed.

### 3.19 Usage stats, weekly reports, alerts feed

The maths works in code; the data pipeline is broken in two places.
UsageStatsHelper reads real per-app minutes and the current
foreground package from UsageStats (UsageStatsHelper.kt:28, 49), and
loadUsageToday replaces the top-apps list with real minutes when
Usage Access is granted (KidFortViewModel.kt:679). But only
AppsScreen calls loadUsageToday and loadInstalledApps
(ParentScreens.kt:706), and only LocationScreen calls
loadLocationHistory (ParentScreens.kt:823). Home never calls any of
them, so Home shows empty usage (0 used, 0 left) until the parent
first opens the Apps tab. Weekly reports are real arithmetic over
stored rows (Reports.kt:27), but recordUsage has no caller, so
usageHistory stays empty, refreshWeeklyReport always computes a zero
total, and the screen always shows "No usage history stored yet"
(KidFortViewModel.kt:824, ParentScreens.kt Screen Time). The alerts
feed itself works in code: alerts created by the rules that fire are
stored in Room and listed with mark-as-read (AlertsScreen), and
AlertNotifier posts a system notification for each one
(AlertNotifier.kt:67). The feed starts empty now that the sample
alert is removed, which is correct: the old feed opened with a fake
blocked-website alert for a fake child.

## 4. Decisive on-device checks (Vivo Y36, Android 13)

These checks settle the question. Each is expected to fail on the
current build unless noted, per the code above. Do them on the Vivo
Y36, since no emulator boots.

1. Add a child on Home, kill the app, reopen it. Is the child still there? Expected: no (Section 2, state-only).
2. Add a child, block an installed app, then open it. Does the block screen appear? Expected: no (Section 2, no Room child).
3. Press Lock Now from Parent Home with Device Admin on. Does the phone lock? Expected: yes, one shot.
4. Pause Internet, then open a browser. Is anything blocked? Expected: yes, all traffic stops until Resume.
5. Turn on the web filter expectation: open a site with a blocked keyword while not paused. Is it blocked? Expected: no, filter mode never starts (Section 3.5).
6. Set a 1-minute daily limit, use the app past it. Is it force-stopped or blocked? Expected: no (Section 2 and 3.6).
7. Request Live View and accept on the child phone. Does any live video reach the parent? Expected: no (Section 3.15).
8. Open Subscription and try to buy. Does Play Billing open? Expected: no. Choosing a plan must only show the not-available message and must not change the plan (Section 3.17).
9. Open Child Mode from Onboarding. Can you reach the child home screen? Expected: no (Section 3.14).
10. Open the Apps tab, then go back to Home. Does Home now show real top apps? Expected: yes, after the Apps tab loads them (Section 3.19).
11. Tap Home in the bottom nav after visiting Screen Time, Apps, Location and Alerts in turn. Does Home open? This reproduces the user-reported bug (Section 3.18). No expected result is claimed from code.
12. Add two children. Can you switch between them? Expected: no switcher exists (Section 3.12).

If 1, 2, 5, 6, 7 and 9 fail, that confirms this audit. Fixing them
is Milestone 3 work: persist children to Room and load them on start,
wire the pairing success path, start the VPN in filter mode, add the
school and study app pickers, record DailyUsage rows, and add a child
switcher. None of that is a UI pass.

## 5. Open issues, ranked

1. Children never reach Room, so background enforcement, location storage and geofence alerts do nothing (Section 2).
2. Child Mode is unreachable: PairingScreen never calls onPaired (Section 3.14).
3. Web filter never runs: no caller starts the VPN in filter mode (Section 3.5).
4. No school or study app picker: both allowed sets stay empty, so enabling either mode blocks every app (Section 3.6).
5. Usage history is never recorded: recordUsage has no caller, weekly reports are always empty (Section 3.19).
6. No child switcher UI: selectChild has no caller (Section 3.12).
7. Sync is write-only: the queue is never drained and there is no HTTP client or backend (Section 3.16).
8. Low battery alert never fires: checkBattery has no caller and there is no battery receiver (Section 3.10).
9. Tamper detection is mostly uncalled: only Device Admin disable posts an alert (Section 3.9).
10. Delete account is local only and leaves the Firebase user and all Room rows behind; the Settings delete button does nothing (Section 3.13).
11. Paused internet does not survive a restart: the VPN is not restarted from the persisted switch (Section 3.4).
12. Home never loads usage: real top apps appear only after the Apps tab is opened (Section 3.19).
13. Location tracking does not start from the Location screen button: it only opens settings (Section 3.8).
14. Home tab bug reported by the user on Run #34: not reproduced in code, needs a runtime repro (Section 3.18).
15. Subscription purchase, Live View streaming, Forgot PIN, profile photo picker, parent ID and face verification on login: not built (Sections 3.2, 3.13, 3.15, 3.17).
