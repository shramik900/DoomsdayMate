# DLSBot Android

Android companion dashboard for **Doomsday: Last Survivors**.

## First milestone
- Russian-language settings dashboard inspired by the supplied screenshots.
- Sections for rewards, resources, base development, troops, alliance and radar.
- Persistent action toggles using Android preferences.
- Schedule, history and about tabs.
- GitHub Actions workflow builds a release APK.

## Important limitation
This first milestone is a companion planner and reminder interface. It does not yet tap or control the game. Any future screen interaction must be tested on-device and reviewed against the game's rules and Android accessibility requirements.

## Build
```bash
flutter pub get
flutter analyze
flutter test
flutter build apk --release
```
