# MdCalendar — project adapter for the MdSuite pipeline

| Key | Value |
|---|---|
| App name | MdCalendar |
| Package | `com.adamfoerster.mdcalendar` (application id too) |
| Modules | `:shared` (domain, data, i18n, ViewModels, Compose UI; `android` + `desktop` targets), `:androidApp` (Activity + Koin start-up), `:desktopApp` (Windows window + MSI). No `iosApp/` yet (see backlog) |
| Source sets | `shared/src/commonMain`, `androidMain`, `commonTest` (runs as Android host unit tests) |
| Tests (fast) | `./gradlew :shared:testDebugUnitTest` |
| **Gate** | `./gradlew verify` = `verifyVersion` (`app.version` = newest CHANGELOG heading = newest `ReleaseNotes` entry) + `verifySigning` + `:shared:testDebugUnitTest` + `:androidApp:assembleDebug` |
| iOS checks | none — there is no iOS target yet |
| Version lives in | `app.version` in `gradle.properties` only. Android `versionName`/`versionCode` (`MAJOR*10000 + MINOR*100 + PATCH`) and the generated `AppVersion` derive from it |
| CHANGELOG style | Keep a Changelog: `## [Unreleased]`, then `## [X.Y.Z] - YYYY-MM-DD` + `### Added/Changed/Fixed`, newest first |
| In-app release notes | `shared/src/commonMain/kotlin/com/adamfoerster/mdcalendar/core/releasenotes/ReleaseNotes.kt` (`ReleaseNotes.all`, newest first, EN/PT/ES); the popup is `ReleaseNotesDialog` in `androidApp/.../core/presentation` |
| Strings | `core/i18n/Strings.kt` — per-feature groups (`strings.<group>.<key>`), three languages, `{name}` placeholders filled with `String.fill` |
| Cache / writes | `MarkdownCalendarRepository`: disposable `vault-cache.json` + write-behind `outbox/` (never dropped) over the `VaultFiles` port; `flush()` on background and window close |
| Test fakes | `FakeCalendarRepository`, `FakeSettings` (`commonTest/.../feature/Fakes.kt`); `FakeVaultFiles`, `MemoryCacheStore`, `MemoryOutboxStore`, `Disk` (`commonTest/.../core/data/storage`); ViewModels run on `Dispatchers.setMain(UnconfinedTestDispatcher())` |
| Presentation pattern | MVI: `*State`/`*Action`/`*UiEvent`, `*Root` (holds the ViewModel, pickers, snackbar) + `*Screen` (state + `onAction`). Koin `viewModel { }` in `di/Modules.kt`; platform bindings in `shared/androidMain/.../di/PlatformModule.kt` |
| Android release | `./gradlew :androidApp:bundleRelease :androidApp:assembleRelease` → `androidApp/build/outputs/` |
| Signing prefix | `mdcalendar` — `androidApp` signs release from `mdcalendar.keystore*` / `mdcalendar.key.*` in `~/.gradle/gradle.properties`; unsigned (UNSIGNED warning) when absent |
| Screenshots | `./gradlew :shared:desktopTest --tests "*ShellScreenshotTest*" --rerun -PscreensDir=<dir>` |
| Windows installer | `:desktopApp:windowsMsi` → `.msi` (per-user, WiX 3 required); no .exe yet |
| macOS installer | `:desktopApp:macosDmg` → `.dmg` (macOS only; needs a non-Homebrew JDK 17 in `JAVA_HOME`; unsigned) |
| Site page | `../obsidian/90. Assets/reinoeterno.online/MdCalendar - novidades.md` (create on the first release) |

## Convergence backlog (gaps vs MDSUITE.md) — fix with `/refactor G<n>`
- [x] **G1** (done in 0.3.0) Compose UI lives in `:androidApp`; move screens, `ObserveAsEvents` and the theme into shared `commonMain` (Compose Multiplatform) so desktop/iOS can reuse them.
- [~] **G2** Windows done in 0.3.0 (`desktopApp`, `windowsMsi`, Swing pickers). macOS `.dmg` added (unsigned). Still missing: an `.exe` installer, a Windows step in the publisher agent.
- [ ] **G3** No `iosApp/` → add the Xcode shell, `MARKETING_VERSION`/`CURRENT_PROJECT_VERSION`, and have `verifyVersion` check them.
- [x] **G4** Files are read/written through Android `DocumentFile`; replace with a `VaultFileSystem` interface (okio on desktop/iOS, SAF on Android) + `FakeFileSystem` tests. Repository tests do not exist yet (only the codecs and ViewModels are covered). Done in 1.9.0 (`VaultFiles`, java.io rather than okio).
- [x] **G5** No cache, write-behind queue, `flush()` or `VaultWatcher`: every refresh re-reads every file and external edits (Syncthing/Obsidian) are only seen on the next refresh. Add stamp-based change detection (mtime *differs*) and ignore `*.sync-conflict-*.md`. Done in 1.9.0 (cache, outbox, `flush()`, 30 s check; no OS watcher).
- [x] **G6** Event notes have no YAML frontmatter, so unknown keys/prose cannot round-trip (MDSUITE §1.4). Move `Início/Fim/Local` to frontmatter, keep the old bullet format readable, add a round-trip test with an unknown key. Format change → decide MINOR vs MAJOR. Done in 1.0.0 (MAJOR, vault format 2).
- [ ] **G7** `.ics` import reads `TZID` times as device-local without converting, ignores `RDATE`, and shows only the first date of rules the app cannot expand (yearly by weekday, several monthly weekdays, hourly…). `RRULE`/`EXDATE`/`RECURRENCE-ID` done in 1.8.0.
- [x] **G8** `IcsParser.parse` runs twice on import (ViewModel pre-check + repository); return the parsed events from one call. Done in 1.6.0.
- [ ] **G9** No `LayeringTest` guarding `core/domain` → add one (domain imports only kotlin/kotlinx).
- [ ] **G10** Release is not minified (`isMinifyEnabled = false`) and has no `verifyR8Output`.
- [ ] **G11** Event ids come from `Clock.System` inside `CalendarEvent.newId()`; MDSUITE wants an injected source (a `Today`-style port) so tests are deterministic.
