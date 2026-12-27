# Changelog

All notable changes to **Focus Gate** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed
- Prepared clean open-source distribution: removed bundled personal demo seed projects so fresh installations start with a clean workspace.
- Generalized sample task placeholders and unit test fixtures for public release.
- Added automated GitHub Actions Android CI workflow, comprehensive public repository documentation, contribution guidelines, security policy, and GitHub issue/PR templates.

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
