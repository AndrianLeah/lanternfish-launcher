# Crash reports, sent from a phone

2026-12-28. Andrian asked for the crash-report system of Cathode and Xtra TV in Lanternfish Launcher and in the icon pack. The system is approved: after a crash the next start shows a QR code whose link carries the whole report, and a page of the app's own site opens it and helps to send it. Its design, with the ways not taken, is in `docs/superpowers/specs/2026-12-27-crash-reports-design.md` of the Xtra TV repository. This document says only what differs in a launcher.

Drawings: page "Screens" of `design/lanternfish-launcher.figcraft`, the last two rows; the site's page is in `design/landing.figcraft`, page "Screens".

Approved by Andrian with the drawings, 2026-12-28 ("Approvo tutto").

## Goals

1. After a crash, whoever has a phone sends what is needed in a minute.
2. A crash never takes the TV's home away. Whatever fails, reports included, the remote always leads somewhere.
3. A report never says anything of whoever uses the TV.

## After a crash

- **The code comes before anything else of the launcher is made:** settings, catalog, updates, navigation and the 4K layer wait. It is drawn in the plain 1080p window, since the layer itself may be what crashed.
- **Continue, Back and the Home key all open the home.** The Home key matters most: on this screen it is what people press.
- **Once for each kind of crash in a version,** as in the other two apps. The last crash stays in Settings.
- **At most one second** goes to looking for a report, on the start's own still picture, so nothing flashes. A start with nothing to show looks for nothing.
- **Confluenza doesn't play after a code:** the home opens with its quick start, and that boot's play counts as used.

## A home that keeps closing

Android starts the home again at once, so a home that crashes as it opens would repeat for ever, and the code alone doesn't help: it shows once.

- The launcher keeps count of the crashes in a row that came **within 30 seconds of opening the home**, which begins before any part of it is made. A run that lasts longer, or ends well, clears the count; one that hangs hasn't lasted, however late Android closes it.
- With less than 1 MB free on the disk nothing can be written down, and that alone may be what closes the home. The count is then Android's: the crashes since the TV started that came within 30 seconds of the one before.
- **After two in a row, "Lanternfish Launcher keeps closing" comes in place of the home**, with three ways on: Try again; Launcher settings, which open without the home behind them, so a style or a background can be changed and an update installed; Device settings, which are Android's own and need nothing of the launcher.
- A kind of crash not seen before shows its code first, then this page.
- If this page or the code's fails too, before or after it showed, the next start goes to the home: neither may become a loop of its own. On a full disk that can't be remembered, and the way out matters more.
- **Android itself does nothing about it.** On Android 11 a home that crashed seven times in half a minute was started again each time, 20 to 90 ms later. At each crash Android clears its choice as the home and gives it back at once, as the only one there is. Where the TV's stock launcher is enabled it is the home whatever was chosen (its priority is 2), so there a crash leads to that one, and the code waits for the launcher to be opened.

## What counts as a crash

minSdk is 30, so Android's list of how each process ended is always there, and the ways for Android 8 to 10 are left out.

| How it ended | Shown |
|---|---|
| An error in Kotlin or Java, on any screen or in the background | yes, without its lines where they couldn't be written down |
| An error in native code, with the launcher on the screen | yes |
| It stopped answering, on the screen | yes |
| Closed for lack of memory, in front of whoever watches | yes |
| Closed for lack of memory in the background | no: for a home it is normal, and happens at each long video |
| An update, a forced stop, the TV unplugged | no |

- **The screensaver runs in the same process,** and Android's activity callbacks don't see it, so it says itself when it is on. A crash there counts and is named; it doesn't add to the home's count.
- **Only the launcher's own activity shows the code,** never the screensaver nor "Start now".
- Android's crash log is read only for a native crash of the same boot, so a start after the TV was unplugged takes no longer.

## The report

    Lanternfish Launcher 0.6.0
    TV: NVIDIA SHIELD Android TV, Android 11, 64-bit
    Memory: 214 MB free of 2.9 GB
    Screen: Home, Blocks with Aurora, 42 min after the start
    When: 27 Dec 2026, 21:14

    java.lang.IllegalStateException
    at t4.b0.k:214
    …

- **A screen is named by its kind,** from a closed list: the home with its style and background, All apps, Add to home, a section of Settings, the screensaver with its style, the report. Style and background are the launcher's own names, and say where the drawing code was.
- **Never in it:** an installed app or any other package, a photo, a folder, a network, an address, anything typed. An error's message is dropped unless it is one of the sentences about code alone, each with its exact shape; Android's messages here often name a package or a `content://` address.
- **The address is longer than Xtra TV's,** so a code of 89 modules holds 1,578 digits, not 1,609 (measured with ZXing 3.6.0).

## On the TV

- **"Report a problem"** is the fourth row of Settings › About, after "Check for updates automatically", with the last crash as its value. It opens the same page as after a crash, with Done; Done and Back return to the row.
- **The panel** is 776 px with corners of 64, not 96: at 96 the arc comes within 6 px of the code's corners, and on black a camera needs that white.
- The page uses the colours of the About section, at both places. A new icon, `ui_report`.
- The texts are in the launcher's 13 languages; the report is in English.

## The page on the site

`https://andrianleah.github.io/lanternfish-launcher/report/`, on the site's own tokens, in the launcher's coral of About. In English, as the rest of the site. A `404.html`, which the site doesn't have yet, mends the links that apps rewrite as `%23`.

## Where it differs from Xtra TV

| | Xtra TV | Lanternfish Launcher |
|---|---|---|
| Leaving the code | Continue, Back | Continue, Back, the Home key |
| Crashes at each start | not handled | a page with three ways on |
| Android versions | 8 and later, two ways of knowing | 11 and later, one |
| Closed for lack of memory | counts on screen | counts only when Android says it was in front |
| Outside the activity | nothing | the screensaver |
| Where the code is drawn | the app's window | after a crash the plain window; from Settings the 4K layer, on whole pixels |
| The site | 15 languages | English |

## Checks

- Tests first: hidden package names, photo addresses, folders and hosts in errors of every shape; nothing else of the launcher made while the code shows; the Home key; the count of crashes in a row; the longest report within 89 modules.
- On `ShieldLauncherTV`, the minified build: a Kotlin crash, a native one, one in the screensaver, a home that crashes at each start as its parts are made or drawn, or hangs, and the way out of it, on a full disk too; an endless recursion, not answering, closed in the background, an update, a forced stop, the TV started again. A normal start takes what it took before: the home is ready in about 400 ms. After a run that ended on the screen it takes some 40 ms more, to ask Android why.
- Android keeps its list of endings in memory and writes it down now and then: right after the TV is started again it may be empty, and that run ended for no known reason.
- On the Shield, only with Andrian: the code read from the sofa.

## Decided with the drawings

1. The page of a home that keeps closing is A, rows that say what each choice does; B was plain buttons.
2. No Confluenza after a code: whoever has just seen a crash wants the home. The other way was to play it after Continue.
3. The site's page is in English like the rest of the site, not in the launcher's 13 languages.
