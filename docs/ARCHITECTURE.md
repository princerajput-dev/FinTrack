# Architecture

FinTrack is a single-module Android application. Its UI is built with Jetpack Compose, and the app separates presentation, domain calculations, and data access within the `com.example.fintrack` package.

## Main areas

| Area | Responsibility |
| --- | --- |
| `ui/` | Compose screens and components, navigation, UI models, and the expense view model |
| `data/local/` | Room entities, DAOs, type converters, and database definition |
| `data/repository/` | Repository contract and implementation used by the UI-facing state holder |
| `data/preferences/` | User preferences backed by DataStore |
| `data/backup/` | App data backup and restore operations |
| `domain/` | Subscription calculations and other business rules |
| `reminders/` | Subscription reminder scheduling, worker, notification actions, and boot/time-change handling |
| `widget/` | Glance home screen widget for upcoming renewals |
| `di/` | Hilt bindings and providers for app dependencies |

## Data flow

1. Compose screens send user actions to the UI state holder.
2. The view model coordinates repository operations and exposes UI state.
3. The repository reads and writes finance records through Room DAOs. Preferences are handled separately through DataStore.
4. Reminder scheduling uses subscription data and WorkManager to arrange persistent background work. The Glance widget presents upcoming renewal information.

Room schema snapshots are stored under `app/schemas/`. Keep these snapshots with database changes so schema evolution remains reviewable.

## App entry points

`FinTrackApplication` initializes the application-level dependency graph. `MainActivity` hosts the Compose app and its navigation. The manifest also declares the renewal widget receiver and subscription reminder receivers.

## Important boundaries

- Keep UI rendering in `ui/`; put reusable business rules in `domain/` and persistence behind repository/DAO APIs.
- Keep background reminder behavior in `reminders/` and ensure scheduling can be restored after device boot or relevant time changes.
- Preserve Room schema history when changing entities or database versions.
- Avoid placing secrets or sensitive user data in source control.
