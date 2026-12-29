package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "baby_profile")
data class BabyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Athilla",
    val subtitle: String = "Meu pequeno universo ♡",
    val birthDateMillis: Long = defaultBirthDateMillis(),
    val photoUri: String? = null,
    val bloodType: String = "",
    val pediatricianName: String = "",
    val pediatricianPhone: String = "",
    val savingsGoalCents: Long = 1_000_000L, // R$ 10.000,00
    val notificationsEnabled: Boolean = true,
    val caregiverName: String = "",
    val caregiverRelation: String = "Mamãe / Papai",
    val caregiverPhone: String = "",
    val caregiverEmail: String = ""
)

@Entity(tableName = "routine_records")
data class RoutineRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String, // FEEDING (Refeições), SLEEP, DIAPER, BATH, MEDICATION
    val timestampMillis: Long,
    val durationMinutes: Int = 0,
    val volumeMl: Int = 0,
    val subtype: String = "",
    val notes: String = "",
    val mealCategory: String = "",
    val foodName: String = "",
    val quantity: Double = 0.0,
    val quantityUnit: String = MealUnit.ML,
    val breastfeedingMode: String = "",
    val offeredVolumeMl: Int = 0,
    val reactions: String = ""
) {
    fun resolvedMealCategory(): String =
        MealCategory.resolveFromLegacy(mealCategory, subtype)

    fun resolvedQuantity(): Double = when {
        quantity > 0.0 -> quantity
        volumeMl > 0 -> volumeMl.toDouble()
        else -> 0.0
    }

    fun resolvedUnit(): String =
        quantityUnit.ifBlank { MealUnit.ML }
}

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val dateMillis: Long,
    val mood: String = "Feliz",
    val photoUri: String? = null,
    val category: String = DiaryCategory.MOMENTOS,
    val albumId: Long? = null,
    val videoUri: String? = null,
    val extraPhotoUris: String = "",
    val isFavorite: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "diary_albums")
data class DiaryAlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val coverPhotoUri: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "diary_month_covers")
data class DiaryMonthCoverEntity(
    @PrimaryKey val monthKey: String, // e.g. "2026-10", "2026-11", "2026-12"
    val title: String,
    val dateMillis: Long,
    val description: String = "",
    val mainPhotoUri: String? = null,
    val extraPhotoUris: String = ""
)

object DiaryCategory {
    const val FOTOS = "FOTOS"
    const val MOMENTOS = "MOMENTOS"
    const val PRIMEIRAS_VEZES = "PRIMEIRAS_VEZES"
    const val DATAS_ESPECIAIS = "DATAS_ESPECIAIS"
    const val VIDEOS = "VIDEOS"
    const val ANOTACOES = "ANOTACOES"

    val all = listOf(FOTOS, MOMENTOS, PRIMEIRAS_VEZES, DATAS_ESPECIAIS, VIDEOS, ANOTACOES)

    fun label(category: String): String = when (category) {
        FOTOS -> "Fotos"
        MOMENTOS -> "Momentos"
        PRIMEIRAS_VEZES -> "Primeiras vezes"
        DATAS_ESPECIAIS -> "Datas especiais"
        VIDEOS -> "Vídeos"
        ANOTACOES -> "Anotações"
        else -> "Momentos"
    }
}

@Entity(tableName = "growth_records")
data class GrowthRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateMillis: Long,
    val weightKg: Double,
    val heightCm: Double,
    val headCircumferenceCm: Double,
    val notes: String = ""
)

@Entity(tableName = "health_records")
data class HealthRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String, // CONSULTA, MEDICAMENTO, SINTOMA
    val title: String,
    val details: String,
    val doctorOrDosage: String = "",
    val dateMillis: Long,
    val resolved: Boolean = false
)

@Entity(tableName = "milestones")
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String, // MOTOR, COGNITIVO, SOCIAL, PRIMEIRA_VEZ
    val description: String,
    val dateMillis: Long,
    val photoUri: String? = null
)

@Entity(tableName = "agenda_events")
data class AgendaEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String, // CONSULTA, VACINA, COMPROMISSO, LEMBRETE
    val dateTimeMillis: Long,
    val location: String = "",
    val notes: String = "",
    val completed: Boolean = false
)

@Entity(tableName = "vaccines")
data class VaccineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val dose: String,
    val recommendedAge: String,
    val scheduledDateMillis: Long,
    val appliedDateMillis: Long? = null,
    val applied: Boolean = false,
    val lotNumber: String = "",
    val notes: String = ""
)

@Entity(tableName = "savings_transactions")
data class SavingsTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amountCents: Long,
    val dateMillis: Long,
    val contributor: String = "Papai e Mamãe",
    val notes: String = ""
)

@Entity(tableName = "medication_reminders")
data class MedicationReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val hour: Int = 8,
    val minute: Int = 0,
    val enabled: Boolean = true,
    val notes: String = ""
)

