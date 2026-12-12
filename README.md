# To-Do

A personal, offline to-do app for Android 8.0+.

- **Today**: a timetable of the day, late tasks first, quick add at the bottom.
- **All tasks**: search, sort, and filter by status, quadrant, priority, label and dates.
- **Matrix**: the Eisenhower 2×2. Long-press a task to move it to another quadrant.
- **Done**: finished and closed tasks, which you can reopen.
- **Alerts**: a daily summary, a start-time alert with an optional reminder, and a deadline alert. Each has Done, Snooze and Tomorrow actions. Alarms come back after a reboot or a time-zone change.
- **Repeats**: daily, on weekdays, weekly on chosen days, monthly, or every N days. A repeat can end on a date or after N times.
- **Backup**: export and import a JSON file.

## Themes

- **Minimal** (default): black and white, with light, dark or system mode. You can pick one of 12 accent colours and choose colour-coded or shape-coded quadrants.
- **Loki**: green and gold, with an animated 3D crown launch screen, an hourglass assistant and Cinzel titles. Settings → Your images lets you swap in your own pictures.

## Build

Every push runs GitHub Actions:

- The APK is uploaded to a release, and also pushed to the `apk-builds` branch as `todo.apk`.
- If the build fails, the log is pushed to the `ci-logs` branch.

Fonts: Inter and Cinzel, under the SIL Open Font License (see `licenses/`).
