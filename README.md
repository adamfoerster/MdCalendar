# MdCalendar

A calendar whose events are plain **Markdown files** you own. Part of the MdSuite family (MdHabits, MdBible, MdPrayer, MdMoney).

- Month, week and day views; create, edit and delete events.
- One event = one `.md` file in a folder you choose (or an app-private default), so Obsidian, Syncthing and `git` just work.
- Import `.ics` calendars (Google, Proton, Apple…).
- English, Portuguese and Spanish.

## Event file format

```markdown
# Dentist

- Início: 2026-12-15 09:00
- Fim: 2026-12-15 10:30
- Local: Room 1

Bring the x-rays.
```

File name: `<yyyy-MM-dd>_<slug>__<id>.md`. A note that cannot be read is skipped, never fatal.

## Build

Requires JDK 21 (Gradle toolchain) and the Android SDK (`local.properties` with `sdk.dir`).

```
./gradlew :androidApp:installDebug   # run on a device/emulator
./gradlew verify                     # tests + version/changelog agreement + build
```

See [CLAUDE.md](./CLAUDE.md) for the architecture and the contribution workflow, and [CHANGELOG.md](./CHANGELOG.md) for releases.

## Windows

`./gradlew :desktopApp:run` opens the desktop app. `./gradlew :desktopApp:windowsMsi` builds
`desktopApp/build/windows/MdCalendar-<version>.msi`, an installer that installs for the current user only
(`%LOCALAPPDATA%\MdCalendar`, no administrator rights). It needs the [WiX Toolset 3](https://wixtoolset.org/) on `PATH`.
