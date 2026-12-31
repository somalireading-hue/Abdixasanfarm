/* FarmLedger web calculation scenario tests — run: node webapp/calc.test.js */
"use strict";
const C = require("./calc.js");
const assert = require("assert");

let passed = 0;
function eq(actual, expected, msg) {
  assert.strictEqual(actual, expected, msg + " (expected " + expected + ", got " + actual + ")");
  passed++;
}
function throws(fn, msg) {
  let threw = false;
  try { fn(); } catch (e) { threw = true; }
  assert.ok(threw, msg);
  passed++;
}

const today = C.todayISO();
const state = C.createState();

// Scenario 1: investments
C.addStandaloneTx(state, "CAPITAL_IN", 1000000, today, "Initial farm capital", "", "Cash", "");
const irrCat = state.categories.find(c => c.systemKey === "irrigation_systems");
const fenceCat = state.categories.find(c => c.systemKey === "fencing");
C.addInvestment(state, { name: "Irrigation", categoryId: irrCat.id, amountMinor: 200000, date: today, supplier: "Supplier", paymentMethod: "Cash", createsAsset: true, assetName: "Irrigation system", assetCategory: "Irrigation systems" });
C.addInvestment(state, { name: "Fencing", categoryId: fenceCat.id, amountMinor: 100000, date: today, supplier: "Supplier", paymentMethod: "Cash" });

let s = C.summarize(state, null, null);
eq(s.capitalContributedMinor, 1000000, "S1 capital $10,000");
eq(s.additionalInvestmentsMinor, 300000, "S1 additional investments $3,000");
eq(s.investmentsByCategory["Irrigation systems"], 200000, "S1 irrigation $2,000");
eq(s.investmentsByCategory["Fencing"], 100000, "S1 fencing $1,000");
eq(state.assets.length, 1, "S1 irrigation asset created once");

// Scenario 2: purchase 20 goats for $1,000 (asset, not expense)
const gid = C.createGroup(state, { name: "Goats", species: "Goat", openingQty: 20, purchaseTotalMinor: 100000, purchaseDate: today, supplier: "Seller" });
eq(C.countForGroup(state, gid, null), 20, "S2 count 20 goats");
s = C.summarize(state, null, null);
eq(s.livestockPurchasesMinor, 100000, "S2 livestock purchases $1,000");
eq(s.operatingExpensesMinor, 0, "S2 goat purchase NOT an operating expense");

// Scenario 3: feed $200 + vet $50 = $250 operating expenses
C.addFeed(state, { groupId: gid, feedType: "Hay", quantity: 10, unit: "bags", costMinor: 20000, date: today });
C.addHealth(state, { groupId: gid, type: "VACCINATION", date: today, description: "Vaccination", costMinor: 5000 });
s = C.summarize(state, null, null);
eq(s.operatingExpensesMinor, 25000, "S3 operating expenses $250");
eq(s.expensesByCategory["Livestock feed"], 20000, "S3 feed $200");
eq(s.expensesByCategory["Veterinary services"], 5000, "S3 vet $50");

// Scenario 4: sell 5 goats for $400
const saleCheck = () => {
  const purchase = state.movements.find(m => m.type === "PURCHASE");
  eq(purchase.quantity, 20, "S4 purchase history intact (qty 20)");
  eq(purchase.totalMinor, 100000, "S4 purchase history intact ($1,000)");
};
C.sellLivestock(state, { groupId: gid, quantity: 5, date: today, unitPriceMinor: 8000, totalMinor: 40000, receivedMinor: 40000, customer: "Buyer", paymentMethod: "Cash", productLabel: "Goat sale" });
eq(C.countForGroup(state, gid, null), 15, "S4 count 20 -> 15");
s = C.summarize(state, null, null);
eq(s.livestockSalesMinor, 40000, "S4 livestock sales income $400");
saleCheck();

// Scenario 5: reporting separation
eq(s.operatingProfitMinor, 15000, "S5 operating profit = 400 - 250 = $150");
eq(s.cashBalanceMinor, 615000, "S5 cash = 10000 - 3000 - 1000 - 250 + 400 = $6,150");
eq(s.estimatedLivestockValueMinor, 15 * 5000, "S5 estimated herd value 15 x $50");

