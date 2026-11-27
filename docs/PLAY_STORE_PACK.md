# KidFort Play Store pack, draft, 27 Nov 2026

Draft only. Nothing here is published, submitted, or priced.
Prepared while the GitHub cloud build is on hold, so the owner-side
Play work can move without waiting for an APK.

App name: KidFort
Package: kidfort.rarestudio.com
Track: Play Store track only, visible and transparent.
Source of the facts below: app/src/main/AndroidManifest.xml,
docs/FEATURE_STATUS.md, docs/BUILD.md, and the subscription
product IDs in code. Prices, contact details, and the backend
host are not in the code, so they are placeholders below.

## Store listing, draft

Short description (57 characters, Play limit is 80):
Screen time, app control, location and SOS for your kids.

Full description, draft:
KidFort helps parents keep screen time healthy and know their
children are safe.

Parent Mode lets you set a daily screen time limit, bedtime and
school mode, block or allow apps, approve new app installs, and
see usage and weekly reports. Location shows live location and
safe zones with enter and leave alerts, and your child can send
an SOS from the protected screen at any time.

Child Mode is a simple protected screen that shows time remaining
and SOS. It stays visible on the child's phone. KidFort does not
read SMS, call content, or social media messages.

KidFort works offline for the rules already set on the phone.
Pairing a parent phone with a child phone, and syncing rules,
requests, and alerts between phones, needs the KidFort backend,
which is not deployed yet. Until then the app runs in local-only
mode on each phone.

Category: Parenting
Content rating: to be completed in Play Console. Note for the
owner: this is a parental control app used by parents, and the
child uses a protected screen. Confirm in Play Console whether
it is treated as an app for children or for parents before
submitting, because that changes the Families policy questions.

Graphics still needed: app icon, feature graphic, phone
screenshots, and tablet screenshots if tablets are supported.
None are in this project yet.

## Subscription products, exact IDs from code

Create these six products in Play Console with prices before a
release build. No prices are set anywhere in the code, and none
are invented here. Fill in the price column first.

| Plan | Children | Monthly product ID | Yearly product ID | Monthly price | Yearly price |
| --- | --- | --- | --- | --- | --- |
| Basic | 1 | kidfort_basic_monthly | kidfort_basic_yearly | [to fill] | [to fill] |
| Premium Family | 3 | kidfort_premium_family_monthly | kidfort_premium_family_yearly | [to fill] | [to fill] |
| Premium Plus | 5 | kidfort_premium_plus_monthly | kidfort_premium_plus_yearly | [to fill] | [to fill] |

Play Billing purchase wiring is not in the scaffold yet
(FEATURE_STATUS.md: subscription is UI-only), so creating the
products is a Console step, not a working purchase flow yet.

## Data safety, draft answers from the manifest

Re-check every line once the backend is deployed, because the
backend decides what actually leaves the phone. Until then this
is a draft based on what the app requests on device.

Collected and shared with the parent account, once the backend
is live:
- Precise location, for live location, safe zones, and SOS.
  Manifest: ACCESS_FINE_LOCATION and ACCESS_COARSE_LOCATION,
  foreground service location only in v1.
- App activity, for screen time and weekly reports. Usage stats
  (PACKAGE_USAGE_STATS) and the installed apps list
  (QUERY_ALL_PACKAGES) for app block and allow.
- Parent account info for registration and pairing. Parent photo
  and ID are handled as a backend verification step. The app
  stores verification status and a backend reference, not the raw
  ID or facial image in plain form. See README.md.
- Child profile info entered by the parent: name, age, daily
  limit, bedtime and school windows.

Collected on device only, not shared in v1 local-only mode:
- Daily usage, alerts, safe zones, app rules, pairing codes,
  location history, install requests, and the sync queue. These
  live in the on-device Room database until backend sync exists.

Not collected, Play track:
- No SMS, no call log, no call content, no contacts, no audio
  recording, no social media messages. The manifest requests
  none of those permissions, and FR-27 and FR-28 are excluded
  from the Play track.

Other declarations to complete in Play Console:
- Data deletion path for the parent account and verification
  data. The app design includes a deletion path in Settings.
- Whether location is collected while the app is in use only,
  and whether any data is shared with third parties. The
  backend host is still a placeholder in Settings
  (https://api.example.com), so this cannot be answered
  truthfully until the real backend host is known.

## Privacy policy, draft skeleton

This is a skeleton to be hosted at a real URL before submission.
Do not submit it with placeholders still in it.

- Who we are: [developer or company legal name, contact email,
  website]. Under MinusFlow, per PRD v1.0.
- What KidFort does: Parent Mode and Child Mode, screen time,
  app control, web filter, location and safe zones, SOS, alerts,
  weekly reports, subscription.
- What we collect: parent account and verification status,
  child profile as entered by the parent, location, app usage,
  alerts and install requests. See the data safety section above.
- What we do not collect: SMS, call content, contacts, audio,
  or social media messages.
- Where data lives: on the device first, offline-first. Once
  the backend is deployed, pairing, rules, requests, and alerts
  sync to [backend host, to fill]. No raw government ID image
  or facial image is stored plain in the app.
- Parent control and deletion: the parent can delete their
  account and verification data from Settings, [exact path and
  backend deletion behaviour, to fill once the backend exists].
- Children: KidFort is used by a parent to manage a child's
  device. The child cannot change the rules or uninstall the
  app's protection without the parent PIN and biometric unlock.
  Note the honest limit: on a normal Play install, full
  uninstall blocking is not possible without Device Owner
  provisioning. Tamper detection and parent alerts are the
  Play-track fallback.
- Contact: [support email, to fill].

## Owner decisions still needed before submission

- Prices for all six subscription products above.
- Play Developer account, one-time 25 USD fee, in the owner name.
- Signing keystore, created and held by the owner, never shared
  in chat, never committed to a repository.
- Contact email, developer name, website, and a hosted privacy
  policy URL.
- Backend host, so the data safety form and privacy policy can
  be answered truthfully.
- Graphics: icon, feature graphic, screenshots.
- Content rating and target audience answers in Play Console.

## Before you submit, still blocked

- Cloud build and first debug APK: needs the GitHub repo
  approval, on hold at the owner request.
- Tests run: 40 unit tests are written, not run. No JDK, SDK,
  or Gradle in this environment.
- On-device test on the Vivo Y36, Android 13: install and
  launch, two-phone pairing, one rule change, one install
  request, one SOS, one geofence event, and a reboot test.
  See docs/BUILD.md. No build is delivered as tested until
  that protocol has run against the exact APK file.
