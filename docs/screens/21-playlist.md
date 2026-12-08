# Playlist

Renders: `../../mockups/screens/44-playlist.png`.

## Layout

160dp cover, title 22/700, meta line (tracks · duration · قائمة محلية), تشغيل, shuffle, add,
then 54dp rows with a drag handle at the leading edge.

## Decisions

- **Drag handles are always visible here**, unlike the queue: a playlist is a list you edit and
  a handle that only appears on long-press is a feature nobody finds.
- **The cover is the first track's art** until a custom one is set. A generated gradient would
  be prettier and would say nothing.
- **"قائمة محلية" in the meta line** is the promise that the playlist lives on the device.

## RTL

The handle stays at the leading edge (the right in Arabic) and the drag direction mirrors with
it. Durations keep tabular figures.
