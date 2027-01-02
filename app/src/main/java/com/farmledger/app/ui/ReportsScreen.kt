package com.farmledger.app.ui

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.AllData
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.domain.Csv
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.FinanceCalculator
import com.farmledger.app.domain.LivestockCounter
import com.farmledger.app.domain.Money
import com.farmledger.app.domain.MovementType
import com.farmledger.app.export.Exporters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class ReportData(
    val key: String,
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val totalLine: String = ""
)

private fun m(minor: Long, profile: com.farmledger.app.data.FarmProfileEntity) = moneyText(minor, profile)
private fun mp(minor: Long) = Money.minorToPlain(minor)
private fun inRange(day: Long, from: Long?, to: Long?) =
    (from == null || day >= from) && (to == null || day <= to)

fun buildReport(key: String, data: AllData, repo: FarmRepository, from: Long?, to: Long?, strings: UiStrings): ReportData {
    val p = data.profile
    val ledger = repo.toLedger(data)
    val s = FinanceCalculator.summarize(ledger, from, to)
    val periodLabel = if (from == null && to == null) strings("all_time") else "${from?.let { Dates.format(it) } ?: ""} → ${to?.let { Dates.format(it) } ?: ""}"
    fun title(en: String) = en // report titles are proper nouns; keep English + numbers for staff use

    return when (key) {
        "investment_total" -> {
            val rows = data.investments.filter { inRange(it.epochDay, from, to) }.map { inv ->
                listOf(Dates.format(inv.epochDay), inv.name, inv.categoryName, mp(inv.amountMinor), inv.supplier)
            }
            ReportData(key, "1. ${title("Total farm investment report")} ($periodLabel)",
                listOf("Date", "Name", "Category", "Amount (${p.currencyCode})", "Supplier"),
                rows, "TOTAL INVESTED: ${m(data.investments.filter { inRange(it.epochDay, from, to) }.sumOf { it.amountMinor }, p)}")
        }
        "livestock_investment" -> {
            val txs = data.transactions.filter { it.txType == "LIVESTOCK_PURCHASE" && inRange(it.epochDay, from, to) }
            val rows = txs.map { t -> listOf(Dates.format(t.epochDay), t.description, t.partyName, mp(t.amountMinor)) }
            ReportData(key, "2. ${title("Livestock investment report")} ($periodLabel)",
                listOf("Date", "Description", "Supplier", "Amount (${p.currencyCode})"), rows,
                "TOTAL LIVESTOCK PURCHASES: ${m(txs.sumOf { it.amountMinor }, p)}")
        }
        "livestock_expenses" -> {
            val feedKeys = setOf("livestock_feed", "veterinary", "medicine")
            val feedCatNames = data.categories.filter { it.systemKey in feedKeys }.map { it.name }.toSet()
            val exps = data.expenses.filter {
                inRange(it.epochDay, from, to) && (it.livestockGroupId != 0L || it.categoryName in feedCatNames)
            }
            val rows = exps.map { e ->
                val g = data.groups.firstOrNull { it.id == e.livestockGroupId }?.name ?: ""
                listOf(Dates.format(e.epochDay), e.description, e.categoryName, g, e.supplier, mp(e.amountMinor))
            }
            ReportData(key, "3. ${title("Livestock expenses report")} ($periodLabel)",
                listOf("Date", "Description", "Category", "Group", "Supplier", "Amount (${p.currencyCode})"), rows,
                "TOTAL LIVESTOCK EXPENSES: ${m(exps.sumOf { it.amountMinor }, p)}")
        }
        "operating_expenses" -> {
            val exps = data.expenses.filter { inRange(it.epochDay, from, to) }
            val rows = exps.map { e -> listOf(Dates.format(e.epochDay), e.categoryName, e.description, e.supplier, e.paymentMethod, mp(e.amountMinor)) }
            ReportData(key, "4. ${title("Farm operating expenses report")} ($periodLabel)",
                listOf("Date", "Category", "Description", "Supplier", "Payment", "Amount (${p.currencyCode})"), rows,
                "TOTAL OPERATING EXPENSES: ${m(exps.sumOf { it.amountMinor }, p)}")
        }
        "income_report" -> {
            val incs = data.incomes.filter { inRange(it.epochDay, from, to) }
            val rows = incs.map { i ->
                listOf(i.invoiceId, Dates.format(i.epochDay), i.categoryName, i.product, i.customer, mp(i.totalMinor), mp(i.amountReceivedMinor), mp(i.outstandingMinor))
            }
            ReportData(key, "5. ${title("Farm income report")} ($periodLabel)",
                listOf("Invoice ID", "Date", "Category", "Product", "Customer", "Total (${p.currencyCode})", "Received", "Outstanding"), rows,
                "TOTAL INCOME: ${m(incs.sumOf { it.totalMinor }, p)} | RECEIVED: ${m(incs.sumOf { it.amountReceivedMinor }, p)} | OUTSTANDING: ${m(incs.sumOf { it.outstandingMinor }, p)}")
        }
        "livestock_sales_purchases" -> {
            val mvs = data.movements.filter { inRange(it.epochDay, from, to) }
            val rows = mvs.map { mv ->
                listOf(Dates.format(mv.epochDay), mv.type, mv.species, mv.quantity.toString(), mp(mv.unitPriceMinor), mp(mv.totalMinor), mv.partyName)
            }
            val purchases = mvs.filter { it.type == "PURCHASE" }
            val sales = mvs.filter { it.type == "SALE" }
            ReportData(key, "6. ${title("Livestock sales & purchases report")} ($periodLabel)",
                listOf("Date", "Type", "Species", "Qty", "Unit price", "Total (${p.currencyCode})", "Party"), rows,
                "PURCHASED: ${purchases.sumOf { it.quantity }} (${m(purchases.sumOf { it.totalMinor }, p)}) | SOLD: ${sales.sumOf { it.quantity }} (${m(sales.sumOf { it.totalMinor }, p)})")
        }
        "crop_production" -> {
            val rows = data.cycles.map { c ->
                val exp = data.expenses.filter { it.cropCycleId == c.id }.sumOf { it.amountMinor }
                val inc = data.incomes.filter { it.cropCycleId == c.id }.sumOf { it.totalMinor }
                val harvest = data.harvests.filter { it.cycleId == c.id }
                    .groupBy { it.unit }.mapValues { (_, l) -> l.sumOf { it.quantity } }
                    .entries.joinToString(", ") { "${it.value} ${it.key}" }
                val field = data.fields.firstOrNull { it.id == c.fieldId }?.name ?: ""
                listOf(c.cropName, field, Dates.format(c.plantingEpochDay), c.status, harvest, mp(exp), mp(inc), mp(inc - exp))
            }
            ReportData(key, "7. ${title("Crop production & sales report")}",
                listOf("Crop", "Field", "Planting", "Status", "Harvest", "Expenses", "Sales", "Profit/Loss (${p.currencyCode})"), rows)
        }
        "monthly_pnl" -> {
            val rows = s.monthly.map { mo ->
                listOf(mo.label, mp(mo.incomeMinor), mp(mo.expenseMinor), mp(mo.profitMinor), mp(mo.investmentMinor))
            }
            ReportData(key, "8. ${title("Monthly profit & loss report")} ($periodLabel)",
                listOf("Month", "Income", "Operating expenses", "Profit/Loss", "Investments (${p.currencyCode})"), rows,
                "PERIOD OPERATING PROFIT/LOSS: ${m(s.operatingProfitMinor, p)}")
        }
        "annual" -> {
            val years = (data.transactions.map { LocalDate.ofEpochDay(it.epochDay).year } +
                data.incomes.map { LocalDate.ofEpochDay(it.epochDay).year }).distinct().sorted()
            val rows = years.filter { y ->
                (from == null || y >= LocalDate.ofEpochDay(from).year) && (to == null || y <= LocalDate.ofEpochDay(to).year)
            }.map { y ->
                fun inYear(day: Long) = LocalDate.ofEpochDay(day).year == y && inRange(day, from, to)
                val inc = data.incomes.filter { inYear(it.epochDay) }.sumOf { it.totalMinor }
                val exp = data.transactions.filter { it.txType == "OPERATING_EXPENSE" && inYear(it.epochDay) }.sumOf { it.amountMinor }
                val inv = data.transactions.filter { (it.txType == "ADDITIONAL_INVESTMENT" || it.txType == "LIVESTOCK_PURCHASE") && inYear(it.epochDay) }.sumOf { it.amountMinor }
                val cap = data.transactions.filter { it.txType == "CAPITAL_IN" && inYear(it.epochDay) }.sumOf { it.amountMinor }
                listOf(y.toString(), mp(cap), mp(inc), mp(exp), mp(inc - exp), mp(inv))
            }
            ReportData(key, "9. ${title("Annual financial report")} ($periodLabel)",
                listOf("Year", "Capital in", "Income", "Operating expenses", "Profit/Loss", "Investments/purchases (${p.currencyCode})"), rows)
        }
        "cash_flow" -> {
            val rows = listOf(
                listOf(strings("opening_balance"), "", mp(p.openingCashMinor)),
                listOf(strings("capital_contribution"), strings("total") + " (" + presetLabel(strings, "custom") + ")", mp(s.capitalContributedMinor)),
                listOf(strings("cash_received_t"), "", mp(s.cashReceivedMinor)),
                listOf(strings("loans") + " " + strings("received_m"), "", mp(s.loansReceivedMinor)),
                listOf(strings("total_opex"), "", mp(s.operatingExpensesMinor)),
                listOf(strings("total_additional_inv"), "", mp(s.additionalInvestmentsMinor)),
                listOf(strings("total_livestock_purchases"), "", mp(s.livestockPurchasesMinor)),
                listOf(strings("add_repayment"), "", mp(s.loanRepaymentsMinor)),
                listOf(strings("owner_withdrawal_t"), "", mp(s.withdrawalsMinor)),
                listOf(strings("net_cash_flow"), "", mp(s.netCashFlowMinor))
            )
            ReportData(key, "10. ${title("Cash flow report")} ($periodLabel)",
                listOf("Item", "", "Amount (${p.currencyCode})"), rows,
                "CASH BALANCE NOW (all recorded transactions): ${m(s.cashBalanceMinor, p)}")
        }
        "assets_report" -> {
            val rows = data.assets.map { a ->
                listOf(a.name, a.category, Dates.format(a.purchaseEpochDay), mp(a.purchaseCostMinor), mp(a.currentValueMinor), a.status)
            }
            ReportData(key, "11. ${title("Farm assets report")}",
                listOf("Asset", "Category", "Purchase date", "Purchase cost", "Current value (${p.currencyCode})", "Status"), rows,
                "PURCHASE VALUE: ${m(s.assetPurchaseValueMinor, p)} | EST. VALUE NOW: ${m(s.estimatedAssetValueMinor, p)}")
        }
        "livestock_inventory" -> {
            val asOf = to ?: Long.MAX_VALUE
            val counts = LivestockCounter.countByGroup(ledger.movements, asOf)
            val rows = mutableListOf<List<String>>()
            data.groups.forEach { g ->
                val c = counts[g.id] ?: 0
                rows.add(listOf("GROUP", g.name, g.species, c.toString(), mp(g.estimatedValuePerHeadMinor * c), g.location))
            }
            data.animals.filter { it.status == "ACTIVE" }.forEach { a ->
                rows.add(listOf("ANIMAL", "${a.species} ${a.tag}", a.species, "1", mp(a.currentValueMinor), a.location.ifBlank { a.healthStatus }))
            }
            data.animals.filter { it.status != "ACTIVE" }.forEach { a ->
                rows.add(listOf("NOT ACTIVE (${a.status})", "${a.species} ${a.tag}", a.species, "0", "0", ""))
            }
            ReportData(key, "12. ${title("Livestock inventory report")} (as of $periodLabel)",
                listOf("Type", "Name/Tag", "Species", "Count", "Est. value (${p.currencyCode})", "Location/Status"), rows,
                "CURRENT COUNT: ${s.livestockCount} | EST. VALUE: ${m(s.estimatedLivestockValueMinor, p)}")
        }
        "debts_payments" -> {
            val rows = mutableListOf<List<String>>()
            val repaid = data.loanPayments.groupBy { it.loanId }.mapValues { (_, l) -> l.sumOf { it.amountMinor } }
            data.loans.forEach { l ->
                val out = (l.principalMinor - (repaid[l.id] ?: 0L)).coerceAtLeast(0L)
                rows.add(listOf("LOAN OWED", l.lender, Dates.format(l.epochDay), mp(l.principalMinor), mp(repaid[l.id] ?: 0L), mp(out)))
            }
            data.incomes.filter { it.outstandingMinor > 0 }.forEach { i ->
                rows.add(listOf("CUSTOMER OWES", i.customer.ifBlank { strings("customer") }, Dates.format(i.epochDay), mp(i.totalMinor), mp(i.amountReceivedMinor), mp(i.outstandingMinor)))
            }
            ReportData(key, "13. ${title("Outstanding debts & payments report")}",
                listOf("Type", "Party", "Date", "Principal/Total", "Paid/Received", "Outstanding (${p.currencyCode})"), rows,
                "LOANS OUTSTANDING: ${m(s.loansOutstandingMinor, p)} | RECEIVABLES: ${m(s.receivablesOutstandingMinor, p)}")
        }
        else -> ReportData(key, title("Report"), listOf("Item", "Value"), emptyList())
    }
}

