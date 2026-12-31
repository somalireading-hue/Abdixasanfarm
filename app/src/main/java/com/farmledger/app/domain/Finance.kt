package com.farmledger.app.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure financial domain of FarmLedger — no Android dependencies, so every
 * rule below is unit-testable on the JVM (see FinanceCalculatorTest).
 *
 * Ledger separation (the core anti-double-counting rule):
 *  - CAPITAL_IN ............ money the owner personally put into the farm
 *  - ADDITIONAL_INVESTMENT . long-term assets / major improvements (land,
 *                            irrigation, buildings, machinery, vehicles...)
 *  - LIVESTOCK_PURCHASE .... animals bought: an ASSET purchase, never an
 *                            operating expense
 *  - OPERATING_EXPENSE ..... feed, medicine, salaries, fuel, repairs...
 *  - INCOME (detail rows) .. sales value; cash received tracked separately
 *  - LOAN_RECEIVED ......... borrowed money — cash in, NEVER income
 *  - LOAN_REPAYMENT ........ debt repaid — cash out, never an expense
 *  - OWNER_WITHDRAWAL ...... owner took money out — cash out, never an expense
 *
 * Operating profit = operating income (sales totals) - operating expenses.
 * It deliberately excludes capital, investments, livestock purchases, loans
 * and withdrawals. Estimated animal/asset values are wealth estimates and
 * are never mixed into cash or profit.
 */

enum class TxType {
    CAPITAL_IN,
    ADDITIONAL_INVESTMENT,
    LIVESTOCK_PURCHASE,
    OPERATING_EXPENSE,
    INCOME_CASH,
    LOAN_RECEIVED,
    LOAN_REPAYMENT,
    OWNER_WITHDRAWAL
}

enum class MovementType {
    PURCHASE, BIRTH, RECEIVED, TRANSFER_IN,
    SALE, DEATH, TRANSFER_OUT, GIVEN_AWAY;

    companion object {
        fun fromName(name: String): MovementType =
            values().firstOrNull { it.name == name } ?: PURCHASE

        fun isAddition(type: MovementType): Boolean =
            type == PURCHASE || type == BIRTH || type == RECEIVED || type == TRANSFER_IN

        fun isRemoval(type: MovementType): Boolean = !isAddition(type)
    }
}

data class TxSnap(
    val type: TxType,
    val amountMinor: Long,
    val epochDay: Long,
    val categoryName: String = "",
    val description: String = ""
)

data class IncomeSnap(
    val totalMinor: Long,
    val receivedMinor: Long,
    val epochDay: Long,
    val categoryName: String = "",
    val categoryKey: String = "",
    val product: String = "",
    val customer: String = "",
    val cropCycleId: Long = 0L
) {
    val outstandingMinor: Long get() = (totalMinor - receivedMinor).coerceAtLeast(0L)
}

data class MovementSnap(
    val type: MovementType,
    val quantity: Int,
    val epochDay: Long,
    val totalMinor: Long = 0L,
    val groupId: Long = 0L,
    val animalId: Long = 0L,
    val species: String = ""
) {
    val signedQuantity: Int
        get() = if (MovementType.isAddition(type)) quantity else -quantity
}

data class AnimalSnap(
    val id: Long,
    val groupId: Long = 0L,
    val species: String = "",
    val status: String = "ACTIVE", // ACTIVE, SOLD, DEAD, GIVEN_AWAY
    val currentValueMinor: Long = 0L,
    val purchasePriceMinor: Long = 0L
) {
    val isAlive: Boolean get() = status == "ACTIVE"
}

data class GroupSnap(
    val id: Long,
    val name: String = "",
    val species: String = "",
    val estimatedValuePerHeadMinor: Long = 0L
)

data class AssetSnap(
    val id: Long,
    val name: String = "",
    val category: String = "",
    val purchaseCostMinor: Long = 0L,
    val currentValueMinor: Long = 0L,
    val active: Boolean = true
)

data class LoanSnap(
    val id: Long,
    val lender: String = "",
    val principalMinor: Long = 0L,
    val repaidMinor: Long = 0L
) {
    val outstandingMinor: Long get() = (principalMinor - repaidMinor).coerceAtLeast(0L)
}

