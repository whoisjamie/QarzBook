# QarzBook

Offline-first personal debt ledger for Android, built with Kotlin and Jetpack Compose. No accounts, no servers, no internet required. The ledger stays on the device unless you explicitly export it.

## Screenshots

Browse the [screenshot gallery](docs/screenshots/index.html), [UI review notes](docs/UI_REVIEW.md), and [implementation report](docs/IMPLEMENTATION_STATUS.md). All names and balances shown in review images are test fixtures, never startup data.

## Scope

QarzBook helps you track who owes you money and who you owe, with support for partial repayments, multiple currencies, due-date statuses, reminders, and local backup/restore.

Core features:
- **People** — create and edit contacts you lend to or borrow from
- **Debts** — record lent (they owe you) or borrowed (you owe them) debts with amount, currency, due date, and note
- **Repayments** — record, edit, or delete partial/full repayments; preview the resulting balance before saving
- **Statuses** — `ACTIVE`, `OVERDUE` (due date passed, balance remains), `SETTLED` (fully repaid); derived live, never stored
- **Currencies** — UZS (0 decimal digits), USD and EUR (2 digits); amounts stored as integer minor units; currencies are never mixed in totals
- **Home** — receivable / payable / net per currency, overdue and due-soon lists, recent debts
- **Insights** — per-currency summary, accurate 7-day / 30-day / 6-month / 12-month repayment charts, top outstanding contacts
- **Activity** — durable audit trail of every create, edit, repay, settle and delete
- **Settings** — language (system / English / Uzbek Latin), theme (system / light / dark), default currency, reminder time, due-soon threshold
- **Backup** — CSV ledger export and versioned JSON backup/restore, including record IDs, timestamps, and activity history via the Storage Access Framework; no broad storage permission
- **Reminders** — optional WorkManager-based local notifications for due debts (Android 13+ notification permission requested contextually)

## Architecture

- **Language:** Kotlin, Jetpack Compose (Material 3)
- **DI:** Hilt
- **Database:** Room + KSP, single database, explicit schema versioning
- **Preferences:** DataStore Preferences
- **Background work:** WorkManager (Hilt worker factory)
- **Async:** Kotlin coroutines + Flow / StateFlow
- **Package layout:** `core` (refreshable local date), `data` (Room, DataStore, repositories), `domain` (pure business rules), `feature` (screens + ViewModels), `ui` (theme + components), `navigation`, `di`

## Money handling

All amounts are stored as `Long` integer minor units (cents for USD/EUR, 1 for UZS). Parsing uses `BigDecimal` with `RoundingMode.UNNECESSARY` — values that cannot be represented exactly in the currency scale are rejected, never silently rounded. No `Float` or `Double` is ever used for money. Different currencies are never summed together.

## Requirements

- **minSdk:** 24
- **targetSdk:** 37
- **compileSdk:** 37
- **Runtime permissions:** `POST_NOTIFICATIONS` only (requested at runtime when reminders are enabled). No `INTERNET`, no contacts, no storage permission.
- **Java:** 11 bytecode with core-library desugaring

## Build

```
# Debug build
./gradlew :app:assembleDebug

# Unit tests
./gradlew :app:testDebugUnitTest

# Lint
./gradlew :app:lintDebug

# Device tests (start an emulator first)
./gradlew :app:connectedDebugAndroidTest

# Release (unsigned; supply your own signing config)
./gradlew :app:assembleRelease
```

## Permissions & privacy

- The app does **not** request `INTERNET`, `READ_CONTACTS`, or any broad storage permission. AndroidX WorkManager contributes normal manifest permissions for wake locks, boot rescheduling, network-state observation, and foreground work; these do not grant internet access.
- Cloud auto-backup is disabled (`android:allowBackup="false"`); the Room database, DataStore preferences, and files are excluded from both cloud backup and device transfer.
- Exported files (CSV / JSON) are plain text and **not encrypted**. Store them somewhere safe and delete them when no longer needed.
- No financial data is logged or sent off the device.

## Localization

English and Uzbek Latin (`uz-Latn`). All user-visible strings are externalized in `res/values/strings.xml` and `res/values-uz/strings.xml`.

## Backup compatibility

JSON version 2 preserves ledger records and audit history. Version 1 imports remain supported, but cannot recover metadata that the older format never exported. Replace is transactional; append creates new IDs and remaps relationships. Import validates references, amounts, dates, and currency totals before committing. Preferences remain local to the device. Importing the same backup repeatedly with Append intentionally creates duplicates. Files larger than 20 million characters are rejected. CSV is for viewing and reporting, not restoration.

## Known limitations

- No app lock / biometric authentication or app-managed database encryption (post-MVP)
- WorkManager reminders are best effort; Android battery restrictions can delay delivery
- Device QA across Android versions, tablets, TalkBack, and OEM notification behavior remains a release step
- No multi-device sync (by design — offline only)
- Release APK is unsigned; a developer-supplied signing config is required for Play publishing
- Room/export integration tests and Compose regression tests run on an Android emulator; see the implementation report for exact results.

## License

Private / portfolio project. No license file included.

## Design direction

The modernization follows the supplied Stitch screen structures while preserving the newer purple brand. Shared Material 3 components cover light/dark surfaces, full-value money layouts, 20dp page margins, adaptive dashboard actions, and honest offline/privacy copy. Financial logic remains independent of the UI.
