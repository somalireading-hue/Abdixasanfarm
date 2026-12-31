package com.farmledger.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
        AuditLogEntity::class
    ],
    version = 1,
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

    companion object {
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
