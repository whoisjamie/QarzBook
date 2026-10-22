# QarzBook — Implementation Product Specification

## Goal
Ship a polished, offline-only Android personal debt manager to Google Play, suitable for a professional Kotlin/Jetpack Compose portfolio. Keep a working application after every milestone. Existing repository code takes priority over greenfield scaffolding, provided functionality matches this spec.

## Main flows
1. First launch -> optional three-page onboarding -> language/currency/theme setup -> home; no registration.
2. Home -> Add Debt -> choose "I lent" or "I borrowed" -> select/create person -> enter positive amount and currency -> optional due date/note -> save -> detail.
3. Debts -> filter/search/sort -> debt detail -> record partial/full repayment -> refreshed balances, timeline and status.
4. People -> profile -> active/settled debts -> person totals separated by currency.
5. Insights -> currency selector -> receivables/payables, activity by month, counts, overdue and top contacts from local data.
6. Settings -> locale/theme/default currency/notifications/export/import -> optional app lock after MVP.

## Navigation / screens
- Bottom navigation: Home, Debts, People, Insights.
- Add Debt floating action button.
- Settings accessible from Home; detail screens use normal back navigation.
- Screens: Splash/theme startup, Welcome/Onboarding (skippable), Initial Setup, Home, Debts List, Add/Edit Debt, Debt Detail, Repayment Sheet, Settlement State, People Directory, Person Detail, Add/Edit Person, Insights, Activity, Upcoming, Search/Filters, Settings, Appearance, Reminder Settings, Data Management/Export/Import, and optional App Lock.
- Do not build 24 disconnected static mock screens; prioritize navigation and end-to-end working flows.

## UI design
- Premium minimal financial app: emerald green accent, warm neutral light surfaces, near-black dark surfaces, generous spacing, subtly rounded cards.
- Light: primary #176B52, background #F8FAF9, surface #FFFFFF, text #18231F, secondary #66746D, positive #16845F, negative #BF5349.
- Dark: primary #69D7A8, background #101714, surface #19231E, text #F2F7F3, secondary #A2B0A7, positive #72DAAE, negative #F18F83.
- Default 393x852 dp; responsive 360–430dp+; horizontal 20dp padding; 8dp grid; cards 16dp radius; touch targets >=48dp; good TalkBack descriptions.
- Use Material 3 navigation bar, top app bars, modal sheets, filled/outlined text fields, date picker, snackbars, confirmation dialogs, app theme.
- Font: Manrope if legitimately available in project/assets; otherwise system sans with good tabular numeral typography; avoid remote runtime fonts.
- Generate @Previews for empty/populated light/dark key screens with fake preview data; production database must start empty.
- UI states: empty, loading where real, success, error, partially repaid, settled, overdue, no search results, permission unavailable.

## Data model and business rules
### Person
- id (generated stable ID), name (nonblank), optional phone, optional note, timestamps.
- No mandatory Android contact access.
### Debt
- id, personId, direction (`LENT` / `BORROWED`), currencyCode, principalMinor (positive Long), createdOn (LocalDate or epochDay), dueOn optional, note optional, created/modified event timestamps.
- Status is computed, not stored as a stale flag. Due-soon classification is relative to local date, configurable threshold if desired.
### Repayment
- id, debtId, amountMinor (positive Long, same debt currency), paidOn, note optional, created timestamp.
- Partial payments allowed, sum never exceeds original principal. Update balance atomically. For a settled loan, outstanding is zero. Explicit mark-settled should record a final repayment equal to outstanding, not silently erase it.
### Preferences
- locale (en / uz-Latn), theme (system/light/dark), defaultCurrency (UZS default), optional due reminder preferences, onboardingComplete.
### Activity
- Prefer a durable local audit/activity record for create/edit/repay/settle/delete operations; avoid duplicating financial balance as a source of truth.

