# TouchLab

Consent-first Android UX research app + analytics SDK for capturing **touch points**, gestures, screen visits, and non-identifying device context.

This is a product-research toolkit — not spyware. Collection starts only after explicit opt-in, stays under participant control, and never targets contacts, SMS, call logs, mic/camera, notification content, or keystrokes.

## What's included

| Module | Role |
|--------|------|
| `:analytics` | Reusable SDK (`TouchLabAnalytics`) — consent, Room storage, touch/gesture engine, heatmap, JSON/CSV export |
| `:app` | TouchLab demo app — consent gate, live dashboard, heatmap, interaction playground, share/export, erase/revoke |

### Data you can collect (with consent)

- **Touch points** — x/y, raw coords, pressure, size, orientation, tool type, pointer id, action, timestamps
- **Gestures** — tap, double-tap, long-press, swipe, fling, scroll, pinch
- **Sessions & screens** — session lifecycle, screen visits, interaction counts
- **Device context** — manufacturer/model/OS, locale/timezone, screen metrics (no advertising ID, no phone number, no accounts)

### Privacy controls

- Opt-in consent with per-category toggles
- Start/stop recording per session
- Export JSON snapshot, touches CSV, gestures CSV
- Erase collected data or revoke consent + wipe

## Open in Android Studio

1. Open this repository root in Android Studio Hedgehog+ (AGP 8.5 / JDK 17).
2. Let Gradle sync download the Android SDK / dependencies.
3. Run the `app` configuration on an emulator or device (API 26+).

```bash
./gradlew :app:assembleDebug
./gradlew :analytics:test
```

## Embed the SDK in your app

```kotlin
val analytics = TouchLabAnalytics.getInstance(context)

// After your own consent UI:
analytics.grantConsent(touch = true, gestures = true, device = true)
analytics.startSession(appVersion = BuildConfig.VERSION_NAME)
analytics.trackScreen("home")

// From a View:
override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
    analytics.onTouchEvent(ev)
    return super.dispatchTouchEvent(ev)
}

// Or wrap XML layouts:
// <com.touchlab.analytics.ResearchTouchFrameLayout ... />

val json = analytics.exportJson()
analytics.revokeConsentAndErase()
```

Compose hosts can forward events with `pointerInteropFilter` (see `ResearchTouchInterceptor` in `:app`).

## Project layout

```
analytics/   # SDK library
app/         # TouchLab demo UI (Jetpack Compose + Material 3)
```

## Responsible use

Use TouchLab only with informed participants (lab studies, beta cohorts, your own devices). Disclose collection in your privacy policy. Do not ship covert capture, accessibility-service surveillance, or harvesting of personal communication data.
