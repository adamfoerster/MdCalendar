# CLAUDE.md

Guidance for AI agents (and humans) working in this repository. Read this fully before making changes.
MdCalendar is part of **MdSuite** (MdHabits, MdBible, MdPrayer, MdMoney, MdCalendar): the shared engineering
standard is `.claude/mdsuite/MDSUITE.md`, the pipeline is `.claude/mdsuite/PIPELINE.md`, and what is specific to this app is
`.claude/mdsuite/PROJECT.md` (including its convergence backlog). When this file and MDSUITE.md disagree, this file wins.

## What this project is

MdCalendar is an Android calendar (month / week / day) whose events are **Markdown files** in a folder the user picks
(Storage Access Framework), or in an app-private default folder. One event = one `.md` file, readable and editable
in Obsidian. `.ics` files can be imported. The UI is available in English, Portuguese and Spanish.

## Project structure

```
MdCalendar/
├── androidApp/                  Android entry point (MdCalendarApplication starts Koin, MainActivity)
├── desktopApp/                  Desktop entry point (Windows MSI)
├── shared/                      Everything testable, and the Compose UI
│   └── src/
│       ├── commonMain/kotlin/com/adamfoerster/mdcalendar/
│       │   ├── core/domain/     CalendarEvent, CalendarRepository, AppSettings, Today, datetime/ — imports nothing outside Kotlin/kotlinx
│       │   ├── core/data/markdown/   MarkdownCodec (event ⇄ .md), IcsParser (.ics → events)
│       │   ├── core/data/storage/    MarkdownCalendarRepository (cache + outbox over the `VaultFiles` port), VaultOutbox, VaultWriter
│       │   ├── core/designsystem/    tokens (MdTheme), components/, MdIcons, Theme.kt
│       │   ├── core/i18n/       Strings (EN/PT/ES groups), LocalStrings, Lang, DateFormats
│       │   ├── core/presentation/    ObserveAsEvents, ReleaseNotesDialog, PlatformBackHandler
│       │   ├── core/releasenotes/    ReleaseNotes (EN/PT/ES), shouldShowReleaseNotes
│       │   ├── feature/         calendar/ importics/ onboarding/ search/ settings/: State, Action, UiEvent, ViewModel, Root + Screen (features never import each other)
│       │   ├── shell/           AppViewModel, AppRoot, AppShellRoot, AppShell (phone tab bar / desktop sidebar), ShellNavigation
│       │   └── di/Modules.kt    Koin `sharedModule` + the `SystemLanguage` port
│       ├── androidMain/         SafVaultFiles, SafHelpers, SharedPrefsAppSettings, `platformModule`
│       ├── desktopMain/         DesktopVaultFiles, DesktopSettingsStore
│       ├── jvmShared/           java.io code of both: FileTree, FileCacheStore, FileOutboxStore
│       ├── commonTest/          kotlin.test + coroutines-test
│       └── desktopTest/         Compose UI and screenshot tests
├── gradle.properties            `app.version` — the one place the version lives
├── gradle/libs.versions.toml    Version catalog
├── CHANGELOG.md                 Keep a Changelog, newest first
└── .claude/                     MdSuite orchestrator: agents/, commands/, mdsuite/ (work/ is git-ignored)
```

### Architecture conventions

- **Layering:** `feature` → `core/domain` ← `core/data`. `core/domain` imports nothing outside Kotlin/kotlinx.
  Composition root: `MdCalendarApplication` + `di/Modules.kt`. Register every ViewModel/repository there.
- **MVI:** each stateful screen is a `*Root` (Koin ViewModel, pickers, snackbar) + `*Screen` (takes `state` + `onAction`,
  knows no ViewModel or Koin). ViewModels expose `state: StateFlow`, `events: Flow` (a `Channel`) and `onAction(...)`;
  they never read `Strings` (events carry data; the Root turns them into text) and never call `Clock.System` (inject `Today`).
  The model is called `CalendarEvent`, so one-off UI events are `CalendarUiEvent`.
