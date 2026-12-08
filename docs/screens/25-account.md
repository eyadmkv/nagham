# Account

Renders: `../../mockups/screens/48-account.png`.

## Layout

A connection card at the top: when nothing is connected it reads غير متصل بيوتيوب ميوزيك with
the line "مكتبتك المحلية تعمل كاملة بدونه", and when an account is linked it shows that account.
Then two groups: الحساب — the playlist backup and sign out — and البيانات على هذا الجهاز, which
is what the app holds: folders scanned, storage used by thumbnails, and the delete-everything
row.

## Decisions

- **There is nothing to buy here, and nothing to sell.** Nagham is not a paid app and has no
  tier: no upgrade card, no price, no "pro". The account screen exists to answer "who am I signed
  in as" and "what does this app hold", and those are the only two questions it answers.
- **The card leads with the state, not with an identity we do not have.** Nagham has no accounts
  of its own, so the card says what is connected and what still works without it, rather than
  inventing a profile and an email address.
- **The YouTube Music connection is a connection, not a subscription.** It gives higher stream
  quality and downloads of streamed tracks. Where that service's billing lives is not our
  business and is not mentioned.
- **The device data group is facts, not an offer.** Folders scanned, thumbnail storage, and the
  delete row: three numbers and an action, all of them true on this device.
- **Sign out is a row, and it is last.**

## RTL

The identity line truncates rather than wraps, and Latin email addresses are bidi-isolated inside
the Arabic line.
