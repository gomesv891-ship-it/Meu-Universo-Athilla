package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val ptBrLocale = Locale("pt", "BR")

object DateUtils {

    private val shortMonths = arrayOf(
        "jan.", "fev.", "mar.", "abr.", "mai.", "jun.",
        "jul.", "ago.", "set.", "out.", "nov.", "dez."
    )

    private val fullMonths = arrayOf(
        "janeiro", "fevereiro", "março", "abril", "maio", "junho",
        "julho", "agosto", "setembro", "outubro", "novembro", "dezembro"
    )

    fun formatBirthDateShort(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = shortMonths[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$day de $month de $year"
    }

    fun formatFullDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = fullMonths[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$day de $month de $year"
    }

    fun formatDayMonthYear(millis: Long): String {
        return SimpleDateFormat("dd/MM/yyyy", ptBrLocale).format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        return SimpleDateFormat("HH:mm", ptBrLocale).format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        return SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", ptBrLocale).format(Date(millis))
    }

    fun isSameDay(aMillis: Long, bMillis: Long): Boolean {
        val a = Calendar.getInstance().apply { timeInMillis = aMillis }
        val b = Calendar.getInstance().apply { timeInMillis = bMillis }
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    fun isToday(millis: Long): Boolean = isSameDay(millis, System.currentTimeMillis())

    fun calculateBabyAgeText(birthMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val birth = Calendar.getInstance().apply {
            timeInMillis = birthMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (today.before(birth)) {
            val diffDays = ((birth.timeInMillis - today.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt()
            return if (diffDays == 1) "Chega amanhã" else "Faltam $diffDays dias"
        }

        var years = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
        var months = today.get(Calendar.MONTH) - birth.get(Calendar.MONTH)
        var days = today.get(Calendar.DAY_OF_MONTH) - birth.get(Calendar.DAY_OF_MONTH)

        if (days < 0) {
            months -= 1
            val prevMonth = (today.clone() as Calendar).apply {
                add(Calendar.MONTH, -1)
            }
            days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }

        val totalMonths = years * 12 + months
        return when {
            years >= 2 -> {
                val yStr = "$years anos"
                val mStr = when (months) {
                    0 -> ""
                    1 -> " e 1 mês"
                    else -> " e $months meses"
                }
                yStr + mStr
            }
            totalMonths > 0 -> {
                val mStr = if (totalMonths == 1) "1 mês" else "$totalMonths meses"
                val dStr = when (days) {
                    0 -> ""
                    1 -> " e 1 dia"
                    else -> " e $days dias"
                }
                mStr + dStr
            }
            days > 0 -> if (days == 1) "1 dia" else "$days dias"
            else -> "Recém-nascido"
        }
    }

    fun formatSleepDuration(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return "${hours}h ${mins.toString().padStart(2, '0')}min"
    }

    fun formatCurrencyBrl(cents: Long): String {
        val format = NumberFormat.getCurrencyInstance(ptBrLocale)
        return format.format(cents / 100.0)
    }

    fun parseDateInput(text: String): Long? {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", ptBrLocale).apply { isLenient = false }
            sdf.parse(text.trim())?.time
        } catch (_: Exception) {
            null
        }
    }

    private val shortMonthsCap = arrayOf(
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
        "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    )

    private val fullMonthsUpper = arrayOf(
        "JANEIRO", "FEVEREIRO", "MARÇO", "ABRIL", "MAIO", "JUNHO",
        "JULHO", "AGOSTO", "SETEMBRO", "OUTUBRO", "NOVEMBRO", "DEZEMBRO"
    )

    fun toMonthKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        return "$y-${m.toString().padStart(2, '0')}"
    }

    fun monthKeyToYearMonth(monthKey: String): Pair<Int, Int> {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 10).coerceIn(1, 12)
        return y to m
    }

    fun formatMonthPill(monthKey: String): String {
        val (y, m) = monthKeyToYearMonth(monthKey)
        return "${shortMonthsCap[m - 1]} $y"
    }

    fun formatMonthHeaderUpper(monthKey: String): String {
        val (y, m) = monthKeyToYearMonth(monthKey)
        return "${fullMonthsUpper[m - 1]} DE $y"
    }

    fun formatShortDayMonthYear(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = shortMonths[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$day $month $year"
    }

    fun monthDateForBaby(birthMillis: Long, monthKey: String): Long {
        val birthCal = Calendar.getInstance().apply { timeInMillis = birthMillis }
        val birthDay = birthCal.get(Calendar.DAY_OF_MONTH)
        val (y, m) = monthKeyToYearMonth(monthKey)
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, birthDay.coerceAtMost(maxDay))
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun monthsBetween(birthMillis: Long, monthKey: String): Int {
        val b = Calendar.getInstance().apply { timeInMillis = birthMillis }
        val (y, m) = monthKeyToYearMonth(monthKey)
        return (y - b.get(Calendar.YEAR)) * 12 + ((m - 1) - b.get(Calendar.MONTH))
    }

    fun defaultMonthTitle(monthsSinceBirth: Int): String = when (monthsSinceBirth) {
        0 -> "Meu nascimento ♡"
        1 -> "Meu primeiro mês ♡"
        2 -> "Meu segundo mês ♡"
        3 -> "Meu terceiro mês ♡"
        4 -> "Meu quarto mês ♡"
        5 -> "Meu quinto mês ♡"
        6 -> "Meu sexto mês ♡"
        7 -> "Meu sétimo mês ♡"
        8 -> "Meu oitavo mês ♡"
        9 -> "Meu nono mês ♡"
        10 -> "Meu décimo mês ♡"
        11 -> "Meu décimo primeiro mês ♡"
        12 -> "Meu primeiro aninho ♡"
        else -> if (monthsSinceBirth > 12) "${monthsSinceBirth}º mês ♡" else "Antes do nascimento ♡"
    }

    fun shortCloudLabel(monthsSinceBirth: Int): String = when {
        monthsSinceBirth == 0 -> "Meu\nnascimento"
        monthsSinceBirth > 0 -> "${monthsSinceBirth}º mês"
        else -> "Espera"
    }

    fun buildTimelineMonthKeys(birthMillis: Long, entryDateMillis: List<Long>, customMonthKeys: List<String>): List<String> {
        val birthCal = Calendar.getInstance().apply { timeInMillis = birthMillis }
        val nowCal = Calendar.getInstance()

        // Span from birth month through max(now + 1 month, birth + 3 months, latest entry/custom month)
        val keys = linkedSetOf<String>()
        val startYear = birthCal.get(Calendar.YEAR)
        val startMonth = birthCal.get(Calendar.MONTH)

        val endCal = Calendar.getInstance().apply {
            timeInMillis = maxOf(nowCal.timeInMillis, birthMillis)
            add(Calendar.MONTH, 1)
        }
        val minEndCal = Calendar.getInstance().apply {
            timeInMillis = birthMillis
            add(Calendar.MONTH, 3)
        }
        val maxEnd = if (endCal.after(minEndCal)) endCal else minEndCal

        val cursor = Calendar.getInstance().apply {
            set(startYear, startMonth, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (!cursor.after(maxEnd)) {
            keys.add(toMonthKey(cursor.timeInMillis))
            cursor.add(Calendar.MONTH, 1)
        }
        entryDateMillis.forEach { keys.add(toMonthKey(it)) }
        customMonthKeys.forEach { keys.add(it) }
        return keys.sorted()
    }
}
