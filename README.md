# QarzBook

Offline-first personal debt ledger for Android, built with Kotlin and Jetpack Compose. No accounts, no servers, no internet required. All financial data stays on the device.

## Screenshots

*(Add screenshots here: light theme home, dark theme debts list, add debt form, debt detail with repayment sheet, people profile, insights, settings.)*

## Scope

QarzBook helps you track who owes you money and who you owe, with support for partial repayments, multiple currencies, due-date statuses, reminders, and local backup/restore.

Core features:
- **People** — create and edit contacts you lend to or borrow from
- **Debts** — record lent (they owe you) or borrowed (you owe them) debts with amount, currency, due date, and note
- **Repayments** — record partial or full repayments; balance is recomputed automatically
- **Statuses** — `ACTIVE`, `OVERDUE` (due date passed, balance remains), `SETTLED` (fully repaid); derived live, never stored
- **Currencies** — UZS (0 decimal digits), USD and EUR (2 digits); amounts stored as integer minor units; currencies are never mixed in totals
- **Home** — receivable / payable / net per currency, overdue and due-soon lists, recent debts
- **Insights** — per-currency summary, repayment-by-month chart, top outstanding contacts
- **Activity** — durable audit trail of every create, edit, repay, settle and delete
- **Settings** — language (English / Uzbek Latin), theme (system / light / dark), default currency, reminder time, due-soon threshold
- **Backup** — CSV ledger export and versioned JSON backup/restore via the Storage Access Framework; no broad storage permission
- **Reminders** — optional WorkManager-based local notifications for due debts (Android 13+ notification permission requested contextually)

## Architecture

- **Language:** Kotlin, Jetpack Compose (Material 3)
- **DI:** Hilt
- **Database:** Room + KSP, single database, explicit schema versioning
- **Preferences:** DataStore Preferences
- **Background work:** WorkManager (Hilt worker factory)
- **Async:** Kotlin coroutines + Flow / StateFlow
- **Package layout:** `core` (money, dates, design system), `data` (Room, DataStore, repositories), `domain` (pure business rules), `feature` (screens + ViewModels), `ui` (theme + components), `navigation`, `di`

## Money handling

All amounts are stored as `Long` integer minor units (cents for USD/EUR, 1 for UZS). Parsing uses `BigDecimal` with `RoundingMode.UNNECESSARY` — values that cannot be represented exactly in the currency scale are rejected, never silently rounded. No `Float` or `Double` is ever used for money. Different currencies are never summed together.

## Requirements

- **minSdk:** 24
- **targetSdk:** 37
- **compileSdk:** 37
- **Permissions:** `POST_NOTIFICATIONS` only (requested at runtime when reminders are enabled). No `INTERNET`, no contacts, no storage permission.
- **Java:** 11 bytecode with core-library desugaring

## Build

```
# Debug build
./gradlew :app:assembleDebug

# Unit tests
./gradlew :app:testDebugUnitTest

# Lint
./gradlew :app:lintDebug

# Release (unsigned; supply your own signing config)
./gradlew :app:assembleRelease
```

## Permissions & privacy

- The app does **not** request `INTERNET`, `READ_CONTACTS`, or any broad storage permission.
- Cloud auto-backup is disabled (`android:allowBackup="false"`); the Room database, DataStore preferences, and files are excluded from both cloud backup and device transfer.
- Exported files (CSV / JSON) are plain text and **not encrypted**. Store them somewhere safe and delete them when no longer needed.
- No financial data is logged or sent off the device.

## Localization

English and Uzbek Latin (`uz-Latn`). All user-visible strings are externalized in `res/values/strings.xml` and `res/values-uz/strings.xml`.

## Known limitations

- No app lock / biometric authentication (planned post-MVP)
- No multi-device sync (by design — offline only)
- Release APK is unsigned; a developer-supplied signing config is required for Play publishing
- No instrumented tests beyond the template (Room schema is exported to `app/schemas/` for migration testing)

## License

Private / portfolio project. No license file included.