object RoutineType {
    const val FEEDING = "FEEDING" // Refeições (mantém chave interna para preservação total dos dados existentes)
    const val MEALS = FEEDING
    const val SLEEP = "SLEEP"
    const val DIAPER = "DIAPER"
    const val BATH = "BATH"
    const val MEDICATION = "MEDICATION"
}

object BreastfeedingMode {
    const val DIRETA = "DIRETA"
    const val ORDENHADO = "ORDENHADO"

    val all = listOf(DIRETA, ORDENHADO)

    fun label(mode: String): String = when (mode) {
        ORDENHADO -> "Leite ordenhado"
        else -> "Amamentação direta"
    }
}

object MealUnit {
    const val ML = "ml"
    const val GRAMAS = "gramas"
    const val UNIDADE = "unidade"
    const val PORCAO = "porção"

    val all = listOf(ML, GRAMAS, UNIDADE, PORCAO)

    fun formatAmount(amount: Double, unit: String): String {
        val qtyStr = if (amount % 1.0 == 0.0) {
            amount.toInt().toString()
        } else {
            "%.1f".format(java.util.Locale("pt", "BR"), amount)
        }
        val clean = unit.trim().ifBlank { ML }
        val plural = if (amount == 1.0) {
            clean
        } else {
            when (clean.lowercase()) {
                "unidade" -> "unidades"
                "porção" -> "porções"
                else -> clean
            }
        }
        return "$qtyStr $plural"
    }
}

object MealCategory {
    const val LEITE_MATERNO = "LEITE_MATERNO"
    const val FORMULA = "FORMULA"
    const val MAMADEIRA = "MAMADEIRA"
    const val PAPINHAS = "PAPINHAS"
    const val FRUTAS = "FRUTAS"
    const val LEGUMES_VERDURAS = "LEGUMES_VERDURAS"
    const val REFEICOES_COMPLETAS = "REFEICOES_COMPLETAS"
    const val AGUA = "AGUA"
    const val OUTROS = "OUTROS"

    val all = listOf(
        LEITE_MATERNO,
        FORMULA,
        MAMADEIRA,
        PAPINHAS,
        FRUTAS,
        LEGUMES_VERDURAS,
        REFEICOES_COMPLETAS,
        AGUA,
        OUTROS
    )

    fun label(category: String): String = when (category) {
        LEITE_MATERNO -> "Leite materno"
        FORMULA -> "Fórmula infantil"
        MAMADEIRA -> "Mamadeira"
        PAPINHAS -> "Papinhas"
        FRUTAS -> "Frutas"
        LEGUMES_VERDURAS -> "Legumes e verduras"
        REFEICOES_COMPLETAS -> "Refeições completas"
        AGUA -> "Água"
        else -> "Outros alimentos"
    }

    fun defaultUnit(category: String): String = when (category) {
        LEITE_MATERNO, FORMULA, MAMADEIRA, AGUA -> MealUnit.ML
        PAPINHAS, LEGUMES_VERDURAS -> MealUnit.GRAMAS
        FRUTAS -> MealUnit.UNIDADE
        REFEICOES_COMPLETAS, OUTROS -> MealUnit.PORCAO
        else -> MealUnit.PORCAO
    }

    fun isLiquidCategory(category: String): Boolean =
        category in setOf(LEITE_MATERNO, FORMULA, MAMADEIRA, AGUA)

    /**
     * Adapts highlighted categories to the baby's age phase without automatically suggesting
     * age-inappropriate foods or offering medical/nutritional diagnoses.
     */
    fun primaryCategoriesForAgeMonths(ageMonths: Int): List<String> = when {
        ageMonths < 6 -> listOf(LEITE_MATERNO, FORMULA, MAMADEIRA)
        ageMonths < 9 -> listOf(
            LEITE_MATERNO,
            FORMULA,
            MAMADEIRA,
            AGUA,
            FRUTAS,
            PAPINHAS,
            LEGUMES_VERDURAS
        )
        else -> all
    }

    fun secondaryCategoriesForAgeMonths(ageMonths: Int): List<String> {
        val primary = primaryCategoriesForAgeMonths(ageMonths).toSet()
        return all.filterNot { it in primary }
    }

    fun phaseContextLabel(ageMonths: Int): String = when {
        ageMonths < 6 -> "Fase de aleitamento (${if (ageMonths <= 0) "recém-nascido" else "$ageMonths ${if (ageMonths == 1) "mês" else "meses"}"}) • Opções adaptadas à idade. Para orientação alimentar, consulte o pediatra."
        ageMonths < 9 -> "Fase de introdução alimentar ($ageMonths meses) • Categorias organizadas para a fase atual. Acompanhe sempre com o pediatra."
        else -> "Fase de alimentação variada ($ageMonths meses) • Todas as categorias disponíveis para registro diário."
    }

