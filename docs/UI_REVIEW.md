# QarzBook UI review

Reviewed on 25 October 2026 against all nine distinct supplied Stitch designs, while retaining the newer purple brand.

Open [the screenshot gallery](screenshots/index.html) for all sixteen captures. All names and financial figures are test fixtures; production startup does not insert sample records.

## Complete app screens

Home, new debt, debt details, repayment preview, settlement, filtered ledger, insights, person details, settings, dark appearance, Uzbek settings, and dark Uzbek home were captured from the instrumented user flow. The flow also checks draft restoration, overpayment rejection, payment editing, settlement, search, and intentional deletion.

## Component checks

Images 09–12 exercise populated dashboard sections, repeated debt entries across sections, narrow layouts, dark Uzbek text at 150% font scale, and adaptive actions. They use an isolated Compose host without the application scaffold. Its system-bar framing is not representative of full app screens.

## Visual decisions

- Retain the current purple palette, with coordinated neutral surfaces and lighter dark-theme accents.
- Keep monetary values readable on their own lines and currency totals separate.
- Use consistent cards, spacing, status labels, progress indicators, and useful empty states.
- Stack dashboard actions and totals when width or text scaling requires it.
- Remove fabricated analytics, inactive controls, and unsupported security claims from design-derived flows.

## Verification boundary

All 73 unit tests and 26 emulator tests pass. Debug and unsigned release builds pass, with zero lint errors and twelve warnings per variant. See [implementation status](IMPLEMENTATION_STATUS.md) for the exact command, warning categories, functionality changes, and remaining physical-device acceptance work. These screenshots are a review record, not proof of every Android version, device size, or accessibility service.
