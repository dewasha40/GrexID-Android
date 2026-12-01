# Simple source and build guide

GrexID Security Explorer for Android is a native, read-only app. It is archived and kept for reference.

## Build a test APK

### Option A: Android Studio

1. Install Android Studio, Android SDK 37 and JDK 25.
2. Clone the repository and open its root folder (the one containing `settings.gradle.kts`).
3. Wait for Gradle sync to finish. If Android Studio asks to install SDK components or accept licenses, follow its prompts.
4. Connect an Android phone with USB debugging enabled, or start an emulator.
5. Press **Run** to build and install the app.

### Option B: command line

From the project folder:

```powershell
# Windows
.\gradlew.bat assembleDebug

# macOS or Linux
./gradlew assembleDebug
```

The test APK is written to `app/build/outputs/apk/debug/app-debug.apk`. This build is for testing, not the public release download. To create a signed release APK, read [SIGNING.md](../SIGNING.md). Never upload your signing key or its passwords.

## Source code map

Most source files are under `app/src/main/java/com/grexid/securityexplorer/`:

| Folder | Purpose |
| --- | --- |
| `app/` | App startup, dependency setup, navigation and UI state. |
| `core/model/` | Shared models and states. |
| `core/network/` | HTTPS requests, pagination and connection checks. |
| `core/ui/` | Shared components, colors, localized text and connection status. |
| `data/` | Downloaded data and local snapshot storage. |
| `features/overview/` | Security overview. |
| `features/directory/` | Users, groups, filters and details. |
| `features/graph/` | Attack path queries and graph drawing. |
| `features/alerts/` | Alerts and alert details. |
| `features/compliance/` | Compliance and finding details. |
| `features/solutions/` | Solutions and recommendations. |
| `features/settings/` | Preferences and local API-key protection. |
| `features/testing/` | Synthetic data and isolated TEST scenarios. |
| `ui/theme/` | Jetpack Compose visual theme. |

### Data flow

```mermaid
flowchart LR
  UI[Jetpack Compose] --> VM[AppViewModel]
  VM --> Repo[Feature repositories]
  Repo --> API[DirectGrexApi over HTTPS]
  Repo --> Cache[Local snapshot]
  Settings[Settings] --> Keystore[Android Keystore]
  Keystore --> API
  Test[Test mode] -. isolated fictional data .-> VM
```

`AppScreen.kt` assembles the UI and navigation. `AppContainer.kt` wires services. `DirectGrexApi.kt` sends GET requests to the allowlisted API. `SnapshotRepository.kt` refreshes alerts, users, groups, solutions, companies and compliance separately, so a permission error in one section does not necessarily hide the others. The app does not submit Active Directory changes.

## How to use the app

- **Home:** security overview, alerts and compliance.
- **Directory:** users, groups and available details.
- **Graph:** choose a company, source and target, then query the path.
- **Solutions:** read recommendations and details; the app does not execute them.
- **Settings:** language, theme, API key, API access and TEST mode.

Spanish is selected by default. Choose English in Settings to switch languages. When **Test mode** is enabled, the app uses fictional data separated from the real snapshot and does not contact GrexID. Demo records use `TEST` names, `TEST Company` and addresses under `test.invalid`.

## API key and data

The API key is encrypted on the device with Android Keystore. It is not included in the repository or APK. Live requests use HTTPS to `portal.grexid.eu`; the API and key permissions decide which information is available. The app may keep a local snapshot of downloaded data for offline viewing.

## Release status

This repository is discontinued. Debug builds are for testing only. If you need to recreate a release, follow [SIGNING.md](../SIGNING.md) and safely retain the same signing key: Android requires it to install updates over an existing published APK.
