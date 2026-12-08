# Downloads

Renders: `../../mockups/screens/47-downloads.png`.

## Layout

Storage card (used of total, a bar, a legend splitting audio from thumbnails), filter chips,
then rows with title, artist, size, bitrate and state (مكتمل or a progress ring with a
percentage). A note states the eviction rule.

## Decisions

- **Storage comes first.** Downloads are a space decision before they are a list, and the number
  has to be visible before the user adds another album.
- **The rule is written on the screen:** downloads are evicted oldest-first when free space
  drops below 500MB, and songs that live on the device are never evicted. A rule the user cannot
  read is a rule they will be surprised by.
- **Bitrate per row**, because "why is this 48MB" is answered in the row itself.

## RTL

Sizes and percentages use tabular figures; the ring sits at the trailing edge where the state
column is. The bar fills from the right.