### Precise currency handling
- Store smallest units: UZS has 0 fractional digits; USD/EUR have 2.
- Parse localized decimal input exactly via BigDecimal or validated digit normalization, convert to minor-unit Long with `RoundingMode.UNNECESSARY`; reject unsupported precision and overflow.
- Do not store money using Float or Double; never mix currencies in totals.
- Formatting example: `1 800 000 soʻm`, `$120.00`, `€150.00`; ensure locale-aware rendering without forcing UZS into decimal cents.
- Convert across currencies ONLY if a future explicit manual-rate feature is intentionally implemented and labelled as an estimate.

## Preloaded demonstration fixtures — only previews/tests
- Ali Karimov: LENT 2,500,000 UZS, repaid 700,000 UZS, outstanding 1,800,000 UZS, due 2026-11-12.
- Dilshod Rustamov: BORROWED 950,000 UZS, outstanding 950,000, due 2026-10-24.
- Madina Usmonova: LENT 120.00 USD, outstanding 120.00 USD, due 2026-11-01.
- Nargiza Ismoilova: LENT 300,000 UZS, outstanding 300,000, due 2026-10-10.
- With example date 2026-10-18, UZS LENT = 2,100,000, BORROWED = 950,000, UZS net = +1,150,000; USD LENT = 120 separately. Nargiza overdue.

## MVP capabilities
- Start with empty ledger and working setup, theme, localization, primary navigation.
- Contact CRUD, debt CRUD, payment recording, validation, search/filter/sort, accurately computed balances.
- Home financial overview showing selected currency and separate summaries for other currencies.
- Contacts and people profile with totals by currency.
- Insights using offline data, charts that cope with zero data and large values.
- On-device reminder preferences using WorkManager; use best-effort notifications and request Android 13+ notification permission contextually. Do not claim guaranteed exact wall-clock delivery.
- Manual export: CSV for human-readable ledgers; versioned JSON backup for round-trip complete restore, including IDs, relationships, payments and preferences if specified. Use Storage Access Framework, no broad storage permission. Validate and import transactionally to avoid partial data corruption; confirm replace vs merge policy (prefer explicit replace for MVP).
- App lock optional after MVP. If included, implement genuine BiometricPrompt/device credential gated entry and handle unsupported devices gracefully. No unsupported claim that biometric authentication alone encrypts the DB.
- Explicit privacy disclosure regarding local storage and manual exports. Review Android auto-backup policy to prevent inadvertent cloud upload.

## Acceptance tests
- A debt of 2,500,000 UZS plus repayments of 300,000 and 400,000 displays 1,800,000 remaining, everywhere.
- Paying exact remaining amount marks settled; overpayment, negative, zero, malformed decimal, too many fractional places, and Long overflow are rejected.
- Editing principal below repaid total is rejected. Currency changes after payments are prohibited unless an intentional recalculation/migration flow exists.
- Due date before today is overdue when balance remains; becoming fully paid overrides overdue to settled; date rollover recalculates when app resumes.
- Two debts in USD and UZS remain separate in all sums, charts, contact balances and net calculations.
- Deleting a person with debts uses an explicit safe policy and does not silently orphan debts.
- Room relations and cascading deletes work per stated policy; import malformed JSON rolls back without destroying old data.
- Fresh install works with zero records, no internet permission, no login, no crashes, dark/light/system theme.
- Notification denial does not block debt tracking; no contacts/storage permission required.
- Localization EN and Uzbek Latin, dynamic type, smallest supported viewport, edge-to-edge navigation, rotation/process recreation wherever applicable.

## Quality bar
- Buildable Android Studio project with no red source files or placeholder navigation screens.
- Tests for currency mathematics, balance invariants, statuses/dates, repository CRUD and migration, repayment atomics, export/import round trip.
- Sensitive data not logged or sent off device.
- README with scope, architecture, setup, commands, screenshots, permissions and known limitations. Developer can reproduce release build with their own signing config; do not create/invent keystore secrets.
