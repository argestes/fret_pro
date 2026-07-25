## Fret Pro

Fret Pro is being rebuilt with Kotlin and Compose Multiplatform. The current
target is a macOS desktop app; the music model and UI live in shared source sets
so mobile targets can be added without another rewrite.

### Run the macOS app

```bash
./gradlew :composeApp:run
```

### Run the web app

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

The development server prints the local preview URL when it starts.

### Test

```bash
./gradlew :composeApp:desktopTest
```

### Build a macOS installer

```bash
./gradlew :composeApp:packageDmg
```

The original PySide6 prototype remains in the repository as a reference during
the migration.

### Current UI flow

The shared Compose UI opens on an E-flat natural minor fretboard. A scale can be
added directly to a new song project, where it becomes the first item in an
ordered section timeline. Project state is currently in-memory; persistence and
collaboration are intentionally left to the separate save-and-sync client.
