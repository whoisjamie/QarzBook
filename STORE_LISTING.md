# QarzBook — Google Play Store Listing Draft

## App Information

**App Name:** QarzBook  
**Package Name:** `uz.neopulsar.qarzbook`  
**Category:** Finance / Productivity  
**Content Rating:** Everyone  
**Price:** Free  
**In-App Purchases:** None  
**Ads:** None

---

## Short Description (max 80 characters)

Track who owes you and who you owe — 100% offline, no account needed.

---

## Full Description

### Take control of your personal debts — offline, private, and simple.

QarzBook is a personal debt ledger that helps you track who owes you money and who you owe, all without creating an account, connecting to the internet, or sharing your data.

### Key Features

- **Debt tracking:** Record money you lent (others owe you) or borrowed (you owe others) with amount, currency, due date, and note
- **Partial repayments:** Record payments of any amount; the remaining balance is calculated automatically
- **Multiple currencies:** UZS, USD, and EUR supported — amounts are stored as exact integer units; currencies are never mixed
- **Derived statuses:** Active, Overdue, and Settled are computed live — never stored as stale flags
- **Home overview:** See receivables, payables, and net position per currency at a glance
- **People directory:** View per-person totals separated by currency
- **Insights:** Currency selector, repayment-by-month chart, top outstanding contacts, and ledger health
- **Activity log:** A durable audit trail of every create, edit, repay, settle, and delete
- **Reminders:** Optional local notifications for debts that are due (Android 13+ permission requested only when enabled)
- **Export/Import:** CSV ledger export and versioned JSON backup via Android Storage Access Framework
- **Settings:** Language (English / Uzbek Latin), theme (system / light / dark), default currency, reminder time

### Privacy First

- No account, no server, no internet — the app works fully offline
- No contacts, location, or storage permissions
- Cloud backup is disabled; your data stays on your device
- Exported files are plain text — store them somewhere safe

### Supported Languages

English and Uzbek Latin (oʻzbekcha)

---

## Screenshots Checklist

1. **Home screen** — light theme, showing receivables/payables/net with sample debts
2. **Home screen** — dark theme
3. **Debts list** — with filter tabs, search, and sort dropdown
4. **Add Debt form** — direction selector, amount input, currency chips, person picker
5. **Debt detail** — with repayment progress bar and payment history
6. **Record repayment sheet** — amount input, date picker, pay-full button
7. **People directory** — with filter pills and person cards showing balances
8. **Person detail** — per-currency totals and debt list
9. **Insights** — metrics, charts, counterparty exposure
10. **Settings** — language, theme, currency, reminders, export/import

Each screenshot should include both light and dark theme variants where applicable.

---

## Feature Graphic

- **Size:** 1024 × 500 px
- **Background:** Emerald green (#176B52) or dark variant (#101714)
- **Content:** QarzBook app icon + "Track debts offline. Private. Simple." tagline
- **No text that requires localization** (use English only)

---

## App Icon

- Adaptive icon with emerald (#176B52) background and white "Q" foreground
- Provided for all densities (mdpi through xxxhdpi)
- Monochrome variant for Android 13+ themed icons

---

## Privacy Policy

Available at: `PRIVACY_POLICY.md` in the repository  
Host the text on a public URL for the Play Store listing.

---

## Data Safety Section (Google Play)

- **Data collected:** None
- **Data shared:** None
- **Data safety:** No data is collected or shared; all data remains on-device
- **Account required:** No
- **Internet required:** No

---

## Release Checklist

- [ ] App icon updated (emerald + white "Q")
- [ ] ProGuard/R8 enabled for release
- [ ] versionCode incremented (current: 1)
- [ ] versionName updated (current: 1.0)
- [ ] Privacy policy published
- [ ] Screenshots captured for all phone form factors
- [ ] Feature graphic created
- [ ] Release build signed with developer's keystore
- [ ] Tested on API 24 (minSdk) and API 37 (targetSdk)
- [ ] Tested in light, dark, and system themes
- [ ] Tested in English and Uzbek Latin
- [ ] Tested offline (airplane mode)
- [ ] Notification permission flow tested
- [ ] Export/Import round-trip tested
