# Settings

The list of everything the app lets you change. It is reached from the bottom navigation, so
it is a top-level destination, not a detail screen.

Render: `../../mockups/screens/08-settings.png` (Arabic, warm), `08-settings-en.png` (English,
LTR), plus the `-b` variants.
Source: `../../mockups/source/screens/08-settings.html`, `08-settings-en.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| App bar | 88dp | medium app bar, title الإعدادات at 28/700, no actions |
| Section head | 28dp | 11.5/700 in `primary`, letter-spaced |
| Row | 50dp | 34dp icon tile, label 14/600, value 12 `on-surface-variant`, chevron at the trailing edge |
| Switch row | 50dp | same, but the trailing element is a 46x28 switch |
| Floating pill nav | 84dp reserved | Settings is the selected destination |

Nine rows in four groups: المظهر (اللغة، الخط، المظهر), المكتبة (مجلدات المكتبة، ترتيب
المكتبة، إعادة مسح المكتبة، استئناف من حيث توقفت), قوائم التشغيل (m3u import and export),
عن التطبيق, which pushes [`17-about.md`](17-about.md): developer, version and build, the
licence with the source link, the credits, and the crash log.

## Components and M3 roles

- **Icon tile.** 34dp square, 10dp radius, `surface-container-high` fill, 18dp glyph in
  `on-surface-variant`. The tile is what makes a row scannable; no row carries a coloured tile
  except the active source rows in the two-source layout.
- **Value column.** `on-surface-variant` at 12, truncated with an ellipsis, never wrapped.
  It states the current value so the row is readable without opening it.
- **Switch.** Track 46x28, `primary` when on with the thumb at the trailing edge; off is
  `surface-container-highest` with a 2dp `outline` ring and the thumb at the leading edge.
  RTL mirrors the thumb, it does not reverse the meaning.
- **Chevron.** `chevron-left` in RTL, `chevron-right` in LTR, 18dp at 60% opacity.

## Language, font and digits

- **اللغة** shows the current locale in its own language and script: العربية (فصحى),
  العربية (مصر), English. The list is in `docs/COPY.md`.
- **الخط** shows the family name in Latin (Cairo, Readex Pro, IBM Plex Sans Arabic, Almarai,
  Alexandria, Noto Kufi Arabic) because the names are brands, not translatable strings. The
  row opens the font chooser, which previews each family on the same two lines of real Arabic.
- **الأرقام** is planned as its own row, not a side effect of the language switch. CLDR
  defaults ar to `latn` and ar-EG to `arab`; the setting can move either locale to the other
  system. Rules and strings are in `docs/COPY.md`.

## Translucency

**الشفافية is not in this build, and there is no row for it.** The design keeps it as a switch in
المظهر, on by default: on, the pill navigation, the mini player and the sheets are translucent
with a blur; off, they are solid with a 1dp edge. The shipped screen has neither the row nor the
switch, and `32-settings-after.png` does not draw one either. The reason is that this build has no
backdrop blur to control: `ui/components/Frost.kt` paints a flat fill, and a translucent fill with
nothing blurred behind it lets the rows underneath read straight through the chrome, which is
what the 1.1.0 renders showed on Home and Settings. The chrome ships solid; the row returns with
the blur. Three things stay translucent either way because they are not surfaces: the Now Playing
wash, the status-bar scrim, and the editorial card's gradient. Full rules in `../DESIGN.md`
section 19.

## Palette

**لوحة الألوان** is planned beside الخط, in the same المظهر group: a list of presets with
provenance and a three-swatch preview each, and a custom entry that opens a hue rail with the
derived roles, a live preview on the player card, and four contrast readouts. A palette that
fails 4.5:1 is refused with its measured numbers rather than accepted with a warning. Screens
`20-palette` and `21-palette-custom`; the system is in `docs/DESIGN.md` section 15.

## States

- **Rescan in progress.** The rescan row's value becomes "جارٍ الفحص…" with a small progress
  ring, and the row is not tappable until it finishes.
- **No folders chosen.** The folders row shows "لم تُختر مجلدات" and its chevron takes the
  user to the picker.
- **English.** The layout mirrors to LTR, the app bar title moves to the left, values and
  chevrons swap sides, and the section heads stay left-aligned with the rows.

## Planned, not in this render

The two-source split (`../specs/sources.md` section 9): Settings becomes three groups plus the
account card, and جهازي / يوتيوب ميوزيك become entries into their own screens, because the
flat list would pass the bottom of the screen once account, stream quality and downloads are
added.

## Revision: conventions pass

`../../mockups/screens/32-settings-after.png` (after) against `08-settings.png` (before).

- Every section becomes an inset grouped list at 12dp radius, 46dp rows, hairlines inset to
  the text edge, group labels 12/600 `on-surface-variant` above the group.
- The 34dp icon tile on every row is gone: a label, a value and a chevron. The glyph was
  decoration, not information.
- لوحة الألوان and الأرقام are now rows in المظهر, the two settings the palette work needs.
- The m3u import/export rows are **out of the mockup**. The earlier decision that dropped m3u
  turned out to be a misreading of "Material You"; the owner has been asked whether he wants
  playlist import/export at all, and nothing ships until he answers. The strings stay in
  `../COPY.md` so the answer is a one-line change either way.
- The version becomes a footer line under the last group rather than a one-row group.

## Revision: the BitChord structure

`../../mockups/screens/32-settings-after.png` again, rebuilt on the structure of BitChord's
`SettingsSheet.kt` and set in Nagham's own system. The owner asked for the screen the way he
asked for the player: take BitChord's.

**What comes from BitChord.** One large title over inset cards; a header above each card; one row
anatomy for every kind of setting (a glyph, the name, a line under it saying what the setting
does, and on the trailing edge either a switch or the current value and a chevron); dividers that
start at the text rather than at the card's edge; and a sub-row — no glyph, indented to the text,
no divider — for a setting that belongs to the row above it, which is how جودة الصوت hangs off
ابحث في YouTube Music.

**What stays Nagham's.** Cairo at the app's own scale, `surface-container-high` cards at 12dp
radius, the M3 roles the theme already defines, RTL mirrored by `start`/`end` rather than by
hand, our Lucide glyphs at 20dp, and one scrolling page rather than BitChord's category pages:
Nagham has twelve rows, not ninety.

**Rows.** 52dp minimum, 12dp vertical padding, glyph 20dp with a 14dp gap, value at 13.5 in
`on-surface-variant`, chevron 15dp in `outline`. Dividers are 0.5dp of `outline` at 55%, inset to
50dp from the card's leading edge. Group headers are 12/600 in `on-surface-variant`, 20dp in,
26dp above and 8dp below, and they are not upper-cased: Arabic has no case.

**Every switch is a setting the app reads.** Two were dead and are gone from the drawing:

- **البث من YouTube Music** — `prefs.streaming` was read nowhere except to decide whether to draw
  the rows that turn it on. Streaming is part of the search tab now, so the switch had nothing
  to switch; the row into YouTube Music search stays.
- **الخط** and **المظهر** (the theme row the old mockup carried) were never built: nothing reads
  `prefs.font`, and there is no theme switch behind that label.

**استئناف من حيث توقفت is real now.** `PlaybackConnection` asks `prefs.resume` before it puts the
saved queue back at launch, so off means the app opens with an empty player instead of where it
left off. It was the one switch worth keeping rather than deleting.

Off also stops the queue being remembered, not only restored: `PlaybackConnection` mirrors the
switch, `checkpoint` writes nothing while it is off, and turning it off drops a snapshot saved
while it was on. The reason is that a snapshot kept while the switch is off is one the person
cannot reach: the player starts empty, so the Queue screen that holds Clear cannot be opened, and
the tracks and URIs sit on disk with no way to discard them.

**Restarting while it is off starts from an empty player, not the last song.** That is the
intended consequence of the paragraph above, not a bug: nothing was written down while the switch
was off, so there is nothing to come back to. It is not a claim about a queue that is still live:
turning the switch off drops the snapshot on disk but leaves what is playing alone, and turning it
back on in the same session lets the next checkpoint save that queue again, so a later restart can
still come back to it. The decision lives in this file; reverting it means keeping the write and
dropping only the restore, which is one commit (`PlaybackConnection.checkpoint` and the
`settings.flow` collector beside it).

**The fold.** The list is longer than one screen — التحديثات and the version line sit below it —
and it scrolls, which `settingsScrollsToLastRow` proves. `settingsSwitchesAreWired` proves each
switch writes its setting.

**The switch in the drawing is the app's switch.** `NaghamSwitch` is 44×26 with no ring and
does not mirror: the thumb sits at the left when off and at the right when on, in Arabic too.
The mockup now draws exactly that, so the build can be compared to it; DESIGN.md still describes
46×28 with a 2dp ring and a thumb at the trailing edge when on, and `SwitchGeometryTest` pins
the current geometry. Reconciling the component with that paragraph is its own change, not this
one.
