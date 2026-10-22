# QarzBook — Privacy Policy

**Last updated: October 2026**

## Introduction

QarzBook ("we", "us", "our") is a fully offline, privacy-first personal debt ledger for Android. This Privacy Policy explains how we handle your information.

## No Data Collection

QarzBook does **not** collect, store, transmit, or share any personal information. There are:

- **No user accounts** — no registration, login, or email is required
- **No server** — the app never connects to the internet
- **No analytics** — no analytics SDK, crash reporting, or telemetry
- **No ads** — no advertising SDK or third-party trackers
- **No contacts access** — the app does not read your phone's contact list
- **No location access** — the app does not access your location
- **No storage access** — the app does not request broad storage permissions

## Local Data Storage

All financial data you enter (people, debts, repayments, settings) is stored **locally on your device** using Android's Room database and DataStore preferences. This data:

- Never leaves your device
- Is not synchronized with any cloud service
- Is not backed up to Google cloud backup (`android:allowBackup="false"`)
- Is excluded from device-to-device transfer (`data-extraction-rules.xml`)
- Remains on the device unless you manually export it

## Export and Import

You may manually export your ledger data as CSV or JSON files using the Android Storage Access Framework. Exported files:

- Are **plain text** and **not encrypted**
- Contain your full financial ledger including names, amounts, and dates
- Should be stored somewhere safe and deleted when no longer needed
- Are created only when you explicitly choose to export

You may import previously exported JSON files to restore your ledger. Import is validated before any data is modified, and failed imports leave your existing data unchanged.

## Permissions

QarzBook requests only one permission:

- **POST_NOTIFICATIONS** (Android 13+) — requested only when you enable optional local reminders for due debts. Denying this permission does not affect debt tracking; it only disables reminders.

No other permissions are requested or used.

## Children's Privacy

QarzBook is not directed at children under 13. We do not knowingly collect personal information from children.

## Changes to This Policy

We may update this Privacy Policy from time to time. Since the app has no network connection and no user accounts, changes will be reflected in future app updates.

## Contact

If you have questions about this Privacy Policy, please contact the developer through the Google Play Store listing for QarzBook.
