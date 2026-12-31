# FinTrack

FinTrack is an Android app for tracking expenses, budgets, financial goals, and recurring subscriptions. It includes analytics, subscription renewal reminders, and a home screen widget for upcoming renewals.

## Features

- Record and review expenses by category.
- Organize budgets and financial goals.
- Review spending activity and analytics.
- Track recurring subscriptions and renewal dates.
- Schedule renewal notifications and show upcoming renewals in an Android home screen widget.
- Store app data locally with Room and user preferences with DataStore.

## Tech stack

- Kotlin and Jetpack Compose with Material 3
- Navigation 3
- Room, DataStore, and Kotlin serialization
- Hilt dependency injection
- WorkManager for persistent reminder work
- Jetpack Glance for the home screen widget

## Requirements

- Android Studio with Android SDK 37 installed
- JDK 11 or a compatible JDK supported by the configured Gradle wrapper
- Android 10 (API 29) or later for the app's minimum SDK

## Build and run

1. Clone this repository and open the project in Android Studio.
2. Let Gradle sync and install the Android SDK platform and build tools requested by the project if Android Studio prompts you.
3. Select the `app` run configuration and launch it on an Android 10+ device or emulator.

To build a debug APK from PowerShell at the project root:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Project structure

```text
app/src/main/java/com/example/fintrack/
├── data/          # Room database, repositories, backup, and preferences
├── di/            # Hilt dependency injection modules
├── domain/        # Subscription and finance calculations
├── reminders/     # Renewal scheduling, notifications, and receivers
├── ui/            # Compose screens, navigation, components, and view models
└── widget/        # Home screen renewal widget
```

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Development guide](docs/DEVELOPMENT.md)
- [Release checklist](docs/RELEASE_CHECKLIST.md)
- [License](LICENSE)

## Data and privacy

The app's finance records are stored on-device using Room. Review the source and Android backup configuration before using the app with sensitive financial information or distributing a build. Do not commit API keys, signing credentials, or local machine configuration to this repository.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.
