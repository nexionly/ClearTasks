# ClearTasks

A clean, local-first Android tasks app with multiple task lists, starred priorities, due dates, and an interactive home screen widget—designed with a calm warm-linen and botanical-teal aesthetic.

![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024)-16695C?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square)
![Storage](https://img.shields.io/badge/Storage-100%25%20Local%20(Room)-4F5E5B?style=flat-square)
![Material](https://img.shields.io/badge/Design-Material%203-C96D1F?style=flat-square)

---

## Features

- **Multiple Task Lists** — Create, rename, and delete custom lists, plus a built-in **Starred** smart view across all lists.
- **Tactile Task Management** — Add notes/details, due dates (`Today`, `Tomorrow`, or calendar picker), star important items, sort by *My order*, *Date*, or *Starred recently*, and collapse or clear completed tasks with instant undo.
- **Interactive Home Screen Widget** —
  - Check off tasks directly from your home screen.
  - Cycle between your task lists and Starred view right on the widget.
  - Tap **+** on the widget to open a floating quick-add sheet over your home screen without launching the full app.
  - Pin directly from the in-app **Widget** button (Android 8+) or via your launcher's Widgets menu.
- **100% Local & Private** — All lists and tasks stay strictly on-device in a local SQLite database via Room. No accounts, no cloud sync, no trackers.
- **Light & Dark Themes** — Warm linen, botanical teal, and terracotta-amber in light mode; pine-charcoal and seafoam sage in dark mode—including the home screen widget.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose & Material 3 (Edge-to-Edge)
- **Local Persistence:** AndroidX Room (`ClearTasksDatabase`, reactive `Flow` DAOs)
- **Architecture:** MVVM (`TasksViewModel` + `StateFlow` + `TaskRepository`)
- **Home Screen Widget:** `AppWidgetProvider` + `RemoteViewsService` + translucent `QuickAddWidgetActivity` overlay
- **Typography:** Plus Jakarta Sans & Inter (bundled locally)

---

## Building Locally

### Prerequisites
- JDK 17 (or JDK 11+)
- Android SDK (API 36)
- Git & [GitHub CLI (`gh`)](https://cli.github.com/) *(optional, for automated releases)*

### Build Commands

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run local unit tests
./gradlew :app:testDebugUnitTest

# Build signed release APK & AAB (requires signing env vars below)
./gradlew :app:assembleRelease :app:bundleRelease
```

---

## Compiling & Pushing a GitHub Release

Use the included release script (`scripts/release.sh`) to bump the version, compile the APK/AAB, generate SHA-256 checksums, push the Git tag, and publish a GitHub Release automatically.

### 1. Configure Signing (for signed release builds)

Set these environment variables (or place your upload keystore at `./my-upload-key.jks` with alias `upload`):

```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"
```

### 2. Run the Release Script

```bash
# Compile signed release APK + AAB, tag v1.0.0, push, and publish GitHub Release
bash scripts/release.sh v1.0.0

# Create a draft release with custom notes
bash scripts/release.sh v1.1.0 --draft --notes "Added widget quick-add overlay and refreshed theme."

# Build and publish a debug APK release without a release keystore
bash scripts/release.sh v1.0.0-beta --debug
```

### Automated GitHub Actions Releases

Every push to `main`/`master` (including syncing changes directly from AI Studio) or any pushed `v*` tag automatically triggers `.github/workflows/release.yml`, which runs tests, compiles the APK/AAB, generates SHA-256 checksums, and publishes a new GitHub Release (`v<versionName>.<run_number>` on branch pushes). Configure optional repository secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` to sign CI releases automatically (falls back to a debug APK if signing secrets are not set).

---

## Repository Details (Copy-Paste for GitHub)

- **Repository Description:** `Local-first Android tasks app with multiple lists, starred priorities, and an interactive home screen widget with floating quick-add.`
- **Suggested Topics:** `android`, `kotlin`, `jetpack-compose`, `material3`, `room-database`, `android-widget`, `tasks-app`, `todo-app`, `offline-first`
