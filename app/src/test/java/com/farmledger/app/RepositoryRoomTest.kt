package com.farmledger.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.farmledger.app.data.FarmDatabase
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.data.FeedRecordEntity
import com.farmledger.app.data.HealthRecordEntity
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.FinanceCalculator
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Scenario 6 covered at the database layer: records saved to the real Room
 * SQLite database survive reloads, quantities stay consistent, overselling
 * is rejected, and deleting a sale restores the herd without touching the
 * original purchase history. (Offline behaviour is inherent: the app has no
 * INTERNET permission and no network code paths.)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepositoryRoomTest {

    private lateinit var db: FarmDatabase
    private lateinit var repo: FarmRepository
    private val today = Dates.todayEpochDay()

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FarmDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = FarmRepository(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun fullFarmScenario() = runBlocking {
        // Capital + investments (Scenario 1 at DB level)
        repo.addStandaloneTx(com.farmledger.app.domain.TxType.CAPITAL_IN, 1_000_000L, today, "Initial capital")
        repo.addInvestment("Irrigation", 0L, "Irrigation systems", 200_000L, today, "", "Supplier", "Cash", "", "", true, "Irrigation system", "Irrigation systems")
        repo.addInvestment("Fencing", 0L, "Fencing", 100_000L, today, "", "Supplier", "Cash", "", "", false, "", "")

        // Scenario 2: buy 20 goats for $1,000
        val groupId = repo.createGroup("Goats", "Goat", "", "Home farm", 20, 100_000L, today, "Seller", 0L, "")
        assertEquals(20, repo.currentCount(groupId))

        // Scenario 3: feed $200 + veterinary $50 = $250 operating expenses
        repo.addFeed(FeedRecordEntity(groupId = groupId, feedType = "Hay", quantity = 10.0, unit = "bags", costMinor = 20_000L, epochDay = today))
        repo.addHealth(
            HealthRecordEntity(groupId = groupId, type = "VACCINATION", epochDay = today, description = "Vaccination", costMinor = 5_000L),
            createExpense = true
        )

        var data = repo.loadAll()
        var summary = FinanceCalculator.summarize(repo.toLedger(data))
        assertEquals(1_000_000L, summary.capitalContributedMinor)
        assertEquals(300_000L, summary.additionalInvestmentsMinor)
        assertEquals(100_000L, summary.livestockPurchasesMinor)
        assertEquals(25_000L, summary.operatingExpensesMinor)
        assertEquals(1, data.assets.size) // irrigation asset created once, not double counted as expense

        // Scenario 4: sell 5 goats for $400
        repo.sellLivestock(groupId, 0L, 5, today, 8_000L, 40_000L, 40_000L, "Buyer", "Cash", "", "Goat sale")
        assertEquals(15, repo.currentCount(groupId))

        data = repo.loadAll()
        summary = FinanceCalculator.summarize(repo.toLedger(data))
        assertEquals(15, summary.livestockCount)
        assertEquals(40_000L, summary.operatingIncomeMinor)
        assertEquals(15_000L, summary.operatingProfitMinor)
        assertEquals(615_000L, summary.cashBalanceMinor)
        // Purchase history untouched
        val purchase = data.movements.first { it.type == "PURCHASE" }
        assertEquals(20, purchase.quantity)
        assertEquals(100_000L, purchase.totalMinor)

        // Overselling must be rejected
        var rejected = false
        try {
            repo.sellLivestock(groupId, 0L, 99, today, 8_000L, 792_000L, 792_000L, "Buyer", "Cash", "", "Too many")
        } catch (e: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
        assertEquals(15, repo.currentCount(groupId))

        // Deleting the sale restores the herd and removes its income, purchase stays.
        val sale = repo.loadAll().movements.first { it.type == "SALE" }
        repo.deleteMovement(sale.id)
        assertEquals(20, repo.currentCount(groupId))
        val after = repo.loadAll()
        assertTrue(after.movements.any { it.type == "PURCHASE" && it.quantity == 20 })
        assertTrue(after.incomes.none { it.categoryKey == "livestock_sales" })
    }

    @Test
    fun birthsDeathsAndTransfersKeepCountsConsistent() = runBlocking {
        val g1 = repo.createGroup("Goats A", "Goat", "", "", 10, 50_000L, today, "", 0L, "")
        val g2 = repo.createGroup("Goats B", "Goat", "", "", 0, 0L, today, "", 0L, "")
        repo.recordMovement(g1, 0L, com.farmledger.app.domain.MovementType.BIRTH, 3, today, 0L, "", "")
        repo.recordMovement(g1, 0L, com.farmledger.app.domain.MovementType.DEATH, 1, today, 0L, "", "")
        assertEquals(12, repo.currentCount(g1))
        repo.recordTransfer(g1, g2, 0L, 2, today, "")
        assertEquals(10, repo.currentCount(g1))
        assertEquals(2, repo.currentCount(g2))
        assertEquals(12, repo.currentCount(0L))
    }

    @Test
    fun workersMonthlySalaryFlow() = runBlocking {
        // Add a worker paid $500/month
        val workerId = repo.addWorker(
            com.farmledger.app.data.WorkerEntity(
                name = "Amina Ali", role = "Farm hand", phone = "063-000000",
                monthlySalaryMinor = 50_000L, startEpochDay = today, status = "ACTIVE", notes = ""
            )
        )

        // Pay December salary -> becomes one operating expense (Workers' salaries)
        repo.recordSalaryPayment(workerId, 50_000L, today, "2026-12", "Cash", "December salary")
        var data = repo.loadAll()
        var summary = FinanceCalculator.summarize(repo.toLedger(data))
        assertEquals(50_000L, summary.operatingExpensesMinor)
        assertEquals(50_000L, summary.expensesByCategory["Workers' salaries"])
        assertEquals(-50_000L, summary.cashBalanceMinor)
        assertTrue(repo.salaryPaidForMonth(workerId, "2026-12"))
        assertEquals(1, data.workers.size)
        assertEquals(1, data.salaryPayments.size)

        // Paying the same month twice is rejected; a different month works
        var rejected = false
        try {
            repo.recordSalaryPayment(workerId, 50_000L, today, "2026-12", "Cash", "Duplicate")
        } catch (e: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
        repo.recordSalaryPayment(workerId, 50_000L, today, "2027-01", "Mobile money", "January salary")

        data = repo.loadAll()
        summary = FinanceCalculator.summarize(repo.toLedger(data))
        assertEquals(100_000L, summary.operatingExpensesMinor)

        // Deleting a salary payment removes its expense/tx exactly once
        val jan = data.salaryPayments.first { it.monthKey == "2027-01" }
        repo.deleteSalaryPayment(jan.id)
        data = repo.loadAll()
        summary = FinanceCalculator.summarize(repo.toLedger(data))
        assertEquals(50_000L, summary.operatingExpensesMinor)
        assertTrue(!repo.salaryPaidForMonth(workerId, "2027-01"))

        // Deleting the worker removes remaining salary records cleanly
        repo.deleteWorker(workerId)
        data = repo.loadAll()
        assertTrue(data.workers.isEmpty())
        assertTrue(data.salaryPayments.isEmpty())
        assertTrue(data.expenses.isEmpty())
    }
}
