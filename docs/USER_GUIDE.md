# FarmLedger User Guide

> **Navigation (2026 redesign):** the bottom bar has five tabs — **Home** (dashboard),
> **Money** (Investments · Expenses · Income · Workers), **Herd** (livestock),
> **Farm** (fields & crops) and **More** (Reports, Settings). Dashboard money is shown
> compactly (e.g. `$6,150`) in a large green card with operating profit/loss.

FarmLedger answers one question at any moment: **how much have I invested,
spent and earned, what do I own, and am I making or losing money?**
You never need accounting knowledge — just record what happens on the farm.

## 1. First setup (Settings)

1. Open **Settings**.
2. Type your farm name, your name and location.
3. Choose your **currency** (e.g. USD or SLSH / Somali shilling) — the symbol follows automatically and can be edited.
4. Enter your **opening cash balance** — cash you already had for the farm before using FarmLedger. The dashboard cash balance always starts from this.
5. Choose **Language**: English or Af-Soomaali.
6. Optional: set a **PIN** so only you can open the app.
7. Tap **Save**.

## 2. Money you put in yourself

Whenever you personally add your own money to the farm (savings, cash from
home, money from another business), go to **Settings → Add capital** and
record amount, date and description. This is your *capital invested* — it is
shown separately from income, because it is not money the farm earned.

When you take money **out** for yourself/family, record **Record
withdrawal** in Settings. Withdrawals reduce your cash balance but are
never counted as farm expenses.

Loans: **Add loan** in Settings records borrowed money (lender, amount,
due date). Loans increase cash but are **never counted as income**.
 repayments recorded with **Record repayment** reduce what you owe.

## 3. Investments (Dashboard → Add Investment, or Money tab)

Use this for big one-off purchases that will last: land, irrigation, wells,
fencing, buildings, storage, tractors/machinery, vehicles, solar/electricity,
tools…

Fill in: name, category, amount, date, supplier, payment method, photo of
receipt (optional), notes. Tick **“Also add as a farm asset”** for equipment,
buildings or vehicles — FarmLedger then also tracks the asset and lets you
update its current value later (Money tab → Assets).

> Buying animals is **not** done here — animals are recorded in the
> Livestock tab so the herd counts stay correct (see §4).

## 4. Livestock

**Groups** (most farmers): tap **Add group** (Livestock tab → group button),
choose species (Cattle, Camel, Goat, Sheep, Chicken or your own), enter the
number of animals, the **total** purchase cost and date. FarmLedger works
out the average cost per animal. The purchase money is recorded as a
livestock purchase (an asset), never as an expense.

**Individual animals** (e.g. a prized camel or cow): tap the individual
animal button and fill tag number, breed, sex, purchase price/date, current
value, weight, location, health and photo.

**Day-to-day changes** — use **Record movement**:
- *Birth* (+), *Received* (someone gave/sold you animals, +), *Death* (−),
  *Given away* (−), *Purchase* more animals (+, with price), *Transfer*
  (move animals between groups).
FarmLedger blocks impossible entries (you cannot record a death of more
animals than you own).

**Selling animals** — use **Record Livestock Sale** (dashboard button or
Livestock tab). Choose the group or animal, quantity, price, how much cash
you actually received, and the buyer. The herd decreases, the money becomes
*livestock sales income*, and the original purchase record stays untouched
in history. If the buyer still owes you part of the price, FarmLedger
remembers the outstanding amount — tap **Record customer payment** later
(in the Income tab) when they pay.

**Health** — **Add health record**: vaccination, medicine, vet visit,
treatment, disease, with date, next due date and cost. Costs are
automatically added to operating expenses (veterinary/medicine categories).

**Feeding** — **Record feed purchase**: feed type, quantity/unit, cost and
which group it is for. Feeding costs are totalled per group and in reports.

## 5. Farm & crops

Register each field/plot (name, size in acres/hectares/etc.). Start a
**crop cycle** per field (crop name, planting date).

- Seeds, fertilizer, pesticides, irrigation, labour for that crop:
  record them in **Expenses** and choose *Linked crop cycle*.
