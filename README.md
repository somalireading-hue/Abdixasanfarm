# FarmLedger — Farm & Livestock Investment Manager

Know exactly how much money you have **invested** in your farm, livestock,
equipment and operations, how much you have **earned**, what you have
**spent**, what **assets** you own, and whether the farm is making a
**profit or a loss** — on any date range, fully offline.

- 📱 **Android app (Kotlin + Jetpack Compose + Room/SQLite)** — installable APK: [`dist/FarmLedger.apk`](dist/FarmLedger.apk) (built by GitHub Actions, see below)
- 🌐 **Web version (offline PWA)** in [`webapp/`](webapp/) — open it in any phone browser, or “Add to Home screen” to install it like an app. Same calculation engine, tested with Node.
- 🌍 English / **Af-Soomaali**, selectable currency (USD, SLSH/Somali shilling, EUR, GBP, KES, …), custom measurement units (kg, litres, bags, sacks, acres, hectares, animals…)
- 🔒 Works 100% offline. Optional PIN app-lock. Backup & restore to a file you control. No accounts, no subscriptions, no internet permission in the APK.

---

## The money rules (no double-counting)

FarmLedger keeps seven kinds of money strictly separate in one ledger
(`financial_transaction` table). Every record you enter creates **exactly
one** ledger entry of the right type:

| Type | Meaning | Counts as |
|---|---|---|
| `CAPITAL_IN` | Money you personally put into the farm | Capital invested |
| `ADDITIONAL_INVESTMENT` | Land, irrigation, wells, fencing, buildings, machinery, vehicles, solar… | Investment (asset purchase) |
| `LIVESTOCK_PURCHASE` | Animals bought | **Livestock asset — never an operating expense** |
| `OPERATING_EXPENSE` | Feed, vet, medicine, seeds, fertilizer, fuel, salaries, repairs… | Expense |
| `INCOME_CASH` + income records | Sales (value vs. cash actually received tracked separately) | Income |
| `LOAN_RECEIVED` / `LOAN_REPAYMENT` | Borrowed / repaid money | **Never income, never an expense** |
| `OWNER_WITHDRAWAL` | Money you took out | **Never an operating expense** |

- **Operating profit/loss = sales income − operating expenses.**
- **Cash balance = opening cash + capital + cash received + loans in − loan repayments − withdrawals − investments − livestock purchases − operating expenses.**
- Estimated animal/asset values show your wealth. They are **not** cash and **not** profit (the app says so on the dashboard).

Buying a breeding goat for $100 = livestock asset purchase. Feeding that goat = operating expense. Selling 5 of 20 goats decreases the herd through a *sale movement* and records $400 income — the original purchase record is never altered.

## Features

- **AHT FARM branding:** farm logo is the app icon and appears on the lock
  screen and Home header; PDF reports use the farm's invoice layout (logo,
  green title box/table, payment-information box, footer).
- **Light / Dark / System theme:** vibrant green-teal-amber light mode or a
  deep-green dark mode, chosen in Settings and saved on-device.
- **Export anything as PDF or Excel:** per-list export buttons on
  Investments, Assets, Expenses, Income, Workers, Livestock, Crops and
  Reports — branded multi-page PDFs plus real `.xlsx` workbooks with styled
  headers.
- **Fingerprint unlock:** optional biometric unlock (AndroidX Biometric) as
  an alternative to the existing PIN lock; a PIN is required first.

- **Customers & invoices:** save customers (name/phone/notes), pick them
  when recording income, and see each customer's invoices, payment
  history and total owed, with a statement PDF. Every income carries a
  permanent invoice ID (`AHT-2027-0001`, never reused, searchable, shown
  on screen/PDF/Excel) and tapping PDF opens it in a viewer app.
- **Inventory:** track stock quantities for consumables (fertilizer,
  petrol, diesel, feed) and durable tools (shovels, axes, buckets) —
  opening stock, add/use/stocktake movements, low-stock warnings and stock
  value, plus PDF/Excel export. Quantities only: purchases stay in
  Expenses/Investments, so money is never double-counted. Reachable from
  More → Inventory and the Farm & Crops screen.
- **Workers & monthly salaries:** add workers (name, role, phone, monthly salary, start date, Active/Left), record each monthly salary payment once per worker per month (YYYY-MM) as a *Workers' salaries* operating expense, with paid-this-month status and full payment history. Bottom-navigation UI (Home · Money · Herd · Farm · More) in green `#1F6B3A` on `#F2F5F1`, Inter font, English/Somali.

