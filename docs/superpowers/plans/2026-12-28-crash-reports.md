# Crash reports: implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task by task (one session, no sub-agents, one review at the end). Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** after a crash the next start shows a code that takes the report to a phone; a home that keeps closing offers ways on.

**Architecture:** `:core:report` writes down how each run goes, asks Android how the last one ended, counts the crashes in a row and packs a cleaned report into a link. `:feature:report` draws the code, the way-out page and the page from Settings. `app` shows them before it makes anything else. `site/report/` unpacks the link. Everything is copied from Xtra TV (`F:\Progetti\xtra-tv`, branch `report-nobody-waited-for`, read only) and adapted.

**Spec:** `docs/superpowers/specs/2026-12-28-crash-reports-design.md`

## Global constraints

- **Branch** `crash-reports`; nothing is pushed or merged without Andrian's OK. One commit per task, no AI attribution.
- **Link:** `https://andrianleah.github.io/lanternfish-launcher/report/#` and at most **1,578** digits: byte 1, then raw deflate with `words-1.txt` as its dictionary, as one decimal number.
- **Code:** at most **89** modules a side of **8** px, 4 modules of margin, panel **776**, corners **64**.
- **Report:** first line `Lanternfish Launcher <version>`; facts `TV`, `Memory`, `Screen`, `When`, `Last time`; at most 200 lines of 200 letters.
- **Checks of the repository:** values only in `*Tokens.kt`; stores as `StorageCheckTest` wants; a feature depends on core modules only; every text in 13 languages; warnings are errors.
- **End of each task that touches the app:** `.\gradlew test :app:assembleDebug lintDebug`, few workers, after a look at the free memory.
- **Emulator:** `ShieldLauncherTV`, port 5570, `-read-only`, always `-s emulator-5570`. Never the Shield.

## Review focus

1. No path leads to a start that shows neither a page nor the home: a full disk, a report that can't be read, a page that fails, words that are missing. → Tasks 1 and 3.
2. Nothing personal in a link: package names, `content://` addresses, folders, hosts. → Task 1.
3. A start after a normal end shows nothing and takes as long as before. → Tasks 1 and 6.
4. While a page shows, nothing eager of the application or the activity is made. → Task 3.
5. Counting: a crash in the screensaver, a run of 31 seconds and a normal end don't add to the crashes in a row. → Task 1.

---

### Task 1: `:core:report`

**Files:** the module with `AndroidEndings`, `AndroidReports`, `Catcher`, `CrashLog`, `ReportLinks`, `ReportText`, `Reports`, `RunNotes`, `RunWatch`, `Sentences`, `Trace`, their tests, `crash-log-11.txt`; `site/report/words/words-1.txt` (a draft until Task 5), `site/tests/reports.json`; `FakeReports` in `:core:testing`; ZXing in `libs.versions.toml`.

**Produces:** `Reports` as in Xtra TV, plus `keepsClosing: Boolean` and `homeOpened()`; `RunWatch.screen(name)`, `RunWatch.screensaver(name?)`.

- [ ] Port the tests, with samples that hide a package, a photo's address, a folder and a host; add: closed for lack of memory in front and in the background, an exit not yet in Android's list, the crash log only in the same boot, the count of crashes in a row.
- [ ] Port the code without the ways for Android 8 to 10, with the `try`/`finally` of `toShow` and its test.

### Task 2: the code in the design system

- [ ] `QrCode`, `ReportStep` and their tokens; test: the longest link drawn at 776 is read back by ZXing, at 1× and 2×.
- [ ] `ui_report` through `design/icons`, `design/tools/build_drawables.py` and `icons.vectorcraft`.

### Task 3: before the home

**Files:** `:feature:report` (`BeforeHome.kt`, `ReportPage.kt`, `KeepsClosingPage.kt`, strings in 13 languages), `app/…/di/ReportModule.kt`, `LauncherApplication.kt`, `MainActivity.kt`, `StartGate.kt`.

- [ ] `BeforeHomeTest`: nothing of the home is composed while a page shows; Continue, Back and the Home key open it; a new kind shows its code and then the way-out page; an activity made again keeps its page; a page that fails once isn't tried again.
- [ ] `MainActivityTest`: everything injected but the reports is lazy; the application asks for its settings only after the page.
- [ ] Launcher settings open without the home composed; Device settings open Android's.
- [ ] The boot's Confluenza counts as played after a page.

### Task 4: Settings and the screens' names

- [ ] The row in `SectionAbout.kt`, its value, the page over Settings, the focus back on the row; tests.
- [ ] Each screen gives its kind to `RunWatch`; `PhotoDreamService` and `ScreensaverActivity` say when they are on.

### Task 5: site, release, script

- [ ] `site/report/` (`report-v1.css`, `report-v1.js`, `unpack-v1.js`, `message-v1.js`), `site/404.html`, `build.py`, the Python tests extended to them, `site/tests/*.test.mjs` run in CI.
- [ ] Look at it at 390 and 1440 px: a crash, a problem, no report, a refused copy, an address too long.
- [ ] `release.yml` attaches `lanternfish-launcher-mapping.txt.gz`; `scripts/read-report.ps1` with its tests; `RELEASING.md`, `docs/development.md`, `design/README.md`.
- [ ] `words-1.txt` from the minified build's own reports, its hash pinned in a test.

### Task 6: on the emulator, then the review

- [ ] The minified build: `am crash` on the home, in Settings and in the screensaver; `kill -SEGV`; not answering; a home that crashes at each start, with what Android itself does; closed in the background; an update; the same crash twice. The time of a normal start, before and after.
- [ ] The link of the TV's own code opened on the built site; the script on that report.
- [ ] One review of the whole branch; its findings fixed; every check green.
- [ ] The drawing of the choice not taken is removed; the shared memory is up to date; what the work created is cleaned up.
