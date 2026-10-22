# QarzBook — Ready-to-Paste OpenCode Prompts

Use these in an OpenCode session opened at the EXISTING Android Studio project root. Read `AGENTS.md` and `QARZBOOK_SPEC.md` first. If the repo lacks these files, add them before starting (merge—not overwrite—an existing AGENTS.md). Do NOT run the numbered prompts indiscriminately: the current repository state determines the next incomplete task.

## Prompt 00 — Audit existing project (RUN FIRST)

```text
You are the lead Android engineer for QarzBook, an offline native Kotlin + Jetpack Compose debt tracker. This is an EXISTING Android Studio project, NOT a new project. First read AGENTS.md and QARZBOOK_SPEC.md if present. Inspect the repository before editing any code: git status, Gradle wrapper, settings.gradle(.kts), module build files, version catalogs, manifest, Kotlin sources, resources, assets, design references, databases, tests, and current documentation. Do not assume the repo is empty or that any earlier development has been done.

Produce an accurate inventory of what works, what is incomplete, what is broken, and what is absent; check the current Android SDK/Gradle/Kotlin/Compose compatibility without gratuitous upgrades. Try the existing debug build and unit tests if the environment allows. Record the findings and phased gap analysis in docs/IMPLEMENTATION_STATUS.md (create it if missing). Preserve pre-existing user changes and all working code. Determine the FIRST genuinely incomplete milestone and its prerequisites. Explain the exact files you would touch and the verification steps. For this audit task, do not implement features or rewrite the project. End with a recommended next prompt and blockers, if any. Do not claim a successful build unless you ran it.
```

## Prompt 01 — Resume and establish the foundation

```text
Continue the existing QarzBook Android Studio project. Read AGENTS.md, QARZBOOK_SPEC.md, docs/IMPLEMENTATION_STATUS.md and the current source tree. Never replace/recreate the project, namespace, applicationId or working modules. Verify which of the following is genuinely missing, then implement ONLY missing foundational pieces: compatible stable Compose Material 3, Navigation Compose, Hilt, Room with KSP, DataStore, WorkManager, Kotlin coroutines/Flow; repository interfaces; consistent project package organization; app theming with QarzBook light/dark colors; app navigation shell; onboarding-complete/default currency/locale/theme preferences; safe splash/start destination; and basic empty screens for Home, Debts, People, Insights and Settings. Use a single app module unless the repository has a working modular setup. No fake demo debts in production, no authentication or backend, no unnecessary permissions. Respect already-installed dependency versions and version catalog. Add previews and tests where practical. Ensure a clean debug build and update docs/IMPLEMENTATION_STATUS.md with exact work and verification. If the foundation already exists and works, skip it and report the next gap instead of refactoring for its own sake.
```

## Prompt 02 — Build the financial engine and Room persistence

```text
Inspect QarzBook's existing data/domain implementation and fill ONLY missing pieces. Implement Person, Debt and Repayment persistence using Room with proper relations, FK constraints, indexes and safe explicit migrations. Build repository interfaces and implementation with StateFlow/Flow for live screen updates. Debt direction is LENT (person owes user) or BORROWED (user owes person). Store money in Long integer minor units with per-currency scales, UZS=0 and USD/EUR=2. Never use Double/Float for money, never implicitly convert or add different currencies. Outstanding = principal - sum(repayments); validate positive amounts, no overpayment, no balance underflow, no overflow, no edit of principal below repaid total, no change of currency after repayments. Compute SETTLED/OVERDUE/ACTIVE dynamically based on balance and local date. Implement atomic repayment creation and financial totals. Make deletion policies explicit and safe. Add unit/instrumented tests for amounts, mixed currencies, date rollover, repayment partial/full, overpayment, edits and Room relations. Integrate the repositories with existing ViewModels but do not create unrelated UI redesigns in this milestone. Run actual build/tests, fix issues and update implementation status.
```

## Prompt 03 — Build premium functional Compose screens

```text
Inspect existing QarzBook UI and any supplied Google Stitch exports/assets; use them as the primary visual references when present, otherwise follow QARZBOOK_SPEC.md. Implement and connect the missing major screens using native Jetpack Compose Material 3: Home overview, Debts list with tabs/search/filter/sort, Add/Edit Debt full form, Debt Details, Record Repayment sheet, settlement success, People list, Add/Edit Person and Person profile. Build each view around real Room repository data and ViewModel StateFlow, not hardcoded demo financial data. Use QarzBook light/dark design tokens, generous spacing, 48dp touch targets, proper edge-to-edge insets, clear direction/status labels, amounts and currency per record, polished empty/error/form-validation states, accessible semantics and navigation. Make one complete end-to-end flow work first: create person -> lend money -> view debt -> record partial payment -> observe correct balance everywhere -> settle. Preserve working screens. Add Compose previews with fake data that never populates the production database. Build and test then update docs/IMPLEMENTATION_STATUS.md.
```

## Prompt 04 — Insights, activity, search and reminders

```text
Resume from the repository's documented state; inspect what already exists and implement the remaining functional QarzBook features. Build an Insights screen with a currency selector, receivables/payables, net position, repaid totals, active/overdue/settled counts, a simple Compose Canvas chart, repayment trend and top outstanding contacts. All figures must be computed accurately from actual Room data; do not mix currencies. Add a durable activity history (or adapt existing event model) for debt creation, repayments and settlements, with grouping/filtering. Implement search/filter/sort for debt and people lists. Create Upcoming/Overdue payments view and optional WorkManager best-effort local reminders, using a user-chosen reminder time, safe notification channels and Android 13+ POST_NOTIFICATIONS permission requested only when reminders are enabled. No internet, cloud push or guaranteed exact delivery claims. Verify refreshing after edits/repayments, overdue across date changes, empty data, locales, themes and process restoration. Add targeted tests, run build and update implementation status.
```

