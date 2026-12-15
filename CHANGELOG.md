# Changelog

All notable changes to MdCalendar. Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/);
versioning: [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.3.0] - 2026-12-15

### Added
- Windows desktop app (`:desktopApp`, Compose Desktop). Events live in a folder you pick (default `~/MdCalendar`);
  settings in `%APPDATA%\MdCalendar\settings.properties`.
- `./gradlew :desktopApp:windowsMsi` builds `MdCalendar-<version>.msi` in `desktopApp/build/windows`: a per-user installer
  (under `%LOCALAPPDATA%`, no administrator rights), with Start menu and desktop shortcuts. Needs the WiX Toolset 3 on `PATH`.
- `:shared` now has a `desktop` (JVM) target, `DesktopCalendarRepository`/`DesktopSettingsStore` and their tests (`:shared:desktopTest`).
- `IcsImporter`: the platform-independent part of the `.ics` import, with tests.

### Changed
- The Compose UI (screens, theme, `ObserveAsEvents`, `AppRoot`) moved from `:androidApp` to `:shared/commonMain`; folder and `.ics`
  pickers are `expect`/`actual` (`rememberFolderPicker`, `rememberIcsPicker`). `:androidApp` is now only the `Activity` and `Application`.
- `./gradlew verify` also runs `:shared:desktopTest` and compiles `:desktopApp`.

## [0.2.0] - 2026-12-15

### Added
- English, Portuguese and Spanish UI. The language follows the system, and can be chosen in the new Settings dialog.
- Settings dialog (folder, language, version) replacing the folder dialog.
- "What's new" popup, shown once per updated version, reopenable from Settings (`ReleaseNotes`, EN/PT/ES).
- MdSuite engineering setup: `.claude/` orchestrator (`/feature`, `/fix`, `/refactor` and their five agents), `CLAUDE.md`,
  `./gradlew verify` gate, `app.version` as the single version source with a generated `AppVersion`, release signing from
  `mdcalendar.*` Gradle properties.
- 58 unit tests (codecs, `.ics` parser, date helpers, strings, release notes, the three ViewModels).

### Changed
- Package and application id: `com.mdcalendar` → `com.adamfoerster.mdcalendar` (installs next to, not over, 0.1.0 builds).
- Architecture: `core/domain`, `core/data`, `core/i18n`, `feature/*` with MVI (`State`/`Action`/`UiEvent`, `Root` + `Screen`) and Koin,
  replacing the shared mutable `CalendarState`. "Today" is injected.
- Release signing no longer reads `keystore.properties`.

### Fixed
- Events did not appear in the month/week/day views after saving or importing (the view read a `StateFlow` value without observing it).
- Editing or deleting an existing event never found its file, because the id was read from the wrong side of the `__` in the file name
  (editing created a duplicate, deleting did nothing).
- Every event loaded from disk got its `- Início: …` line as its description.
- New files no longer end in `.md.md` (the name is checked after creation and renamed if the provider added an extension).
- An all-day event ending on the last day of a month got the wrong end date; the `kotlinx-datetime` 0.7 / `ExperimentalTime` build errors.
- A second event with the same file name no longer ends up as `name.md~1` (invisible to the app): the suffix goes before `.md`.
- Project builds: Compose Multiplatform 1.8.3 does not exist; versions aligned with the rest of MdSuite (AGP 8.13.0, Kotlin 2.2.20, Compose 1.9.0).

## [0.1.0] - 2026-12-15

### Added
- Initial calendar (month, week, day), event editor, Markdown storage in a chosen or default folder, `.ics` import.
