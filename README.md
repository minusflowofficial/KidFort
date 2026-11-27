# KidFort, native Android rebuild, final scaffold

## Final scaffold status, 27 Nov 2026, no GitHub, no cloud build, no APK

This is the final scaffold that can be finished in code without a build.
No APK was built, no JDK, SDK or Gradle was downloaded, and nothing
was tested running. See docs/FEATURE_STATUS.md for the honest audit.

Complete in code: 5-button bottom navigation, glassmorphism and
animations, onboarding and PIN plus BiometricPrompt, usage history
and real weekly reports, location history and trail by day, safe zones
create, edit and delete with enter and leave events, per-app limits,
bedtime, school and study modes wired to real state, install approval
with approve and reject, parent registration with ID consent and
deletion path, subscription screen with 3 plans, alerts feed with
tamper and low-battery logic, SOS queueing. Unit tests: 40 tests in
6 files, reviewed by reading, not run.

UI-only or missing: cross-device pairing verification, rule and alert
sync, VPN DNS parsing, live location background refresh, enforcement
force-stop, UsageStats wiring to the dashboard, Play Billing purchase
flow, map point picking, photo picker wiring, battery broadcast
receiver. All of these need a cloud build, a deployed backend, or
on-device testing on the Vivo Y36, Android 13.


App name: KidFort, chosen by the user on 27 Nov 2026.
Formerly known as SafeKid in PRD v1.0; renamed to KidFort because that name already exists.
Package: `kidfort.rarestudio.com` (renamed 28 Nov 2026, formerly `com.minusflow.kidfort`).

## What this is

Native Kotlin with Jetpack Compose, Gradle only. Flutter is superseded.
One app, two modes: Parent Mode and Child Mode.
Play Store track only in this milestone. Visible and transparent.

Package: `kidfort.rarestudio.com`
minSdk 26, target and compileSdk 36
Reference device: Vivo Y36, Android 13, arm64

## 5-button bottom navigation, Parent Mode

1. Home / Dashboard: time remaining ring, time used, top apps, sync status, Lock Now, Internet Pause
2. Screen Time: daily limit, reward time, bedtime and school mode, usage bars
3. Apps: installed-apps list UI, block and allow toggle, block screen
4. Location: live location placeholder, safe zones create, edit and delete, SOS history
5. Alerts: SOS, geofence, blocked web, tamper, low-battery feed

## Design

Red and white glassmorphism, frosted glass cards, red gradient primary
buttons, clean layout. Light mode first, dark mode supported.
English and proper Urdu script with RTL. No Roman Urdu, no emojis,
no em dashes in copy.

## Animations

Screen transitions use a 300 ms slide plus fade in MainActivity.
The progress ring animates with a spring when minutes change.
Glass cards enter with fade plus slide. Buttons scale to 0.96 on press.

## New requirements in this milestone

Parent registration: profile with photo, and ID verification as a
backend-gated step. No raw government ID image or facial image is
stored in the app in plain form. Unlock is the parent 4-digit PIN
(salted hash) plus Android BiometricPrompt. No custom face-image
storage and no face recognition in the app. Consent text and a
deletion path are in Settings.

Uninstall and delete protection: Device Admin, force-lock only, no
wipe. Tamper detection and parent alerts when Device Admin is
disabled, permissions are revoked, the app is force-stopped, or
uninstall is attempted. Honest limit: full uninstall blocking is
impossible on a normal Play install without Device Owner
provisioning. Detection plus alert is the Play-track fallback.

Visibility: Play track is always visible. A parent-controlled
visibility setting exists ONLY as a Direct APK track flag, default
visible, with explicit parent consent, and it is never merged into
the Play build. See `data/local/Visibility.kt`.

## What is NOT in this build

No hidden child mode, no hidden icon, no disguised name, no secret
dial code. No reading of SMS, call content, or social-media messages.
No telephony permissions.

## Build

No JDK, Android SDK, or Gradle distribution was downloaded or
installed in the sandbox, and no full Gradle build was run here.
See `docs/BUILD.md` for the cloud build route and `docs/FEATURE_STATUS.md`
for what is implemented, scaffold, or UI-only.

## Owner decisions still pending

- Final name is KidFort for now. Package is kidfort.rarestudio.com.
- GitHub repo: on hold at the owner request. No repo was created, no cloud build was run.
- Backend deployment: not deployed. Pairing, sync, alerts and subscription status cannot work across devices until it is deployed.
- Google Play Developer account, signing keystore, and the six Play Console subscription products with prices.
- Hidden mode scope for the Direct APK track only. The Play build is unaffected and stays fully transparent.
