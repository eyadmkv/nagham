# RELEASING.md

## Licence: GPL-3.0

Nagham is GPL-3.0 from the first commit (see `LICENSE`). What that obliges, in the terms that
matter when a build goes out:

- **The obligation is to the recipient of a build.** Anyone who receives a Nagham build is
  entitled to the corresponding source of exactly that build. It is not "the repo must be
  public": code that is never distributed can stay private, and the repository can stay
  private while builds reach people who are given the source.
- **Two ways to meet it.** Either publish the source where the build is published (a public
  repository, tagged with the version that was built), or ship the corresponding source
  alongside the APK, for example a source archive at the same URL and linked from the release
  notes. Publishing the repository from the first public build is the simpler one, and it is
  the plan.
- **Corresponding source** means everything needed to rebuild that APK: the Kotlin, the
  Gradle files, resources, the mockup generator if a build embeds its output, and the build
  scripts. Not the signing key, not credentials, not the keystore.
- **Modifications stay GPL-3.0.** Anyone who redistributes a modified Nagham licenses their
  version under GPL-3.0 too and owes the source to their recipients. No extra restrictions
  may be added on top, and the copyright notices and the licence file stay in place.
- **Attribution.** Keep the notices for code Nagham did not write, in particular Metrolist's
  protocol work when the streaming phase lands, plus the credit in About and in the README.

## Distribution: outside Play

Nagham is distributed as a signed APK, from the portfolio and from GitHub releases. It is not
a Play app, and that is a decision rather than a gap:

- The YouTube Music phase makes the app an unofficial client of a Google service. Play's
  Intellectual Property policy tells developers not to "create an app that encourages or
  facilitates the infringement of intellectual property rights (e.g. unauthorized streaming)",
  and YouTube's Terms of Service forbid accessing the service other than through its public
  interface. Google forced YouTube Vanced to shut down in March 2022 on those grounds.
- Even before that phase, the app updates itself through its own update gate, which Play's
  policies do not accommodate for a distributed build.
- The local-only milestones can still be installed and used by anyone without Play; the
  absence of a store listing costs discoverability, not function.

## Signing

- One release keystore, generated once, kept **outside the repo**, in the vault, with a
  backup. Losing it means the app can never update itself again: a build signed with a
  different key cannot install over the old one, and the user has to uninstall and lose their
  playlists and history.
- `keystore.properties` stays out of git (`.gitignore` covers it). CI reads the keystore from
  an encrypted secret.
- Debug builds are signed with the debug key and never distributed.

## Versioning

- `versionName` is semantic: `1.0.0`, `1.0.1`, `1.1.0`.
- `versionCode` is an integer, incremented on every published build, never reused. The update
  gate compares it first.
- Git tags mark what was built: `v0.1-foundation`, `v0.2-screens`, `v0.3-feel`, `v1.0`. A tag
  is the source that satisfies the licence for the build cut from it.

## Build

```
./gradlew :app:assembleRelease     # signed APK
./gradlew :app:test                # unit tests
./gradlew :app:screenshotTest      # mockup comparison
./gradlew :app:sourceArchive        # source zip for the release, if the repo is not public yet
```

Release builds run R8 with the Compose and Media3 rules; nothing is disabled to make the build
pass. R8 also renames every class and method, so the mapping it writes at
`app/build/outputs/mapping/release/mapping.txt` is part of the release, not a build leftover:
without it a crash report from that APK cannot be read (see *Reading a crash report* below).

## Checklist before a release

1. `TESTING.md` suites green, including the screenshot comparison against
   `../mockups/screens/`.
2. **Mockup check, every run, every screen.** Render the whole app with the screenshot harness,
   build the side-by-side sheets against the latest mockup for each screen, look at them, fix
   what differs, re-render, and send the sheets out with the release:

   ```
   ./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*' --no-daemon \
       -Dkotlin.compiler.execution.strategy=in-process
   python3 scripts/mockup_sheets.py --out /downloads/compare
   ```

   Compare against the *latest* frame per screen, the list in `scripts/mockup_sheets.py`. A
   screen that was redesigned has a later frame (`31-library-after`, `32-settings-after`,
   `39-home-editorial`, `42`-`49`), and measuring against the superseded one reports drift that
   was already decided against. The harness renders a small test library, so empty artwork,
   three folders and one album per artist are the fixture, not a defect: compare structure and
   type, not content. Both the before-fix and the after-fix sheets go out with the release.
3. Merged manifest permissions reviewed and explained in the release notes: `INTERNET` for the
   update manifest and the lyrics sources, plus streaming when that phase lands. Nothing else.
4. The source for exactly this build is available to whoever gets it: a public tag, or a
   source archive beside the APK.
5. The R8 mapping ships with it: `scripts/check_r8_mapping.py` passes (every `@Serializable`
   model kept, with its `$$serializer`), and `nagham-<tag>-mapping-<map-id>.txt` is attached to
   the release. A release without it can ship, but nobody can read its crashes.
