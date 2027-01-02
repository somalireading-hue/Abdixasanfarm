package com.farmledger.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entities for FarmLedger (SQLite, offline).
 *
 * Money is always Long minor units (hundredths). Dates are epoch days
 * (java.time.LocalDate.toEpochDay()); nullable Long = not set.
 * No foreign-key cascades: financial/livestock history is never silently
 * deleted by deleting a parent row. Relationships are validated in the
 * repository layer.
 */

@Entity(tableName = "farm_profile")
data class FarmProfileEntity(
    @PrimaryKey val id: Long = 1L,
    val name: String = "My Farm",
    val ownerName: String = "",
    val location: String = "",
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val openingCashMinor: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_setting")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String
)

/** kind: EXPENSE, INCOME, INVESTMENT. systemKey is a stable machine key for built-ins. */
@Entity(tableName = "category", indices = [Index(value = ["kind", "name"])])
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val kind: String,
    val systemKey: String = "",
    val isCustom: Boolean = false,
    val active: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "financial_transaction",
    indices = [Index("txType"), Index("epochDay"), Index("categoryId")]
)
data class FinancialTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val txType: String, // TxType.name
    val amountMinor: Long, // cash magnitude moved; direction implied by type
    val epochDay: Long,
    val categoryId: Long = 0L,
    val categoryName: String = "",
    val description: String = "",
    val partyName: String = "",
    val paymentMethod: String = "Cash",
    val relatedType: String = "", // EXPENSE, INCOME, INVESTMENT, LOAN, ANIMAL...
    val relatedId: Long = 0L,
    val receiptPath: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "investment", indices = [Index("epochDay"), Index("txId")])
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val txId: Long = 0L,
    val name: String,
    val categoryId: Long = 0L,
    val categoryName: String = "",
    val amountMinor: Long,
    val epochDay: Long,
    val description: String = "",
    val supplier: String = "",
    val paymentMethod: String = "Cash",
    val receiptPath: String = "",
    val notes: String = "",
    val createsAsset: Boolean = false,
    val assetId: Long = 0L
)

@Entity(tableName = "farm_asset", indices = [Index("status")])
data class FarmAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String = "",
    val purchaseEpochDay: Long = 0L,
    val purchaseCostMinor: Long = 0L,
    val currentValueMinor: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE, SOLD, DISPOSED
    val notes: String = "",
    val txId: Long = 0L,
    val investmentId: Long = 0L
)

@Entity(tableName = "livestock_group")
data class LivestockGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val species: String,
    val breed: String = "",
    val location: String = "",
    val estimatedValuePerHeadMinor: Long = 0L,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "livestock_animal",
    indices = [Index("groupId"), Index("status"), Index("species")]
)
data class LivestockAnimalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val tag: String = "",
    val species: String,
    val breed: String = "",
    val sex: String = "Unknown", // Male, Female, Unknown
    val birthEpochDay: Long? = null,
    val estimatedAge: String = "",
    val purchaseEpochDay: Long = 0L,
    val purchasePriceMinor: Long = 0L,
    val currentValueMinor: Long = 0L,
    val weightValue: Double = 0.0,
    val weightUnit: String = "kg",
    val groupId: Long = 0L,
    val location: String = "",
    val healthStatus: String = "Healthy",
    val status: String = "ACTIVE", // ACTIVE, SOLD, DEAD, GIVEN_AWAY
    val photoPath: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "livestock_movement",
    indices = [Index("groupId"), Index("animalId"), Index("epochDay"), Index("type")]
)
data class LivestockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val animalId: Long = 0L,
    val groupId: Long = 0L,
    val type: String, // MovementType.name
    val quantity: Int,
    val epochDay: Long,
    val unitPriceMinor: Long = 0L,
    val totalMinor: Long = 0L,
    val species: String = "",
    val partyName: String = "",
    val txId: Long = 0L,
    val incomeId: Long = 0L,
    val fromGroupId: Long = 0L,
    val toGroupId: Long = 0L,
    val notes: String = ""
)

@Entity(tableName = "health_record", indices = [Index("animalId"), Index("groupId")])
data class HealthRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val animalId: Long = 0L,
    val groupId: Long = 0L,
    val type: String, // VET_VISIT, MEDICINE, VACCINATION, TREATMENT, DISEASE
    val epochDay: Long,
    val nextDueEpochDay: Long? = null,
    val description: String = "",
    val costMinor: Long = 0L,
    val vetName: String = "",
    val txId: Long = 0L,
    val notes: String = ""
)

@Entity(tableName = "feed_record", indices = [Index("groupId"), Index("epochDay")])
data class FeedRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupId: Long = 0L,
    val feedType: String = "",
    val quantity: Double = 0.0,
    val unit: String = "kg",
    val costMinor: Long = 0L,
    val epochDay: Long,
    val txId: Long = 0L,
    val notes: String = ""
)

