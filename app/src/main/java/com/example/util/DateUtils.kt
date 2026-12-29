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

    data class BabyAge(
        val years: Int,
        val months: Int,
        val days: Int,
        val totalMonths: Int,
        val isFuture: Boolean = false,
        val daysUntilBirth: Int = 0
    ) {
        fun formatPortuguese(): String {
            if (isFuture) {
                return if (daysUntilBirth == 1) "Chega amanhã" else "Faltam $daysUntilBirth dias"
            }

            val parts = buildList {
                if (years > 0) {
                    add(if (years == 1) "1 ano" else "$years anos")
                }
                if (months > 0) {
                    add(if (months == 1) "1 mês" else "$months meses")
                }
                if (days > 0) {
                    add(if (days == 1) "1 dia" else "$days dias")
                }
            }

            return when (parts.size) {
                0 -> "Recém-nascido"
                1 -> parts[0]
                2 -> "${parts[0]} e ${parts[1]}"
                else -> "${parts[0]}, ${parts[1]} e ${parts[2]}"
            }
        }
    }

    private data class LocalYmd(val year: Int, val month: Int, val day: Int) : Comparable<LocalYmd> {
        override fun compareTo(other: LocalYmd): Int {
            if (year != other.year) return year.compareTo(other.year)
            if (month != other.month) return month.compareTo(other.month)
            return day.compareTo(other.day)
        }
    }

    private fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    private fun daysInMonth(year: Int, month1To12: Int): Int = when (month1To12) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    private fun toEpochDay(d: LocalYmd): Long {
        // Howard Hinnant's exact civil-from-days Gregorian formula (DST-free, leap-year exact)
        val y = d.year.toLong() - if (d.month <= 2) 1L else 0L
        val era = (if (y >= 0) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = d.month.toLong()
        val doy = (153L * (m + if (m > 2) -3L else 9L) + 2L) / 5L + d.day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    private fun daysBetween(start: LocalYmd, end: LocalYmd): Int =
        (toEpochDay(end) - toEpochDay(start)).toInt()

    private fun addCalendarMonthsClamped(base: LocalYmd, monthsToAdd: Int): LocalYmd {
        val zeroBasedMonth = (base.month - 1) + monthsToAdd
        val yearOffset = Math.floorDiv(zeroBasedMonth, 12)
        val targetYear = base.year + yearOffset
        val targetMonth = Math.floorMod(zeroBasedMonth, 12) + 1
        val maxDay = daysInMonth(targetYear, targetMonth)
        return LocalYmd(targetYear, targetMonth, base.day.coerceAtMost(maxDay))
    }

    private fun millisToLocalYmd(millis: Long): LocalYmd {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return LocalYmd(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /**
     * Single centralized baby age calculator using the device's local calendar date.
     * Accurately accounts for exact days per month (28/29/30/31) and leap years.
     */
    fun calculateBabyAge(birthMillis: Long, nowMillis: Long = System.currentTimeMillis()): BabyAge {
        val birth = millisToLocalYmd(birthMillis)
        val today = millisToLocalYmd(nowMillis)

        if (today < birth) {
            return BabyAge(
                years = 0,
                months = 0,
                days = 0,
                totalMonths = 0,
                isFuture = true,
                daysUntilBirth = daysBetween(today, birth).coerceAtLeast(1)
            )
        }

        var totalMonths = (today.year - birth.year) * 12 + (today.month - birth.month)
        var anchor = addCalendarMonthsClamped(birth, totalMonths)
        if (anchor > today) {
            totalMonths -= 1
            anchor = addCalendarMonthsClamped(birth, totalMonths)
        }

        val safeTotalMonths = totalMonths.coerceAtLeast(0)
        val years = safeTotalMonths / 12
        val months = safeTotalMonths % 12
        val days = daysBetween(anchor, today).coerceAtLeast(0)

        return BabyAge(
            years = years,
            months = months,
            days = days,
            totalMonths = safeTotalMonths
        )
    }

    fun calculateBabyAgeText(birthMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        return calculateBabyAge(birthMillis, nowMillis).formatPortuguese()
    }

    fun calculateBabyAgeMonths(birthMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        return calculateBabyAge(birthMillis, nowMillis).totalMonths
    }

    fun currentLocalDateKey(nowMillis: Long = System.currentTimeMillis()): Int {
        val d = millisToLocalYmd(nowMillis)
        return d.year * 10_000 + d.month * 100 + d.day
    }

    fun millisUntilNextLocalMidnight(nowMillis: Long = System.currentTimeMillis()): Long {
        val nextMidnight = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (nextMidnight.timeInMillis - nowMillis).coerceAtLeast(1_000L)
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

    fun parseDateTimeInput(dateText: String, timeText: String): Long? {
        return try {
            val cleanDate = dateText.trim()
            val cleanTime = timeText.trim()
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", ptBrLocale).apply { isLenient = false }
            sdf.parse("$cleanDate $cleanTime")?.time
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
