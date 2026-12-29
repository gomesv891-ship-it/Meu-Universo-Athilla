package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettings
import com.example.data.local.AppSettingsStore
import com.example.data.local.AthillaDatabase
import com.example.data.local.HomeInventoryEntity
import com.example.data.local.SavingsTransactionEntity
import com.example.data.local.ShoppingCategory
import com.example.data.local.ShoppingItemEntity
import com.example.data.repository.AthillaRepository
import com.example.notifications.AthillaNotificationManager
import com.example.util.LocalBackupManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * End-to-end verification of Athilla's Compras module:
 * - Clean empty initial state (zero fake records)
 * - Shopping list CRUD + all 8 categories
 * - Purchase confirmation -> History recording + Home Inventory merge without duplicates
 * - Consumption / restock steppers + low-stock detection
 * - Reposição -> Shopping list suggestion without duplicating pending items
 * - Native restock reminder scheduling & test notification
 * - Preservation of existing Savings data + Backup/Restore round-trip for Compras
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShoppingModuleTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var db: AthillaDatabase
    private lateinit var repository: AthillaRepository
    private lateinit var settingsStore: AppSettingsStore

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        db = Room.inMemoryDatabaseBuilder(context, AthillaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AthillaRepository(db)
        settingsStore = AppSettingsStore(context)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        File(context.filesDir, "diary_media").deleteRecursively()
        File(context.filesDir, "backups").deleteRecursively()
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "diary_media").deleteRecursively()
        File(context.filesDir, "backups").deleteRecursively()
    }

    @Test
    fun initialComprasStateHasZeroFakeRecordsAndEightCategoriesExist(): Unit = runBlocking {
        repository.ensureDefaultsInitialized()

        assertTrue("Shopping list must start empty", db.shoppingItemDao().getAllOnce().isEmpty())
        assertTrue("Home inventory must start empty", db.homeInventoryDao().getAllOnce().isEmpty())
        assertTrue("Purchase history must start empty", db.purchaseHistoryDao().getAllOnce().isEmpty())
        assertEquals(8, ShoppingCategory.all.size)
        assertTrue(ShoppingCategory.all.containsAll(
            listOf(
                ShoppingCategory.FRALDAS,
                ShoppingCategory.HIGIENE,
                ShoppingCategory.ROUPINHAS,
                ShoppingCategory.ALIMENTACAO,
                ShoppingCategory.FARMACIA,
                ShoppingCategory.ENXOVAL,
                ShoppingCategory.BRINQUEDOS,
                ShoppingCategory.OUTROS
            )
        ))
    }

    @Test
    fun purchaseConfirmationLogsHistoryAndMergesIntoInventoryWithoutDuplicates(): Unit = runBlocking {
        // 1. Add item to shopping list
        val firstId = repository.saveShoppingItem(
            ShoppingItemEntity(
                name = "Fralda M",
                category = ShoppingCategory.FRALDAS,
                quantity = 2.0,
                unit = "pacotes",
                estimatedPriceCents = 8990L,
                notes = "Noturna"
            )
        )
        val firstItem = db.shoppingItemDao().getAllOnce().first { it.id == firstId }

        // 2. Confirm first purchase -> creates inventory entry + history record
        repository.completeShoppingPurchase(
            item = firstItem,
            amountPaidCents = 8490L,
            addToInventory = true,
            removeFromShoppingList = false
        )

        val listAfterFirst = db.shoppingItemDao().getAllOnce()
        assertTrue("Item should be marked purchased", listAfterFirst.first().isPurchased)

        val invAfterFirst = db.homeInventoryDao().getAllOnce()
        assertEquals(1, invAfterFirst.size)
        assertEquals("Fralda M", invAfterFirst.first().name)
        assertEquals(2.0, invAfterFirst.first().quantity, 0.001)

        val historyAfterFirst = db.purchaseHistoryDao().getAllOnce()
        assertEquals(1, historyAfterFirst.size)
        assertEquals(8490L, historyAfterFirst.first().amountPaidCents)

        // 3. Add the same product again (with different casing & extra spaces) and buy it
        val secondId = repository.saveShoppingItem(
            ShoppingItemEntity(
                name = "  fralda   m ",
                category = ShoppingCategory.FRALDAS,
                quantity = 3.0,
                unit = "Pacotes",
                estimatedPriceCents = 12000L
            )
        )
        val secondItem = db.shoppingItemDao().getAllOnce().first { it.id == secondId }

        repository.completeShoppingPurchase(
            item = secondItem,
            amountPaidCents = 12500L,
            addToInventory = true,
            removeFromShoppingList = true
        )

        // Inventory MUST merge into single record with quantity 5.0 (no duplicate!)
        val invAfterSecond = db.homeInventoryDao().getAllOnce()
        assertEquals("Merged inventory must not create duplicates", 1, invAfterSecond.size)
        assertEquals(5.0, invAfterSecond.first().quantity, 0.001)

        // History MUST contain both purchases with exact sum
        val historyAfterSecond = db.purchaseHistoryDao().getAllOnce()
        assertEquals(2, historyAfterSecond.size)
        assertEquals(8490L + 12500L, historyAfterSecond.sumOf { it.amountPaidCents })
    }

    @Test
    fun inventoryConsumptionFlagsLowStockAndRestockSuggestionPreventsDuplicates(): Unit = runBlocking {
        val invId = repository.saveInventoryItem(
            HomeInventoryEntity(
                name = "Lenço umedecido",
                category = ShoppingCategory.HIGIENE,
                quantity = 2.0,
                minQuantity = 2.0,
                unit = "pacotes"
            )
        )
        var invItem = db.homeInventoryDao().getAllOnce().first { it.id == invId }
        assertTrue("2 <= 2 should flag low stock", invItem.isLowStock)

        // Consume 1 package -> drops to 1.0
        repository.adjustInventoryQuantity(invItem, -1.0)
        invItem = db.homeInventoryDao().getAllOnce().first { it.id == invId }
        assertEquals(1.0, invItem.quantity, 0.001)
        assertTrue(invItem.isLowStock)

        // Consume beyond 0 -> floors safely at 0.0
        repository.adjustInventoryQuantity(invItem, -5.0)
        invItem = db.homeInventoryDao().getAllOnce().first { it.id == invId }
        assertEquals(0.0, invItem.quantity, 0.001)

        // First restock suggestion adds item to shopping list
        val firstAdded = repository.addInventoryItemToShoppingList(invItem, quantityToBuy = 2.0)
        assertTrue("First restock suggestion must be added", firstAdded)
        assertEquals(1, db.shoppingItemDao().getAllOnce().size)

        // Second click for the same pending item must NOT duplicate
        val secondAdded = repository.addInventoryItemToShoppingList(invItem, quantityToBuy = 2.0)
        assertFalse("Duplicate pending item must be rejected", secondAdded)
        assertEquals(1, db.shoppingItemDao().getAllOnce().size)
    }

    @Test
    fun nativeRestockRemindersScheduleAndDeliverWhenLowStockExists(): Unit = runBlocking {
        repository.saveInventoryItem(
            HomeInventoryEntity(
                name = "Shampoo Infantil",
                category = ShoppingCategory.HIGIENE,
                quantity = 0.0,
                minQuantity = 1.0,
                unit = "unidade"
            )
        )
        val settings = AppSettings(
            notificationsEnabled = true,
            restockRemindersEnabled = true,
            restockReminderHour = 10,
            restockReminderMinute = 0
        )
        settingsStore.update { settings }

        val status = AthillaNotificationManager.rescheduleAll(context, db, settingsStore)
        assertTrue("Expected restock alarm scheduled", status.scheduledCount >= 1)

        val alarmManager = context.getSystemService(AlarmManager::class.java)!!
        assertTrue(
            "AlarmManager should contain the scheduled restock alarm",
            shadowOf(alarmManager).scheduledAlarms.isNotEmpty()
        )

        val testResult = AthillaNotificationManager.sendRestockTestNotification(
            context = context,
            settings = settings,
            lowStockNames = listOf("Shampoo Infantil"),
            babyName = "Athilla"
        )
        assertTrue("Test restock notification must succeed", testResult.isSuccess)
        val nm = context.getSystemService(NotificationManager::class.java)!!
        assertTrue("Notification must be posted", shadowOf(nm).allNotifications.isNotEmpty())
    }

    @Test
    fun savingsDataPreservedAndBackupRestoreRetainsAllComprasData(): Unit = runBlocking {
        // Existing savings record stays intact
        repository.saveSavingsTransaction(
            SavingsTransactionEntity(
                title = "Poupança do Athilla",
                amountCents = 50_000L,
                dateMillis = 1_798_000_000_000L,
                contributor = "Mamãe"
            )
        )
        // Populate Compras records
        val sId = repository.saveShoppingItem(
            ShoppingItemEntity(
                name = "Hidratante",
                category = ShoppingCategory.HIGIENE,
                quantity = 1.0,
                unit = "unidade",
                estimatedPriceCents = 3990L
            )
        )
        val item = db.shoppingItemDao().getAllOnce().first { it.id == sId }
        repository.completeShoppingPurchase(item, amountPaidCents = 3850L, addToInventory = true)

        settingsStore.update {
            it.copy(
                restockRemindersEnabled = true,
                restockReminderHour = 14,
                restockReminderMinute = 30
            )
        }

        // Generate complete backup
        val generated = LocalBackupManager.generateCompleteBackupFile(
            context = context,
            db = db,
            settingsStore = settingsStore,
            password = null
        ).getOrThrow()

        val externalZip = File(context.cacheDir, "compras_backup.zip")
        LocalBackupManager.copyBackupFileToUri(context, generated.file, Uri.fromFile(externalZip)).getOrThrow()

        // Wipe DB and settings
        db.clearAllTables()
        settingsStore.replace(AppSettings())
        assertEquals(0, db.shoppingItemDao().getAllOnce().size)
        assertEquals(0, db.homeInventoryDao().getAllOnce().size)
        assertEquals(0, db.purchaseHistoryDao().getAllOnce().size)
        assertEquals(0, db.savingsDao().getAllOnce().size)

        // Restore
        LocalBackupManager.restoreBackupZip(
            context = context,
            db = db,
            settingsStore = settingsStore,
            sourceUri = Uri.fromFile(externalZip),
            password = null
        ).getOrThrow()

        // Verify Savings + all 3 Compras tables + restock settings restored completely
        assertEquals(1, db.savingsDao().getAllOnce().size)
        assertEquals(50_000L, db.savingsDao().getAllOnce().first().amountCents)
        assertEquals(1, db.shoppingItemDao().getAllOnce().size)
        assertEquals("Hidratante", db.shoppingItemDao().getAllOnce().first().name)
        assertEquals(1, db.homeInventoryDao().getAllOnce().size)
        assertEquals(1.0, db.homeInventoryDao().getAllOnce().first().quantity, 0.001)
        assertEquals(1, db.purchaseHistoryDao().getAllOnce().size)
        assertEquals(3850L, db.purchaseHistoryDao().getAllOnce().first().amountPaidCents)
        assertEquals(14, settingsStore.current().restockReminderHour)
        assertEquals(30, settingsStore.current().restockReminderMinute)

        externalZip.delete()
        Unit
    }
}
