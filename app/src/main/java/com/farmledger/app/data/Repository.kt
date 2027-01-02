package com.farmledger.app.data

import android.content.Context
import android.util.Base64
import androidx.room.withTransaction
import com.farmledger.app.domain.Dates
import com.farmledger.app.domain.IncomeSnap
import com.farmledger.app.domain.Money
import com.farmledger.app.domain.SalaryCalculator
import com.farmledger.app.domain.LedgerData
import com.farmledger.app.domain.LivestockCounter
import com.farmledger.app.domain.LoanSnap
import com.farmledger.app.domain.MovementSnap
import com.farmledger.app.domain.MovementType
import com.farmledger.app.domain.TxSnap
import com.farmledger.app.domain.TxType
import org.json.JSONObject
import java.io.File

data class AllData(
    val profile: FarmProfileEntity = FarmProfileEntity(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<FinancialTransactionEntity> = emptyList(),
    val investments: List<InvestmentEntity> = emptyList(),
    val assets: List<FarmAssetEntity> = emptyList(),
    val groups: List<LivestockGroupEntity> = emptyList(),
    val animals: List<LivestockAnimalEntity> = emptyList(),
    val movements: List<LivestockMovementEntity> = emptyList(),
    val health: List<HealthRecordEntity> = emptyList(),
    val feeds: List<FeedRecordEntity> = emptyList(),
    val fields: List<FieldEntity> = emptyList(),
    val cycles: List<CropCycleEntity> = emptyList(),
    val harvests: List<HarvestEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val incomes: List<IncomeEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val loanPayments: List<LoanPaymentEntity> = emptyList(),
    val payments: List<PaymentRecordEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val suppliers: List<SupplierEntity> = emptyList(),
    val audit: List<AuditLogEntity> = emptyList(),
    val workers: List<WorkerEntity> = emptyList(),
    val salaryPayments: List<SalaryPaymentEntity> = emptyList(),
    val salaryRates: List<WorkerSalaryRateEntity> = emptyList(),
    val inventoryItems: List<InventoryItemEntity> = emptyList(),
    val inventoryMovements: List<InventoryMovementEntity> = emptyList(),
    val settings: Map<String, String> = emptyMap()
)

/**
 * All write operations for FarmLedger.
 *
 * Invariants enforced here:
 *  - Every money record creates exactly ONE financial transaction of the
 *    correct type, plus its detail row linked by txId. Summaries read the
 *    transaction ledger (and income detail totals for sales value), so a
 *    livestock purchase can never also appear as an operating expense.
 *  - Livestock sales validate available quantity, decrease the herd through
 *    a SALE movement, and never touch the original PURCHASE movement/tx.
 *  - Deleting is explicit, audited, and never cascades silently into history
 *    other than the exact linked rows of that one record.
 */
class FarmRepository(
    private val context: Context,
    val db: FarmDatabase = FarmDatabase.get(context)
) {
    private val profileDao = db.profileDao()
    private val settingDao = db.settingDao()
    private val categoryDao = db.categoryDao()
    private val txDao = db.transactionDao()
    private val investmentDao = db.investmentDao()
    private val assetDao = db.assetDao()
    private val groupDao = db.groupDao()
    private val animalDao = db.animalDao()
    private val movementDao = db.movementDao()
    private val healthDao = db.healthDao()
    private val feedDao = db.feedDao()
    private val fieldDao = db.fieldDao()
    private val cycleDao = db.cropCycleDao()
    private val harvestDao = db.harvestDao()
    private val expenseDao = db.expenseDao()
    private val incomeDao = db.incomeDao()
    private val customerDao = db.customerDao()
    private val supplierDao = db.supplierDao()
    private val loanDao = db.loanDao()
    private val loanPaymentDao = db.loanPaymentDao()
    private val paymentDao = db.paymentRecordDao()
    private val auditDao = db.auditDao()
    private val workerDao = db.workerDao()
    private val salaryPaymentDao = db.salaryPaymentDao()
    private val salaryRateDao = db.workerSalaryRateDao()
    private val inventoryItemDao = db.inventoryItemDao()
    private val inventoryMovementDao = db.inventoryMovementDao()

    private suspend fun <T> inTx(block: suspend () -> T): T = db.withTransaction { block() }

    private suspend fun log(entityType: String, entityId: Long, action: String, before: Any? = null, after: Any? = null) {
        auditDao.insert(
            AuditLogEntity(
                entityType = entityType,
                entityId = entityId,
                action = action,
                beforeJson = before?.toString() ?: "",
                afterJson = after?.toString() ?: ""
            )
        )
    }

    // ------------------------------------------------------------------ reads
    suspend fun loadAll(): AllData {
        val profile = profileDao.get() ?: FarmProfileEntity()
        val payments = loanPaymentDao.all()
        // Permanent invoice numbers + saved-customer links are filled in here
        // (idempotent, cheap when already done) so every screen, PDF and
        // Excel export sees the same records.
        val ensured = ensureInvoiceIdsAndCustomerLinks(incomeDao.all(), customerDao.all())
        return AllData(
            profile = profile,
            categories = categoryDao.allActive(),
            transactions = txDao.all(),
            investments = investmentDao.all(),
            assets = assetDao.all(),
            groups = groupDao.all(),
            animals = animalDao.all(),
            movements = movementDao.all(),
            health = healthDao.all(),
            feeds = feedDao.all(),
            fields = fieldDao.all(),
            cycles = cycleDao.all(),
            harvests = harvestDao.all(),
            expenses = expenseDao.all(),
            incomes = ensured.first,
            loans = loanDao.all(),
            loanPayments = payments,
            customers = ensured.second,
            payments = paymentDao.all(),
            suppliers = supplierDao.all(),
            audit = auditDao.recent(200),
            workers = workerDao.all(),
            salaryPayments = salaryPaymentDao.all(),
            salaryRates = salaryRateDao.all(),
            inventoryItems = inventoryItemDao.all(),
            inventoryMovements = inventoryMovementDao.all(),
            settings = settingDao.all().associate { it.key to it.value }
        )
    }

    suspend fun getSetting(key: String, default: String = ""): String =
        settingDao.get(key)?.value ?: default

    suspend fun setSetting(key: String, value: String) {
        settingDao.put(AppSettingEntity(key, value))
    }

    suspend fun saveProfile(profile: FarmProfileEntity) = inTx {
        val before = profileDao.get()
        profileDao.upsert(profile.copy(id = 1L))
        log("FarmProfile", 1L, "UPDATE", before, profile)
    }

    fun toLedger(data: AllData): LedgerData {
        val repaidByLoan = data.loanPayments.groupBy { it.loanId }
            .mapValues { (_, l) -> l.sumOf { it.amountMinor } }
        return LedgerData(
            openingCashMinor = data.profile.openingCashMinor,
            transactions = data.transactions.map { t ->
                TxSnap(
                    type = runCatching { TxType.valueOf(t.txType) }.getOrDefault(TxType.OPERATING_EXPENSE),
                    amountMinor = t.amountMinor,
                    epochDay = t.epochDay,
                    categoryName = t.categoryName,
                    description = t.description
                )
            },
            incomes = data.incomes.map { i ->
                IncomeSnap(
                    totalMinor = i.totalMinor,
                    receivedMinor = i.amountReceivedMinor,
                    epochDay = i.epochDay,
                    categoryName = i.categoryName,
                    categoryKey = i.categoryKey,
                    product = i.product,
                    customer = i.customer,
                    cropCycleId = i.cropCycleId
                )
            },
            movements = data.movements.map { m ->
                MovementSnap(
                    type = MovementType.fromName(m.type),
                    quantity = m.quantity,
                    epochDay = m.epochDay,
                    totalMinor = m.totalMinor,
                    groupId = m.groupId,
                    animalId = m.animalId,
                    species = m.species
                )
            },
            animals = data.animals.map { a ->
                com.farmledger.app.domain.AnimalSnap(
                    id = a.id, groupId = a.groupId, species = a.species, status = a.status,
                    currentValueMinor = a.currentValueMinor, purchasePriceMinor = a.purchasePriceMinor
                )
            },
            groups = data.groups.map { g ->
                com.farmledger.app.domain.GroupSnap(
                    id = g.id, name = g.name, species = g.species,
                    estimatedValuePerHeadMinor = g.estimatedValuePerHeadMinor
                )
            },
            assets = data.assets.map { a ->
                com.farmledger.app.domain.AssetSnap(
                    id = a.id, name = a.name, category = a.category,
                    purchaseCostMinor = a.purchaseCostMinor,
                    currentValueMinor = a.currentValueMinor,
                    active = a.status == "ACTIVE"
                )
            },
            loans = data.loans.map { l ->
                LoanSnap(
                    id = l.id, lender = l.lender, principalMinor = l.principalMinor,
                    repaidMinor = repaidByLoan[l.id] ?: 0L
                )
            }
        )
    }

    // ------------------------------------------------------------- categories
    suspend fun categories(kind: String): List<CategoryEntity> =
        categoryDao.allActive().filter { it.kind == kind }

    suspend fun addCategory(name: String, kind: String): Long = inTx {
        val clean = name.trim()
        require(clean.isNotBlank()) { "Category name is required" }
        val id = categoryDao.insert(
            CategoryEntity(name = clean, kind = kind, systemKey = "", isCustom = true, sortOrder = 100)
        )
        log("Category", id, "CREATE", null, clean)
        id
    }

    suspend fun deactivateCategory(id: Long) = inTx {
        val before = categoryDao.byId(id)
        categoryDao.deactivate(id)
        log("Category", id, "DELETE", before, null)
    }

    private suspend fun categoryById(id: Long): CategoryEntity? = categoryDao.byId(id)

    // ------------------------------------------------- capital / withdrawals
    suspend fun addStandaloneTx(
        type: TxType, amountMinor: Long, epochDay: Long, description: String,
        party: String = "", paymentMethod: String = "Cash", notes: String = ""
    ): Long = inTx {
        require(amountMinor > 0) { "Amount must be greater than zero" }
        require(
            type == TxType.CAPITAL_IN || type == TxType.OWNER_WITHDRAWAL ||
                type == TxType.LOAN_RECEIVED || type == TxType.LOAN_REPAYMENT
        ) { "Invalid transaction type" }
        val id = txDao.insert(
            FinancialTransactionEntity(
                txType = type.name, amountMinor = amountMinor, epochDay = epochDay,
                description = description, partyName = party, paymentMethod = paymentMethod, notes = notes
            )
        )
        log("Transaction", id, "CREATE", null, "$type $amountMinor")
        id
    }

    suspend fun updateStandaloneTx(id: Long, amountMinor: Long, epochDay: Long, description: String, party: String, paymentMethod: String, notes: String) = inTx {
        val before = txDao.byId(id) ?: throw IllegalArgumentException("Record not found")
        val updated = before.copy(
            amountMinor = amountMinor, epochDay = epochDay, description = description,
            partyName = party, paymentMethod = paymentMethod, notes = notes,
            updatedAt = System.currentTimeMillis()
        )
        txDao.update(updated)
        log("Transaction", id, "UPDATE", before, updated)
    }

    suspend fun deleteStandaloneTx(id: Long) = inTx {
        val before = txDao.byId(id) ?: return@inTx
        txDao.delete(id)
        log("Transaction", id, "DELETE", before, null)
    }

    // ------------------------------------------------------------------ loans
    suspend fun addLoan(lender: String, principalMinor: Long, epochDay: Long, dueDay: Long?, interestMinor: Long, notes: String): Long = inTx {
        require(principalMinor > 0) { "Principal must be greater than zero" }
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.LOAN_RECEIVED.name, amountMinor = principalMinor, epochDay = epochDay,
                description = "Loan received", partyName = lender, relatedType = "LOAN"
            )
        )
        val loanId = loanDao.insert(
            LoanEntity(
                lender = lender.trim().ifBlank { "Lender" }, principalMinor = principalMinor,
                epochDay = epochDay, dueEpochDay = dueDay, interestMinor = interestMinor,
                notes = notes, txId = txId
            )
        )
        txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = loanId))
        log("Loan", loanId, "CREATE", null, lender)
        loanId
    }

    suspend fun loanOutstanding(loanId: Long): Long {
        val loan = loanDao.byId(loanId) ?: return 0L
        val repaid = loanPaymentDao.byLoan(loanId).sumOf { it.amountMinor }
        return (loan.principalMinor - repaid).coerceAtLeast(0L)
    }

    suspend fun addLoanPayment(loanId: Long, amountMinor: Long, epochDay: Long, method: String, notes: String) = inTx {
        require(amountMinor > 0) { "Amount must be greater than zero" }
        val outstanding = loanOutstanding(loanId)
        require(amountMinor <= outstanding) { "Payment exceeds outstanding loan balance" }
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.LOAN_REPAYMENT.name, amountMinor = amountMinor, epochDay = epochDay,
                description = "Loan repayment", paymentMethod = method, relatedType = "LOAN", relatedId = loanId, notes = notes
            )
        )
        val pid = loanPaymentDao.insert(
            LoanPaymentEntity(loanId = loanId, amountMinor = amountMinor, epochDay = epochDay, paymentMethod = method, txId = txId, notes = notes)
        )
        log("LoanPayment", pid, "CREATE", null, "$loanId $amountMinor")
    }

    suspend fun deleteLoanPayment(paymentId: Long) = inTx {
        val all = loanPaymentDao.all()
        val p = all.firstOrNull { it.id == paymentId } ?: return@inTx
        if (p.txId != 0L) txDao.delete(p.txId)
        loanPaymentDao.delete(paymentId)
        log("LoanPayment", paymentId, "DELETE", p, null)
    }

    suspend fun deleteLoan(loanId: Long) = inTx {
        val loan = loanDao.byId(loanId) ?: return@inTx
        for (p in loanPaymentDao.byLoan(loanId)) {
            if (p.txId != 0L) txDao.delete(p.txId)
            loanPaymentDao.delete(p.id)
        }
        if (loan.txId != 0L) txDao.delete(loan.txId)
        loanDao.delete(loanId)
        log("Loan", loanId, "DELETE", loan, null)
    }

    // ------------------------------------------------------------- investments
    suspend fun addInvestment(
        name: String, categoryId: Long, categoryName: String, amountMinor: Long, epochDay: Long,
        description: String, supplier: String, paymentMethod: String, receiptPath: String,
        notes: String, createsAsset: Boolean, assetName: String, assetCategory: String
    ): Long = inTx {
        require(amountMinor > 0) { "Amount must be greater than zero" }
        val cat = if (categoryId != 0L) categoryById(categoryId) else null
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.ADDITIONAL_INVESTMENT.name, amountMinor = amountMinor, epochDay = epochDay,
                categoryId = categoryId, categoryName = cat?.name ?: categoryName,
                description = if (description.isBlank()) name else description,
                partyName = supplier, paymentMethod = paymentMethod, relatedType = "INVESTMENT",
                receiptPath = receiptPath, notes = notes
            )
        )
        var assetId = 0L
        if (createsAsset) {
            assetId = assetDao.insert(
                FarmAssetEntity(
                    name = assetName.trim().ifBlank { name }, category = assetCategory,
                    purchaseEpochDay = epochDay, purchaseCostMinor = amountMinor,
                    currentValueMinor = amountMinor, status = "ACTIVE", notes = notes, txId = txId
                )
            )
        }
        val invId = investmentDao.insert(
            InvestmentEntity(
                txId = txId, name = name.trim(), categoryId = categoryId,
                categoryName = cat?.name ?: categoryName, amountMinor = amountMinor, epochDay = epochDay,
                description = description, supplier = supplier, paymentMethod = paymentMethod,
                receiptPath = receiptPath, notes = notes, createsAsset = createsAsset, assetId = assetId
            )
        )
        txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = invId))
        if (assetId != 0L) assetDao.update((assetDao.byId(assetId) ?: error("asset missing")).copy(investmentId = invId))
        log("Investment", invId, "CREATE", null, name)
        invId
    }

    /**
     * Updates an investment and its ledger transaction, and applies the
     * "also add as a farm asset" choice: creates the linked asset when newly
     * switched on, updates it while on, and deletes it when switched off.
     */
    suspend fun updateInvestment(
        item: InvestmentEntity,
        createsAsset: Boolean,
        assetName: String,
        assetCategory: String
    ) = inTx {
        val before = investmentDao.byId(item.id) ?: throw IllegalArgumentException("Investment not found")
        require(item.amountMinor > 0) { "Amount must be greater than zero" }
        val cat = if (item.categoryId != 0L) categoryById(item.categoryId) else null
        var updated = item.copy(categoryName = cat?.name ?: item.categoryName)

        // --- linked asset sync ---
        val existingAsset = if (before.assetId != 0L) assetDao.byId(before.assetId) else null
        if (createsAsset) {
            if (existingAsset != null) {
                assetDao.update(
                    existingAsset.copy(
                        name = assetName.trim().ifBlank { existingAsset.name },
                        category = assetCategory.trim().ifBlank { existingAsset.category },
                        purchaseCostMinor = updated.amountMinor,
                        currentValueMinor = if (existingAsset.currentValueMinor == before.amountMinor) updated.amountMinor else existingAsset.currentValueMinor,
                        purchaseEpochDay = updated.epochDay
                    )
                )
                updated = updated.copy(createsAsset = true)
            } else {
                val newAssetId = assetDao.insert(
                    FarmAssetEntity(
                        name = assetName.trim().ifBlank { updated.name },
                        category = assetCategory.trim().ifBlank { updated.categoryName },
                        purchaseEpochDay = updated.epochDay, purchaseCostMinor = updated.amountMinor,
                        currentValueMinor = updated.amountMinor, status = "ACTIVE",
                        notes = updated.notes, txId = before.txId, investmentId = updated.id
                    )
                )
                updated = updated.copy(createsAsset = true, assetId = newAssetId)
            }
        } else {
            if (existingAsset != null) assetDao.delete(existingAsset.id)
            updated = updated.copy(createsAsset = false, assetId = 0L)
        }

        investmentDao.update(updated)
        txDao.byId(before.txId)?.let { tx ->
            txDao.update(
                tx.copy(
                    amountMinor = updated.amountMinor, epochDay = updated.epochDay,
                    categoryId = updated.categoryId, categoryName = updated.categoryName,
                    description = updated.description.ifBlank { updated.name },
                    partyName = updated.supplier, paymentMethod = updated.paymentMethod,
                    receiptPath = updated.receiptPath, notes = updated.notes,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        log("Investment", item.id, "UPDATE", before, updated)
    }

    suspend fun deleteInvestment(id: Long) = inTx {
        val item = investmentDao.byId(id) ?: return@inTx
        if (item.assetId != 0L) assetDao.delete(item.assetId)
        if (item.txId != 0L) txDao.delete(item.txId)
        investmentDao.delete(id)
        log("Investment", id, "DELETE", item, null)
    }

    suspend fun updateAsset(asset: FarmAssetEntity) = inTx {
        val before = assetDao.byId(asset.id) ?: throw IllegalArgumentException("Asset not found")
        assetDao.update(asset)
        log("FarmAsset", asset.id, "UPDATE", before, asset)
    }

    // ---------------------------------------------------------------- expenses
    suspend fun addExpense(
        categoryId: Long, amountMinor: Long, epochDay: Long, description: String,
        paymentMethod: String, supplier: String, livestockGroupId: Long, cropCycleId: Long,
        receiptPath: String, notes: String
    ): Long = inTx {
        require(amountMinor > 0) { "Amount must be greater than zero" }
        val cat = categoryById(categoryId)
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.OPERATING_EXPENSE.name, amountMinor = amountMinor, epochDay = epochDay,
                categoryId = categoryId, categoryName = cat?.name ?: "",
                description = description, partyName = supplier, paymentMethod = paymentMethod,
                relatedType = "EXPENSE", receiptPath = receiptPath, notes = notes
            )
        )
        val expId = expenseDao.insert(
            ExpenseEntity(
                txId = txId, categoryId = categoryId, categoryName = cat?.name ?: "",
                amountMinor = amountMinor, epochDay = epochDay, description = description,
                paymentMethod = paymentMethod, supplier = supplier,
                livestockGroupId = livestockGroupId, cropCycleId = cropCycleId,
                receiptPath = receiptPath, notes = notes
            )
        )
        txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = expId))
        log("Expense", expId, "CREATE", null, description)
        expId
    }

    suspend fun updateExpense(item: ExpenseEntity) = inTx {
        val before = expenseDao.byId(item.id) ?: throw IllegalArgumentException("Expense not found")
        val cat = categoryById(item.categoryId)
        val updated = item.copy(categoryName = cat?.name ?: item.categoryName)
        expenseDao.update(updated)
        txDao.byId(before.txId)?.let { tx ->
            txDao.update(
                tx.copy(
                    amountMinor = updated.amountMinor, epochDay = updated.epochDay,
                    categoryId = updated.categoryId, categoryName = updated.categoryName,
                    description = updated.description, partyName = updated.supplier,
                    paymentMethod = updated.paymentMethod, receiptPath = updated.receiptPath,
                    notes = updated.notes, updatedAt = System.currentTimeMillis()
                )
            )
        }
        log("Expense", item.id, "UPDATE", before, updated)
    }

    suspend fun deleteExpense(id: Long) = inTx {
        val item = expenseDao.byId(id) ?: return@inTx
        if (item.txId != 0L) txDao.delete(item.txId)
        expenseDao.delete(id)
        log("Expense", id, "DELETE", item, null)
    }


    // ------------------------------------------- invoice IDs & customer links
    /** Exact-name key for customer matching: trimmed, single-spaced, case-folded.
     *  Similar (but not identical) names deliberately produce different keys,
     *  so customers are never merged without the user asking. */
    private fun normalizeCustomerKey(name: String): String =
        name.trim().replace(Regex("\\s+"), " ").lowercase()

    private fun displayCustomerName(name: String): String =
        name.trim().replace(Regex("\\s+"), " ")

    private fun invoiceYearOf(epochDay: Long): Int = java.time.LocalDate.ofEpochDay(epochDay).year

    private fun parseInvoiceSeq(invoiceId: String): Int =
        invoiceId.substringAfterLast("-").toIntOrNull() ?: 0

    private fun parseInvoiceYear(invoiceId: String): Int =
        invoiceId.split("-").getOrNull(1)?.toIntOrNull() ?: 0

    /**
     * Next never-reused sequence number for [year]. The high-water mark is
     * stored in app settings (part of the backup), so deleting an invoice
     * can never make its number available again.
     */
    private suspend fun nextInvoiceSeq(year: Int, existingMax: Int): Int {
        val key = "invoice_seq_$year"
        val stored = getSetting(key, "0").toIntOrNull() ?: 0
        val next = maxOf(stored, existingMax) + 1
        setSetting(key, next.toString())
        return next
    }

    private suspend fun newInvoiceId(epochDay: Long): String {
        val year = invoiceYearOf(epochDay)
        val existingMax = incomeDao.all()
            .filter { it.invoiceId.isNotBlank() && parseInvoiceYear(it.invoiceId) == year }
            .maxOfOrNull { parseInvoiceSeq(it.invoiceId) } ?: 0
        val seq = nextInvoiceSeq(year, existingMax)
        return "AHT-$year-" + seq.toString().padStart(4, '0')
    }

    /**
     * One-time/backfill pass: every income without an invoice number gets
     * the next permanent AHT-YYYY-NNNN number (in date order), and every
     * income with a customer name is linked to the saved customer with
     * exactly that name (created if needed). Similar-but-different names
     * stay separate customers. Idempotent: after the first pass this only
     * reads. Returns the updated income/customer lists for [loadAll].
     */
    private suspend fun ensureInvoiceIdsAndCustomerLinks(
        incomes: List<IncomeEntity>,
        customers: List<CustomerEntity>
    ): Pair<List<IncomeEntity>, List<CustomerEntity>> {
        var incomeList = incomes
        val customerList = customers.toMutableList()

        val missing = incomeList.filter { it.invoiceId.isBlank() }
            .sortedWith(compareBy({ it.epochDay }, { it.id }))
        if (missing.isNotEmpty()) {
            val counters = mutableMapOf<Int, Int>()
            for (inc in missing) {
                val year = invoiceYearOf(inc.epochDay)
                val current = counters[year] ?: run {
                    val existingMax = incomeList
                        .filter { it.invoiceId.isNotBlank() && parseInvoiceYear(it.invoiceId) == year }
                        .maxOfOrNull { parseInvoiceSeq(it.invoiceId) } ?: 0
                    val stored = getSetting("invoice_seq_$year", "0").toIntOrNull() ?: 0
                    maxOf(existingMax, stored)
                }
                val seq = current + 1
                counters[year] = seq
                setSetting("invoice_seq_$year", seq.toString())
                val updated = inc.copy(invoiceId = "AHT-$year-" + seq.toString().padStart(4, '0'))
                incomeDao.update(updated)
                incomeList = incomeList.map { if (it.id == inc.id) updated else it }
            }
        }

        for (inc in incomeList.filter { it.customerId == 0L && it.customer.isNotBlank() }) {
            val key = normalizeCustomerKey(inc.customer)
            var cust = customerList.firstOrNull { normalizeCustomerKey(it.name) == key }
            if (cust == null) {
                val clean = displayCustomerName(inc.customer)
                val id = customerDao.insert(CustomerEntity(name = clean))
                cust = CustomerEntity(id = id, name = clean)
                customerList.add(cust)
            }
            val updated = inc.copy(customerId = cust.id, customer = cust.name)
            incomeDao.update(updated)
            incomeList = incomeList.map { if (it.id == inc.id) updated else it }
        }

        // Keep the displayed name in step when a saved customer is renamed.
        for (inc in incomeList.filter { it.customerId > 0L }) {
            val cust = customerList.firstOrNull { it.id == inc.customerId } ?: continue
            if (inc.customer != cust.name) {
                val updated = inc.copy(customer = cust.name)
                incomeDao.update(updated)
                incomeList = incomeList.map { if (it.id == inc.id) updated else it }
            }
        }
        return incomeList to customerList
    }

    /**
     * Resolves a (possibly typed) customer name / picked customer id to a
     * saved customer: a picked id wins, otherwise an exact-name match is
     * reused, otherwise a new name-only customer is created. Returns
     * (customerId, canonical display name); (0, "") when there is no name.
     */
    private suspend fun resolveCustomer(name: String, customerId: Long): Pair<Long, String> {
        if (customerId > 0L) {
            val cust = customerDao.byId(customerId)
            if (cust != null) return cust.id to cust.name
        }
        val clean = displayCustomerName(name)
        if (clean.isBlank()) return 0L to ""
        val key = normalizeCustomerKey(clean)
        val existing = customerDao.all().firstOrNull { normalizeCustomerKey(it.name) == key }
        if (existing != null) return existing.id to existing.name
        val id = customerDao.insert(CustomerEntity(name = clean))
        return id to clean
    }

    // ------------------------------------------------------------------ income
    suspend fun addIncome(
        categoryId: Long, product: String, quantity: Double, unit: String, unitPriceMinor: Long,
        totalMinor: Long, amountReceivedMinor: Long, epochDay: Long, customer: String,
        paymentMethod: String, receiptPath: String, notes: String, cropCycleId: Long = 0L,
        livestockGroupId: Long = 0L, customerId: Long = 0L
    ): Long = inTx {
        require(totalMinor > 0) { "Total amount must be greater than zero" }
        require(amountReceivedMinor in 0..totalMinor) { "Amount received cannot exceed total" }
        val (resolvedCustomerId, resolvedCustomerName) = resolveCustomer(customer, customerId)
        val invoiceId = newInvoiceId(epochDay)
        val cat = categoryById(categoryId)
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.INCOME_CASH.name, amountMinor = amountReceivedMinor, epochDay = epochDay,
                categoryId = categoryId, categoryName = cat?.name ?: "",
                description = product, partyName = resolvedCustomerName, paymentMethod = paymentMethod,
                relatedType = "INCOME", receiptPath = receiptPath, notes = notes
            )
        )
        val incId = incomeDao.insert(
            IncomeEntity(
                txId = txId, categoryId = categoryId, categoryName = cat?.name ?: "",
                categoryKey = cat?.systemKey ?: "", product = product, quantity = quantity, unit = unit,
                unitPriceMinor = unitPriceMinor, totalMinor = totalMinor,
                amountReceivedMinor = amountReceivedMinor, epochDay = epochDay, customer = resolvedCustomerName,
                paymentMethod = paymentMethod, receiptPath = receiptPath, notes = notes,
                cropCycleId = cropCycleId, livestockGroupId = livestockGroupId,
                customerId = resolvedCustomerId, invoiceId = invoiceId
            )
        )
        txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = incId))
        log("Income", incId, "CREATE", null, product)
        incId
    }

    suspend fun updateIncome(item: IncomeEntity) = inTx {
        val before = incomeDao.byId(item.id) ?: throw IllegalArgumentException("Income not found")
        require(item.totalMinor > 0) { "Total must be greater than zero" }
        require(item.amountReceivedMinor in 0..item.totalMinor) { "Amount received cannot exceed total" }
        val cat = categoryById(item.categoryId)
        val (resolvedCustomerId, resolvedCustomerName) = resolveCustomer(item.customer, item.customerId)
        // Invoice numbers are permanent: editing (even the date/year) never changes them.
        val permanentInvoiceId = item.invoiceId.ifBlank { before.invoiceId }.ifBlank { newInvoiceId(item.epochDay) }
        val updated = item.copy(
            categoryName = cat?.name ?: item.categoryName,
            categoryKey = cat?.systemKey ?: item.categoryKey,
            customerId = resolvedCustomerId,
            customer = resolvedCustomerName,
            invoiceId = permanentInvoiceId
        )
        incomeDao.update(updated)
        // Keep the original cash transaction in step with amount received so far,
        // ignoring later customer payments (they have their own transactions).
        val laterPayments = paymentDao.byIncome(item.id).sumOf { it.amountMinor }
        val originalReceived = (updated.amountReceivedMinor - laterPayments).coerceAtLeast(0L)
        txDao.byId(before.txId)?.let { tx ->
            txDao.update(
                tx.copy(
                    amountMinor = originalReceived, epochDay = updated.epochDay,
                    categoryId = updated.categoryId, categoryName = updated.categoryName,
                    description = updated.product, partyName = updated.customer,
                    paymentMethod = updated.paymentMethod, receiptPath = updated.receiptPath,
                    notes = updated.notes, updatedAt = System.currentTimeMillis()
                )
            )
        }
        log("Income", item.id, "UPDATE", before, updated)
    }

    suspend fun deleteIncome(id: Long) = inTx {
        val item = incomeDao.byId(id) ?: return@inTx
        deleteIncomeInternal(item)
        log("Income", id, "DELETE", item, null)
    }

    /** Deletes income + its payment transactions + (if a livestock sale) its movement. */
    private suspend fun deleteIncomeInternal(item: IncomeEntity) {
        for (p in paymentDao.byIncome(item.id)) {
            if (p.txId != 0L) txDao.delete(p.txId)
            // payment_record rows are removed via delete query below (no DAO delete-all,
            // so remove by recreating: handled by raw loop in deletePaymentRows)
        }
        deletePaymentRows(item.id)
        if (item.livestockMovementId != 0L) {
            val mv = movementDao.byId(item.livestockMovementId)
            if (mv != null) {
                if (mv.animalId != 0L) {
                    animalDao.byId(mv.animalId)?.let { a ->
                        if (a.status == "SOLD") animalDao.update(a.copy(status = "ACTIVE"))
                    }
                }
                movementDao.delete(mv.id)
            }
        }
        if (item.txId != 0L) txDao.delete(item.txId)
        incomeDao.delete(item.id)
    }

    private suspend fun deletePaymentRows(incomeId: Long) {
        val rows = paymentDao.byIncome(incomeId)
        for (r in rows) paymentDao.delete(r.id)
    }

    suspend fun addCustomerPayment(incomeId: Long, amountMinor: Long, epochDay: Long, method: String, notes: String) = inTx {
        val income = incomeDao.byId(incomeId) ?: throw IllegalArgumentException("Income not found")
        require(amountMinor > 0) { "Amount must be greater than zero" }
        require(amountMinor <= income.outstandingMinor) { "Payment exceeds outstanding amount" }
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.INCOME_CASH.name, amountMinor = amountMinor, epochDay = epochDay,
                description = "Customer payment for ${income.product}", partyName = income.customer,
                paymentMethod = method, relatedType = "INCOME_PAYMENT", relatedId = incomeId, notes = notes
            )
        )
        val pid = paymentDao.insert(
            PaymentRecordEntity(incomeId = incomeId, amountMinor = amountMinor, epochDay = epochDay, paymentMethod = method, txId = txId, notes = notes)
        )
        incomeDao.update(income.copy(amountReceivedMinor = income.amountReceivedMinor + amountMinor))
        log("Payment", pid, "CREATE", null, "$incomeId $amountMinor")
    }

    // --------------------------------------------------------------- livestock
    suspend fun currentCount(groupId: Long = 0L): Int {
        val movements = movementDao.all()
        val snaps = movements.map { m ->
            MovementSnap(MovementType.fromName(m.type), m.quantity, m.epochDay, m.totalMinor, m.groupId, m.animalId, m.species)
        }
        return if (groupId == 0L) LivestockCounter.signedSum(snaps) else LivestockCounter.countForGroup(snaps, groupId)
    }

    suspend fun createGroup(
        name: String, species: String, breed: String, location: String,
        openingQty: Int, purchaseTotalMinor: Long, purchaseDay: Long, supplier: String,
        estimatedPerHeadMinor: Long, notes: String
    ): Long = inTx {
        require(openingQty >= 0) { "Quantity cannot be negative" }
        val gid = groupDao.insert(
            LivestockGroupEntity(
                name = name.trim(), species = species, breed = breed, location = location,
                estimatedValuePerHeadMinor = if (estimatedPerHeadMinor > 0) estimatedPerHeadMinor
                else if (openingQty > 0) purchaseTotalMinor / openingQty else 0L,
                notes = notes
            )
        )
        if (openingQty > 0) {
            val unitPrice = if (openingQty > 0) purchaseTotalMinor / openingQty else 0L
            val txId = if (purchaseTotalMinor > 0) txDao.insert(
                FinancialTransactionEntity(
                    txType = TxType.LIVESTOCK_PURCHASE.name, amountMinor = purchaseTotalMinor,
                    epochDay = purchaseDay, description = "Livestock purchase: $name ($openingQty $species)",
                    partyName = supplier, relatedType = "LIVESTOCK_GROUP", relatedId = gid
                )
            ) else 0L
            movementDao.insert(
                LivestockMovementEntity(
                    groupId = gid, type = MovementType.PURCHASE.name, quantity = openingQty,
                    epochDay = purchaseDay, unitPriceMinor = unitPrice, totalMinor = purchaseTotalMinor,
                    species = species, partyName = supplier, txId = txId
                )
            )
        }
        log("LivestockGroup", gid, "CREATE", null, name)
        gid
    }

    suspend fun updateGroup(group: LivestockGroupEntity) = inTx {
        val before = groupDao.byId(group.id) ?: throw IllegalArgumentException("Group not found")
        groupDao.update(group)
        log("LivestockGroup", group.id, "UPDATE", before, group)
    }

    suspend fun addAnimal(animal: LivestockAnimalEntity): Long = inTx {
        require(animal.purchasePriceMinor >= 0) { "Price cannot be negative" }
        val id = animalDao.insert(animal)
        val species = animal.species
        val txId = if (animal.purchasePriceMinor > 0) txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.LIVESTOCK_PURCHASE.name, amountMinor = animal.purchasePriceMinor,
                epochDay = animal.purchaseEpochDay,
                description = "Livestock purchase: ${animal.tag.ifBlank { species }} ($species)",
                relatedType = "ANIMAL", relatedId = id
            )
        ) else 0L
        movementDao.insert(
            LivestockMovementEntity(
                animalId = id, groupId = animal.groupId, type = MovementType.PURCHASE.name, quantity = 1,
                epochDay = animal.purchaseEpochDay, unitPriceMinor = animal.purchasePriceMinor,
                totalMinor = animal.purchasePriceMinor, species = species, txId = txId
            )
        )
        log("LivestockAnimal", id, "CREATE", null, animal.tag.ifBlank { species })
        id
    }

    suspend fun updateAnimal(animal: LivestockAnimalEntity) = inTx {
        val before = animalDao.byId(animal.id) ?: throw IllegalArgumentException("Animal not found")
        animalDao.update(animal)
        log("LivestockAnimal", animal.id, "UPDATE", before, animal)
    }

    /** Updates an animal and keeps its original PURCHASE movement + ledger tx in step. */
    suspend fun updateAnimalFinancial(animal: LivestockAnimalEntity) = inTx {
        val before = animalDao.byId(animal.id) ?: throw IllegalArgumentException("Animal not found")
        animalDao.update(animal)
        val purchase = movementDao.all().firstOrNull { it.animalId == animal.id && it.type == MovementType.PURCHASE.name }
        if (purchase != null) {
            movementDao.update(
                purchase.copy(
                    totalMinor = animal.purchasePriceMinor,
                    unitPriceMinor = animal.purchasePriceMinor,
                    epochDay = animal.purchaseEpochDay,
                    groupId = animal.groupId,
                    species = animal.species
                )
            )
            if (purchase.txId != 0L) {
                txDao.byId(purchase.txId)?.let { tx ->
                    txDao.update(
                        tx.copy(
                            amountMinor = animal.purchasePriceMinor,
                            epochDay = animal.purchaseEpochDay,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
        log("LivestockAnimal", animal.id, "UPDATE", before, animal)
    }

    /**
     * Records a non-sale movement. SALES must go through sellLivestock so the
     * income record is always created together with the herd decrease.
     */
    suspend fun recordMovement(
        groupId: Long, animalId: Long, type: MovementType, quantity: Int, epochDay: Long,
        unitPriceMinor: Long, party: String, notes: String
    ): Long = inTx {
        require(quantity > 0) { "Quantity must be greater than zero" }
        require(type != MovementType.SALE) { "Use the livestock sale flow to record sales" }
        require(type != MovementType.TRANSFER_IN && type != MovementType.TRANSFER_OUT) { "Use transfer to move animals between groups" }
        val species = when {
            animalId != 0L -> animalDao.byId(animalId)?.species ?: ""
            groupId != 0L -> groupDao.byId(groupId)?.species ?: ""
            else -> ""
        }
        if (MovementType.isRemoval(type)) {
            val avail = currentCountFor(groupId, animalId)
            require(quantity <= avail) { "Not enough animals: only $avail available" }
        }
        var txId = 0L
        val total = unitPriceMinor * quantity
        if (type == MovementType.PURCHASE && total > 0) {
            txId = txDao.insert(
                FinancialTransactionEntity(
                    txType = TxType.LIVESTOCK_PURCHASE.name, amountMinor = total, epochDay = epochDay,
                    description = "Livestock purchase (${type.name})", partyName = party,
                    relatedType = "MOVEMENT"
                )
            )
        }
        val mid = movementDao.insert(
            LivestockMovementEntity(
                animalId = animalId, groupId = groupId, type = type.name, quantity = quantity,
                epochDay = epochDay, unitPriceMinor = unitPriceMinor, totalMinor = total,
                species = species, partyName = party, txId = txId, notes = notes
            )
        )
        if (txId != 0L) txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = mid))
        if (animalId != 0L) {
            animalDao.byId(animalId)?.let { a ->
                val newStatus = when (type) {
                    MovementType.DEATH -> "DEAD"
                    MovementType.GIVEN_AWAY -> "GIVEN_AWAY"
                    MovementType.PURCHASE, MovementType.BIRTH, MovementType.RECEIVED -> "ACTIVE"
                    else -> a.status
                }
                if (newStatus != a.status) animalDao.update(a.copy(status = newStatus))
            }
        }
        log("LivestockMovement", mid, "CREATE", null, "${type.name} x$quantity")
        mid
    }

    private suspend fun currentCountFor(groupId: Long, animalId: Long): Int {
        if (animalId != 0L) {
            val a = animalDao.byId(animalId) ?: return 0
            return if (a.status == "ACTIVE") 1 else 0
        }
        val snaps = movementDao.all().map { m ->
            MovementSnap(MovementType.fromName(m.type), m.quantity, m.epochDay, m.totalMinor, m.groupId, m.animalId, m.species)
        }
        return if (groupId == 0L) LivestockCounter.signedSum(snaps) else LivestockCounter.countForGroup(snaps, groupId)
    }

    suspend fun recordTransfer(fromGroupId: Long, toGroupId: Long, animalId: Long, quantity: Int, epochDay: Long, notes: String) = inTx {
        require(quantity > 0) { "Quantity must be greater than zero" }
        require(fromGroupId != toGroupId || animalId != 0L) { "Choose a different destination group" }
        if (animalId == 0L) {
            val avail = currentCountFor(fromGroupId, 0L)
            require(quantity <= avail) { "Not enough animals in source group: $avail available" }
        }
        val species = when {
            animalId != 0L -> animalDao.byId(animalId)?.species ?: ""
            fromGroupId != 0L -> groupDao.byId(fromGroupId)?.species ?: ""
            else -> ""
        }
        val outId = movementDao.insert(
            LivestockMovementEntity(
                animalId = animalId, groupId = fromGroupId, type = MovementType.TRANSFER_OUT.name,
                quantity = quantity, epochDay = epochDay, species = species,
                fromGroupId = fromGroupId, toGroupId = toGroupId, notes = notes
            )
        )
        movementDao.insert(
            LivestockMovementEntity(
                animalId = animalId, groupId = toGroupId, type = MovementType.TRANSFER_IN.name,
                quantity = quantity, epochDay = epochDay, species = species,
                fromGroupId = fromGroupId, toGroupId = toGroupId, notes = notes
            )
        )
        if (animalId != 0L) {
            animalDao.byId(animalId)?.let { a -> animalDao.update(a.copy(groupId = toGroupId)) }
        }
        log("LivestockMovement", outId, "TRANSFER", null, "$fromGroupId->$toGroupId x$quantity")
    }

    suspend fun sellLivestock(
        groupId: Long, animalId: Long, quantity: Int, epochDay: Long,
        unitPriceMinor: Long, totalMinor: Long, amountReceivedMinor: Long,
        customer: String, paymentMethod: String, notes: String, productLabel: String
    ): Long = inTx {
        require(quantity > 0) { "Quantity must be greater than zero" }
        require(totalMinor > 0) { "Sale total must be greater than zero" }
        require(amountReceivedMinor in 0..totalMinor) { "Amount received cannot exceed total" }
        val avail = currentCountFor(groupId, animalId)
        require(quantity <= avail) { "Not enough animals to sell: only $avail available" }
        val species = when {
            animalId != 0L -> animalDao.byId(animalId)?.species ?: ""
            groupId != 0L -> groupDao.byId(groupId)?.species ?: ""
            else -> ""
        }
        val catName = "Livestock sales"
        val catId = categoryDao.allActive().firstOrNull { it.systemKey == "livestock_sales" }?.id ?: 0L
        val (resolvedCustomerId, resolvedCustomerName) = resolveCustomer(customer, 0L)
        val invoiceId = newInvoiceId(epochDay)
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.INCOME_CASH.name, amountMinor = amountReceivedMinor, epochDay = epochDay,
                categoryId = catId, categoryName = catName,
                description = productLabel.ifBlank { "Livestock sale" },
                partyName = resolvedCustomerName, paymentMethod = paymentMethod, relatedType = "INCOME"
            )
        )
        val movementId = movementDao.insert(
            LivestockMovementEntity(
                animalId = animalId, groupId = groupId, type = MovementType.SALE.name, quantity = quantity,
                epochDay = epochDay, unitPriceMinor = unitPriceMinor, totalMinor = totalMinor,
                species = species, partyName = resolvedCustomerName, txId = txId, notes = notes
            )
        )
        val incomeId = incomeDao.insert(
            IncomeEntity(
                txId = txId, categoryId = catId, categoryName = catName, categoryKey = "livestock_sales",
                product = productLabel.ifBlank { "$species sale" }, quantity = quantity.toDouble(), unit = "animals",
                unitPriceMinor = unitPriceMinor, totalMinor = totalMinor,
                amountReceivedMinor = amountReceivedMinor, epochDay = epochDay, customer = resolvedCustomerName,
                paymentMethod = paymentMethod, notes = notes,
                livestockMovementId = movementId, livestockGroupId = groupId, livestockAnimalId = animalId,
                customerId = resolvedCustomerId, invoiceId = invoiceId
            )
        )
        txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = incomeId))
        movementDao.update((movementDao.byId(movementId) ?: error("movement missing")).copy(incomeId = incomeId))
        if (animalId != 0L) {
            animalDao.byId(animalId)?.let { a -> animalDao.update(a.copy(status = "SOLD")) }
        }
        log("LivestockMovement", movementId, "SALE", null, "$species x$quantity $totalMinor")
        incomeId
    }

    suspend fun deleteMovement(id: Long) = inTx {
        val mv = movementDao.byId(id) ?: return@inTx
        val type = MovementType.fromName(mv.type)
        // Guard: deleting an addition must not drive any group/total negative.
        if (MovementType.isAddition(type)) {
            val remaining = movementDao.all().filter { it.id != id }.map { m ->
                MovementSnap(MovementType.fromName(m.type), m.quantity, m.epochDay, m.totalMinor, m.groupId, m.animalId, m.species)
            }
            val byGroup = LivestockCounter.countByGroup(remaining)
            require(byGroup.values.all { it >= 0 }) { "Cannot delete this purchase: later sales/movements depend on it. Delete those first." }
            require(LivestockCounter.signedSum(remaining) >= 0) { "Cannot delete this purchase: later sales/movements depend on it." }
        }
        when (type) {
            MovementType.SALE -> {
                val income = incomeDao.all().firstOrNull { it.id == mv.incomeId }
                if (income != null) deleteIncomeInternal(income) else {
                    if (mv.txId != 0L) txDao.delete(mv.txId)
                    movementDao.delete(id)
                }
            }
            MovementType.PURCHASE -> {
                if (mv.txId != 0L) txDao.delete(mv.txId)
                movementDao.delete(id)
                if (mv.animalId != 0L) animalDao.delete(mv.animalId)
            }
            MovementType.TRANSFER_OUT, MovementType.TRANSFER_IN -> {
                // Delete the matching opposite leg too so counts stay balanced.
                val opposite = movementDao.all().firstOrNull {
                    it.id != id && it.animalId == mv.animalId &&
                        it.epochDay == mv.epochDay && it.quantity == mv.quantity &&
                        ((type == MovementType.TRANSFER_OUT && it.type == MovementType.TRANSFER_IN.name) ||
                            (type == MovementType.TRANSFER_IN && it.type == MovementType.TRANSFER_OUT.name))
                }
                if (opposite != null) movementDao.delete(opposite.id)
                movementDao.delete(id)
            }
            else -> {
                if (mv.animalId != 0L && (type == MovementType.DEATH || type == MovementType.GIVEN_AWAY)) {
                    animalDao.byId(mv.animalId)?.let { a ->
                        if (a.status == "DEAD" || a.status == "GIVEN_AWAY") animalDao.update(a.copy(status = "ACTIVE"))
                    }
                }
                if (mv.txId != 0L) txDao.delete(mv.txId)
                movementDao.delete(id)
            }
        }
        log("LivestockMovement", id, "DELETE", mv, null)
    }

    // ---------------------------------------------------------- health & feed
    private fun healthCategoryKey(type: String): String = when (type) {
        "MEDICINE" -> "medicine"
        else -> "veterinary"
    }

    suspend fun addHealth(record: HealthRecordEntity, createExpense: Boolean): Long = inTx {
        var txId = 0L
        var expenseId = 0L
        if (createExpense && record.costMinor > 0) {
            val key = healthCategoryKey(record.type)
            val cat = categoryDao.allActive().firstOrNull { it.systemKey == key }
            txId = txDao.insert(
                FinancialTransactionEntity(
                    txType = TxType.OPERATING_EXPENSE.name, amountMinor = record.costMinor,
                    epochDay = record.epochDay, categoryId = cat?.id ?: 0L,
                    categoryName = cat?.name ?: "Veterinary services",
                    description = record.description.ifBlank { record.type },
                    partyName = record.vetName, relatedType = "EXPENSE"
                )
            )
            val expenseGroupId = if (record.groupId != 0L) record.groupId
                else if (record.animalId != 0L) animalDao.byId(record.animalId)?.groupId ?: 0L else 0L
            expenseId = expenseDao.insert(
                ExpenseEntity(
                    txId = txId, categoryId = cat?.id ?: 0L, categoryName = cat?.name ?: "Veterinary services",
                    amountMinor = record.costMinor, epochDay = record.epochDay,
                    description = record.description.ifBlank { record.type },
                    supplier = record.vetName, livestockGroupId = expenseGroupId
                )
            )
            txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = expenseId))
        }
        val id = healthDao.insert(record.copy(txId = txId))
        log("HealthRecord", id, "CREATE", null, record.type)
        id
    }

    suspend fun deleteHealth(id: Long) = inTx {
        val rec = healthDao.all().firstOrNull { it.id == id } ?: return@inTx
        if (rec.txId != 0L) {
            val exp = expenseDao.all().firstOrNull { it.txId == rec.txId }
            if (exp != null) expenseDao.delete(exp.id)
            txDao.delete(rec.txId)
        }
        healthDao.delete(id)
        log("HealthRecord", id, "DELETE", rec, null)
    }

    suspend fun addFeed(record: FeedRecordEntity): Long = inTx {
        require(record.costMinor > 0) { "Feed cost must be greater than zero" }
        val cat = categoryDao.allActive().firstOrNull { it.systemKey == "livestock_feed" }
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.OPERATING_EXPENSE.name, amountMinor = record.costMinor,
                epochDay = record.epochDay, categoryId = cat?.id ?: 0L,
                categoryName = cat?.name ?: "Livestock feed",
                description = "Feed: ${record.feedType}", relatedType = "EXPENSE"
            )
        )
        val expId = expenseDao.insert(
            ExpenseEntity(
                txId = txId, categoryId = cat?.id ?: 0L, categoryName = cat?.name ?: "Livestock feed",
                amountMinor = record.costMinor, epochDay = record.epochDay,
                description = "Feed: ${record.feedType}", livestockGroupId = record.groupId, notes = record.notes
            )
        )
        txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = expId))
        val id = feedDao.insert(record.copy(txId = txId))
        log("FeedRecord", id, "CREATE", null, record.feedType)
        id
    }

    suspend fun deleteFeed(id: Long) = inTx {
        val rec = feedDao.all().firstOrNull { it.id == id } ?: return@inTx
        if (rec.txId != 0L) {
            val exp = expenseDao.all().firstOrNull { it.txId == rec.txId }
            if (exp != null) expenseDao.delete(exp.id)
            txDao.delete(rec.txId)
        }
        feedDao.delete(id)
        log("FeedRecord", id, "DELETE", rec, null)
    }

    // ------------------------------------------------------------------- crops
    suspend fun addField(field: FieldEntity): Long = inTx {
        val id = fieldDao.insert(field)
        log("Field", id, "CREATE", null, field.name)
        id
    }

    suspend fun updateField(field: FieldEntity) = inTx {
        val before = fieldDao.byId(field.id)
        fieldDao.update(field)
        log("Field", field.id, "UPDATE", before, field)
    }

    suspend fun deleteField(id: Long) = inTx {
        val before = fieldDao.byId(id)
        fieldDao.delete(id)
        log("Field", id, "DELETE", before, null)
    }

    suspend fun addCropCycle(cycle: CropCycleEntity): Long = inTx {
        val id = cycleDao.insert(cycle)
        log("CropCycle", id, "CREATE", null, cycle.cropName)
        id
    }

    suspend fun updateCropCycle(cycle: CropCycleEntity) = inTx {
        val before = cycleDao.byId(cycle.id)
        cycleDao.update(cycle)
        log("CropCycle", cycle.id, "UPDATE", before, cycle)
    }

    suspend fun deleteCropCycle(id: Long) = inTx {
        val before = cycleDao.byId(id)
        cycleDao.delete(id)
        log("CropCycle", id, "DELETE", before, null)
    }

    suspend fun addHarvest(harvest: HarvestEntity): Long = inTx {
        val id = harvestDao.insert(harvest)
        cycleDao.byId(harvest.cycleId)?.let { c ->
            if (c.status == "GROWING") cycleDao.update(c.copy(status = "HARVESTED", harvestEpochDay = harvest.epochDay))
        }
        log("Harvest", id, "CREATE", null, "${harvest.quantity} ${harvest.unit}")
        id
    }

    suspend fun deleteHarvest(id: Long) = inTx {
        harvestDao.delete(id)
        log("Harvest", id, "DELETE", null, null)
    }

    // ------------------------------------------------------- customers/suppliers
    /**
     * Finds the saved customer with exactly this name (trimmed, single-spaced,
     * case-insensitive) or creates a name-only one. Similar-but-different
     * names are deliberately NOT merged. Returns the customer id (0 if blank).
     */
    suspend fun rememberCustomer(name: String): Long {
        val clean = displayCustomerName(name)
        if (clean.isBlank()) return 0L
        val key = normalizeCustomerKey(clean)
        val existing = customerDao.all().firstOrNull { normalizeCustomerKey(it.name) == key }
        if (existing != null) return existing.id
        return customerDao.insert(CustomerEntity(name = clean))
    }

    /**
     * Saves a customer with phone/notes. If an exact-name customer already
     * exists it is reused (and its phone/notes filled in when provided);
     * a similar-but-different name always creates a new customer.
     */
    suspend fun addCustomer(name: String, phone: String, notes: String): Long = inTx {
        val clean = displayCustomerName(name)
        require(clean.isNotBlank()) { "Customer name is required" }
        val key = normalizeCustomerKey(clean)
        val existing = customerDao.all().firstOrNull { normalizeCustomerKey(it.name) == key }
        if (existing != null) {
            val merged = existing.copy(
                phone = phone.trim().ifBlank { existing.phone },
                notes = notes.trim().ifBlank { existing.notes }
            )
            customerDao.update(merged)
            log("Customer", existing.id, "UPDATE", existing, merged)
            return@inTx existing.id
        }
        val id = customerDao.insert(
            CustomerEntity(name = clean, phone = phone.trim(), notes = notes.trim())
        )
        log("Customer", id, "CREATE", null, clean)
        id
    }

    /** Edits a saved customer; linked invoices pick up the new display name. */
    suspend fun updateCustomer(customer: CustomerEntity) = inTx {
        val before = customerDao.byId(customer.id) ?: throw IllegalArgumentException("Customer not found")
        val clean = displayCustomerName(customer.name)
        require(clean.isNotBlank()) { "Customer name is required" }
        val updated = customer.copy(name = clean, phone = customer.phone.trim(), notes = customer.notes.trim())
        customerDao.update(updated)
        for (inc in incomeDao.all().filter { it.customerId == customer.id && it.customer != clean }) {
            incomeDao.update(inc.copy(customer = clean))
        }
        log("Customer", customer.id, "UPDATE", before, updated)
    }

    suspend fun rememberSupplier(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        if (supplierDao.all().none { it.name.equals(clean, ignoreCase = true) }) {
            supplierDao.insert(SupplierEntity(name = clean))
        }
    }


    // ------------------------------------------------------------ workers & salaries
    suspend fun addWorker(worker: WorkerEntity): Long = inTx {
        require(worker.monthlySalaryMinor >= 0) { "Salary cannot be negative" }
        require(worker.name.isNotBlank()) { "Worker name is required" }
        require(worker.leftEpochDay == 0L || worker.startEpochDay == 0L || worker.leftEpochDay >= worker.startEpochDay) {
            "Leaving date cannot be before the start date"
        }
        val id = workerDao.insert(worker)
        // Seed the salary-rate history so this rate applies from the start date.
        salaryRateDao.insert(
            WorkerSalaryRateEntity(
                workerId = id, amountMinor = worker.monthlySalaryMinor,
                effectiveEpochDay = worker.startEpochDay
            )
        )
        log("Worker", id, "CREATE", null, worker.name)
        id
    }

    suspend fun updateWorker(worker: WorkerEntity, salaryEffectiveEpochDay: Long = Dates.todayEpochDay(), leftEpochDayDefault: Long = Dates.todayEpochDay()) = inTx {
        val before = workerDao.byId(worker.id) ?: throw IllegalArgumentException("Worker not found")
        require(worker.leftEpochDay == 0L || worker.leftEpochDay >= worker.startEpochDay) {
            "Leaving date cannot be before the start date"
        }
        // Marking a worker as Left without a leaving date means they left today.
        val effective = if (worker.status == "LEFT" && worker.leftEpochDay == 0L) {
            worker.copy(leftEpochDay = leftEpochDayDefault)
        } else worker
        workerDao.update(effective)
        // Salary change: record a new rate effective today. Earlier months keep
        // the old rate (see SalaryCalculator.rateForMonth).
        if (effective.monthlySalaryMinor != before.monthlySalaryMinor) {
            val today = salaryEffectiveEpochDay
            val sameDay = salaryRateDao.onDate(worker.id, today)
            if (sameDay != null) {
                salaryRateDao.update(sameDay.copy(amountMinor = effective.monthlySalaryMinor))
            } else {
                salaryRateDao.insert(
                    WorkerSalaryRateEntity(
                        workerId = worker.id, amountMinor = effective.monthlySalaryMinor,
                        effectiveEpochDay = today
                    )
                )
            }
        }
        log("Worker", worker.id, "UPDATE", before, effective)
    }

    suspend fun deleteWorker(id: Long) = inTx {
        val before = workerDao.byId(id) ?: return@inTx
        for (pay in salaryPaymentDao.byWorker(id)) {
            if (pay.expenseId != 0L) expenseDao.delete(pay.expenseId)
            if (pay.txId != 0L) txDao.delete(pay.txId)
            salaryPaymentDao.delete(pay.id)
        }
        salaryRateDao.deleteByWorker(id)
        workerDao.delete(id)
        log("Worker", id, "DELETE", before, null)
    }

    suspend fun salaryPaidForMonth(workerId: Long, monthKey: String): Boolean =
        salaryPaymentDao.forMonth(workerId, monthKey) != null


    /** Due-month salary statement for one worker (see SalaryCalculator).
     *  Unpaid amounts are informational only — they are NOT transactions and
     *  never reduce cash until a payment is recorded. */
    suspend fun salaryStatement(worker: WorkerEntity, todayEpochDay: Long = Dates.todayEpochDay()): List<SalaryCalculator.MonthOwed> {
        val rates = salaryRateDao.byWorker(worker.id).map {
            SalaryCalculator.RatePoint(it.effectiveEpochDay, it.amountMinor)
        }
        val payments = salaryPaymentDao.byWorker(worker.id).map { it.monthKey to it.amountMinor }
        return SalaryCalculator.statement(
            startEpochDay = worker.startEpochDay,
            leftEpochDay = worker.leftEpochDay,
            fallbackMonthlyMinor = worker.monthlySalaryMinor,
            rates = rates,
            payments = payments,
            todayEpochDay = todayEpochDay
        )
    }

    /**
     * Records one worker's salary for one month (yyyy-MM). Creates exactly
     * one OPERATING_EXPENSE transaction + expense row (Workers' salaries),
     * so the payment reduces profit and cash once. Duplicate payment for
     * the same worker + month is rejected (edit/delete the existing one).
     */
    suspend fun recordSalaryPayment(
        workerId: Long, amountMinor: Long, epochDay: Long, monthKey: String,
        paymentMethod: String, notes: String
    ): Long = inTx {
        require(amountMinor > 0) { "Amount must be greater than zero" }
        require(Regex("""\d{4}-\d{2}""").matches(monthKey)) { "Month must be in YYYY-MM format" }
        val worker = workerDao.byId(workerId) ?: throw IllegalArgumentException("Worker not found")
        // Part payments are allowed: several payments may target the same month,
        // but together they cannot exceed that month's salary rate.
        val rates = salaryRateDao.byWorker(workerId).map {
            SalaryCalculator.RatePoint(it.effectiveEpochDay, it.amountMinor)
        }
        val monthRate = SalaryCalculator.rateForMonth(monthKey, rates, worker.monthlySalaryMinor)
        val alreadyPaid = salaryPaymentDao.byWorker(workerId)
            .filter { it.monthKey == monthKey }.sumOf { it.amountMinor }
        require(alreadyPaid < monthRate) {
            "Salary for ${worker.name} in $monthKey is already fully paid"
        }
        require(amountMinor <= monthRate - alreadyPaid) {
            "Payment exceeds the remaining salary for $monthKey (remaining: ${Money.minorToPlain(monthRate - alreadyPaid)})"
        }
        val cat = categoryDao.allActive().firstOrNull { it.systemKey == "salaries" }
        val description = "Salary: ${worker.name} ($monthKey)"
        val txId = txDao.insert(
            FinancialTransactionEntity(
                txType = TxType.OPERATING_EXPENSE.name, amountMinor = amountMinor, epochDay = epochDay,
                categoryId = cat?.id ?: 0L, categoryName = cat?.name ?: "Workers' salaries",
                description = description, partyName = worker.name, paymentMethod = paymentMethod,
                relatedType = "SALARY", notes = notes
            )
        )
        val expenseId = expenseDao.insert(
            ExpenseEntity(
                txId = txId, categoryId = cat?.id ?: 0L, categoryName = cat?.name ?: "Workers' salaries",
                amountMinor = amountMinor, epochDay = epochDay, description = description,
                paymentMethod = paymentMethod, supplier = worker.name, notes = notes
            )
        )
        val id = salaryPaymentDao.insert(
            SalaryPaymentEntity(
                workerId = workerId, amountMinor = amountMinor, epochDay = epochDay, monthKey = monthKey,
                paymentMethod = paymentMethod, txId = txId, expenseId = expenseId, notes = notes
            )
        )
        txDao.update((txDao.byId(txId) ?: error("tx missing")).copy(relatedId = id))
        log("SalaryPayment", id, "CREATE", null, "$monthKey $amountMinor")
        id
    }

    suspend fun updateSalaryPayment(payment: SalaryPaymentEntity) = inTx {
        val before = salaryPaymentDao.byId(payment.id) ?: throw IllegalArgumentException("Salary payment not found")
        require(payment.amountMinor > 0) { "Amount must be greater than zero" }
        require(Regex("""\d{4}-\d{2}""").matches(payment.monthKey)) { "Month must be in YYYY-MM format" }
        val workerW = workerDao.byId(payment.workerId)
        val ratesW = salaryRateDao.byWorker(payment.workerId).map {
            SalaryCalculator.RatePoint(it.effectiveEpochDay, it.amountMinor)
        }
        val monthRateW = SalaryCalculator.rateForMonth(payment.monthKey, ratesW, workerW?.monthlySalaryMinor ?: 0L)
        val paidByOthers = salaryPaymentDao.byWorker(payment.workerId)
            .filter { it.monthKey == payment.monthKey && it.id != payment.id }.sumOf { it.amountMinor }
        require(payment.amountMinor <= monthRateW - paidByOthers) {
            "Payment exceeds the remaining salary for ${payment.monthKey}"
        }
        val worker = workerDao.byId(payment.workerId)
        val description = "Salary: ${worker?.name ?: "Worker"} (${payment.monthKey})"
        salaryPaymentDao.update(payment)
        expenseDao.byId(before.expenseId)?.let { exp ->
            expenseDao.update(
                exp.copy(
                    amountMinor = payment.amountMinor, epochDay = payment.epochDay,
                    description = description, paymentMethod = payment.paymentMethod, notes = payment.notes
                )
            )
        }
        txDao.byId(before.txId)?.let { tx ->
            txDao.update(
                tx.copy(
                    amountMinor = payment.amountMinor, epochDay = payment.epochDay,
                    description = description, paymentMethod = payment.paymentMethod, notes = payment.notes,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        log("SalaryPayment", payment.id, "UPDATE", before, payment)
    }

    suspend fun deleteSalaryPayment(id: Long) = inTx {
        val before = salaryPaymentDao.byId(id) ?: return@inTx
        if (before.expenseId != 0L) expenseDao.delete(before.expenseId)
        if (before.txId != 0L) txDao.delete(before.txId)
        salaryPaymentDao.delete(id)
        log("SalaryPayment", id, "DELETE", before, null)
    }


    /**
     * One-time initial farm records (added 2026-12-31 from the owner's paper
     * receipts and staff list), entered through the normal ledger functions so
     * every record stays consistent:
     *  - Solar panels + water pump investment \$3,044 (receipt #121933,
     *    2026-11-10): \$1,720 cash + \$1,324 on the shop account, recorded as a
     *    supplier loan so cash and the amount owed to the shop are both correct.
     *  - Tractor maintenance expenses: \$31 (2026-12-23) and \$960 (2026-12-11).
     *  - Four workers from 2026-12-01 (only Saleebaan's start date was given;
     *    the same date is used for the others and can be edited in the app).
     * Runs only when no workers/investments/expenses exist yet, and only once
     * (setting flag) — manual records are never duplicated. Returns true if seeded.
     */
    // ------------------------------------------------------------- inventory
    /**
     * Adds a stock item. If [openingQuantity] > 0 an opening IN movement is
     * recorded on [epochDay] so the history explains the starting balance.
     */
    suspend fun addInventoryItem(item: InventoryItemEntity, openingQuantity: Double, epochDay: Long): Long = inTx {
        val id = inventoryItemDao.insert(item.copy(quantity = openingQuantity))
        if (openingQuantity != 0.0) {
            inventoryMovementDao.insert(
                InventoryMovementEntity(
                    itemId = id, type = "IN", quantity = openingQuantity,
                    unitCostMinor = item.unitCostMinor, epochDay = epochDay
                )
            )
        }
        log("inventory_item", id, "CREATE")
        id
    }

    /**
     * Updates an item's details. When [newQuantity] is given and differs from
     * the stored quantity, an ADJUST movement records the stocktake change.
     */
    suspend fun updateInventoryItem(item: InventoryItemEntity, newQuantity: Double?, epochDay: Long) = inTx {
        val existing = inventoryItemDao.byId(item.id) ?: return@inTx
        val qty = newQuantity ?: existing.quantity
        inventoryItemDao.update(item.copy(quantity = qty))
        if (newQuantity != null && newQuantity != existing.quantity) {
            inventoryMovementDao.insert(
                InventoryMovementEntity(
                    itemId = item.id, type = "ADJUST", quantity = newQuantity - existing.quantity,
                    epochDay = epochDay
                )
            )
        }
        log("inventory_item", item.id, "UPDATE")
    }

    suspend fun deleteInventoryItem(id: Long) = inTx {
        inventoryMovementDao.deleteByItem(id)
        inventoryItemDao.delete(id)
        log("inventory_item", id, "DELETE")
    }

    /**
     * Records a stock movement and applies it to the item's quantity:
     * IN adds, OUT subtracts, ADJUST adds the signed delta. An IN movement
     * with a unit cost also updates the item's last-known unit cost.
     * Informational only — purchases are recorded in Expenses/Investments,
     * so no money transaction is created here (no double-counting).
     */
    suspend fun addInventoryMovement(movement: InventoryMovementEntity) = inTx {
        val item = inventoryItemDao.byId(movement.itemId) ?: return@inTx
        inventoryMovementDao.insert(movement)
        val delta = when (movement.type) {
            "OUT" -> -movement.quantity
            else -> movement.quantity
        }
        inventoryItemDao.update(
            item.copy(
                quantity = item.quantity + delta,
                unitCostMinor = if (movement.type == "IN" && movement.unitCostMinor > 0L) movement.unitCostMinor else item.unitCostMinor
            )
        )
        log("inventory_movement", movement.id, "CREATE")
    }

    suspend fun seedInitialFarmDataIfNeeded(): Boolean {
        if (getSetting("initial_data_seeded_v1") == "1") return false
        val existing = loadAll()
        val alreadySeeded = existing.workers.any { it.phone == "0634539291" } ||
            existing.investments.any { it.notes.contains("121933") }
        if (alreadySeeded) {
            setSetting("initial_data_seeded_v1", "1")
            return false
        }
        fun day(y: Int, m: Int, d: Int): Long = java.time.LocalDate.of(y, m, d).toEpochDay()
        val cats = categoryDao.allActive()
        val solarCat = cats.firstOrNull { it.systemKey == "electricity_solar" }
        val repairsCat = cats.firstOrNull { it.systemKey == "repairs" }

        // Workers (monthly salaries; December 2026 is due on 2026-12-31).
        val decStart = day(2026, 12, 1)
        addWorker(WorkerEntity(name = "Saleebaan Barkhad", role = "Farm supervisor", phone = "0634539291", monthlySalaryMinor = 20_000L, startEpochDay = decStart, status = "ACTIVE", notes = ""))
        addWorker(WorkerEntity(name = "Rashid Maxamed", role = "Farm worker", phone = "0634655683", monthlySalaryMinor = 10_000L, startEpochDay = decStart, status = "ACTIVE", notes = ""))
        addWorker(WorkerEntity(name = "Cugaashe", role = "", phone = "0636560563", monthlySalaryMinor = 10_000L, startEpochDay = decStart, status = "ACTIVE", notes = ""))
        addWorker(WorkerEntity(name = "Farxaan", role = "Farm worker", phone = "0639178103", monthlySalaryMinor = 10_000L, startEpochDay = decStart, status = "ACTIVE", notes = ""))

        // Solar panels and water pump (Baab Al Mandab, Borama).
        addInvestment(
            name = "Solar panels and water pump",
            categoryId = solarCat?.id ?: 0L,
            categoryName = solarCat?.name ?: "Electricity and solar systems",
            amountMinor = 304_400L,
            epochDay = day(2026, 11, 10),
            description = "Solar system and water pump purchase",
            supplier = "Baab Al Mandab Bldg Mat & Tools, Borama",
            paymentMethod = "Cash",
            receiptPath = "",
            notes = "Receipt #121933 (printed 15/11/2026, bill to Xaaji Cabdi Xasan): 8x solar panel 620W \$125, solar pump 3000W AC/DC \$830, plus frames, clamps, MC4 connectors, cables and pipes. Paid cash \$1,720; \$1,324 on shop account (recorded as a loan from the shop).",
            createsAsset = false, assetName = "", assetCategory = ""
        )
        addLoan(
            lender = "Baab Al Mandab Bldg Mat & Tools (shop account)",
            principalMinor = 132_400L,
            epochDay = day(2026, 11, 10),
            dueDay = null,
            interestMinor = 0L,
            notes = "Account balance on solar purchase receipt #121933 (total \$3,044; cash paid \$1,720)"
        )

        // Tractor maintenance receipts.
        addExpense(
            categoryId = repairsCat?.id ?: 0L,
            amountMinor = 3_100L,
            epochDay = day(2026, 12, 23),
            description = "Tractor maintenance \u2014 oil filter and spare parts",
            paymentMethod = "Cash",
            supplier = "Birsooc Auto Spare Parts, Borama",
            livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Sales voucher 1784: pin \$20, oil filter \$8, motor part \$3"
        )
        addExpense(
            categoryId = repairsCat?.id ?: 0L,
            amountMinor = 96_000L,
            epochDay = day(2026, 12, 11),
            description = "Tractor maintenance \u2014 spare parts (UK)",
            paymentMethod = "Credit",
            supplier = "Aadan Auto Spare Parts, Borama",
            livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Credit voucher 2965: parts \$983 less \$23 discount = \$960"
        )

        setSetting("initial_data_seeded_v1", "1")
        return true
    }

    /**
     * One-time second batch (added 2027-01-01): December 2026 tractor and
     * farm expenses from the user's receipts and worksheet. Guarded by the
     * "initial_data_batch2_v1" setting plus receipt-number markers in the
     * notes, so it can never double-add. The worksheet's $960 engine-parts
     * line is intentionally NOT added again — it is the same purchase
     * already recorded from the Aadan credit voucher in the first batch.
     */
    suspend fun seedDecember2026Batch2IfNeeded(): Boolean {
        if (getSetting("initial_data_batch2_v1", "") == "1") return false
        val existing = expenseDao.all()
        val alreadySeeded = existing.any { it.notes.contains("#2293") } &&
            existing.any { it.notes.contains("#473") }
        if (alreadySeeded) {
            setSetting("initial_data_batch2_v1", "1")
            return false
        }
        fun day(y: Int, m: Int, d: Int): Long = java.time.LocalDate.of(y, m, d).toEpochDay()
        val cats = categoryDao.allActive()
        fun catId(key: String): Long = cats.firstOrNull { it.systemKey == key }?.id ?: 0L
        val repairs = catId("repairs")
        val pesticides = catId("pesticides")
        val construction = catId("construction")

        // Tractor — from receipts.
        addExpense(
            categoryId = repairs, amountMinor = 2_000L, epochDay = day(2026, 12, 1),
            description = "Tractor lamps (Indho 12V MF) x2", paymentMethod = "Credit",
            supplier = "Auto Spare Parts, Borama", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Credit voucher #2293: 2 x $10. Date partly covered on voucher; recorded as 1/12/2026."
        )
        addExpense(
            categoryId = repairs, amountMinor = 3_800L, epochDay = day(2026, 12, 13),
            description = "Petromin engine oil x2", paymentMethod = "Cash",
            supplier = "Al-Madiina Spare Parts", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Sales voucher #2190: 2 x $19."
        )
        addExpense(
            categoryId = repairs, amountMinor = 1_300L, epochDay = day(2026, 12, 20),
            description = "Tractor tyre tube 900.20 FIRI x1", paymentMethod = "Cash",
            supplier = "Camir General Trading 2, Borama", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Sales receipt #48911: 1 x $13.00."
        )
        addExpense(
            categoryId = repairs, amountMinor = 2_600L, epochDay = day(2026, 12, 21),
            description = "Tractor tyre tubes 900/20 x2", paymentMethod = "Cash",
            supplier = "Camir General Trading 2, Borama", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Sales receipt #50296: 2 x $13.00."
        )
        // Tractor — from the handwritten worksheet (no dates on it; 31/12 used).
        addExpense(
            categoryId = repairs, amountMinor = 40_000L, epochDay = day(2026, 12, 31),
            description = "Tractor engine", paymentMethod = "Cash",
            supplier = "", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Tractor worksheet (Kharashka Cagafta): engine $400 (paid $250 + $100 + $50). No date on worksheet \u2014 edit date if needed."
        )
        addExpense(
            categoryId = repairs, amountMinor = 2_300L, epochDay = day(2026, 12, 31),
            description = "Tractor tank and cap", paymentMethod = "Cash",
            supplier = "", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Tractor worksheet: tank $20 + tank cap $3."
        )
        addExpense(
            categoryId = repairs, amountMinor = 1_500L, epochDay = day(2026, 12, 31),
            description = "Dayib (tractor worksheet item)", paymentMethod = "Cash",
            supplier = "", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Tractor worksheet item listed as 'dayib' $15 \u2014 rename in the app if needed."
        )

        // Farm.
        addExpense(
            categoryId = construction, amountMinor = 1_600L, epochDay = day(2026, 12, 1),
            description = "Paint and brushes", paymentMethod = "Cash",
            supplier = "Building Material, Borama", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Cash voucher #89714: Raas Galan $14 + brush $1 + brush (red) $1. Date partly covered; recorded as 1/12/2026."
        )
        addExpense(
            categoryId = pesticides, amountMinor = 9_200L, epochDay = day(2026, 12, 28),
            description = "Plant chemicals", paymentMethod = "Cash",
            supplier = "Harwa Agricultural Inputs Supply Center, Borama", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Voucher #473, 2 of each: NimoBocide $60, Dekmanlaren $16, Malaten $16 = $92. Voucher also notes '+ $69 Baqi Hare' (total $161) \u2014 the $69 is NOT recorded here."
        )
        addExpense(
            categoryId = pesticides, amountMinor = 2_600L, epochDay = day(2026, 12, 28),
            description = "Plant treatments", paymentMethod = "Cash",
            supplier = "Harwa Agricultural Inputs Supply Center, Borama", livestockGroupId = 0L, cropCycleId = 0L, receiptPath = "",
            notes = "Voucher #474: Ridomel $10 + MaGafe $6 + Profit $10 = $26 (names as written on voucher)."
        )

        setSetting("initial_data_batch2_v1", "1")
        return true
    }

    // ------------------------------------------------------------ backup/restore
    /**
     * Backup = the complete SQLite database file, Base64-wrapped in a small
     * JSON envelope. Restoring replaces the database file and restarts the
     * app so Room re-opens the restored data. Checkpoint WAL first so the
     * file copy is complete and consistent.
     */
    /**
     * Streaming variant of [exportBackupJson]: writes the same JSON envelope
     * directly to [out] without holding the whole database (or its Base64
     * form) in memory at once.
     */
    /** Folder where receipt/animal photos are copied on pick (see PhotoField). */
    fun photoDir(): File = File(context.filesDir, "photos").apply { mkdirs() }

    /** Streams [file] to [out] as Base64 without holding it in memory. */
    private fun writeBase64Streamed(file: File, out: java.io.OutputStream) {
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            var carry = ByteArray(0)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                val data = carry + buf.copyOf(n)
                val full = data.size / 3 * 3
                if (full > 0) out.write(Base64.encode(data.copyOf(full), Base64.NO_WRAP))
                carry = data.copyOfRange(full, data.size)
            }
            if (carry.isNotEmpty()) out.write(Base64.encode(carry, Base64.NO_WRAP))
        }
    }

    private fun jsonEscape(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")

    /**
     * Streaming variant of [exportBackupJson]: writes the JSON envelope
     * directly to [out] without holding the whole database (or its Base64
     * form) in memory. Backup version 2 also embeds every photo in the
     * photos folder (as "photos": {fileName: base64}) so receipt photos
     * survive restore on a new phone. Version 1 backups are still readable
     * by [decodeBackupBytes]/[restoreBackupPhotos] (no photos key = none).
     */
    suspend fun exportBackupTo(out: java.io.OutputStream) {
        checkpoint()
        val dbFile = context.getDatabasePath("farmledger.db")
        require(dbFile.exists()) { "Database file not found" }
        val prefix = "{\"app\":\"FarmLedger\",\"backupVersion\":2,\"createdAt\":" +
            System.currentTimeMillis() + ",\"dbBase64\":\""
        out.write(prefix.toByteArray(Charsets.UTF_8))
        writeBase64Streamed(dbFile, out)
        val photos = photoDir().listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList()
        out.write("\",\"photos\":{".toByteArray(Charsets.UTF_8))
        photos.forEachIndexed { index, photo ->
            if (index > 0) out.write(",".toByteArray(Charsets.UTF_8))
            out.write(("\"" + jsonEscape(photo.name) + "\":\"").toByteArray(Charsets.UTF_8))
            writeBase64Streamed(photo, out)
            out.write("\"".toByteArray(Charsets.UTF_8))
        }
        out.write("}}".toByteArray(Charsets.UTF_8))
        out.flush()
    }

    suspend fun exportBackupJson(): String {
        val buffer = java.io.ByteArrayOutputStream()
        exportBackupTo(buffer)
        return buffer.toString(Charsets.UTF_8.name())
    }

    /**
     * Writes any photos embedded in a backup envelope back into the app's
     * photos folder. File names are reduced to a plain basename (path
     * traversal in a crafted backup cannot escape the folder), and corrupt
     * entries are skipped. Returns how many photos were restored.
     */
    fun restoreBackupPhotos(payload: String): Int {
        val trimmed = payload.trim()
        if (!trimmed.startsWith("{")) return 0
        val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return 0
        val photos = obj.optJSONObject("photos") ?: return 0
        val dir = photoDir()
        var count = 0
        val keys = photos.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val safeName = File(key).name
            if (safeName.isBlank() || safeName == "." || safeName == "..") continue
            val bytes = runCatching { Base64.decode(photos.optString(key), Base64.NO_WRAP) }.getOrNull() ?: continue
            runCatching { File(dir, safeName).writeBytes(bytes) }
            count++
        }
        return count
    }

    private fun checkpoint() {
        try {
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        } catch (e: Exception) {
            // Journal mode may not be WAL; file copy is still valid.
        }
    }

    /** Returns true when the payload was a FarmLedger backup envelope. */
    fun decodeBackupBytes(payload: String): ByteArray {
        val trimmed = payload.trim()
        return if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            require(obj.optString("app") == "FarmLedger") { "This is not a FarmLedger backup file" }
            val b64 = obj.optString("dbBase64")
            require(b64.isNotBlank()) { "Backup file is empty or damaged" }
            Base64.decode(b64, Base64.NO_WRAP)
        } else {
            throw IllegalArgumentException("This does not look like a FarmLedger backup file")
        }
    }

    fun writeRestoredDatabase(bytes: ByteArray, fileNameHint: String = "") {
        require(bytes.isNotEmpty()) { "Backup file is empty" }
        val header = String(bytes.copyOf(minOf(16, bytes.size)), Charsets.US_ASCII)
        require(header.startsWith("SQLite format 3")) { "Selected file is not a valid FarmLedger backup" }
        val dbFile = context.getDatabasePath("farmledger.db")
        dbFile.parentFile?.mkdirs()
        // Remove sidecar files so Room does not replay an old WAL over the restore.
        File(dbFile.path + "-wal").delete()
        File(dbFile.path + "-shm").delete()
        File(dbFile.path + "-journal").delete()
        dbFile.writeBytes(bytes)
    }

    suspend fun closeDatabaseForRestore() {
        try {
            checkpoint()
            db.close()
        } catch (e: Exception) {
            // Already closed.
        }
        FarmDatabase.resetInstance()
    }

    /** Factory for tests: in-memory repository is constructed via the primary constructor. */
    companion object {
        fun inMemory(context: Context, database: FarmDatabase): FarmRepository =
            FarmRepository(context, database)
    }
}