data class LedgerData(
    val openingCashMinor: Long = 0L,
    val transactions: List<TxSnap> = emptyList(),
    val incomes: List<IncomeSnap> = emptyList(),
    val movements: List<MovementSnap> = emptyList(),
    val animals: List<AnimalSnap> = emptyList(),
    val groups: List<GroupSnap> = emptyList(),
    val assets: List<AssetSnap> = emptyList(),
    val loans: List<LoanSnap> = emptyList()
)

data class MonthBucket(
    val label: String, // yyyy-MM
    val incomeMinor: Long = 0L,
    val expenseMinor: Long = 0L,
    val investmentMinor: Long = 0L
) {
    val profitMinor: Long get() = incomeMinor - expenseMinor
}

data class FinanceSummary(
    // Flows inside the selected period
    val capitalContributedMinor: Long = 0L,
    val additionalInvestmentsMinor: Long = 0L,
    val livestockPurchasesMinor: Long = 0L,
    val operatingExpensesMinor: Long = 0L,
    val operatingIncomeMinor: Long = 0L,
    val operatingProfitMinor: Long = 0L,
    val livestockSalesMinor: Long = 0L,
    val cropSalesMinor: Long = 0L,
    val milkSalesMinor: Long = 0L,
    val cashReceivedMinor: Long = 0L,
    val loansReceivedMinor: Long = 0L,
    val loanRepaymentsMinor: Long = 0L,
    val withdrawalsMinor: Long = 0L,
    val netCashFlowMinor: Long = 0L,
    // breakdowns (category display name -> minor)
    val expensesByCategory: Map<String, Long> = emptyMap(),
    val incomeByCategory: Map<String, Long> = emptyMap(),
    val investmentsByCategory: Map<String, Long> = emptyMap(),
    // Point-in-time positions (not period filtered, except herd count as-of period end)
    val cashBalanceMinor: Long = 0L,
    val livestockCount: Int = 0,
    val livestockBySpecies: Map<String, Int> = emptyMap(),
    val livestockByGroup: Map<Long, Int> = emptyMap(),
    val estimatedLivestockValueMinor: Long = 0L,
    val assetPurchaseValueMinor: Long = 0L,
    val estimatedAssetValueMinor: Long = 0L,
    val loansOutstandingMinor: Long = 0L,
    val receivablesOutstandingMinor: Long = 0L,
    val monthly: List<MonthBucket> = emptyList()
)

object LivestockCounter {
    fun signedSum(movements: List<MovementSnap>, asOfDay: Long = Long.MAX_VALUE): Int =
        movements.filter { it.epochDay <= asOfDay }.sumOf { it.signedQuantity }

    fun countForGroup(movements: List<MovementSnap>, groupId: Long, asOfDay: Long = Long.MAX_VALUE): Int =
        movements.filter { it.groupId == groupId && it.epochDay <= asOfDay }.sumOf { it.signedQuantity }

    fun countByGroup(movements: List<MovementSnap>, asOfDay: Long = Long.MAX_VALUE): Map<Long, Int> =
        movements.filter { it.epochDay <= asOfDay && it.groupId != 0L }
            .groupBy { it.groupId }
            .mapValues { (_, list) -> list.sumOf { it.signedQuantity } }

    fun countBySpecies(movements: List<MovementSnap>, asOfDay: Long = Long.MAX_VALUE): Map<String, Int> =
        movements.filter { it.epochDay <= asOfDay && it.species.isNotBlank() }
            .groupBy { it.species }
            .mapValues { (_, list) -> list.sumOf { it.signedQuantity } }
            .filterValues { it != 0 }

    /** True when removing [quantity] animals would not drive the count negative. */
    fun canRemove(movements: List<MovementSnap>, groupId: Long, quantity: Int, asOfDay: Long = Long.MAX_VALUE): Boolean {
        if (quantity <= 0) return false
        val current = if (groupId == 0L) signedSum(movements, asOfDay) else countForGroup(movements, groupId, asOfDay)
        return quantity <= current
    }
}

object FinanceCalculator {

