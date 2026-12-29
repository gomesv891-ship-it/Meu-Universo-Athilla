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
        MedicationReminderEntity::class
    ],
    version = 3,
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

    companion object {
        @Volatile
        private var INSTANCE: AthillaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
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

        fun getInstance(context: Context): AthillaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AthillaDatabase::class.java,
                    "athilla_universe.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
