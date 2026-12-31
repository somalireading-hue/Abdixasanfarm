package com.farmledger.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.FinanceCalculator

@Composable
fun DashboardScreen(
    repo: FarmRepository,
    strings: UiStrings,
    refreshKey: Int,
    onQuick: (String) -> Unit
) {
    val data = rememberAllData(repo, refreshKey)
    var preset by remember { mutableStateOf("all") }
    var customFrom by remember { mutableStateOf(Dates.format(Dates.todayEpochDay() - 30)) }
    var customTo by rememberDateText()

    if (data == null) {
        Text(strings("no_activity"), modifier = Modifier.padding(16.dp))
        return
    }

    val range: Pair<Long?, Long?> = if (preset == "custom") {
        (Dates.parse(customFrom) ?: Dates.todayEpochDay()) to (Dates.parse(customTo) ?: Dates.todayEpochDay())
    } else Dates.presetRange(preset)

    val ledger = repo.toLedger(data)
    val s = FinanceCalculator.summarize(ledger, range.first, range.second)
    val profile = data.profile
    val profitColor = if (s.operatingProfitMinor >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
    val profitValue = moneyText(s.operatingProfitMinor, profile) +
        if (s.operatingProfitMinor >= 0) "  ▲" else "  ▼"

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Text(profile.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (profile.location.isNotBlank()) {
                Text(profile.location, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            PeriodSelector(strings, preset, { preset = it }, customFrom, { customFrom = it }, customTo, { customTo = it })
            Spacer(Modifier.height(10.dp))
            Text("${strings("period_label")}: ${presetLabel(strings, preset)}", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(12.dp))
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    label = strings("cash_balance"),
                    value = moneyText(s.cashBalanceMinor, profile),
                    modifier = Modifier.weight(1f),
                    sub = "${strings("opening_balance")}: ${moneyText(profile.openingCashMinor, profile)}"
                )
                StatCard(
                    label = strings("operating_profit"),
                    value = profitValue,
                    modifier = Modifier.weight(1f),
                    accent = profitColor,
                    sub = "${strings("total_income")} − ${strings("total_opex")}"
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(strings("total_capital"), moneyText(s.capitalContributedMinor, profile), Modifier.weight(1f))
                StatCard(strings("total_additional_inv"), moneyText(s.additionalInvestmentsMinor, profile), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(strings("total_income"), moneyText(s.operatingIncomeMinor, profile), Modifier.weight(1f), Color(0xFF2E7D32))
                StatCard(strings("total_opex"), moneyText(s.operatingExpensesMinor, profile), Modifier.weight(1f), Color(0xFFC62828))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(strings("total_livestock_purchases"), moneyText(s.livestockPurchasesMinor, profile), Modifier.weight(1f))
                StatCard(strings("total_asset_purchases"), moneyText(s.assetPurchaseValueMinor, profile), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(strings("livestock_sales_t"), moneyText(s.livestockSalesMinor, profile), Modifier.weight(1f))
                StatCard(strings("crop_sales_t"), moneyText(s.cropSalesMinor, profile), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    strings("current_livestock"), "${s.livestockCount}",
                    Modifier.weight(1f),
                    sub = s.livestockBySpecies.entries.joinToString(" · ") { "${it.key}: ${it.value}" }.ifBlank { "—" }
                )
                StatCard(strings("est_livestock_value"), moneyText(s.estimatedLivestockValueMinor, profile), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(strings("est_asset_value"), moneyText(s.estimatedAssetValueMinor, profile), Modifier.weight(1f))
                StatCard(
                    strings("outstanding_loans"), moneyText(s.loansOutstandingMinor, profile),
                    Modifier.weight(1f),
                    sub = "${strings("outstanding_receivables")}: ${moneyText(s.receivablesOutstandingMinor, profile)}"
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                strings("money_note"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            )
        }
        item {
            SectionTitle(strings("quick_actions"))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onQuick("investment") }, modifier = Modifier.weight(1f)) { Text("➕ ${strings("add_investment")}") }
                    Button(onClick = { onQuick("livestock") }, modifier = Modifier.weight(1f)) { Text("🐐 ${strings("add_livestock")}") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onQuick("expense") }, modifier = Modifier.weight(1f)) { Text("🧾 ${strings("record_expense")}") }
                    Button(onClick = { onQuick("income") }, modifier = Modifier.weight(1f)) { Text("💵 ${strings("record_income")}") }
                }
                OutlinedButton(onClick = { onQuick("livesale") }, modifier = Modifier.fillMaxWidth()) {
                    Text("🐄 ${strings("record_sale")}")
                }
            }
        }
        item {
            SectionTitle(strings("income_expenses_chart"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("■ ${strings("total_income")}", color = Color(0xFF2E7D32), style = MaterialTheme.typography.labelMedium)
                        Text("■ ${strings("total_opex")}", color = Color(0xFFC62828), style = MaterialTheme.typography.labelMedium)
                        Text("■ ${strings("total_additional_inv")}", color = Color(0xFF1565C0), style = MaterialTheme.typography.labelMedium)
                    }
                    MonthlyBarChart(s.monthly, profile)
                }
            }
            SectionTitle(strings("breakdown") + " — ${strings("total_opex")}")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) { BreakdownBars(s.expensesByCategory, profile) }
            }
            SectionTitle(strings("breakdown") + " — ${strings("total_income")}")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) { BreakdownBars(s.incomeByCategory, profile) }
            }
            SectionTitle(strings("recent_activity"))
        }
        val recent = data.transactions.take(10)
        if (recent.isEmpty()) {
            item { EmptyState(strings("no_activity")) }
        } else {
            items(recent) { tx ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.description.ifBlank { tx.txType }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${tx.txType} · ${Dates.format(tx.epochDay)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(moneyText(tx.amountMinor, profile), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
