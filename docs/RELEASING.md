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

## If YouTube Music is added

Three consequences, in the order they bite.

**1. The licence of the whole app changes.** Metrolist is GPL-3.0. Linking any of its code
makes Nagham a GPL-3.0 work: the complete corresponding source of every binary distributed
has to be published under GPL-3.0, with copyright notices and the licence kept, and no
additional restrictions may be layered on top. Nagham is MIT today; that would end. The
clean way to keep the two apart is to keep the local-only player as it is and, if a
streaming client is wanted, ship it as its own GPL-3.0 app with its own package name,
listing and source repository.

**2. It cannot ship on Google Play.** Play's Intellectual Property policy says, in its own
words, that developers must not "create an app that encourages or facilitates the
infringement of intellectual property rights (e.g. unauthorized streaming)". YouTube's Terms
of Service forbid accessing the service other than through the public interface, which is
exactly what an unofficial client does, and Metrolist's README says so itself. Google forced
YouTube Vanced to shut down in March 2022 on these grounds. So a YouTube Music phase means
APK distribution from the portfolio and GitHub, self-updating through the update gate, and
no Play listing for that build. The local-only Nagham can still go to Play; the streaming
build cannot.

**3. The credit and the disclosures.** GPL-3.0 requires the notices and the source; beyond
that, credit Metrolist by name in About and in the README ("built with the YouTube Music
protocol work from Metrolist, GPL-3.0"), link the upstream repository, and state that the
build is unofficial and not affiliated with YouTube or Google. The privacy page has to say
that the app talks to YouTube and holds an account session, which is a different promise
from the one the local player makes.
