# Consent-First Analytics (Android)

A reference Android app that collects **interaction data — such as touch
points** — the *right* way: opt-in, transparent, minimal, on-device, and fully
under the user's control.

It demonstrates how to get the genuinely useful part of "collect touch/gesture
data from users" (UX research, product analytics, tap heatmaps, session flows)
without building spyware. Covertly harvesting the maximum data from people's
devices is illegal in most jurisdictions and banned by the Google Play policy;
this project deliberately shows the compliant alternative.

## What it does

- Captures where users tap/swipe/scroll, on which screen, in which session.
- Stores it locally in a Room database.
- Lets the user see a live heatmap of exactly what is recorded.
- Provides one-tap **export** (via the system share sheet) and **delete**.

## Privacy properties (enforced by the code, not just promised)

| Property | How it's enforced |
|----------|-------------------|
| Opt-in only | Consent defaults to `false`; the tracker checks consent on every write |
| Can't phone home | **No `INTERNET` permission** in the manifest |
| No PII / identifiers | Entity schema has no fields for text, accounts, or device IDs |
| Data minimization | Coordinates normalized to 0–1; timestamps rounded to the minute |
| Revocable | Turning collection off deletes all stored data instantly |
| Portable | Export to CSV that the user shares themselves |

See [PRIVACY.md](PRIVACY.md) for the full policy.

## Project layout

```
app/src/main/java/com/consentfirst/analytics/
├── ConsentFirstApp.kt          Application singletons (no services, no network)
├── MainActivity.kt             Compose UI host + navigation + CSV share
├── AnalyticsViewModel.kt       State, consent wiring, export/delete
├── consent/ConsentManager.kt   Opt-in state in DataStore, timestamped
├── analytics/
│   ├── InteractionTracker.kt   Records gestures — gated on consent every call
│   └── AnalyticsExporter.kt    CSV serialization
├── data/                       Room entity, DAO, database (local only)
└── ui/                         Consent, Dashboard (heatmap), Privacy controls
```

## Download a prebuilt APK (no local toolchain needed)

A GitHub Actions workflow ([`.github/workflows/build.yml`](.github/workflows/build.yml))
builds the APK automatically. Two ways to get it:

1. **From any build run (artifact):** open the repo's **Actions** tab → click the
   latest **Build APK** run → download the **`app-debug-apk`** artifact at the
   bottom. Unzip it to get `app-debug.apk`.
2. **From a Release (one-click, browser-friendly):** push a tag and the workflow
   attaches the APK to a GitHub Release:
   ```bash
   git tag v1.0 && git push origin v1.0
   ```
   The APK then appears under **Releases** for direct download.

Install it on your phone by allowing "install from unknown sources", or over USB
with `adb install app-debug.apk`. This is an **unsigned debug build for your own
testing** — not a Play Store release.

## Build locally

Requires JDK 17 and the Android SDK (compileSdk 34). The Gradle wrapper is
committed, so:

```bash
./gradlew assembleDebug
```

The output APK is at `app/build/outputs/apk/debug/app-debug.apk`. The build
intentionally pulls in no networking or third-party analytics dependencies.

## Extending this responsibly

If you need to aggregate data across users on a server, keep the same
guarantees: explicit consent, minimization, a real published privacy policy,
Play **Data Safety** disclosures, and honoring access/deletion requests. Never
add covert collection, accessibility-service keylogging, screen capture, or
hidden background upload.
