# KidFort build route, final scaffold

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
- Final product name: KidFort, chosen by the user on 27 Nov 2026. Package is `com.minusflow.kidfort`, app name is KidFort in English and Urdu strings.
