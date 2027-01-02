package com.farmledger.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.farmledger.app.data.FarmDatabase
import com.farmledger.app.data.FarmRepository
import com.farmledger.app.data.FeedRecordEntity
import com.farmledger.app.data.InventoryItemEntity
import com.farmledger.app.data.InventoryMovementEntity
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
import java.io.ByteArrayOutputStream
import java.io.File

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
        val startDay = java.time.LocalDate.of(2026, 8, 1).toEpochDay()
        val evaluationDay = java.time.LocalDate.of(2026, 12, 31).toEpochDay()
        // Jack: $50/month from 2026-08-01
        val workerId = repo.addWorker(
            com.farmledger.app.data.WorkerEntity(
                name = "Jack", role = "Farm hand", phone = "063-000000",
                monthlySalaryMinor = 5_000L, startEpochDay = startDay, status = "ACTIVE", notes = ""
            )
        )
        var data = repo.loadAll()
        val jack = data.workers.first()

        // On 2026-12-31 five months are due (Aug-Dec) = $250 owed; unpaid salary
        // is not a transaction, so cash/profit are untouched.
        var rows = repo.salaryStatement(jack, evaluationDay)
        assertEquals(25_000L, com.farmledger.app.domain.SalaryCalculator.totalOwed(rows))
        assertEquals(5, rows.size)
        var summary = FinanceCalculator.summarize(repo.toLedger(data))
        assertEquals(0L, summary.cashBalanceMinor)

        // Part payment: $30 towards August -> $20 still owed for August, cash -$30 only.
        repo.recordSalaryPayment(workerId, 3_000L, evaluationDay, "2026-08", "Cash", "Part payment")
        data = repo.loadAll()
        rows = repo.salaryStatement(jack, evaluationDay)
        assertEquals(2_000L, rows.first { it.monthKey == "2026-08" }.owedMinor)
        assertEquals(22_000L, com.farmledger.app.domain.SalaryCalculator.totalOwed(rows))
        summary = FinanceCalculator.summarize(repo.toLedger(data))
        assertEquals(-3_000L, summary.cashBalanceMinor)
        assertEquals(3_000L, summary.expensesByCategory["Workers' salaries"])

        // Completing the month works; overpaying the month is rejected.
        repo.recordSalaryPayment(workerId, 2_000L, evaluationDay, "2026-08", "Cash", "Balance")
        var rejected = false
        try {
            repo.recordSalaryPayment(workerId, 100L, evaluationDay, "2026-08", "Cash", "Extra")
        } catch (e: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)

        // Raise salary to $80: old unpaid months keep the old $50 rate.
        repo.updateWorker(jack.copy(monthlySalaryMinor = 8_000L), salaryEffectiveEpochDay = evaluationDay)
        data = repo.loadAll()
        val jackNow = data.workers.first()
        rows = repo.salaryStatement(jackNow, evaluationDay)
        assertEquals(5_000L, rows.first { it.monthKey == "2026-09" }.rateMinor)
        assertEquals(0L, rows.first { it.monthKey == "2026-08" }.owedMinor)

        // Leaving date stops new due months (Oct is the last due month).
        repo.updateWorker(jackNow.copy(status = "LEFT", leftEpochDay = java.time.LocalDate.of(2026, 10, 15).toEpochDay()))
        data = repo.loadAll()
        rows = repo.salaryStatement(data.workers.first(), evaluationDay)
        assertEquals(listOf("2026-08", "2026-09", "2026-10"), rows.map { it.monthKey })

        // Deleting a payment removes its expense/tx exactly once (August reopens).
        val augPart = data.salaryPayments.first { it.amountMinor == 3_000L }
        repo.deleteSalaryPayment(augPart.id)
        data = repo.loadAll()
        summary = FinanceCalculator.summarize(repo.toLedger(data))
        assertEquals(2_000L, summary.operatingExpensesMinor)

        // Deleting the worker removes payments, rates and linked rows cleanly.
        repo.deleteWorker(workerId)
        data = repo.loadAll()
        assertTrue(data.workers.isEmpty())
        assertTrue(data.salaryPayments.isEmpty())
        assertTrue(data.salaryRates.isEmpty())
        assertTrue(data.expenses.isEmpty())
    }

    @Test
    fun seedWorkersAndRates() = runBlocking {
        assertTrue(repo.seedInitialFarmDataIfNeeded())
        assertTrue(!repo.seedInitialFarmDataIfNeeded()) // one-time only
        val data = repo.loadAll()
        assertEquals(4, data.workers.size)
        assertEquals(4, data.salaryRates.size)
        assertTrue(data.workers.any { it.phone == "0634539291" && it.monthlySalaryMinor == 20_000L })
        assertTrue(data.workers.count { it.monthlySalaryMinor == 10_000L } == 3)
    }

    @Test
    fun seedMoneyRecords() = runBlocking {
        assertTrue(repo.seedInitialFarmDataIfNeeded())
        val data = repo.loadAll()
        assertEquals(304_400L, data.investments.sumOf { it.amountMinor })
        assertEquals(99_100L, data.expenses.sumOf { it.amountMinor })
        assertEquals(1, data.loans.size)
        assertEquals(132_400L, data.loans.first().principalMinor)
    }

    @Test
    fun seedCashLoansAndOwed() = runBlocking {
        assertTrue(repo.seedInitialFarmDataIfNeeded())
        val data = repo.loadAll()
        val evalDay = java.time.LocalDate.of(2026, 12, 31).toEpochDay()
        val summary = FinanceCalculator.summarize(repo.toLedger(data), null, evalDay)
        assertEquals(-271_100L, summary.cashBalanceMinor)
        assertEquals(132_400L, summary.loansOutstandingMinor)
        assertEquals(99_100L, summary.operatingExpensesMinor)
        val totalOwed = data.workers.sumOf { w ->
            com.farmledger.app.domain.SalaryCalculator.totalOwed(repo.salaryStatement(w, evalDay))
        }
        assertEquals(50_000L, totalOwed)
    }

    @Test
    fun inventoryItemLifecycle() = runBlocking {
        // Consumable: 50 kg fertilizer bought at $2.00/kg opening stock.
        val fertId = repo.addInventoryItem(
            InventoryItemEntity(name = "Fertilizer", kind = "CONSUMABLE", unit = "kg", unitCostMinor = 200L, lowStockThreshold = 10.0),
            openingQuantity = 50.0, epochDay = today
        )
        var data = repo.loadAll()
        var fert = data.inventoryItems.single { it.id == fertId }
        assertEquals(50.0, fert.quantity, 0.001)
        assertEquals(1, data.inventoryMovements.count { it.itemId == fertId && it.type == "IN" })

        // Use 12.5 kg -> 37.5 left, no money transaction created.
        val txBefore = data.transactions.size
        repo.addInventoryMovement(
            InventoryMovementEntity(itemId = fertId, type = "OUT", quantity = 12.5, epochDay = today)
        )
        // Add 10 kg more at $2.50/kg -> 47.5 left, last unit cost updates.
        repo.addInventoryMovement(
            InventoryMovementEntity(itemId = fertId, type = "IN", quantity = 10.0, unitCostMinor = 250L, epochDay = today)
        )
        data = repo.loadAll()
        fert = data.inventoryItems.single { it.id == fertId }
        assertEquals(47.5, fert.quantity, 0.001)
        assertEquals(250L, fert.unitCostMinor)
        assertEquals(txBefore, data.transactions.size)

        // Stocktake: recount says 40 kg -> ADJUST -7.5 recorded, quantity 40.
        repo.updateInventoryItem(fert.copy(name = "Fertilizer NPK"), newQuantity = 40.0, epochDay = today)
        data = repo.loadAll()
        fert = data.inventoryItems.single { it.id == fertId }
        assertEquals("Fertilizer NPK", fert.name)
        assertEquals(40.0, fert.quantity, 0.001)
        val adjust = data.inventoryMovements.single { it.itemId == fertId && it.type == "ADJUST" }
        assertEquals(-7.5, adjust.quantity, 0.001)

        // Durable tool: 3 shovels.
        val shovelId = repo.addInventoryItem(
            InventoryItemEntity(name = "Shovel", kind = "DURABLE", unit = "piece", unitCostMinor = 1500L),
            openingQuantity = 3.0, epochDay = today
        )
        // Deleting an item removes its movements too.
        repo.deleteInventoryItem(shovelId)
        data = repo.loadAll()
        assertTrue(data.inventoryItems.none { it.id == shovelId })
        assertTrue(data.inventoryMovements.none { it.itemId == shovelId })
        assertEquals(1, data.inventoryItems.size)
    }

    @Test
    fun updateInvestmentAssetToggle() = runBlocking {
        val invId = repo.addInvestment("Borehole pump", 0L, "Equipment", 500_000L, today, "", "Shop", "Cash", "", "", false, "", "")
        var data = repo.loadAll()
        var inv = data.investments.single { it.id == invId }
        assertEquals(0L, inv.assetId)

        // Switch "also add as farm asset" ON while editing -> asset created + linked.
        repo.updateInvestment(
            inv.copy(name = "Borehole pump v2", amountMinor = 550_000L),
            createsAsset = true, assetName = "Borehole pump v2", assetCategory = "Equipment"
        )
        data = repo.loadAll()
        inv = data.investments.single { it.id == invId }
        assertTrue(inv.createsAsset)
        assertTrue(inv.assetId > 0)
        var asset = data.assets.single { it.id == inv.assetId }
        assertEquals(550_000L, asset.purchaseCostMinor)
        assertEquals(invId, asset.investmentId)

        // Edit again while ON with a new amount -> same asset updated, no duplicate.
        repo.updateInvestment(
            inv.copy(amountMinor = 600_000L),
            createsAsset = true, assetName = "Borehole pump v2", assetCategory = "Equipment"
        )
        data = repo.loadAll()
        assertEquals(1, data.assets.count { it.investmentId == invId })
        asset = data.assets.single { it.id == inv.assetId }
        assertEquals(600_000L, asset.purchaseCostMinor)

        // Switch OFF -> linked asset deleted, flags cleared.
        repo.updateInvestment(inv, createsAsset = false, assetName = "", assetCategory = "")
        data = repo.loadAll()
        inv = data.investments.single { it.id == invId }
        assertTrue(!inv.createsAsset)
        assertEquals(0L, inv.assetId)
        assertEquals(0, data.assets.count { it.investmentId == invId })
    }

    @Test
    fun seedBatch2AddsDecemberExpensesOnce() = runBlocking {
        assertTrue(repo.seedDecember2026Batch2IfNeeded())
        var data = repo.loadAll()
        // 7 tractor + 3 farm expenses = $669 total added.
        assertEquals(10, data.expenses.size)
        assertEquals(66_900L, data.expenses.sumOf { it.amountMinor })
        // The worksheet $960 engine-parts line must NOT be duplicated here:
        // it is the Aadan purchase already seeded in batch 1.
        assertEquals(0, data.expenses.count { it.amountMinor == 96_000L })
        val evalDay = java.time.LocalDate.of(2026, 12, 31).toEpochDay()
        val summary = FinanceCalculator.summarize(repo.toLedger(data), null, evalDay)
        assertEquals(-66_900L, summary.cashBalanceMinor)
        assertEquals(66_900L, summary.operatingExpensesMinor)
        // Idempotent: a second run adds nothing.
        assertTrue(!repo.seedDecember2026Batch2IfNeeded())
        data = repo.loadAll()
        assertEquals(10, data.expenses.size)
    }

    @Test
    fun invoiceIdsArePermanentPerYearAndNeverReused() = runBlocking {
        fun day(y: Int, m: Int, d: Int) = java.time.LocalDate.of(y, m, d).toEpochDay()
        suspend fun addSale(d: Long) = repo.addIncome(
            categoryId = 0L, product = "Goats", quantity = 1.0, unit = "animals", unitPriceMinor = 0L,
            totalMinor = 10_000L, amountReceivedMinor = 5_000L, epochDay = d,
            customer = "Asha", paymentMethod = "Cash", receiptPath = "", notes = ""
        )
        val a = addSale(day(2026, 12, 1))
        val b = addSale(day(2026, 12, 2))
        val c = addSale(day(2027, 1, 2))
        var data = repo.loadAll()
        val byId = data.incomes.associateBy { it.id }
        assertEquals("AHT-2026-0001", byId[a]?.invoiceId)
        assertEquals("AHT-2026-0002", byId[b]?.invoiceId)
        assertEquals("AHT-2027-0001", byId[c]?.invoiceId)

        // Deleting an invoice must never free its number for reuse.
        repo.deleteIncome(a)
        val d = addSale(day(2026, 12, 3))
        data = repo.loadAll()
        assertEquals("AHT-2026-0003", data.incomes.first { it.id == d }.invoiceId)

        // Editing the date (even into another year) keeps the permanent ID.
        val created2027 = data.incomes.first { it.id == c }
        repo.updateIncome(created2027.copy(epochDay = day(2026, 12, 4)))
        data = repo.loadAll()
        assertEquals("AHT-2027-0001", data.incomes.first { it.id == c }.invoiceId)
    }

    @Test
    fun existingIncomesAreBackfilledAndLinkedByExactCustomerNameOnly() = runBlocking {
        fun day(y: Int, m: Int, d: Int) = java.time.LocalDate.of(y, m, d).toEpochDay()
        // Simulate pre-v5 rows: no invoice number, no customer link, typed names.
        db.incomeDao().insert(
            com.farmledger.app.data.IncomeEntity(
                product = "Eggs", totalMinor = 1_000L, amountReceivedMinor = 400L,
                epochDay = day(2026, 12, 5), customer = "  Abdirahman   Kamal "
            )
        )
        db.incomeDao().insert(
            com.farmledger.app.data.IncomeEntity(
                product = "Milk", totalMinor = 2_000L, amountReceivedMinor = 2_000L,
                epochDay = day(2026, 12, 6), customer = "abdirahman kamal"
            )
        )
        db.incomeDao().insert(
            com.farmledger.app.data.IncomeEntity(
                product = "Meat", totalMinor = 3_000L, amountReceivedMinor = 0L,
                epochDay = day(2026, 12, 7), customer = "Abdirahman K."
            )
        )
        val data = repo.loadAll()
        val byDate = data.incomes.sortedBy { it.epochDay }
        assertEquals(listOf("AHT-2026-0001", "AHT-2026-0002", "AHT-2026-0003"), byDate.map { it.invoiceId })
        // Same name (exact, ignoring case/spacing) links to one customer;
        // the similar-but-different name is NOT merged into it.
        assertTrue(byDate[0].customerId > 0L)
        assertEquals(byDate[0].customerId, byDate[1].customerId)
        assertTrue(byDate[2].customerId > 0L && byDate[2].customerId != byDate[0].customerId)
        assertEquals(2, data.customers.size)
        // Backfill is idempotent.
        val again = repo.loadAll()
        assertEquals(2, again.customers.size)
        assertEquals(byDate.map { it.invoiceId }, again.incomes.sortedBy { it.epochDay }.map { it.invoiceId })
    }

    @Test
    fun customerCrudPaymentAndRenameKeepInvoicesLinked() = runBlocking {
        val custId = repo.addCustomer("Faadumo Ali", "0634000000", "Neighbour shop")
        val incomeId = repo.addIncome(
            categoryId = 0L, product = "Eggs", quantity = 2.0, unit = "dozen", unitPriceMinor = 0L,
            totalMinor = 10_000L, amountReceivedMinor = 4_000L,
            epochDay = java.time.LocalDate.of(2026, 12, 28).toEpochDay(),
            customer = "Faadumo Ali", paymentMethod = "Cash", receiptPath = "", notes = "",
            customerId = custId
        )
        repo.addCustomerPayment(incomeId, 4_000L, java.time.LocalDate.of(2027, 1, 1).toEpochDay(), "Cash", "")
        var data = repo.loadAll()
        val income = data.incomes.single { it.id == incomeId }
        assertEquals(custId, income.customerId)
        assertEquals(8_000L, income.amountReceivedMinor)
        assertEquals(2_000L, income.outstandingMinor)
        assertEquals(1, data.payments.size)
        assertEquals(4_000L, data.payments.single().amountMinor)
        assertEquals("0634000000", data.customers.single { it.id == custId }.phone)

        repo.updateCustomer(data.customers.single { it.id == custId }.copy(name = "Faadumo A. Cali"))
        data = repo.loadAll()
        assertEquals("Faadumo A. Cali", data.incomes.single { it.id == incomeId }.customer)
        assertEquals(custId, data.incomes.single { it.id == incomeId }.customerId)
    }

    @Test
    fun backupEnvelopeIncludesAndRestoresPhotosSafely() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbFile = context.getDatabasePath("farmledger.db")
        dbFile.parentFile?.mkdirs()
        val dbBytes = "SQLite format 3\u0000dummy".toByteArray(Charsets.UTF_8)
        dbFile.writeBytes(dbBytes)
        val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
        val photo = File(photosDir, "photo_backup_test.jpg")
        val photoBytes = byteArrayOf(1, 2, 3, 4, 5, 6, 7)
        photo.writeBytes(photoBytes)

        val out = ByteArrayOutputStream()
        repo.exportBackupTo(out)
        val payload = out.toString(Charsets.UTF_8.name())
        assertTrue(payload.contains("\"backupVersion\":2"))
        assertTrue(payload.contains("photo_backup_test.jpg"))
        assertTrue(repo.decodeBackupBytes(payload).contentEquals(dbBytes))

        photo.delete()
        val restored = repo.restoreBackupPhotos(payload)
        assertTrue(restored >= 1)
        assertTrue(File(photosDir, "photo_backup_test.jpg").readBytes().contentEquals(photoBytes))

        // Path traversal in a crafted backup must stay inside the photos folder.
        val crafted = "{\"app\":\"FarmLedger\",\"backupVersion\":2,\"createdAt\":0,\"dbBase64\":\"\",\"photos\":{\"../evil_backup_test.jpg\":\"AAEC\"}}"
        assertEquals(1, repo.restoreBackupPhotos(crafted))
        assertTrue(File(photosDir, "evil_backup_test.jpg").exists())
        assertTrue(!File(context.filesDir, "evil_backup_test.jpg").exists())
    }




