<p align="center">
  <img src="site/assets/marea-v1.svg" width="96" height="96" alt="">
</p>

<h1 align="center">Lanternfish Launcher</h1>

<p align="center"><strong>Your apps. Your home. Lit up.</strong><br>A free, open-source Android TV launcher made for OLED screens and the remote in your hand.</p>

<p align="center">
  <a href="https://github.com/AndrianLeah/lanternfish-launcher/releases/latest/download/lanternfish-launcher.apk"><strong>Download the APK</strong></a> ·
  <a href="https://andrianleah.github.io/lanternfish-launcher/">See it move</a> ·
  <a href="https://andrianleah.github.io/lanternfish-icon-pack/">Browse the icon pack</a>
</p>

![Lanternfish home with Spotify on stage: its name and a large green shape fill the screen, over a dock of apps](docs/images/stage-spotify.webp)

Down in the deep sea, fish make their own light. Lanternfish does the same on your TV: the screen stays dark, and the app you're on lights up in its own colour and its own shape. No ads, no rows of recommendations, nothing you didn't put there.

## Three homes. Pick yours.

<table>
  <tr>
    <td width="33%"><img src="docs/images/home-stage.webp" alt="Stage: GeForce NOW fills the screen with its name and a large green shape, over a dock of apps"></td>
    <td width="33%"><img src="docs/images/home-blocks.webp" alt="Blocks: a row of coloured cards with Spotify open wide, over a field of green shapes"></td>
    <td width="33%"><img src="docs/images/board-youtube.webp" alt="Board: a clock and the apps as tiles of different sizes, with YouTube lit"></td>
  </tr>
  <tr>
    <td><strong>Stage</strong><br>One app at a time, as large as your TV.</td>
    <td><strong>Blocks</strong><br>A row of cards. The one you're on opens wide, over a background that follows it.</td>
    <td><strong>Board</strong><br>A tile for every app, in the size you give it.</td>
  </tr>
</table>

You start with an empty home and add only the apps you want, in your order. Switch styles in Settings whenever you like: your apps stay where you put them.

## Every app in its own colour

- **A shape and a colour for each app.** Twelve Material shapes, and tones taken from the app's own icon: Spotify glows green, YouTube red, and every app is as bright as the next.
- **Icons that belong together.** [Lanternfish Icon Pack](https://github.com/AndrianLeah/lanternfish-icon-pack) draws them in one colour, tinted for each app. Any Nova or ADW icon pack works too.
- **Names that never collide.** A long name is set smaller rather than run into its icon.
- **Something behind the blocks.** A mosaic of shapes, rings that echo the app, northern lights, a nebula, your own photos, or pure black.

## Your photos, after dark

<table>
  <tr>
    <td width="33%"><img src="docs/images/saver-opening.webp" alt="Opening: a mountain beach at dusk fills the screen, with the clock in a round, wavy shape"></td>
    <td width="33%"><img src="docs/images/saver-window-1.webp" alt="Window: desert dunes inside a tall shape, beside a huge orange clock"></td>
    <td width="33%"><img src="docs/images/saver-album.webp" alt="Album: a nebula, the northern lights and Mount Fuji as tiles around a pink clock"></td>
  </tr>
  <tr>
    <td><strong>Opening</strong><br>Each photo opens out of the clock's shape.</td>
    <td><strong>Window</strong><br>One photo, cut to a shape as tall as the screen.</td>
    <td><strong>Album</strong><br>Three photos that change places, three new ones each time.</td>
  </tr>
</table>

Choose a folder on the TV, and the screensaver dresses itself in the colours of each photo. At night only a dim clock remains.

## Made for the couch

- **Everything with the remote.** Once it's installed, every setting is in the launcher or in the Android screen it opens for you. No PC, no commands.
- **Kind to OLED.** Black wherever it can be, and whatever is large and bright turns or moves, so nothing burns in.
- **Sharp, or lighter.** On a 4K TV it draws at the TV's own resolution; **Settings › Home › Resolution** lowers it to 1440p or 1080p to make it lighter.
- **Speaks your language.** It follows your TV's, in any of 13 languages.
- **Keeps itself up to date.** A dot on the gear means a new version, and **Settings › About › Updates** installs it. It connects only to GitHub, once a day, to look for new versions of itself and of the icon pack, and you can turn that off there.

## Install

You need Android TV 11 or later.

1. [Download the APK](https://github.com/AndrianLeah/lanternfish-launcher/releases/latest/download/lanternfish-launcher.apk) and install it on the TV with an APK installer or `adb install -r lanternfish-launcher.apk`.
2. Press Home and choose Lanternfish Launcher when Android TV asks which launcher to use.
3. For the photo screensaver, copy photos to any folder on the TV and choose it in **Settings › Screensaver › Folder**. **Start after**, below it, takes you to Android's settings, where you choose Lanternfish Launcher as the screensaver and when it starts.

## More for your TV

Made by the same person, free and open source too:

- **[Cathode](https://github.com/AndrianLeah/cathode)** is a video app with SmartTube's engine and an interface of its own, with comments and live chat beside the video.
- **[Xtra TV](https://github.com/AndrianLeah/xtra-tv)** is a Twitch app made for the remote, with the chat beside the video or over it.

## Build it yourself

The [development guide](docs/development.md) has the build, the checks and how the pieces fit. The [design files](design) hold every screen.

[GPL-3.0](LICENSE) · Screensaver photos from Unsplash by [Luca Micheli](https://unsplash.com/photos/ruWkmt3nU58), [Wolfgang Hasselmann](https://unsplash.com/photos/pVr6wvUneMk), [Steve Busch](https://unsplash.com/photos/OZrnSqISLJ0), [Vincent Guth](https://unsplash.com/photos/uhoILl3HUZM) and [Clay Banks](https://unsplash.com/photos/u27Rrbs9Dwc)
