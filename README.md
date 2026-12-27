# Sadhna Tracker

An offline, privacy-first Android application for tracking daily mantra and mala japa practice.

## Features

- **Dashboard**: Overall goal progress ring, days logged, total malas, total mantras, daily average, target hit rate, and an interactive daily bar chart.
- **Quick Log**: Fast daily logging with date picker, customizable mantra & optional guide/guru fields, `+1`/`-1`/`+5`/`-5` steppers, and live mantra count preview.
- **History**: Month-grouped entries with search, `All` / `Target Met` / `Partial` filters, sort toggle, editing, and safe delete with undo.
- **JSON Backup**: Export and import settings and practice logs as human-readable JSON.
- **PDF Export**: Live A4 portrait report preview with configurable sections, monthly summary, entry ledger, save, and share.
- **Themes**: System, Light Paper, and Dark Ink modes.

## Privacy & Permissions

- **Zero permissions** in `AndroidManifest.xml` (no `INTERNET` permission).
- **No tracking, ads, or proprietary SDKs**.
- Android cloud backup and device-to-device auto extraction are disabled (`android:allowBackup="false"`).

## Building from Source

Requirements:
- JDK 17+
- Android SDK (compileSdk 36)

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

## License

Licensed under the [GNU General Public License v3.0 or later](LICENSE) (`GPL-3.0-or-later`).
