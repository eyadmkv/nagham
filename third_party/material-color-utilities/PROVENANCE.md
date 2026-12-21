# material-color-utilities (vendored)

Source: https://github.com/material-foundation/material-color-utilities
Tree: `kotlin/` at commit e7dd2e6b54aa20d9a820aa11598a020e04ff9aa1 (2026-12-10).
Licence: Apache License 2.0, see LICENSE in this directory. Every file keeps Google's
original header, followed by a one-line notice that Nagham rewrote its package and imports
(Apache 2.0 section 4(b)).

Modification: only the package declarations and the imports between these files were
rewritten, from the upstream bare packages (`hct`, `palettes`, `dynamiccolor`, `scheme`,
`quantize`, `score`, `blend`, `contrast`, `dislike`, `temperature`, `utils`) to
`com.eyadmkv.nagham.mcu.*`, so vendored code cannot be confused with ours and cannot
collide with app packages. No algorithm, constant or tone value was changed. Files live in
`app/src/main/kotlin/com/eyadmkv/nagham/mcu/`.

Nothing in this directory is Nagham's code. Do not edit it to fix a theme bug: adapt it in
`ui/theme/MaterialArtworkScheme.kt` instead, so the vendored tree stays comparable with
upstream.
