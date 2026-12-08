# RELEASING.md

## Signing

- A release keystore is generated once and kept **outside the repo**, in the vault, with a
  backup. Losing it means the Play listing can never be updated again, and a build signed
  with a different key forces an uninstall on any phone that has the old one (and loses its
  data).
- `keystore.properties` (paths and passwords) stays out of git; `.gitignore` covers it.
  CI reads the keystore from an encrypted secret.
- Debug builds are signed with the debug key and never distributed.

## Versioning

- `versionName` is semantic: `1.0.0`, `1.0.1`, `1.1.0`.
- `versionCode` is an integer incremented on every upload, never reused.
- Phase tags in git: `v0.1-foundation`, `v0.2-screens`, `v0.3-feel`, `v1.0`.

## Build

```
./gradlew :app:assembleRelease     # signed APK/AAB
./gradlew :app:bundleRelease       # Play upload artifact
./gradlew :app:test                # unit tests
./gradlew :app:screenshotTest      # mockup comparison
```

Release builds run R8 with the Compose and Media3 rules; nothing is disabled to make the
build pass.

## Checklist before an upload

1. `TESTING.md` suites green, including the screenshot comparison against
   `../mockups/screens/`.
2. Merged manifest still has **no** `INTERNET` permission.
3. Both schemes checked on a device: a warm wallpaper and a cool one.
4. RTL spot-check: transport order, slider direction, times summing to duration.
5. TalkBack pass over the seven screens.
6. Changelog written in the release notes, in Arabic.

## Play Console

- Data safety: no data collected, no data shared, no network access.
- Content rating questionnaire: music player, no user-generated content, no ads.
- Screenshots from the real build (never from the mockups), phone only for v1.
- Listing copy: what Nagham is (a local player), Arabic first.

## Distribution

- Play Store as the primary channel.
- A signed APK hosted on the portfolio alongside the privacy page, as with Tessera, so the
  app can be installed without Play.
- The privacy page states the whole truth simply: the app reads audio files on the device,
  keeps playlists and history on the device, and has no network access.

## Rollback

Play keeps the previous release; a bad build is halted in the console rather than patched
forward in a hurry. Because the library is the user's own files, a rollback never risks
their music, only the app's own Room database, which Auto Backup restores.