    fun summarize(
        data: LedgerData,
        fromDay: Long? = null,
        toDay: Long? = null
    ): FinanceSummary {
        fun inPeriod(day: Long): Boolean =
            (fromDay == null || day >= fromDay) && (toDay == null || day <= toDay)

        val txs = data.transactions.filter { inPeriod(it.epochDay) }
        val incomes = data.incomes.filter { inPeriod(it.epochDay) }

        fun txSum(type: TxType): Long = txs.filter { it.type == type }.sumOf { it.amountMinor }

        val capital = txSum(TxType.CAPITAL_IN)
        val additionalInv = txSum(TxType.ADDITIONAL_INVESTMENT)
        val livestockPurchases = txSum(TxType.LIVESTOCK_PURCHASE)
        val opex = txSum(TxType.OPERATING_EXPENSE)
        val loansIn = txSum(TxType.LOAN_RECEIVED)
        val loansOut = txSum(TxType.LOAN_REPAYMENT)
        val withdrawals = txSum(TxType.OWNER_WITHDRAWAL)

        val incomeTotal = incomes.sumOf { it.totalMinor }
        val cashReceived = incomes.sumOf { it.receivedMinor }
        val livestockSales = incomes.filter { it.categoryKey == "livestock_sales" }.sumOf { it.totalMinor }
        val cropSales = incomes.filter { it.categoryKey == "crop_sales" }.sumOf { it.totalMinor }
        val milkSales = incomes.filter { it.categoryKey == "milk_sales" }.sumOf { it.totalMinor }

        // Cash balance is ALWAYS all-time: opening + every cash movement ever recorded.
        // Income contributes only cash actually received (not outstanding credit).
        val allTx = data.transactions
        fun allTxSum(type: TxType): Long = allTx.filter { it.type == type }.sumOf { it.amountMinor }
        val cashBalance = data.openingCashMinor +
            allTxSum(TxType.CAPITAL_IN) +
            data.incomes.sumOf { it.receivedMinor } +
            allTxSum(TxType.LOAN_RECEIVED) -
            allTxSum(TxType.LOAN_REPAYMENT) -
            allTxSum(TxType.OWNER_WITHDRAWAL) -
            allTxSum(TxType.ADDITIONAL_INVESTMENT) -
            allTxSum(TxType.LIVESTOCK_PURCHASE) -
            allTxSum(TxType.OPERATING_EXPENSE)

        val netCashFlow = capital + cashReceived + loansIn -
            loansOut - withdrawals - additionalInv - livestockPurchases - opex

        // Herd count as of the end of the selected period (or today for all-time).
        val asOf = toDay ?: Long.MAX_VALUE
        val aliveAnimals = data.animals.filter { it.isAlive }
        val groupCounts = LivestockCounter.countByGroup(data.movements, asOf)
        // Estimated value: alive individual animals at their current value +
        // ungrouped/group herds valued per head (animals in a group are valued
        // through the group estimate, not double counted as individuals).
        val individualValue = aliveAnimals
            .filter { it.groupId == 0L }
            .sumOf { it.currentValueMinor }
        // If a group has individually registered animals, their own current
        // values are more precise than per-head estimates, so use the larger
        // of the two for that group and never both.
        val perGroupIndividual = aliveAnimals.filter { it.groupId != 0L }
            .groupBy { it.groupId }
            .mapValues { (_, list) -> list.sumOf { it.currentValueMinor } }
        var livestockValue = individualValue
        for (g in data.groups) {
            val byHead = g.estimatedValuePerHeadMinor * (groupCounts[g.id]?.coerceAtLeast(0) ?: 0).toLong()
            val byIndividual = perGroupIndividual[g.id] ?: 0L
            livestockValue += maxOf(byHead, byIndividual)
        }
        // Groups present in movements but missing from group rows (defensive).
        val knownGroupIds = data.groups.map { it.id }.toSet()
        for ((gid, _) in groupCounts) {
            if (gid !in knownGroupIds) livestockValue += perGroupIndividual[gid] ?: 0L
        }
        val monthly = buildMonthly(data, fromDay, toDay, incomes, txs)

        return FinanceSummary(
            capitalContributedMinor = capital,
            additionalInvestmentsMinor = additionalInv,
            livestockPurchasesMinor = livestockPurchases,
            operatingExpensesMinor = opex,
            operatingIncomeMinor = incomeTotal,
            operatingProfitMinor = incomeTotal - opex,
            livestockSalesMinor = livestockSales,
            cropSalesMinor = cropSales,
            milkSalesMinor = milkSales,
            cashReceivedMinor = cashReceived,
            loansReceivedMinor = loansIn,
            loanRepaymentsMinor = loansOut,
            withdrawalsMinor = withdrawals,
            netCashFlowMinor = netCashFlow,
            expensesByCategory = txs.filter { it.type == TxType.OPERATING_EXPENSE }
                .groupBy { it.categoryName.ifBlank { "Other" } }
                .mapValues { (_, l) -> l.sumOf { it.amountMinor } },
            incomeByCategory = incomes
                .groupBy { it.categoryName.ifBlank { "Other income" } }
                .mapValues { (_, l) -> l.sumOf { it.totalMinor } },
            investmentsByCategory = txs.filter { it.type == TxType.ADDITIONAL_INVESTMENT }
                .groupBy { it.categoryName.ifBlank { "Other investments" } }
                .mapValues { (_, l) -> l.sumOf { it.amountMinor } },
            cashBalanceMinor = cashBalance,
            livestockCount = LivestockCounter.signedSum(data.movements, asOf),
            livestockBySpecies = LivestockCounter.countBySpecies(data.movements, asOf),
            livestockByGroup = groupCounts,
            estimatedLivestockValueMinor = livestockValue,
            assetPurchaseValueMinor = data.assets.sumOf { it.purchaseCostMinor },
            estimatedAssetValueMinor = data.assets.filter { it.active }.sumOf { it.currentValueMinor },
            loansOutstandingMinor = data.loans.sumOf { it.outstandingMinor },
            receivablesOutstandingMinor = data.incomes.sumOf { it.outstandingMinor },
            monthly = monthly
        )
    }

