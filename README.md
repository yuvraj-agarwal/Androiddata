# PulseLab Collector

Consent-first Android UX research app for capturing **in-app** touch points, motion/ambient sensors, and device context. Built for product teams and researchers who need rich interaction telemetry without spyware patterns.

## What it collects (only after opt-in)

| Channel | Data |
|---|---|
| Touch | x/y, raw x/y, pressure, size, major/minor, orientation, pointer id, tool type, multi-touch actions, event/down timestamps |
| Motion | Accelerometer, gyroscope, magnetometer, gravity, linear acceleration, rotation vector |
| Ambient | Light, proximity, barometer |
| Device | Manufacturer, model, OS/SDK, screen metrics, refresh rate, locale, timezone, RAM, storage |
| Power / network | Battery %, charging, temperature, wifi/cellular type |
| Location | Optional GPS (off by default; runtime permission) |

## Hard privacy boundaries

- Captures **only inside PulseLab** while a session is recording
- Does **not** use Accessibility services, overlay capture, or system-wide touch hooks
- Does **not** read other apps, notifications, SMS, call logs, or the system keyboard
- Data stays **on-device** until the participant exports a session
- Cloud backup of research data is disabled
- Participants can revoke consent and wipe all local data

## App flow

1. **Consent** — participant toggles each collector and accepts
2. **Dashboard** — start sessions, review counts, export/delete
3. **Session** — full-screen capture surface with live heatmap + sensor readouts
4. **Export** — JSON (full dump) + CSV (touch table) via Android share sheet

## Project structure

```
app/src/main/java/com/pulselab/collector/
  data/          Room models, DAO, repository, consent DataStore
  sensors/       SensorCollector, DeviceProfiler
  export/        JSON + CSV exporter + FileProvider share
  ui/            Compose screens (consent, dashboard, session)
  util/          MotionEvent → TouchPoint mapper
```

## Requirements

- Android Studio Ladybug+ (or AGP 8.7-compatible toolchain)
- JDK 17+
- Android device/emulator API 26+

## Build & run

```bash
./gradlew :app:assembleDebug
# or open the project in Android Studio and Run
```

Install the debug APK:

```bash
./gradlew :app:installDebug
```

## Export schema (excerpt)

```json
{
  "schemaVersion": 1,
  "scope": "in_app_only",
  "session": { "id": "...", "label": "...", "startedAt": 0 },
  "device": { "model": "...", "androidVersion": "..." },
  "touchPoints": [
    { "x": 120.5, "y": 640.2, "pressure": 0.42, "action": "MOVE", "pointerId": 0 }
  ],
  "sensorSamples": [
    { "sensorType": "accelerometer", "x": 0.1, "y": 9.7, "z": 0.2 }
  ]
}
```

## Suggested research use

- Usability studies and gesture heatmaps
- Touch-target reachability analysis
- Motion-context correlation (walking vs sitting)
- Accessibility pressure / target-size studies

## License

Research / internal tooling starter. Adapt privacy copy and retention policy before production deployment with real participants.
