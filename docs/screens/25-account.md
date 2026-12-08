# Account and premium

Renders: `../../mockups/screens/48-account.png`.

## Layout

Identity card, the premium card (label, headline, one line of what it is not, three benefits,
the action, a footnote), then the account and data rows.

## Decisions

- **The premium card leads with what stays free:** "مكتبتك المحلية تعمل كما هي دائمًا" is the
  first line, because a paywall that appears to threaten the local library would read as a lie.
- **Billing is not ours.** The footnote says the subscription is managed by the YouTube Music
  account, so the app never pretends to sell something it cannot.
- **Sign out is a row, and it is last.**

## RTL

The card's gradient runs from the leading edge. The identity line truncates rather than wraps,
and Latin email addresses are bidi-isolated inside the Arabic line.
