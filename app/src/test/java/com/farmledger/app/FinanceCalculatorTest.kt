package com.farmledger.app

import com.farmledger.app.domain.Csv
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.FinanceCalculator
import com.farmledger.app.domain.IncomeSnap
import com.farmledger.app.domain.LivestockCounter
import com.farmledger.app.domain.LoanSnap
import com.farmledger.app.domain.Money
import com.farmledger.app.domain.MovementSnap
import com.farmledger.app.domain.MovementType
import com.farmledger.app.domain.TxSnap
import com.farmledger.app.domain.SalaryCalculator
import com.farmledger.app.domain.TxType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCalculatorTest {

    private val day = Dates.todayEpochDay() - 10
    private val day2 = Dates.todayEpochDay() - 2

    private fun scenarioLedger(): com.farmledger.app.domain.LedgerData {
        val purchaseMovement = MovementSnap(
            type = MovementType.PURCHASE, quantity = 20, epochDay = day,
            totalMinor = 100_000L, groupId = 1L, species = "Goat"
        )
        return com.farmledger.app.domain.LedgerData(
            openingCashMinor = 0L,
            transactions = listOf(
                TxSnap(TxType.CAPITAL_IN, 1_000_000L, day, "", "Initial farm capital"), // $10,000
                TxSnap(TxType.ADDITIONAL_INVESTMENT, 200_000L, day, "Irrigation systems"), // $2,000
                TxSnap(TxType.ADDITIONAL_INVESTMENT, 100_000L, day, "Fencing"), // $1,000
                TxSnap(TxType.LIVESTOCK_PURCHASE, 100_000L, day, "", "20 goats"), // $1,000 assets
                TxSnap(TxType.OPERATING_EXPENSE, 20_000L, day2, "Livestock feed"), // $200
                TxSnap(TxType.OPERATING_EXPENSE, 5_000L, day2, "Veterinary services") // $50
            ),
            incomes = listOf(
                IncomeSnap(
                    totalMinor = 40_000L, receivedMinor = 40_000L, epochDay = day2,
                    categoryName = "Livestock sales", categoryKey = "livestock_sales", product = "Goat sale"
                )
            ),
            movements = listOf(
                purchaseMovement,
                MovementSnap(MovementType.SALE, 5, day2, 40_000L, 1L, 0L, "Goat")
            ),
            groups = listOf(
                com.farmledger.app.domain.GroupSnap(1L, "Goat group", "Goat", 5_000L)
            )
        )
    }

    @Test
    fun scenario1_investmentTotals() {
        val s = FinanceCalculator.summarize(scenarioLedger())
        assertEquals(1_000_000L, s.capitalContributedMinor)
        assertEquals(300_000L, s.additionalInvestmentsMinor)
        assertEquals(200_000L, s.investmentsByCategory["Irrigation systems"])
        assertEquals(100_000L, s.investmentsByCategory["Fencing"])
    }

    @Test
    fun scenario2_livestockPurchaseIsAssetNotExpense() {
        val s = FinanceCalculator.summarize(scenarioLedger())
        assertEquals(100_000L, s.livestockPurchasesMinor)
        // The $1,000 goat purchase must NOT be in operating expenses.
        assertEquals(25_000L, s.operatingExpensesMinor)
        assertEquals(20, LivestockCounter.countForGroup(scenarioLedger().movements, 1L, day))
    }

    @Test
    fun scenario3_operatingExpensesTotal250() {
        val s = FinanceCalculator.summarize(scenarioLedger())
        assertEquals(25_000L, s.operatingExpensesMinor)
        assertEquals(20_000L, s.expensesByCategory["Livestock feed"])
        assertEquals(5_000L, s.expensesByCategory["Veterinary services"])
    }

    @Test
    fun scenario4_saleReducesCountKeepsPurchaseHistory() {
        val ledger = scenarioLedger()
        val s = FinanceCalculator.summarize(ledger)
        assertEquals(15, s.livestockCount)
        assertEquals(40_000L, s.livestockSalesMinor)
        assertEquals(40_000L, s.operatingIncomeMinor)
        // Original purchase record is untouched.
        val purchase = ledger.movements.first { it.type == MovementType.PURCHASE }
        assertEquals(20, purchase.quantity)
        assertEquals(100_000L, purchase.totalMinor)
    }

    @Test
    fun scenario5_profitAndCashAreSeparateAndCorrect() {
        val s = FinanceCalculator.summarize(scenarioLedger())
        // Operating profit = 400 income - 250 expenses = 150 (investments/livestock buys excluded)
        assertEquals(15_000L, s.operatingProfitMinor)
        // Cash = 10,000 - 3,000 investments - 1,000 livestock - 250 expenses + 400 received = 6,150
        assertEquals(615_000L, s.cashBalanceMinor)
        // Estimated herd value: 15 goats x $50 = $750 (wealth estimate, not cash/profit)
        assertEquals(75_000L, s.estimatedLivestockValueMinor)
    }

    @Test
    fun loansAreNotIncomeAndWithdrawalsAreNotExpenses() {
        val base = scenarioLedger()
        val withLoan = base.copy(
            transactions = base.transactions + listOf(
                TxSnap(TxType.LOAN_RECEIVED, 500_000L, day2),
                TxSnap(TxType.OWNER_WITHDRAWAL, 20_000L, day2)
            ),
            loans = listOf(LoanSnap(1L, "Bank", 500_000L, 100_000L))
        )
        val s = FinanceCalculator.summarize(withLoan)
        assertEquals(40_000L, s.operatingIncomeMinor) // loan did not become income
        assertEquals(25_000L, s.operatingExpensesMinor) // withdrawal did not become expense
        assertEquals(500_000L, s.loansReceivedMinor)
        assertEquals(400_000L, s.loansOutstandingMinor)
        assertEquals(615_000L + 500_000L - 20_000L, s.cashBalanceMinor)
    }

    @Test
    fun periodFilterAppliesToFlowsButCashStaysAllTime() {
        val s = FinanceCalculator.summarize(scenarioLedger(), fromDay = day, toDay = day)
        // Only day's flows: capital + investments + livestock purchase. Expenses/income were day2.
        assertEquals(1_000_000L, s.capitalContributedMinor)
        assertEquals(0L, s.operatingExpensesMinor)
        assertEquals(0L, s.operatingIncomeMinor)
        // Cash balance is an all-time position, unchanged by the filter.
        assertEquals(615_000L, s.cashBalanceMinor)
        // Herd as of period end (day): 20 purchased, sale on day2 not yet counted.
        assertEquals(20, s.livestockCount)
    }

    @Test
    fun cannotRemoveMoreAnimalsThanAvailable() {
        val movements = scenarioLedger().movements
        assertTrue(LivestockCounter.canRemove(movements, 1L, 15))
        assertFalse(LivestockCounter.canRemove(movements, 1L, 16))
        assertFalse(LivestockCounter.canRemove(movements, 1L, 0))
    }

    @Test
    fun outstandingReceivableIsTotalMinusReceived() {
        val ledger = scenarioLedger().copy(
            incomes = listOf(
                IncomeSnap(40_000L, 25_000L, day2, "Livestock sales", "livestock_sales")
            )
        )
        val s = FinanceCalculator.summarize(ledger)
        assertEquals(15_000L, s.receivablesOutstandingMinor)
        assertEquals(40_000L, s.operatingIncomeMinor) // sales value
        // Cash uses received only: 6150 - 400 + 250 = 6000 dollars
        assertEquals(600_000L, s.cashBalanceMinor)
    }

    @Test
    fun moneyParsingAndFormatting() {
        assertEquals(125_050L, Money.parseToMinor("1,250.50"))
        assertEquals(100_000L, Money.parseToMinor("$1000"))
        assertEquals(5_000L, Money.parseToMinor("50"))
        assertEquals(null, Money.parseToMinor("abc"))
        assertEquals(null, Money.parseToMinor("-5"))
        assertEquals("$ 1,234.50", Money.format(123_450L, "$", "USD"))
        assertTrue(Money.format(123_450L, "SlSh", "SLSH").startsWith("SlSh"))
        assertEquals("1234.50", Money.minorToPlain(123_450L))
        // Redesigned compact display: whole amounts without decimals, no space before $.
        assertEquals("$6,150", Money.formatCompact(615_000L, "$", "USD"))
        assertEquals("$1,234.50", Money.formatCompact(123_450L, "$", "USD"))
        assertEquals("-$150", Money.formatCompact(-15_000L, "$", "USD"))
        assertEquals("SlSh 1,200", Money.formatCompact(120_000L, "SlSh", "SLSH"))
    }

    @Test
    fun csvEscaping() {
        assertEquals("\"a,b\"", Csv.escape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", Csv.escape("say \"hi\""))
        val csv = Csv.build(listOf("A", "B"), listOf(listOf("1", "x,y")))
        assertTrue(csv.contains("1,\"x,y\""))
    }

    @Test
    fun datePresets() {
        val (from, to) = Dates.presetRange("all")
        assertEquals(null, from); assertEquals(null, to)
        val today = Dates.todayEpochDay()
        val (tf, tt) = Dates.presetRange("today")
        assertEquals(today, tf); assertEquals(today, tt)
    }

    @Test
    fun salaryOwedJackExample() {
        // Jack: $50/month from 2026-08-01, no payments, evaluated 2026-12-31
        // -> Aug, Sep, Oct, Nov, Dec are due (a month is due on its last day) = $250.
        val start = LocalDate.of(2026, 8, 1).toEpochDay()
        val today = LocalDate.of(2026, 12, 31).toEpochDay()
        val rows = SalaryCalculator.statement(
            startEpochDay = start, leftEpochDay = 0L, fallbackMonthlyMinor = 5_000L,
            rates = listOf(SalaryCalculator.RatePoint(start, 5_000L)),
            payments = emptyList(), todayEpochDay = today
        )
        assertEquals(listOf("2026-08", "2026-09", "2026-10", "2026-11", "2026-12"), rows.map { it.monthKey })
        assertEquals(25_000L, SalaryCalculator.totalOwed(rows))
        assertEquals("2026-08", SalaryCalculator.oldestUnpaid(rows)?.monthKey)
    }

    @Test
    fun salaryOwedPartPaymentsAndRateChange() {
        val start = LocalDate.of(2026, 8, 1).toEpochDay()
        val today = LocalDate.of(2026, 12, 31).toEpochDay()
        val rates = listOf(
            SalaryCalculator.RatePoint(start, 5_000L),
            SalaryCalculator.RatePoint(LocalDate.of(2026, 11, 1).toEpochDay(), 8_000L)
        )
        val rows = SalaryCalculator.statement(
            startEpochDay = start, leftEpochDay = 0L, fallbackMonthlyMinor = 8_000L,
            rates = rates,
            payments = listOf("2026-08" to 3_000L), // part payment
            todayEpochDay = today
        )
        // Old months keep the old $50 rate; Nov/Dec use the new $80 rate.
        assertEquals(5_000L, rows[0].rateMinor)
        assertEquals(2_000L, rows[0].owedMinor)
        assertEquals(5_000L, rows[2].rateMinor) // Oct still old rate
        assertEquals(8_000L, rows[3].rateMinor) // Nov new rate
        assertEquals(2_000L + 5_000L + 5_000L + 8_000L + 8_000L, SalaryCalculator.totalOwed(rows))
    }

    @Test
    fun salaryOwedStopsAtLeavingDateAndNotYetDue() {
        val start = LocalDate.of(2026, 8, 1).toEpochDay()
        val left = LocalDate.of(2026, 10, 15).toEpochDay()
        val today = LocalDate.of(2026, 12, 31).toEpochDay()
        val rows = SalaryCalculator.statement(
            startEpochDay = start, leftEpochDay = left, fallbackMonthlyMinor = 5_000L,
            rates = emptyList(), payments = emptyList(), todayEpochDay = today
        )
        assertEquals(listOf("2026-08", "2026-09", "2026-10"), rows.map { it.monthKey })
        // Current month is not due until its last day.
        val midDec = LocalDate.of(2026, 12, 15).toEpochDay()
        val rows2 = SalaryCalculator.statement(
            startEpochDay = start, leftEpochDay = 0L, fallbackMonthlyMinor = 5_000L,
            rates = emptyList(), payments = emptyList(), todayEpochDay = midDec
        )
        assertEquals(listOf("2026-08", "2026-09", "2026-10", "2026-11"), rows2.map { it.monthKey })
    }
}