// Loans are not income; withdrawals are not expenses
const loanId = C.addLoan(state, "Bank", 500000, today, null, 0, "");
C.addStandaloneTx(state, "OWNER_WITHDRAWAL", 20000, today, "Owner took out", "", "Cash", "");
s = C.summarize(state, null, null);
eq(s.operatingIncomeMinor, 40000, "Loan did not become income");
eq(s.operatingExpensesMinor, 25000, "Withdrawal did not become expense");
eq(s.loansOutstandingMinor, 500000, "Loan outstanding $5,000");
eq(s.cashBalanceMinor, 615000 + 500000 - 20000, "Cash includes loan in, withdrawal out");
C.addLoanPayment(state, loanId, 100000, today, "Cash", "");
eq(C.loanOutstanding(state, loanId), 400000, "After $1,000 repayment outstanding $4,000");
throws(() => C.addLoanPayment(state, loanId, 99999999, today, "Cash", ""), "Overpaying a loan is rejected");

// Overselling rejected; deleting the sale restores the herd
throws(() => C.sellLivestock(state, { groupId: gid, quantity: 99, date: today, unitPriceMinor: 8000, totalMinor: 792000, receivedMinor: 792000, customer: "X" }), "Overselling rejected");
eq(C.countForGroup(state, gid, null), 15, "Count unchanged after rejected sale");
const sale = state.movements.find(m => m.type === "SALE");
C.deleteMovement(state, sale.id);
eq(C.countForGroup(state, gid, null), 20, "Deleting sale restores herd to 20");
eq(state.incomes.filter(i => i.categoryKey === "livestock_sales").length, 0, "Deleting sale removes its income");
saleCheck();

// Births, deaths, transfers
const g2 = C.createGroup(state, { name: "Goats B", species: "Goat", openingQty: 0, purchaseTotalMinor: 0, purchaseDate: today });
C.recordMovement(state, { groupId: gid, type: "BIRTH", quantity: 3, date: today });
C.recordMovement(state, { groupId: gid, type: "DEATH", quantity: 1, date: today });
eq(C.countForGroup(state, gid, null), 22, "20 + 3 births - 1 death = 22");
C.recordTransfer(state, gid, g2, 0, 2, today, "");
eq(C.countForGroup(state, gid, null), 20, "After transfer out 2");
eq(C.countForGroup(state, g2, null), 2, "Transfer in 2");

// Outstanding receivable + customer payment
const milkCat = state.categories.find(c => c.systemKey === "milk_sales");
const incId = C.addIncome(state, { categoryId: milkCat.id, product: "Milk", quantity: 10, unit: "litres", unitPriceMinor: 5000, totalMinor: 50000, receivedMinor: 20000, date: today, customer: "Shop" });
s = C.summarize(state, null, null);
eq(s.receivablesOutstandingMinor, 30000, "Receivable outstanding $300");
C.addCustomerPayment(state, incId, 30000, today, "Cash", "");
s = C.summarize(state, null, null);
eq(s.receivablesOutstandingMinor, 0, "Receivable cleared after payment");

// Money helpers
eq(C.parseToMinor("1,250.50"), 125050, "parse 1,250.50");
eq(C.parseToMinor("$1000"), 100000, "parse $1000");
eq(C.parseToMinor("abc"), null, "parse invalid");
eq(C.parseToMinor("-5"), null, "parse negative rejected");
eq(C.formatMoney(123450, "$", "USD"), "$ 1,234.50", "format USD");
assert.ok(C.formatMoney(123450, "SlSh", "SLSH").startsWith("SlSh")); passed++;
eq(C.minorToPlain(123450), "1234.50", "plain minor");

// CSV
eq(C.csvEscape("a,b"), '"a,b"', "csv escape comma");
assert.ok(C.buildCsv(["A", "B"], [["1", "x,y"]]).includes('1,"x,y"')); passed++;

// Date presets
assert.deepStrictEqual(C.presetRange("all"), [null, null]); passed++;
assert.deepStrictEqual(C.presetRange("today"), [today, today]); passed++;