## Prompt 05 — Settings, bilingual UX and local backup

```text
Inspect QarzBook settings/storage state and implement remaining missing pieces without rewriting existing working flows. Create a full Settings screen with language (English / Uzbek Latin), primary currency (UZS default), theme (system/light/dark), reminder preferences, privacy/data management and About. Move all hardcoded UI strings into resources and supply meaningful Uzbek Latin translations, including plural/error and longer-label layouts. Build manual export through Android Storage Access Framework: CSV ledger export and versioned JSON complete backup. Implement robust versioned JSON import with schema validation, relational integrity checks, explicit replace confirmation and a Room transaction so failed imports leave old data unchanged. No broad storage permissions. Financial exports may be plaintext; warn that exported files are sensitive and not automatically encrypted. Confirm the app does not inadvertently back up private Room data to cloud (review manifest/data extraction/backup rules). Do not claim encrypted storage unless actually implemented. Optional authentic BiometricPrompt device lock can be tackled as a separate follow-up after the MVP is complete. Add backup round-trip and malformed-data tests; build, verify and update implementation status.
```

## Prompt 06 — Quality and regression audit

```text
Act as an Android staff-level reviewer for the existing QarzBook codebase. Read AGENTS.md, QARZBOOK_SPEC.md and implementation status. Inspect git diff and project tree. Run available Gradle assembleDebug, unit tests, lint and relevant instrumented tests if an emulator/device is present. Fix bugs with minimal scoped edits: inconsistent balances, payment races, broken Room migrations, hidden currency conversion, locale parsing, incorrect overdue dates, duplicate contact issues, lifecycle collector leaks, navigation back-stack problems, system insets, keyboard overlap, accessibility touch targets, unresponsive buttons, crash paths and dark-theme contrast. Remove production mocks and fake screens. Add tests for every discovered business-rule bug. Never hide failures or disable tests just to make build green. Update README and docs/IMPLEMENTATION_STATUS.md with executed commands, results, remaining risks and incomplete issues. Do not begin Play publishing until the app is verified.
```

## Prompt 07 — Google Play readiness and portfolio documentation

```text
Prepare the existing QarzBook app for a first Google Play release without uploading anything or using publishing credentials. Inspect actual Android build config and current Play policy requirements; do not hardcode guessed SDK versions. Verify app name, stable applicationId, versionCode/versionName, icon/adaptive icon, launch theme, permission minimization, target SDK compliance, release build configuration, no debug logging of financial data, data safety/privacy statements consistent with the real implementation, local backup/cloud auto-backup behavior and tested offline operation. Prepare draft store listing short/long description, screenshots checklist, feature graphic specifications, privacy policy text that matches app behavior, QA/release checklist and reproducible build instructions. Include a portfolio README describing architecture, screenshots, testing and key engineering decisions. Do not invent signing keys, certificates, publication outcomes or completed checks. Build a release candidate if possible, report exact commands/results and update implementation status.
```

## Prompt 08 — General autonomous continuation (for later sessions)

```text
Continue developing QarzBook from its CURRENT repository state; do not start over. Read AGENTS.md, QARZBOOK_SPEC.md, OPENCODE_PROMPTS.md, docs/IMPLEMENTATION_STATUS.md, git status and the codebase. Reassess any stale status claims against actual code and build/tests. Identify the earliest missing or broken requirement that blocks a complete usable MVP. Implement that requirement fully (data, ViewModel, Compose UI, navigation, tests as applicable), preserving working code and user changes. Avoid unrelated redesigns and dependencies. Run feasible verification and fix failures attributable to your changes. Update implementation status and report files changed, functioning user flow, test results, blockers and next task. If everything needed for MVP is complete, do not invent scope; perform a focused final QA review and report outstanding release items.
```

## Optional — autonomous multi-milestone mode

```text
Read all QarzBook repository instructions and audit implementation status. Work autonomously toward the next stable MVP release in logical milestones rather than asking me for approval after every routine code change. Preserve existing code and complete or verify foundations -> financial engine -> functional screens -> insights/reminders -> settings/export -> QA. After EACH milestone run verification, update docs/IMPLEMENTATION_STATUS.md, and keep the app buildable. Do not proceed past a broken build or unresolved critical data-integrity issue. Ask me only when a product decision, unavailable critical design asset, destructive data operation, or credentials truly require my choice. Never reset the project, delete uncommitted changes, generate signing secrets, or publish to Play. When context or time runs out, leave precise progress and next steps in the status file so a later session can resume safely.
```

## Workflow recommendation
1. Put AGENTS.md and QARZBOOK_SPEC.md at repository root (merge with existing files if they already exist).
2. Store this file at repository root as OPENCODE_PROMPTS.md.
3. In terminal: `cd <your-existing-Android-Studio-project>` then `opencode`; optionally run `/init` to adapt project-specific instructions, reviewing changes to AGENTS.md.
4. Paste Prompt 00 to audit. After reading its gap analysis, paste the stage prompt matching the NEXT incomplete requirement; or use Prompt 08 for automatic one-milestone continuation.
5. Before starting a new session, ensure status doc is updated and review git diff. Commit deliberately at stable milestones if desired.