@Entity(tableName = "field")
data class FieldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sizeValue: Double = 0.0,
    val sizeUnit: String = "acres",
    val location: String = "",
    val notes: String = ""
)

@Entity(tableName = "crop_cycle", indices = [Index("fieldId")])
data class CropCycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fieldId: Long = 0L,
    val cropName: String,
    val plantingEpochDay: Long = 0L,
    val harvestEpochDay: Long? = null,
    val status: String = "GROWING", // GROWING, HARVESTED, CLOSED
    val notes: String = ""
)

@Entity(tableName = "harvest", indices = [Index("cycleId"), Index("epochDay")])
data class HarvestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cycleId: Long,
    val epochDay: Long,
    val quantity: Double = 0.0,
    val unit: String = "kg",
    val notes: String = ""
)

@Entity(
    tableName = "expense",
    indices = [Index("epochDay"), Index("categoryId"), Index("cropCycleId"), Index("livestockGroupId")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val txId: Long = 0L,
    val categoryId: Long = 0L,
    val categoryName: String = "",
    val amountMinor: Long,
    val epochDay: Long,
    val description: String = "",
    val paymentMethod: String = "Cash",
    val supplier: String = "",
    val livestockGroupId: Long = 0L,
    val cropCycleId: Long = 0L,
    val receiptPath: String = "",
    val notes: String = ""
)

@Entity(tableName = "income", indices = [Index("epochDay"), Index("categoryId"), Index("cropCycleId")])
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val txId: Long = 0L,
    val categoryId: Long = 0L,
    val categoryName: String = "",
    val categoryKey: String = "",
    val product: String = "",
    val quantity: Double = 0.0,
    val unit: String = "",
    val unitPriceMinor: Long = 0L,
    val totalMinor: Long,
    val amountReceivedMinor: Long = 0L,
    val epochDay: Long,
    val customer: String = "",
    val paymentMethod: String = "Cash",
    val receiptPath: String = "",
    val notes: String = "",
    val livestockMovementId: Long = 0L,
    val livestockGroupId: Long = 0L,
    val livestockAnimalId: Long = 0L,
    val cropCycleId: Long = 0L,
    // Saved customer (0 = none / not linked yet). The free-text [customer]
    // name is kept in sync for display, search and old backups.
    @ColumnInfo(defaultValue = "0") val customerId: Long = 0L,
    // Permanent printable invoice number, e.g. AHT-2027-0001. Assigned once
    // (never reused, survives edits and deletions of other records).
    @ColumnInfo(defaultValue = "") val invoiceId: String = ""
) {
    val outstandingMinor: Long get() = (totalMinor - amountReceivedMinor).coerceAtLeast(0L)
}

@Entity(tableName = "customer")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val notes: String = ""
)

@Entity(tableName = "supplier")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val notes: String = ""
)

@Entity(tableName = "loan")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val lender: String,
    val principalMinor: Long,
    val epochDay: Long,
    val dueEpochDay: Long? = null,
    val interestMinor: Long = 0L,
    val notes: String = "",
    val txId: Long = 0L
)

@Entity(tableName = "loan_payment", indices = [Index("loanId")])
data class LoanPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val loanId: Long,
    val amountMinor: Long,
    val epochDay: Long,
    val paymentMethod: String = "Cash",
    val txId: Long = 0L,
    val notes: String = ""
)

/** Additional cash received against an income record that was partly outstanding. */
@Entity(tableName = "payment_record", indices = [Index("incomeId")])
data class PaymentRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val incomeId: Long,
    val amountMinor: Long,
    val epochDay: Long,
    val paymentMethod: String = "Cash",
    val txId: Long = 0L,
    val notes: String = ""
)

@Entity(tableName = "attachment", indices = [Index("entityType"), Index("entityId")])
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entityType: String,
    val entityId: Long,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_log", indices = [Index("createdAt")])
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entityType: String,
    val entityId: Long = 0L,
    val action: String, // CREATE, UPDATE, DELETE
    val beforeJson: String = "",
    val afterJson: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/** Built-in category seeds (display names are English defaults; users can add their own). */
object SeedData {
    val expenseCategories: List<Pair<String, String>> = listOf(
        "livestock_feed" to "Livestock feed",
        "veterinary" to "Veterinary services",
        "medicine" to "Medicine",
        "seeds" to "Seeds",
        "fertilizers" to "Fertilizers",
        "pesticides" to "Pesticides",
        "fuel" to "Fuel",
        "water" to "Water",
        "electricity" to "Electricity",
        "salaries" to "Workers' salaries",
        "casual_labour" to "Casual labour",
        "transportation" to "Transportation",
        "repairs" to "Repairs and maintenance",
        "equipment" to "Equipment",
        "construction" to "Construction",
        "irrigation" to "Irrigation",
        "rent" to "Rent",
        "other_expense" to "Other expenses"
    )

