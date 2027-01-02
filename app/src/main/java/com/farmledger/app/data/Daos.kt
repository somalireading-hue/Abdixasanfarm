package com.farmledger.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmProfileDao {
    @Query("SELECT * FROM farm_profile WHERE id = 1")
    fun observe(): Flow<FarmProfileEntity?>

    @Query("SELECT * FROM farm_profile WHERE id = 1")
    suspend fun get(): FarmProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: FarmProfileEntity)
}

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_setting WHERE `key` = :key")
    suspend fun get(key: String): AppSettingEntity?

    @Query("SELECT * FROM app_setting")
    suspend fun all(): List<AppSettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(setting: AppSettingEntity)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM category WHERE active = 1 ORDER BY kind, sortOrder, name")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM category WHERE active = 1 ORDER BY sortOrder, name")
    suspend fun allActive(): List<CategoryEntity>

    @Query("SELECT * FROM category ORDER BY kind, sortOrder, name")
    suspend fun all(): List<CategoryEntity>

    @Query("SELECT * FROM category WHERE id = :id")
    suspend fun byId(id: Long): CategoryEntity?

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("UPDATE category SET active = 0 WHERE id = :id")
    suspend fun deactivate(id: Long)

    @Query("DELETE FROM category WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM category")
    suspend fun count(): Int
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM financial_transaction ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<FinancialTransactionEntity>>

    @Query("SELECT * FROM financial_transaction ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<FinancialTransactionEntity>

    @Query("SELECT * FROM financial_transaction WHERE id = :id")
    suspend fun byId(id: Long): FinancialTransactionEntity?

    @Insert
    suspend fun insert(tx: FinancialTransactionEntity): Long

    @Update
    suspend fun update(tx: FinancialTransactionEntity)

    @Query("DELETE FROM financial_transaction WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface InvestmentDao {
    @Query("SELECT * FROM investment ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<InvestmentEntity>>

    @Query("SELECT * FROM investment ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<InvestmentEntity>

    @Query("SELECT * FROM investment WHERE id = :id")
    suspend fun byId(id: Long): InvestmentEntity?

    @Insert
    suspend fun insert(item: InvestmentEntity): Long

    @Update
    suspend fun update(item: InvestmentEntity)

    @Query("DELETE FROM investment WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface AssetDao {
    @Query("SELECT * FROM farm_asset ORDER BY purchaseEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<FarmAssetEntity>>

    @Query("SELECT * FROM farm_asset ORDER BY purchaseEpochDay DESC, id DESC")
    suspend fun all(): List<FarmAssetEntity>

    @Query("SELECT * FROM farm_asset WHERE id = :id")
    suspend fun byId(id: Long): FarmAssetEntity?

    @Insert
    suspend fun insert(asset: FarmAssetEntity): Long

    @Update
    suspend fun update(asset: FarmAssetEntity)

    @Query("DELETE FROM farm_asset WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LivestockGroupDao {
    @Query("SELECT * FROM livestock_group ORDER BY species, name")
    fun observeAll(): Flow<List<LivestockGroupEntity>>

    @Query("SELECT * FROM livestock_group ORDER BY species, name")
    suspend fun all(): List<LivestockGroupEntity>

    @Query("SELECT * FROM livestock_group WHERE id = :id")
    suspend fun byId(id: Long): LivestockGroupEntity?

    @Insert
    suspend fun insert(group: LivestockGroupEntity): Long

    @Update
    suspend fun update(group: LivestockGroupEntity)

    @Query("DELETE FROM livestock_group WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LivestockAnimalDao {
    @Query("SELECT * FROM livestock_animal ORDER BY species, tag, id DESC")
    fun observeAll(): Flow<List<LivestockAnimalEntity>>

    @Query("SELECT * FROM livestock_animal ORDER BY species, tag, id DESC")
    suspend fun all(): List<LivestockAnimalEntity>

    @Query("SELECT * FROM livestock_animal WHERE id = :id")
    suspend fun byId(id: Long): LivestockAnimalEntity?

    @Query("SELECT * FROM livestock_animal WHERE groupId = :groupId ORDER BY id DESC")
    suspend fun byGroup(groupId: Long): List<LivestockAnimalEntity>

    @Insert
    suspend fun insert(animal: LivestockAnimalEntity): Long

    @Update
    suspend fun update(animal: LivestockAnimalEntity)

    @Query("DELETE FROM livestock_animal WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LivestockMovementDao {
    @Query("SELECT * FROM livestock_movement ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<LivestockMovementEntity>>

    @Query("SELECT * FROM livestock_movement ORDER BY epochDay ASC, id ASC")
    suspend fun all(): List<LivestockMovementEntity>

    @Query("SELECT * FROM livestock_movement WHERE id = :id")
    suspend fun byId(id: Long): LivestockMovementEntity?

    @Query("SELECT * FROM livestock_movement WHERE groupId = :groupId ORDER BY epochDay DESC, id DESC")
    suspend fun byGroup(groupId: Long): List<LivestockMovementEntity>

    @Insert
    suspend fun insert(movement: LivestockMovementEntity): Long

    @Update
    suspend fun update(movement: LivestockMovementEntity)

    @Query("DELETE FROM livestock_movement WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface HealthDao {
    @Query("SELECT * FROM health_record ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<HealthRecordEntity>>

    @Query("SELECT * FROM health_record ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<HealthRecordEntity>

    @Insert
    suspend fun insert(record: HealthRecordEntity): Long

    @Update
    suspend fun update(record: HealthRecordEntity)

    @Query("DELETE FROM health_record WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface FeedDao {
    @Query("SELECT * FROM feed_record ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<FeedRecordEntity>>

    @Query("SELECT * FROM feed_record ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<FeedRecordEntity>

    @Insert
    suspend fun insert(record: FeedRecordEntity): Long

    @Update
    suspend fun update(record: FeedRecordEntity)

    @Query("DELETE FROM feed_record WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface FieldDao {
    @Query("SELECT * FROM field ORDER BY name")
    fun observeAll(): Flow<List<FieldEntity>>

    @Query("SELECT * FROM field ORDER BY name")
    suspend fun all(): List<FieldEntity>

    @Query("SELECT * FROM field WHERE id = :id")
    suspend fun byId(id: Long): FieldEntity?

    @Insert
    suspend fun insert(field: FieldEntity): Long

    @Update
    suspend fun update(field: FieldEntity)

    @Query("DELETE FROM field WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface CropCycleDao {
    @Query("SELECT * FROM crop_cycle ORDER BY plantingEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<CropCycleEntity>>

    @Query("SELECT * FROM crop_cycle ORDER BY plantingEpochDay DESC, id DESC")
    suspend fun all(): List<CropCycleEntity>

    @Query("SELECT * FROM crop_cycle WHERE id = :id")
    suspend fun byId(id: Long): CropCycleEntity?

    @Insert
    suspend fun insert(cycle: CropCycleEntity): Long

    @Update
    suspend fun update(cycle: CropCycleEntity)

    @Query("DELETE FROM crop_cycle WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface HarvestDao {
    @Query("SELECT * FROM harvest ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<HarvestEntity>

    @Query("SELECT * FROM harvest WHERE cycleId = :cycleId ORDER BY epochDay DESC")
    suspend fun byCycle(cycleId: Long): List<HarvestEntity>

    @Insert
    suspend fun insert(harvest: HarvestEntity): Long

    @Update
    suspend fun update(harvest: HarvestEntity)

    @Query("DELETE FROM harvest WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expense ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expense ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<ExpenseEntity>

    @Query("SELECT * FROM expense WHERE id = :id")
    suspend fun byId(id: Long): ExpenseEntity?

    @Query("SELECT * FROM expense WHERE cropCycleId = :cycleId ORDER BY epochDay DESC")
    suspend fun byCycle(cycleId: Long): List<ExpenseEntity>

    @Query("SELECT * FROM expense WHERE livestockGroupId = :groupId ORDER BY epochDay DESC")
    suspend fun byGroup(groupId: Long): List<ExpenseEntity>

    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Query("DELETE FROM expense WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM income ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM income ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<IncomeEntity>

    @Query("SELECT * FROM income WHERE id = :id")
    suspend fun byId(id: Long): IncomeEntity?

    @Query("SELECT * FROM income WHERE cropCycleId = :cycleId ORDER BY epochDay DESC")
    suspend fun byCycle(cycleId: Long): List<IncomeEntity>

    @Insert
    suspend fun insert(income: IncomeEntity): Long

    @Update
    suspend fun update(income: IncomeEntity)

    @Query("DELETE FROM income WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customer ORDER BY name")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customer ORDER BY name")
    suspend fun all(): List<CustomerEntity>

    @Query("SELECT * FROM customer WHERE id = :id")
    suspend fun byId(id: Long): CustomerEntity?

    @Insert
    suspend fun insert(customer: CustomerEntity): Long

    @Update
    suspend fun update(customer: CustomerEntity)

    @Query("DELETE FROM customer WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SupplierDao {
    @Query("SELECT * FROM supplier ORDER BY name")
    fun observeAll(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM supplier ORDER BY name")
    suspend fun all(): List<SupplierEntity>

    @Insert
    suspend fun insert(supplier: SupplierEntity): Long

    @Update
    suspend fun update(supplier: SupplierEntity)

    @Query("DELETE FROM supplier WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loan ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loan ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<LoanEntity>

    @Query("SELECT * FROM loan WHERE id = :id")
    suspend fun byId(id: Long): LoanEntity?

    @Insert
    suspend fun insert(loan: LoanEntity): Long

    @Update
    suspend fun update(loan: LoanEntity)

    @Query("DELETE FROM loan WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LoanPaymentDao {
    @Query("SELECT * FROM loan_payment ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<LoanPaymentEntity>

    @Query("SELECT * FROM loan_payment WHERE loanId = :loanId ORDER BY epochDay DESC")
    suspend fun byLoan(loanId: Long): List<LoanPaymentEntity>

    @Insert
    suspend fun insert(payment: LoanPaymentEntity): Long

    @Update
    suspend fun update(payment: LoanPaymentEntity)

    @Query("DELETE FROM loan_payment WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PaymentRecordDao {
    @Query("SELECT * FROM payment_record ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<PaymentRecordEntity>

    @Query("SELECT * FROM payment_record WHERE incomeId = :incomeId ORDER BY epochDay DESC")
    suspend fun byIncome(incomeId: Long): List<PaymentRecordEntity>

    @Insert
    suspend fun insert(payment: PaymentRecordEntity): Long

    @Query("DELETE FROM payment_record WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachment WHERE entityType = :type AND entityId = :entityId")
    suspend fun forEntity(type: String, entityId: Long): List<AttachmentEntity>

    @Insert
    suspend fun insert(attachment: AttachmentEntity): Long

    @Query("DELETE FROM attachment WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM audit_log ORDER BY createdAt DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_log ORDER BY createdAt DESC, id DESC LIMIT :limit")
    suspend fun recent(limit: Int = 200): List<AuditLogEntity>

    @Insert
    suspend fun insert(log: AuditLogEntity): Long
}

@Dao
interface WorkerDao {
    @Query("SELECT * FROM worker ORDER BY status, name")
    fun observeAll(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM worker ORDER BY status, name")
    suspend fun all(): List<WorkerEntity>

    @Query("SELECT * FROM worker WHERE id = :id")
    suspend fun byId(id: Long): WorkerEntity?

    @Insert
    suspend fun insert(worker: WorkerEntity): Long

    @Update
    suspend fun update(worker: WorkerEntity)

    @Query("DELETE FROM worker WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SalaryPaymentDao {
    @Query("SELECT * FROM salary_payment ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<SalaryPaymentEntity>>

    @Query("SELECT * FROM salary_payment ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<SalaryPaymentEntity>

    @Query("SELECT * FROM salary_payment WHERE id = :id")
    suspend fun byId(id: Long): SalaryPaymentEntity?

    @Query("SELECT * FROM salary_payment WHERE workerId = :workerId ORDER BY epochDay DESC, id DESC")
    suspend fun byWorker(workerId: Long): List<SalaryPaymentEntity>

    @Query("SELECT * FROM salary_payment WHERE workerId = :workerId AND monthKey = :monthKey LIMIT 1")
    suspend fun forMonth(workerId: Long, monthKey: String): SalaryPaymentEntity?

    @Insert
    suspend fun insert(payment: SalaryPaymentEntity): Long

    @Update
    suspend fun update(payment: SalaryPaymentEntity)

    @Query("DELETE FROM salary_payment WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface WorkerSalaryRateDao {
    @Query("SELECT * FROM worker_salary_rate ORDER BY workerId, effectiveEpochDay, id")
    suspend fun all(): List<WorkerSalaryRateEntity>

    @Query("SELECT * FROM worker_salary_rate WHERE workerId = :workerId ORDER BY effectiveEpochDay, id")
    suspend fun byWorker(workerId: Long): List<WorkerSalaryRateEntity>

    @Query("SELECT * FROM worker_salary_rate WHERE workerId = :workerId AND effectiveEpochDay = :effectiveEpochDay LIMIT 1")
    suspend fun onDate(workerId: Long, effectiveEpochDay: Long): WorkerSalaryRateEntity?

    @Insert
    suspend fun insert(rate: WorkerSalaryRateEntity): Long

    @Update
    suspend fun update(rate: WorkerSalaryRateEntity)

    @Query("DELETE FROM worker_salary_rate WHERE workerId = :workerId")
    suspend fun deleteByWorker(workerId: Long)
}

@Dao
interface InventoryItemDao {
    @Query("SELECT * FROM inventory_item ORDER BY name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_item ORDER BY name COLLATE NOCASE, id")
    suspend fun all(): List<InventoryItemEntity>

    @Query("SELECT * FROM inventory_item WHERE id = :id")
    suspend fun byId(id: Long): InventoryItemEntity?

    @Insert
    suspend fun insert(item: InventoryItemEntity): Long

    @Update
    suspend fun update(item: InventoryItemEntity)

    @Query("DELETE FROM inventory_item WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface InventoryMovementDao {
    @Query("SELECT * FROM inventory_movement ORDER BY epochDay DESC, id DESC")
    suspend fun all(): List<InventoryMovementEntity>

    @Query("SELECT * FROM inventory_movement WHERE itemId = :itemId ORDER BY epochDay DESC, id DESC")
    suspend fun byItem(itemId: Long): List<InventoryMovementEntity>

    @Insert
    suspend fun insert(movement: InventoryMovementEntity): Long

    @Query("DELETE FROM inventory_movement WHERE itemId = :itemId")
    suspend fun deleteByItem(itemId: Long)
}
