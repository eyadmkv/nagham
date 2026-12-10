# نغم · Nagham

<img src="app/src/main/ic_launcher-playstore.png" width="96" height="96" alt="Nagham icon">

<p>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-blue" alt="GPL-3.0"></a>
  <a href="https://github.com/eyadmkv/nagham/releases/latest"><img src="https://img.shields.io/github/v/release/eyadmkv/nagham" alt="latest release"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84" alt="Android 8.0 or newer (API 26)">
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF" alt="Kotlin 2.4.21">
  <img src="https://img.shields.io/badge/Compose-BOM%202026.12.00-4285F4" alt="Compose BOM 2026.12.00">
</p>

An Arabic-first music player for Android that plays the files already on your phone. No account, no
upload, no cloud library.

<img src="mockups/screens/39-home-editorial.png" width="280" alt="Nagham, Home">

Nagham reads the audio on the device through MediaStore and treats that library as the whole
product: your albums, your artists, your folders, your playlists. It takes its colour from your
wallpaper through Material You, lays out right to left in Arabic by default, mirrors its transport
controls in RTL, and sets numbers in Arabic-Indic digits. The type is Cairo.

## Install

Current version: **1.0.19** ([release notes](https://github.com/eyadmkv/nagham/releases/tag/v1.0.19),
[download](https://eyadmkv.vercel.app/api/downloads/nagham)).

1. Download the APK from the [app page](https://eyadmkv.vercel.app/nagham) or from
   [Releases](https://github.com/eyadmkv/nagham/releases/latest).
2. Open it on the phone and allow installing from that source when Android asks.
3. Open Nagham and let it scan.

Nagham is not on Play. It updates itself: it reads its own manifest at
`https://eyadmkv.vercel.app/api/updates/nagham` on launch, and when a newer `versionCode` is
published it offers the download and installs it. There is nothing to check by hand.

Every published APK is signed with the same key, so an update installs over the old build. The
SHA-256 of each release is in the release notes and in the manifest the app reads.

## The screens

The seven store screenshots, Arabic, 1080×1920, in upload order. They are the set prepared for
Google Play, and they sit at the path Play's fastlane tooling reads, so the store upload and this
README use the same files. Nagham is not on Play yet: the APK comes from the app page above.

<p>
  <a href="fastlane/metadata/android/ar/images/phoneScreenshots/01-home.png"><img src="fastlane/metadata/android/ar/images/phoneScreenshots/01-home.png" width="110" alt="لوحة ١: موسيقاك على جهازك"></a>
  <a href="fastlane/metadata/android/ar/images/phoneScreenshots/02-now-playing.png"><img src="fastlane/metadata/android/ar/images/phoneScreenshots/02-now-playing.png" width="110" alt="لوحة ٢: شاشة مشغّل كاملة بلون خلفيتك"></a>
  <a href="fastlane/metadata/android/ar/images/phoneScreenshots/03-lyrics.png"><img src="fastlane/metadata/android/ar/images/phoneScreenshots/03-lyrics.png" width="110" alt="لوحة ٣: الكلمات بتمشي مع الأغنية"></a>
  <a href="fastlane/metadata/android/ar/images/phoneScreenshots/04-library.png"><img src="fastlane/metadata/android/ar/images/phoneScreenshots/04-library.png" width="110" alt="لوحة ٤: أغانيك وألبوماتك وفنانينك في مكان واحد"></a>
  <a href="fastlane/metadata/android/ar/images/phoneScreenshots/05-search.png"><img src="fastlane/metadata/android/ar/images/phoneScreenshots/05-search.png" width="110" alt="لوحة ٥: دوّر بالعربي من غير تشكيل"></a>
  <a href="fastlane/metadata/android/ar/images/phoneScreenshots/06-folders.png"><img src="fastlane/metadata/android/ar/images/phoneScreenshots/06-folders.png" width="110" alt="لوحة ٦: مجلداتك زي ما هي على الجهاز"></a>
  <a href="fastlane/metadata/android/ar/images/phoneScreenshots/07-no-account.png"><img src="fastlane/metadata/android/ar/images/phoneScreenshots/07-no-account.png" width="110" alt="لوحة ٧: من غير حساب، ولا رفع، ولا سحابة"></a>
</p>

One at a time, at a larger size:

| | |
| --- | --- |
| <img src="mockups/screens/39-home-editorial.png" width="240"><br>**Home** — resume, recently played, most played | <img src="mockups/screens/31-library-after.png" width="240"><br>**Library** — tracks, albums, artists, folders |
| <img src="mockups/screens/04-now-playing.png" width="240"><br>**Now Playing** — full-bleed art, mirrored transport | <img src="mockups/screens/32-settings-after.png" width="240"><br>**Settings** — playback, library, appearance |

The rest of the mockups are in [`mockups/screens/`](mockups/screens), including the collapsed
navigation bar and both wallpaper palettes. They are rendered from the same source as the app, at
1080×2340, so a layout argument can be settled against an image rather than an opinion.

## What works today

- **Your library, from the device.** Tracks, albums, artists, folders and playlists, scanned
  through MediaStore. Nothing is copied or uploaded.
- **Playback.** Media3 / ExoPlayer in a media session, so it keeps playing in the background and
  answers the lockscreen, the notification and Bluetooth controls.
- **Queue.** What is playing next, with a jump to any track.
- **Playlists.** Create one, add to it, remove from it; stored in Room.
- **Search.** As you type, grouped by tracks, albums and artists.
- **Lyrics.** Fetched on demand from LRCLIB, lrc.red, Megalobiz and Better Lyrics, whichever
  answers first.
- **Sleep timer.** Stops playback after a set time.
- **Appearance.** Material You dynamic colour from the wallpaper, dark by design, and a pill
  navigation bar that collapses as you scroll.
- **Three locales.** Modern Standard Arabic (`ar`), Egyptian Arabic (`ar-EG`) and English (`en`),
  following the system language, with a picker in Settings.
- **Its own updates.** The update gate described above.

Offline: everything except lyrics and the update check works with no connection, because the
library is on the phone.

## What it does not do yet

Said plainly, so nobody installs it expecting otherwise:

- **Streaming is new and needs a connection.** From 1.0.19, a song that is not on the phone plays
  from YouTube Music, on by default. It cannot be saved for offline play, it needs an account-free
  connection to YouTube, and a track YouTube refuses (age gate, region, removal) will not play:
  the player says which of those it was rather than skipping silently.
- **No accounts, sync, cloud backup or sharing between devices.**
- **No equaliser, DSP, crossfade or gapless tuning** beyond what Media3 gives for free.
- **No Android Auto, Wear OS, widgets or home-screen shortcuts.**
- **No light theme.** Dark is the designed theme.
- **No tag editing, no podcasts or audiobooks, no scrobbling, no listening statistics.**
- **No Play Store listing**, for the reason in [RELEASING.md](docs/RELEASING.md).

## Build from source

You need JDK 21 and the Android SDK with platform 37.1 and build-tools 37.0.0. The app compiles
to Java 17 bytecode, but the build and its tests run on 21: the screenshot tests load a vendored
client that a 17 JVM cannot run at all (see `ScreenshotTest.searchYoutube`).

```
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # unit and Robolectric tests
./gradlew :app:connectedDebugAndroidTest   # instrumented tests, needs a device or emulator
```

A release build needs a keystore that is not in this repository: create `keystore.properties` with
`storeFile`, `storePassword`, `keyAlias` and `keyPassword`. CI signs from Actions secrets, and
`.github/workflows/release.yml` publishes the APK and the matching source tarball on a `v*` tag.

Toolchain: Gradle 9.6.0, AGP 9.5.1, Kotlin 2.4.21, KSP 2.3.15, Compose BOM 2026.12.00, min SDK 26,
target SDK 35.

## Repo map

| Path | What it is |
| --- | --- |
| [docs/PRD.md](docs/PRD.md) | Product requirements: who it is for, what is in v1 and what is not |
| [docs/DESIGN.md](docs/DESIGN.md) | The system: colour roles, type, shape, spacing, motion, gestures |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Compose, MVVM, MediaStore scanning, playback, storage, offline behaviour |
| [docs/TESTING.md](docs/TESTING.md) | Unit, screenshot and device tests, and the mockup comparison in CI |
| [docs/RELEASING.md](docs/RELEASING.md) | Signing, versioning, distribution, the update manifest |
| [docs/screens/](docs/screens/) | One file per screen: layout, components, states, interactions, RTL, motion |
| [mockups/README.md](mockups/README.md) | The index of every image in the repo |
| [mockups/source/](mockups/source/) | The generator: HTML partials, `base.css`, palette and render scripts |
| [eyadmkv.vercel.app/nagham](https://eyadmkv.vercel.app/nagham) | The app page, with the download and the update manifest |

The mockups are HTML laid out at 360×780dp and rendered at 3× through headless Chrome, so type and
spacing sit on the same grid a Compose layout does:

```
cd mockups/source
python3 build.py     # expands the partials into build/*.html
python3 render.py    # renders every screen to mockups/screens/*.png
```

## Licence

GPL-3.0, see [LICENSE](LICENSE). Nagham is copyleft from the first commit: anyone who gets a build
is entitled to the source of that build, and a modified Nagham stays GPL-3.0. The source tarball
attached to each release is the source for that exact APK.

## Credit

Standing on other people's work, with the licence each is used under:

- **Android and Compose** — Jetpack Compose, Material 3, Media3 / ExoPlayer, Room, DataStore,
  Navigation, Coil, Kotlin Coroutines. Apache-2.0.
- **Cairo** — the typeface, by Mohamed Gaber. OFL-1.1.
- **Lyrics** — [LRCLIB](https://lrclib.net), [lrc.red](https://lrc.red),
  [Megalobiz](https://megalobiz.com), [Better Lyrics](https://betterlyrics.org). Each has its own
  conditions, and the app credits them where it shows their words.
- **Streaming** — [InnerTubeX](https://github.com/MetrolistGroup/innertubex) v0.13.2,
  GPL-3.0, the library that owns the protocol, from the
  [Metrolist](https://github.com/MetrolistGroup/Metrolist) project. Nagham is not affiliated with
  YouTube or Google.

Album artwork in `mockups/art/` is real Egyptian release artwork, used so the mockups show the app
with believable content. It is not part of the app and carries no licence from this repository.
