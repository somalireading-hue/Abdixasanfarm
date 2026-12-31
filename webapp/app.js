/* FarmLedger web app — UI layer. All money/livestock logic lives in calc.js
 * (window.FarmCalc), which is unit-tested and mirrors the Android engine. */
(function () {
  "use strict";
  var C = window.FarmCalc;
  var KEY = "farmledger-web-v1";

  var STR = {
    en: {
      tagline: "Know exactly what you invested, spent, earned and own.",
      dashboard: "Dashboard", investments: "Investments", livestock: "Livestock", farm_crops: "Farm & Crops",
      expenses: "Expenses", income: "Income", reports: "Reports", settings: "Settings",
      total_capital: "Capital invested", total_additional_inv: "Additional investments", total_income: "Total income",
      total_opex: "Operating expenses", total_livestock_purchases: "Livestock purchases", total_asset_purchases: "Farm asset purchases",
      livestock_sales_t: "Livestock sales", crop_sales_t: "Crop sales", operating_profit: "Operating profit / loss",
      current_livestock: "Current livestock", est_livestock_value: "Est. livestock value", est_asset_value: "Est. asset value",
      cash_balance: "Cash balance", opening_balance: "Opening cash balance",
      today: "Today", this_week: "This week", this_month: "This month", this_year: "This year", all_time: "All time", custom: "Custom",
      from: "From", to: "To", apply: "Apply",
      add_investment: "Add Investment", add_livestock: "Add Livestock", record_expense: "Record Expense",
      record_income: "Record Income", record_sale: "Record Livestock Sale", add_harvest: "Record Harvest",
      add: "Add", save: "Save", cancel: "Cancel", delete: "Delete", edit: "Edit",
      name: "Name", category: "Category", amount: "Amount", date: "Date", description: "Description",
      supplier: "Supplier / seller", customer: "Customer", payment_method: "Payment method", notes: "Notes",
      quantity: "Quantity", unit: "Unit", unit_price: "Unit price", total: "Total", received_amt: "Amount received",
      still_outstanding: "Still owed", search: "Search…", no_records: "No records yet. Use the form above to create your first record.",
      confirm_delete: "Delete this record? This cannot be undone.",
      investment_name: "Investment name", assets: "Farm assets", asset_name: "Asset name",
      current_value: "Current estimated value", purchase_price: "Purchase price", purchase_date: "Purchase date", status: "Status",
      active: "Active", animals: "Animals", groups: "Groups", individual: "Individual animal", group_label: "Livestock group",
      animal_tag: "Tag / ID number", species: "Species", breed: "Breed", sex: "Sex", birth_date: "Date of birth (if known)",
      est_age: "Estimated age", weight: "Weight", location: "Location", health_status: "Health status", healthy: "Healthy",
      movements: "Livestock movements", purchase: "Purchase", birth: "Birth", received_m: "Received", death: "Death",
      transfer: "Transfer", given_away: "Given away", sale: "Sale", transfer_in: "Transferred in", transfer_out: "Transferred out",
      no_group: "No group", number_of_animals: "Number of animals", avg_cost: "Average cost per animal",
      health_records: "Health records", vet_visit: "Veterinary visit", medicine_t: "Medicine / treatment", vaccination: "Vaccination",
      treatment_t: "Treatment", disease_t: "Disease", next_due: "Next due date", vet_name: "Vet / provider", cost: "Cost",
      feed_records: "Feeding records", feed_type: "Feed type",
      fields: "Fields & plots", add_field: "Add field", field_name: "Field name", field_size: "Field size",
      crop_cycles: "Crop cycles", planting_date: "Planting date", harvest_date: "Harvest date", harvests: "Harvests",
      crop_name: "Crop name", crop_profit: "Cycle profit / loss", cycle_expenses: "Cycle expenses", cycle_sales: "Cycle sales",
      expense_cat: "Expense category", income_cat: "Income category", custom_category: "New category name", add_category_btn: "Add category",
      loans: "Loans", add_loan: "Add loan", add_repayment: "Record repayment", lender: "Lender", principal: "Principal amount",
      due_date: "Due date", outstanding_loans: "Loans outstanding", outstanding_receivables: "Customers still owe you",
      capital_contribution: "Capital contribution", owner_withdrawal_t: "Owner withdrawal", add_capital: "Add capital", add_withdrawal: "Record withdrawal",
      reports_title: "Financial reports", export_csv: "Export CSV", export_pdf: "Print / PDF", share_t: "Share",
      backup_t: "Backup & restore", export_backup: "Export backup file", restore_backup: "Restore from backup",
      language_t: "Language", english: "English", somali: "Af-Soomaali", currency_t: "Currency",
      currency_code: "Currency code", currency_symbol: "Currency symbol", farm_name: "Farm name", owner_name: "Owner name",
      farm_location: "Farm location", custom_units: "Custom measurement units (comma separated)", default_unit: "Default quantity unit",
      pin_lock: "PIN app lock", set_pin: "Set PIN", remove_pin: "Remove PIN", enter_pin: "Enter your PIN", unlock: "Unlock",
      wrong_pin: "Wrong PIN. Try again.", new_pin: "New PIN (4+ digits)", history: "Change history",
      profit_trend: "Profit trend by month", income_expenses_chart: "Income vs expenses",
      money_note: "Estimated animal & asset values show your wealth — they are NOT cash in hand and NOT profit. Profit = sales income − operating expenses.",
      record_payment: "Record customer payment", product_sold: "Product / animal sold", linked_group: "Linked livestock group",
      linked_cycle: "Linked crop cycle", no_link: "None", total_invested: "Total invested", breakdown: "Breakdown by category",
      feeding_costs: "Feeding costs", feed_for_group: "Feed purchase", add_health: "Add health record", add_feed: "Record feed purchase",
      add_movement: "Record movement", saved_ok: "Saved.", backup_saved: "Backup downloaded. Keep it somewhere safe.",
      restore_done: "Backup restored.", quick_actions: "Quick actions", recent_activity: "Recent activity",
      no_activity: "Nothing recorded in this period yet.", custom_species: "Other animal type…", group_name: "Group name",
      create_asset_too: "Also add as a farm asset", asset_category_f: "Asset category", per_head_value: "Estimated value per head",
      qty_available_note: "Available now", erase_data: "Erase all farm data", cash_received_t: "Cash received",
      net_cash_flow: "Net cash flow (period)", loans_are_not_income: "Loans are borrowed cash — never income. Withdrawals are not expenses.",
      select_report: "Choose a report, filter by date, then export. PDF uses your browser print dialog (Save as PDF).",
      period_label: "Showing", optional: "optional", view_all: "View all", male: "Male", female: "Female", unknown: "Unknown",
      footer: "FarmLedger · Works fully offline · Your data stays on this device",
      crops_hint: "Seeds, fertilizer, labour & irrigation: record them in Expenses and link the crop cycle. Crop sales: record in Income and link the cycle."
,
      workers: "Workers", add_worker: "Add worker", worker_name: "Worker name", role: "Role / job", phone: "Phone",
      monthly_salary: "Monthly salary", start_date: "Start date", pay_salary: "Pay salary", record_salary: "Record salary payment",
      payment_month: "Month being paid (YYYY-MM)", paid_this_month: "Paid this month", not_paid_yet: "Not paid yet",
      monthly_payroll: "Monthly payroll (active workers)", salary_history: "Salary payments", left_s: "Left", active_w: "Active",
      salary_owed: "Salary owed", total_owed: "Total owed", unpaid_months: "Unpaid months",
      no_salary_owed: "No salary owed", all_paid_due: "All due salary paid",
      leaving_date: "Leaving date (blank if still working)",
      salary_rate_note: "Changing the monthly salary applies from now on; earlier unpaid months keep their old rate.",
      paid_amt: "Paid", owed_amt: "Owed", due_monthly_salary: "Due monthly salary", key_figures: "Key figures",
      tx_capital_in: "Capital paid in", tx_additional_investment: "Additional investment",
      tx_livestock_purchase: "Livestock purchase", tx_operating_expense: "Operating expense",
      tx_income_cash: "Income received", tx_loan_received: "Loan received",
      tx_loan_repayment: "Loan repayment", tx_owner_withdrawal: "Owner withdrawal",
      nav_home: "Home", nav_money: "Money", nav_herd: "Herd", nav_farm: "Farm", nav_more: "More", back: "Back",
      available_cash_l: "Available cash", operating_profit_l: "Operating profit / (loss)", more_subtitle: "Reports, workers and settings"
    },
    so: {
      tagline: "Ogow sida saxda ah inta aad gelisay, kharash-garaysay, kasbatay iyo waxaad leedahay.",
      dashboard: "Bogga hore", investments: "Maal-gashi", livestock: "Xoolaha", farm_crops: "Beeraha & Dalagyada",
      expenses: "Kharashka", income: "Dakhliga", reports: "Warbixinada", settings: "Dejinta",
      total_capital: "Raasumaalka la geliyay", total_additional_inv: "Maal-gashi dheeraad ah", total_income: "Wadarta dakhliga",
      total_opex: "Kharashka hawlgalka", total_livestock_purchases: "Iibsiga xoolaha", total_asset_purchases: "Iibsiga hantida beeraha",
      livestock_sales_t: "Iibka xoolaha", crop_sales_t: "Iibka dalagyada", operating_profit: "Faa'iido / khasaaraha hawlgalka",
      current_livestock: "Xoolaha hadda jira", est_livestock_value: "Qiimaha la qiyaasay ee xoolaha", est_asset_value: "Qiimaha la qiyaasay ee hantida",
      cash_balance: "Haraaga lacagta", opening_balance: "Haraaga lacagta ee bilowga",
      today: "Maanta", this_week: "Toddobaadkan", this_month: "Bishan", this_year: "Sannadkan", all_time: "Dhammaan", custom: "Waqtiga gaarka ah",
      from: "Laga bilaabo", to: "Ilaa", apply: "Codso",
      add_investment: "Ku dar maal-gashi", add_livestock: "Ku dar xoolo", record_expense: "Diiwaan geli kharash",
      record_income: "Diiwaan geli dakhli", record_sale: "Diiwaan geli iib xoolo", add_harvest: "Diiwaan geli goosasho",
      add: "Ku dar", save: "Kaydi", cancel: "Jouji", delete: "Tirtir", edit: "Wax ka beddel",
      name: "Magaca", category: "Qaybta", amount: "Lacagta", date: "Taariikhda", description: "Sharaxaadda",
      supplier: "Alaab-qeybiyaha / iibiyaha", customer: "Macmiilka", payment_method: "Habka bixinta", notes: "Xusuus-qor",
      quantity: "Tirada", unit: "Unugga", unit_price: "Qiimaha unug kasta", total: "Wadarta", received_amt: "Lacagta la qaatay",
      still_outstanding: "Weli la leeyahay (dayn)", search: "Raadi…", no_records: "Wali wax lama diiwaan-gelin. Isticmaal foomka kor ku dar.",
      confirm_delete: "Ma hubtaa inaad tirtirto? Lama soo celin karo.",
      investment_name: "Magaca maal-gashiga", assets: "Hantida beeraha", asset_name: "Magaca hantida",
      current_value: "Qiimaha hadda la qiyaasay", purchase_price: "Qiimaha iibsiga", purchase_date: "Taariikhda iibsiga", status: "Xaaladda",
      active: "Shaqaynaya", animals: "Xayawaannada", groups: "Kooxaha", individual: "Xayawaan gaar ah", group_label: "Kooxda xoolaha",
      animal_tag: "Lambarka calaamadda / aqoonsiga", species: "Nooca xoolaha", breed: "Taranka", sex: "Jinsiga", birth_date: "Taariikhda dhalashada (haddii la yaqaan)",
      est_age: "Da'da la qiyaasay", weight: "Miisaanka", location: "Goobta", health_status: "Xaaladda caafimaadka", healthy: "Caafimaad qaba",
      movements: "Isbeddelka xoolaha", purchase: "Iibsi", birth: "Dhalasho", received_m: "Helay", death: "Dhimasho",
      transfer: "Wareejin", given_away: "La siiyay qof kale", sale: "Iib", transfer_in: "Loo wareejiyay gudaha", transfer_out: "Loo wareejiyay dibadda",
      no_group: "Koox ma leh", number_of_animals: "Tirada xoolaha", avg_cost: "Celceliska qiimaha xayawaan kasta",
      health_records: "Diiwaanka caafimaadka", vet_visit: "Booqashada dhakhtarka xoolaha", medicine_t: "Dawo / daweyn", vaccination: "Talaal",
      treatment_t: "Daweyn", disease_t: "Cudur", next_due: "Taariikhda xigta ee la filayo", vet_name: "Dhakhtarka / Bixiyaha", cost: "Qiimaha",
      feed_records: "Diiwaanka quudinta", feed_type: "Nooca quudka",
      fields: "Beeraha & dhulalka", add_field: "Ku dar beer", field_name: "Magaca beeraha", field_size: "Cabbirka beeraha",
      crop_cycles: "Wareegyada dalagyada", planting_date: "Taariikhda beeritaanka", harvest_date: "Taariikhda goosashada", harvests: "Goosasho",
      crop_name: "Magaca dalagga", crop_profit: "Faa'iido/khasaare wareegga", cycle_expenses: "Kharashka wareegga", cycle_sales: "Iibka wareegga",
      expense_cat: "Qaybta kharashka", income_cat: "Qaybta dakhliga", custom_category: "Magaca qayb cusub", add_category_btn: "Ku dar qayb",
      loans: "Daymaha", add_loan: "Ku dar dayn", add_repayment: "Diiwaan geli bixin", lender: "Dayn-bixiyaha", principal: "Lacagta daynta oo dhan",
      due_date: "Taariikhda lagu leeyahay", outstanding_loans: "Daymaha haray", outstanding_receivables: "Macmiisha weli kugu leh",
      capital_contribution: "Raasumaalka aad gelisay", owner_withdrawal_t: "Lacag aad ka qaadatay", add_capital: "Ku dar raasumaal", add_withdrawal: "Diiwaan geli qaadasho",
      reports_title: "Warbixinada maaliyadda", export_csv: "La soo dejiso CSV", export_pdf: "Daabac / PDF", share_t: "La wadaag",
      backup_t: "Kaydinta & soo celinta", export_backup: "Soo dejiso faylka kaydka", restore_backup: "Soo celi kaydka",
      language_t: "Luqadda", english: "English", somali: "Af-Soomaali", currency_t: "Lacagta",
      currency_code: "Koodhka lacagta", currency_symbol: "Summadda lacagta", farm_name: "Magaca beeraha", owner_name: "Magaca milkiilaha",
      farm_location: "Goobta beeraha", custom_units: "Unugyo cabbir oo gaar ah (xariiqyo)", default_unit: "Unugga tirada ee caadiga ah",
      pin_lock: "Qufulka PIN", set_pin: "Deji PIN", remove_pin: "Ka saar PIN-ka", enter_pin: "Geli PIN-kaaga", unlock: "Fur",
      wrong_pin: "PIN khalad ah. Isku day mar kale.", new_pin: "PIN cusub (4+ nambaro)", history: "Taariikhda isbeddellada",
      profit_trend: "Isbeddelka faa'iidada billaha ah", income_expenses_chart: "Dakhliga iyo kharashka",
      money_note: "Qiimayaasha xoolaha iyo hantida waa qiyaas hanti — ma aha lacag caddaan ah mana aha faa'iido. Faa'iidada = iibka − kharashka hawlgalka.",
      record_payment: "Diiwaan geli bixinta macaamiilka", product_sold: "Alaabta / xoolaha la iibiyay", linked_group: "Kooxda xoolaha ee la xidhiidha",
      linked_cycle: "Wareegga dalagga ee la xidhiidha", no_link: "Midna", total_invested: "Wadarta maal-gashiga", breakdown: "Qaybinta",
      feeding_costs: "Qiimaha quudinta", feed_for_group: "Iibsiga quudka", add_health: "Ku dar diiwaanka caafimaadka", add_feed: "Diiwaan geli iibsiga quudka",
      add_movement: "Diiwaan geli isbeddel", saved_ok: "Waa la kaydiyay.", backup_saved: "Kaydka waa la soo dejiyay. Kaydi meel ammaan ah.",
      restore_done: "Kaydka waa la soo celiyay.", quick_actions: "Fal-dhaqan degdeg ah", recent_activity: "Hawlihii ugu dambeeyay",
      no_activity: "Waqtigan wax lama diiwaan-gelin.", custom_species: "Nooc kale oo xoolo ah…", group_name: "Magaca kooxda",
      create_asset_too: "Sidoo kale ku dar sida hanti beeraha", asset_category_f: "Qaybta hantida", per_head_value: "Qiimaha la qiyaasay xayawaan kasta",
      qty_available_note: "Hadda la heli karo", erase_data: "Tirtir dhammaan xogta beeraha", cash_received_t: "Lacagta la qaatay",
      net_cash_flow: "Socodka lacagta caddaanka (waqtigan)", loans_are_not_income: "Dayntu waa lacag la amaahay — marna dakhli ma aha. Qaadashada milkiilaha kharash ma aha.",
      select_report: "Dooro warbixin, filter taariikhda, kadibna soo dejiso. PDF-ku wuxuu isticmaalaa dialog-ga daabacaadda (Save as PDF).",
      period_label: "Waxaad arkaysaa", optional: "ikhtiyaari", view_all: "Arag dhammaan", male: "Lab", female: "Dhidig", unknown: "Lama yaqaan",
      footer: "FarmLedger · Si buuxda ayuu u shaqeeyaa offline · Xogtaadu waxay joogtaa qalabkan",
      crops_hint: "Hadhuudhka, bacriminta, shaqaaluhu: ku diiwaan geli Kharashka oo la xidhiidh wareegga. Iibka dalagga: ku diiwaan geli Dakhliga oo la xidhiidh wareegga."
,
      workers: "Shaqaalaha", add_worker: "Ku dar shaqaale", worker_name: "Magaca shaqaalaha", role: "Shaqada", phone: "Telefoonka",
      monthly_salary: "Mushaharka billaha", start_date: "Taariikhda bilowga", pay_salary: "Bixi mushaharka", record_salary: "Diiwaan geli bixinta mushaharka",
      payment_month: "Bisha la bixinayo (YYYY-MM)", paid_this_month: "La bixiyay bishan", not_paid_yet: "Lama bixinin weli",
      monthly_payroll: "Wadarta mushaharka billaha (shaqaale firfircoon)", salary_history: "Bixinta mushaharka", left_s: "Baxay", active_w: "Firfircoon",
      salary_owed: "Mushahar lagu leeyahay", total_owed: "Wadarta lagu leeyahay", unpaid_months: "Bilaha aan la bixin",
      no_salary_owed: "Mushahar lama leh", all_paid_due: "Mushaharka la gaadhay oo dhan waa la bixiyay",
      leaving_date: "Taariikhda bixitaanka (madhan haddii weli shaqeynayo)",
      salary_rate_note: "Badalka mushaharka billaha wuxuu dhaqan galayaa laga bilaabo hadda; bilaha hore ee aan la bixin waxay ilaalinayaan qiimihii hore.",
      paid_amt: "La bixiyay", owed_amt: "Lagu leeyahay", due_monthly_salary: "Mushaharka la gaadhay", key_figures: "Tirooyinka muhiimka ah",
      tx_capital_in: "Raasamaalka la geliyay", tx_additional_investment: "Maal-gashi dheeraad ah",
      tx_livestock_purchase: "Iibsashada xoolaha", tx_operating_expense: "Kharash hawlgal",
      tx_income_cash: "Dakhliga la helay", tx_loan_received: "Amaah la helay",
      tx_loan_repayment: "Bixinta amaahda", tx_owner_withdrawal: "Lacag la baxday (milkiilaha)",
      nav_home: "Home", nav_money: "Lacagta", nav_herd: "Xoolaha", nav_farm: "Beeraha", nav_more: "Kale", back: "Dib",
      available_cash_l: "Lacagta la heli karo", operating_profit_l: "Faa'iido / khasaare", more_subtitle: "Warrabino, shaqaale iyo dejin"
    }
  };

  var state, ui = {
    section: "dashboard", preset: "all", from: "", to: "", openForm: "", editing: {},
    report: "monthly_pnl", selectedCycle: 0, selectedGroup: 0, showAllMovements: false
  };
  var SECTIONS = [
    ["dashboard", "🏠"], ["investments", "💰"], ["livestock", "🐐"], ["crops", "🌾"],
    ["expenses", "🧾"], ["income", "💵"], ["reports", "📊"], ["settings", "⚙️"]
  ];
  var SPECIES = ["Cattle", "Camel", "Goat", "Sheep", "Chicken", "Other"];
  var METHODS = ["Cash", "Mobile money", "Bank transfer", "Credit", "Other"];
  var CURRENCIES = [["USD", "$"], ["SLSH", "SlSh"], ["SOS", "SSh"], ["EUR", "€"], ["GBP", "£"], ["KES", "KSh"], ["ETB", "Br"], ["AED", "AED"], ["SAR", "SAR"], ["NGN", "₦"], ["INR", "₹"], ["PKR", "Rs"]];

  function t(k) { var lang = (state && state.settings.lang) || "en"; return (STR[lang] && STR[lang][k]) || STR.en[k] || k; }
  function esc(s) { return String(s === null || s === undefined ? "" : s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; }); }
  function fmt(minor) { return C.formatMoney(minor || 0, state.profile.currencySymbol, state.profile.currencyCode); }
  function plain(minor) { return C.minorToPlain(minor || 0); }
  function save() { try { localStorage.setItem(KEY, JSON.stringify(state)); } catch (e) { toast("⚠️ " + e.message); } }
  function load() {
    try {
      var raw = localStorage.getItem(KEY);
      if (raw) { state = JSON.parse(raw); if (state && state.profile && state.txs) return; }
    } catch (e) { /* fresh start */ }
    state = C.createState();
    save();
  }
  function toast(msg) {
    var el = document.getElementById("toast");
    el.textContent = msg; el.classList.remove("hidden");
    clearTimeout(el._t); el._t = setTimeout(function () { el.classList.add("hidden"); }, 3200);
  }
  function p0() { return state.profile; }
  function period() {
    if (ui.preset === "custom") {
      var f = ui.from || C.todayISO(), to = ui.to || C.todayISO();
      return [f, to];
    }
    return C.presetRange(ui.preset);
  }
  function presetLabel(k) {
    return k === "today" ? t("today") : k === "week" ? t("this_week") : k === "month" ? t("this_month") : k === "year" ? t("this_year") : k === "custom" ? t("custom") : t("all_time");
  }
  function periodHtml() {
    var keys = ["today", "week", "month", "year", "all", "custom"];
    var h = '<div class="period-row no-print">';
    keys.forEach(function (k) {
      h += '<button type="button" class="btn period-btn' + (ui.preset === k ? " primary" : "") + '" onclick="App.setPreset(\'' + k + '\')">' + esc(presetLabel(k)) + "</button>";
    });
    h += "</div>";
    if (ui.preset === "custom") {
      h += '<div class="form-grid"><div><label>' + t("from") + '</label><input type="date" id="pFrom" value="' + esc(ui.from) + '"></div>' +
        '<div><label>' + t("to") + '</label><input type="date" id="pTo" value="' + esc(ui.to) + '"></div></div>' +
        '<button type="button" class="btn primary" onclick="App.applyCustom()">' + t("apply") + "</button>";
    }
    return h;
  }
  function fld(name, label, val, type, extra) {
    return '<div><label>' + esc(label) + '</label><input name="' + name + '" type="' + (type || "text") + '" value="' + esc(val === undefined || val === null ? "" : val) + '" ' + (extra || "") + "></div>";
  }
  function moneyFld(name, label, minor, extra) {
    return fld(name, label, minor ? plain(minor) : "", "text", 'inputmode="decimal" placeholder="0.00" ' + (extra || ""));
  }
  function selFld(name, label, options, val) {
    var h = '<div><label>' + esc(label) + '</label><select name="' + name + '">';
    options.forEach(function (o) {
      var v = Array.isArray(o) ? o[0] : o, l = Array.isArray(o) ? o[1] : o;
      h += '<option value="' + esc(v) + '"' + (String(v) === String(val) ? " selected" : "") + ">" + esc(l) + "</option>";
    });
    return h + "</select></div>";
  }
  function cats(kind) { return state.categories.filter(function (c) { return c.kind === kind && c.active; }); }
  function catOpts(kind, sel) { return cats(kind).map(function (c) { return [c.id, c.name]; }); }
  function groupOpts(sel, withNone) {
    var o = withNone ? [[0, t("no_group")]] : [];
    state.groups.forEach(function (g) { o.push([g.id, g.name + " (" + g.species + ")"]); });
    return o;
  }
  function cycleOpts(sel, withNone) {
    var o = withNone ? [[0, t("no_link")]] : [];
    state.cycles.forEach(function (c) { o.push([c.id, c.cropName]); });
    return o;
  }
  function breakdownHtml(map) {
    var entries = Object.keys(map || {}).map(function (k) { return [k, map[k]]; }).sort(function (a, b) { return b[1] - a[1]; });
    if (!entries.length) return '<p class="note">—</p>';
    var max = Math.max.apply(null, entries.map(function (e) { return e[1]; }).concat([1]));
    return entries.map(function (e) {
      var pct = Math.max(2, Math.round((e[1] / max) * 100));
      return '<div class="bar-row"><span class="bar-label">' + esc(e[0]) + '</span><span class="bar-track"><span class="bar-fill" style="display:block;width:' + pct + '%"></span></span><span class="bar-val">' + esc(fmt(e[1])) + "</span></div>";
    }).join("");
  }
  function stat(label, value, cls, sub) {
    return '<div class="stat"><div class="label">' + esc(label) + '</div><div class="value ' + (cls || "") + '">' + esc(value) + "</div>" +
      (sub ? '<div class="sub2">' + esc(sub) + "</div>" : "") + "</div>";
  }
  function animalEmoji(sp) {
    var s = String(sp || "").toLowerCase();
    return s === "cattle" ? "🐄" : s === "camel" ? "🐪" : s === "goat" ? "🐐" : s === "sheep" ? "🐑" : s === "chicken" ? "🐔" : "🐾";
  }
  function txLabel(type) {
    var map = { CAPITAL_IN: t("tx_capital_in"), ADDITIONAL_INVESTMENT: t("tx_additional_investment"), LIVESTOCK_PURCHASE: t("tx_livestock_purchase"), OPERATING_EXPENSE: t("tx_operating_expense"), INCOME_CASH: t("tx_income_cash"), LOAN_RECEIVED: t("tx_loan_received"), LOAN_REPAYMENT: t("tx_loan_repayment"), OWNER_WITHDRAWAL: t("tx_owner_withdrawal") };
    return map[type] || type;
  }
  function moveLabel(type) {
    var map = { PURCHASE: t("purchase"), BIRTH: t("birth"), DEATH: t("death"), SALE: t("sale"), RECEIVED: t("received_m"), GIVEN_AWAY: t("given_away"), TRANSFER_IN: t("transfer_in"), TRANSFER_OUT: t("transfer_out") };
    return map[type] || type;
  }
  function searchBox() {
    return '<label>' + t("search") + '</label><input type="search" oninput="App.filterDom(this)" placeholder="' + esc(t("search")) + '">';
  }
  function formOpen(kind) { return ui.openForm === kind ? " open" : ""; }
  function newCatRow(kind) {
    return '<div><label>' + t("custom_category") + '</label><div class="btn-row" style="margin:4px 0"><input name="newCat_' + kind + '" placeholder="' + esc(t("custom_category")) + '">' +
      '<button type="button" class="btn" onclick="App.addCategory(\'' + kind + '\', this)">' + t("add_category_btn") + "</button></div></div>";
  }


  function moneySubnavHtml() {
    var items = [["investments", t("investments")], ["expenses", t("expenses")], ["income", t("income")]];
    var h = '<div class="subnav no-print">';
    items.forEach(function (it) {
      h += '<button type="button" class="btn period-btn' + (ui.section === it[0] ? " primary" : "") + '" onclick="App.goto(\'' + it[0] + '\')">' + esc(it[1]) + "</button>";
    });
    h += '<button type="button" class="btn period-btn" onclick="App.gotoWorkers()">👥 ' + esc(t("workers")) + "</button></div>";
    return h;
  }
  function backToMoreHtml(title) {
    return '<div class="no-print" style="margin:4px 0 8px"><button type="button" class="btn" onclick="App.goto(\'more\')">← ' + esc(t("back")) + " · " + esc(t("nav_more")) + '</button></div><h1>' + esc(title) + "</h1>";
  }

  // ---------------- More hub ----------------
  // ---------------- Dashboard ----------------
  function renderDashboard() {
    var range = period();
    var s = C.summarize(state, range[0], range[1]);
    var p = state.profile;
    var speciesSub = Object.keys(s.livestockBySpecies).map(function (k) { return k + ": " + s.livestockBySpecies[k]; }).join(" · ") || "—";
    var h = "<h1>" + esc(p.name) + "</h1>";
    if (p.location) h += '<p class="sub">' + esc(p.location) + "</p>";
    h += periodHtml();
    h += '<p class="sub"><strong>' + t("period_label") + ":</strong> " + esc(presetLabel(ui.preset)) + "</p>";
    h += '<div class="hero-card"><div class="hero-label">' + t("available_cash_l") + '</div>' +
      '<div class="hero-value">' + esc(fmt(s.cashBalanceMinor)) + '</div>' +
      '<div class="hero-sub">' + esc(t("opening_balance") + ": " + fmt(p.openingCashMinor)) + '</div>' +
      '<div class="hero-profit ' + (s.operatingProfitMinor >= 0 ? "" : "hero-neg") + '">' + esc(t("operating_profit_l") + ": " + fmt(s.operatingProfitMinor)) + "</div></div>";
    h += '<div class="stats">' +
      stat(t("total_income"), fmt(s.operatingIncomeMinor), "pos") +
      stat(t("total_opex"), fmt(s.operatingExpensesMinor), "neg") +
      stat(t("total_capital"), fmt(s.capitalContributedMinor)) +
      stat(t("current_livestock"), String(s.livestockCount), "", speciesSub + " · " + t("est_livestock_value") + ": " + fmt(s.estimatedLivestockValueMinor)) +
      "</div>";
    h += '<p class="note">' + t("money_note") + "</p>";
    h += '<h2 class="section">' + t("quick_actions") + "</h2><div class=\"btn-row\">" +
      '<button class="btn primary" onclick="App.quick(\'investments\',\'investment\')">➕ ' + t("add_investment") + "</button>" +
      '<button class="btn primary" onclick="App.quick(\'livestock\',\'animal\')">🐐 ' + t("add_livestock") + "</button>" +
      '<button class="btn primary" onclick="App.quick(\'expenses\',\'expense\')">🧾 ' + t("record_expense") + "</button>" +
      '<button class="btn primary" onclick="App.quick(\'income\',\'income\')">💵 ' + t("record_income") + "</button>" +
      '<button class="btn" onclick="App.quick(\'livestock\',\'sale\')">🐄 ' + t("record_sale") + "</button></div>";
    h += '<h2 class="section">' + t("recent_activity") + "</h2>";
    var recent = state.txs.slice().sort(function (a, b) { return b.date.localeCompare(a.date) || b.id - a.id; }).slice(0, 10);
    if (!recent.length) h += '<div class="empty">' + t("no_activity") + "</div>";
    recent.forEach(function (tx) {
      h += '<div class="item"><div class="grow"><div class="title">' + esc(tx.description || tx.type) + '</div><div class="meta">' + esc(txLabel(tx.type)) + " · " + esc(tx.date) + "</div></div>" +
        '<div class="amt">' + esc(fmt(tx.amountMinor)) + "</div></div>";
    });
    document.getElementById("app").innerHTML = h;
  }
  function drawChart(id, months) {
    var cv = document.getElementById(id);
    if (!cv || !months || !months.length) return;
    var shown = months.slice(-12);
    var ctx = cv.getContext("2d");
    var W = cv.width, H = cv.height, base = H - 26;
    ctx.clearRect(0, 0, W, H);
    var max = 1;
    shown.forEach(function (m) { max = Math.max(max, m.incomeMinor, m.expenseMinor, m.investmentMinor); });
    var gw = W / shown.length, bw = Math.max(3, gw * 0.2);
    shown.forEach(function (m, i) {
      var x = i * gw + gw * 0.12;
      function bar(v, off, color) {
        if (v <= 0) return;
        var bh = (v / max) * (base - 10);
        ctx.fillStyle = color;
        ctx.fillRect(x + off, base - bh, bw, bh);
      }
      bar(m.incomeMinor, 0, "#2E7D32");
      bar(m.expenseMinor, bw + 2, "#C62828");
      bar(m.investmentMinor, (bw + 2) * 2, "#1565C0");
      ctx.fillStyle = "#5f6b5f"; ctx.font = "11px sans-serif";
      if (shown.length <= 12) {
        var monthsShort = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
        var parts = String(m.label).split("-");
        var mn = monthsShort[Number(parts[1]) - 1] || m.label;
        if (shown.length <= 6 && parts[0]) mn += " " + parts[0].slice(2);
        ctx.fillText(mn, x, H - 6);
      }
    });
    ctx.strokeStyle = "#c4d2bd"; ctx.beginPath(); ctx.moveTo(0, base); ctx.lineTo(W, base); ctx.stroke();
  }

  // ---------------- Investments ----------------
  function renderInvestments() {
    var editing = ui.editing.investment ? state.investments.find(function (x) { return x.id === ui.editing.investment; }) : null;
    var total = state.investments.reduce(function (a, x) { return a + x.amountMinor; }, 0);
    var byCat = {};
    state.investments.forEach(function (x) { byCat[x.categoryName || "…"] = (byCat[x.categoryName || "…"] || 0) + x.amountMinor; });
    var h = moneySubnavHtml() + "<h1>" + t("investments") + "</h1>" + searchBox();
    h += '<details class="form-panel"' + formOpen("investment") + '><summary>➕ ' + (editing ? t("edit") : t("add_investment")) + "</summary>" +
      '<form onsubmit="return App.saveInvestment(event)"><div class="form-grid">' +
      fld("name", t("investment_name"), editing ? editing.name : "") +
      selFld("categoryId", t("category"), catOpts("INVESTMENT"), editing ? editing.categoryId : "") +
      "</div>" + newCatRow("INVESTMENT") +
      '<div class="form-grid">' +
      moneyFld("amount", t("amount"), editing ? editing.amountMinor : 0) +
      fld("date", t("date"), editing ? editing.date : C.todayISO(), "date") +
      fld("description", t("description"), editing ? editing.description : "") +
      fld("supplier", t("supplier"), editing ? editing.supplier : "") +
      selFld("paymentMethod", t("payment_method"), METHODS, editing ? editing.paymentMethod : "Cash") +
      "</div>";
    if (!editing) {
      h += '<label><input type="checkbox" name="createsAsset" style="width:auto"> ' + t("create_asset_too") + "</label>" +
        '<div class="form-grid">' + fld("assetName", t("asset_name"), "") + fld("assetCategory", t("asset_category_f"), "") + "</div>";
    }
    h += fld("notes", t("notes"), editing ? editing.notes : "", "text") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + '</button></div></form></details>';
    h += '<div class="stats">' + stat(t("total_invested"), fmt(total)) +
      stat(t("total_asset_purchases"), fmt(state.assets.reduce(function (a, x) { return a + x.purchaseCostMinor; }, 0))) + "</div>";
    h += '<h2 class="section">' + t("breakdown") + '</h2><div class="card">' + breakdownHtml(byCat) + "</div>";
    h += '<h2 class="section">' + t("investments") + " (" + state.investments.length + ")</h2>";
    if (!state.investments.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.investments.slice().sort(function (a, b) { return b.date.localeCompare(a.date); }).forEach(function (inv) {
      h += '<div class="item searchable" data-search="' + esc((inv.name + " " + inv.categoryName + " " + inv.supplier).toLowerCase()) + '"><div class="grow clickable" onclick="App.editRecord(\'investment\',' + inv.id + ')">' +
        '<div class="title">' + esc(inv.name) + '</div><div class="meta">' + esc(inv.categoryName) + " · " + esc(inv.date) + (inv.supplier ? "<br>" + esc(inv.supplier) : "") + (inv.description ? "<br>" + esc(inv.description) : "") + '</div></div>' +
        '<div class="amt">' + esc(fmt(inv.amountMinor)) + "</div>" +
        '<button class="icon-btn" onclick="App.editRecord(\'investment\',' + inv.id + ')">✏️</button>' +
        '<button class="icon-btn" onclick="App.deleteRecord(\'investment\',' + inv.id + ')">🗑️</button></div>';
    });
    h += '<h2 class="section">' + t("assets") + " (" + state.assets.length + ")</h2>" +
      '<p class="note">' + t("money_note") + "</p>";
    if (!state.assets.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.assets.forEach(function (a) {
      h += '<div class="item searchable" data-search="' + esc((a.name + " " + a.category).toLowerCase()) + '"><div class="grow"><div class="title">' + esc(a.name) + '</div>' +
        '<div class="meta">' + esc(a.category) + " · " + esc(a.status) + " · " + esc(a.purchaseDate) + "<br>" + t("purchase_price") + ": " + esc(fmt(a.purchaseCostMinor)) + "</div>" +
        '<div class="btn-row no-print"><input id="assetVal_' + a.id + '" value="' + plain(a.currentValueMinor) + '" inputmode="decimal" aria-label="' + t("current_value") + '">' +
        '<button class="btn" onclick="App.saveAssetValue(' + a.id + ')">' + t("save") + "</button>" +
        ["ACTIVE", "SOLD", "DISPOSED"].map(function (st) {
          return '<button class="btn' + (a.status === st ? " primary" : "") + '" onclick="App.setAssetStatus(' + a.id + ",'" + st + "')\">" + st + "</button>";
        }).join("") +
        "</div></div><div class=\"amt\">" + esc(fmt(a.currentValueMinor)) + "</div></div>";
    });
    document.getElementById("app").innerHTML = h;
  }

  // ---------------- Livestock ----------------
  function renderLivestock() {
    var s = C.summarize(state, null, null);
    var speciesSub = Object.keys(s.livestockBySpecies).map(function (k) { return k + ": " + s.livestockBySpecies[k]; }).join(" · ") || "—";
    var editingAnimal = ui.editing.animal ? state.animals.find(function (x) { return x.id === ui.editing.animal; }) : null;
    var editingGroup = ui.editing.group ? state.groups.find(function (x) { return x.id === ui.editing.group; }) : null;
    var h = "<h1>" + t("livestock") + "</h1>";
    h += '<div class="stats">' + stat(t("current_livestock"), String(s.livestockCount), "", speciesSub) +
      stat(t("est_livestock_value"), fmt(s.estimatedLivestockValueMinor)) + "</div>";
    h += '<div class="btn-row"><button class="btn primary" onclick="App.toggleForm(\'group\')">➕ ' + t("group_label") + "</button>" +
      '<button class="btn primary" onclick="App.toggleForm(\'animal\')">🐐 ' + t("individual") + "</button>" +
      '<button class="btn" onclick="App.toggleForm(\'sale\')">💵 ' + t("record_sale") + "</button>" +
      '<button class="btn" onclick="App.toggleForm(\'movement\')">↕️ ' + t("add_movement") + "</button>" +
      '<button class="btn" onclick="App.toggleForm(\'health\')">🩺 ' + t("add_health") + "</button>" +
      '<button class="btn" onclick="App.toggleForm(\'feed\')">🌿 ' + t("add_feed") + "</button></div>";

    // Group form
    h += '<details class="form-panel"' + formOpen("group") + '><summary>➕ ' + (editingGroup ? t("edit") : t("group_label")) + "</summary>" +
      '<form onsubmit="return App.saveGroup(event)"><div class="form-grid">' +
      fld("name", t("group_name"), editingGroup ? editingGroup.name : "") +
      selFld("species", t("species"), SPECIES, editingGroup ? editingGroup.species : "Goat") +
      fld("customSpecies", t("custom_species"), "") +
      fld("breed", t("breed"), editingGroup ? editingGroup.breed : "") +
      fld("location", t("location"), editingGroup ? editingGroup.location : "") +
      moneyFld("perHead", t("per_head_value"), editingGroup ? editingGroup.estimatedPerHeadMinor : 0) +
      "</div>";
    if (!editingGroup) {
      h += '<div class="form-grid">' +
        fld("qty", t("number_of_animals"), "", "number") +
        moneyFld("purchaseTotal", t("total") + " — " + t("purchase_price"), 0) +
        fld("purchaseDate", t("purchase_date"), C.todayISO(), "date") +
        fld("supplier", t("supplier"), "") + "</div>";
    }
    h += fld("notes", t("notes"), editingGroup ? editingGroup.notes : "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";

    // Animal form
    var sexOpts = [[t("male"), t("male")], [t("female"), t("female")], [t("unknown"), t("unknown")]];
    if (editingAnimal && sexOpts.every(function (o) { return o[0] !== editingAnimal.sex; })) sexOpts.push([editingAnimal.sex, editingAnimal.sex]);
    h += '<details class="form-panel"' + formOpen("animal") + '><summary>🐐 ' + (editingAnimal ? t("edit") : t("individual")) + "</summary>" +
      '<form onsubmit="return App.saveAnimal(event)"><div class="form-grid">' +
      fld("tag", t("animal_tag"), editingAnimal ? editingAnimal.tag : "") +
      selFld("species", t("species"), SPECIES, editingAnimal ? editingAnimal.species : "Goat") +
      fld("customSpecies", t("custom_species"), "") +
      fld("breed", t("breed"), editingAnimal ? editingAnimal.breed : "") +
      selFld("sex", t("sex"), sexOpts, editingAnimal ? editingAnimal.sex : t("unknown")) +
      fld("birthDate", t("birth_date"), editingAnimal ? (editingAnimal.birthDate || "") : "", "date") +
      fld("estAge", t("est_age"), editingAnimal ? (editingAnimal.estAge || "") : "") +
      fld("purchaseDate", t("purchase_date"), editingAnimal ? editingAnimal.purchaseDate : C.todayISO(), "date") +
      moneyFld("purchasePrice", t("purchase_price"), editingAnimal ? editingAnimal.purchasePriceMinor : 0) +
      moneyFld("currentValue", t("current_value"), editingAnimal ? editingAnimal.currentValueMinor : 0) +
      fld("weight", t("weight"), editingAnimal ? (editingAnimal.weight || "") : "", "text", 'inputmode="decimal"') +
      fld("weightUnit", t("unit"), editingAnimal ? editingAnimal.weightUnit : "kg") +
      selFld("groupId", t("group_label"), groupOpts(0, true), editingAnimal ? editingAnimal.groupId : 0) +
      fld("location", t("location"), editingAnimal ? editingAnimal.location : "") +
      selFld("healthStatus", t("health_status"), [t("healthy"), "Sick", "Under treatment", "Quarantine"], editingAnimal ? editingAnimal.healthStatus : t("healthy")) +
      "</div>" + fld("notes", t("notes"), editingAnimal ? editingAnimal.notes : "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";

    // Sale form
    var sourceOpts = [];
    state.groups.forEach(function (g) { sourceOpts.push(["g:" + g.id, g.name + " (" + g.species + ") — " + C.countForGroup(state, g.id, null) + " " + t("qty_available_note")]); });
    state.animals.filter(function (a) { return a.status === "ACTIVE"; }).forEach(function (a) { sourceOpts.push(["a:" + a.id, a.species + " " + a.tag + " — " + t("individual")]); });
    h += '<details class="form-panel"' + formOpen("sale") + '><summary>💵 ' + t("record_sale") + "</summary>" +
      '<form onsubmit="return App.saveSale(event)"><div class="form-grid">' +
      selFld("source", t("linked_group") + " / " + t("individual"), sourceOpts, "") +
      fld("qty", t("quantity"), "1", "number") +
      fld("date", t("date"), C.todayISO(), "date") +
      moneyFld("unitPrice", t("unit_price"), 0) +
      moneyFld("total", t("total"), 0) +
      moneyFld("received", t("received_amt") + " (" + t("optional") + ")", 0) +
      fld("customer", t("customer"), "") +
      selFld("paymentMethod", t("payment_method"), METHODS, "Cash") +
      "</div>" + fld("notes", t("notes"), "") +
      '<p class="note">' + t("quantity") + ' × ' + t("unit_price") + ' = ' + t("total") + ' (fill unit price, then total; individual animals sell quantity 1).</p>' +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";

    // Movement form
    var moveOpts = [["BIRTH", t("birth")], ["DEATH", t("death")], ["RECEIVED", t("received_m")], ["GIVEN_AWAY", t("given_away")], ["PURCHASE", t("purchase")], ["TRANSFER", t("transfer")]];
    var animalOpts = [[0, t("no_link")]];
    state.animals.filter(function (a) { return a.status === "ACTIVE"; }).forEach(function (a) { animalOpts.push([a.id, a.species + " " + a.tag]); });
    h += '<details class="form-panel"' + formOpen("movement") + '><summary>↕️ ' + t("add_movement") + "</summary>" +
      '<form onsubmit="return App.saveMovement(event)"><div class="form-grid">' +
      selFld("type", t("status"), moveOpts, "BIRTH") +
      selFld("groupId", t("group_label"), groupOpts(0, false), state.groups.length ? state.groups[0].id : 0) +
      selFld("toGroupId", t("transfer") + " → " + t("group_label"), groupOpts(0, false), state.groups.length > 1 ? state.groups[1].id : 0) +
      selFld("animalId", t("individual"), animalOpts, 0) +
      fld("qty", t("quantity"), "1", "number") +
      fld("date", t("date"), C.todayISO(), "date") +
      moneyFld("unitPrice", t("unit_price") + " (" + t("purchase") + ")", 0) +
      fld("party", t("supplier") + " / " + t("customer"), "") +
      "</div>" + fld("notes", t("notes"), "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";

    // Health form
    var healthOpts = [["VET_VISIT", t("vet_visit")], ["MEDICINE", t("medicine_t")], ["VACCINATION", t("vaccination")], ["TREATMENT", t("treatment_t")], ["DISEASE", t("disease_t")]];
    var targetOpts = [[0, t("no_link")]];
    state.groups.forEach(function (g) { targetOpts.push(["g:" + g.id, g.name + " (" + g.species + ")"]); });
    state.animals.filter(function (a) { return a.status === "ACTIVE"; }).forEach(function (a) { targetOpts.push(["a:" + a.id, a.species + " " + a.tag]); });
    h += '<details class="form-panel"' + formOpen("health") + '><summary>🩺 ' + t("add_health") + "</summary>" +
      '<form onsubmit="return App.saveHealth(event)"><div class="form-grid">' +
      selFld("target", t("group_label") + " / " + t("individual"), targetOpts, 0) +
      selFld("type", t("category"), healthOpts, "VACCINATION") +
      fld("date", t("date"), C.todayISO(), "date") +
      fld("nextDue", t("next_due") + " (" + t("optional") + ")", "", "date") +
      fld("description", t("description"), "") +
      moneyFld("cost", t("cost") + " (" + t("optional") + ")", 0) +
      fld("vetName", t("vet_name"), "") +
      "</div>" + fld("notes", t("notes"), "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";

    // Feed form
    h += '<details class="form-panel"' + formOpen("feed") + '><summary>🌿 ' + t("add_feed") + "</summary>" +
      '<form onsubmit="return App.saveFeed(event)"><div class="form-grid">' +
      selFld("groupId", t("group_label"), groupOpts(0, true), 0) +
      fld("feedType", t("feed_type"), "") +
      fld("quantity", t("quantity"), "", "text", 'inputmode="decimal"') +
      fld("unit", t("unit"), state.settings.defaultUnit || "kg") +
      moneyFld("cost", t("cost"), 0) +
      fld("date", t("date"), C.todayISO(), "date") +
      "</div>" + fld("notes", t("notes"), "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";

    h += searchBox();
    // Groups
    h += '<h2 class="section">' + t("groups") + " (" + state.groups.length + ")</h2>";
    if (!state.groups.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.groups.forEach(function (g) {
      var count = C.countForGroup(state, g.id, null);
      h += '<div class="item searchable" data-search="' + esc((g.name + " " + g.species).toLowerCase()) + '" onclick="App.selectGroup(' + g.id + ')"><div class="grow">' +
        '<div class="title">' + animalEmoji(g.species) + " " + esc(g.name) + " · " + esc(g.species) + '</div>' +
        '<div class="meta">' + t("current_livestock") + ": " + count + (g.location ? " · " + esc(g.location) : "") + "<br>" + t("per_head_value") + ": " + esc(fmt(g.estimatedPerHeadMinor)) + "</div></div>" +
        '<button class="icon-btn" onclick="event.stopPropagation();App.editRecord(\'group\',' + g.id + ')">✏️</button></div>';
      if (ui.selectedGroup === g.id) {
        var gAnimals = state.animals.filter(function (a) { return a.groupId === g.id; });
        var gFeed = state.feeds.filter(function (f) { return f.groupId === g.id; }).reduce(function (a2, f) { return a2 + f.costMinor; }, 0);
        h += '<div class="card"><strong>' + esc(g.name) + "</strong> — " + t("feeding_costs") + ": " + esc(fmt(gFeed)) + "<br>" +
          '<span class="note">' + t("animals") + ": " + gAnimals.length + " · " + t("current_livestock") + ": " + count + "</span></div>";
      }
    });
    // Animals
    h += '<h2 class="section">' + t("animals") + " (" + state.animals.length + ")</h2>";
    if (!state.animals.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.animals.forEach(function (a) {
      var g = state.groups.find(function (x) { return x.id === a.groupId; });
      var st = a.status === "ACTIVE" ? a.healthStatus : a.status;
      h += '<div class="item searchable" data-search="' + esc((a.species + " " + a.tag + " " + a.breed).toLowerCase()) + '"><div class="grow" onclick="App.editRecord(\'animal\',' + a.id + ')">' +
        '<div class="title">' + animalEmoji(a.species) + " " + esc(a.species) + " " + esc(a.tag || "—") + " · " + esc(a.sex || "") + "</div>" +
        '<div class="meta">' + esc(st) + " · " + esc(a.breed || "—") + (g ? " · " + esc(g.name) : "") + (a.location ? " · " + esc(a.location) : "") + "<br>" +
        t("purchase_price") + ": " + esc(fmt(a.purchasePriceMinor)) + " · " + t("current_value") + ": " + esc(fmt(a.currentValueMinor)) + "</div></div>" +
        '<button class="icon-btn" onclick="App.editRecord(\'animal\',' + a.id + ')">✏️</button></div>';
    });
    // Movements
    h += '<h2 class="section">' + t("movements") + '</h2><button class="btn no-print" onclick="App.toggleMovements()">' + t("view_all") + " (" + state.movements.length + ")</button>";
    var mvs = state.movements.slice().sort(function (a, b) { return b.date.localeCompare(a.date) || b.id - a.id; });
    if (!ui.showAllMovements) mvs = mvs.slice(0, 15);
    if (!mvs.length) h += '<div class="empty">' + t("no_records") + "</div>";
    mvs.forEach(function (m) {
      var plus = ["PURCHASE", "BIRTH", "RECEIVED", "TRANSFER_IN"].indexOf(m.type) >= 0;
      var gname = (state.groups.find(function (x) { return x.id === m.groupId; }) || {}).name ||
        (function () { var an = state.animals.find(function (x) { return x.id === m.animalId; }); return an ? an.species + " " + an.tag : ""; })();
      h += '<div class="item"><span class="' + (plus ? "pos" : "neg") + '" style="font-weight:800">' + (plus ? "⬆" : "⬇") + '</span><div class="grow"><div class="title">' +
        esc(moveLabel(m.type)) + " ×" + m.quantity + " · " + esc(m.species || "") + '</div><div class="meta">' + esc(gname) + " · " + esc(m.date) + (m.party ? " · " + esc(m.party) : "") + "</div></div>" +
        (m.totalMinor ? '<div class="amt">' + esc(fmt(m.totalMinor)) + "</div>" : "") +
        '<button class="icon-btn" onclick="App.deleteRecord(\'movement\',' + m.id + ')">🗑️</button></div>';
    });
    // Health
    h += '<h2 class="section">' + t("health_records") + "</h2>";
    if (!state.health.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.health.slice().sort(function (a, b) { return b.date.localeCompare(a.date); }).slice(0, 12).forEach(function (hh) {
      h += '<div class="item"><div class="grow"><div class="title">' + esc(hh.type.replace(/_/g, " ")) + " · " + esc(hh.date) + '</div><div class="meta">' + esc(hh.description) + (hh.nextDue ? "<br>" + t("next_due") + ": " + esc(hh.nextDue) : "") + "</div></div>" +
        (hh.costMinor ? '<div class="amt">' + esc(fmt(hh.costMinor)) + "</div>" : "") +
        '<button class="icon-btn" onclick="App.deleteRecord(\'health\',' + hh.id + ')">🗑️</button></div>';
    });
    // Feed
    var feedTotal = state.feeds.reduce(function (a, f) { return a + f.costMinor; }, 0);
    h += '<h2 class="section">' + t("feed_records") + " — " + t("feeding_costs") + ": " + esc(fmt(feedTotal)) + "</h2>";
    if (!state.feeds.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.feeds.slice().sort(function (a, b) { return b.date.localeCompare(a.date); }).slice(0, 12).forEach(function (f) {
      var gname = (state.groups.find(function (x) { return x.id === f.groupId; }) || {}).name || t("no_group");
      h += '<div class="item"><div class="grow"><div class="title">' + esc(f.feedType) + " · " + esc(f.quantity) + " " + esc(f.unit) + '</div><div class="meta">' + esc(gname) + " · " + esc(f.date) + "</div></div>" +
        '<div class="amt">' + esc(fmt(f.costMinor)) + "</div>" +
        '<button class="icon-btn" onclick="App.deleteRecord(\'feed\',' + f.id + ')">🗑️</button></div>';
    });
    document.getElementById("app").innerHTML = h;
  }

  // ---------------- Crops ----------------
  function renderCrops() {
    var editingField = ui.editing.field ? state.fields.find(function (x) { return x.id === ui.editing.field; }) : null;
    var editingCycle = ui.editing.cycle ? state.cycles.find(function (x) { return x.id === ui.editing.cycle; }) : null;
    var h = "<h1>" + t("farm_crops") + "</h1><p class=\"sub\">" + t("crops_hint") + "</p>";
    h += '<details class="form-panel"' + formOpen("field") + '><summary>🌾 ' + (editingField ? t("edit") : t("add_field")) + "</summary>" +
      '<form onsubmit="return App.saveField(event)"><div class="form-grid">' +
      fld("name", t("field_name"), editingField ? editingField.name : "") +
      fld("size", t("field_size"), editingField ? editingField.sizeValue : "", "text", 'inputmode="decimal"') +
      fld("unit", t("unit"), editingField ? editingField.sizeUnit : "acres") +
      fld("location", t("location"), editingField ? editingField.location : "") +
      "</div>" + fld("notes", t("notes"), editingField ? editingField.notes : "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    h += '<details class="form-panel"' + formOpen("cycle") + '><summary>🌱 ' + (editingCycle ? t("edit") : t("crop_cycles")) + "</summary>" +
      '<form onsubmit="return App.saveCycle(event)"><div class="form-grid">' +
      selFld("fieldId", t("fields"), state.fields.map(function (f) { return [f.id, f.name]; }), editingCycle ? editingCycle.fieldId : 0) +
      fld("cropName", t("crop_name"), editingCycle ? editingCycle.cropName : "") +
      fld("plantingDate", t("planting_date"), editingCycle ? editingCycle.plantingDate : C.todayISO(), "date") +
      selFld("status", t("status"), ["GROWING", "HARVESTED", "CLOSED"], editingCycle ? editingCycle.status : "GROWING") +
      "</div>" + fld("notes", t("notes"), editingCycle ? editingCycle.notes : "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    h += '<h2 class="section">' + t("fields") + " (" + state.fields.length + ")</h2>";
    if (!state.fields.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.fields.forEach(function (f) {
      h += '<div class="item"><div class="grow" onclick="App.editRecord(\'field\',' + f.id + ')"><div class="title">🌾 ' + esc(f.name) + '</div><div class="meta">' + esc(f.sizeValue) + " " + esc(f.sizeUnit) + (f.location ? " · " + esc(f.location) : "") + '</div></div>' +
        '<button class="icon-btn" onclick="App.editRecord(\'field\',' + f.id + ')">✏️</button><button class="icon-btn" onclick="App.deleteRecord(\'field\',' + f.id + ')">🗑️</button></div>';
    });
    h += '<h2 class="section">' + t("crop_cycles") + " (" + state.cycles.length + ")</h2>";
    if (!state.cycles.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.cycles.forEach(function (c) {
      var exp = state.expenses.filter(function (x) { return x.cycleId === c.id; }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
      var inc = state.incomes.filter(function (x) { return x.cycleId === c.id; }).reduce(function (a, x) { return a + x.totalMinor; }, 0);
      var profit = inc - exp;
      var fname = (state.fields.find(function (x) { return x.id === c.fieldId; }) || {}).name || "";
      h += '<div class="item" onclick="App.selectCycle(' + c.id + ')"><div class="grow"><div class="title">' + esc(c.cropName) + " — " + esc(fname) + '</div>' +
        '<div class="meta">' + t("planting_date") + ": " + esc(c.plantingDate) + " · " + esc(c.status) + "<br>" + t("cycle_expenses") + ": " + esc(fmt(exp)) + " · " + t("cycle_sales") + ": " + esc(fmt(inc)) + '</div></div>' +
        '<div class="amt ' + (profit >= 0 ? "pos" : "neg") + '">' + esc(fmt(profit)) + "</div>" +
        '<button class="icon-btn" onclick="event.stopPropagation();App.editRecord(\'cycle\',' + c.id + ')">✏️</button>' +
        '<button class="icon-btn" onclick="event.stopPropagation();App.deleteRecord(\'cycle\',' + c.id + ')">🗑️</button></div>';
    });
    var sel = state.cycles.find(function (x) { return x.id === ui.selectedCycle; });
    if (sel) {
      var cExp = state.expenses.filter(function (x) { return x.cycleId === sel.id; }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
      var cInc = state.incomes.filter(function (x) { return x.cycleId === sel.id; }).reduce(function (a, x) { return a + x.totalMinor; }, 0);
      var harv = state.harvests.filter(function (x) { return x.cycleId === sel.id; });
      var byUnit = {};
      harv.forEach(function (x) { byUnit[x.unit] = (byUnit[x.unit] || 0) + x.quantity; });
      h += '<h2 class="section">' + esc(sel.cropName) + " — " + t("crop_profit") + '</h2><div class="stats">' +
        stat(t("cycle_expenses"), fmt(cExp)) + stat(t("cycle_sales"), fmt(cInc)) +
        stat(t("crop_profit"), fmt(cInc - cExp), cInc >= cExp ? "pos" : "neg") +
        stat(t("harvests"), Object.keys(byUnit).map(function (k) { return byUnit[k] + " " + k; }).join(", ") || "—") + "</div>";
      h += '<details class="form-panel"' + formOpen("harvest") + '><summary>🧺 ' + t("add_harvest") + "</summary>" +
        '<form onsubmit="return App.saveHarvest(event)"><div class="form-grid">' +
        fld("quantity", t("quantity"), "", "text", 'inputmode="decimal"') +
        fld("unit", t("unit"), "kg") +
        fld("date", t("harvest_date"), C.todayISO(), "date") +
        "</div>" + fld("notes", t("notes"), "") +
        '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
      harv.forEach(function (hh) {
        h += '<div class="item"><div class="grow">🧺 ' + esc(hh.quantity) + " " + esc(hh.unit) + " · " + esc(hh.date) + '</div><button class="icon-btn" onclick="App.deleteRecord(\'harvest\',' + hh.id + ')">🗑️</button></div>';
      });
    }

    // ---- Workers & monthly salaries (in Farm & Crops page) ----
    var editingWorkerW = ui.editing.worker ? state.workers.find(function (x) { return x.id === ui.editing.worker; }) : null;
    var editingSalaryW = ui.editing.salary ? state.salaryPayments.find(function (x) { return x.id === ui.editing.salary; }) : null;
    var curMonthW = C.todayISO().slice(0, 7);
    var activeWorkersW = state.workers.filter(function (x) { return x.status === "ACTIVE"; });
    var payrollW = activeWorkersW.reduce(function (a, x) { return a + x.monthlySalaryMinor; }, 0);
    var paidIdsW = state.salaryPayments.filter(function (x) { return x.monthKey === curMonthW; }).map(function (x) { return x.workerId; });
    var presetWorkerW = state.workers.find(function (x) { return x.id === ui.payWorkerId; });
    h += '<h2 class="section" id="workersSection">' + t("workers") + " (" + state.workers.length + ")</h2>";
    var totalOwedW = state.workers.reduce(function (a, x) { return a + C.salaryTotalOwed(state, x.id); }, 0);
    var unpaidCountW = state.workers.reduce(function (a, x) { return a + C.salaryStatement(state, x.id).filter(function (r) { return r.owedMinor > 0; }).length; }, 0);
    h += '<div class="stats">' + stat(t("total_owed"), fmt(totalOwedW), totalOwedW > 0 ? "neg" : "pos", t("unpaid_months") + ": " + unpaidCountW) +
      stat(t("monthly_payroll"), fmt(payrollW)) +
      stat(t("paid_this_month"), activeWorkersW.filter(function (x) { return paidIdsW.indexOf(x.id) >= 0; }).length + " / " + activeWorkersW.length) + "</div>";
    h += '<details class="form-panel"' + formOpen("worker") + '><summary>👥 ' + (editingWorkerW ? t("edit") : t("add_worker")) + "</summary>" +
      '<form onsubmit="return App.saveWorker(event)"><div class="form-grid">' +
      fld("name", t("worker_name"), editingWorkerW ? editingWorkerW.name : "") +
      fld("role", t("role"), editingWorkerW ? editingWorkerW.role : "") +
      fld("phone", t("phone"), editingWorkerW ? editingWorkerW.phone : "") +
      moneyFld("salary", t("monthly_salary"), editingWorkerW ? editingWorkerW.monthlySalaryMinor : 0) +
      fld("startDate", t("start_date"), editingWorkerW ? editingWorkerW.startDate : C.todayISO(), "date") +
      selFld("status", t("status"), [["ACTIVE", t("active_w")], ["LEFT", t("left_s")]], editingWorkerW ? editingWorkerW.status : "ACTIVE") +
      fld("leftDate", t("leaving_date"), editingWorkerW ? (editingWorkerW.leftDate || "") : "", "date") +
      "</div>" + (editingWorkerW ? '<p class="note">' + t("salary_rate_note") + "</p>" : "") + fld("notes", t("notes"), editingWorkerW ? editingWorkerW.notes : "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    h += '<details class="form-panel"' + formOpen("salary") + '><summary>💵 ' + t("record_salary") + "</summary>" +
      '<form onsubmit="return App.saveSalary(event)"><div class="form-grid">' +
      selFld("workerId", t("workers"), activeWorkersW.map(function (x) { return [x.id, x.name]; }), editingSalaryW ? editingSalaryW.workerId : (presetWorkerW ? presetWorkerW.id : 0)) +
      fld("monthKey", t("payment_month"), editingSalaryW ? editingSalaryW.monthKey : (ui.payMonth || curMonthW)) +
      moneyFld("amount", t("amount"), editingSalaryW ? editingSalaryW.amountMinor : (ui.payAmountMinor ? ui.payAmountMinor : (presetWorkerW ? presetWorkerW.monthlySalaryMinor : 0))) +
      fld("date", t("date"), editingSalaryW ? editingSalaryW.date : C.todayISO(), "date") +
      selFld("paymentMethod", t("payment_method"), METHODS, editingSalaryW ? editingSalaryW.paymentMethod : "Cash") +
      "</div>" + fld("notes", t("notes"), editingSalaryW ? editingSalaryW.notes : "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    if (!state.workers.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.workers.forEach(function (w) {
      var stmtW = C.salaryStatement(state, w.id);
      var owedW = stmtW.reduce(function (a, r) { return a + r.owedMinor; }, 0);
      var metaW = esc([w.role, w.phone].filter(Boolean).join(" · ")) + "<br>" + t("monthly_salary") + ": " + esc(fmt(w.monthlySalaryMinor)) +
        (w.startDate ? "<br>" + t("start_date") + ": " + esc(w.startDate) : "") +
        (w.leftDate ? "<br>" + t("leaving_date") + ": " + esc(w.leftDate) : "") +
        (w.status === "LEFT" ? " · " + t("left_s") : "");
      var owedHtmlW = "";
      if (owedW > 0) {
        owedHtmlW = '<div class="meta" style="margin-top:6px"><span class="neg" style="font-weight:800">' + t("salary_owed") + ": " + esc(fmt(owedW)) + "</span>";
        stmtW.filter(function (r) { return r.owedMinor > 0; }).forEach(function (r) {
          owedHtmlW += "<br>" + esc(r.monthKey) + " · " + t("due_monthly_salary") + " " + esc(fmt(r.rateMinor)) +
            (r.paidMinor > 0 ? " · " + t("paid_amt") + " " + esc(fmt(r.paidMinor)) : "") +
            ' · <span class="neg" style="font-weight:700">-' + esc(fmt(r.owedMinor)) + "</span>";
        });
        owedHtmlW += "</div>";
      } else if (stmtW.length) {
        owedHtmlW = '<div class="meta" style="margin-top:6px"><span class="pos" style="font-weight:700">✓ ' + t("all_paid_due") + "</span></div>";
      } else {
        owedHtmlW = '<div class="meta" style="margin-top:6px">' + t("no_salary_owed") + "</div>";
      }
      h += '<div class="item"><div class="grow"><div class="title">' + esc(w.name) + '</div><div class="meta">' + metaW + "</div>" + owedHtmlW + '<div class="btn-row no-print">' +
        ((w.status === "ACTIVE" || owedW > 0) ? '<button class="btn primary" onclick="App.openPayWorker(' + w.id + ')">' + t("pay_salary") + "</button>" : "") +
        "</div></div>" +
        '<button class="icon-btn" onclick="App.editRecord(\'worker\',' + w.id + ')">✏️</button>' +
        '<button class="icon-btn" onclick="App.deleteRecord(\'worker\',' + w.id + ')">🗑️</button></div>';
    });
    h += '<h2 class="section">' + t("salary_history") + "</h2>";
    if (!state.salaryPayments.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.salaryPayments.slice().sort(function (a, b) { return b.date.localeCompare(a.date); }).slice(0, 15).forEach(function (pay) {
      var wname = (state.workers.find(function (x) { return x.id === pay.workerId; }) || {}).name || "";
      h += '<div class="item"><div class="grow"><div class="title">' + esc(wname) + " · " + esc(pay.monthKey) + '</div><div class="meta">' + esc(pay.date) + " · " + esc(pay.paymentMethod) + "</div></div>" +
        '<div class="amt neg">-' + esc(fmt(pay.amountMinor)) + "</div>" +
        '<button class="icon-btn" onclick="App.editRecord(\'salary\',' + pay.id + ')">✏️</button>' +
        '<button class="icon-btn" onclick="App.deleteRecord(\'salary\',' + pay.id + ')">🗑️</button></div>';
    });
    document.getElementById("app").innerHTML = h;
  }

  // ---------------- Expenses ----------------
  function renderExpenses() {
    var editing = ui.editing.expense ? state.expenses.find(function (x) { return x.id === ui.editing.expense; }) : null;
    var range = period();
    function inR(d) { return (!range[0] || d >= range[0]) && (!range[1] || d <= range[1]); }
    var list = state.expenses.filter(function (x) { return inR(x.date); });
    var total = list.reduce(function (a, x) { return a + x.amountMinor; }, 0);
    var byCat = {};
    list.forEach(function (x) { byCat[x.categoryName || "…"] = (byCat[x.categoryName || "…"] || 0) + x.amountMinor; });
    var h = moneySubnavHtml() + "<h1>" + t("expenses") + "</h1>" + periodHtml() + searchBox();
    h += '<details class="form-panel"' + formOpen("expense") + '><summary>🧾 ' + (editing ? t("edit") : t("record_expense")) + "</summary>" +
      '<form onsubmit="return App.saveExpense(event)">' +
      fld("description", t("description"), editing ? editing.description : "") +
      '<div class="form-grid">' + selFld("categoryId", t("expense_cat"), catOpts("EXPENSE"), editing ? editing.categoryId : "") + "</div>" +
      newCatRow("EXPENSE") +
      '<div class="form-grid">' +
      moneyFld("amount", t("amount"), editing ? editing.amountMinor : 0) +
      fld("date", t("date"), editing ? editing.date : C.todayISO(), "date") +
      fld("supplier", t("supplier"), editing ? editing.supplier : "") +
      selFld("paymentMethod", t("payment_method"), METHODS, editing ? editing.paymentMethod : "Cash") +
      selFld("groupId", t("linked_group"), groupOpts(0, true), editing ? editing.groupId : 0) +
      selFld("cycleId", t("linked_cycle"), cycleOpts(0, true), editing ? editing.cycleId : 0) +
      "</div>" + fld("notes", t("notes"), editing ? editing.notes : "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    h += stat(t("total_opex") + " (" + presetLabel(ui.preset) + ")", fmt(total), "neg");
    h += '<h2 class="section">' + t("breakdown") + '</h2><div class="card">' + breakdownHtml(byCat) + "</div>";
    h += '<h2 class="section">' + t("expenses") + " (" + list.length + ")</h2>";
    if (!list.length) h += '<div class="empty">' + t("no_records") + "</div>";
    list.slice().sort(function (a, b) { return b.date.localeCompare(a.date); }).forEach(function (e) {
      h += '<div class="item searchable" data-search="' + esc((e.description + " " + e.categoryName + " " + e.supplier).toLowerCase()) + '"><div class="grow" onclick="App.editRecord(\'expense\',' + e.id + ')">' +
        '<div class="title">' + esc(e.description || e.categoryName) + '</div><div class="meta">' + esc(e.categoryName) + " · " + esc(e.date) + (e.supplier ? " · " + esc(e.supplier) : "") + '</div></div>' +
        '<div class="amt neg">-' + esc(fmt(e.amountMinor)) + "</div>" +
        '<button class="icon-btn" onclick="App.editRecord(\'expense\',' + e.id + ')">✏️</button><button class="icon-btn" onclick="App.deleteRecord(\'expense\',' + e.id + ')">🗑️</button></div>';
    });
    document.getElementById("app").innerHTML = h;
  }

  // ---------------- Income ----------------
  function renderIncome() {
    var editing = ui.editing.income ? state.incomes.find(function (x) { return x.id === ui.editing.income; }) : null;
    var range = period();
    function inR(d) { return (!range[0] || d >= range[0]) && (!range[1] || d <= range[1]); }
    var list = state.incomes.filter(function (x) { return inR(x.date); });
    var totalSales = list.reduce(function (a, x) { return a + x.totalMinor; }, 0);
    var totalReceived = list.reduce(function (a, x) { return a + x.receivedMinor; }, 0);
    var outstandingAll = state.incomes.reduce(function (a, x) { return a + Math.max(0, x.totalMinor - x.receivedMinor); }, 0);
    var byCat = {};
    list.forEach(function (x) { byCat[x.categoryName || "…"] = (byCat[x.categoryName || "…"] || 0) + x.totalMinor; });
    var h = moneySubnavHtml() + "<h1>" + t("income") + "</h1>" + periodHtml() + searchBox();
    h += '<details class="form-panel"' + formOpen("income") + '><summary>💵 ' + (editing ? t("edit") : t("record_income")) + "</summary>" +
      '<form onsubmit="return App.saveIncome(event)">' +
      fld("product", t("product_sold"), editing ? editing.product : "") +
      '<div class="form-grid">' + selFld("categoryId", t("income_cat"), catOpts("INCOME"), editing ? editing.categoryId : "") + "</div>" +
      newCatRow("INCOME") +
      '<div class="form-grid">' +
      fld("quantity", t("quantity"), editing ? editing.quantity : "", "text", 'inputmode="decimal"') +
      fld("unit", t("unit"), editing ? editing.unit : "kg") +
      moneyFld("unitPrice", t("unit_price") + " (" + t("optional") + ")", editing ? editing.unitPriceMinor : 0) +
      moneyFld("total", t("total"), editing ? editing.totalMinor : 0) +
      moneyFld("received", t("received_amt") + " (" + t("optional") + ")", editing ? editing.receivedMinor : 0) +
      fld("date", t("date"), editing ? editing.date : C.todayISO(), "date") +
      fld("customer", t("customer"), editing ? editing.customer : "") +
      selFld("paymentMethod", t("payment_method"), METHODS, editing ? editing.paymentMethod : "Cash") +
      selFld("groupId", t("linked_group"), groupOpts(0, true), editing ? editing.groupId : 0) +
      selFld("cycleId", t("linked_cycle"), cycleOpts(0, true), editing ? editing.cycleId : 0) +
      "</div>" + fld("notes", t("notes"), editing ? editing.notes : "") +
      '<p class="note">' + t("still_outstanding") + " = " + t("total") + " − " + t("received_amt") + ".</p>" +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    h += '<div class="stats">' + stat(t("total_income"), fmt(totalSales), "pos", t("cash_received_t") + ": " + fmt(totalReceived)) +
      stat(t("outstanding_receivables"), fmt(outstandingAll), "warn") + "</div>";
    h += '<h2 class="section">' + t("breakdown") + '</h2><div class="card">' + breakdownHtml(byCat) + "</div>";
    h += '<h2 class="section">' + t("income") + " (" + list.length + ")</h2>";
    if (!list.length) h += '<div class="empty">' + t("no_records") + "</div>";
    list.slice().sort(function (a, b) { return b.date.localeCompare(a.date); }).forEach(function (inc) {
      var outstanding = inc.totalMinor - inc.receivedMinor;
      h += '<div class="item searchable" data-search="' + esc((inc.product + " " + inc.customer + " " + inc.categoryName).toLowerCase()) + '"><div class="grow">' +
        '<div class="title">' + esc(inc.product || inc.categoryName) + '</div><div class="meta">' + esc(inc.categoryName) + " · " + esc(inc.date) + (inc.customer ? " · " + esc(inc.customer) : "") +
        "<br>" + t("received_amt") + ": " + esc(fmt(inc.receivedMinor)) +
        (outstanding > 0 ? ' · <span class="warn" style="font-weight:700">' + t("still_outstanding") + ": " + esc(fmt(outstanding)) + "</span>" : "") + "</div>" +
        (outstanding > 0 ? '<div class="btn-row no-print"><button class="btn" onclick="App.payIncome(' + inc.id + ')">' + t("record_payment") + "</button></div>" : "") +
        "</div><div class=\"amt pos\">" + esc(fmt(inc.totalMinor)) + "</div>" +
        '<button class="icon-btn" onclick="App.editRecord(\'income\',' + inc.id + ')">✏️</button><button class="icon-btn" onclick="App.deleteRecord(\'income\',' + inc.id + ')">🗑️</button></div>';
    });
    document.getElementById("app").innerHTML = h;
  }


  function renderMore() {
    var h = "<h1>" + esc(t("nav_more")) + '</h1><p class="sub">' + esc(t("more_subtitle")) + "</p>";
    h += '<div class="more-card" onclick="App.goto(\'reports\')"><div class="more-icon">' + NAV_ICONS.reports + '</div><div class="grow"><div class="title">' + esc(t("reports_title")) + '</div><div class="meta">' + esc(t("select_report")) + '</div></div><div class="more-arrow">›</div></div>';
    h += '<div class="more-card" onclick="App.gotoWorkers()"><div class="more-icon">' + NAV_ICONS.person + '</div><div class="grow"><div class="title">' + esc(t("workers")) + '</div><div class="meta">' + esc(t("record_salary")) + '</div></div><div class="more-arrow">›</div></div>';
    h += '<div class="more-card" onclick="App.goto(\'settings\')"><div class="more-icon">' + NAV_ICONS.settings + '</div><div class="grow"><div class="title">' + esc(t("settings")) + '</div><div class="meta">' + esc(t("more_subtitle")) + '</div></div><div class="more-arrow">›</div></div>';
    document.getElementById("app").innerHTML = h;
  }

  // ---------------- Reports ----------------
  var REPORTS = [
    ["investment_total", "1. Investments — Total"], ["livestock_investment", "2. Livestock — Purchase"],
    ["livestock_expenses", "3. Livestock — Expenses"], ["operating_expenses", "4. Expenses"],
    ["income_report", "5. Income"], ["livestock_sales_purchases", "6. Livestock — Sale & Purchase"],
    ["crop_production", "7. Farm & Crops"], ["monthly_pnl", "8. Profit/Loss (monthly)"],
    ["annual", "9. Annual"], ["cash_flow", "10. Cash flow"], ["assets_report", "11. Assets"],
    ["livestock_inventory", "12. Livestock inventory"], ["debts_payments", "13. Debts & payments"]
  ];
  function buildReport(key) {
    var range = period();
    var from = range[0], to = range[1];
    var p = state.profile;
    var s = C.summarize(state, from, to);
    var periodLabel = (!from && !to) ? t("all_time") : (from || "") + " → " + (to || "");
    function inR(d) { return (!from || d >= from) && (!to || d <= to); }
    function cur() { return p.currencyCode; }
    if (key === "investment_total") {
      var rows = state.investments.filter(function (x) { return inR(x.date); }).map(function (x) { return [x.date, x.name, x.categoryName, C.minorToPlain(x.amountMinor), x.supplier]; });
      return { title: "1. Total farm investment report (" + periodLabel + ")", headers: ["Date", "Name", "Category", "Amount (" + cur() + ")", "Supplier"], rows: rows, total: "TOTAL INVESTED: " + fmt(state.investments.filter(function (x) { return inR(x.date); }).reduce(function (a, x) { return a + x.amountMinor; }, 0)) };
    }
    if (key === "livestock_investment") {
      var txs = state.txs.filter(function (x) { return x.type === "LIVESTOCK_PURCHASE" && inR(x.date); });
      return { title: "2. Livestock investment report (" + periodLabel + ")", headers: ["Date", "Description", "Supplier", "Amount (" + cur() + ")"], rows: txs.map(function (x) { return [x.date, x.description, x.party, C.minorToPlain(x.amountMinor)]; }), total: "TOTAL LIVESTOCK PURCHASES: " + fmt(txs.reduce(function (a, x) { return a + x.amountMinor; }, 0)) };
    }
    if (key === "livestock_expenses") {
      var feedNames = state.categories.filter(function (c) { return ["livestock_feed", "veterinary", "medicine"].indexOf(c.systemKey) >= 0; }).map(function (c) { return c.name; });
      var exps = state.expenses.filter(function (x) { return inR(x.date) && (x.groupId || feedNames.indexOf(x.categoryName) >= 0); });
      return { title: "3. Livestock expenses report (" + periodLabel + ")", headers: ["Date", "Description", "Category", "Group", "Supplier", "Amount (" + cur() + ")"], rows: exps.map(function (x) { var g = state.groups.find(function (y) { return y.id === x.groupId; }); return [x.date, x.description, x.categoryName, g ? g.name : "", x.supplier, C.minorToPlain(x.amountMinor)]; }), total: "TOTAL LIVESTOCK EXPENSES: " + fmt(exps.reduce(function (a, x) { return a + x.amountMinor; }, 0)) };
    }
    if (key === "operating_expenses") {
      var ex2 = state.expenses.filter(function (x) { return inR(x.date); });
      return { title: "4. Farm operating expenses report (" + periodLabel + ")", headers: ["Date", "Category", "Description", "Supplier", "Payment", "Amount (" + cur() + ")"], rows: ex2.map(function (x) { return [x.date, x.categoryName, x.description, x.supplier, x.paymentMethod, C.minorToPlain(x.amountMinor)]; }), total: "TOTAL OPERATING EXPENSES: " + fmt(ex2.reduce(function (a, x) { return a + x.amountMinor; }, 0)) };
    }
    if (key === "income_report") {
      var incs = state.incomes.filter(function (x) { return inR(x.date); });
      return { title: "5. Farm income report (" + periodLabel + ")", headers: ["Date", "Category", "Product", "Customer", "Total (" + cur() + ")", "Received", "Outstanding"], rows: incs.map(function (x) { return [x.date, x.categoryName, x.product, x.customer, C.minorToPlain(x.totalMinor), C.minorToPlain(x.receivedMinor), C.minorToPlain(Math.max(0, x.totalMinor - x.receivedMinor))]; }), total: "TOTAL INCOME: " + fmt(incs.reduce(function (a, x) { return a + x.totalMinor; }, 0)) + " | RECEIVED: " + fmt(incs.reduce(function (a, x) { return a + x.receivedMinor; }, 0)) + " | OUTSTANDING: " + fmt(incs.reduce(function (a, x) { return a + Math.max(0, x.totalMinor - x.receivedMinor); }, 0)) };
    }
    if (key === "livestock_sales_purchases") {
      var mvs = state.movements.filter(function (x) { return inR(x.date); });
      var pur = mvs.filter(function (x) { return x.type === "PURCHASE"; }), sal = mvs.filter(function (x) { return x.type === "SALE"; });
      return { title: "6. Livestock sales & purchases report (" + periodLabel + ")", headers: ["Date", "Type", "Species", "Qty", "Unit price", "Total (" + cur() + ")", "Party"], rows: mvs.map(function (x) { return [x.date, x.type, x.species, x.quantity, C.minorToPlain(x.unitPriceMinor), C.minorToPlain(x.totalMinor), x.party]; }), total: "PURCHASED: " + pur.reduce(function (a, x) { return a + x.quantity; }, 0) + " (" + fmt(pur.reduce(function (a, x) { return a + x.totalMinor; }, 0)) + ") | SOLD: " + sal.reduce(function (a, x) { return a + x.quantity; }, 0) + " (" + fmt(sal.reduce(function (a, x) { return a + x.totalMinor; }, 0)) + ")" };
    }
    if (key === "crop_production") {
      var rows7 = state.cycles.map(function (c) {
        var exp = state.expenses.filter(function (x) { return x.cycleId === c.id; }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
        var inc = state.incomes.filter(function (x) { return x.cycleId === c.id; }).reduce(function (a, x) { return a + x.totalMinor; }, 0);
        var byU = {};
        state.harvests.filter(function (x) { return x.cycleId === c.id; }).forEach(function (x) { byU[x.unit] = (byU[x.unit] || 0) + x.quantity; });
        var f = state.fields.find(function (x) { return x.id === c.fieldId; });
        return [c.cropName, f ? f.name : "", c.plantingDate, c.status, Object.keys(byU).map(function (k) { return byU[k] + " " + k; }).join(", "), C.minorToPlain(exp), C.minorToPlain(inc), C.minorToPlain(inc - exp)];
      });
      return { title: "7. Crop production & sales report", headers: ["Crop", "Field", "Planting", "Status", "Harvest", "Expenses", "Sales", "Profit/Loss (" + cur() + ")"], rows: rows7, total: "" };
    }
    if (key === "monthly_pnl") {
      return { title: "8. Monthly profit & loss report (" + periodLabel + ")", headers: ["Month", "Income", "Operating expenses", "Profit/Loss", "Investments (" + cur() + ")"], rows: s.monthly.map(function (m) { return [m.label, C.minorToPlain(m.incomeMinor), C.minorToPlain(m.expenseMinor), C.minorToPlain(m.incomeMinor - m.expenseMinor), C.minorToPlain(m.investmentMinor)]; }), total: "PERIOD OPERATING PROFIT/LOSS: " + fmt(s.operatingProfitMinor) };
    }
    if (key === "annual") {
      var years = {};
      state.txs.forEach(function (x) { years[x.date.slice(0, 4)] = 1; });
      state.incomes.forEach(function (x) { years[x.date.slice(0, 4)] = 1; });
      var rows9 = Object.keys(years).sort().filter(function (y) {
        return (!from || y >= from.slice(0, 4)) && (!to || y <= to.slice(0, 4));
      }).map(function (y) {
        function inY(d) { return d.slice(0, 4) === y && inR(d); }
        var inc = state.incomes.filter(function (x) { return inY(x.date); }).reduce(function (a, x) { return a + x.totalMinor; }, 0);
        var exp = state.txs.filter(function (x) { return x.type === "OPERATING_EXPENSE" && inY(x.date); }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
        var inv = state.txs.filter(function (x) { return (x.type === "ADDITIONAL_INVESTMENT" || x.type === "LIVESTOCK_PURCHASE") && inY(x.date); }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
        var cap = state.txs.filter(function (x) { return x.type === "CAPITAL_IN" && inY(x.date); }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
        return [y, C.minorToPlain(cap), C.minorToPlain(inc), C.minorToPlain(exp), C.minorToPlain(inc - exp), C.minorToPlain(inv)];
      });
      return { title: "9. Annual financial report (" + periodLabel + ")", headers: ["Year", "Capital in", "Income", "Operating expenses", "Profit/Loss", "Investments/purchases (" + cur() + ")"], rows: rows9, total: "" };
    }
    if (key === "cash_flow") {
      var rows10 = [
        [t("opening_balance"), C.minorToPlain(p.openingCashMinor)],
        [t("capital_contribution"), C.minorToPlain(s.capitalContributedMinor)],
        [t("cash_received_t"), C.minorToPlain(s.cashReceivedMinor)],
        [t("loans") + " " + t("received_m"), C.minorToPlain(s.loansReceivedMinor)],
        [t("total_opex"), C.minorToPlain(s.operatingExpensesMinor)],
        [t("total_additional_inv"), C.minorToPlain(s.additionalInvestmentsMinor)],
        [t("total_livestock_purchases"), C.minorToPlain(s.livestockPurchasesMinor)],
        [t("add_repayment"), C.minorToPlain(s.loanRepaymentsMinor)],
        [t("owner_withdrawal_t"), C.minorToPlain(s.withdrawalsMinor)],
        [t("net_cash_flow"), C.minorToPlain(s.netCashFlowMinor)]
      ];
      return { title: "10. Cash flow report (" + periodLabel + ")", headers: ["Item", "Amount (" + cur() + ")"], rows: rows10, total: "CASH BALANCE NOW (all recorded transactions): " + fmt(s.cashBalanceMinor) };
    }
    if (key === "assets_report") {
      return { title: "11. Farm assets report", headers: ["Asset", "Category", "Purchase date", "Purchase cost", "Current value (" + cur() + ")", "Status"], rows: state.assets.map(function (a) { return [a.name, a.category, a.purchaseDate, C.minorToPlain(a.purchaseCostMinor), C.minorToPlain(a.currentValueMinor), a.status]; }), total: "PURCHASE VALUE: " + fmt(s.assetPurchaseValueMinor) + " | EST. VALUE NOW: " + fmt(s.estimatedAssetValueMinor) };
    }
    if (key === "livestock_inventory") {
      var rows12 = [];
      state.groups.forEach(function (g) {
        var c = C.countForGroup(state, g.id, to);
        rows12.push(["GROUP", g.name, g.species, c, C.minorToPlain((g.estimatedPerHeadMinor || 0) * c), g.location]);
      });
      state.animals.forEach(function (a) {
        if (a.status === "ACTIVE") rows12.push(["ANIMAL", a.species + " " + a.tag, a.species, 1, C.minorToPlain(a.currentValueMinor), a.location || a.healthStatus]);
        else rows12.push(["NOT ACTIVE (" + a.status + ")", a.species + " " + a.tag, a.species, 0, "0.00", ""]);
      });
      return { title: "12. Livestock inventory report (as of " + periodLabel + ")", headers: ["Type", "Name/Tag", "Species", "Count", "Est. value (" + cur() + ")", "Location/Status"], rows: rows12, total: "CURRENT COUNT: " + s.livestockCount + " | EST. VALUE: " + fmt(s.estimatedLivestockValueMinor) };
    }
    // debts_payments
    var rows13 = [];
    state.loans.forEach(function (l) {
      var repaid = state.loanPayments.filter(function (x) { return x.loanId === l.id; }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
      rows13.push(["LOAN OWED", l.lender, l.date, C.minorToPlain(l.principalMinor), C.minorToPlain(repaid), C.minorToPlain(Math.max(0, l.principalMinor - repaid))]);
    });
    state.incomes.filter(function (x) { return x.totalMinor - x.receivedMinor > 0; }).forEach(function (x) {
      rows13.push(["CUSTOMER OWES", x.customer || t("customer"), x.date, C.minorToPlain(x.totalMinor), C.minorToPlain(x.receivedMinor), C.minorToPlain(x.totalMinor - x.receivedMinor)]);
    });
    return { title: "13. Outstanding debts & payments report", headers: ["Type", "Party", "Date", "Principal/Total", "Paid/Received", "Outstanding (" + cur() + ")"], rows: rows13, total: "LOANS OUTSTANDING: " + fmt(s.loansOutstandingMinor) + " | RECEIVABLES: " + fmt(s.receivablesOutstandingMinor) };
  }
  function renderReports() {
    var range = period();
    var report = buildReport(ui.report);
    var sumR = C.summarize(state, range[0], range[1]);
    var h = backToMoreHtml(t("reports_title"));
    h += '<h2 class="section">' + t("key_figures") + "</h2>";
    h += '<div class="stats">' +
      stat(t("total_additional_inv"), fmt(sumR.additionalInvestmentsMinor)) +
      stat(t("total_livestock_purchases"), fmt(sumR.livestockPurchasesMinor)) +
      stat(t("total_asset_purchases"), fmt(sumR.assetPurchaseValueMinor), "", t("est_asset_value") + ": " + fmt(sumR.estimatedAssetValueMinor)) +
      stat(t("est_livestock_value"), fmt(sumR.estimatedLivestockValueMinor), "", t("opening_balance") + ": " + fmt(p0().openingCashMinor)) +
      stat(t("livestock_sales_t"), fmt(sumR.livestockSalesMinor)) +
      stat(t("crop_sales_t"), fmt(sumR.cropSalesMinor)) +
      stat(t("outstanding_loans"), fmt(sumR.loansOutstandingMinor), "", t("outstanding_receivables") + ": " + fmt(sumR.receivablesOutstandingMinor)) +
      stat(t("total_capital"), fmt(sumR.capitalContributedMinor)) +
      "</div>";
    h += '<h2 class="section">' + t("income_expenses_chart") + '</h2><div class="card">' +
      '<div class="legend"><span class="pos">■ ' + t("total_income") + '</span><span class="neg">■ ' + t("total_opex") + '</span><span class="blue">■ ' + t("total_additional_inv") + "</span></div>" +
      '<canvas id="chart" class="chart" width="920" height="340"></canvas></div>';
    h += '<h2 class="section">' + t("breakdown") + " — " + t("total_opex") + '</h2><div class="card">' + breakdownHtml(sumR.expensesByCategory) + "</div>";
    h += '<h2 class="section">' + t("breakdown") + " — " + t("total_income") + '</h2><div class="card">' + breakdownHtml(sumR.incomeByCategory) + "</div>";
    h += '<p class="sub">' + t("select_report") + "</p>";
    h += '<label>' + t("reports_title") + '</label><select onchange="App.setReport(this.value)">';
    REPORTS.forEach(function (r) { h += '<option value="' + r[0] + '"' + (ui.report === r[0] ? " selected" : "") + ">" + esc(r[1]) + "</option>"; });
    h += "</select>";
    h += periodHtml();
    h += '<div class="btn-row no-print"><button class="btn primary" onclick="App.downloadCsv()">⬇ ' + t("export_csv") + '</button>' +
      '<button class="btn" onclick="window.print()">🖨️ ' + t("export_pdf") + "</button></div>";
    h += "<h2 class=\"section\">" + esc(report.title) + "</h2>";
    if (report.total) h += '<div class="total-line">' + esc(report.total) + "</div>";
    if (!report.rows.length) h += '<div class="empty">' + t("no_records") + "</div>";
    else {
      h += '<div class="table-wrap"><table class="report"><thead><tr>';
      report.headers.forEach(function (hh) { h += "<th>" + esc(hh) + "</th>"; });
      h += "</tr></thead><tbody>";
      report.rows.forEach(function (r) {
        h += "<tr>" + r.map(function (c) { return "<td>" + esc(c) + "</td>"; }).join("") + "</tr>";
      });
      h += "</tbody></table></div>";
    }
    document.getElementById("app").innerHTML = h;
    drawChart("chart", sumR.monthly);
  }

  // ---------------- Settings ----------------
  function renderSettings() {
    var p = state.profile;
    var capitalTotal = state.txs.filter(function (x) { return x.type === "CAPITAL_IN"; }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
    var loansOut = state.loans.reduce(function (a, l) { return a + C.loanOutstanding(state, l.id); }, 0);
    var recvOut = state.incomes.reduce(function (a, x) { return a + Math.max(0, x.totalMinor - x.receivedMinor); }, 0);
    var h = backToMoreHtml(t("settings"));
    h += '<h2 class="section">' + t("farm_name") + '</h2><div class="card"><form onsubmit="return App.saveProfile(event)"><div class="form-grid">' +
      fld("name", t("farm_name"), p.name) +
      fld("ownerName", t("owner_name"), p.ownerName) +
      fld("location", t("farm_location"), p.location) +
      selFld("currencyCode", t("currency_code"), CURRENCIES.map(function (c) { return [c[0], c[0] + " (" + c[1] + ")"]; }), p.currencyCode) +
      fld("currencySymbol", t("currency_symbol"), p.currencySymbol) +
      fld("openingCash", t("opening_balance"), plain(p.openingCashMinor), "text", 'inputmode="decimal"') +
      '</div><div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></div>";

    h += '<h2 class="section">' + t("language_t") + '</h2><div class="card"><label>' + t("language_t") + '</label><select onchange="App.setLanguage(this.value)">' +
      '<option value="en"' + (state.settings.lang === "en" ? " selected" : "") + ">" + t("english") + "</option>" +
      '<option value="so"' + (state.settings.lang === "so" ? " selected" : "") + ">" + t("somali") + "</option></select></div>";

    h += '<h2 class="section">' + t("pin_lock") + '</h2><div class="card">' +
      '<label>' + t("new_pin") + '</label><input id="pinNew" type="password" inputmode="numeric" placeholder="••••">' +
      '<div class="btn-row"><button class="btn primary" onclick="App.setPin()">' + t("set_pin") + "</button>" +
      '<button class="btn danger" onclick="App.clearPin()">' + t("remove_pin") + "</button></div></div>";

    h += '<h2 class="section">' + t("custom_units") + '</h2><div class="card"><form onsubmit="return App.saveUnits(event)">' +
      fld("customUnits", t("custom_units"), state.settings.customUnits) +
      fld("defaultUnit", t("default_unit"), state.settings.defaultUnit) +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></div>";

    h += '<h2 class="section">' + t("loans_are_not_income") + '</h2><div class="card">' +
      "<p><strong>" + t("capital_contribution") + ":</strong> " + esc(fmt(capitalTotal)) + "<br>" +
      "<strong>" + t("outstanding_loans") + ":</strong> " + esc(fmt(loansOut)) + "<br>" +
      "<strong>" + t("outstanding_receivables") + ":</strong> " + esc(fmt(recvOut)) + "</p>" +
      '<div class="btn-row"><button class="btn primary" onclick="App.toggleForm(\'capital\')">' + t("add_capital") + '</button>' +
      '<button class="btn" onclick="App.toggleForm(\'withdrawal\')">' + t("add_withdrawal") + '</button>' +
      '<button class="btn" onclick="App.toggleForm(\'loan\')">' + t("add_loan") + "</button></div></div>";
    h += '<details class="form-panel"' + formOpen("capital") + '><summary>💰 ' + t("add_capital") + '</summary><form onsubmit="return App.saveStandalone(event,\'CAPITAL_IN\')"><div class="form-grid">' +
      moneyFld("amount", t("amount"), 0) + fld("date", t("date"), C.todayISO(), "date") + fld("description", t("description"), "") + fld("party", t("name"), "") +
      selFld("paymentMethod", t("payment_method"), METHODS, "Cash") + "</div>" + fld("notes", t("notes"), "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    h += '<details class="form-panel"' + formOpen("withdrawal") + '><summary>↗️ ' + t("add_withdrawal") + '</summary><form onsubmit="return App.saveStandalone(event,\'OWNER_WITHDRAWAL\')"><div class="form-grid">' +
      moneyFld("amount", t("amount"), 0) + fld("date", t("date"), C.todayISO(), "date") + fld("description", t("description"), "") +
      selFld("paymentMethod", t("payment_method"), METHODS, "Cash") + "</div>" + fld("notes", t("notes"), "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    h += '<details class="form-panel"' + formOpen("loan") + '><summary>🏦 ' + t("add_loan") + '</summary><form onsubmit="return App.saveLoan(event)"><div class="form-grid">' +
      fld("lender", t("lender"), "") + moneyFld("principal", t("principal"), 0) + fld("date", t("date"), C.todayISO(), "date") +
      fld("dueDate", t("due_date") + " (" + t("optional") + ")", "", "date") + moneyFld("interest", t("cost") + " (" + t("optional") + ")", 0) +
      "</div>" + fld("notes", t("notes"), "") +
      '<div class="btn-row"><button class="btn primary" type="submit">' + t("save") + "</button></div></form></details>";
    var standalone = state.txs.filter(function (x) { return x.type === "CAPITAL_IN" || x.type === "OWNER_WITHDRAWAL"; });
    h += '<h2 class="section">' + t("capital_contribution") + " &amp; " + t("owner_withdrawal_t") + " (" + standalone.length + ")</h2>";
    if (!standalone.length) h += '<div class="empty">' + t("no_records") + "</div>";
    standalone.forEach(function (tx) {
      h += '<div class="item"><div class="grow"><div class="title">' + esc(tx.type === "CAPITAL_IN" ? t("capital_contribution") : t("owner_withdrawal_t")) + '</div><div class="meta">' + esc(tx.description) + " · " + esc(tx.date) + "</div></div>" +
        '<div class="amt">' + esc(fmt(tx.amountMinor)) + '</div><button class="icon-btn" onclick="App.deleteRecord(\'tx\',' + tx.id + ')">🗑️</button></div>';
    });
    h += '<h2 class="section">' + t("loans") + " (" + state.loans.length + ")</h2>";
    if (!state.loans.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.loans.forEach(function (l) {
      var repaid = state.loanPayments.filter(function (x) { return x.loanId === l.id; }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
      var out = Math.max(0, l.principalMinor - repaid);
      h += '<div class="item"><div class="grow"><div class="title">' + esc(l.lender) + '</div><div class="meta">' + t("principal") + ": " + esc(fmt(l.principalMinor)) + " · " + t("add_repayment") + ": " + esc(fmt(repaid)) + "<br>" + t("outstanding_loans") + ": " + esc(fmt(out)) + " · " + esc(l.date) + (l.dueDate ? " · " + t("due_date") + ": " + esc(l.dueDate) : "") + "</div>" +
        (out > 0 ? '<div class="btn-row"><button class="btn" onclick="App.repayLoan(' + l.id + ')">' + t("add_repayment") + "</button></div>" : "") +
        "</div><div class=\"amt\">" + esc(fmt(out)) + '</div><button class="icon-btn" onclick="App.deleteRecord(\'loan\',' + l.id + ')">🗑️</button></div>';
    });

    h += '<h2 class="section">' + t("backup_t") + '</h2><div class="card"><p class="note">' + t("backup_saved") + "</p>" +
      '<div class="btn-row"><button class="btn primary" onclick="App.downloadBackup()">💾 ' + t("export_backup") + "</button></div>" +
      '<label>' + t("restore_backup") + '</label><input type="file" id="restoreFile" accept=".json,application/json">' +
      '<div class="btn-row"><button class="btn" onclick="App.restoreBackup()">' + t("restore_backup") + "</button></div></div>";

    h += '<h2 class="section">' + t("expense_cat") + " / " + t("income_cat") + "</h2>";
    ["EXPENSE", "INCOME", "INVESTMENT"].forEach(function (kind) {
      h += "<h3>" + kind + "</h3>";
      cats(kind).forEach(function (c) {
        h += '<div class="item"><div class="grow">' + esc(c.name) + (c.isCustom ? " *" : "") + "</div>" +
          (c.isCustom ? '<button class="icon-btn" onclick="App.deleteCategory(' + c.id + ')">🗑️</button>' : "") + "</div>";
      });
      h += '<div class="btn-row"><input id="newCatMgr_' + kind + '" placeholder="' + esc(t("custom_category")) + '"><button class="btn" onclick="App.addCategoryMgr(\'' + kind + '\')">' + t("add_category_btn") + "</button></div>";
    });

    h += '<h2 class="section">' + t("history") + "</h2>";
    if (!state.audit.length) h += '<div class="empty">' + t("no_records") + "</div>";
    state.audit.slice(0, 40).forEach(function (a) {
      h += '<div class="item"><div class="grow"><div class="title">' + esc(a.action) + " · " + esc(a.entityType) + " #" + esc(a.entityId) + '</div><div class="meta">' + esc(String(a.at).slice(0, 16).replace("T", " ")) + (a.summary ? "<br>" + esc(a.summary) : "") + "</div></div></div>";
    });
    h += '<div class="btn-row"><button class="btn danger" onclick="App.eraseAll()">🗑️ ' + t("erase_data") + "</button></div>";
    document.getElementById("app").innerHTML = h;
  }

  // ---------------- actions ----------------
  function fd(form) { return new FormData(form); }
  function gv(form, name) { var v = fd(form).get(name); return v === null ? "" : String(v).trim(); }
  function done(msg) { ui.editing = {}; ui.openForm = ""; save(); render(); if (msg) toast("✅ " + msg); }
  function tryRun(fn) {
    try { fn(); } catch (e) { toast("⚠️ " + e.message); return false; }
    return true;
  }

  var App = {
    goto: function (section) {
      var map = { home: "dashboard", money: "investments", herd: "livestock", farm: "crops" };
      ui.section = map[section] || section; ui.editing = {}; render(); window.scrollTo({ top: 0 });
    },
    gotoWorkers: function () {
      ui.section = "crops"; ui.editing = {}; render();
      setTimeout(function () {
        var el = document.getElementById("workersSection");
        if (el) el.scrollIntoView({ behavior: "smooth", block: "start" });
      }, 60);
    },
    setPreset: function (k) { ui.preset = k; render(); },
    applyCustom: function () {
      ui.from = (document.getElementById("pFrom") || {}).value || "";
      ui.to = (document.getElementById("pTo") || {}).value || "";
      render();
    },
    setReport: function (v) { ui.report = v; render(); },
    quick: function (section, form) { ui.section = section; ui.openForm = form; ui.editing = {}; render(); },
    toggleForm: function (f) { ui.openForm = ui.openForm === f ? "" : f; ui.editing = {}; render(); },
    toggleMovements: function () { ui.showAllMovements = !ui.showAllMovements; render(); },
    selectGroup: function (id) { ui.selectedGroup = ui.selectedGroup === id ? 0 : id; render(); },
    selectCycle: function (id) { ui.selectedCycle = ui.selectedCycle === id ? 0 : id; render(); },
    filterDom: function (input) {
      var q = input.value.toLowerCase();
      document.querySelectorAll(".searchable").forEach(function (el) {
        el.style.display = !q || (el.getAttribute("data-search") || "").indexOf(q) >= 0 ? "" : "none";
      });
    },
    editRecord: function (kind, id) {
      ui.editing[kind] = id; ui.openForm = kind === "group" ? "group" : kind;
      if (kind === "animal") ui.openForm = "animal";
      render();
      window.scrollTo({ top: 0, behavior: "smooth" });
    },
    deleteRecord: function (kind, id) {
      if (!confirm(t("confirm_delete"))) return;
      var ok = tryRun(function () {
        if (kind === "investment") C.deleteInvestment(state, id);
        else if (kind === "expense") C.deleteExpense(state, id);
        else if (kind === "income") C.deleteIncome(state, id);
        else if (kind === "movement") C.deleteMovement(state, id);
        else if (kind === "feed") C.deleteFeed(state, id);
        else if (kind === "health") C.deleteHealth(state, id);
        else if (kind === "loan") C.deleteLoan(state, id);
        else if (kind === "tx") { state.txs = state.txs.filter(function (x) { return x.id !== id; }); }
        else if (kind === "field") state.fields = state.fields.filter(function (x) { return x.id !== id; });
        else if (kind === "cycle") { state.cycles = state.cycles.filter(function (x) { return x.id !== id; }); state.harvests = state.harvests.filter(function (x) { return x.cycleId !== id; }); if (ui.selectedCycle === id) ui.selectedCycle = 0; }
        else if (kind === "harvest") state.harvests = state.harvests.filter(function (x) { return x.id !== id; });
        else if (kind === "worker") C.deleteWorker(state, id);
        else if (kind === "salary") C.deleteSalaryPayment(state, id);
      });
      if (ok) done(t("saved_ok"));
    },
    saveInvestment: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.investment;
      var ok = tryRun(function () {
        var amount = C.parseToMinor(gv(f, "amount"));
        if (!amount || amount <= 0) throw new Error(t("amount") + " > 0");
        if (editing) {
          var inv = state.investments.find(function (x) { return x.id === editing; });
          var cat = C && state.categories.find(function (c) { return c.id === Number(gv(f, "categoryId")); });
          inv.name = gv(f, "name"); inv.categoryId = Number(gv(f, "categoryId")) || 0;
          inv.categoryName = cat ? cat.name : inv.categoryName; inv.amountMinor = amount; inv.date = gv(f, "date");
          inv.description = gv(f, "description"); inv.supplier = gv(f, "supplier"); inv.paymentMethod = gv(f, "paymentMethod"); inv.notes = gv(f, "notes");
          var tx = state.txs.find(function (x) { return x.id === inv.txId; });
          if (tx) { tx.amountMinor = amount; tx.date = inv.date; tx.categoryId = inv.categoryId; tx.categoryName = inv.categoryName; tx.description = inv.description || inv.name; tx.party = inv.supplier; tx.paymentMethod = inv.paymentMethod; }
          if (inv.assetId) { var a = state.assets.find(function (x) { return x.id === inv.assetId; }); if (a) a.purchaseCostMinor = amount; }
        } else {
          C.addInvestment(state, {
            name: gv(f, "name"), categoryId: Number(gv(f, "categoryId")) || 0, amountMinor: amount, date: gv(f, "date"),
            description: gv(f, "description"), supplier: gv(f, "supplier"), paymentMethod: gv(f, "paymentMethod"), notes: gv(f, "notes"),
            createsAsset: !!fd(f).get("createsAsset"), assetName: gv(f, "assetName"), assetCategory: gv(f, "assetCategory")
          });
          C.rememberParty(state, "suppliers", gv(f, "supplier"));
        }
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveAssetValue: function (id) {
      var v = C.parseToMinor(document.getElementById("assetVal_" + id).value);
      if (!v && v !== 0) { toast("⚠️ " + t("amount")); return; }
      state.assets.find(function (a) { return a.id === id; }).currentValueMinor = v || 0;
      done(t("saved_ok"));
    },
    setAssetStatus: function (id, st) {
      state.assets.find(function (a) { return a.id === id; }).status = st;
      done(t("saved_ok"));
    },
    saveGroup: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.group;
      var ok = tryRun(function () {
        var species = gv(f, "species") === "Other" && gv(f, "customSpecies") ? gv(f, "customSpecies") : gv(f, "species");
        var perHead = C.parseToMinor(gv(f, "perHead")) || 0;
        if (editing) {
          var g = state.groups.find(function (x) { return x.id === editing; });
          g.name = gv(f, "name"); g.species = species; g.breed = gv(f, "breed"); g.location = gv(f, "location");
          g.estimatedPerHeadMinor = perHead; g.notes = gv(f, "notes");
        } else {
          C.createGroup(state, {
            name: gv(f, "name") || species, species: species, breed: gv(f, "breed"), location: gv(f, "location"),
            openingQty: parseInt(gv(f, "qty") || "0", 10) || 0, purchaseTotalMinor: C.parseToMinor(gv(f, "purchaseTotal")) || 0,
            purchaseDate: gv(f, "purchaseDate") || C.todayISO(), supplier: gv(f, "supplier"), estimatedPerHeadMinor: perHead, notes: gv(f, "notes")
          });
          C.rememberParty(state, "suppliers", gv(f, "supplier"));
        }
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveAnimal: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.animal;
      var ok = tryRun(function () {
        var species = gv(f, "species") === "Other" && gv(f, "customSpecies") ? gv(f, "customSpecies") : gv(f, "species");
        var price = C.parseToMinor(gv(f, "purchasePrice")) || 0;
        var cur = C.parseToMinor(gv(f, "currentValue")) || price;
        var data = {
          tag: gv(f, "tag"), species: species, breed: gv(f, "breed"), sex: gv(f, "sex"),
          birthDate: gv(f, "birthDate") || null, estAge: gv(f, "estAge"), purchaseDate: gv(f, "purchaseDate") || C.todayISO(),
          purchasePriceMinor: price, currentValueMinor: cur, weight: parseFloat(gv(f, "weight")) || 0,
          weightUnit: gv(f, "weightUnit") || "kg", groupId: Number(gv(f, "groupId")) || 0,
          location: gv(f, "location"), healthStatus: gv(f, "healthStatus"), notes: gv(f, "notes")
        };
        if (editing) {
          var a = state.animals.find(function (x) { return x.id === editing; });
          Object.assign(a, data);
          var pm = state.movements.find(function (m) { return m.animalId === editing && m.type === "PURCHASE"; });
          if (pm) {
            pm.totalMinor = price; pm.unitPriceMinor = price; pm.date = data.purchaseDate; pm.groupId = data.groupId; pm.species = species;
            var tx = state.txs.find(function (x) { return x.id === pm.txId; });
            if (tx) { tx.amountMinor = price; tx.date = data.purchaseDate; }
          }
        } else C.addAnimal(state, data);
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveSale: function (ev) {
      ev.preventDefault(); var f = ev.target;
      var ok = tryRun(function () {
        var src = gv(f, "source");
        if (!src) throw new Error(t("no_records"));
        var total = C.parseToMinor(gv(f, "total"));
        var unitPrice = C.parseToMinor(gv(f, "unitPrice")) || 0;
        var isAnimal = src.indexOf("a:") === 0;
        var qty = isAnimal ? 1 : (parseInt(gv(f, "qty") || "0", 10) || 0);
        if (!total) total = unitPrice * qty;
        if (!unitPrice && qty > 0) unitPrice = Math.round((total || 0) / qty);
        var receivedRaw = gv(f, "received");
        var received = receivedRaw ? C.parseToMinor(receivedRaw) : total;
        var speciesName = "";
        var gid = 0, aid = 0;
        if (isAnimal) { aid = Number(src.slice(2)); var an = state.animals.find(function (x) { return x.id === aid; }); speciesName = an ? an.species : ""; }
        else { gid = Number(src.slice(2)); var g = state.groups.find(function (x) { return x.id === gid; }); speciesName = g ? g.species : ""; }
        C.sellLivestock(state, {
          groupId: gid, animalId: aid, quantity: qty, date: gv(f, "date"), unitPriceMinor: unitPrice,
          totalMinor: total, receivedMinor: received, customer: gv(f, "customer"), paymentMethod: gv(f, "paymentMethod"),
          notes: gv(f, "notes"), productLabel: (speciesName ? speciesName + " sale" : "")
        });
        C.rememberParty(state, "customers", gv(f, "customer"));
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveMovement: function (ev) {
      ev.preventDefault(); var f = ev.target;
      var ok = tryRun(function () {
        var type = gv(f, "type");
        var qty = parseInt(gv(f, "qty") || "0", 10) || 0;
        var gid = Number(gv(f, "groupId")) || 0;
        var aid = Number(gv(f, "animalId")) || 0;
        if (type === "TRANSFER") {
          C.recordTransfer(state, gid, Number(gv(f, "toGroupId")) || 0, 0, qty, gv(f, "date"), gv(f, "notes"));
        } else {
          C.recordMovement(state, {
            groupId: gid, animalId: aid, type: type, quantity: aid ? 1 : qty, date: gv(f, "date"),
            unitPriceMinor: C.parseToMinor(gv(f, "unitPrice")) || 0, party: gv(f, "party"), notes: gv(f, "notes")
          });
        }
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveHealth: function (ev) {
      ev.preventDefault(); var f = ev.target;
      var ok = tryRun(function () {
        var target = gv(f, "target");
        var gid = target.indexOf("g:") === 0 ? Number(target.slice(2)) : 0;
        var aid = target.indexOf("a:") === 0 ? Number(target.slice(2)) : 0;
        C.addHealth(state, {
          groupId: gid, animalId: aid, type: gv(f, "type"), date: gv(f, "date"), nextDue: gv(f, "nextDue") || null,
          description: gv(f, "description"), costMinor: C.parseToMinor(gv(f, "cost")) || 0, vetName: gv(f, "vetName"), notes: gv(f, "notes")
        });
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveFeed: function (ev) {
      ev.preventDefault(); var f = ev.target;
      var ok = tryRun(function () {
        C.addFeed(state, {
          groupId: Number(gv(f, "groupId")) || 0, feedType: gv(f, "feedType"), quantity: parseFloat(gv(f, "quantity")) || 0,
          unit: gv(f, "unit") || "kg", costMinor: C.parseToMinor(gv(f, "cost")), date: gv(f, "date"), notes: gv(f, "notes")
        });
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveField: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.field;
      var ok = tryRun(function () {
        var data = { name: gv(f, "name"), sizeValue: parseFloat(gv(f, "size")) || 0, sizeUnit: gv(f, "unit") || "acres", location: gv(f, "location"), notes: gv(f, "notes") };
        if (editing) Object.assign(state.fields.find(function (x) { return x.id === editing; }), data);
        else state.fields.push(Object.assign({ id: ++state.seq }, data));
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveCycle: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.cycle;
      var ok = tryRun(function () {
        if (!gv(f, "cropName")) throw new Error(t("crop_name"));
        var data = { fieldId: Number(gv(f, "fieldId")) || 0, cropName: gv(f, "cropName"), plantingDate: gv(f, "plantingDate"), status: gv(f, "status"), notes: gv(f, "notes") };
        if (editing) Object.assign(state.cycles.find(function (x) { return x.id === editing; }), data);
        else { var id = ++state.seq; state.cycles.push(Object.assign({ id: id, harvestDate: null }, data)); ui.selectedCycle = id; }
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveHarvest: function (ev) {
      ev.preventDefault(); var f = ev.target;
      var ok = tryRun(function () {
        var id = ++state.seq;
        state.harvests.push({ id: id, cycleId: ui.selectedCycle, date: gv(f, "date"), quantity: parseFloat(gv(f, "quantity")) || 0, unit: gv(f, "unit") || "kg", notes: gv(f, "notes") });
        var cyc = state.cycles.find(function (x) { return x.id === ui.selectedCycle; });
        if (cyc && cyc.status === "GROWING") { cyc.status = "HARVESTED"; cyc.harvestDate = gv(f, "date"); }
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveExpense: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.expense;
      var ok = tryRun(function () {
        var amount = C.parseToMinor(gv(f, "amount"));
        if (!amount || amount <= 0) throw new Error(t("amount") + " > 0");
        var cat = state.categories.find(function (c) { return c.id === Number(gv(f, "categoryId")); });
        if (editing) {
          var e = state.expenses.find(function (x) { return x.id === editing; });
          Object.assign(e, {
            categoryId: Number(gv(f, "categoryId")) || 0, categoryName: cat ? cat.name : e.categoryName, amountMinor: amount,
            date: gv(f, "date"), description: gv(f, "description"), supplier: gv(f, "supplier"),
            paymentMethod: gv(f, "paymentMethod"), groupId: Number(gv(f, "groupId")) || 0, cycleId: Number(gv(f, "cycleId")) || 0, notes: gv(f, "notes")
          });
          var tx = state.txs.find(function (x) { return x.id === e.txId; });
          if (tx) Object.assign(tx, { amountMinor: amount, date: e.date, categoryId: e.categoryId, categoryName: e.categoryName, description: e.description, party: e.supplier, paymentMethod: e.paymentMethod });
        } else {
          C.addExpense(state, {
            categoryId: Number(gv(f, "categoryId")) || 0, amountMinor: amount, date: gv(f, "date"), description: gv(f, "description"),
            supplier: gv(f, "supplier"), paymentMethod: gv(f, "paymentMethod"), groupId: Number(gv(f, "groupId")) || 0,
            cycleId: Number(gv(f, "cycleId")) || 0, notes: gv(f, "notes")
          });
          C.rememberParty(state, "suppliers", gv(f, "supplier"));
        }
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveIncome: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.income;
      var ok = tryRun(function () {
        var total = C.parseToMinor(gv(f, "total"));
        var receivedRaw = gv(f, "received");
        var received = receivedRaw ? C.parseToMinor(receivedRaw) : 0;
        if (!total || total <= 0) throw new Error(t("total") + " > 0");
        if (received === null || received > total) throw new Error(t("received_amt") + " ≤ " + t("total"));
        var cat = state.categories.find(function (c) { return c.id === Number(gv(f, "categoryId")); });
        if (editing) {
          var inc = state.incomes.find(function (x) { return x.id === editing; });
          var laterPayments = state.payments.filter(function (x) { return x.incomeId === editing; }).reduce(function (a, x) { return a + x.amountMinor; }, 0);
          Object.assign(inc, {
            categoryId: Number(gv(f, "categoryId")) || 0, categoryName: cat ? cat.name : inc.categoryName,
            categoryKey: cat ? (cat.systemKey || inc.categoryKey) : inc.categoryKey,
            product: gv(f, "product"), quantity: parseFloat(gv(f, "quantity")) || 0, unit: gv(f, "unit"),
            unitPriceMinor: C.parseToMinor(gv(f, "unitPrice")) || 0, totalMinor: total, receivedMinor: received,
            date: gv(f, "date"), customer: gv(f, "customer"), paymentMethod: gv(f, "paymentMethod"),
            groupId: Number(gv(f, "groupId")) || 0, cycleId: Number(gv(f, "cycleId")) || 0, notes: gv(f, "notes")
          });
          var tx = state.txs.find(function (x) { return x.id === inc.txId; });
          if (tx) Object.assign(tx, { amountMinor: Math.max(0, received - laterPayments), date: inc.date, categoryId: inc.categoryId, categoryName: inc.categoryName, description: inc.product, party: inc.customer, paymentMethod: inc.paymentMethod });
        } else {
          C.addIncome(state, {
            categoryId: Number(gv(f, "categoryId")) || 0, product: gv(f, "product"), quantity: parseFloat(gv(f, "quantity")) || 0,
            unit: gv(f, "unit"), unitPriceMinor: C.parseToMinor(gv(f, "unitPrice")) || 0, totalMinor: total, receivedMinor: received,
            date: gv(f, "date"), customer: gv(f, "customer"), paymentMethod: gv(f, "paymentMethod"),
            groupId: Number(gv(f, "groupId")) || 0, cycleId: Number(gv(f, "cycleId")) || 0, notes: gv(f, "notes")
          });
          C.rememberParty(state, "customers", gv(f, "customer"));
        }
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    payIncome: function (id) {
      var inc = state.incomes.find(function (x) { return x.id === id; });
      var outstanding = inc.totalMinor - inc.receivedMinor;
      var amt = prompt(t("record_payment") + " — " + t("still_outstanding") + ": " + fmt(outstanding) + "\n" + t("amount") + " (" + state.profile.currencyCode + ")", plain(outstanding));
      if (amt === null) return;
      var minor = C.parseToMinor(amt);
      if (!minor || minor <= 0) { toast("⚠️ " + t("amount")); return; }
      var ok = tryRun(function () { C.addCustomerPayment(state, id, minor, C.todayISO(), inc.paymentMethod || "Cash", ""); });
      if (ok) done(t("saved_ok"));
    },
    saveWorker: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.worker;
      var ok = tryRun(function () {
        var salary = C.parseToMinor(gv(f, "salary"));
        if (salary === null) throw new Error(t("monthly_salary") + " > 0");
        var data = { name: gv(f, "name"), role: gv(f, "role"), phone: gv(f, "phone"), monthlySalaryMinor: salary, startDate: gv(f, "startDate"), status: gv(f, "status"), notes: gv(f, "notes"), leftDate: gv(f, "leftDate") };
        if (editing) C.updateWorker(state, editing, data);
        else C.addWorker(state, data);
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    openPayWorker: function (id) {
      ui.payWorkerId = id; ui.editing.salary = null; ui.openForm = "salary"; ui.section = "crops";
      var stmt = C.salaryStatement(state, id);
      var oldest = null;
      stmt.forEach(function (r) { if (!oldest && r.owedMinor > 0) oldest = r; });
      ui.payMonth = oldest ? oldest.monthKey : C.todayISO().slice(0, 7);
      ui.payAmountMinor = oldest ? oldest.owedMinor : 0;
      render();
      window.scrollTo({ top: 0, behavior: "smooth" });
    },
    saveSalary: function (ev) {
      ev.preventDefault(); var f = ev.target, editing = ui.editing.salary;
      var ok = tryRun(function () {
        var amount = C.parseToMinor(gv(f, "amount"));
        if (!amount || amount <= 0) throw new Error(t("amount") + " > 0");
        if (editing) {
          C.updateSalaryPayment(state, editing, { amountMinor: amount, date: gv(f, "date"), monthKey: gv(f, "monthKey"), paymentMethod: gv(f, "paymentMethod"), notes: gv(f, "notes") });
        } else {
          C.recordSalaryPayment(state, { workerId: Number(gv(f, "workerId")) || 0, amountMinor: amount, date: gv(f, "date"), monthKey: gv(f, "monthKey"), paymentMethod: gv(f, "paymentMethod"), notes: gv(f, "notes") });
        }
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveStandalone: function (ev, type) {
      ev.preventDefault(); var f = ev.target;
      var ok = tryRun(function () {
        var amount = C.parseToMinor(gv(f, "amount"));
        if (!amount || amount <= 0) throw new Error(t("amount") + " > 0");
        C.addStandaloneTx(state, type, amount, gv(f, "date"), gv(f, "description"), gv(f, "party"), gv(f, "paymentMethod"), gv(f, "notes"));
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    saveLoan: function (ev) {
      ev.preventDefault(); var f = ev.target;
      var ok = tryRun(function () {
        var amount = C.parseToMinor(gv(f, "principal"));
        if (!amount || amount <= 0) throw new Error(t("principal") + " > 0");
        C.addLoan(state, gv(f, "lender"), amount, gv(f, "date"), gv(f, "dueDate") || null, C.parseToMinor(gv(f, "interest")) || 0, gv(f, "notes"));
      });
      if (ok) done(t("saved_ok"));
      return false;
    },
    repayLoan: function (id) {
      var out = C.loanOutstanding(state, id);
      var amt = prompt(t("add_repayment") + " — " + t("outstanding_loans") + ": " + fmt(out) + "\n" + t("amount"), plain(out));
      if (amt === null) return;
      var minor = C.parseToMinor(amt);
      if (!minor || minor <= 0) { toast("⚠️ " + t("amount")); return; }
      var ok = tryRun(function () { C.addLoanPayment(state, id, minor, C.todayISO(), "Cash", ""); });
      if (ok) done(t("saved_ok"));
    },
    addCategory: function (kind, btn) {
      var input = btn.parentElement.querySelector("input");
      var name = input.value.trim();
      if (!name) return;
      var ok = tryRun(function () { C.addCategory(state, name, kind); });
      if (ok) done(t("saved_ok"));
    },
    addCategoryMgr: function (kind) {
      var input = document.getElementById("newCatMgr_" + kind);
      var name = input.value.trim();
      if (!name) return;
      var ok = tryRun(function () { C.addCategory(state, name, kind); });
      if (ok) done(t("saved_ok"));
    },
    deleteCategory: function (id) {
      if (!confirm(t("confirm_delete"))) return;
      var c = state.categories.find(function (x) { return x.id === id; });
      if (c) c.active = false;
      done(t("saved_ok"));
    },
    saveProfile: function (ev) {
      ev.preventDefault(); var f = ev.target;
      state.profile.name = gv(f, "name") || "My Farm";
      state.profile.ownerName = gv(f, "ownerName");
      state.profile.location = gv(f, "location");
      state.profile.currencyCode = (gv(f, "currencyCode") || "USD").toUpperCase();
      state.profile.currencySymbol = gv(f, "currencySymbol");
      var oc = C.parseSignedToMinor(gv(f, "openingCash"));
      state.profile.openingCashMinor = oc === null ? 0 : oc;
      done(t("saved_ok"));
      return false;
    },
    saveUnits: function (ev) {
      ev.preventDefault(); var f = ev.target;
      state.settings.customUnits = gv(f, "customUnits");
      state.settings.defaultUnit = gv(f, "defaultUnit") || "kg";
      done(t("saved_ok"));
      return false;
    },
    setLanguage: function (v) { state.settings.lang = v; save(); render(); },
    setPin: function () {
      var v = document.getElementById("pinNew").value;
      if (v.length < 4) { toast("⚠️ " + t("new_pin")); return; }
      state.settings.pinHash = simpleHash(v);
      save(); toast("✅ " + t("saved_ok"));
      render();
    },
    clearPin: function () { state.settings.pinHash = ""; save(); render(); },
    downloadCsv: function () {
      var report = buildReport(ui.report);
      var csv = C.buildCsv([report.title, "Farm: " + state.profile.name], [report.headers].concat(report.rows).concat(report.total ? [[report.total]] : []));
      downloadBlob(csv, "FarmLedger_" + ui.report + ".csv", "text/csv");
    },
    downloadBackup: function () {
      var payload = { app: "FarmLedgerWeb", backupVersion: 1, exportedAt: new Date().toISOString(), state: state };
      var stamp = C.todayISO().replace(/-/g, "");
      downloadBlob(JSON.stringify(payload, null, 2), "FarmLedger_Backup_" + stamp + ".json", "application/json");
      toast("✅ " + t("backup_saved"));
    },
    restoreBackup: function () {
      var input = document.getElementById("restoreFile");
      if (!input.files || !input.files[0]) { toast("⚠️ " + t("restore_backup")); return; }
      var file = input.files[0];
      var reader = new FileReader();
      reader.onload = function () {
        try {
          var parsed = JSON.parse(String(reader.result));
          var restored = parsed.state || parsed;
          if (!restored || !restored.profile || !Array.isArray(restored.txs)) throw new Error("Invalid backup file");
          state = restored;
          save();
          ui.editing = {}; ui.openForm = "";
          render();
          toast("✅ " + t("restore_done"));
        } catch (e) { toast("⚠️ " + e.message); }
      };
      reader.readAsText(file);
    },
    eraseAll: function () {
      if (!confirm(t("erase_data") + " — " + t("confirm_delete"))) return;
      state = C.createState();
      save();
      ui = { section: "dashboard", preset: "all", from: "", to: "", openForm: "", editing: {}, report: "monthly_pnl", selectedCycle: 0, selectedGroup: 0, showAllMovements: false };
      render();
    }
  };

  function downloadBlob(content, filename, mime) {
    var blob = new Blob([content], { type: mime + ";charset=utf-8" });
    var url = URL.createObjectURL(blob);
    var a = document.createElement("a");
    a.href = url; a.download = filename;
    document.body.appendChild(a); a.click(); a.remove();
    setTimeout(function () { URL.revokeObjectURL(url); }, 4000);
  }
  function simpleHash(pin) {
    var h1 = 5381, h2 = 52711;
    for (var i = 0; i < pin.length; i++) {
      var c = pin.charCodeAt(i);
      h1 = ((h1 << 5) + h1 + c) >>> 0;
      h2 = ((h2 << 5) + h2 + c) >>> 0;
    }
    return "h" + h1.toString(16) + h2.toString(16);
  }

  var NAV_ICONS = {
    home: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 11l9-8 9 8"/><path d="M5 10v10h14V10"/><path d="M10 20v-6h4v6"/></svg>',
    money: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="2" y="6" width="20" height="12" rx="2"/><circle cx="12" cy="12" r="3.2"/></svg>',
    herd: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="7" cy="8" r="1.8"/><circle cx="12" cy="6" r="1.8"/><circle cx="17" cy="8" r="1.8"/><path d="M12 11c3 0 5.5 2.4 5.5 5 0 1.8-1.5 3-3.2 3-1 0-1.5-.4-2.3-.4s-1.3.4-2.3.4C8 19 6.5 17.8 6.5 16c0-2.6 2.5-5 5.5-5z"/></svg>',
    farm: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 21v-8"/><path d="M12 13C12 9.5 9 6.5 4 6.5c0 5 3 7.5 8 6.5z"/><path d="M12 10c0-4 3-6.5 8-6.5 0 5-3 7.5-8 6.5z"/></svg>',
    more: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 7h16M4 12h16M4 17h16"/></svg>',
    reports: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M5 20v-9M12 20V5M19 20v-6"/></svg>',
    person: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="8" r="3.6"/><path d="M4.5 20c1-3.8 4-5.5 7.5-5.5s6.5 1.7 7.5 5.5"/></svg>',
    settings: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="3"/><path d="M12 2.5v3.5M12 18v3.5M2.5 12H6M18 12h3.5M5.2 5.2l2.5 2.5M16.3 16.3l2.5 2.5M18.8 5.2l-2.5 2.5M7.7 16.3l-2.5 2.5"/></svg>'
  };
  function navGroup() {
    if (ui.section === "dashboard") return "home";
    if (ui.section === "investments" || ui.section === "expenses" || ui.section === "income") return "money";
    if (ui.section === "livestock") return "herd";
    if (ui.section === "crops") return "farm";
    return "more";
  }
  function renderTabs() {
    var tabs = document.getElementById("tabs");
    var items = [["home", NAV_ICONS.home, t("nav_home")], ["money", NAV_ICONS.money, t("nav_money")], ["herd", NAV_ICONS.herd, t("nav_herd")], ["farm", NAV_ICONS.farm, t("nav_farm")], ["more", NAV_ICONS.more, t("nav_more")]];
    var active = navGroup();
    tabs.innerHTML = items.map(function (s) {
      return '<button class="tab' + (active === s[0] ? " active" : "") + '" onclick="App.goto(\'' + s[0] + '\')"><span class="tab-icon">' + s[1] + '</span><span>' + esc(s[2]) + "</span></button>";
    }).join("");
    document.getElementById("tagline").textContent = t("tagline");
    document.getElementById("footerNote").textContent = t("footer");
    document.title = "FarmLedger";
  }
  function render() {
    renderTabs();
    if (ui.section === "dashboard") renderDashboard();
    else if (ui.section === "investments") renderInvestments();
    else if (ui.section === "livestock") renderLivestock();
    else if (ui.section === "crops") renderCrops();
    else if (ui.section === "expenses") renderExpenses();
    else if (ui.section === "income") renderIncome();
    else if (ui.section === "more") renderMore();
    else if (ui.section === "reports") renderReports();
    else renderSettings();
  }

  function initPinGate() {
    var gate = document.getElementById("pinGate");
    var unlocked = sessionStorage.getItem("farmledger-unlocked") === "1";
    if (state.settings.pinHash && !unlocked) {
      gate.classList.remove("hidden");
      document.getElementById("pinLabel").textContent = t("enter_pin");
      var btn = document.getElementById("pinUnlockBtn");
      btn.textContent = t("unlock");
      function attempt() {
        var v = document.getElementById("pinInput").value;
        if (simpleHash(v) === state.settings.pinHash) {
          sessionStorage.setItem("farmledger-unlocked", "1");
          gate.classList.add("hidden");
        } else {
          document.getElementById("pinError").textContent = t("wrong_pin");
        }
      }
      btn.onclick = attempt;
      document.getElementById("pinInput").addEventListener("keydown", function (e) { if (e.key === "Enter") attempt(); });
    } else {
      gate.classList.add("hidden");
    }
  }

  load();
  window.App = App;
  initPinGate();
  render();
  if ("serviceWorker" in navigator) {
    window.addEventListener("load", function () {
      navigator.serviceWorker.register("sw.js").catch(function () { /* offline cache is progressive enhancement */ });
    });
  }
})();
