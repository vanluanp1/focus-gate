<div align="center">

# Focus Gate

**Before you do more, decide what matters.**

An offline-first, native Android decision filter and deep-work execution system built for founders, indie builders, and high-agency knowledge workers.

[![Android CI](https://github.com/vanluanp1/focus-gate/actions/workflows/android-ci.yml/badge.svg)](https://github.com/vanluanp1/focus-gate/actions/workflows/android-ci.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Min SDK](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Architecture](https://img.shields.io/badge/Architecture-Local--First%20%7C%20MVVM-0EA5E9)](#architecture)
[![Unit Tests](https://img.shields.io/badge/Unit%20Tests-36%20Cases-16A34A)](#testing--verification)
[![Version](https://img.shields.io/badge/Release-v1.7.1-2563EB)](CHANGELOG.md)
[![License: MIT](https://img.shields.io/badge/License-MIT-10B981.svg)](LICENSE)

</div>

---

## Overview

Most productivity tools optimize for **doing more tasks faster**—often accelerating low-leverage busywork, shiny-object syndrome, and burnout.

**Focus Gate** flips the workflow by introducing a deliberate **15–30 second pre-work decision gate** before any time commitment begins. Every candidate task is evaluated against customizable business and personal criteria, executed inside a timestamp-anchored deep-work session, and reviewed against **real, measurable outcomes** rather than vanity activity metrics.

### Core Product Principles

- **Decision before execution:** Filter noise *before* it consumes hours, without locking apps or restricting user autonomy.
- **Outcome over motion:** Track confirmed outcomes, high-value work share, and revenue per working hour—separating confirmed income from unconfirmed projections.
- **Human-first recovery:** Health, rest, exercise, family, and essential personal obligations bypass mechanical financial scoring and are never counted as "unproductive" time.
- **100% Local-First & Private:** Zero accounts, zero telemetry, zero mandatory cloud dependencies. Users retain full ownership of their data with portable JSON backups and Excel-ready CSV exports.

---

## Key Capabilities

### 1. Focus Gate — Pre-Work Value Filter
- **Single-question-per-screen flow** designed to take 15–30 seconds.
- **Configurable weighted `DecisionEngine` (0–100 score)** across five signals: Cash Flow, Strategic Alignment, Asset Building, Bottleneck Resolution, and Necessity Now.
- **Live behavioral feedback:** Instant visual state shifts, custom harmonic audio chimes, and context-aware haptic patterns when selecting uncertain/low-value answers.
- **Outcome specificity checker:** Gently flags vague intent (e.g., *"research more"*, *"optimize more"*) in English and Vietnamese while encouraging concrete deliverables.
- **Personal & Recovery fast path:** Dedicated non-financial mode for health, rest, and personal commitments.
- **Actionable Decision Screen:** Recommends *Start Now*, *Defer to Someday*, *Delegate to AI/Others*, or *Eliminate* (highlighting elimination as primary when a task scores as Potential Noise).

### 2. Deep Focus Session & Post-Work Review
- **Liquid Glass Chronograph (`FocusTimerRing`):** 60-tick custom canvas timer with luminous progress indicators.
- **Timestamp-anchored accuracy:** Session timing relies on persisted epoch timestamps and accumulated pause deltas (`SessionTimerCalculator`), staying accurate across backgrounding, screen lock, Doze mode, and device reboots (`BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`).
- **Lightweight Foreground Service + `AlarmManager`:** Active only while a session is `RUNNING`; triggers mid-session check-ins and completion alerts respecting user-configured Quiet Hours.
- **Accountable extensions:** Extending a session requires selecting an honest reason (e.g., *Outcome not met*, *Inaccurate estimate*, *Over-optimizing*) for downstream analytics.
- **Post-Work Review:** Captures outcome attainment, real value type, reflection, and optional income cleanly split into **Received**, **Earned (Unpaid)**, and **Projected (Unconfirmed)**.

### 3. Real Productivity Analytics & Weekly Review
- **Day / Week / Month dashboards** powered by pure-Kotlin `AnalyticsCalculator` and `TimeBudgetCalculator`.
- **Actionable metrics:** Outcome Completion Rate, High-Value Work Ratio, Confirmed Revenue per Working Hour (multi-currency `VND` & `USD`), Actual vs. Committed time ratio, task switch count, and eliminated task count.
- **Work Time Budget:** Tracks Cash Flow, Growth & Asset, and Exploration budgets while explicitly excluding Personal & Recovery hours.
- **Weekly Review:** Highlights top-value vs. most time-consuming projects, frequently extended or unmet tasks, and data-backed execution recommendations.

### 4. Minimalist Weekly Exercise Tracker
- **One-tap daily check-in** with celebratory feedback and weekly `Mon–Sun` calendar grid (`X / Y` weekly target sessions).
- **Smart daily reminders (`AlarmManager`):** Automatically skips notifying you on days you have already checked in, and supports marking **"Done today ✓"** directly from the notification.

### 5. Workspace, Idea Inbox & Home Screen Widget
- **Projects Manager:** Define project role, priority, daily/weekly time caps, and a single **Strategic Focus** guardrail (warns when too many projects run simultaneously).
- **Idea Inbox:** Capture shiny tools, ideas, and opportunities immediately without derailing the active session, with scheduled review dates and one-tap promotion to Focus Gate.
- **Jetpack Glance Home Widget:** View today's core focus, monitor active session countdowns, and jump straight into Focus Gate or Idea Inbox from the home screen.
- **Adaptive Visual & Audio System:** 4 themes (**Liquid Glass** default, **Light**, **Dark**, **System**), custom WebP 3D assets, 4 built-in 44.1 kHz harmonic `.wav` chimes + Android system ringtone picker, and full **English & Vietnamese** localization.

---

## Architecture

Focus Gate follows **Clean MVVM** with **strictly isolated pure-Kotlin Domain Engines** so all scoring, timer math, time-budgeting, analytics, and scheduling logic are deterministic and JVM unit-tested without Android framework coupling.

```mermaid
flowchart TB
    subgraph UI["Presentation Layer (Jetpack Compose & Glance)"]
        Screens["10+ Feature Screens<br/>(Today, Gate, Decision, Session, Exercise, Insights, Settings...)"]
        Theme["Adaptive Design System<br/>(Liquid Glass / Light / Dark / System)"]
        Widget["FocusGateWidget<br/>(Jetpack Glance)"]
    end

    subgraph VM["State Management (Hilt ViewModels)"]
        ViewModels["StateFlow / UI State Coordinators"]
    end

    subgraph Domain["Pure Kotlin Domain Engines (100% JVM Testable)"]
        DE["DecisionEngine"]
        TC["SessionTimerCalculator"]
        TB["TimeBudgetCalculator"]
        AC["AnalyticsCalculator"]
        EC["ExerciseScheduleCalculator"]
    end

    subgraph Data["Local-First Data Layer"]
        Repo["FocusGateRepository"]
        Backup["BackupManager<br/>(JSON & UTF-8 BOM CSV)"]
        Room[("Room SQLite v2<br/>11 Entities • 8 DAOs<br/>Explicit Migrations")]
        DS[("DataStore Preferences")]
    end

    subgraph System["Android System Services"]
        FGS["FocusSessionService<br/>(Foreground Service)"]
        Alarm["SessionAlarmScheduler<br/>(AlarmManager + Boot Receiver)"]
        WM["PeriodicReminderWorker<br/>(WorkManager + Quiet Hours)"]
        Audio["FocusSoundEngine &<br/>Dynamic NotificationChannels"]
    end

    Screens --> ViewModels
    Widget --> Repo
    ViewModels --> Domain
    ViewModels --> Repo
    ViewModels --> System
    Repo --> Room
    Repo --> DS
    Backup --> Room
    Backup --> DS
    Alarm --> TC
    Alarm --> EC
    FGS --> Audio
```

### Tech Stack

| Layer | Technology | Version |
| :--- | :--- | :--- |
| **Language** | Kotlin (JVM 17) | `2.0.21` |
| **UI Toolkit** | Jetpack Compose + Material 3 (Edge-to-Edge) | BOM `2024.09.03` |
| **Navigation** | Navigation Compose | `2.8.3` |
| **Dependency Injection** | Dagger Hilt + Hilt Work / Navigation | `2.52` |
| **Local Database** | Room (`exportSchema = true`, explicit migrations) | `2.6.1` |
| **Preferences** | Jetpack DataStore Preferences | `1.1.1` |
| **Background & Alerts** | WorkManager, `AlarmManager`, Foreground Service | `2.9.1` |
| **Home Widget** | Jetpack Glance (Material 3) | `1.1.0` |
| **Serialization** | `kotlinx.serialization` JSON | `1.7.3` |
| **Build System** | Android Gradle Plugin / Gradle / KSP | `8.5.2` / `8.9` / `2.0.21-1.0.28` |
| **Target SDK** | Android API `26` (Android 8.0) → API `34` (Android 14) | `minSdk 26` / `targetSdk 34` |

---

## Project Structure

```text
focus-gate/
├── .github/
│   ├── ISSUE_TEMPLATE/             # Bug report & feature request templates
│   ├── workflows/android-ci.yml    # Automated CI: unit tests + debug APK build
│   └── PULL_REQUEST_TEMPLATE.md
├── app/
│   ├── build.gradle.kts            # App config, dependencies, Room KSP schema export
│   ├── schemas/                    # Exported Room database schemas (v1, v2)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/focusgate/app/
│       │   │   ├── data/           # Room DB, 11 Entities, 8 DAOs, DataStore, Repository, BackupManager
│       │   │   ├── di/             # Hilt DI modules
│       │   │   ├── domain/         # Enums, DomainModels, 5 Pure Kotlin Engines
│       │   │   ├── system/         # AlarmManager, FGS, WorkManager, Sound Engine, Glance Widget
│       │   │   └── ui/             # Theme (Liquid Glass/Light/Dark), Components, Navigation, Screens
│       │   └── res/
│       │       ├── drawable/       # Vector icons & duotone nav icons
│       │       ├── drawable-nodpi/ # Optimized WebP 3D illustrations
│       │       ├── raw/            # 4 harmonic 44.1kHz PCM audio chimes (.wav)
│       │       ├── values/         # Vietnamese string resources (default)
│       │       └── values-en/      # English string resources
│       └── test/                   # 8 JUnit test suites (36 unit tests)
├── gradle/libs.versions.toml       # Centralized Gradle version catalog
├── CHANGELOG.md
├── CONTRIBUTING.md
├── LICENSE
└── SECURITY.md
```

---

## Getting Started

### Prerequisites

- **JDK 17** (Eclipse Temurin 17 / OpenJDK 17)
- **Android SDK** with `platforms;android-34` and `build-tools;34.0.0`
- **Android Studio Ladybug+** (optional, for IDE development)

### Build & Run Unit Tests

1. **Clone the repository**
   ```bash
   git clone https://github.com/vanluanp1/focus-gate.git
   cd focus-gate
   ```

2. **Configure your Android SDK path** (if `ANDROID_HOME` is not set)
   ```bash
   # Linux / macOS
   echo "sdk.dir=${ANDROID_HOME:-$HOME/Android/Sdk}" > local.properties
   ```
   ```powershell
   # Windows PowerShell
   "sdk.dir=$($env:LOCALAPPDATA -replace '\\','\\')\\Android\\Sdk" | Out-File -Encoding ascii local.properties
   ```

3. **Run unit tests and assemble the debug APK**
   ```bash
   # Linux / macOS
   ./gradlew testDebugUnitTest assembleDebug --no-daemon
   ```
   ```powershell
   # Windows PowerShell
   .\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
   ```

4. **Install on a connected Android device**
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
   The compiled debug APK is located at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Testing & Verification

All business-critical calculations are covered by fast, deterministic JVM unit tests under `app/src/test/java/com/focusgate/app/`:

| Test Suite | Coverage Area | Tests |
| :--- | :--- | :---: |
| `SessionTimerCalculatorTest` | Timestamp countdown, pause/resume accumulation, overtime extension, active midpoint | 8 |
| `DecisionEngineTest` | Weighted scoring, tier classification, personal recovery bypass, vague outcome detection | 6 |
| `ExerciseScheduleCalculatorTest` | Mon–Sun weekly windows, completion counts, skip-completed smart reminder scheduling | 6 |
| `IncomeInputParserTest` | Locale-aware VND & USD parsing (Vietnamese comma & US dot/comma formats), malformed input rejection | 4 |
| `BackupSerializationTest` | Full JSON backup round-trip, schema version validation, UTF-8 BOM & RFC CSV escaping | 4 |
| `AnalyticsCalculatorTest` | Real vs. projected income separation, personal recovery exclusion, revenue/hour, empty states | 3 |
| `QuietHoursLogicTest` | Overnight & daytime quiet-hours evaluation for non-intrusive reminders | 3 |
| `TimeBudgetCalculatorTest` | Work bucket utilization, exploration daily cap detection | 2 |

Every push and pull request runs `./gradlew testDebugUnitTest assembleDebug --no-daemon` automatically via [GitHub Actions](.github/workflows/android-ci.yml). You can also run the suite locally with `./gradlew testDebugUnitTest --no-daemon` (or `.\gradlew.bat testDebugUnitTest --no-daemon` on Windows).

---

## Roadmap

- [x] **v1.0 – v1.5:** Core Focus Gate decision engine, timestamp-anchored focus timer, Post-Work Review, Day/Week/Month analytics, JSON/CSV export, Glance widget, bilingual VI/EN localization.
- [x] **v1.6:** Liquid Glass visual system, harmonic sound engine, dynamic Android 8+ notification channels, custom ringtone picker.
- [x] **v1.7:** Minimalist weekly Exercise tab, smart skip-if-done daily exercise reminders, refined single-question Focus Gate behavioral alerts.
- [ ] **v1.8 (Planned):** Automated Room migration instrumentation tests, adaptive tablet & foldable layouts, richer weekly trend charts.
- [ ] **v2.0 (Vision):** Optional end-to-end encrypted multi-device sync, optional on-device AI reflection assistant (keeping local-first & zero-tracking defaults), and desktop companion experience.

---

## Privacy & Data Ownership

Focus Gate is engineered from the ground up as a **local-first application**:
- **No user accounts or cloud sign-in required.**
- **No analytics SDKs, ad trackers, or third-party telemetry.**
- **Zero network permissions** declared in `AndroidManifest.xml`.
- Full database & preferences export/restore in human-readable **JSON**, plus session history export in **CSV (UTF-8 BOM)**.

See [SECURITY.md](SECURITY.md) for our security posture and vulnerability reporting process.

---

## Contributing & License

Contributions, bug reports, and architecture discussions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

Distributed under the **MIT License**. See [LICENSE](LICENSE) for more information.