6. Both colour schemes checked on a device, one warm wallpaper and one cool one.
7. RTL spot-check: transport order, slider direction, times summing to duration. LTR spot-check
   in English.
8. TalkBack pass over the screens.
9. Changelog written in Arabic (MSA and Egyptian) and English.
10. The update manifest on the portfolio points at this build, with the correct `versionCode`
    and `sha256`.

## Reading a crash report

The app writes the last uncaught exception to `crash/last-crash.txt` and shows it on the crash
screen, where it can be copied or shared. A release build's report names classes and methods the
way R8 renamed them (`wa1.y`, `yl1.<init>`), and it carries the id of the mapping that can undo
that: `r8-map-id-<64 hex characters>`.

Every release publishes its mapping as `nagham-<tag>-mapping-<id>.txt.gz` beside the APK. That
attached file is the durable copy: it outlives the run, the 90-day artifact retention, and any later
rebuild, because R8 does not reproduce a mapping name for name. The plain `.txt` in the workflow's
artifact is the convenience copy for the first 90 days; both work with the command below.

```
python3 scripts/retrace_crash.py crash.txt --mappings /downloads
```

The script takes the id from the report, finds the mapping published under that id (plain or
gzipped, unpacking it for the run), and prints the trace with real names. `retrace` comes from the Android SDK (`$ANDROID_HOME/cmdline-tools/latest/bin`
holds it) or from PATH.

1.0.16 shipped without a published mapping, and the report that came back said
`Serializer for class 'wg0' is not found`: true, unreadable, and only traceable back to
`DownloadTask` by rebuilding that tag and resolving the id. That is why this step exists.

## Hosting

- The APK sits on the portfolio beside the privacy page, and on the GitHub release for the tag.
- The update manifest lives at `https://eyadmkv.vercel.app/api/updates/nagham` (see
  `ARCHITECTURE.md`).
- The privacy page states the whole truth: the app reads audio files on the device, keeps
  playlists and history on the device, checks one manifest URL for updates, and, once the
  streaming phase exists, talks to YouTube Music on the user's behalf with an account session
  the user controls.

## Rollback

A bad build is withdrawn from the manifest by publishing the previous `versionCode` as the
current one with a higher `versionName` than the bad build, so the gate walks users forward
onto the fixed build rather than leaving them stranded. Because the library is the user's own
files, a rollback never risks their music, only the app's Room database, which Android Auto
Backup restores.

## If YouTube Music is added

The phase is gated in `ROADMAP.md`; these are the release-side consequences when it passes.

- The credit: Metrolist by name in About and the README, a link to the upstream repository,
  and a line that the build is unofficial and not affiliated with YouTube or Google.
- The privacy page gains the account and network disclosures above.
- The streaming build is never offered on Play, and the listing copy says it is an unofficial
  client for personal use.

### The innertubex obligation

The app links `innertubex` (GPL-3.0) as a published artifact. Whoever receives a build must be
able to get the corresponding source for the app **and** for that library at the version we
pinned, so the release notes and the About screen name it with its version and point at
`github.com/MetrolistGroup/innertubex` at that tag. Shipping the app's source without naming
the library version is not enough.

### Lyrics: MPL-2.0, the API's conditions, and the copyright question

**The code.** `binimum/am-lyrics` is MPL-2.0. We do not copy or translate its source: it is a
Web Component in TS/CSS and the app is Compose, so the lyrics sheet is written from its
behaviour, not its files. If a file of theirs is ever ported, MPL-2.0 attaches to that file
only (file-level copyleft, not project-wide), it is compatible with the app's GPL-3.0, and the
file keeps its MPL notice. Until then, MPL-2.0 imposes nothing on the build, and the credit is
a courtesy, not an obligation.

**The API.** Consuming `lrc.red` over HTTP is not a code licence at all: it is the service's
terms. Theirs are two conditions, and both are ours to meet:

1. Identify the client. A `User-Agent` naming the app, with a link and a contact address, or an
   `X-Client-ID`. Bulk requests without one can get the IP blocked.
2. Credit lrc.red and link back to it wherever its data is shown, which is the credit line in
   the lyrics sheet.

Requests are rate limited, and more capacity is a conversation with the operator.

**The part that is not settled by either licence.** The lyrics themselves are third-party
copyrighted works. lrc.red publishes no statement that it licenses them, and the component's
README thanks its providers for permission to use their lyrics *in that component*, which is
not permission for this app. Displaying fetched lyrics in a distributed app is therefore a
copyright exposure independent of GPL-3.0 and MPL-2.0. We do not redistribute lyric text in the
APK, the fetch is opt-in and off by default for the local source, and the app is outside Play
anyway (see the Play section above), but the exposure is real and it is the owner's to accept.

**If the API disappears or refuses us.** The local path is the fallback and it is the primary
path: embedded tags and sidecar `.lrc`/`.ttml` files keep working with no network at all. The
provider is an enhancement behind a toggle; when it fails the sheet degrades to the local
result or to the empty state, never to an error dialog. Nothing in the library, the player or
the queue depends on it.
