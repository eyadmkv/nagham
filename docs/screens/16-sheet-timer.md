# Sleep timer (sheet)

Stop playback after a set time, or at the end of what is playing.

Render: `../../mockups/screens/16-sheet-timer.png`, `16-sheet-timer-b.png`.
Source: `../../mockups/source/screens/16-sheet-timer.html`.

## Layout

| Region | Height | Content |
| --- | --- | --- |
| Grabber | 14dp | 32×4 pill |
| Header | 40dp | "مؤقت النوم" at 18/700, close X |
| Options | 48dp each | ١٠ / ٣٠ / ٤٥ دقيقة, نهاية قائمة الانتظار, إيقاف المؤقت |
| Sheet | 344dp | same translucency |

## Rules

- The active option carries a check in `primary` and, when a countdown is running, a second
  line with the remaining time ("يتبقى ١٢ دقيقة") that updates each minute.
- Picking a duration starts it immediately and closes the sheet; there is no start button.
- The timer survives backgrounding and a reboot: it is stored with its end time, not a
  countdown, so the phone sleeping does not stretch it.
- When it fires, playback fades over 4 seconds and pauses; it does not stop the app.

## States

No timer (only the durations, no checks), running (check plus remaining), and "نهاية قائمة
الانتظار" selected (no countdown shown, the check alone).

## RTL

Checks sit at the trailing edge. Durations use Arabic-Indic digits and stay LTR in their run.
