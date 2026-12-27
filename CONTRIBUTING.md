# Contributing to Focus Gate

Thank you for your interest in contributing to **Focus Gate**! We welcome bug reports, architectural improvements, localization refinements, and feature proposals aligned with our local-first, outcome-oriented philosophy.

---

## Product & Architectural Principles

Before proposing changes, please keep these core guardrails in mind:

1. **Local-First & Zero Tracking:** Never add mandatory cloud accounts, analytics trackers, or undisclosed network permissions.
2. **Respect User Autonomy:** Guide attention clearly through design, copy, and feedback—never lock apps or coerce the user.
3. **Protect Personal Recovery:** Health, rest, exercise, and personal obligations must remain separate from financial scoring and work budgets.
4. **Pure Domain Engines:** Keep scoring, timer math, analytics, budgeting, and scheduling logic inside `domain/engine/` with zero Android framework dependencies so they remain fast and 100% JVM unit-testable.

---

## Engineering Standards

### 1. Room Database Migrations (Mandatory)
- `FocusGateDatabase` exports schemas to `app/schemas/` (`exportSchema = true`).
- **Never use `fallbackToDestructiveMigration()`.**
- Any schema change must increment the database version, provide an explicit `Migration` in `FocusGateDatabase.ALL_MIGRATIONS`, and commit the newly exported Room schema JSON.

### 2. Backward-Compatible Backups
- When adding entities or preferences, update `FocusGateBackupPayload` (`BackupManager.kt`) with safe default values so older JSON backups continue restoring cleanly.
- Add or update unit tests in `BackupSerializationTest.kt`.

### 3. Localization (No Hardcoded UI Strings)
- Every user-facing string must live in **both**:
  - `app/src/main/res/values/strings.xml` (Vietnamese)
  - `app/src/main/res/values-en/strings.xml` (English)
- Never hardcode display strings inside Composable functions.

### 4. Notification Channels (Android 8+)
- Android locks notification channel sound/vibration settings once created. Preserve the dynamic channel hashing mechanism in `NotificationChannels.kt` when modifying notification alerts.

### 5. Build & Test Verification
Before opening a pull request, ensure zero errors, zero Kotlin warnings, and all unit tests pass:

```bash
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

---

## Pull Request Workflow

1. Fork the repository and create a feature branch from `main` (e.g., `feat/weekly-trend-chart` or `fix/timer-resume-edge-case`).
2. Keep commits focused, atomic, and clearly described.
3. Include unit tests for any new domain logic or bug fix.
4. Fill out the pull request template and confirm CI passes cleanly.
