package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BabyProfileEntity::class,
        RoutineRecordEntity::class,
        DiaryEntryEntity::class,
        DiaryAlbumEntity::class,
        DiaryMonthCoverEntity::class,
        GrowthRecordEntity::class,
        HealthRecordEntity::class,
        MilestoneEntity::class,
        AgendaEventEntity::class,
        VaccineEntity::class,
        SavingsTransactionEntity::class,
        MedicationReminderEntity::class,
        ShoppingItemEntity::class,
        HomeInventoryEntity::class,
        PurchaseHistoryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AthillaDatabase : RoomDatabase() {
    abstract fun babyProfileDao(): BabyProfileDao
    abstract fun routineDao(): RoutineDao
    abstract fun diaryDao(): DiaryDao
    abstract fun diaryAlbumDao(): DiaryAlbumDao
    abstract fun diaryMonthCoverDao(): DiaryMonthCoverDao
    abstract fun growthDao(): GrowthDao
    abstract fun healthDao(): HealthDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun agendaDao(): AgendaDao
    abstract fun vaccineDao(): VaccineDao
    abstract fun savingsDao(): SavingsDao
    abstract fun medicationReminderDao(): MedicationReminderDao
    abstract fun shoppingItemDao(): ShoppingItemDao
    abstract fun homeInventoryDao(): HomeInventoryDao
    abstract fun purchaseHistoryDao(): PurchaseHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AthillaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN category TEXT NOT NULL DEFAULT 'MOMENTOS'")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN albumId INTEGER")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN videoUri TEXT")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN extraPhotoUris TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN createdAtMillis INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diary_albums (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        coverPhotoUri TEXT,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diary_month_covers (
                        monthKey TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        dateMillis INTEGER NOT NULL,
                        description TEXT NOT NULL,
                        mainPhotoUri TEXT,
                        extraPhotoUris TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE baby_profile ADD COLUMN caregiverName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE baby_profile ADD COLUMN caregiverRelation TEXT NOT NULL DEFAULT 'Mamãe / Papai'")
                db.execSQL("ALTER TABLE baby_profile ADD COLUMN caregiverPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE baby_profile ADD COLUMN caregiverEmail TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS medication_reminders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        hour INTEGER NOT NULL,
                        minute INTEGER NOT NULL,
                        enabled INTEGER NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shopping_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        unit TEXT NOT NULL,
                        estimatedPriceCents INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        photoUri TEXT,
                        isPurchased INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS home_inventory_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        minQuantity REAL NOT NULL,
                        unit TEXT NOT NULL,
                        expirationDateMillis INTEGER,
                        notes TEXT NOT NULL,
                        photoUri TEXT,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS purchase_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        productName TEXT NOT NULL,
                        category TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        unit TEXT NOT NULL,
                        amountPaidCents INTEGER NOT NULL,
                        purchaseDateMillis INTEGER NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE routine_records ADD COLUMN mealCategory TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE routine_records ADD COLUMN foodName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE routine_records ADD COLUMN quantity REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE routine_records ADD COLUMN quantityUnit TEXT NOT NULL DEFAULT 'ml'")
                db.execSQL("ALTER TABLE routine_records ADD COLUMN breastfeedingMode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE routine_records ADD COLUMN offeredVolumeMl INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE routine_records ADD COLUMN reactions TEXT NOT NULL DEFAULT ''")

                // In-place non-destructive migration of legacy Mamada (FEEDING) records into Refeições
                db.execSQL(
                    """
                    UPDATE routine_records
                    SET
                        mealCategory = CASE
                            WHEN LOWER(subtype) LIKE '%fórmula%' OR LOWER(subtype) LIKE '%formula%' THEN 'FORMULA'
                            WHEN LOWER(subtype) LIKE '%mamadeira%' THEN 'MAMADEIRA'
                            ELSE 'LEITE_MATERNO'
                        END,
                        breastfeedingMode = CASE
                            WHEN LOWER(subtype) LIKE '%peito%' THEN 'DIRETA'
                            ELSE ''
                        END,
                        quantity = CASE
                            WHEN volumeMl > 0 THEN CAST(volumeMl AS REAL)
                            ELSE 0.0
                        END,
                        quantityUnit = 'ml',
                        offeredVolumeMl = CASE
                            WHEN LOWER(subtype) LIKE '%mamadeira%' AND volumeMl > 0 THEN volumeMl
                            ELSE 0
                        END
                    WHERE type = 'FEEDING'
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AthillaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AthillaDatabase::class.java,
                    "athilla_universe.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
