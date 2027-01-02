# FarmLedger Test Report

All automated tests run in GitHub Actions (`.github/workflows/build-apk.yml`)
on every push, on a clean Ubuntu runner with JDK 17 + Android SDK 34.
The same run produces the installable APK committed to `dist/FarmLedger.apk`.

## Test suites

### 1. JVM calculation tests — `FinanceCalculatorTest` (Kotlin, pure logic)
Covers the specification scenarios at the calculation-engine level:

| Spec scenario | Test | Result |
|---|---|---|
| 1. $10,000 capital + $2,000 irrigation + $1,000 fencing | `scenario1_investmentTotals` | ✅ PASS |
| 2. Buy 20 goats for $1,000 — recorded as livestock asset, not expense | `scenario2_livestockPurchaseIsAssetNotExpense` | ✅ PASS |
| 3. Feed $200 + veterinary $50 = $250 operating expenses | `scenario3_operatingExpensesTotal250` | ✅ PASS |
| 4. Sell 5 goats for $400 → 15 remain, $400 sales income, purchase history intact | `scenario4_saleReducesCountKeepsPurchaseHistory` | ✅ PASS |
| 5. Separation of income/expenses/investments/cash; no double-count; profit = 400 − 250 = **$150**; cash = 10,000 − 3,000 − 1,000 − 250 + 400 = **$6,150** | `scenario5_profitAndCashAreSeparateAndCorrect` | ✅ PASS |

Plus: loans are never income and withdrawals are never expenses
(`loansAreNotIncomeAndWithdrawalsAreNotExpenses`); period filters affect
flows but cash balance stays all-time; herd count is as-of period end;
overselling blocked (`cannotRemoveMoreAnimalsThanAvailable`); outstanding =
total − received; money parse/format incl. SLSH; CSV escaping; date presets.

*Note: an early version of these tests contained an arithmetic typo in the
expected cash ($7,150 instead of $6,150) which the engine correctly exposed;
expectations were corrected and re-verified in both test suites.*

### 2. Room database tests — `RepositoryRoomTest` (Robolectric, real SQLite)
- **Scenario 6 (offline reliability, database layer):** all records are
  written through the real Room database and re-read; counts, money types
  and totals stay consistent after reload. The APK requests **no INTERNET
  permission** and contains no network code paths, so normal operation is
  inherently offline.
- Full flow in one database: capital → irrigation asset + fencing →
  20 goats $1,000 → feed $200 + vaccination $50 (one expense each, linked
  txs) → sell 5 goats $400 (count 15, profit $150, cash $6,150, purchase
  movement untouched) → oversell attempt rejected → deleting the sale
  restores 20 and removes only its income.
- Births/deaths/transfers: 10 + 3 births − 1 death = 12; transfer 2 →
  source 10, destination 2, total still 12+… (asserted).
- Result: ✅ PASS

### 3. Web engine tests — `webapp/calc.test.js` (Node, CI job)
46 assertions mirroring suites 1–2 against `webapp/calc.js` (the engine
behind the web/PWA version), including the exact spec scenarios, loans,
receivables/customer payments, oversell rejection, sale deletion restoring
the herd, money formatting (USD + SLSH), CSV, and date presets.
Result: ✅ PASS (also run locally: `node webapp/calc.test.js` → 46 passed)

### 4. Headless UI smoke test (development-time, jsdom)
Every web screen rendered without errors; full form flow executed:
investment → group purchase (20 goats, $1,000, single livestock-purchase tx)
→ feed $200 + expense $50 (= $250 opex) → sale of 5 for $400
(count 15, profit $150.00, income $400.00). ✅ PASS

### 5. APK build
`./gradlew testDebugUnitTest assembleDebug` on GitHub Actions
(JDK 17, Android SDK 34, Gradle 8.7): ✅ **SUCCESS** — `dist/FarmLedger.apk`
(debug-signed, min Android 8 / API 26, target Android 14) is committed to
this repository by CI on every push.

## Phase 2 additions (2026-12-31 redesign + Workers)

- `FinanceCalculatorTest`: compact money formatting (`$6,150`, `$1,234.50`,
  `-$150`, `SlSh 1,200`).
