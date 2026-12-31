package com.farmledger.app.ui

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.sp
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.FinanceCalculator
import com.farmledger.app.domain.Money
import kotlin.math.abs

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

    fun compact(minor: Long): String =
        Money.formatCompact(minor, profile.currencySymbol, profile.currencyCode)

    val profitLine: String = if (s.operatingProfitMinor >= 0) {
        "${strings("hero_profit")} +${compact(s.operatingProfitMinor)}"
    } else {
        "${strings("hero_loss")} -${compact(abs(s.operatingProfitMinor))}"
    }
    val livestockValue: String = if (s.livestockBySpecies.size == 1) {
        val (species, count) = s.livestockBySpecies.entries.first()
        "$count ${species.lowercase()}"
    } else {
        "${s.livestockCount} ${strings("animals").lowercase()}"
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        item {
            Spacer(Modifier.height(14.dp))
            Text(profile.name, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
            if (profile.location.isNotBlank()) {
                Text(profile.location, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(14.dp))
            PeriodSelector(strings, preset, { preset = it }, customFrom, { customFrom = it }, customTo, { customTo = it })
            Spacer(Modifier.height(16.dp))
            // Large green summary card (cash + operating result), as in the design.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F6B3A))
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        strings("cash_balance"),
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        compact(s.cashBalanceMinor),
                        color = Color.White,
                        fontSize = 42.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        profitLine,
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("total_income"), compact(s.operatingIncomeMinor), Modifier.weight(1f), Color(0xFF1F6B3A))
                StatCard(strings("total_opex"), compact(s.operatingExpensesMinor), Modifier.weight(1f), Color(0xFFC62828))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("total_capital"), compact(s.capitalContributedMinor), Modifier.weight(1f))
                StatCard(strings("livestock"), livestockValue, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                strings("money_note"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            )
        }
        item {
            SectionTitle(strings("quick_actions"))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PillButton(strings("qa_expense"), { onQuick("expense") }, filled = true)
                PillButton(strings("qa_sale"), { onQuick("livesale") })
                PillButton(strings("qa_animal"), { onQuick("livestock") })
                PillButton(strings("qa_income"), { onQuick("income") })
                PillButton(strings("qa_investment"), { onQuick("investment") })
                PillButton(strings("qa_workers"), { onQuick("workers") })
            }
        }
        item {
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("total_additional_inv"), compact(s.additionalInvestmentsMinor), Modifier.weight(1f))
                StatCard(strings("total_livestock_purchases"), compact(s.livestockPurchasesMinor), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("total_asset_purchases"), compact(s.assetPurchaseValueMinor), Modifier.weight(1f),
                    sub = "${strings("est_asset_value")}: ${compact(s.estimatedAssetValueMinor)}")
                StatCard(strings("est_livestock_value"), compact(s.estimatedLivestockValueMinor), Modifier.weight(1f),
                    sub = "${strings("opening_balance")}: ${compact(profile.openingCashMinor)}")
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("livestock_sales_t"), compact(s.livestockSalesMinor), Modifier.weight(1f))
                StatCard(strings("crop_sales_t"), compact(s.cropSalesMinor), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("outstanding_loans"), compact(s.loansOutstandingMinor), Modifier.weight(1f))
                StatCard(strings("outstanding_receivables"), compact(s.receivablesOutstandingMinor), Modifier.weight(1f))
            }
        }
        item {
            SectionTitle(strings("income_expenses_chart"))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("■ ${strings("total_income")}", color = Color(0xFF1F6B3A), style = MaterialTheme.typography.labelMedium)
                        Text("■ ${strings("total_opex")}", color = Color(0xFFC62828), style = MaterialTheme.typography.labelMedium)
                        Text("■ ${strings("total_additional_inv")}", color = Color(0xFF1565C0), style = MaterialTheme.typography.labelMedium)
                    }
                    MonthlyBarChart(s.monthly, profile)
                }
            }
            SectionTitle(strings("breakdown") + " — ${strings("total_opex")}")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) { BreakdownBars(s.expensesByCategory, profile) }
            }
            SectionTitle(strings("breakdown") + " — ${strings("total_income")}")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) { BreakdownBars(s.incomeByCategory, profile) }
            }
            SectionTitle(strings("recent_activity"))
        }
        val recent = data.transactions.take(10)
        if (recent.isEmpty()) {
            item { EmptyState(strings("no_activity")) }
        } else {
            items(recent) { tx ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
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