    fun resolveFromLegacy(mealCategory: String, legacySubtype: String): String {
        if (mealCategory in all) return mealCategory
        val lower = legacySubtype.trim().lowercase()
        return when {
            lower.contains("fórmula") || lower.contains("formula") -> FORMULA
            lower.contains("mamadeira") -> MAMADEIRA
            lower.contains("papinha") -> PAPINHAS
            lower.contains("fruta") -> FRUTAS
            lower.contains("legume") || lower.contains("verdura") -> LEGUMES_VERDURAS
            lower.contains("completa") || lower.contains("almoço") || lower.contains("jantar") -> REFEICOES_COMPLETAS
            lower.contains("água") || lower.contains("agua") -> AGUA
            lower.contains("peito") || lower.contains("leite") || lower.isEmpty() -> LEITE_MATERNO
            else -> OUTROS
        }
    }

    val quickReactions = listOf(
        "Aceitou bem",
        "Comeu parcialmente",
        "Recusou",
        "Gases",
        "Regurgitação",
        "Desconforto"
    )
}

object HealthCategory {
    const val CONSULTA = "CONSULTA"
    const val MEDICAMENTO = "MEDICAMENTO"
    const val SINTOMA = "SINTOMA"
}

object MilestoneCategory {
    const val MOTOR = "MOTOR"
    const val COGNITIVO = "COGNITIVO"
    const val SOCIAL = "SOCIAL"
    const val PRIMEIRA_VEZ = "PRIMEIRA_VEZ"
}

object AgendaCategory {
    const val CONSULTA = "CONSULTA"
    const val VACINA = "VACINA"
    const val COMPROMISSO = "COMPROMISSO"
    const val LEMBRETE = "LEMBRETE"
}

object ShoppingCategory {
    const val FRALDAS = "FRALDAS"
    const val HIGIENE = "HIGIENE"
    const val ROUPINHAS = "ROUPINHAS"
    const val ALIMENTACAO = "ALIMENTACAO"
    const val FARMACIA = "FARMACIA"
    const val ENXOVAL = "ENXOVAL"
    const val BRINQUEDOS = "BRINQUEDOS"
    const val OUTROS = "OUTROS"

    val all = listOf(
        FRALDAS,
        HIGIENE,
        ROUPINHAS,
        ALIMENTACAO,
        FARMACIA,
        ENXOVAL,
        BRINQUEDOS,
        OUTROS
    )

    fun label(category: String): String = when (category) {
        FRALDAS -> "Fraldas"
        HIGIENE -> "Higiene e Cuidados"
        ROUPINHAS -> "Roupinhas"
        ALIMENTACAO -> "Alimentação"
        FARMACIA -> "Farmácia"
        ENXOVAL -> "Enxoval"
        BRINQUEDOS -> "Brinquedos"
        else -> "Outros"
    }

    val commonUnits = listOf(
        "unidade",
        "pacote",
        "caixa",
        "frasco",
        "lata",
        "par",
        "kg",
        "g",
        "L",
        "ml"
    )

    fun formatQuantity(quantity: Double, unit: String): String {
        val qtyStr = if (quantity % 1.0 == 0.0) {
            quantity.toInt().toString()
        } else {
            "%.1f".format(java.util.Locale("pt", "BR"), quantity)
        }
        val cleanUnit = unit.trim().ifBlank { "unidade" }
        val pluralized = if (quantity == 1.0) {
            cleanUnit
        } else {
            when (cleanUnit.lowercase()) {
                "unidade" -> "unidades"
                "pacote" -> "pacotes"
                "caixa" -> "caixas"
                "frasco" -> "frascos"
                "lata" -> "latas"
                "par" -> "pares"
                else -> cleanUnit
            }
        }
        return "$qtyStr $pluralized"
    }
}

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String = ShoppingCategory.OUTROS,
    val quantity: Double = 1.0,
    val unit: String = "unidade",
    val estimatedPriceCents: Long = 0L,
    val notes: String = "",
    val photoUri: String? = null,
    val isPurchased: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "home_inventory_items")
data class HomeInventoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String = ShoppingCategory.OUTROS,
    val quantity: Double = 1.0,
    val minQuantity: Double = 1.0,
    val unit: String = "unidade",
    val expirationDateMillis: Long? = null,
    val notes: String = "",
    val photoUri: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean
        get() = quantity <= minQuantity
}

@Entity(tableName = "purchase_history")
data class PurchaseHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productName: String,
    val category: String = ShoppingCategory.OUTROS,
    val quantity: Double = 1.0,
    val unit: String = "unidade",
    val amountPaidCents: Long = 0L,
    val purchaseDateMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

fun defaultBirthDateMillis(): Long {
    val cal = java.util.Calendar.getInstance()
    cal.set(2026, java.util.Calendar.OCTOBER, 15, 0, 0, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
