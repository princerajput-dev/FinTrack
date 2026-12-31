# Development Guide

## Prerequisites

- Android Studio with Android SDK 37 installed
- JDK 11 or a compatible JDK supported by the Gradle wrapper
- An Android 10 (API 29) or later emulator or device

## Open and build

1. Clone the repository and open its root folder in Android Studio.
2. Allow Gradle sync to finish and install any requested SDK components.
3. Run the `app` configuration on a device or emulator.

Build the debug APK from PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
```

Run the project's unit and instrumented test tasks with:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

The instrumented task requires a connected device or running emulator.

## Working conventions

- Follow the existing Kotlin and Compose patterns in the surrounding package.
- Keep persistence changes in Room entities/DAOs/database and update schema snapshots under `app/schemas/` when the schema changes.
- Keep UI state and user interactions in `ui/`, and isolate reusable business calculations in `domain/`.
- Review the manifest and backup configuration when changing notification, widget, or data behavior.
- Do not commit `local.properties`, signing files, credentials, generated build output, or personal device configuration.

## Before opening a pull request

- Build the app and run the relevant tests.
- Exercise the changed user flow on a device or emulator when it affects UI, reminders, backup, or widgets.
- Summarize the user-visible change and include screenshots for visual changes.
