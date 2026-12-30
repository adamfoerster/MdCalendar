# MdCalendar

A calendar whose events are plain **Markdown files** you own. Part of the MdSuite family (MdHabits, MdBible, MdPrayer, MdMoney).

- Month, week and day views; create, edit and delete events.
- Recurring events (daily, weekly, monthly, yearly), with changes to one date, that date and the following ones, or the whole series.
- The app keeps a disposable cache and a small queue of edits not yet written, both outside your folder; the files are the truth.
- One event = one `.md` file in a folder you choose (or an app-private default), so Obsidian, Syncthing and `git` just work.
- Import `.ics` calendars (Google, Proton, Apple…).
- English, Portuguese and Spanish.

## Event file format

Vault format 2 (1.0.0): YAML frontmatter, shown by Obsidian as properties.

```markdown
---
start: 2026-12-15T09:00
end: 2026-12-15T10:30
location: "Room 1"
category: work
---
# Dentist

Bring the x-rays.
```

| key | meaning |
|---|---|
| `start` | `YYYY-MM-DDTHH:mm`, or `YYYY-MM-DD` for an all-day event |
| `end` | `YYYY-MM-DDTHH:mm`; for all-day events the inclusive last day, only when it spans several days |
| `allDay` | `true` for all-day events |
| `location` | optional, a quoted string |
| `category` | optional: `work`, `family`, `study` or `personal` |
| `rrule` | optional: the repeat rule (RFC 5545), such as `FREQ=WEEKLY;BYDAY=MO,WE` or `FREQ=MONTHLY;BYDAY=1SU` |
| `exdate` | optional: dates of the series that do not happen, such as `[2026-12-25, 2027-01-01]` |

Other keys are kept as they are. Old notes (`- Início:` / `- Fim:` bullets, 0.4.0 and older) are still read and are rewritten in
the new form when saved. **Versions up to 0.4.0 cannot read format 2 notes**, so update every device that shares the folder.

File name: `<yyyy-MM-dd>_<slug>__<id>.md`. A note that cannot be read is skipped, never fatal.

Folders: a note goes to the month of its start (`202612/`), and a note with `rrule` goes to `recurring/`. Only those folders
are read, one level deep: **notes in the root of the folder are not read**, and nothing is migrated. Versions up to 1.7.1 do
not see these folders. A rule the app cannot expand is kept as it is and only its first date shows. An occurrence changed
alone is a note of its own, with `recurrence-id`.

## Build

Requires JDK 21 (Gradle toolchain) and the Android SDK (`local.properties` with `sdk.dir`).

```
./gradlew :androidApp:installDebug   # run on a device/emulator
./gradlew verify                     # tests + version/changelog agreement + build
```

See [CLAUDE.md](./CLAUDE.md) for the architecture and the contribution workflow, and [CHANGELOG.md](./CHANGELOG.md) for releases.

## macOS

`./gradlew :desktopApp:macosDmg` (on a Mac) builds `desktopApp/build/macos/MdCalendar-<version>.dmg`.
Packaging needs a JDK that is not Homebrew's (for example Temurin 17) in `JAVA_HOME`.
The app is not signed with a Developer ID or notarized, so on the first launch macOS blocks it: allow it in
System Settings > Privacy & Security > Open Anyway.

## Windows

`./gradlew :desktopApp:run` opens the desktop app. `./gradlew :desktopApp:windowsMsi` builds
`desktopApp/build/windows/MdCalendar-<version>.msi`, an installer that installs for the current user only
(`%LOCALAPPDATA%\MdCalendar`, no administrator rights). It needs the [WiX Toolset 3](https://wixtoolset.org/) on `PATH`.
