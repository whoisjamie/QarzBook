# QarzBook — implementation status

Updated: 2026-10-25. Modernization implemented and verified on the review emulator.

## Scope and preserved conventions

Reviewed the existing project, specification, prompts, build configuration, tests, database, localization, privacy configuration, and all nine distinct supplied Stitch designs. The smaller archive duplicates four designs. Design copy is reference material, not authorization for network features or unsupported security promises.

The newer purple brand takes precedence over the older emerald specification. Existing Android Studio project, namespace/application ID, Gradle wrapper, signing setup, Room schema v1, single module, Hilt, Navigation Compose, DataStore, and WorkManager are retained. No backend, account system, analytics, or runtime network dependency was added. No commits were created. Existing untracked `.idea` files were left alone.

Working Hilt/single-module/JUnit4 conventions take precedence over generic skill examples suggesting Koin, module splitting, or JUnit5. The original status file is preserved in `PREVIOUS_IMPLEMENTATION_STATUS.md`; historical claims there are not fresh verification.

## Completed product changes

| Area | Implemented behavior |
| --- | --- |
| Design system | Restrained purple light/dark surfaces, consistent card borders/radii/spacing, full-value monetary text, accessible section headings, improved startup/launcher icon and native Insights icon. |
| Dashboard | Correct lend/borrow actions, adaptive stacked actions and balance tiles on narrow/large-font layouts, currency-scoped totals/lists, useful links to due dates and activity, unique keys when the same debt appears in multiple sections. |
| Ledger | Name/note search, direction/status/currency filters, clear filters, meaningful sorting, real loading/empty/no-result states. Amount sorting groups currencies instead of comparing incompatible values. |
| Debt forms | Scrollable with keyboard insets; explicit person selection; correct navigation direction/person arguments; original creation date for historical entries; saved draft fields; save opens the new debt detail. Owner is visibly locked during edits because the existing repository does not transfer debts between people. |
| Debt details | Safe zero/full progress, complete monetary values, explicit settlement state, payment history, guarded mutations and destructive confirmations. |
| Repayments | Partial/full payments, 25/50/full draft presets, balance preview, editable payment amount/date/note, retained drafts, overpayment/date validation, consistent activity and balance updates. Full preset requires submission. |
| People | Name/phone search, useful directory counts, lent/borrowed filters based on direction-specific outstanding amounts, visible errors, person-scoped Add debt action. |
| Due dates | New Upcoming screen showing unsettled dated debts, date ordering, overdue/due-soon distinction. Statuses refresh on foreground entry and around midnight without a database write. Clock follows system time-zone changes. |
| Insights | Real per-currency exposure chart, separate received/paid series, inclusive 7/30-day and 6/12-month windows across month/year boundaries, currency-isolated results, clickable people/debts. Removed fabricated metrics and no-op actions. |
| Settings | Separate General, Theme, Reminders, Data, and Privacy pages; system/English/Uzbek language selection; accurate onboarding selection; export/import busy state; honest local-storage and plaintext-export copy. |
| Localization | English/Uzbek keys and format arguments match; proper plural resources for debt/payment counts and reminder intervals. Both languages remain bundled for offline language switching. |

## Completed correctness and backup changes

- Fixed UTC date-picker conversion, stale date-derived statuses, invalid zero-weight progress, duplicate lazy-list keys, and forms that could lose drafts on recreation.
- Exact integer parsing rejects malformed punctuation grouping and excess decimal precision; invalid typed characters are no longer silently stripped into a different amount.
- Checked currency-total capacity prevents aggregate `Long` overflow. Financial percentages/presets use exact intermediate arithmetic; floating point is confined to chart drawing.
- Debt edits cannot set a due date before creation, reduce principal below repayments, or change currency after repayments. Payment edits validate available balance excluding the existing payment. Repository mutations remain transactional.
- JSON backup v2 retains record IDs, timestamps, and audit history. Replace preserves IDs; Append allocates/remaps IDs. Version 1 imports remain readable.
- Backup parsing rejects missing arrays, fractional/overflowing integers, invalid dates/references/IDs, unknown currencies/directions, and overpaid debts before a transaction commits. A damaged Replace leaves the ledger intact.
- Backup/CSV snapshots are transactionally consistent. Import has a 20-million-character limit. Preferences intentionally remain device-local. Appending the same backup twice intentionally creates duplicate records.
- Cloud backup remains disabled and unnecessary permissions remain absent. No app-managed encryption or app lock is claimed.