- **i18n:** every user-facing string goes through `core/i18n/Strings.kt` in **all three languages** (English, Portuguese,
  Spanish), grouped per feature. Never hardcode display text in a screen. `{name}` placeholders are filled with `fill`;
  `StringsTest` checks every language keeps the English placeholders. Language = the user's choice (Settings) or, if none, the system language.
- **Storage format ≠ display format:** month names, locale, etc. never reach a `.md` file.
- **Data principles** (MDSUITE.md §1): the Markdown folder is the source of truth; reading is lenient (a note that cannot be
  decoded is skipped, never fatal); writing is canonical. `MarkdownCodec.idFromFile` is the only place that knows the
  `<date>_<slug>__<id>.md` file name layout.
- **Three layers** (`MarkdownCalendarRepository`): the files are the truth; the **cache** (`vault-cache.json`) holds only text read
  from or confirmed written to a file and may be dropped at any time; the **outbox** (`outbox/<seq>.json`) holds edits not yet
  on disk. What is shown is cache + outbox. **Never drop `outbox/`, and a change to the `OutboxRow` format needs a migration.**
  Both live outside the vault (Android `noBackupFilesDir`, desktop beside `settings.properties`).
- `saveEvent` / `deleteEvent` returning means **accepted**, not on disk; they throw (`SaveFailed` / `DeleteFailed`) only when the
  edit cannot be queued. A folder that refuses a write keeps the row, shows the strip and retries.
- `setFolder` writes the queue to the current folder first and returns `FolderChange.Blocked` while it is refused.
- **Vault format 2** (1.0.0): a note is YAML frontmatter (`start`, `end`, `allDay`, `location`, `category`, and `uid` on imported notes) + `# Title` + description.
  Unknown keys are preserved verbatim (`CalendarEvent.extraFrontmatter`). The `- Início:` bullet format is legacy, read-only.
- Event files are matched to events by **id** (`idFromFile`), never by `endsWith`.
- **Vault layout** (`VaultLayout`): a note lives in the month of its start (`202612/`), a series (`rrule`) in `recurring/`.
  Only those folders are read, one level deep; the root is not. An id used in several folders stays with the first folder in
  name order (the others are `<folder>-<id>`), and saving such a note gives it a new id.
- **Recurrence:** occurrences are computed for display (`core/domain/Occurrences.kt`) and never saved; a copy with
  `occurrence != null` is rejected by `saveEvent`. Changes to a series go through `SeriesEdits`.

## Commits

