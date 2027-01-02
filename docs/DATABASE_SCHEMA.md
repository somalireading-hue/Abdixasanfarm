# FarmLedger Database Schema (Room / SQLite)

**Current version: 5.** v1 → v2 adds the `worker` and `salary_payment` tables
(`MIGRATION_1_2`); v2 → v3 adds `worker.leftEpochDay` (0 = still working) and
the `worker_salary_rate` history table, backfilling one initial rate per
worker (`MIGRATION_2_3`); v3 → v4 adds the `inventory_item` and
`inventory_movement` tables (`MIGRATION_3_4`); v4 → v5 adds
`income.customerId` (saved-customer link, 0 = unlinked) and
`income.invoiceId` (permanent `AHT-YYYY-NNNN` number) (`MIGRATION_4_5`).
Invoice numbers are backfilled in date order and customer links resolved
by exact name on first load after the migration (repository-level, so the
migration itself only adds the two columns with defaults). All migrations are explicit —
no destructive fallback, existing farm data is never touched.

Database file: `farmledger.db` (Android app, on-device, offline).
Version 1. **No destructive-migration fallback is configured** — schema
changes must ship with explicit `Migration` objects so farm history can
never be silently wiped by an update.

Conventions: money = `Long` minor units (hundredths, exact integer math);
dates = epoch days (`LocalDate.toEpochDay()`), nullable `Long` = unset;
ids are auto-generated; derived totals are **never** stored as editable
numbers — summaries are always recomputed from records
(`domain/Finance.kt`).

## Tables

| Table | Purpose |
|---|---|
| `farm_profile` | Single row: farm name/owner/location, currency code+symbol, opening cash |
| `app_setting` | Key-value settings (language, custom units, …) |
| `category` | EXPENSE / INCOME / INVESTMENT categories (seeded defaults systemKey-stable + custom) |
| `financial_transaction` | **The ledger.** One row per money event: type (`CAPITAL_IN`, `ADDITIONAL_INVESTMENT`, `LIVESTOCK_PURCHASE`, `OPERATING_EXPENSE`, `INCOME_CASH`, `LOAN_RECEIVED`, `LOAN_REPAYMENT`, `OWNER_WITHDRAWAL`), amountMinor (cash magnitude; direction by type), date, category snapshot, party, payment method, `relatedType/relatedId`, receipt path, notes |
| `investment` | Investment detail (name, category, amount, date, supplier, receipt, notes), links `txId` + optional `assetId` |
| `farm_asset` | Equipment/buildings/vehicles/land improvements: purchase cost, current estimated value, status |
| `livestock_group` | Herd groups: species, breed, location, estimated value/head |
| `livestock_animal` | Individual animals: tag, species/breed/sex, birth/age, purchase price/date, current value, weight+unit, group, location, health, status, photo |
| `livestock_movement` | PURCHASE / BIRTH / RECEIVED / TRANSFER_IN / TRANSFER_OUT / SALE / DEATH / GIVEN_AWAY with quantity, prices, species snapshot, tx/income links. **Counts are derived from movements.** |
| `health_record` | Vet visits/medicine/vaccinations/treatments/diseases, dates, next-due, cost → linked expense tx |
| `feed_record` | Feed type/quantity/unit/cost/group → linked expense tx |
| `field` | Fields/plots: name, size value+unit, location |
| `crop_cycle` | Crop per field: planting date, status, notes |
| `harvest` | Harvest quantity/unit/date per cycle |
| `expense` | Expense detail linked to exactly one `OPERATING_EXPENSE` tx; optional group/cycle links |
| `income` | Sale detail: product, quantity/unit, unit price, total, **received**, category+key, customer (name, kept in sync), saved-customer link, permanent invoice ID (`AHT-YYYY-NNNN`), payment, optional movement/group/animal/cycle links. Outstanding = total − received (derived) |
| `customer` / `supplier` | Saved parties (name, phone, notes). Income rows link to customers by exact name (never fuzzy-merged); renaming a customer syncs the display name on linked incomes |
| `loan` / `loan_payment` | Loans (principal, dates, interest) + repayments; each creates its ledger tx. Outstanding derived |
| `payment_record` | Later customer payments against an income record (+ its own cash tx) |
| `attachment` | Generic receipt/photo attachments by entity |
| `worker` / `salary_payment` / `worker_salary_rate` | Workers, salary payments per month (each one operating-expense tx), and salary-rate history for owed-per-month calculations |
| `inventory_item` | Stock items: name, kind (`CONSUMABLE`/`DURABLE`), unit, quantity on hand, last unit cost, low-stock threshold, location, notes |
| `inventory_movement` | Stock IN/OUT/ADJUST history with quantities, unit costs, dates. Informational only — purchases stay in Expenses/Investments, so the money ledger is never double-counted |
| `audit_log` | CREATE/UPDATE/DELETE history with before/after snapshots |

## Integrity rules (enforced in `data/Repository.kt`, atomically)

1. Each detail record creates **exactly one** ledger transaction of the
   correct type — purchases of animals/assets can never also be expenses.
2. Livestock sale = SALE movement + income record + cash tx, validated
   against current count (derived from movements); purchase movements are
   never modified by sales. Deleting a sale deletes its income/movement and
   restores the animal; deleting a purchase that later sales depend on is
   blocked.
3. Feed/health costs create their expense + tx once, linked by `txId`.
4. Loan payments cannot exceed outstanding; customer payments cannot
   exceed the income outstanding.
5. No FK cascades: deleting a parent (e.g. a field) never silently deletes
   financial history. All deletes are explicit and audit-logged.

## Backup format

Android export = the complete SQLite file (WAL-checkpointed), Base64-wrapped
in a JSON envelope `{app:"FarmLedger", backupVersion:2, createdAt, dbBase64, photos:{fileName:base64}}` (v2 embeds the app photos folder; v1 backups without `photos` still restore). Invoice-number counters live in `app_setting` inside the database file, so they travel with the backup and numbers are never reused after a restore.
Restore validates the `SQLite format 3` header, closes Room, removes WAL
sidecars, writes the file, and restarts the process so Room re-opens the
restored database. The web version exports its full JSON state instead.

## Web version storage

`localStorage["farmledger-web-v1"]` holds the same entities as JSON with the
same ledger types and rules (`webapp/calc.js` mirrors `Finance.kt` +
`Repository.kt` semantics and is tested by `webapp/calc.test.js`).
