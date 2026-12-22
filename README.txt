TASK HERO v1.3 - ANDROID SOURCE

Features included:
- Create task reminders with one-time, daily, or selected-weekday repetition.
- Choose a custom notification sound from the device.
- Create personal reminders.
- Exact-alarm scheduling using AlarmManager.setExactAndAllowWhileIdle when Android permission is granted.
- Request Android exact-alarm access on supported Android versions and restore alarms after device reboot or app update.
- Task notifications include a Push Time action.
- Push Time offers 15, 30, 45, 60, 90, 120 minutes, or a custom number of minutes.
- Pushing a task moves that task and unfinished later scheduled items on the same calendar day by the same amount.
- Date-specific overrides mean future recurring days (for example, next Monday) remain unchanged.
- Daily and weekday repeats are rescheduled from the previous occurrence timestamp, preventing the just-fired alarm from being scheduled again.
- Recurring task completion is tracked separately for each date, so completing today's task does not mark future days complete.
- Deleted tasks have their pending alarm cancelled.
- The task list displays today's shifted time when a Push Time change has been applied.

Build:
- GitHub Actions workflow: .github/workflows/build.yml
- Run the workflow to build app/build/outputs/apk/debug/app-debug.apk.
- Artifact name: task-hero-v1.3-debug-apk.

Validation notes:
- Source-level review completed, but this environment does not have Gradle/Android SDK installed, so an APK compile was not performed here.
- Test daily repetition on at least two consecutive days and weekday repetition on two matching weekdays before relying on reminders.
- Exact delivery depends on Android exact-alarm permission, notification permission, device settings, and manufacturer battery-management behavior.
- If installing the new debug APK reports a signature conflict, do not uninstall the old app until you have considered that uninstalling may erase locally saved tasks.