private val REPORT_KEYS = listOf(
    "investment_total", "livestock_investment", "livestock_expenses", "operating_expenses",
    "income_report", "livestock_sales_purchases", "crop_production", "monthly_pnl",
    "annual", "cash_flow", "assets_report", "livestock_inventory", "debts_payments"
)

private fun reportTitleByKey(strings: UiStrings, key: String): String = when (key) {
    "investment_total" -> "1. " + strings("investments") + " — " + strings("total")
    "livestock_investment" -> "2. " + strings("livestock") + " — " + strings("purchase")
    "livestock_expenses" -> "3. " + strings("livestock") + " — " + strings("expenses")
    "operating_expenses" -> "4. " + strings("expenses")
    "income_report" -> "5. " + strings("income")
    "livestock_sales_purchases" -> "6. " + strings("livestock") + " — " + strings("sale") + " & " + strings("purchase")
    "crop_production" -> "7. " + strings("farm_crops")
    "monthly_pnl" -> "8. " + strings("operating_profit") + " (${strings("this_month")})"
    "annual" -> "9. " + strings("reports") + " — " + strings("this_year")
    "cash_flow" -> "10. " + strings("cash_balance")
    "assets_report" -> "11. " + strings("assets")
    "livestock_inventory" -> "12. " + strings("livestock") + " — " + strings("current_livestock")
    "debts_payments" -> "13. " + strings("outstanding_loans") + " & " + strings("outstanding_receivables")
    else -> key
}