## Verification

Final combined command completed successfully:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest :app:assembleRelease :app:lintRelease --console=plain
```

Result: **BUILD SUCCESSFUL in 1m 36s**, 149 actionable tasks (53 executed, 96 up-to-date).

- JVM: **73 tests, 0 failures, 0 errors, 0 skipped** across 11 suites.
- Emulator: **26 tests, 0 failures, 0 errors, 0 skipped**.
- Debug and release lint: **0 errors, 12 warnings each**. Per variant: 1 redundant label, 1 AGP update advisory, 2 Gradle dependency advisories, 2 newer-version advisories, 4 unused resources, and 2 KTX suggestions. No toolchain-wide upgrade was made.
- `git diff --check`: passed.
- English and Uzbek: 232 matching named resources and resource types; format-argument parity checked during implementation.
- Merged manifest reviewed: no internet, contacts, or broad storage permission; cloud backup remains disabled.

Artifacts: [`app-debug.apk`](../app/build/outputs/apk/debug/app-debug.apk), [`app-release-unsigned.apk`](../app/build/outputs/apk/release/app-release-unsigned.apk), and [screenshot gallery](screenshots/index.html). See [UI review notes](UI_REVIEW.md) for capture conditions.

Emulator: dedicated `QarzBook_UI_Review`, Android 16 / API 36.1, arm64, Pixel 6 profile. Unit/instrumented test fixtures are never inserted by production startup. UI tests create and remove their own person/debt through the interface; component fixtures never touch Room.

Checks include money parsing/formatting, domain invariants, date/time-zone rollover, chart range boundaries, backup compatibility/validation, Room mutations and rollback, full create → overpayment rejection → partial repayment → edit → settlement → filter/person cleanup flow, activity recreation with drafts, duplicate dashboard section keys, narrow layouts, large text, and light/dark/Uzbek rendering. Settings language/theme round-trip is part of the UI flow.

During verification, the old Espresso runner failed on the modern emulator's removed reflective input API. Only Android test dependencies were updated to stable Espresso 3.7.0 / AndroidX test JUnit 1.3.0, following the [official AndroidX Test release notes](https://developer.android.com/jetpack/androidx/releases/test). UI selectors were corrected to target the repayment sheet and selectable filter chip rather than background buttons or matching debt cards. A real narrow/large-font action-wrapping issue was found by screenshot inspection and fixed.

## In progress / blockers

No implementation or verification task is currently in progress. No build blocker remains. Release acceptance items are listed below; the unsigned APK is not a published or signed release.

## Changed-file map

- `ui/theme`, `ui/components`, `ui/QarzBookApp.kt`, launcher resources: shared appearance and responsive UI.
- `feature/home`, `debts`, `people`, `insights`, `upcoming`, `activity`, `settings`, `onboarding`, and `navigation`: screens, interactions, state, and routes.
- `core/time`, `MainActivity.kt`, and `di/RepositoryModule.kt`: local-date refresh and clock wiring.
- `domain/debt`, `domain/money`, domain models/repositories, `data/repository`, and DAO files: financial invariants, payment edits, and transactional access.
- `data/export`: versioned backup compatibility, validation, ID mapping, and consistent snapshots.
- `data/prefs`, locale wrappers, English/Uzbek resources, and `app/build.gradle.kts`: system locale and offline language availability.
- Unit and Android test source trees plus `gradle/libs.versions.toml`: regression coverage and compatible Android test dependencies.
- `README.md`, this report, `UI_REVIEW.md`, screenshot gallery, and preserved previous report: handoff documentation.

## Pending / limitations

- Signed physical-device acceptance and publishing remain developer-owned. Unsigned release output is not a Play submission.
- Android 24–35/37 device coverage, tablets, landscape, TalkBack, OEM power-saving behavior, and long-running reminder delivery require device QA; emulator tests do not establish these.
- Reminders use WorkManager and are best effort, not exact alarms. No automatic external messaging is implemented.
- App lock and app-managed database encryption remain post-MVP. Manual exports are plaintext. No sync or FX conversion is provided; supported currencies remain UZS/USD/EUR.
- Version 1 backups cannot recover metadata absent from their original format.

## Next recommended milestone

Install the debug build on a physical device for acceptance, then supply release signing and perform signed release testing. Optional app lock should be a separate, genuinely enforced feature after this acceptance pass.
