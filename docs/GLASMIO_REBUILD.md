# Glasmio UI rebuild

## Branch strategy
- `legacy/mechanics-preserved` is the untouched pre-rebuild snapshot.
- `rebuild/glasmio` is the new Compose/Glasmio implementation branch.
- `main` remains unchanged until the replacement app builds and its core workflows are verified.

## Target architecture
- Jetpack Compose is the only UI toolkit for the new application shell and feature screens.
- Glasmio owns glass rendering, controls, navigation presentation, sheets, lists, and preferences.
- Application code owns save parsing, file access, backup policy, conversion, analysis, settings persistence, and navigation state.
- Shizuku and binary/archive operations stay outside composables. UI calls them through repositories/use-cases and observes immutable UI state.
- No WebView and no Canvas imitation of Liquid Glass.

## Planned package boundaries
- `data/save`: archive reader/writer and save format models.
- `data/storage`: document picker integration and Shizuku-backed save/backup storage.
- `domain`: editor, backup, converter, and analyzer use-cases.
- `ui/designsystem`: Glasmio theme, app typography, icons, and shared layout tokens.
- `ui/navigation`: route definitions and navigation host.
- `ui/home`, `ui/editor`, `ui/converter`, `ui/analyzer`, `ui/backups`, `ui/settings`: Compose screens and ViewModels.

## Migration order
1. Freeze the existing implementation on `legacy/mechanics-preserved` and document every existing feature.
2. Upgrade the Android build toolchain to the versions required by the published Glasmio artifacts.
3. Introduce a Compose launcher and Glasmio backdrop/theme, then build the new navigation shell.
4. Extract file access, backup, archive parsing, conversion, and analysis from Activity classes into non-UI services.
5. Rebuild Home, Save Editor, Converter, Analyzer, Backups, and Settings as Compose screens using Glasmio components.
6. Add regression tests for binary parsing, field bounds, archive preservation, atomic writes, backup verification, and converter validation.
7. Switch the launcher to the new UI only after the new flows pass CI and manual device testing.
8. Remove legacy UI classes only after parity is demonstrated. Keep the preserved branch.

## Compatibility and build notes
- Glasmio is a Jetpack Compose library, not a drop-in theme for classic Android Views.
- Its current published artifacts are `io.github.neoruaa.glasmio` version `0.1.7`.
- Glasmio requires Android 12 / API 31 or newer. Its AGSL refraction path requires API 33 or newer.
- The upstream project currently builds against Android SDK 37.1, JDK 21, Kotlin 2.4.21, Android Gradle Plugin 9.4.1, and Gradle 9.6.0. The app's current toolchain (SDK 35, JDK 17, AGP 8.7.3, Gradle 8.9, Kotlin 2.0.21) is not compatible with that source toolchain and must be upgraded deliberately.
- The app's current minSdk is 24. Adopting Glasmio directly means raising the new UI's minimum to API 31 unless a separate legacy fallback is intentionally maintained.

## Acceptance criteria
- New UI uses actual Glasmio components and `GlasmioBackdropHost`; no home-grown blur/refraction drawable.
- All existing mechanics listed in `MECHANICS_CATALOG.md` remain available.
- Save modifications are staged, verified, and written atomically.
- Analyzer remains read-only.
- Converter does not overwrite existing saves.
- CI builds a debug APK and runs unit tests.
- Final APK is tested on a physical Android 13+ device before legacy UI is removed.