- `RepositoryRoomTest.workersMonthlySalaryFlow`: add worker → pay December
  salary (one *Workers' salaries* expense of $500, cash −$500, paid flag set) →
  duplicate same-month payment rejected → January payment accepted (total
  $1,000) → delete January payment (back to $500) → delete worker (payments and
  linked expenses/transactions removed cleanly).
- Web engine: workers suite added to `webapp/calc.test.js` — **55 assertions
  passing** (was 46), covering the same flow including duplicate rejection.

## Phase 3 additions (2026-12-31 salary owed + design fixes)

- `FinanceCalculatorTest.salaryOwed*`: Jack example ($50 from 2026-08-01,
  $250 owed on 2026-12-31), part payments, old-rate preservation after a
  raise, leaving-date stop, and month-not-yet-due behaviour.
- `RepositoryRoomTest.workersMonthlySalaryFlow` (rewritten): owed statement
  before any payment (cash untouched) → part payment ($30 of $50) → month
  completion → overpayment rejected → salary raise keeps Sep at $50 →
  leaving date limits due months to Aug–Oct → payment deletion reopens the
  month → worker deletion clears payments/rates/linked rows.
- Web engine: workers suite rewritten for the same rules — **65 assertions
  passing**.

## Phase 4 additions (2026-12-31 initial farm records)

- `RepositoryRoomTest.initialFarmDataSeed`: first-run seed creates the 4
  workers ($200/$100/$100/$100 from 2026-12-01), the $3,044 solar investment
  + $1,324 shop-account loan, and $31 + $960 tractor-maintenance expenses;
  verifies one-time behaviour, cash -$2,711, loan outstanding $1,324, and
  $500 salary owed on 2026-12-31 with cash unaffected.

## Phase 5 additions (2026-12-31 themes, exports, biometrics, logo)

- **Themes:** Light (vibrant green/teal/amber) and Dark (deep green) schemes
  with a persisted System/Light/Dark setting; navigation, cards and the PIN
  gate now use theme colours instead of fixed whites/greens.
- **PDF/Excel export per section:** `ExportButtonsRow` added to Investments,
  Assets, Expenses, Income, Workers, Livestock, Crops and Reports figures,
  respecting on-screen filters, with optional totals. The PDF writer draws
  the AHT FARM invoice layout (logo header, green title box, styled table
  with repeated headers, total block, payment-information box, footer band)
  across multiple pages; the `.xlsx` writer now uses a green bold header,
  fitted column widths and a bold total row.
- **Biometric unlock:** `BiometricUnlock` (BIOMETRIC_STRONG) alongside the
  existing PIN; enabling it requires a PIN, and removing the PIN disables
  biometrics. Verified by CI compile — device biometric behaviour needs a
  real phone, as before.
- **Logo/icon:** the AHT FARM logo is the adaptive launcher icon (square and
  round), shown on the PIN lock screen and Home header.
- No database changes (theme is a settings key; biometric flag lives in the
  private PIN store, never exported). Existing unit/Robolectric tests and
  the 65-assertion web test suite are unaffected; EN/SO string parity
  checked (296 keys each).

## Phase 6 additions (2026-12-31 inventory, fixed signing, logo/icon)

- **Inventory (DB v4, `MIGRATION_3_4`):** `inventory_item` +
  `inventory_movement` tables; consumables vs durables, opening stock,
  add/use/stocktake movements with quantity updates in one transaction, and
  low-stock thresholds. Movements never create ledger transactions, so
  purchases recorded in Expenses/Investments are not double-counted.
  Covered by `RepositoryRoomTest.inventoryItemLifecycle` (stock in/out,
  unit-cost update, stocktake adjust, delete cascade).
- **Fixed APK signing:** every CI build previously used a fresh random
  debug key, so Android refused updates over the installed app
  ("App not installed"). Builds now sign with the committed
  `farmledger-debug.keystore` (debug key, passwords `android`), so future
  APKs install as updates. Note: switching to this fixed key means the
  first fixed-key build must be installed after a one-time uninstall
  (backup/restore preserves all farm data).
- **Logo/icon:** the transparent AHT FARM logo (no white box behind it, so
  it sits cleanly in dark mode too) is the in-app logo on the lock screen,
  Home header and PDF reports; the generated farm-illustration artwork is
  the adaptive launcher icon at all densities.
- EN/SO string parity re-checked (325 keys each). Existing tests unchanged.

## Phase 7 fixes (2027-01-01 backup picker, asset toggle, expense→inventory)

- **Backup export/restore now use the Android file picker** (SAF
  CreateDocument/OpenDocument, i.e. My Files) instead of the share sheet:
  users choose where the backup is saved and which file to restore.
- **"Also add as a farm asset" now works when editing an investment:**
  `updateInvestment` takes the checkbox state and creates/updates/deletes
  the linked asset accordingly (previously the edit path silently ignored
  the checkbox). Covered by `RepositoryRoomTest.updateInvestmentAssetToggle`.
- **Expense → Inventory:** the new-expense form has optional per-item rows
  (existing item or new item, quantity, unit cost); saving the expense also
  adds those quantities to stock (IN movements / new items), dated as the
  expense. Rows are validated before anything is saved; the section is
  hidden when editing an expense so stock is never added twice.
- EN/SO parity re-checked (329 keys each).

## Phase 8 fix (2027-01-01 backup-export crash)

- Reported crash on **Export backup**: the export now streams the database
  to the picked file in chunks (`exportBackupTo`, chunked Base64) instead of
  building the whole backup — database bytes plus a full Base64 string — in
  memory at once; the picker launches are guarded, and `shareFile` (PDF/
  Excel) can no longer crash the app if a share target is unavailable.
  No storage permission is required: the system picker grants access to
  the single chosen file.
- The **Investment** form has the same optional inventory rows as the
  Expense form (shared row editor), so purchased items can go straight
  into stock when investing too.

## Phase 9 additions (2027-01-01 December 2026 receipts batch)

- `seedDecember2026Batch2IfNeeded`: one-time guarded seed (setting flag +
  receipt-number markers in notes) adding 10 expenses totalling $669 —
  tractor $535 (lamps $20 credit voucher #2293 1/12, Petromin oil $38
  #2190 13/12, tyre tubes $13 #48911 20/12 and $26 #50296 21/12, engine
  $400, tank+cap $23, Dayib $15 from the worksheet) and farm $134 (paint
  and brushes $16 #89714 1/12, plant chemicals $92 #473 28/12, plant
  treatments $26 #474 28/12). The worksheet's $960 engine-parts line is
  deliberately not re-added (same purchase as the batch-1 Aadan expense),
  and the Harwa voucher's "+$69 Baqi Hare" is not recorded (may be an
  amount still owed — flagged to the user). Covered by
  `RepositoryRoomTest.seedBatch2AddsDecemberExpensesOnce` (totals,
  exclusion of $960, cash effect, idempotency).

## Phase 10 additions (customers, invoice IDs, PDF open/layout, photo crash fix)

- DB v5 (`MIGRATION_4_5`): `income.customerId` + `income.invoiceId`.
  Invoice numbers `AHT-YYYY-NNNN` are assigned per year, never reused
  (high-water counter in app settings, part of the backup), preserved on
  edit, shown/searchable on the Income screen and in PDF/Excel/Reports.
  Existing incomes are backfilled in date order on first load.
- Customers: saved (name/phone/notes), editable, pickable in the Income
  form; existing incomes are linked by exact name only (trimmed,
  case-insensitive, single-spaced) — similar names are never merged.
  Customers page (More -> Customers, also from Income) shows per-customer
  invoices (ID, date, items, total, paid, still owed), payment history,
  total owed, record-payment, and a statement PDF (open or share).
- PDF: tapping PDF now opens the file directly in a PDF viewer
  (ACTION_VIEW + FileProvider URI + read permission; clear message when
  no viewer exists) with a separate Share button. Headings/cells wrap
  instead of truncating; Payment Information is pinned to the bottom of
  the last page above the footer and can never overlap the table.
- Export consistency: Income uses one shared `filterIncomes` rule for
  screen and export; export buttons read the latest composed rows
  (`rememberUpdatedState`), including the Reports PDF/CSV/share actions.
- Photo crash fix: the preview used to decode the full-resolution camera
  image (`BitmapFactory.decodeFile`) on the main thread — an out-of-memory
  crash on large photos. `PhotoField` (used by every photo form) now
  copies a resized JPEG (max 1600px, EXIF rotation applied) into app
  storage on a background thread, previews a down-sampled bitmap, shows
  an inline error instead of crashing, and form fields are saveable so
  typed data survives process death. Backups (v2 envelope) now embed the
  photos folder and restore it safely (basename-sanitised).
- Tests: `invoiceIdsArePermanentPerYearAndNeverReused`,
  `existingIncomesAreBackfilledAndLinkedByExactCustomerNameOnly`,
  `customerCrudPaymentAndRenameKeepInvoicesLinked`,
  `backupEnvelopeIncludesAndRestoresPhotosSafely`,
  `CustomersAndExportTest` (filter rule, exact-name grouping, sample-size
  maths). Large-photo handling can only be fully exercised on a real
  phone (no device/emulator in CI).

## Phase 11 additions (backup/restore picker rework)

- Export now launches an explicit ACTION_CREATE_DOCUMENT "Save as"
  intent; a separate **Share backup** button writes the same envelope to
  cache and shares it. Restore launches ACTION_OPEN_DOCUMENT, validates
  the picked file (FarmLedger envelope + SQLite header) BEFORE touching
  any data, then asks for confirmation with the file name; only then are
  photos restored, the database replaced and the app restarted.
- The backup card no longer shows success text unconditionally: the
  "Backup saved" message appears only after the output stream has been
  fully written, picker cancellations are silent, and real errors (no
  picker app, unreadable/unwritable file, invalid backup) are shown in
  the error banner. No storage permissions were added (SAF only), so
  updating the app keeps the existing database untouched.
- Covered by `backupEnvelopeIncludesAndRestoresPhotosSafely` plus the
  phase-10 repository tests; the picker flows themselves need a real
  phone to exercise (no DocumentsUI in CI).

## Phase 12 additions (picker launch diagnosis + emulator tests)

- Diagnosis (user's Samsung phone): Share backup (direct
  `context.startActivity`) worked, but Export/Restore launched through
  the AndroidX result registry did nothing and showed no error: picker
  failures were written to a banner at the top of the long Settings list
  (off-screen at the Backup card), and the registry launch path itself
  is a suspect (activity-compose 1.9.0; this class of failure includes
  the framework "lower 16 bits for requestCode" error). No context
  wrapping exists in MainActivity (FragmentActivity, plain setContent).
- Fix: all pickers (backup create/open, receipt photo) now use classic
  `startActivityForResult` with fixed request codes via
  `LegacyPickerBridge` (MainActivity.onActivityResult), bypassing the
  registry. Every tap/launch/result/exception is logged to logcat
  (tag `FarmLedgerPicker`), exceptions are caught as Throwable and
  shown on screen (Toast + banner inside the Backup card). A picker
  that instantly cancels (<1.2s) is retried once with a fallback intent
  (any-type CREATE_DOCUMENT / GET_CONTENT) before showing the error.
- Instrumented tests (`PickerLaunchTest`, UIAutomator) tap Export
  backup, Restore and Choose photo and assert the system picker window
  actually opens; they run on an API-34 emulator in CI
  (`instrumented-pickers` job). They cannot reproduce Samsung-specific
  DocumentsUI behaviour — if the user's phone still fails, the logcat
  trail (tag FarmLedgerPicker) plus the on-screen message will show
  whether the picker rejected the intent or returned instantly.

## Known limitations (documented, not hidden)

- The APK is a **debug-signed** build (personal use). For Google Play or a
  signed release, build `assembleRelease` with your own keystore.
- Instrumented on-device UI tests are not in CI (no emulator); database and
  calculation behaviour is covered by Robolectric + JVM tests, and the web
  UI by headless smoke tests. Manual first-run on a real phone is recommended.
- Restore (Android) replaces the current database with the backup file and
  restarts the app — export a fresh backup first if you need current records too.
- PDF reports are generated natively on-device; on the web version PDF is
  via the browser print dialog (Save as PDF).
- Phase-5 features (themes, biometric unlock, styled PDF/Excel exports,
  farm logo) are Android-only; the web PWA keeps the phase-3 behaviour.
- Inventory (phase 6) is Android-only for the same reason.
