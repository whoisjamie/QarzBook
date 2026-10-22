# QarzBook — Repository Instructions for OpenCode

This file governs changes in this repository. QarzBook is a fully offline, privacy-first Android debt ledger built with Kotlin and Jetpack Compose.

## Absolute first step: understand what exists
- Inspect repository layout, build configuration, existing features, design assets, tests, Git status, and documentation before editing.
- Preserve the existing Android Studio project, namespace, applicationId, signing setup, Gradle wrapper, and working functionality. Do not scaffold a replacement project or mass-rename packages.
- If an instruction conflicts with established working project conventions, explain the conflict, retain the working approach unless necessary, and document the decision.
- Do not overwrite any existing `AGENTS.md` contents blindly; merge compatible rules if installing these instructions into an existing repository.
- Do not delete, revert, or overwrite user changes. Do not create commits unless asked. Never print or commit secrets.

## Product requirements
- No sign-up, backend, Firebase, analytics SDK, ads SDK, bank integration, or required internet connection.
- Essential features work offline: people, lent/borrowed debts, partial repayments, statuses, search, insights, local reminders, settings, and export/import.
- Uzbek Latin and English, default UZS, optional USD/EUR and additional configured currencies. NEVER sum different currencies without a user-defined conversion rule. MVP omits FX conversion.
- Direction is from the user's perspective: `LENT` = other person owes user; `BORROWED` = user owes other person.
- Outstanding amount = principal minus valid repayments. Never allow negative outstanding, repayments over balance, or a principal edit below total repayments.
- Use integer minor units (`Long`) and per-currency scale: UZS 0; USD/EUR 2, using exact parsing/formatting without floating-point finance math. Check overflows. Persist ISO currency codes.
- Derived statuses: `SETTLED` if outstanding is zero, otherwise `OVERDUE` if due date is earlier than current local date, else `ACTIVE` (with optional due-soon UI classification). No permanent stored status that can become stale.
- Accurate dates, time zones, reminders, empty states, dark theme, system insets, and accessibility.
- Sample names and financial figures are preview/test fixtures ONLY, not automatically inserted into a real user's financial ledger.

## Technical direction
- Kotlin, Jetpack Compose Material 3, MVVM with unidirectional data flow, StateFlow, coroutines, Room, KSP, DataStore, Hilt, Navigation Compose, WorkManager.
- Prefer a SINGLE app module with cohesive `core`, `data`, `domain` (for nontrivial calculations), and `feature` packages. Do not introduce a multi-module setup without compelling need.
- UI must not access Room DAOs/DataStore directly; use repositories and ViewModels. Keep domain rules testable without Android dependencies.
- Keep schema changes migrated explicitly; never use destructive migration for user data.
- Use `@Transaction` or equivalent safe transactions for mutations affecting multiple tables and invariants; enforce Foreign Keys and unique indexes where appropriate.
- Avoid new dependencies when AndroidX or platform tools are sufficient; respect the project's existing dependency versions and use compatible stable versions. Prefer version catalog if present; do not upgrade the whole toolchain without reason.
- Implement Compose UI from the provided Stitch references if present. If they are absent, use the product design spec. Never claim to have seen unavailable screens.
- Colors: light primary `#176B52`, background `#F8FAF9`, surface white; dark primary `#69D7A8`, background `#101714`, surface `#19231E`. Premium minimalist appearance, 20dp horizontal margins, 8dp grid, 48dp touch targets. Avoid hardcoded colors or text in screens.
- Localization: externalize visible strings, English + Uzbek Latin. Respect system locale and font scale. Use locale-safe money presentation.
- No unnecessary permissions: NO contacts or general storage permissions. POST_NOTIFICATIONS only for optional local reminders on applicable Android versions. No INTERNET permission unless a reviewed feature explicitly needs it.
- Protect private data: don't log names, phone numbers, balances, or exported payloads; review Android backup defaults. Prefer disabling cloud auto-backup of financial records by default so 'local only' remains truthful. Warn clearly that user-made exported files may be unencrypted.
- Optional app lock must be genuinely enforced, not a fake toggle. Implement after core MVP; never invent encryption/security guarantees.

## Financial invariants
- Loans and repayments retain original currency. A repayment cannot change currency independently.
- All amounts positive; zero is valid only for derived outstanding balance, not newly created principal or payment.
- Editing/deleting records must be intentional, confirmed when destructive, and preserve consistency.
- Financial metrics are filtered by currency. For sample UZS data: receivable 2,100,000; payable 950,000; net +1,150,000 UZS; $120 USD receivable separately.
- Adding/editing/deleting payment updates debt details, home totals, people totals, activity, and insights consistently.

## Working method
1. Read `QARZBOOK_SPEC.md` and `OPENCODE_PROMPTS.md` if present.
2. Inspect `git status`, existing modules, dependency declarations, code, tests, and any `design/` assets.
3. Maintain `docs/IMPLEMENTATION_STATUS.md` with completed, in-progress, pending, blockers, and exact verification results. Read it at the start of each work session.
4. Prioritize the earliest missing dependency in the milestone plan, not blindly the next numbered prompt. If a feature is already complete, verify and skip it.
5. Make small, coherent changes. Implement real functionality; no TODO buttons, fake repository responses, or mock data in production flows.
6. After each milestone, run available Gradle build/test/lint tasks (e.g., `./gradlew :app:assembleDebug :app:testDebugUnitTest`; adjust for actual modules). Fix failures caused by your changes. If Android SDK or tooling is unavailable, say exactly which commands were attempted and why they could not run.
7. When done, report changed files, user-visible behavior, commands/results, known limitations, and next recommended milestone.
8. Never claim tests or builds passed if they were not run.
