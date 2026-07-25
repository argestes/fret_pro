## Fret Pro

Fret Pro is being rebuilt with Kotlin and Compose Multiplatform. The current
target is a macOS desktop app; the music model and UI live in shared source sets
so mobile targets can be added without another rewrite.

### Run the macOS app

```bash
./gradlew :composeApp:run
```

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