// Workers: monthly salary flow — Jack $50/month from 2026-08-01, evaluated 2026-12-31
{
  const wState = C.createState();
  const wid = C.addWorker(wState, { name: "Jack", role: "Farm hand", phone: "063", monthlySalaryMinor: 50000, startDate: "2026-08-01" });
  const EVAL = "2026-12-31";
  let stmt = C.salaryStatement(wState, wid, EVAL);
  eq(stmt.length, 5, "Jack: Aug-Dec due on 2026-12-31");
  eq(stmt.map(r => r.monthKey).join(","), "2026-08,2026-09,2026-10,2026-11,2026-12", "Jack due months");
  eq(C.salaryTotalOwed(wState, wid, EVAL), 250000, "Jack owed $2,500 (5 x $500)");
  eq(C.summarize(wState, null, null).cashBalanceMinor, 0, "Unpaid salary does not reduce cash");

  // Part payment $300 towards August
  C.recordSalaryPayment(wState, { workerId: wid, amountMinor: 30000, date: EVAL, monthKey: "2026-08", paymentMethod: "Cash" });
  stmt = C.salaryStatement(wState, wid, EVAL);
  eq(stmt[0].owedMinor, 20000, "Part payment leaves $200 owed for August");
  eq(C.salaryTotalOwed(wState, wid, EVAL), 220000, "Total owed after part payment");
  eq(C.summarize(wState, null, null).cashBalanceMinor, -30000, "Cash moves only by the part payment");
  eq(C.summarize(wState, null, null).expensesByCategory["Workers' salaries"], 30000, "Salary category breakdown");

  // Complete August; further payment for August rejected
  C.recordSalaryPayment(wState, { workerId: wid, amountMinor: 20000, date: EVAL, monthKey: "2026-08", paymentMethod: "Cash" });
  throws(() => C.recordSalaryPayment(wState, { workerId: wid, amountMinor: 10000, date: EVAL, monthKey: "2026-08" }), "Fully-paid month rejects more");
  throws(() => C.recordSalaryPayment(wState, { workerId: wid, amountMinor: 60000, date: EVAL, monthKey: "2026-09" }), "Overpayment beyond month rate rejected");

  // Raise salary now ($800 effective today in test env = test run date); old months keep $500.
  // Use an explicit rate row to simulate the raise effective 2026-11-01 for determinism.
  wState.salaryRates.push({ id: 999001, workerId: wid, amountMinor: 80000, effectiveDate: "2026-11-01" });
  stmt = C.salaryStatement(wState, wid, EVAL);
  eq(stmt.find(r => r.monthKey === "2026-09").rateMinor, 50000, "September keeps old rate");
  eq(stmt.find(r => r.monthKey === "2026-10").rateMinor, 50000, "October keeps old rate");
  eq(stmt.find(r => r.monthKey === "2026-11").rateMinor, 80000, "November uses new rate");

  // Leaving date stops due months at October
  C.updateWorker(wState, wid, { status: "LEFT", leftDate: "2026-10-15" });
  stmt = C.salaryStatement(wState, wid, EVAL);
  eq(stmt.map(r => r.monthKey).join(","), "2026-08,2026-09,2026-10", "Due months stop at leaving month");

  // Deleting a salary payment removes its expense/tx exactly once
  const part = wState.salaryPayments.find(p => p.amountMinor === 30000);
  C.deleteSalaryPayment(wState, part.id);
  eq(C.summarize(wState, null, null).operatingExpensesMinor, 20000, "Deleting payment removes its expense once");

  // Delete worker clears payments + rates
  C.deleteWorker(wState, wid);
  eq(wState.workers.length, 0, "Worker deleted");
  eq(wState.salaryPayments.length, 0, "Worker payments deleted with worker");
  eq(wState.salaryRates.length, 0, "Worker rates deleted with worker");
  eq(C.summarize(wState, null, null).operatingExpensesMinor, 0, "Expenses cleared after worker deletion");
}

console.log("All " + passed + " web calculation assertions passed.");