    val incomeCategories: List<Pair<String, String>> = listOf(
        "livestock_sales" to "Livestock sales",
        "milk_sales" to "Milk sales",
        "meat_sales" to "Meat sales",
        "eggs" to "Eggs",
        "animal_products" to "Wool / animal products",
        "crop_sales" to "Crop sales",
        "feed_sales" to "Hay & feed sales",
        "agri_products" to "Other agricultural products",
        "other_income" to "Other income"
    )

    val investmentCategories: List<Pair<String, String>> = listOf(
        "land_purchase" to "Land purchase",
        "land_preparation" to "Land preparation",
        "irrigation_systems" to "Irrigation systems",
        "wells_water" to "Wells and water systems",
        "fencing" to "Fencing",
        "farm_buildings" to "Farm buildings",
        "storage" to "Storage facilities",
        "machinery" to "Tractors and machinery",
        "vehicles" to "Vehicles",
        "electricity_solar" to "Electricity and solar systems",
        "tools" to "Tools and equipment",
        "breeding_livestock" to "Livestock for breeding/production",
        "other_investment" to "Other investments"
    )

    val species: List<String> = listOf("Cattle", "Camel", "Goat", "Sheep", "Chicken", "Other")

    val paymentMethods: List<String> = listOf("Cash", "Mobile money", "Bank transfer", "Credit", "Other")

    val units: List<String> = listOf(
        "kg", "g", "litres", "bags", "sacks", "acres", "hectares", "animals", "dozen", "tonnes", "pieces"
    )

    fun seedCategories(): List<CategoryEntity> {
        val out = mutableListOf<CategoryEntity>()
        var order = 0
        expenseCategories.forEach { (key, name) ->
            out.add(CategoryEntity(name = name, kind = "EXPENSE", systemKey = key, sortOrder = order++))
        }
        order = 0
        incomeCategories.forEach { (key, name) ->
            out.add(CategoryEntity(name = name, kind = "INCOME", systemKey = key, sortOrder = order++))
        }
        order = 0
        investmentCategories.forEach { (key, name) ->
            out.add(CategoryEntity(name = name, kind = "INVESTMENT", systemKey = key, sortOrder = order++))
        }
        return out
    }
}

/** A farm worker paid a monthly salary. Added in schema v2. */
@Entity(tableName = "worker")
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val role: String = "",
    val phone: String = "",
    val monthlySalaryMinor: Long = 0L,
    val startEpochDay: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE, LEFT
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    // 0 = still working here. Last column so the v2->v3 ADD COLUMN migration aligns.
    @ColumnInfo(defaultValue = "0") val leftEpochDay: Long = 0L
)

/**
 * One monthly salary payment for a worker. monthKey is "yyyy-MM" (the month
 * being paid for). Each payment creates exactly one OPERATING_EXPENSE
 * transaction (category: Workers' salaries) + one expense row, so salaries
 * flow through profit/cash like any other operating expense — once only.
 */
@Entity(tableName = "salary_payment")
data class SalaryPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workerId: Long,
    val amountMinor: Long,
    val epochDay: Long,
    val monthKey: String,
    val paymentMethod: String = "Cash",
    val txId: Long = 0L,
    val expenseId: Long = 0L,
    val notes: String = ""
)


/**
 * Salary rate history for one worker: the monthly salary amount that became
 * effective on [effectiveEpochDay]. A month's salary is the latest rate
 * effective on or before that month's last day, so raising a salary never
 * rewrites earlier unpaid months (they keep the old rate).
 */
@Entity(tableName = "worker_salary_rate")
data class WorkerSalaryRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workerId: Long,
    val amountMinor: Long,
    val effectiveEpochDay: Long
)

/**
 * One stock item tracked in Inventory.
 * [kind] is CONSUMABLE for things used up (fertilizer, petrol, diesel, feed)
 * or DURABLE for long-lasting tools (shovels, axes, buckets).
 * [quantity] is the amount currently in stock, in [unit]s.
 * [lowStockThreshold] > 0 enables the low-stock warning at/below that amount.
 */
@Entity(tableName = "inventory_item")
data class InventoryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val kind: String = "CONSUMABLE",
    val unit: String = "piece",
    val quantity: Double = 0.0,
    val unitCostMinor: Long = 0L,
    val lowStockThreshold: Double = 0.0,
    val location: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * One stock movement: IN = added to stock, OUT = used/taken out,
 * ADJUST = stocktake correction ([quantity] is the signed change).
 * Movements are informational only — buying stock is still recorded in
 * Expenses/Investments, so nothing is double-counted in the money ledger.
 */
@Entity(tableName = "inventory_movement")
data class InventoryMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemId: Long,
    val type: String,
    val quantity: Double = 0.0,
    val unitCostMinor: Long = 0L,
    val epochDay: Long,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