    private fun buildMonthly(
        data: LedgerData,
        fromDay: Long?,
        toDay: Long?,
        incomes: List<IncomeSnap>,
        txs: List<TxSnap>
    ): List<MonthBucket> {
        val start: YearMonth = when {
            fromDay != null -> YearMonth.from(LocalDate.ofEpochDay(fromDay))
            else -> {
                val days = (data.transactions.map { it.epochDay } + data.incomes.map { it.epochDay })
                if (days.isEmpty()) YearMonth.now()
                else YearMonth.from(LocalDate.ofEpochDay(days.minOrNull() ?: 0L))
            }
        }
        val end: YearMonth = when {
            toDay != null -> YearMonth.from(LocalDate.ofEpochDay(toDay))
            else -> {
                val days = (data.transactions.map { it.epochDay } + data.incomes.map { it.epochDay })
                if (days.isEmpty()) YearMonth.now()
                else YearMonth.from(LocalDate.ofEpochDay(days.maxOrNull() ?: 0L))
            }
        }
        if (end.isBefore(start)) return emptyList()
        val months = mutableListOf<YearMonth>()
        var cursor = start
        var guard = 0
        while (!cursor.isAfter(end) && guard < 120) {
            months.add(cursor)
            cursor = cursor.plusMonths(1)
            guard++
        }
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
        return months.map { ym ->
            fun inMonth(day: Long): Boolean = YearMonth.from(LocalDate.ofEpochDay(day)) == ym
            MonthBucket(
                label = ym.format(fmt),
                incomeMinor = incomes.filter { inMonth(it.epochDay) }.sumOf { it.totalMinor },
                expenseMinor = txs.filter { it.type == TxType.OPERATING_EXPENSE && inMonth(it.epochDay) }
                    .sumOf { it.amountMinor },
                investmentMinor = txs.filter {
                    (it.type == TxType.ADDITIONAL_INVESTMENT || it.type == TxType.LIVESTOCK_PURCHASE) && inMonth(it.epochDay)
                }.sumOf { it.amountMinor }
            )
        }
    }

    /** Profit/loss for one crop cycle from its own expenses and sales. */
    fun cropProfit(expensesMinor: Long, incomeMinor: Long): Long = incomeMinor - expensesMinor
}

data class CropSummary(
    val expensesMinor: Long,
    val incomeMinor: Long,
    val profitMinor: Long,
    val harvestByUnit: Map<String, Double>
)

object Csv {
    fun escape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuote) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    fun build(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append(headers.joinToString(",") { escape(it) }).append("\n")
        for (row in rows) {
            sb.append(row.joinToString(",") { escape(it) }).append("\n")
        }
        return sb.toString()
    }
}

/**
 * Monthly salary owed calculation.
 *
 * A month is "due" on its last day. Due months run from the worker's start
 * month up to (and including) the leaving month, and only once the month-end
 * has been reached. Each due month's amount is the salary rate in effect on
 * that month's last day, so earlier months keep their old rate after a raise.
 * Payments may be made in parts for a month; what is owed for a month is
 * rate - paid (never below zero). Unpaid salary is NOT a transaction: it does
 * not reduce cash or profit until a payment is recorded.
 */
