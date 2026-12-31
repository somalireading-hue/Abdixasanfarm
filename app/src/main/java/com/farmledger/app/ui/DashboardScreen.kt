package com.farmledger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farmledger.app.R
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.aht_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(58.dp).width(88.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(profile.name, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    if (profile.location.isNotBlank()) {
                        Text(profile.location, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            PeriodSelector(strings, preset, { preset = it }, customFrom, { customFrom = it }, customTo, { customTo = it })
            Spacer(Modifier.height(16.dp))
            // Large green summary card (cash + operating result), as in the design.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0xFF0E7C3E), Color(0xFF178A50), Color(0xFF0E7C86))
                        )
                    )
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
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("total_income"), compact(s.operatingIncomeMinor), Modifier.weight(1f), Color(0xFF1F6B3A))
                StatCard(strings("total_opex"), compact(s.operatingExpensesMinor), Modifier.weight(1f), Color(0xFFC62828))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(strings("total_capital"), compact(s.capitalContributedMinor), Modifier.weight(1f))
                StatCard(
                    strings("livestock"), livestockValue, Modifier.weight(1f),
                    sub = "${strings("est_livestock_value")}: ${compact(s.estimatedLivestockValueMinor)}"
                )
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
        item { SectionTitle(strings("recent_activity")) }
        val recent = data.transactions.take(10)
        if (recent.isEmpty()) {
            item { EmptyState(strings("no_activity")) }
        } else {
            items(recent) { tx ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.description.ifBlank { txTypeLabel(strings, tx.txType) }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${txTypeLabel(strings, tx.txType)} · ${Dates.format(tx.epochDay)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(moneyText(tx.amountMinor, profile), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