- When you harvest: open the cycle and **Record harvest** (quantity/unit).
- When you sell the crop: record in **Income** (category *Crop sales*) and
  link the cycle.
The cycle view then shows its expenses, sales, harvest and
**profit/loss for that cycle**.

## 6. Expenses & Income (daily recording)

**Expenses tab → Record Expense**: description, category (feed, veterinary,
medicine, seeds, fertilizer, fuel, water, salaries, transport, repairs… or
your own), amount, date, who you paid, payment method, optional receipt
photo, and optionally link to a livestock group or crop cycle.

**Income tab → Record Income**: what you sold (milk, eggs, livestock,
crops, hay…), quantity, unit price, total, how much cash you received,
customer (pick a saved customer from the list, or type a new name — it is
saved for next time), date, payment method. Anything not yet received
stays as “still owed” until you record the customer’s payment.

Every income gets a permanent invoice number like **AHT-2027-0001**
(shown on the record, searchable in the Income search box, and printed
on PDFs/Excel). Numbers are never reused, even if a record is deleted,
and editing a record never changes its number. Your older income records
were numbered automatically when this update was installed.

You can add your own categories in the form or in Settings.

## 6b. Workers & monthly salaries — what is owed

> First launch on an empty database adds the farm's initial records from the
> paper receipts: the solar panels & water pump investment ($3,044 — $1,720
> cash + $1,324 on the Baab Al Mandab shop account, shown under Loans), two
> tractor-maintenance expenses ($31 and $960), and the four workers
> (Saleebaan Barkhad $200, Rashid Maxamed $100, Cugaashe $100, Farxaan $100,
> all from 01/12/2026). Everything is editable/deletable like any record.

Open **Money → Workers** (or More → Workers, or the Workers pill on Home).

- **Add worker:** name, role/job, phone, monthly salary, start date, status
  (Active / Left), leaving date (blank while still working) and notes.
- **Salary owed** counts every month from the worker's start month. A month
  becomes due on its **last day**. Example: $50/month from 2026-08-01 with no
  payments is **$250 owed on 2026-12-31** (Aug–Dec). The Workers screen shows
  the **total owed** at the top and, on each worker's card, the amount owed
  plus the list of unpaid months.
- **Part payments are allowed:** several payments may target the same month
  (e.g. $30 now, $20 later for a $50 month). Together they cannot exceed that
  month's salary.
- **Pay salary** defaults to the **oldest unpaid month** and the amount still
  owed for it.
- **Raising a salary preserves old rates:** changing the monthly salary
  applies from now on — earlier unpaid months keep the rate that was in
  effect then.