object SalaryCalculator {

    data class RatePoint(val effectiveEpochDay: Long, val amountMinor: Long)

    data class MonthOwed(
        val monthKey: String, // yyyy-MM
        val rateMinor: Long,
        val paidMinor: Long
    ) {
        val owedMinor: Long get() = maxOf(0L, rateMinor - paidMinor)
        val fullyPaid: Boolean get() = paidMinor >= rateMinor
        val hasPayment: Boolean get() = paidMinor > 0L
    }

    fun monthKeyOf(epochDay: Long): String =
        YearMonth.from(LocalDate.ofEpochDay(epochDay)).format(DateTimeFormatter.ofPattern("yyyy-MM", Locale.US))

    fun monthEndEpochDay(monthKey: String): Long =
        YearMonth.parse(monthKey, DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)).atEndOfMonth().toEpochDay()

    /** Month keys that are due: every month from the start month whose last
     *  day has been reached, stopping at the leaving month (leftEpochDay = 0
     *  means still employed). */
    fun dueMonthKeys(startEpochDay: Long, leftEpochDay: Long, todayEpochDay: Long): List<String> {
        if (startEpochDay <= 0L || todayEpochDay <= 0L) return emptyList()
        val startMonth = YearMonth.from(LocalDate.ofEpochDay(startEpochDay))
        val leftMonth = if (leftEpochDay > 0L) YearMonth.from(LocalDate.ofEpochDay(leftEpochDay)) else null
        val out = ArrayList<String>()
        var m = startMonth
        while (true) {
            val end = m.atEndOfMonth().toEpochDay()
            if (end > todayEpochDay) break
            if (leftMonth != null && m.isAfter(leftMonth)) break
            out.add(m.format(DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)))
            m = m.plusMonths(1)
        }
        return out
    }

    /** Salary rate for a month = latest rate effective on or before its last day. */
    fun rateForMonth(monthKey: String, rates: List<RatePoint>, fallbackMinor: Long): Long {
        val end = monthEndEpochDay(monthKey)
        return rates.filter { it.effectiveEpochDay <= end }
            .maxByOrNull { it.effectiveEpochDay }?.amountMinor ?: fallbackMinor
    }

    /** Full statement of due months for one worker.
     *  payments = (monthKey being paid for -> amountMinor), part payments included. */
    fun statement(
        startEpochDay: Long,
        leftEpochDay: Long,
        fallbackMonthlyMinor: Long,
        rates: List<RatePoint>,
        payments: List<Pair<String, Long>>,
        todayEpochDay: Long
    ): List<MonthOwed> {
        val paidByMonth = payments.groupBy({ it.first }, { it.second }).mapValues { (_, v) -> v.sum() }
        return dueMonthKeys(startEpochDay, leftEpochDay, todayEpochDay).map { mk ->
            MonthOwed(
                monthKey = mk,
                rateMinor = rateForMonth(mk, rates, fallbackMonthlyMinor),
                paidMinor = paidByMonth[mk] ?: 0L
            )
        }
    }

    fun totalOwed(rows: List<MonthOwed>): Long = rows.sumOf { it.owedMinor }

    fun oldestUnpaid(rows: List<MonthOwed>): MonthOwed? = rows.firstOrNull { it.owedMinor > 0L }
}

object Dates {
    private val displayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    fun format(epochDay: Long): String =
        if (epochDay == 0L) "" else LocalDate.ofEpochDay(epochDay).format(displayFmt)

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    fun monthKey(epochDay: Long): String =
        YearMonth.from(LocalDate.ofEpochDay(epochDay)).format(DateTimeFormatter.ofPattern("yyyy-MM", Locale.US))

    fun parse(text: String): Long? = try {
        LocalDate.parse(text.trim(), displayFmt).toEpochDay()
    } catch (e: Exception) {
        null
    }

    /** Inclusive [from, to] epoch days for a preset range key. */
    fun presetRange(key: String, today: LocalDate = LocalDate.now()): Pair<Long?, Long?> {
        val t = today.toEpochDay()
        return when (key) {
            "today" -> t to t
            "week" -> {
                val dow = today.dayOfWeek.value // Mon=1..Sun=7
                (t - (dow - 1)) to t
            }
            "month" -> today.withDayOfMonth(1).toEpochDay() to t
            "year" -> today.withDayOfYear(1).toEpochDay() to t
            else -> null to null // all
        }
    }
}