Never commit, stage, push or offer to — the owner reviews and commits by hand. Leave the tree ready (tests green,
changelog, in-app release notes, version updated) and finish with a suggested Conventional Commit message
(`feat:`, `fix:`, `refactor:`, `build:` …). (The very first commit was made at the owner's explicit request, once.)

## Required workflow for every change

Use `/feature`, `/fix` or `/refactor` (the MdSuite pipeline), or do the same steps by hand, in order:

1. **Tests first.** Add or update tests in `shared/src/commonTest`; see them fail for the right reason.
2. **Make them pass:** `./gradlew :shared:testDebugUnitTest`. Never mark work complete with failing or skipped tests.
3. **Update `CHANGELOG.md`.** A change that bumps the version gets `## [X.Y.Z] - YYYY-MM-DD` directly under
   `## [Unreleased]` (absorbing what waited there), with `### Added` / `### Changed` / `### Fixed`. No bump → under `[Unreleased]`.
4. **Add the in-app release notes** for the version in `ReleaseNotes.all` (newest first), in EN/PT/ES, written for users:
   only new features and fixes, no implementation detail. **Every new version needs an entry** (a version without one shows no popup).
5. **Bump `app.version`** in `gradle.properties`. Nothing else holds the version.
6. **Run `./gradlew verify`** — the gate (tests, version/CHANGELOG/release-notes agreement, signing hygiene, app compiles).

### Versioning

[Semantic Versioning](https://semver.org/), judged from the user's point of view: **PATCH** = bug fix; **MINOR** = new
backward-compatible feature; **MAJOR** = breaking change / a vault-format break / milestone. Pure refactors do not bump.
`versionCode = MAJOR*10000 + MINOR*100 + PATCH` (0.2.0 → 200).

## Build & run reference

| Task | Command |
| --- | --- |
| Android app (debug) | `./gradlew :androidApp:assembleDebug` |
| Install on a device/emulator | `./gradlew :androidApp:installDebug` |
| Unit tests | `./gradlew :shared:testDebugUnitTest` |
| Full gate | `./gradlew verify` |
| Render screenshots | `./gradlew :shared:desktopTest --tests "*ScreenshotTest*" --rerun -PscreensDir=<dir>` |
| Windows installer (.msi, per-user) | `./gradlew :desktopApp:windowsMsi` |
| Run the desktop app | `./gradlew :desktopApp:run` |
| Signed Android release | `./gradlew :androidApp:bundleRelease :androidApp:assembleRelease` (needs `mdcalendar.*` properties in `~/.gradle/gradle.properties`; unsigned otherwise) |

`local.properties` (with `sdk.dir`) is per machine and git-ignored. The Gradle wrapper is committed.

## Notes & gotchas

- All-day events store `end` as the inclusive last day in the file; the domain keeps `end` exclusive (last day + 1 at 00:00).
- `kotlinx-datetime` 0.7: `Instant`/`Clock` live in `kotlin.time` and are still experimental — both modules opt in to `kotlin.time.ExperimentalTime`.
  Date arithmetic helpers (`plusDays`, `plusMonths`, …) are in `core/domain/datetime/DateExt.kt`.
- Files are created with a generic MIME type (`application/octet-stream`): with `text/markdown` some providers append a second
  `.md`. Notes written by 0.1.0 may end in `.md.md`; `idFromFile` accepts both.
- The SAF tree permission is persisted in `SafHelpers.takePersistablePermission`; if the tree is gone at launch the repository
  falls back to the default folder **only with an empty queue**. A folder that vanishes later is a failing write.
- `.ics` import is previewed (`planIcsImport`, pure) and matched by the `uid` frontmatter key or by title + start. `RRULE`, `EXDATE` and `RECURRENCE-ID` are read;
  `RDATE` is ignored, rules the app cannot expand are only kept in the note, and `TZID` times are read as device-local (backlog G7).
- The Compose UI lives in `shared/commonMain`; platform differences are `expect`/`actual` (`rememberFolderPicker`, `rememberIcsPicker`)
  or per-target implementations of the ports (`SafVaultFiles` over SAF, `DesktopVaultFiles` over `java.io.File`).
  iOS does not exist yet.
- Search filters the events `CalendarViewModel` already loaded (the shell feeds `SearchViewModel`); it never reads the vault itself.
- Current time of day comes from the `CurrentTime` port (`CalendarState.now`, refreshed by `CalendarAction.Tick` every minute from the shell); never read `Clock.System` in screens or ViewModels.
- Windows: `./gradlew :desktopApp:windowsMsi` → `desktopApp/build/windows/MdCalendar-<version>.msi`, per-user install (no admin).
  `jpackage` needs the WiX Toolset 3 on `PATH`. The `upgradeUuid` in `desktopApp/build.gradle.kts` must never change.
- Design tokens (`MdTheme.colors/type/spacing/radii/borders/categories`, `MdShellDimens`) are the only colours and dp values allowed in screens; no raw hex.
- Screens are checked by rendering them offscreen to PNGs (`:shared:desktopTest`, `*ScreenshotTest`); fonts (Newsreader, IBM Plex, SIL OFL) are compose resources.
