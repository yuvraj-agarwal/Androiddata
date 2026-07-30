# Privacy Policy — Consent-First Analytics

_Last updated: 2026-07-30_

This is a reference privacy policy for the sample app in this repository. It
reflects what the code actually does. If you fork this app, update this document
to match any changes you make.

## Summary

- **Opt-in only.** Nothing is collected until you explicitly turn collection on.
- **On-device only.** The app has no internet permission and cannot transmit
  your data anywhere. There are no analytics backends, servers, or third-party
  SDKs.
- **Minimal by design.** Only coarse interaction signals are recorded.
- **Under your control.** You can view, export, and delete everything at any
  time, and turning collection off erases what was stored.

## What we collect (only after you opt in)

| Data | Detail | Why |
|------|--------|-----|
| Gesture position | Normalized 0–1 coordinates, not exact pixels | Understand which parts of a screen get used |
| Gesture type | tap / long-press / swipe / scroll | Distinguish interaction styles |
| Screen name | A semantic label such as `dashboard` | Attribute interactions to a screen |
| Session ID | A random UUID regenerated every app launch | Group gestures within one session |
| Timestamp | Rounded to the nearest minute | Coarse ordering of events |

## What we never collect

- Text you type, read, paste, or copy
- Names, emails, phone numbers, or any account identifier
- Advertising ID, IMEI, MAC, or other persistent device identifiers
- Location, contacts, calendar, microphone, camera, or data from other apps
- Precise (sub-minute) timing or raw pixel coordinates

## Where your data goes

Nowhere, automatically. All records live in an app-private on-device database.
The app declares **no `INTERNET` permission**, so it is structurally incapable
of uploading your data. The only way data leaves the device is if *you* tap
**Export** and choose an app to share the CSV with.

## Your controls

- **Withdraw consent** at any time from *Privacy controls*. This stops
  collection immediately and deletes existing records.
- **Access / export** your data as CSV.
- **Delete** all stored data with one tap.

## Legal basis and compliance notes

This design is built to align with the principles behind GDPR, the ePrivacy
Directive, CCPA/CPRA, and the Google Play Developer Program Policy:

- **Lawful basis:** freely given, specific, informed, unambiguous consent,
  recorded with a timestamp and withdrawable as easily as it was given.
- **Data minimization & purpose limitation:** only what the stated purpose
  needs, nothing more.
- **Storage limitation & security:** local-only storage, deletable on demand.
- **Transparency:** the in-app consent screen states these facts up front, not
  buried in a link.

If you adapt this app to send data off-device, you take on additional
obligations (a real published privacy policy, a data processing agreement,
Play Data Safety disclosures, honoring deletion/access requests server-side,
and more). Do not ship covert or non-consensual collection — it is unlawful in
most jurisdictions and violates platform policy.