- **Leaving date stops the count:** no months are due after the leaving month.
- **Unpaid salary never touches cash:** owed amounts are informational only.
  Cash and profit change only when a salary payment is actually recorded
  (each payment is one *Workers' salaries* operating expense).

Forms open in a **bottom sheet** (one at a time) across the app. Home shows
only the balance hero, four key figures, quick actions and recent activity;
the full figures, chart and breakdowns live in **Reports**.

## 6c. Inventory — fertilizer, fuel & tools

**More → Inventory** (also a button on the Farm & Crops screen) tracks stock
quantities — it never moves money, so nothing is double-counted: when you
buy fertilizer or diesel, first record the payment as usual (Expense or
Investment), then add the stock here.

- **Add item**: name (e.g. Fertilizer, Petrol, Diesel, Shovel, Axe, Bucket),
  type — **Consumable** (used up: fertilizer, fuel, feed) or **Durable**
  (long-lasting: shovels, axes, buckets) — unit (kg, L, piece…), opening
  quantity, unit cost, an optional **low-stock warning** level, location.
- **Tap an item** to see its quantity, stock value and full movement
  history, and to **Add stock**, **Use / take out**, or **Stocktake adjust**
  (set the new counted quantity; the change is recorded). Using more than
  you have is blocked.
- When recording an **Expense** or a new **Investment**, the form is
  two-step: tick **"Add to inventory"** at the bottom of the first form and
  tap Continue — a second form opens where you choose an existing item or
  create a new one per row, set quantity and unit cost, and skip any items
  you don't want tracked. Back returns to the first form; Save stores
  everything together.
- The top cards show total items, **low-stock alerts** and the estimated
  stock value. **Export PDF/Excel** produces the current filtered list.

## 7. Reading the Dashboard

Choose a period at the top: **Today, This week, This month, This year,
All time, or Custom dates**. Then:

- **Cash balance** — money actually available (opening cash + capital +
  cash received + loans − repayments − withdrawals − investments −
  purchases − expenses). This is your real money figure.
- **Operating profit/loss** — sales income minus operating expenses for
  the period. Positive = profit, red = loss.
- **Capital invested / Additional investments / Livestock purchases /
  Asset purchases** — where your money went, always shown separately.
- **Current livestock + estimated value**, **estimated asset value** —
  your wealth on the farm. Remember: estimated values are **not** cash.
- Chart: monthly income (green) vs expenses (red) vs investments (blue).

## 8. Reports & sharing

**Reports tab**: pick 1 of 13 reports (investments, livestock purchases &
sales, expenses, income, crops, monthly/annual profit, cash flow, assets,
inventory, debts), filter by date, then **Export CSV** or **Export PDF**
and share it (e.g. WhatsApp, email, print for the bank).

**Export any list as PDF or Excel:** every Money/Herd/Farm list — Investments,
Assets, Expenses, Income, Workers, Livestock, Crops and the Reports figures —
has **PDF**, **Share** and **Excel** buttons. Tapping **PDF** creates the
file and opens it straight away in your PDF viewer app (if none is
installed you will see a message — use Share to send the file instead).
PDF files use the branded AHT FARM invoice layout (farm logo, green title
box and table, optional total, payment-information box with the Darasaalam
Bank and Dahabshiil accounts at the bottom of the last page, footer bar).
Excel files open in Excel/Sheets with a green header row and numeric
amount columns you can sum yourself. Exports always contain exactly the
records and totals shown on screen, with the same date filter and search.

**Customers (More → Customers, or the Customers button on the Income
tab):** save each customer’s name, phone and notes (Add customer, tap the
pencil to edit). Tap a customer to see all their invoices with invoice
number, date, items, total, paid and still owed, their payment history
and their total still owed. Record a payment against any unpaid invoice,
or export a **customer statement PDF** (PDF opens it, Share sends it).
Customers are matched by exact name only — “Asha Cali” and “Asha C.” are
kept as two different customers and are never merged automatically.

**Receipt photos:** choosing a photo now safely copies a resized copy
into the app (large camera photos no longer crash the form, and anything
you already typed stays put). Photos are included in backup/restore, so
your receipts come back with your data on a new phone.

**Backup & restore (Settings → Backup & restore):** Export backup file
opens the system "Save as" screen — choose My Files/cloud/USB and the
backup (including your photos) is written there; you will only see
"Backup saved" once the file has really been written. Share backup sends
the same file through WhatsApp/email/etc. Restore from backup opens the
file picker; the app first checks the file really is a backup, then asks
you to confirm (it replaces ALL current data). Updating the app never
touches your existing data — no storage permission is needed for any of
this.

**Appearance (Settings → Theme):** choose Light, Dark, or System. Light mode
is a brighter green/teal/amber palette; Dark mode is a deep-green dark theme.
The choice is saved on the phone and applied instantly.

**Fingerprint unlock (Settings → PIN lock):** after setting a PIN you can
turn on **Biometric unlock**. Next time you open the app, unlock with your
fingerprint or face — the PIN stays as the fallback. Turning the PIN off also
turns biometrics off. The app icon and lock screen show the AHT FARM logo.

## 9. Worked example

1. Settings → Add capital **$10,000**. Opening cash $0.
2. Investments → Irrigation **$2,000**, Fencing **$1,000**.
3. Livestock → group “Goats”, **20 goats for $1,000**.
4. Expenses → feed **$200**, veterinary **$50**.
5. Record Livestock Sale → **5 goats for $400**.

Dashboard (All time) now shows: capital $10,000 · additional investments
$3,000 · livestock purchases $1,000 · operating expenses $250 · livestock
sales $400 · **operating profit $150** · **cash $6,150** · **15 goats**.
The $1,000 goat purchase appears once — as an asset purchase, not an expense.
