# Phase 5, Gate 2 — what a signed-in account means

Status: proposed. Three decisions, each with a recommendation. One word per decision is
enough to settle it.

The reference for how the connection itself works is BitChord's
`app/src/main/java/com/music/bitchord/auth/YtMusicLoginScreen.kt`: an in-app WebView on
`accounts.google.com` with `continue=music.youtube.com`, reading the page's own `ytcfg` after
the redirect. The person signs in on Google's real page, 2FA and passkeys included, and the
credential never passes through app code.

## 1. Is sign-in optional?

**Recommendation: yes, optional, and off until asked for.** Nagham browses YouTube Music
anonymously, exactly as it does now, until someone connects an account. The local library,
playback, queue, sleep timer and lyrics keep working with nothing connected. Connecting adds
the account's own library — playlists, liked songs, subscriptions — and higher stream quality.

Why not required: the app is a local player first. A build that refuses to open until a Google
account is linked breaks every existing user's app on update.

The screen already says this, in `docs/screens/25-account.md`: غير متصل بيوتيوب ميوزيك, with
"مكتبتك المحلية تعمل كاملة بدونه" underneath.

## 2. What sits on the device?

**Recommendation: the session, and nothing else.** After the redirect Nagham keeps the
account's own session values in Android Keystore-backed encrypted preferences — the same
shape as BitChord's `EncryptedPrefs.kt`. No password is ever stored, seen, or asked for by
Nagham, and no Google password is ever typed into a chat, a file, a log or a commit.

What is kept, in full:

- the encrypted session values needed to sign requests (the account's cookie set / `ytcfg`
  identity), in encrypted prefs;
- the account's display name and avatar URL, in the ordinary DataStore the app already uses
  for settings, so the account card can draw without a network call;
- nothing else. No history of what was played, no library mirror, no second copy of the
  account's data.

Signing out deletes the encrypted prefs and the name, and the app returns to anonymous. The
account screen's sign-out row is already specified as the last row in its group.

The privacy page gains one sentence: the app talks to YouTube on the person's behalf, and
only while they are using the parts of the app that need it.

## 3. A track that is both local and streamed

**Recommendation: the local file always wins, and there is one row, not two.** A track the
device has plays from the device, with no request to YouTube and no streamed indicator. The
account never changes which source a row uses; it only makes a streamed copy available for
tracks the device does not have.

- Streamed-only track: one row, marked as streamed, with the existing indicator.
- Local and streamed: one row, local, unmarked.
- Offline, no local file, streaming unreachable: the row stays and playback fails with the
  text the app already shows for a stream failure. It does not silently disappear.

Why not prefer the streamed copy: it would spend data and break playback in a tunnel to gain
nothing the person can hear, and it would make the same library sound different depending on
whether an account is connected.

## What this does not settle

The screens themselves. Gate 3 is the mockups — the connected and unconnected account card,
the sign-in surface around the WebView, and the streamed-track row — and they go for approval
before any of this is wired.
