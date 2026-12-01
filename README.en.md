# GrexID Security Explorer for Android (discontinued)

**Status: discontinued.** This project is kept for reference and no longer receives improvements or fixes.

A native Android read-only client for GrexID, built with Kotlin and Jetpack Compose. It does not modify Active Directory or run remediations.

## Download and install

Download the published APK from [Releases](https://github.com/dewasha40/GrexID-Android/releases/tag/android-v1.0) and open it on your Android device. Android may ask you to allow installation from that source.

## Build a test APK

You need Android Studio, Android SDK 37 and JDK 25. Open this project folder in Android Studio and wait for Gradle sync to finish. On Windows, open PowerShell in the project folder and run:

```powershell
.\gradlew.bat assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`. To try it, press **Run** in Android Studio with a connected device or running emulator.

On macOS or Linux, run `./gradlew assembleDebug` from the project folder.

## First use

1. Open **Settings** and choose **Español** or **English** (Spanish is selected by default).
2. To explore without contacting GrexID, enable **Test mode**. TEST data is fictional and kept separate from real data.
3. For live data, add your personal API key in **Settings**. Android Keystore encrypts it on the device.
4. Return to **Home** and tap **Refresh data**.

Do not share your API key or store it in this repository. The app contacts GrexID over HTTPS; available data depends on the key's permissions. Some downloaded information may be kept in a local snapshot for later viewing.

## App sections

- **Home:** overview, alerts and compliance.
- **Directory:** search users and groups, and view available indicators and details.
- **Graph:** query paths between two objects.
- **Solutions:** review recommendations returned by GrexID before deciding on changes.
- **Settings:** API key, language, theme, colors and test mode.

## Source code

The bilingual source and build guide is available in [español](docs/ESTRUCTURA-Y-COMPILACION.md) and [English](docs/SOURCE-AND-BUILD.en.md). See [SIGNING.md](SIGNING.md) for release signing.

## User guides

- [Manual ilustrado en español (PDF)](docs/manual-usuario-es.pdf)
- [Illustrated user guide in English (PDF)](docs/user-guide-en.pdf)

## License

This repository does not include an open-source license. Publishing the source does not grant permission to reuse, modify or redistribute the app. GrexID names, logos and trademarks belong to their respective owners.
