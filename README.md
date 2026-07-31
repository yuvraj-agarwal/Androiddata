# MaxTouch Logger

A native Android application that records **maximum-fidelity, real-time touch
and pointer input across the entire device** — every app, not just its own
window — and writes it to structured, shareable logs. Built for **Android 16
(API 36)** with Kotlin + Jetpack Compose.

It is intended for **UX research, input-pipeline debugging, automated-test
authoring, digitizer characterization and accessibility research on a device you
own or are explicitly authorized to instrument.**

---

## What it captures

For every hardware sample of every pointer, on every app on the device:

| Category | Fields |
| --- | --- |
| Timing | wall-clock ms, event time ms, **event time nanoseconds** (API 34+), down time |
| Identity | pointer id, tool type (finger / stylus / eraser / mouse / palm), input device id & name, source (touchscreen / stylus / mouse / touchpad …) |
| Geometry | x, y, **raw** x, y (screen coords) |
| Contact | pressure, size, touch major/minor, tool major/minor, orientation |
| Stylus | tilt, hover distance |
| Event | action, action index, pointer count, button state, meta state, flags, edge flags, classification, x/y precision |
| Extra axes | scroll / relative / touchpad-gesture axes when present |
| **Batched history** | **every** `getHistorical*` sub-sample the framework batched between frames — the key to maximum temporal resolution |

Two independent capture paths are provided:

1. **Accessibility motion-event path (no root)** — the primary path. On
   Android 14+ (API 34) an `AccessibilityService` can opt into full
   `MotionEvent` delivery via `FLAG_SEND_MOTION_EVENTS` + `onMotionEvent()`,
   observing touch/stylus/mouse/touchpad system-wide **without intercepting or
   altering the events** (apps behave normally). This is the best a
   non-privileged app can do.

2. **Raw kernel path (root, optional)** — taps `/dev/input/event*` via
   `getevent -lt`, streaming the raw multitouch protocol (`ABS_MT_*`,
   `BTN_TOUCH`, tracking ids, raw pressure/major/minor) with kernel timestamps —
   the highest fidelity available on-device, before any framework batching.
   Requires a rooted device; silently reports unavailable otherwise.

## Output

Logs are written under the app-private external files dir
(`Android/data/com.maxtouch.logger/files/touch_logs/`), size-rotated at 8 MiB:

- `touch_<session>-NNN.jsonl` — one rich JSON object per sample (JSON Lines)
- `touch_<session>-NNN.csv` — flat one-row-per-pointer table
- `events_<session>-NNN.jsonl` — accessibility events (clicks, scrolls,
  gesture markers) with app package/class
- `raw_getevent_<session>.log` — raw kernel stream (root path only)

Share any file (or all at once) from the app via the system share sheet
(`FileProvider`, no storage permission needed).

## Build

Requires Android Studio (Koala or newer) or a machine with the Android SDK
(compileSdk 36, build-tools 36) and JDK 17+.

```bash
./gradlew :app:assembleDebug        # build APK
./gradlew :app:installDebug         # build + install on a connected device
```

The Gradle wrapper (8.13) and AGP 8.13 are included (native compileSdk 36
support — no suppress flag needed). If your machine has no `ANDROID_HOME`,
create `local.properties` with `sdk.dir=/path/to/Android/sdk`.

## Enable on device

1. Install the APK and open **MaxTouch Logger**.
2. Read and accept the on-screen consent notice.
3. Tap **Open settings** next to *Accessibility capture service* and enable
   **MaxTouch Logger — system-wide touch capture** in Accessibility settings.
4. Grant the notification permission (Android 13+) when prompted.
5. Tap **Start recording**. A persistent notification shows the live sample
   rate and bytes written. Touch anywhere on the device; the in-app **Live touch
   preview** mirrors active pointers in real time.
6. Tap **Stop recording**, then **Share** to export the logs.

## Notes, scope & limitations

- **Consent & visibility are built in and required.** The accessibility service
  appears in system settings, a persistent notification is shown while
  recording, and capture only happens between explicit Start/Stop. Use only on
  devices you own or are authorized to monitor.
- The app **does not read on-screen text for the touch log**; it records input
  geometry/telemetry, not content.
- **Touchscreen delivery on the no-root path** relies on the Android 14+
  `FLAG_SEND_MOTION_EVENTS` API. Coverage of the touchscreen source specifically
  can vary by OEM/build; stylus, mouse and touchpad are broadly supported. On
  rooted devices the raw kernel path captures the touchscreen unconditionally.
- On Android < 14 the raw motion path is unavailable; the app still logs
  accessibility interaction events, and the root path (if available) provides
  full raw capture.

## Analyzing logs

A dependency-free Python helper summarizes a JSONL capture:

```bash
python3 tools/analyze_touch_log.py path/to/touch_<session>-000.jsonl
```

It reports sample/event counts, effective sample rate, per-pointer stroke
lengths, and pressure/tool-type distributions.

## Project layout

```
app/src/main/java/com/maxtouch/logger/
  MainActivity.kt                     Compose UI host + permission wiring
  MaxTouchApp.kt                      Application; initializes the controller
  CaptureController.kt                Process-wide coordinator (producer↔UI)
  capture/
    MotionEventCapture.kt             MotionEvent → max-fidelity samples + JSON/CSV
    TouchRecord.kt                    Sample data model + enum name maps
    RawEvdevReader.kt                 Optional root getevent capture
  log/LogManager.kt                   Buffered, size-rotating writer thread
  service/
    TouchLoggerAccessibilityService.kt  System-wide capture engine
    CaptureForegroundService.kt         Liveness + ongoing status notification
  stats/LiveStats.kt                  UI snapshot model
  ui/                                 Compose theme + screen
  util/                              Prefs, formatting, export, service checks
```