**Dashboard** — capital invested, additional investments, income, operating
expenses, livestock & asset purchases, livestock/crop sales, profit/loss,
herd count by species, estimated livestock & asset values, cash balance,
loans/receivables outstanding. Filters: Today / This week / This month /
This year / All time / Custom. Monthly income-vs-expenses chart (green =
income, red = expenses, blue = investments), category breakdowns, recent
activity, and one-tap quick actions (Add Investment, Add Livestock,
Record Expense, Record Income, Record Livestock Sale).

**Investments** — every investment with category, amount, date, description,
supplier, payment method, receipt photo, notes; total invested + breakdown
by category; optional linked farm asset with editable current value/status;
full edit/delete with audit history.

**Livestock** — groups and individual animals (tag, species, breed, sex,
birth/age, purchase price/date, current value, weight, location, health,
photo). Movements: purchases, births, deaths, sales, transfers between
groups, given away, received — with the herd equation enforced
(opening + purchases + births + received + transfers-in − sales − deaths −
transfers-out − given away = current count; overselling is blocked).
Health records (vet visits, medicine, vaccinations, treatments, diseases,
next-due dates, costs → linked expenses) and feeding records with per-group
feeding-cost totals.

**Farm & crops** — fields/plots with size & unit, crop cycles (planting,
status), harvests (quantity/unit), and per-cycle profit = cycle sales −
cycle expenses (link expenses/income to a cycle when recording them).

**Expenses & Income** — spec category lists + your own custom categories,
supplier/customer memory, payment methods, receipt photos, linking to
livestock groups/crop cycles. Income tracks quantity, unit price, total,
amount received and **still outstanding per customer**, with one-tap
“record customer payment”.

**Reports (13)** — investment total, livestock investment, livestock
expenses, operating expenses, income, livestock sales & purchases, crop
production & sales, monthly P&L, annual, cash flow, assets, livestock
inventory, outstanding debts & payments. All date-filterable, exportable
to **CSV** and **PDF**, and shareable via Android.

**Settings** — farm profile, opening cash, currency, language (EN/SO),
measurement units, PIN lock, custom categories, capital/withdrawals/loans,
backup & restore, change-history audit log, erase-all.

## Tech stack

- Android: Kotlin 1.9.24, Jetpack Compose (Material 3), Room 2.6.1 (SQLite),
  coroutines. Min Android 8 (API 26), target Android 14. Money stored as
  integer minor units (hundredths) — exact arithmetic, never float.
- Calculation engine (`domain/Finance.kt`) is pure Kotlin, no Android
  dependencies, fully unit-tested.
- Web: vanilla JS sharing the same rules (`webapp/calc.js`), localStorage
  persistence, service-worker offline cache, installable PWA.

## Build the APK

Debug builds are signed with the committed `farmledger-debug.keystore`
(same key on EVERY build, so each new APK installs as an update over the
previous one — do not delete or regenerate that file).

The APK in `dist/FarmLedger.apk` is built by GitHub Actions
([`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)):
JDK 17 + Android SDK 34 → unit tests → `assembleDebug` → downloadable
artifact. Every push to this repo rebuilds it.

To build locally with a full Android toolchain:

```bash
# JDK 17 + Android SDK (platforms;android-34, build-tools;34.0.0) required
gradle wrapper --gradle-version 8.7   # once, if gradlew is absent
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Run tests only: `./gradlew testDebugUnitTest` ·
Web tests: `node webapp/calc.test.js`

## Project layout

```
app/src/main/java/com/farmledger/app/
  MainActivity.kt          theme, navigation shell, PIN gate
  domain/Finance.kt        pure calculation engine (ledger rules)
  domain/Money.kt          exact money parsing/formatting
  data/Entities.kt         23 Room entities + category seeds
  data/Daos.kt             DAOs
  data/FarmDatabase.kt     Room database (SQLite, no destructive migrations)
  data/Repository.kt       all write operations (atomic, audited)
  ui/                      Dashboard, Investments, Livestock, Crops,
                           Expenses, Income, Reports, Settings screens,
                           EN/SO strings, shared form/chart components
  export/Exporters.kt      CSV/PDF file generation + Android share
app/src/test/...           JVM scenario tests + Robolectric Room tests
webapp/                    offline web/PWA version (same engine in JS)
docs/                      user guide, install/backup, schema, test report
dist/FarmLedger.apk        ready-to-install APK (from CI)
```

See [docs/USER_GUIDE.md](docs/USER_GUIDE.md),
[docs/INSTALL_AND_BACKUP.md](docs/INSTALL_AND_BACKUP.md),
[docs/DATABASE_SCHEMA.md](docs/DATABASE_SCHEMA.md) and
[docs/TEST_REPORT.md](docs/TEST_REPORT.md).
