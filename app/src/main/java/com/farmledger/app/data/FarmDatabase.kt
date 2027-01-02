package com.farmledger.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FarmProfileEntity::class,
        AppSettingEntity::class,
        CategoryEntity::class,
        FinancialTransactionEntity::class,
        InvestmentEntity::class,
        FarmAssetEntity::class,
        LivestockGroupEntity::class,
        LivestockAnimalEntity::class,
        LivestockMovementEntity::class,
        HealthRecordEntity::class,
        FeedRecordEntity::class,
        FieldEntity::class,
        CropCycleEntity::class,
        HarvestEntity::class,
        ExpenseEntity::class,
        IncomeEntity::class,
        CustomerEntity::class,
        SupplierEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        PaymentRecordEntity::class,
        AttachmentEntity::class,
        AuditLogEntity::class,
        WorkerEntity::class,
        SalaryPaymentEntity::class,
        WorkerSalaryRateEntity::class,
        InventoryItemEntity::class,
        InventoryMovementEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class FarmDatabase : RoomDatabase() {
    abstract fun profileDao(): FarmProfileDao
    abstract fun settingDao(): AppSettingDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun investmentDao(): InvestmentDao
    abstract fun assetDao(): AssetDao
    abstract fun groupDao(): LivestockGroupDao
    abstract fun animalDao(): LivestockAnimalDao
    abstract fun movementDao(): LivestockMovementDao
    abstract fun healthDao(): HealthDao
    abstract fun feedDao(): FeedDao
    abstract fun fieldDao(): FieldDao
    abstract fun cropCycleDao(): CropCycleDao
    abstract fun harvestDao(): HarvestDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun incomeDao(): IncomeDao
    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun loanDao(): LoanDao
    abstract fun loanPaymentDao(): LoanPaymentDao
    abstract fun paymentRecordDao(): PaymentRecordDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun auditDao(): AuditDao
    abstract fun workerDao(): WorkerDao
    abstract fun salaryPaymentDao(): SalaryPaymentDao
    abstract fun workerSalaryRateDao(): WorkerSalaryRateDao
    abstract fun inventoryItemDao(): InventoryItemDao
    abstract fun inventoryMovementDao(): InventoryMovementDao

    companion object {
        /**
         * v1 -> v2 (Workers): adds worker + salary_payment tables only.
         * Column definitions mirror the entities exactly; no existing data
         * is touched, and no indexes are added on the new tables.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `worker` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `role` TEXT NOT NULL, `phone` TEXT NOT NULL, " +
                        "`monthlySalaryMinor` INTEGER NOT NULL, `startEpochDay` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `salary_payment` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`workerId` INTEGER NOT NULL, `amountMinor` INTEGER NOT NULL, `epochDay` INTEGER NOT NULL, " +
                        "`monthKey` TEXT NOT NULL, `paymentMethod` TEXT NOT NULL, `txId` INTEGER NOT NULL, " +
                        "`expenseId` INTEGER NOT NULL, `notes` TEXT NOT NULL)"
                )
            }
        }


        /**
         * v2 -> v3 (salary owed): adds worker.leftEpochDay (0 = still working)
         * and the worker_salary_rate history table, backfilling one initial
         * rate per existing worker from their current monthly salary.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `worker` ADD COLUMN `leftEpochDay` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `worker_salary_rate` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`workerId` INTEGER NOT NULL, `amountMinor` INTEGER NOT NULL, `effectiveEpochDay` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO `worker_salary_rate` (`workerId`, `amountMinor`, `effectiveEpochDay`) " +
                        "SELECT `id`, `monthlySalaryMinor`, `startEpochDay` FROM `worker`"
                )
            }
        }

        /**
         * v3 -> v4 (inventory): adds the inventory_item and inventory_movement
         * tables for tracking consumables (fertilizer, fuel) and durable tools
         * (shovels, axes, buckets). Existing data is untouched.
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `inventory_item` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `kind` TEXT NOT NULL, `unit` TEXT NOT NULL, `quantity` REAL NOT NULL, " +
                        "`unitCostMinor` INTEGER NOT NULL, `lowStockThreshold` REAL NOT NULL, `location` TEXT NOT NULL, " +
                        "`notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `inventory_movement` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`itemId` INTEGER NOT NULL, `type` TEXT NOT NULL, `quantity` REAL NOT NULL, " +
                        "`unitCostMinor` INTEGER NOT NULL, `epochDay` INTEGER NOT NULL, `notes` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        /**
         * v4 -> v5 (customers + invoice IDs): adds income.customerId (saved
         * customer link, 0 = unlinked) and income.invoiceId (permanent
         * AHT-YYYY-NNNN number, blank until the repository backfills it).
         * Existing rows keep all data; invoice numbers and customer links
         * are filled in by FarmRepository on first load.
         */
        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `income` ADD COLUMN `customerId` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `income` ADD COLUMN `invoiceId` TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var instance: FarmDatabase? = null

        fun resetInstance() {
            synchronized(this) { instance = null }
        }

        fun get(context: Context): FarmDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FarmDatabase::class.java,
                    "farmledger.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    // NOTE: no destructive migration fallback — schema changes ship
                    // with explicit migrations so farm history is never wiped.
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Seed built-in categories + single farm profile row.
                            db.execSQL(
                                "INSERT INTO farm_profile (id, name, ownerName, location, currencyCode, currencySymbol, openingCashMinor, createdAt) " +
                                    "VALUES (1, 'My Farm', '', '', 'USD', '$', 0, ${System.currentTimeMillis()})"
                            )
                            for (c in SeedData.seedCategories()) {
                                db.execSQL(
                                    "INSERT INTO category (name, kind, systemKey, isCustom, active, sortOrder) VALUES (?, ?, ?, 0, 1, ?)",
                                    arrayOf<Any>(c.name, c.kind, c.systemKey, c.sortOrder)
                                )
                            }
                        }
                    })
                    .build()
                    .also { instance = it }
            }
    }
}
