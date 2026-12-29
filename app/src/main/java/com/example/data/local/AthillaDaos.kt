package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BabyProfileDao {
    @Query("SELECT * FROM baby_profile WHERE id = 1")
    fun observeProfile(): Flow<BabyProfileEntity?>

    @Query("SELECT * FROM baby_profile WHERE id = 1")
    suspend fun getProfileOnce(): BabyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: BabyProfileEntity)

    @Query("DELETE FROM baby_profile")
    suspend fun clearAll()
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_records ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<RoutineRecordEntity>>

    @Query("SELECT * FROM routine_records ORDER BY timestampMillis DESC")
    suspend fun getAllOnce(): List<RoutineRecordEntity>

    @Query("SELECT * FROM routine_records WHERE timestampMillis >= :startOfDay AND timestampMillis < :endOfDay ORDER BY timestampMillis DESC")
    fun observeForDay(startOfDay: Long, endOfDay: Long): Flow<List<RoutineRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: RoutineRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<RoutineRecordEntity>)

    @Delete
    suspend fun delete(record: RoutineRecordEntity)

    @Query("DELETE FROM routine_records")
    suspend fun clearAll()
}

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<DiaryEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DiaryEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DiaryEntryEntity>)

    @Delete
    suspend fun delete(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM diary_entries")
    suspend fun clearAll()
}

@Dao
interface DiaryAlbumDao {
    @Query("SELECT * FROM diary_albums ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<DiaryAlbumEntity>>

    @Query("SELECT * FROM diary_albums ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<DiaryAlbumEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(album: DiaryAlbumEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(albums: List<DiaryAlbumEntity>)

    @Delete
    suspend fun delete(album: DiaryAlbumEntity)

    @Query("DELETE FROM diary_albums")
    suspend fun clearAll()
}

@Dao
interface DiaryMonthCoverDao {
    @Query("SELECT * FROM diary_month_covers ORDER BY monthKey ASC")
    fun observeAll(): Flow<List<DiaryMonthCoverEntity>>

    @Query("SELECT * FROM diary_month_covers ORDER BY monthKey ASC")
    suspend fun getAllOnce(): List<DiaryMonthCoverEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cover: DiaryMonthCoverEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(covers: List<DiaryMonthCoverEntity>)

    @Delete
    suspend fun delete(cover: DiaryMonthCoverEntity)

    @Query("DELETE FROM diary_month_covers")
    suspend fun clearAll()
}

@Dao
interface GrowthDao {
    @Query("SELECT * FROM growth_records ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<GrowthRecordEntity>>

    @Query("SELECT * FROM growth_records ORDER BY dateMillis DESC")
    suspend fun getAllOnce(): List<GrowthRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: GrowthRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<GrowthRecordEntity>)

    @Delete
    suspend fun delete(record: GrowthRecordEntity)

    @Query("DELETE FROM growth_records")
    suspend fun clearAll()
}

@Dao
interface HealthDao {
    @Query("SELECT * FROM health_records ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<HealthRecordEntity>>

    @Query("SELECT * FROM health_records ORDER BY dateMillis DESC")
    suspend fun getAllOnce(): List<HealthRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: HealthRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<HealthRecordEntity>)

    @Delete
    suspend fun delete(record: HealthRecordEntity)

    @Query("DELETE FROM health_records")
    suspend fun clearAll()
}

@Dao
interface MilestoneDao {
    @Query("SELECT * FROM milestones ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones ORDER BY dateMillis DESC")
    suspend fun getAllOnce(): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(milestone: MilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(milestones: List<MilestoneEntity>)

    @Delete
    suspend fun delete(milestone: MilestoneEntity)

    @Query("DELETE FROM milestones")
    suspend fun clearAll()
}

@Dao
interface AgendaDao {
    @Query("SELECT * FROM agenda_events ORDER BY completed ASC, dateTimeMillis ASC")
    fun observeAll(): Flow<List<AgendaEventEntity>>

    @Query("SELECT * FROM agenda_events ORDER BY dateTimeMillis ASC")
    suspend fun getAllOnce(): List<AgendaEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: AgendaEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<AgendaEventEntity>)

    @Delete
    suspend fun delete(event: AgendaEventEntity)

    @Query("DELETE FROM agenda_events")
    suspend fun clearAll()
}

@Dao
interface VaccineDao {
    @Query("SELECT * FROM vaccines ORDER BY scheduledDateMillis ASC, id ASC")
    fun observeAll(): Flow<List<VaccineEntity>>

    @Query("SELECT * FROM vaccines ORDER BY scheduledDateMillis ASC, id ASC")
    suspend fun getAllOnce(): List<VaccineEntity>

    @Query("SELECT COUNT(*) FROM vaccines")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(vaccine: VaccineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vaccines: List<VaccineEntity>)

    @Update
    suspend fun update(vaccine: VaccineEntity)

    @Delete
    suspend fun delete(vaccine: VaccineEntity)

    @Query("DELETE FROM vaccines")
    suspend fun clearAll()
}

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings_transactions ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<SavingsTransactionEntity>>

    @Query("SELECT * FROM savings_transactions ORDER BY dateMillis DESC")
    suspend fun getAllOnce(): List<SavingsTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: SavingsTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<SavingsTransactionEntity>)

    @Delete
    suspend fun delete(transaction: SavingsTransactionEntity)

    @Query("DELETE FROM savings_transactions")
    suspend fun clearAll()
}

@Dao
interface MedicationReminderDao {
    @Query("SELECT * FROM medication_reminders ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAll(): Flow<List<MedicationReminderEntity>>

    @Query("SELECT * FROM medication_reminders ORDER BY hour ASC, minute ASC, id ASC")
    suspend fun getAllOnce(): List<MedicationReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: MedicationReminderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<MedicationReminderEntity>)

    @Delete
    suspend fun delete(reminder: MedicationReminderEntity)

    @Query("DELETE FROM medication_reminders")
    suspend fun clearAll()
}

@Dao
interface ShoppingItemDao {
    @Query("SELECT * FROM shopping_items ORDER BY isPurchased ASC, createdAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAllOnce(): List<ShoppingItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ShoppingItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ShoppingItemEntity>)

    @Delete
    suspend fun delete(item: ShoppingItemEntity)

    @Query("DELETE FROM shopping_items")
    suspend fun clearAll()
}

@Dao
interface HomeInventoryDao {
    @Query("SELECT * FROM home_inventory_items ORDER BY (quantity <= minQuantity) DESC, name ASC")
    fun observeAll(): Flow<List<HomeInventoryEntity>>

    @Query("SELECT * FROM home_inventory_items ORDER BY name ASC")
    suspend fun getAllOnce(): List<HomeInventoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HomeInventoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HomeInventoryEntity>)

    @Delete
    suspend fun delete(item: HomeInventoryEntity)

    @Query("DELETE FROM home_inventory_items")
    suspend fun clearAll()
}

@Dao
interface PurchaseHistoryDao {
    @Query("SELECT * FROM purchase_history ORDER BY purchaseDateMillis DESC, id DESC")
    fun observeAll(): Flow<List<PurchaseHistoryEntity>>

    @Query("SELECT * FROM purchase_history ORDER BY purchaseDateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<PurchaseHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PurchaseHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PurchaseHistoryEntity>)

    @Delete
    suspend fun delete(item: PurchaseHistoryEntity)

    @Query("DELETE FROM purchase_history")
    suspend fun clearAll()
}
