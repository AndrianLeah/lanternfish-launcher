<p align="center">
  <img src="site/assets/lanternfish-v1.svg" width="72" height="72" alt="">
</p>

<h1 align="center">Lanternfish Launcher</h1>

<p align="center"><strong>Your apps. Your home.</strong><br>An open-source Android TV launcher built for OLED and the remote.</p>

<p align="center">
  <a href="https://andrianleah.github.io/lanternfish-launcher/">Explore the launcher</a> ·
  <a href="https://github.com/AndrianLeah/lanternfish-launcher/releases/latest/download/lanternfish-launcher.apk">Download APK</a> ·
  <a href="https://andrianleah.github.io/lanternfish-icon-pack/">Browse the icon pack</a>
</p>

![Lanternfish home with Spotify on stage: its name and a large green shape fill the screen, over a dock of apps](docs/images/stage-spotify.webp)

## Make it yours

- **Start with an empty home.** Add only the apps you want, and choose how they look: one app at a time on a full-screen stage, blocks of colour in a row, or a board of tiles in different sizes.
- **Keep the screen black or give it colour.** Every app has its own shape and colour, and the screen takes those of the one you’re on. Behind the row of blocks there can be shapes, an animated scene, your own photos, or pure black.
- **Put your photos on the TV.** Choose one of three screensavers, with a dim clock at night, or put your photos behind the home: pick a folder and how often the photo changes, or keep one.

<img src="docs/images/board-youtube.webp" alt="The board: a clock and the apps as tiles of different sizes, with YouTube lit" width="49%"> <img src="docs/images/saver-window-1.webp" alt="A screensaver: desert dunes inside a tall shape, beside a huge orange clock" width="49%">

## Install

Lanternfish requires Android TV 11 or later and follows your TV’s language, with 13 available.

1. [Download the APK](https://github.com/AndrianLeah/lanternfish-launcher/releases/latest/download/lanternfish-launcher.apk) and install it on the TV with an APK installer or `adb install -r lanternfish-launcher.apk`.
2. Press Home and choose Lanternfish Launcher when Android TV asks which launcher to use.
3. For the photo screensaver, copy photos to any folder on the TV and choose it in **Settings › Screensaver › Folder**. **Start after**, below it, takes you to Android’s settings, where you choose Lanternfish Launcher as the screensaver and when it starts.

Everything is set up with the remote, in the launcher itself or in the Android screens it opens.

From then on it updates itself: a dot on the gear means a new version, and **Settings › About › Updates** installs it. The launcher connects only to GitHub, once a day, to look for new versions of itself and of Lanternfish Icon Pack. You can turn that off in the same place.

See the [development guide](docs/development.md) to build from source.

[GPL-3.0](LICENSE) · Screensaver photo by [Wolfgang Hasselmann](https://unsplash.com/photos/pVr6wvUneMk)
