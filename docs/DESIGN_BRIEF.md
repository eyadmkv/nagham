# Design brief

## The one sentence

A local music player that feels like it belongs to the phone it is installed on: the
wallpaper's colour, Arabic type, and nothing on screen that is not music.

## Who it is for

Eyad, and people with the same habit: a large library of files already on the device,
Egyptian and Arabic music first, listened to in the car, on walks, at night. They do not
want an account, a feed, a recommendation engine or a store. They want their files, laid
out so they can find one and play it.

## What it must feel like

- **Quiet.** The screens are mostly surface and type. One accent colour, used only where
  something is actually happening: the track that is playing, the position in a slider,
  the state of a toggle.
- **Solid, not decorated.** Depth comes from tonal surfaces and hairlines, not shadows,
  glass, or gradient cards. Artwork is the only loud thing on the screen, and it is small
  and squarely cropped so it reads as a record sleeve, not a poster.
- **Arabic as the native case.** The layout is RTL because the content is Arabic, not
  because a translation layer flipped it. Transport mirrors, numerals are Arabic-Indic,
  line heights are set for Cairo's tall ascenders.
- **Owned by the wallpaper.** The palette comes from the device. Nagham should look like a
  different app on a different phone while still being recognisably Nagham: same type,
  same rhythm, same restraint.

## Non-negotiables

1. **Material You, not Material default.** Dynamic colour from the wallpaper through the
   M3 role system. No fixed brand accent anywhere in the UI.
2. **Keep what makes it Nagham.** Cairo type, the 6dp artwork radius, 1dp hairline
   dividers, the tight type scale, the flat tonal surfaces. If a screen could be mistaken
   for a stock Compose sample, it is wrong.
3. **Local only.** No sign-in, no network calls, no empty states that ask the user to
   "discover music". An empty library is a storage fact, and the screen says so.
4. **Real content in every mockup.** Real album art, real track names and durations. No
   grey boxes, no lorem, no "Song 1".
5. **Mockup first, then build.** Nothing is implemented until the look is approved, and
   the build then matches the mockups 1:1. Every change to the design lands in the mockups
   first.
6. **RTL is designed, not flipped.** See `COPY.md`.

## The bar

"Not AI slop" is the standard, and it means specific things here:

- No purple-to-blue template gradients, no glassmorphism, no glow.
- No card grid as a default answer to "show a list".
- No Material icons at default weight on default sizes; icons are drawn at 1.8 stroke and
  sit on the optical centre of their touch target.
- No invented logo mark. The wordmark is the word نغم, set in the app's own type.
- No stock photography, no emoji, no placeholder art.
- Nothing rounded to a pill unless it is a control that should read as a pill.

## Review loop

1. Mockups are rendered at phone resolution (1080×2340, i.e. 360×780dp at 3×) so they can
   be compared against a real build side by side.
2. Each screen is rated honestly. Anything under 8/10 does not get shown.
3. Feedback is applied literally, and everything not mentioned stays untouched.
4. After approval, the Compose build is compared against `../mockups/screens/` screenshot for
   screenshot; drift is a bug.

## What changes with the wallpaper

Fixed: type, spacing, shape, iconography, layout, motion, artwork treatment.
Derived: every colour role in `DESIGN.md`, and therefore the surface ladder, the divider
tone, the FAB colour and the tint behind the playing track.
