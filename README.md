# TouchLab

Consent-first Android research app for collecting **in-app** interaction data—especially rich touch points—for UX research, gesture studies, and device profiling.

## What it collects (only after opt-in)

| Category | Fields |
|---|---|
| **Touch** | x/y, raw x/y, pressure, size, major/minor, orientation, tool type, pointer id/count, action, timestamps, screen size |
| **Gestures** | tap, long-press, swipe directions, drag, multi-touch |
| **Sensors** | accelerometer, gyroscope, magnetometer, gravity, linear acceleration, rotation vector, light, proximity, pressure |
| **Device** | manufacturer/model, Android version, display metrics, refresh rate, battery, network type, RAM, available sensors |

All data stays **on device** until you explicitly export JSON or CSV.

## What it deliberately does *not* do

- No system-wide touch interception / other-app monitoring  
- No AccessibilityService spyware patterns  
- No silent cloud upload  
- No SMS, contacts, call log, camera, or microphone capture  

## Build

Open the project in Android Studio (Hedgehog+ / AGP 8.5) or:

```bash
./gradlew :app:assembleDebug
```

Install:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Use

1. Launch **TouchLab** and review the consent screen.  
2. Choose categories → **I consent**.  
3. On **Lab**, tap **Start** and draw / multi-touch on the canvas.  
4. Review counts on **Data**, share files from **Export**, manage preferences or wipe data on **Privacy**.

## Architecture

- Kotlin + Jetpack Compose + Material 3  
- Room database (`touch_events`, `gesture_events`, `sensor_samples`, `device_snapshots`, `sessions`)  
- DataStore for consent preferences  
- Native `MotionEvent` capture via `AndroidView` for pressure / stylus / multi-pointer fidelity  

## License / ethics

Use only with informed consent of the device user. This project is for legitimate research and product analytics prototyping—not covert surveillance.
