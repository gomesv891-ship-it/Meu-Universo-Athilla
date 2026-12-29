package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettingsStore
import com.example.data.local.AthillaDatabase
import com.example.data.local.BreastfeedingMode
import com.example.data.local.MealCategory
import com.example.data.local.MealUnit
import com.example.data.local.RoutineRecordEntity
import com.example.data.local.RoutineType
import com.example.data.repository.AthillaRepository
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
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MealsEvolutionTest {

    private lateinit var context: Context
    private lateinit var db: AthillaDatabase
    private lateinit var repository: AthillaRepository
    private lateinit var settingsStore: AppSettingsStore

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AthillaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AthillaRepository(db)
        settingsStore = AppSettingsStore(context)
        File(context.filesDir, "backups").deleteRecursively()
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "backups").deleteRecursively()
    }

    @Test
    fun allNineMealCategoriesAndFourUnitsAndPhaseIntelligenceAreAccurate() {
        assertEquals(9, MealCategory.all.size)
        assertEquals(4, MealUnit.all.size)
        assertTrue(MealUnit.all.containsAll(listOf("ml", "gramas", "unidade", "porção")))

        // Under 6 months: must NOT automatically suggest solid foods or water
        val infantPrimary = MealCategory.primaryCategoriesForAgeMonths(3)
        assertEquals(
            listOf(MealCategory.LEITE_MATERNO, MealCategory.FORMULA, MealCategory.MAMADEIRA),
            infantPrimary
        )
        assertFalse(infantPrimary.contains(MealCategory.PAPINHAS))
        assertFalse(infantPrimary.contains(MealCategory.FRUTAS))
        assertFalse(infantPrimary.contains(MealCategory.REFEICOES_COMPLETAS))

        // 6 to 8 months: introduces water, fruits, purees, vegetables
        val transitionPrimary = MealCategory.primaryCategoriesForAgeMonths(7)
        assertTrue(transitionPrimary.contains(MealCategory.PAPINHAS))
        assertTrue(transitionPrimary.contains(MealCategory.FRUTAS))
        assertTrue(transitionPrimary.contains(MealCategory.LEGUMES_VERDURAS))
        assertTrue(transitionPrimary.contains(MealCategory.AGUA))
        assertFalse(transitionPrimary.contains(MealCategory.REFEICOES_COMPLETAS))

        // 9+ months: all 9 categories directly highlighted
        assertEquals(9, MealCategory.primaryCategoriesForAgeMonths(10).size)
    }

    @Test
    fun legacyMamadaRecordsResolveCleanlyWithoutDuplicationAndPreserveAllFields(): Unit = runBlocking {
        val ts = 1_798_000_000_000L
        // Legacy records stored before Refeições evolution (empty mealCategory)
        repository.saveRoutine(
            RoutineRecordEntity(
                type = RoutineType.FEEDING,
                timestampMillis = ts,
                durationMinutes = 18,
                volumeMl = 0,
                subtype = "Peito esquerdo",
                notes = "Mamou tranquilo"
            )
        )
        repository.saveRoutine(
            RoutineRecordEntity(
                type = RoutineType.FEEDING,
                timestampMillis = ts + 3_600_000L,
                durationMinutes = 12,
                volumeMl = 130,
                subtype = "Mamadeira",
                notes = "Fórmula antes de dormir"
            )
        )
        repository.saveRoutine(
            RoutineRecordEntity(
                type = RoutineType.FEEDING,
                timestampMillis = ts + 7_200_000L,
                durationMinutes = 0,
                volumeMl = 150,
                subtype = "Fórmula",
                notes = "Aceitou super bem"
            )
        )

        val stored = db.routineDao().getAllOnce()
        assertEquals("Must preserve exact record count without duplication", 3, stored.size)

        val breast = stored.first { it.subtype == "Peito esquerdo" }
        assertEquals(MealCategory.LEITE_MATERNO, breast.resolvedMealCategory())
        assertEquals(18, breast.durationMinutes)
        assertEquals("Mamou tranquilo", breast.notes)

        val bottle = stored.first { it.subtype == "Mamadeira" }
        assertEquals(MealCategory.MAMADEIRA, bottle.resolvedMealCategory())
        assertEquals(130.0, bottle.resolvedQuantity(), 0.001)
        assertEquals("ml", bottle.resolvedUnit())

        val formula = stored.first { it.subtype == "Fórmula" }
        assertEquals(MealCategory.FORMULA, formula.resolvedMealCategory())
        assertEquals(150.0, formula.resolvedQuantity(), 0.001)
    }

    @Test
    fun richMealRecordsPersistAndSurviveFullBackupAndRestore(): Unit = runBlocking {
        val now = 1_798_100_000_000L

        // 1. Breast milk expressed
        repository.saveRoutine(
            RoutineRecordEntity(
                type = RoutineType.MEALS,
                timestampMillis = now,
                volumeMl = 110,
                subtype = "Leite materno (Leite ordenhado)",
                mealCategory = MealCategory.LEITE_MATERNO,
                breastfeedingMode = BreastfeedingMode.ORDENHADO,
                quantity = 110.0,
                quantityUnit = MealUnit.ML,
                reactions = "Aceitou bem",
                notes = "Leite fresco"
            )
        )
        // 2. Bottle with offered vs consumed volumes
        repository.saveRoutine(
            RoutineRecordEntity(
                type = RoutineType.MEALS,
                timestampMillis = now + 1000L,
                volumeMl = 120,
                subtype = "Mamadeira • Fórmula etapa 1",
                mealCategory = MealCategory.MAMADEIRA,
                foodName = "Fórmula etapa 1",
                quantity = 120.0,
                quantityUnit = MealUnit.ML,
                offeredVolumeMl = 150,
                reactions = "Comeu parcialmente",
                notes = "Sobrou 30 ml"
            )
        )
        // 3. Solid puree in grams with reaction
        repository.saveRoutine(
            RoutineRecordEntity(
                type = RoutineType.MEALS,
                timestampMillis = now + 2000L,
                subtype = "Papinhas • Abóbora com mandioquinha",
                mealCategory = MealCategory.PAPINHAS,
                foodName = "Abóbora com mandioquinha",
                quantity = 85.0,
                quantityUnit = MealUnit.GRAMAS,
                reactions = "Aceitou bem",
                notes = "Primeira colherada adorou"
            )
        )

        val generated = LocalBackupManager.generateCompleteBackupFile(
            context = context,
            db = db,
            settingsStore = settingsStore,
            password = null
        ).getOrThrow()

        val externalZip = File(context.cacheDir, "meals_backup.zip")
        LocalBackupManager.copyBackupFileToUri(context, generated.file, Uri.fromFile(externalZip)).getOrThrow()

        db.clearAllTables()
        assertEquals(0, db.routineDao().getAllOnce().size)

        LocalBackupManager.restoreBackupZip(
            context = context,
            db = db,
            settingsStore = settingsStore,
            sourceUri = Uri.fromFile(externalZip),
            password = null
        ).getOrThrow()

        val restored = db.routineDao().getAllOnce()
        assertEquals(3, restored.size)

        val bottle = restored.first { it.mealCategory == MealCategory.MAMADEIRA }
        assertEquals(150, bottle.offeredVolumeMl)
        assertEquals(120.0, bottle.quantity, 0.001)
        assertEquals("Comeu parcialmente", bottle.reactions)

        val puree = restored.first { it.mealCategory == MealCategory.PAPINHAS }
        assertEquals("Abóbora com mandioquinha", puree.foodName)
        assertEquals(85.0, puree.quantity, 0.001)
        assertEquals(MealUnit.GRAMAS, puree.quantityUnit)
        assertEquals("Aceitou bem", puree.reactions)

        val milk = restored.first { it.mealCategory == MealCategory.LEITE_MATERNO }
        assertEquals(BreastfeedingMode.ORDENHADO, milk.breastfeedingMode)

        externalZip.delete()
        Unit
    }
}
