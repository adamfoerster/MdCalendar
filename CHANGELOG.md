# Changelog

All notable changes to MdCalendar. Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/);
versioning: [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Changed
- `gradle.properties` no longer pins a Windows JDK path; a machine that needs one sets `org.gradle.java.home` in `~/.gradle/gradle.properties`.

## [1.9.0] - 2026-12-29

### Added
- Permanent, disposable cache of the vault: the app opens with its events at once, and only notes whose size or modified time differs are read again.
- Write queue: saving and deleting return once the edit is stored in a private outbox; the file is written after a 1 s pause, with retries (2 s doubling to 30 s), a status strip while the folder refuses, and the waiting count in Settings.
- The folder is checked every 30 s while the app is on screen, so changes from Obsidian or a sync app appear by themselves.
- Conflict copies: a note changed outside while an edit was waiting is kept as `<name> (conflict <date>).md`.
- Progress while events are read, while a `.ics` file is opened and imported, and while many changes are written.
- macOS installer: `./gradlew :desktopApp:macosDmg` builds `MdCalendar-<version>.dmg` (unsigned).

### Changed
- Files are written after a save returns, not before.
- Android reads the folder with one query per folder instead of several per file.
- `*.sync-conflict-*` files are ignored.
- A chosen folder that vanishes while the app is open, or with changes waiting, is reported instead of being swapped for the app's own folder.
- The folder cannot be changed while the current one refuses changes.

### Fixed
- Android: access to the chosen folder is kept after the app is closed (an invalid permission flag made it fail silently); a folder whose access cannot be kept is refused with a message. After updating, a folder that was already forgotten must be chosen again.

## [1.8.0] - 2026-12-21

### Added
- Recurring events: daily, weekly (chosen weekdays), monthly (by day or by weekday, such as the first Sunday) and yearly, every N, ending never, on a date or after N times; edit or delete one occurrence, that one and the following, or the whole series. Stored as `rrule` / `exdate` in `recurring/`. `.ics` import reads `RRULE`, `EXDATE` and `RECURRENCE-ID`.

### Changed
- Event notes are saved in a folder per start month (`202612/`). Notes in the vault root are no longer read and there is no migration; versions <= 1.7.1 do not see the new folders.

## [1.7.1] - 2026-12-21

### Changed
- New app icon. Android uses an adaptive icon (light, dark in night mode where the launcher follows it, and a themed monochrome layer) without the thin outer frame, which launcher masks would cut. The Windows installer and the desktop window use the light version.

## [1.7.0] - 2026-12-17

### Added
- Search (m8/d7): a search field over every event in the vault (title, place, note and calendar; ignores case and accents) with Upcoming/Past groups, a calendar filter with counts, highlighted matches and a note/place excerpt. Tapping a result opens the event (phone: the event page, Back returns to the results; desktop: the Day view with the panel). Desktop: `/` opens search, and ↑/↓/Enter/Esc work in the results. Search filters the events the calendar already loaded; it never reads the vault itself.

### Changed
- The search modal no longer has a title row; `MdModal` is built on a new `MdModalFrame`. The "coming soon" search strings are removed.

## [1.6.0] - 2026-12-17

### Added
- Import .ics screen from the design handoff (m7/d6). After you pick a file, a preview shows its name, size and number of events, the first events and the notes that will be created. You choose the target calendar (as in the file, none, or one of the four) and what to do with events that already exist: skip, update or create a copy. Duplicates are recognised by the `.ics` UID (stored as `uid` in the note's frontmatter) or by title and start.

### Changed
- Importing no longer starts as soon as a file is picked. New imported notes carry a `uid` frontmatter key (additive; older versions keep it). Onboarding's import is unchanged apart from UID matching. `IcsParser` runs once per import (backlog G8).

### Fixed
- A failure while importing no longer crashes the app, and a partial failure says how many events could not be saved. Files starting with a byte-order mark import correctly. Cancelling during an import no longer counts as a failed event.

## [1.5.0] - 2026-12-16

### Added
- Event editor from the design handoff (m6/d5): a full-screen page on the phone and a modal on the desktop, with title, all-day switch, start/end date and time, calendar (category), location and description. Dates are picked from a month grid that starts on the configured first weekday; times are typed (14:30, 1430, 14h30). Closing with unsaved changes asks first; Back closes the date picker first. A new event opens its day after saving.

### Changed
- The old editor dialog is gone. The phone editor has no Delete (it is on the Event page); the desktop editor keeps Delete for existing events. Description is plain text.

### Fixed
- Saving twice quickly no longer creates two notes.
- A failure while reading the folder after a save no longer crashes the app; a message is shown.
- Saving an event now writes the new note before removing the old one, so a failed write no longer loses the event.

## [1.4.1] - 2026-12-16

### Fixed
- In dark mode on Android, the status- and navigation-bar icons stay dark on the app's light background (they were white and unreadable).
- With 3-button navigation, the New event button no longer covers the Search tab; it now always sits above the tab bar.

## [1.4.0] - 2026-12-16

### Added
- Day and Event screens from the design handoff (m4/m5/d4). Phone: the day's all-day events and an hourly timeline with the current-time line; previous/next day. Tapping an event opens a full-screen Event page (when, where, description, the note's file name and frontmatter) with Edit and Delete; Back returns to where you were. Desktop: the day timeline with the selected event in a side panel; clicking an event in Month or Week opens it there.

### Changed
- Tapping an event no longer opens the editor directly; Edit is on the Event page. Deleting asks for confirmation (also from the editor).

### Fixed
- A failure while deleting an event no longer crashes the app; a message is shown and the event stays.
- On the phone, the Month, Week and Day headers (and the Event page) no longer sit under the status bar, and the Event page buttons clear the navigation bar.

## [1.3.0] - 2026-12-16

### Added
- Week screen from the design handoff (m3/d3). Phone: a strip of the week's days with category dots and an agenda of all seven days; the title shows the date range and the week number. Desktop: a time grid with an all-day row, events placed by hour and side by side when they overlap, a red line at the current time, and the whole week highlighted in the sidebar mini calendar. Previous/next move a week at a time; the week starts on Sunday.

### Changed
- `CalendarViewModel` takes a `CurrentTime` port; `CalendarState.now` is refreshed every minute (which also rolls `today` over at midnight).

## [1.2.0] - 2026-12-16

### Added
- Month screen from the design handoff (m2/d2). On the phone: a grid with category dots, today and the selected day highlighted, and the selected day's agenda below. On desktop: a month board with event pills and "+N more", and a sidebar with a mini calendar and event counts per category. Weeks start on Sunday.

### Fixed
- All-day events (and events ending at midnight) no longer also show on the following day in the Month, Week and Day views.

## [1.1.1] - 2026-12-16

### Fixed
- Welcome screen: the folder option cards are dimmed and a "counting notes" text shows while the chosen folder is read, so a tap during a slow count no longer seems ignored.
- An error thrown while choosing a folder (`setFolder`) no longer crashes the app; step 1 stays and shows an error message.

## [1.1.0] - 2026-12-15

### Added
- New two-step welcome: choose a folder on your device (with a count of its Markdown notes) or the app's own folder, then optionally import an .ics file. It shows how each event is saved (the real `<date>_<slug>__<id>.md` file layout), as a phone layout and a desktop split layout.

### Changed
- The folder picker on desktop shows the folder path relative to your home folder.

## [1.0.0] - 2026-12-15

### Changed
- **Breaking (vault format 2):** event notes now keep their data in YAML frontmatter (`start`, `end`, `allDay`, `location`, `category`) instead of the `- Início` / `- Fim` / `- Dia inteiro` / `- Local` bullets. 1.0.0 still reads every old note and rewrites a note in the new form only when it is saved (no bulk migration). Versions <= 0.4.0 cannot read notes written by 1.0.0 (they skip them), and if an older app re-saves a note it drops data it does not know, so update every device that shares the folder.
- All-day events store `start` as a date and `end` as the inclusive last day (only when it spans several days).
- `versionCode` is now 10000 (MAJOR * 10000).

### Added
- Event categories: Work, Family, Study, Personal (frontmatter key `category: work|family|study|personal`; Portuguese/Spanish names are accepted on read). An event with none is uncategorised.
- Unknown frontmatter keys and prose are preserved verbatim when a note is edited and saved (closes backlog G6).
- `.ics` import maps `CATEGORIES` to a category; labels that match none are written into the note unchanged as `category: "<label>"` (or a list).
- Category chips in the event editor.

## [0.4.0] - 2026-12-15

### Added
- Design system from the design handoff: colour, category, type (Newsreader / IBM Plex, SIL OFL, bundled), spacing and shape tokens
  (`MdTheme`); shared components (`MdButton`, `MdIconButton`, `MdSegmented`, `MdSearchTrigger`, `MdTabBar`, `MdModal`, `MdPlaceholder`, `MdIcons`).
- App shell chosen by window size: a phone tab bar (Month / Week / Day / Search) with a "New event" button, and a desktop sidebar + toolbar
  (search field, Day / Week / Month switch, Import .ics, vault footer).
- Search placeholder ("coming soon") as a tab page on phone and a modal on desktop.
- Offscreen screenshot renderer in `:shared:desktopTest` (`ShellScreenshotTest`; `-PscreensDir=` redirects the PNGs).

### Changed
- New light-only palette; the view selector is replaced by the tab bar / segmented control.
- Settings, pickers and the snackbar moved from `CalendarRoot` (removed) to `shell/AppShellRoot`; navigation state (search, settings, Back) lives in `AppViewModel`.
- `feature/calendar` no longer imports `feature/settings`.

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
