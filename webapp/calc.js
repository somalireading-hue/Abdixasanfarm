/*
 * FarmLedger web calculation engine.
 * Mirrors app/src/main/java/com/farmledger/app/domain/Finance.kt exactly:
 * capital / additional investments / livestock purchases (assets, never
 * expenses) / operating expenses / income / loans (never income) /
 * withdrawals (never expenses) are kept separate. Money is integer minor
 * units. Works in the browser (window.FarmCalc) and in Node (module.exports)
 * so the same logic is unit-tested by calc.test.js.
 */
(function (global) {
  "use strict";

  var NO_MINOR = { SLSH: 1, SOS: 1, JPY: 1, UGX: 1, TZS: 1, KES: 1, XOF: 1, VND: 1, KRW: 1 };

  function parseToMinor(raw) {
    if (raw === null || raw === undefined) return null;
    var s = String(raw).trim().replace(/[,\s$£€]/g, "");
    if (!s) return null;
    var n = Number(s);
    if (!isFinite(n) || n < 0) return null;
    return Math.round(n * 100);
  }
  function parseSignedToMinor(raw) {
    if (raw === null || raw === undefined) return null;
    var s = String(raw).trim().replace(/[,\s$£€]/g, "");
    if (!s || s === "-" || s === "+") return null;
    var n = Number(s);
    if (!isFinite(n)) return null;
    return Math.round(n * 100);
  }
  function minorToPlain(minor) {
    return (minor / 100).toFixed(2);
  }
  function formatMoney(minor, symbol, code) {
    var decimals = NO_MINOR[String(code || "").toUpperCase()] ? 0 : 2;
    var n = (minor / 100).toLocaleString("en-US", {
      minimumFractionDigits: decimals, maximumFractionDigits: decimals
    });
    var sym = (symbol || "").trim();
    return sym ? sym + " " + n : n;
  }
  function todayISO() {
    var d = new Date();
    return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate());
  }
  function pad(n) { return (n < 10 ? "0" : "") + n; }
  function presetRange(key) {
    var t = todayISO();
    var d = new Date();
    if (key === "today") return [t, t];
    if (key === "week") {
      var day = d.getDay(); // 0 Sun
      var diff = day === 0 ? 6 : day - 1;
      var from = new Date(d); from.setDate(d.getDate() - diff);
      return [isoOf(from), t];
    }
    if (key === "month") return [t.slice(0, 8) + "01", t];
    if (key === "year") return [t.slice(0, 4) + "-01-01", t];
    return [null, null];
  }
  function isoOf(d) { return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()); }

  var EXPENSE_SEED = [
    ["livestock_feed", "Livestock feed"], ["veterinary", "Veterinary services"], ["medicine", "Medicine"],
    ["seeds", "Seeds"], ["fertilizers", "Fertilizers"], ["pesticides", "Pesticides"], ["fuel", "Fuel"],
    ["water", "Water"], ["electricity", "Electricity"], ["salaries", "Workers' salaries"],
    ["casual_labour", "Casual labour"], ["transportation", "Transportation"], ["repairs", "Repairs and maintenance"],
    ["equipment", "Equipment"], ["construction", "Construction"], ["irrigation", "Irrigation"],
    ["rent", "Rent"], ["other_expense", "Other expenses"]
  ];
  var INCOME_SEED = [
    ["livestock_sales", "Livestock sales"], ["milk_sales", "Milk sales"], ["meat_sales", "Meat sales"],
    ["eggs", "Eggs"], ["animal_products", "Wool / animal products"], ["crop_sales", "Crop sales"],
    ["feed_sales", "Hay & feed sales"], ["agri_products", "Other agricultural products"], ["other_income", "Other income"]
  ];
  var INVESTMENT_SEED = [
    ["land_purchase", "Land purchase"], ["land_preparation", "Land preparation"], ["irrigation_systems", "Irrigation systems"],
    ["wells_water", "Wells and water systems"], ["fencing", "Fencing"], ["farm_buildings", "Farm buildings"],
    ["storage", "Storage facilities"], ["machinery", "Tractors and machinery"], ["vehicles", "Vehicles"],
    ["electricity_solar", "Electricity and solar systems"], ["tools", "Tools and equipment"],
    ["breeding_livestock", "Livestock for breeding/production"], ["other_investment", "Other investments"]
  ];

  function createState() {
    var state = {
      version: 1,
      profile: { name: "My Farm", ownerName: "", location: "", currencyCode: "USD", currencySymbol: "$", openingCashMinor: 0 },
      settings: { lang: "en", customUnits: "kg, g, litres, bags, sacks, acres, hectares, animals", defaultUnit: "kg", pinHash: "" },
      categories: [], txs: [], investments: [], assets: [], groups: [], animals: [], movements: [],
      health: [], feeds: [], fields: [], cycles: [], harvests: [], expenses: [], incomes: [],
      customers: [], suppliers: [], loans: [], loanPayments: [], payments: [], audit: [],
      workers: [], salaryPayments: [], salaryRates: [],
      seq: 1000
    };
    EXPENSE_SEED.forEach(function (c, i) { state.categories.push({ id: ++state.seq, name: c[1], kind: "EXPENSE", systemKey: c[0], isCustom: false, active: true, sortOrder: i }); });
    INCOME_SEED.forEach(function (c, i) { state.categories.push({ id: ++state.seq, name: c[1], kind: "INCOME", systemKey: c[0], isCustom: false, active: true, sortOrder: i }); });
    INVESTMENT_SEED.forEach(function (c, i) { state.categories.push({ id: ++state.seq, name: c[1], kind: "INVESTMENT", systemKey: c[0], isCustom: false, active: true, sortOrder: i }); });
    return state;
  }

  function nextId(state) { return ++state.seq; }
  function log(state, entityType, entityId, action, summary) {
    state.audit.unshift({ id: nextId(state), entityType: entityType, entityId: entityId, action: action, summary: summary || "", at: new Date().toISOString() });
    if (state.audit.length > 500) state.audit.length = 500;
  }
  function catById(state, id) { return state.categories.find(function (c) { return c.id === id; }) || null; }
  function catByKey(state, kind, key) { return state.categories.find(function (c) { return c.kind === kind && c.systemKey === key; }) || null; }
  function addCategory(state, name, kind) {
    name = String(name || "").trim();
    if (!name) throw new Error("Category name is required");
    var c = { id: nextId(state), name: name, kind: kind, systemKey: "", isCustom: true, active: true, sortOrder: 100 };
    state.categories.push(c); log(state, "Category", c.id, "CREATE", name);
    return c.id;
  }
  function addTx(state, tx) {
    if (!(tx.amountMinor >= 0)) throw new Error("Amount must be greater than zero");
    var row = Object.assign({
      id: nextId(state), categoryId: 0, categoryName: "", description: "", party: "", paymentMethod: "Cash",
      relatedType: "", relatedId: 0, notes: ""
    }, tx);
    state.txs.push(row);
    return row.id;
  }
  function txById(state, id) { return state.txs.find(function (t) { return t.id === id; }) || null; }
  function removeTx(state, id) { state.txs = state.txs.filter(function (t) { return t.id !== id; }); }

  // ---- standalone money (capital / withdrawal) ----
  function addStandaloneTx(state, type, amountMinor, date, description, party, paymentMethod, notes) {
    if (!(amountMinor > 0)) throw new Error("Amount must be greater than zero");
    var id = addTx(state, { type: type, amountMinor: amountMinor, date: date, description: description || "", party: party || "", paymentMethod: paymentMethod || "Cash", notes: notes || "" });
    log(state, "Transaction", id, "CREATE", type + " " + amountMinor);
    return id;
  }

  // ---- loans ----
  function loanRepaid(state, loanId) {
    return state.loanPayments.filter(function (p) { return p.loanId === loanId; }).reduce(function (a, p) { return a + p.amountMinor; }, 0);
  }
  function loanOutstanding(state, loanId) {
    var loan = state.loans.find(function (l) { return l.id === loanId; });
    if (!loan) return 0;
    return Math.max(0, loan.principalMinor - loanRepaid(state, loanId));
  }
  function addLoan(state, lender, principalMinor, date, dueDate, interestMinor, notes) {
    if (!(principalMinor > 0)) throw new Error("Principal must be greater than zero");
    var txId = addTx(state, { type: "LOAN_RECEIVED", amountMinor: principalMinor, date: date, description: "Loan received", party: lender, relatedType: "LOAN" });
    var id = nextId(state);
    state.loans.push({ id: id, lender: lender || "Lender", principalMinor: principalMinor, date: date, dueDate: dueDate || null, interestMinor: interestMinor || 0, notes: notes || "", txId: txId });
    var tx = txById(state, txId); if (tx) tx.relatedId = id;
    log(state, "Loan", id, "CREATE", lender);
    return id;
  }
  function addLoanPayment(state, loanId, amountMinor, date, method, notes) {
    if (!(amountMinor > 0)) throw new Error("Amount must be greater than zero");
    if (amountMinor > loanOutstanding(state, loanId)) throw new Error("Payment exceeds outstanding loan balance");
    var txId = addTx(state, { type: "LOAN_REPAYMENT", amountMinor: amountMinor, date: date, description: "Loan repayment", paymentMethod: method || "Cash", relatedType: "LOAN", relatedId: loanId, notes: notes || "" });
    var id = nextId(state);
    state.loanPayments.push({ id: id, loanId: loanId, amountMinor: amountMinor, date: date, paymentMethod: method || "Cash", txId: txId, notes: notes || "" });
    log(state, "LoanPayment", id, "CREATE", amountMinor);
    return id;
  }
  function deleteLoan(state, loanId) {
    var loan = state.loans.find(function (l) { return l.id === loanId; });
    if (!loan) return;
    state.loanPayments.filter(function (p) { return p.loanId === loanId; }).forEach(function (p) { removeTx(state, p.txId); });
    state.loanPayments = state.loanPayments.filter(function (p) { return p.loanId !== loanId; });
    removeTx(state, loan.txId);
    state.loans = state.loans.filter(function (l) { return l.id !== loanId; });
    log(state, "Loan", loanId, "DELETE", loan.lender);
  }

  // ---- investments & assets ----
  function addInvestment(state, o) {
    if (!(o.amountMinor > 0)) throw new Error("Amount must be greater than zero");
    var cat = o.categoryId ? catById(state, o.categoryId) : null;
    var catName = cat ? cat.name : (o.categoryName || "");
    var txId = addTx(state, {
      type: "ADDITIONAL_INVESTMENT", amountMinor: o.amountMinor, date: o.date, categoryId: o.categoryId || 0,
      categoryName: catName, description: o.description || o.name, party: o.supplier || "",
      paymentMethod: o.paymentMethod || "Cash", relatedType: "INVESTMENT", notes: o.notes || ""
    });
    var assetId = 0;
    if (o.createsAsset) {
      assetId = nextId(state);
      state.assets.push({
        id: assetId, name: o.assetName || o.name, category: o.assetCategory || catName, purchaseDate: o.date,
        purchaseCostMinor: o.amountMinor, currentValueMinor: o.amountMinor, status: "ACTIVE", notes: o.notes || "", txId: txId, investmentId: 0
      });
    }
    var id = nextId(state);
    state.investments.push({
      id: id, txId: txId, name: o.name, categoryId: o.categoryId || 0, categoryName: catName, amountMinor: o.amountMinor,
      date: o.date, description: o.description || "", supplier: o.supplier || "", paymentMethod: o.paymentMethod || "Cash",
      notes: o.notes || "", createsAsset: !!o.createsAsset, assetId: assetId
    });
    var tx = txById(state, txId); if (tx) tx.relatedId = id;
    var asset = state.assets.find(function (a) { return a.id === assetId; }); if (asset) asset.investmentId = id;
    log(state, "Investment", id, "CREATE", o.name);
    return id;
  }
  function deleteInvestment(state, id) {
    var inv = state.investments.find(function (x) { return x.id === id; });
    if (!inv) return;
    if (inv.assetId) state.assets = state.assets.filter(function (a) { return a.id !== inv.assetId; });
    removeTx(state, inv.txId);
    state.investments = state.investments.filter(function (x) { return x.id !== id; });
    log(state, "Investment", id, "DELETE", inv.name);
  }

  // ---- expenses & income ----
  function addExpense(state, o) {
    if (!(o.amountMinor > 0)) throw new Error("Amount must be greater than zero");
    var cat = o.categoryId ? catById(state, o.categoryId) : null;
    var txId = addTx(state, {
      type: "OPERATING_EXPENSE", amountMinor: o.amountMinor, date: o.date, categoryId: o.categoryId || 0,
      categoryName: cat ? cat.name : "", description: o.description || "", party: o.supplier || "",
      paymentMethod: o.paymentMethod || "Cash", relatedType: "EXPENSE", notes: o.notes || ""
    });
    var id = nextId(state);
    state.expenses.push({
      id: id, txId: txId, categoryId: o.categoryId || 0, categoryName: cat ? cat.name : "", amountMinor: o.amountMinor,
      date: o.date, description: o.description || "", paymentMethod: o.paymentMethod || "Cash", supplier: o.supplier || "",
      groupId: o.groupId || 0, cycleId: o.cycleId || 0, notes: o.notes || ""
    });
    var tx = txById(state, txId); if (tx) tx.relatedId = id;
    log(state, "Expense", id, "CREATE", o.description || "");
    return id;
  }
  function deleteExpense(state, id) {
    var e = state.expenses.find(function (x) { return x.id === id; });
    if (!e) return;
    removeTx(state, e.txId);
    state.expenses = state.expenses.filter(function (x) { return x.id !== id; });
    log(state, "Expense", id, "DELETE", e.description || "");
  }
  function addIncome(state, o) {
    if (!(o.totalMinor > 0)) throw new Error("Total must be greater than zero");
    if (o.receivedMinor < 0 || o.receivedMinor > o.totalMinor) throw new Error("Amount received cannot exceed total");
    var cat = o.categoryId ? catById(state, o.categoryId) : null;
    var txId = addTx(state, {
      type: "INCOME_CASH", amountMinor: o.receivedMinor, date: o.date, categoryId: o.categoryId || 0,
      categoryName: cat ? cat.name : "", description: o.product || "", party: o.customer || "",
      paymentMethod: o.paymentMethod || "Cash", relatedType: "INCOME", notes: o.notes || ""
    });
    var id = nextId(state);
    state.incomes.push({
      id: id, txId: txId, categoryId: o.categoryId || 0, categoryName: cat ? cat.name : "",
      categoryKey: cat ? (cat.systemKey || "") : (o.categoryKey || ""), product: o.product || "",
      quantity: o.quantity || 0, unit: o.unit || "", unitPriceMinor: o.unitPriceMinor || 0,
      totalMinor: o.totalMinor, receivedMinor: o.receivedMinor, date: o.date, customer: o.customer || "",
      paymentMethod: o.paymentMethod || "Cash", notes: o.notes || "", movementId: o.movementId || 0,
      groupId: o.groupId || 0, animalId: o.animalId || 0, cycleId: o.cycleId || 0
    });
    var tx = txById(state, txId); if (tx) tx.relatedId = id;
    log(state, "Income", id, "CREATE", o.product || "");
    return id;
  }
  function deleteIncomeInternal(state, income) {
    state.payments.filter(function (p) { return p.incomeId === income.id; }).forEach(function (p) { removeTx(state, p.txId); });
    state.payments = state.payments.filter(function (p) { return p.incomeId !== income.id; });
    if (income.movementId) {
      var mv = state.movements.find(function (m) { return m.id === income.movementId; });
      if (mv) {
        if (mv.animalId) {
          var a = state.animals.find(function (x) { return x.id === mv.animalId; });
          if (a && a.status === "SOLD") a.status = "ACTIVE";
        }
        state.movements = state.movements.filter(function (m) { return m.id !== mv.id; });
      }
    }
    removeTx(state, income.txId);
    state.incomes = state.incomes.filter(function (x) { return x.id !== income.id; });
  }
  function deleteIncome(state, id) {
    var inc = state.incomes.find(function (x) { return x.id === id; });
    if (!inc) return;
    deleteIncomeInternal(state, inc);
    log(state, "Income", id, "DELETE", inc.product || "");
  }
  function addCustomerPayment(state, incomeId, amountMinor, date, method, notes) {
    var inc = state.incomes.find(function (x) { return x.id === incomeId; });
    if (!inc) throw new Error("Income not found");
    if (!(amountMinor > 0)) throw new Error("Amount must be greater than zero");
    var outstanding = inc.totalMinor - inc.receivedMinor;
    if (amountMinor > outstanding) throw new Error("Payment exceeds outstanding amount");
    var txId = addTx(state, { type: "INCOME_CASH", amountMinor: amountMinor, date: date, description: "Customer payment for " + inc.product, party: inc.customer || "", paymentMethod: method || "Cash", relatedType: "INCOME_PAYMENT", relatedId: incomeId, notes: notes || "" });
    var id = nextId(state);
    state.payments.push({ id: id, incomeId: incomeId, amountMinor: amountMinor, date: date, paymentMethod: method || "Cash", txId: txId, notes: notes || "" });
    inc.receivedMinor += amountMinor;
    log(state, "Payment", id, "CREATE", amountMinor);
    return id;
  }

  // ---- livestock ----
  var ADD_TYPES = { PURCHASE: 1, BIRTH: 1, RECEIVED: 1, TRANSFER_IN: 1 };
  function signedQty(m) { return (ADD_TYPES[m.type] ? m.quantity : -m.quantity); }
  function countForGroup(state, groupId, asOf) {
    return state.movements.filter(function (m) { return m.groupId === groupId && (!asOf || m.date <= asOf); })
      .reduce(function (a, m) { return a + signedQty(m); }, 0);
  }
  function totalCount(state, asOf) {
    return state.movements.filter(function (m) { return !asOf || m.date <= asOf; })
      .reduce(function (a, m) { return a + signedQty(m); }, 0);
  }
  function availableFor(state, groupId, animalId) {
    if (animalId) {
      var a = state.animals.find(function (x) { return x.id === animalId; });
      return a && a.status === "ACTIVE" ? 1 : 0;
    }
    return groupId ? countForGroup(state, groupId, null) : totalCount(state, null);
  }

  function createGroup(state, o) {
    var perHead = o.estimatedPerHeadMinor > 0 ? o.estimatedPerHeadMinor
      : (o.openingQty > 0 ? Math.floor(o.purchaseTotalMinor / o.openingQty) : 0);
    var id = nextId(state);
    state.groups.push({
      id: id, name: o.name || o.species, species: o.species, breed: o.breed || "", location: o.location || "",
      estimatedPerHeadMinor: perHead, notes: o.notes || ""
    });
    if (o.openingQty > 0) {
      var txId = 0;
      if (o.purchaseTotalMinor > 0) {
        txId = addTx(state, { type: "LIVESTOCK_PURCHASE", amountMinor: o.purchaseTotalMinor, date: o.purchaseDate, description: "Livestock purchase: " + (o.name || o.species) + " (" + o.openingQty + " " + o.species + ")", party: o.supplier || "", relatedType: "LIVESTOCK_GROUP", relatedId: id });
      }
      state.movements.push({
        id: nextId(state), animalId: 0, groupId: id, type: "PURCHASE", quantity: o.openingQty, date: o.purchaseDate,
        unitPriceMinor: o.openingQty ? Math.floor(o.purchaseTotalMinor / o.openingQty) : 0, totalMinor: o.purchaseTotalMinor,
        species: o.species, party: o.supplier || "", txId: txId, incomeId: 0, notes: ""
      });
    }
    log(state, "LivestockGroup", id, "CREATE", o.name || o.species);
    return id;
  }

  function addAnimal(state, a) {
    var id = nextId(state);
    var row = Object.assign({ status: "ACTIVE", groupId: 0, healthStatus: "Healthy" }, a, { id: id });
    if (!row.currentValueMinor) row.currentValueMinor = row.purchasePriceMinor || 0;
    state.animals.push(row);
    var txId = 0;
    if (row.purchasePriceMinor > 0) {
      txId = addTx(state, { type: "LIVESTOCK_PURCHASE", amountMinor: row.purchasePriceMinor, date: row.purchaseDate, description: "Livestock purchase: " + (row.tag || row.species) + " (" + row.species + ")", relatedType: "ANIMAL", relatedId: id });
    }
    state.movements.push({
      id: nextId(state), animalId: id, groupId: row.groupId || 0, type: "PURCHASE", quantity: 1, date: row.purchaseDate,
      unitPriceMinor: row.purchasePriceMinor || 0, totalMinor: row.purchasePriceMinor || 0, species: row.species,
      party: "", txId: txId, incomeId: 0, notes: ""
    });
    log(state, "LivestockAnimal", id, "CREATE", row.tag || row.species);
    return id;
  }

  function recordMovement(state, o) {
    if (!(o.quantity > 0)) throw new Error("Quantity must be greater than zero");
    if (o.type === "SALE") throw new Error("Use the livestock sale flow to record sales");
    if (o.type === "TRANSFER_IN" || o.type === "TRANSFER_OUT") throw new Error("Use transfer to move animals between groups");
    var species = "";
    if (o.animalId) { var an = state.animals.find(function (x) { return x.id === o.animalId; }); species = an ? an.species : ""; }
    else if (o.groupId) { var g = state.groups.find(function (x) { return x.id === o.groupId; }); species = g ? g.species : ""; }
    if (!ADD_TYPES[o.type]) {
      var avail = availableFor(state, o.groupId || 0, o.animalId || 0);
      if (o.quantity > avail) throw new Error("Not enough animals: only " + avail + " available");
    }
    var total = (o.unitPriceMinor || 0) * o.quantity;
    var txId = 0;
    if (o.type === "PURCHASE" && total > 0) {
      txId = addTx(state, { type: "LIVESTOCK_PURCHASE", amountMinor: total, date: o.date, description: "Livestock purchase", party: o.party || "", relatedType: "MOVEMENT" });
    }
    var id = nextId(state);
    state.movements.push({
      id: id, animalId: o.animalId || 0, groupId: o.groupId || 0, type: o.type, quantity: o.quantity, date: o.date,
      unitPriceMinor: o.unitPriceMinor || 0, totalMinor: total, species: species, party: o.party || "", txId: txId, incomeId: 0, notes: o.notes || ""
    });
    if (txId) { var tx = txById(state, txId); if (tx) tx.relatedId = id; }
    if (o.animalId) {
      var a2 = state.animals.find(function (x) { return x.id === o.animalId; });
      if (a2) {
        if (o.type === "DEATH") a2.status = "DEAD";
        else if (o.type === "GIVEN_AWAY") a2.status = "GIVEN_AWAY";
        else if (ADD_TYPES[o.type]) a2.status = "ACTIVE";
      }
    }
    log(state, "LivestockMovement", id, "CREATE", o.type + " x" + o.quantity);
    return id;
  }

  function recordTransfer(state, fromGroupId, toGroupId, animalId, quantity, date, notes) {
    if (!(quantity > 0)) throw new Error("Quantity must be greater than zero");
    if (!animalId) {
      var avail = countForGroup(state, fromGroupId, null);
      if (quantity > avail) throw new Error("Not enough animals in source group: " + avail + " available");
    }
    var species = "";
    if (animalId) { var an = state.animals.find(function (x) { return x.id === animalId; }); species = an ? an.species : ""; if (an) an.groupId = toGroupId; }
    else { var g = state.groups.find(function (x) { return x.id === fromGroupId; }); species = g ? g.species : ""; }
    state.movements.push({ id: nextId(state), animalId: animalId || 0, groupId: fromGroupId, type: "TRANSFER_OUT", quantity: quantity, date: date, unitPriceMinor: 0, totalMinor: 0, species: species, party: "", txId: 0, incomeId: 0, notes: notes || "" });
    state.movements.push({ id: nextId(state), animalId: animalId || 0, groupId: toGroupId, type: "TRANSFER_IN", quantity: quantity, date: date, unitPriceMinor: 0, totalMinor: 0, species: species, party: "", txId: 0, incomeId: 0, notes: notes || "" });
    log(state, "LivestockMovement", 0, "TRANSFER", fromGroupId + "->" + toGroupId + " x" + quantity);
  }

  function sellLivestock(state, o) {
    if (!(o.quantity > 0)) throw new Error("Quantity must be greater than zero");
    if (!(o.totalMinor > 0)) throw new Error("Sale total must be greater than zero");
    if (o.receivedMinor < 0 || o.receivedMinor > o.totalMinor) throw new Error("Amount received cannot exceed total");
    var avail = availableFor(state, o.groupId || 0, o.animalId || 0);
    if (o.quantity > avail) throw new Error("Not enough animals to sell: only " + avail + " available");
    var species = "";
    if (o.animalId) { var an = state.animals.find(function (x) { return x.id === o.animalId; }); species = an ? an.species : ""; }
    else if (o.groupId) { var g = state.groups.find(function (x) { return x.id === o.groupId; }); species = g ? g.species : ""; }
    var cat = catByKey(state, "INCOME", "livestock_sales");
    var txId = addTx(state, { type: "INCOME_CASH", amountMinor: o.receivedMinor, date: o.date, categoryId: cat ? cat.id : 0, categoryName: "Livestock sales", description: o.productLabel || "Livestock sale", party: o.customer || "", paymentMethod: o.paymentMethod || "Cash", relatedType: "INCOME" });
    var movementId = nextId(state);
    state.movements.push({
      id: movementId, animalId: o.animalId || 0, groupId: o.groupId || 0, type: "SALE", quantity: o.quantity, date: o.date,
      unitPriceMinor: o.unitPriceMinor || 0, totalMinor: o.totalMinor, species: species, party: o.customer || "", txId: txId, incomeId: 0, notes: o.notes || ""
    });
    var incomeId = addIncome(state, {
      categoryId: cat ? cat.id : 0, categoryKey: "livestock_sales", product: o.productLabel || (species + " sale"),
      quantity: o.quantity, unit: "animals", unitPriceMinor: o.unitPriceMinor || 0, totalMinor: o.totalMinor,
      receivedMinor: o.receivedMinor, date: o.date, customer: o.customer || "", paymentMethod: o.paymentMethod || "Cash",
      notes: o.notes || "", movementId: movementId, groupId: o.groupId || 0, animalId: o.animalId || 0
    });
    // addIncome created its own cash tx; keep sale's tx amount semantics by removing duplicate:
    // The movement tx above mirrors received cash at sale time and would double-count
    // cash if both were summed — summaries use income.receivedMinor, and we now point
    // the income at the movement tx and drop the duplicate tx created by addIncome.
    var inc = state.incomes.find(function (x) { return x.id === incomeId; });
    if (inc) {
      removeTx(state, inc.txId);
      inc.txId = txId;
      inc.categoryName = "Livestock sales";
    }
    var tx = txById(state, txId); if (tx) tx.relatedId = incomeId;
    var mv = state.movements.find(function (m) { return m.id === movementId; }); if (mv) mv.incomeId = incomeId;
    if (o.animalId) { var a2 = state.animals.find(function (x) { return x.id === o.animalId; }); if (a2) a2.status = "SOLD"; }
    log(state, "LivestockMovement", movementId, "SALE", species + " x" + o.quantity);
    return incomeId;
  }

  function deleteMovement(state, id) {
    var mv = state.movements.find(function (m) { return m.id === id; });
    if (!mv) return;
    if (ADD_TYPES[mv.type]) {
      var remaining = state.movements.filter(function (m) { return m.id !== id; });
      var byGroup = {};
      remaining.forEach(function (m) { if (m.groupId) byGroup[m.groupId] = (byGroup[m.groupId] || 0) + signedQty(m); });
      var total = remaining.reduce(function (a, m) { return a + signedQty(m); }, 0);
      if (total < 0 || Object.keys(byGroup).some(function (k) { return byGroup[k] < 0; })) {
        throw new Error("Cannot delete this purchase: later sales/movements depend on it. Delete those first.");
      }
    }
    if (mv.type === "SALE") {
      var inc = state.incomes.find(function (x) { return x.id === mv.incomeId; });
      if (inc) deleteIncomeInternal(state, inc);
      else { removeTx(state, mv.txId); state.movements = state.movements.filter(function (m) { return m.id !== id; }); }
    } else if (mv.type === "PURCHASE") {
      removeTx(state, mv.txId);
      state.movements = state.movements.filter(function (m) { return m.id !== id; });
      if (mv.animalId) state.animals = state.animals.filter(function (a) { return a.id !== mv.animalId; });
    } else if (mv.type === "TRANSFER_OUT" || mv.type === "TRANSFER_IN") {
      var oppType = mv.type === "TRANSFER_OUT" ? "TRANSFER_IN" : "TRANSFER_OUT";
      var opp = state.movements.find(function (m) { return m.id !== id && m.animalId === mv.animalId && m.date === mv.date && m.quantity === mv.quantity && m.type === oppType; });
      if (opp) state.movements = state.movements.filter(function (m) { return m.id !== opp.id; });
      state.movements = state.movements.filter(function (m) { return m.id !== id; });
    } else {
      if (mv.animalId && (mv.type === "DEATH" || mv.type === "GIVEN_AWAY")) {
        var a = state.animals.find(function (x) { return x.id === mv.animalId; });
        if (a && (a.status === "DEAD" || a.status === "GIVEN_AWAY")) a.status = "ACTIVE";
      }
      removeTx(state, mv.txId);
      state.movements = state.movements.filter(function (m) { return m.id !== id; });
    }
    log(state, "LivestockMovement", id, "DELETE", mv.type);
  }

  function addFeed(state, o) {
    if (!(o.costMinor > 0)) throw new Error("Feed cost must be greater than zero");
    var expId = addExpense(state, {
      categoryId: (catByKey(state, "EXPENSE", "livestock_feed") || {}).id || 0,
      amountMinor: o.costMinor, date: o.date, description: "Feed: " + (o.feedType || ""),
      supplier: "", groupId: o.groupId || 0, notes: o.notes || ""
    });
    var exp = state.expenses.find(function (x) { return x.id === expId; });
    var id = nextId(state);
    state.feeds.push({ id: id, groupId: o.groupId || 0, feedType: o.feedType || "", quantity: o.quantity || 0, unit: o.unit || "kg", costMinor: o.costMinor, date: o.date, txId: exp ? exp.txId : 0, notes: o.notes || "" });
    log(state, "FeedRecord", id, "CREATE", o.feedType || "");
    return id;
  }
  function deleteFeed(state, id) {
    var f = state.feeds.find(function (x) { return x.id === id; });
    if (!f) return;
    var exp = state.expenses.find(function (x) { return x.txId === f.txId; });
    if (exp) deleteExpense(state, exp.id);
    state.feeds = state.feeds.filter(function (x) { return x.id !== id; });
    log(state, "FeedRecord", id, "DELETE", f.feedType || "");
  }
  function addHealth(state, o) {
    var txId = 0;
    if (o.costMinor > 0) {
      var key = o.type === "MEDICINE" ? "medicine" : "veterinary";
      var expId = addExpense(state, {
        categoryId: (catByKey(state, "EXPENSE", key) || {}).id || 0, amountMinor: o.costMinor, date: o.date,
        description: o.description || o.type, supplier: o.vetName || "", groupId: o.groupId || 0, notes: o.notes || ""
      });
      var exp = state.expenses.find(function (x) { return x.id === expId; });
      txId = exp ? exp.txId : 0;
    }
    var id = nextId(state);
    state.health.push({
      id: id, animalId: o.animalId || 0, groupId: o.groupId || 0, type: o.type, date: o.date, nextDue: o.nextDue || null,
      description: o.description || "", costMinor: o.costMinor || 0, vetName: o.vetName || "", txId: txId, notes: o.notes || ""
    });
    log(state, "HealthRecord", id, "CREATE", o.type);
    return id;
  }
  function deleteHealth(state, id) {
    var h = state.health.find(function (x) { return x.id === id; });
    if (!h) return;
    var exp = state.expenses.find(function (x) { return x.txId === h.txId; });
    if (exp) deleteExpense(state, exp.id);
    state.health = state.health.filter(function (x) { return x.id !== id; });
    log(state, "HealthRecord", id, "DELETE", h.type);
  }


  // ---- workers & monthly salaries ----
  // A month is due on its last day, counting from the worker's start month up
  // to (and including) the leaving month. Each month's amount is the salary
  // rate effective on that month's last day, so earlier months keep their old
  // rate after a raise. Part payments are allowed (several payments may target
  // one month, capped at that month's rate). Owed amounts are informational
  // only: they are not transactions and never reduce cash until paid.
  function monthKeyOf(iso) { return String(iso || "").slice(0, 7); }
  function monthEndISO(monthKey) {
    var y = Number(monthKey.slice(0, 4)), m = Number(monthKey.slice(5, 7));
    var last = new Date(Date.UTC(y, m, 0)).getUTCDate();
    return monthKey + "-" + (last < 10 ? "0" + last : last);
  }
  function nextMonthKey(monthKey) {
    var y = Number(monthKey.slice(0, 4)), m = Number(monthKey.slice(5, 7));
    var d = new Date(Date.UTC(y, m, 1));
    var mm = d.getMonth() + 1;
    return d.getFullYear() + "-" + (mm < 10 ? "0" + mm : mm);
  }
  function dueMonthKeys(worker, today) {
    if (!worker.startDate) return [];
    var startMonth = monthKeyOf(worker.startDate);
    var leftMonth = worker.leftDate ? monthKeyOf(worker.leftDate) : null;
    var out = [], cur = startMonth;
    while (monthEndISO(cur) <= today) {
      if (leftMonth && cur > leftMonth) break;
      out.push(cur);
      cur = nextMonthKey(cur);
    }
    return out;
  }
  function rateForMonth(state, worker, monthKey) {
    var end = monthEndISO(monthKey), best = null;
    (state.salaryRates || []).forEach(function (r) {
      if (r.workerId === worker.id && r.effectiveDate <= end && (!best || r.effectiveDate >= best.effectiveDate)) best = r;
    });
    return best ? best.amountMinor : (worker.monthlySalaryMinor || 0);
  }
  function salaryPaidForMonth(state, workerId, monthKey) {
    return state.salaryPayments.some(function (p) { return p.workerId === workerId && p.monthKey === monthKey; });
  }
  function salaryStatement(state, workerId, today) {
    var worker = state.workers.find(function (x) { return x.id === workerId; });
    if (!worker) return [];
    var t = today || todayISO();
    return dueMonthKeys(worker, t).map(function (mk) {
      var rate = rateForMonth(state, worker, mk);
      var paid = state.salaryPayments.filter(function (p) { return p.workerId === workerId && p.monthKey === mk; })
        .reduce(function (a, p) { return a + p.amountMinor; }, 0);
      return { monthKey: mk, rateMinor: rate, paidMinor: paid, owedMinor: Math.max(0, rate - paid) };
    });
  }
  function salaryTotalOwed(state, workerId, today) {
    return salaryStatement(state, workerId, today).reduce(function (a, r) { return a + r.owedMinor; }, 0);
  }
  function addWorker(state, o) {
    if (!o.name || !String(o.name).trim()) throw new Error("Worker name is required");
    if (!(o.monthlySalaryMinor >= 0)) throw new Error("Salary cannot be negative");
    var id = nextId(state);
    state.workers.push({
      id: id, name: String(o.name).trim(), role: o.role || "", phone: o.phone || "",
      monthlySalaryMinor: o.monthlySalaryMinor || 0, startDate: o.startDate || todayISO(),
      status: o.status || "ACTIVE", notes: o.notes || "", leftDate: o.leftDate || ""
    });
    if (!state.salaryRates) state.salaryRates = [];
    state.salaryRates.push({ id: nextId(state), workerId: id, amountMinor: o.monthlySalaryMinor || 0, effectiveDate: state.workers[state.workers.length - 1].startDate });
    log(state, "Worker", id, "CREATE", o.name);
    return id;
  }
  function updateWorker(state, id, patch) {
    var w = state.workers.find(function (x) { return x.id === id; });
    if (!w) throw new Error("Worker not found");
    var oldSalary = w.monthlySalaryMinor;
    Object.assign(w, patch);
    if (w.status === "LEFT" && !w.leftDate) w.leftDate = todayISO();
    if (patch.monthlySalaryMinor !== undefined && patch.monthlySalaryMinor !== oldSalary) {
      if (!state.salaryRates) state.salaryRates = [];
      var eff = todayISO();
      var existing = state.salaryRates.find(function (r) { return r.workerId === id && r.effectiveDate === eff; });
      if (existing) existing.amountMinor = patch.monthlySalaryMinor;
      else state.salaryRates.push({ id: nextId(state), workerId: id, amountMinor: patch.monthlySalaryMinor, effectiveDate: eff });
    }
    log(state, "Worker", id, "UPDATE", w.name);
  }
  function deleteSalaryPayment(state, id) {
    var pay = state.salaryPayments.find(function (x) { return x.id === id; });
    if (!pay) return;
    if (pay.expenseId) deleteExpense(state, pay.expenseId);
    state.salaryPayments = state.salaryPayments.filter(function (x) { return x.id !== id; });
    log(state, "SalaryPayment", id, "DELETE", pay.monthKey);
  }
  function deleteWorker(state, id) {
    var w = state.workers.find(function (x) { return x.id === id; });
    if (!w) return;
    state.salaryPayments.filter(function (x) { return x.workerId === id; }).slice().forEach(function (x) { deleteSalaryPayment(state, x.id); });
    state.salaryRates = (state.salaryRates || []).filter(function (x) { return x.workerId !== id; });
    state.workers = state.workers.filter(function (x) { return x.id !== id; });
    log(state, "Worker", id, "DELETE", w.name);
  }
  function recordSalaryPayment(state, o) {
    if (!(o.amountMinor > 0)) throw new Error("Amount must be greater than zero");
    if (!/^\d{4}-\d{2}$/.test(o.monthKey || "")) throw new Error("Month must be in YYYY-MM format");
    var worker = state.workers.find(function (x) { return x.id === o.workerId; });
    if (!worker) throw new Error("Worker not found");
    var rate = rateForMonth(state, worker, o.monthKey);
    var alreadyPaid = state.salaryPayments.filter(function (p) { return p.workerId === o.workerId && p.monthKey === o.monthKey; })
      .reduce(function (a, p) { return a + p.amountMinor; }, 0);
    if (alreadyPaid >= rate) throw new Error("Salary for " + worker.name + " in " + o.monthKey + " is already fully paid");
    if (o.amountMinor > rate - alreadyPaid) throw new Error("Payment exceeds the remaining salary for " + o.monthKey);
    var cat = catByKey(state, "EXPENSE", "salaries");
    var expId = addExpense(state, {
      categoryId: cat ? cat.id : 0, amountMinor: o.amountMinor, date: o.date,
      description: "Salary: " + worker.name + " (" + o.monthKey + ")", supplier: worker.name,
      paymentMethod: o.paymentMethod || "Cash", notes: o.notes || ""
    });
    var exp = state.expenses.find(function (x) { return x.id === expId; });
    var id = nextId(state);
    state.salaryPayments.push({
      id: id, workerId: o.workerId, amountMinor: o.amountMinor, date: o.date, monthKey: o.monthKey,
      paymentMethod: o.paymentMethod || "Cash", txId: exp ? exp.txId : 0, expenseId: expId, notes: o.notes || ""
    });
    log(state, "SalaryPayment", id, "CREATE", o.monthKey + " " + o.amountMinor);
    return id;
  }
  function updateSalaryPayment(state, id, patch) {
    var pay = state.salaryPayments.find(function (x) { return x.id === id; });
    if (!pay) throw new Error("Salary payment not found");
    if (!(patch.amountMinor > 0)) throw new Error("Amount must be greater than zero");
    if (!/^\d{4}-\d{2}$/.test(patch.monthKey || "")) throw new Error("Month must be in YYYY-MM format");
    var worker = state.workers.find(function (x) { return x.id === pay.workerId; });
    if (worker) {
      var rate = rateForMonth(state, worker, patch.monthKey);
      var paidByOthers = state.salaryPayments.filter(function (x) { return x.id !== id && x.workerId === pay.workerId && x.monthKey === patch.monthKey; })
        .reduce(function (a, x) { return a + x.amountMinor; }, 0);
      if (patch.amountMinor > rate - paidByOthers) throw new Error("Payment exceeds the remaining salary for " + patch.monthKey);
    }
    Object.assign(pay, patch);
    var desc = "Salary: " + (worker ? worker.name : "Worker") + " (" + pay.monthKey + ")";
    var exp = state.expenses.find(function (x) { return x.id === pay.expenseId; });
    if (exp) { exp.amountMinor = pay.amountMinor; exp.date = pay.date; exp.description = desc; exp.paymentMethod = pay.paymentMethod; exp.notes = pay.notes || ""; }
    var tx = exp ? txById(state, exp.txId) : null;
    if (tx) { tx.amountMinor = pay.amountMinor; tx.date = pay.date; tx.description = desc; tx.paymentMethod = pay.paymentMethod; }
    log(state, "SalaryPayment", id, "UPDATE", pay.monthKey);
  }

  function rememberParty(state, listName, name) {
    name = String(name || "").trim();
    if (!name) return;
    if (!state[listName].some(function (x) { return x.name.toLowerCase() === name.toLowerCase(); })) {
      state[listName].push({ id: nextId(state), name: name, phone: "", notes: "" });
    }
  }

  // ---- summary (mirrors FinanceCalculator) ----
  function inPeriod(date, from, to) { return (!from || date >= from) && (!to || date <= to); }
  function sumBy(list, keyFn, valFn) {
    var out = {};
    list.forEach(function (x) { var k = keyFn(x) || "Other"; out[k] = (out[k] || 0) + valFn(x); });
    return out;
  }
  function summarize(state, from, to) {
    var txs = state.txs.filter(function (t) { return inPeriod(t.date, from, to); });
    var incomes = state.incomes.filter(function (i) { return inPeriod(i.date, from, to); });
    function txSum(type) { return txs.filter(function (t) { return t.type === type; }).reduce(function (a, t) { return a + t.amountMinor; }, 0); }
    function allTxSum(type) { return state.txs.filter(function (t) { return t.type === type; }).reduce(function (a, t) { return a + t.amountMinor; }, 0); }

    var capital = txSum("CAPITAL_IN");
    var additionalInv = txSum("ADDITIONAL_INVESTMENT");
    var livestockPurchases = txSum("LIVESTOCK_PURCHASE");
    var opex = txSum("OPERATING_EXPENSE");
    var loansIn = txSum("LOAN_RECEIVED");
    var loansOut = txSum("LOAN_REPAYMENT");
    var withdrawals = txSum("OWNER_WITHDRAWAL");
    var incomeTotal = incomes.reduce(function (a, i) { return a + i.totalMinor; }, 0);
    var cashReceived = incomes.reduce(function (a, i) { return a + i.receivedMinor; }, 0);
    function incomeByKey(key) { return incomes.filter(function (i) { return i.categoryKey === key; }).reduce(function (a, i) { return a + i.totalMinor; }, 0); }

    var cashBalance = state.profile.openingCashMinor + allTxSum("CAPITAL_IN") +
      state.incomes.reduce(function (a, i) { return a + i.receivedMinor; }, 0) +
      allTxSum("LOAN_RECEIVED") - allTxSum("LOAN_REPAYMENT") - allTxSum("OWNER_WITHDRAWAL") -
      allTxSum("ADDITIONAL_INVESTMENT") - allTxSum("LIVESTOCK_PURCHASE") - allTxSum("OPERATING_EXPENSE");

    var asOf = to || null;
    var countsByGroup = {};
    state.movements.filter(function (m) { return !asOf || m.date <= asOf; }).forEach(function (m) {
      if (m.groupId) countsByGroup[m.groupId] = (countsByGroup[m.groupId] || 0) + signedQty(m);
    });
    var bySpecies = sumBy(state.movements.filter(function (m) { return (!asOf || m.date <= asOf) && m.species; }),
      function (m) { return m.species; }, function (m) { return signedQty(m); });
    Object.keys(bySpecies).forEach(function (k) { if (bySpecies[k] === 0) delete bySpecies[k]; });

    var alive = state.animals.filter(function (a) { return a.status === "ACTIVE"; });
    var estimatedValue = alive.filter(function (a) { return !a.groupId; }).reduce(function (s, a) { return s + (a.currentValueMinor || 0); }, 0);
    var perGroupIndividual = {};
    alive.filter(function (a) { return a.groupId; }).forEach(function (a) {
      perGroupIndividual[a.groupId] = (perGroupIndividual[a.groupId] || 0) + (a.currentValueMinor || 0);
    });
    state.groups.forEach(function (g) {
      var byHead = (g.estimatedPerHeadMinor || 0) * Math.max(0, countsByGroup[g.id] || 0);
      estimatedValue += Math.max(byHead, perGroupIndividual[g.id] || 0);
    });
    var known = {};
    state.groups.forEach(function (g) { known[g.id] = 1; });
    Object.keys(countsByGroup).forEach(function (gid) { if (!known[gid]) estimatedValue += perGroupIndividual[gid] || 0; });

    // monthly buckets
    var monthly = [];
    var allDays = state.txs.map(function (t) { return t.date; }).concat(state.incomes.map(function (i) { return i.date; }));
    var startMonth, endMonth;
    if (from) startMonth = from.slice(0, 7);
    else if (allDays.length) startMonth = allDays.slice().sort()[0].slice(0, 7);
    else startMonth = todayISO().slice(0, 7);
    if (to) endMonth = to.slice(0, 7);
    else if (allDays.length) endMonth = allDays.slice().sort().pop().slice(0, 7);
    else endMonth = todayISO().slice(0, 7);
    var cursor = startMonth; var guard = 0;
    while (cursor <= endMonth && guard < 120) {
      var inMonthTxs = txs.filter(function (t) { return t.date.slice(0, 7) === cursor; });
      monthly.push({
        label: cursor,
        incomeMinor: incomes.filter(function (i) { return i.date.slice(0, 7) === cursor; }).reduce(function (a, i) { return a + i.totalMinor; }, 0),
        expenseMinor: inMonthTxs.filter(function (t) { return t.type === "OPERATING_EXPENSE"; }).reduce(function (a, t) { return a + t.amountMinor; }, 0),
        investmentMinor: inMonthTxs.filter(function (t) { return t.type === "ADDITIONAL_INVESTMENT" || t.type === "LIVESTOCK_PURCHASE"; }).reduce(function (a, t) { return a + t.amountMinor; }, 0)
      });
      var y = parseInt(cursor.slice(0, 4), 10), mo = parseInt(cursor.slice(5, 7), 10);
      mo++; if (mo > 12) { mo = 1; y++; }
      cursor = y + "-" + pad(mo);
      guard++;
    }

    return {
      capitalContributedMinor: capital,
      additionalInvestmentsMinor: additionalInv,
      livestockPurchasesMinor: livestockPurchases,
      operatingExpensesMinor: opex,
      operatingIncomeMinor: incomeTotal,
      operatingProfitMinor: incomeTotal - opex,
      livestockSalesMinor: incomeByKey("livestock_sales"),
      cropSalesMinor: incomeByKey("crop_sales"),
      milkSalesMinor: incomeByKey("milk_sales"),
      cashReceivedMinor: cashReceived,
      loansReceivedMinor: loansIn,
      loanRepaymentsMinor: loansOut,
      withdrawalsMinor: withdrawals,
      netCashFlowMinor: capital + cashReceived + loansIn - loansOut - withdrawals - additionalInv - livestockPurchases - opex,
      expensesByCategory: sumBy(txs.filter(function (t) { return t.type === "OPERATING_EXPENSE"; }), function (t) { return t.categoryName || "Other"; }, function (t) { return t.amountMinor; }),
      incomeByCategory: sumBy(incomes, function (i) { return i.categoryName || "Other income"; }, function (i) { return i.totalMinor; }),
      investmentsByCategory: sumBy(txs.filter(function (t) { return t.type === "ADDITIONAL_INVESTMENT"; }), function (t) { return t.categoryName || "Other investments"; }, function (t) { return t.amountMinor; }),
      cashBalanceMinor: cashBalance,
      livestockCount: totalCount(state, asOf),
      livestockBySpecies: bySpecies,
      livestockByGroup: countsByGroup,
      estimatedLivestockValueMinor: estimatedValue,
      assetPurchaseValueMinor: state.assets.reduce(function (a, x) { return a + x.purchaseCostMinor; }, 0),
      estimatedAssetValueMinor: state.assets.filter(function (a) { return a.status === "ACTIVE"; }).reduce(function (a, x) { return a + x.currentValueMinor; }, 0),
      loansOutstandingMinor: state.loans.reduce(function (a, l) { return a + Math.max(0, l.principalMinor - loanRepaid(state, l.id)); }, 0),
      receivablesOutstandingMinor: state.incomes.reduce(function (a, i) { return a + Math.max(0, i.totalMinor - i.receivedMinor); }, 0),
      monthly: monthly
    };
  }

  function csvEscape(v) {
    v = String(v === null || v === undefined ? "" : v);
    if (v.indexOf(",") >= 0 || v.indexOf('"') >= 0 || v.indexOf("\n") >= 0) return '"' + v.replace(/"/g, '""') + '"';
    return v;
  }
  function buildCsv(headers, rows) {
    var lines = [headers.map(csvEscape).join(",")];
    rows.forEach(function (r) { lines.push(r.map(csvEscape).join(",")); });
    return lines.join("\n") + "\n";
  }

  var api = {
    parseToMinor: parseToMinor, parseSignedToMinor: parseSignedToMinor, minorToPlain: minorToPlain,
    formatMoney: formatMoney, todayISO: todayISO, presetRange: presetRange,
    createState: createState, addCategory: addCategory, addStandaloneTx: addStandaloneTx,
    addLoan: addLoan, addLoanPayment: addLoanPayment, deleteLoan: deleteLoan, loanOutstanding: loanOutstanding,
    addInvestment: addInvestment, deleteInvestment: deleteInvestment,
    addExpense: addExpense, deleteExpense: deleteExpense, addIncome: addIncome, deleteIncome: deleteIncome,
    addCustomerPayment: addCustomerPayment,
    createGroup: createGroup, addAnimal: addAnimal, recordMovement: recordMovement, recordTransfer: recordTransfer,
    sellLivestock: sellLivestock, deleteMovement: deleteMovement,
    addFeed: addFeed, deleteFeed: deleteFeed, addHealth: addHealth, deleteHealth: deleteHealth,
    countForGroup: countForGroup, totalCount: totalCount,
    rememberParty: rememberParty,
    addWorker: addWorker, updateWorker: updateWorker, deleteWorker: deleteWorker,
    recordSalaryPayment: recordSalaryPayment, updateSalaryPayment: updateSalaryPayment,
    deleteSalaryPayment: deleteSalaryPayment, salaryPaidForMonth: salaryPaidForMonth,
    salaryStatement: salaryStatement, salaryTotalOwed: salaryTotalOwed, rateForMonth: rateForMonth,
    summarize: summarize, buildCsv: buildCsv, csvEscape: csvEscape
  };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  global.FarmCalc = api;
})(typeof window !== "undefined" ? window : globalThis);