@Composable
fun ReportsScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int
) {
    val data = rememberAllData(repo, refreshKey)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf("monthly_pnl") }
    var preset by remember { mutableStateOf("all") }
    var customFrom by remember { mutableStateOf(Dates.format(Dates.todayEpochDay() - 90)) }
    var customTo by rememberDateText()

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp)); return
    }
    val range: Pair<Long?, Long?> = if (preset == "custom") {
        (Dates.parse(customFrom) ?: Dates.todayEpochDay()) to (Dates.parse(customTo) ?: Dates.todayEpochDay())
    } else Dates.presetRange(preset)
    val report = buildReport(selected, data, repo, range.first, range.second, strings)
    // Click handlers always export the report currently on screen (same period filter).
    val currentReport by rememberUpdatedState(report)
    val profile = data.profile
    val summary = FinanceCalculator.summarize(repo.toLedger(data), range.first, range.second)

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            ExportButtonsRow(
                strings, strings("reports"), profile.name, "FarmLedger_Reports",
                headers = listOf(strings("description"), strings("total")),
                rows = listOf(
                    listOf(strings("operating_income"), Money.minorToPlain(summary.operatingIncomeMinor)),
                    listOf(strings("operating_expenses"), Money.minorToPlain(summary.operatingExpensesMinor)),
                    listOf(strings("operating_profit"), Money.minorToPlain(summary.operatingProfitMinor)),
                    listOf(strings("cash_received_t"), Money.minorToPlain(summary.cashReceivedMinor)),
                    listOf(strings("total_asset_purchases"), Money.minorToPlain(summary.assetPurchaseValueMinor)),
                    listOf(strings("cash_balance"), Money.minorToPlain(summary.cashBalanceMinor)),
                    listOf(strings("total_additional_inv"), Money.minorToPlain(summary.additionalInvestmentsMinor)),
                    listOf(strings("total_livestock_purchases"), Money.minorToPlain(summary.livestockPurchasesMinor)),
                    listOf(strings("est_livestock_value"), Money.minorToPlain(summary.estimatedLivestockValueMinor)),
                    listOf(strings("est_asset_value"), Money.minorToPlain(summary.estimatedAssetValueMinor)),
                    listOf(strings("outstanding_loans"), Money.minorToPlain(summary.loansOutstandingMinor)),
                    listOf(strings("outstanding_receivables"), Money.minorToPlain(summary.receivablesOutstandingMinor))
                )
            )
            Spacer(Modifier.height(8.dp))
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text(strings("reports_title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            SectionTitle(strings("key_figures"))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("total_additional_inv"), moneyText(summary.additionalInvestmentsMinor, profile), Modifier.weight(1f))
                StatCard(strings("total_livestock_purchases"), moneyText(summary.livestockPurchasesMinor, profile), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("total_asset_purchases"), moneyText(summary.assetPurchaseValueMinor, profile), Modifier.weight(1f),
                    sub = "${strings("est_asset_value")}: ${moneyText(summary.estimatedAssetValueMinor, profile)}")
                StatCard(strings("est_livestock_value"), moneyText(summary.estimatedLivestockValueMinor, profile), Modifier.weight(1f),
                    sub = "${strings("opening_balance")}: ${moneyText(profile.openingCashMinor, profile)}")
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("livestock_sales_t"), moneyText(summary.livestockSalesMinor, profile), Modifier.weight(1f))
                StatCard(strings("crop_sales_t"), moneyText(summary.cropSalesMinor, profile), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("outstanding_loans"), moneyText(summary.loansOutstandingMinor, profile), Modifier.weight(1f))
                StatCard(strings("outstanding_receivables"), moneyText(summary.receivablesOutstandingMinor, profile), Modifier.weight(1f))
            }
            SectionTitle(strings("income_expenses_chart"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ChartLegend(strings)
                    MonthlyBarChart(summary.monthly, profile)
                }
            }
            SectionTitle(strings("breakdown") + " — ${strings("total_opex")}")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) { BreakdownBars(summary.expensesByCategory, profile) }
            }
            SectionTitle(strings("breakdown") + " — ${strings("total_income")}")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) { BreakdownBars(summary.incomeByCategory, profile) }
            }
            Spacer(Modifier.height(10.dp))
            Text(strings("select_report"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                REPORT_KEYS.chunked(2).forEach { rowKeys ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowKeys.forEach { k ->
                            androidx.compose.material3.FilterChip(
                                selected = selected == k,
                                onClick = { selected = k },
                                label = { Text(reportTitleByKey(strings, k), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowKeys.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            PeriodSelector(strings, preset, { preset = it }, customFrom, { customFrom = it }, customTo, { customTo = it })
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = {
                    scope.launch {
                        try {
                            val csv = Csv.build(
                                listOf(currentReport.title, "Farm: ${profile.name}", "Generated: ${Dates.format(Dates.todayEpochDay())}"),
                                listOf(currentReport.headers) + currentReport.rows + listOf(currentReport.totalLine.split(" | "))
                            )
                            val file = withContext(Dispatchers.IO) { Exporters.writeTextFile(context, "FarmLedger_${selected}.csv", csv) }
                            Exporters.shareFile(context, file, "text/csv", "FarmLedger report")
                        } catch (e: Exception) {
                            Toast.makeText(context, strings("export_failed"), Toast.LENGTH_LONG).show()
                        }
                    }
                }, modifier = Modifier.weight(1f)) { Text(strings("export_csv")) }
                Button(onClick = {
                    scope.launch {
                        try {
                            val totalParts = if (currentReport.totalLine.isBlank()) null else currentReport.totalLine.split(" | ")
                            val file = withContext(Dispatchers.IO) {
                                Exporters.writePdfFile(context, "FarmLedger_${selected}.pdf", currentReport.title, "${profile.name} \u00b7 ${profile.currencyCode}", currentReport.headers, currentReport.rows, totalParts?.firstOrNull(), totalParts?.lastOrNull())
                            }
                            Exporters.openPdf(context, file, strings("no_pdf_app"))
                        } catch (e: Exception) {
                            Toast.makeText(context, strings("export_failed"), Toast.LENGTH_LONG).show()
                        }
                    }
                }, modifier = Modifier.weight(1f)) { Text(strings("export_pdf")) }
                OutlinedButton(onClick = {
                    scope.launch {
                        try {
                            val totalParts = if (currentReport.totalLine.isBlank()) null else currentReport.totalLine.split(" | ")
                            val file = withContext(Dispatchers.IO) {
                                Exporters.writePdfFile(context, "FarmLedger_${selected}.pdf", currentReport.title, "${profile.name} \u00b7 ${profile.currencyCode}", currentReport.headers, currentReport.rows, totalParts?.firstOrNull(), totalParts?.lastOrNull())
                            }
                            Exporters.shareFile(context, file, "application/pdf", "FarmLedger report")
                        } catch (e: Exception) {
                            Toast.makeText(context, strings("export_failed"), Toast.LENGTH_LONG).show()
                        }
                    }
                }, modifier = Modifier.weight(1f)) { Text(strings("share_t")) }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                val text = buildString {
                    append(currentReport.title).append("\n")
                    append(currentReport.headers.joinToString(" | ")).append("\n")
                    currentReport.rows.forEach { append(it.joinToString(" | ")).append("\n") }
                    if (currentReport.totalLine.isNotBlank()) append("\n").append(currentReport.totalLine)
                }
                Exporters.shareText(context, text, currentReport.title)
            }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.Share, contentDescription = null); Spacer(Modifier.width(6.dp)); Text(strings("share_t")) }
            Spacer(Modifier.height(12.dp))
            Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (report.totalLine.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(report.totalLine, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
        }
        if (report.rows.isEmpty()) {
            item { EmptyState(strings("no_records")) }
        }
        items(report.rows) { row ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Column(modifier = Modifier.padding(10.dp).horizontalScroll(rememberScrollState())) {
                    report.headers.forEachIndexed { idx, h ->
                        if (idx < row.size && row[idx].isNotBlank()) {
                            Text("$h: ${row[idx]}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
