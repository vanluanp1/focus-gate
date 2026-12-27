# Changelog

All notable changes to **Focus Gate** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.7.1] - 2026-12-27

### Fixed
- **Data Integrity (Critical):** Switched Room `ProjectDao`, `TaskDao`, and `FocusSessionDao` upserts from `@Insert(onConflict = REPLACE)` to `@Upsert` so editing an existing project never triggers SQLite `ON DELETE SET NULL` across linked tasks and income records.
- **Locale-Aware Income Parsing:** Added `IncomeInputParser` so Vietnamese decimal comma input for USD (e.g., `12,50` or `1.500,50`) parses accurately instead of inflating amounts 100x.
- **Overtime Session Extensions & Guards:** Fixed `FocusGateRepository.extendSession()` so extending an overtime session always schedules the new end time forward from `now`, and blocked resurrecting already completed or awaiting-review sessions.
- **Android 12+ Notification Actions & Deep Links:** Switched session-ended *Complete*/*Stop* notification actions to direct Activity `PendingIntent`s (avoiding notification trampoline/BAL blocks), fixed notification *Extend* deep link when `FocusSessionScreen` is already open, and preserved deep links across first-launch locale recreation.
- **Foreground Service, Alarms & Channels:** Stopped `FocusGateApplication.onCreate()` from wiping custom notification channels on cold start; synchronized channel creation; stopped orphaned `FocusSessionService`/alarms on active-task deletion, JSON import, and clock jumps; updated ongoing notification safely in-place on `TIME_CHANGED`/`TIMEZONE_CHANGED`; awaited Glance widget updates before `goAsync()` finishes.
- **Active-Time Midpoint & Periodic Reminders:** Fixed `SessionTimerCalculator.calculateMidSessionTimestampMillis()` to compute midpoint from active focus duration regardless of pauses, and added `initialDelay` to WorkManager periodic reminders so enabling them does not fire immediately.
- **Midnight Rollover & Lifecycle Sync:** Made `TodayViewModel`, `ExerciseViewModel`, and `InsightsViewModel` refresh date/week keys dynamically across midnight; refreshed notification permission status on `ON_RESUME`; prevented expiry chime replay on screen reopen and fixed `FocusSoundEngine` `MediaPlayer` leak/thread-safety.
- **Backup & UI Reliability:** Wrapped JSON export in a single Room transaction, sanitized invalid weights before wiping tables on import, added in-flight double-tap guards, prevented marking `PAUSED` projects as Strategic Focus, preserved idea review dates on edit, fixed `DailyReviewScreen` confirmed income display, debounced Settings sliders via `onValueChangeFinished`, and localized remaining minute unit suffixes.

### Added
- **7 new unit regression tests** (`IncomeInputParserTest` + overtime/midpoint tests in `SessionTimerCalculatorTest`), bringing the suite to **36 unit tests**.

## [1.7.0] - 2026-12-18

### Added
- **Exercise Tab (`ExerciseScreen`):** Minimalist one-tap daily workout check-in with celebratory animation and sound, `Mon–Sun` weekly progress calendar, configurable weekly goal (`2–7` sessions), and week-by-week navigation.
- **Smart Exercise Reminders:** Daily `AlarmManager` notifications that automatically skip days already marked complete, including a direct **"Done today ✓"** notification action and automatic rescheduling across reboots and timezone changes.
- **Database Migration `1 → 2`:** Explicit non-destructive Room migration (`MIGRATION_1_2`) adding the `exercise_logs` table with exported schema (`2.json`).
- **Backup Compatibility:** Added `exerciseLogs` and `exerciseSettings` to `FocusGateBackupPayload` with backward-compatible defaults for older backup files.
- **App Version Card:** Added version metadata section in Settings (`versionName`, `versionCode`, build variant, package ID).
- **Custom Duotone Navigation Icons:** 5 dedicated bottom navigation icons (`ic_nav_*.xml`).

### Improved
- **Focus Gate Behavioral Feedback:** Full-screen ambient state shifts, 3D warning shield, and chime/haptic feedback when selecting *No* or *Unclear* options; prioritized *"Eliminate this task (Recommended)"* as the primary action for Potential Noise (`0–39`).

## [1.6.0] - 2026-12-12

### Added
- **Liquid Glass Theme:** New default theme featuring animated pastel aurora backdrops, frosted glass cards, specular rims, and quick theme switcher on the Today screen.
- **Custom Visual & Audio Assets:** 14 optimized WebP 3D illustrations, 60-tick `FocusTimerRing` chronograph, 40-tick `ScoreRingGauge`, 24-tick `LiveDurationHero`, and 3D `CategoryBreakdownDonutChart`.
- **FocusSoundEngine & Dynamic Notification Channels:** 4 built-in harmonic 44.1 kHz `.wav` chimes, Android system ringtone picker, in-app sound preview, and hash-keyed dynamic notification channels for Android 8+.

## [1.5.0] - 2026-12-07

### Added
- Initial complete architecture of Focus Gate:
  - 15–30s Focus Gate questionnaire and customizable weighted `DecisionEngine` (with non-financial Personal & Recovery bypass).
  - Timestamp-anchored `FocusSessionScreen`, lightweight `FocusSessionService`, `AlarmManager` session alerts, WorkManager periodic check-ins with Quiet Hours, and `PostWorkReviewScreen`.
  - Day/Week/Month Insights, Work Time Budget, Daily Planning, Daily Review, Weekly Review, Projects Manager, Idea Inbox, Jetpack Glance Widget, bilingual Vietnamese/English localization, and JSON/CSV export & restore.
