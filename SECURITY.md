# Security & Privacy Policy

## Privacy-by-Design Architecture

**Focus Gate** is built as a **100% offline, local-first Android application**:

- **Zero Network Permissions:** The app does not request `android.permission.INTERNET` and makes no external network calls.
- **Local Storage Only:** All tasks, sessions, projects, income records, and exercise logs are stored exclusively in the device's private app-scoped Room SQLite database and DataStore Preferences.
- **No Telemetry or Third-Party Trackers:** No analytics, crash-reporting beacons, or advertising SDKs are bundled.
- **User-Controlled Portability:** Backups (JSON) and exports (CSV) are generated locally only when explicitly initiated by the user via Android's Storage Access Framework.

## Supported Versions

| Version | Supported |
| :--- | :---: |
| `1.7.x` | :white_check_mark: |
| `< 1.7.0` | :x: |

## Reporting a Vulnerability

If you discover a security issue (for example, in backup deserialization, intent/deep-link handling, exported components, or data exposure):

1. **Please do not disclose it publicly in an open GitHub issue.**
2. Use GitHub's **Private Vulnerability Reporting** ("Report a vulnerability" under the **Security** tab of this repository) to share reproduction steps, affected component/version, and impact.
3. We aim to acknowledge reports within **72 hours** and provide a fix timeline promptly upon verification.
