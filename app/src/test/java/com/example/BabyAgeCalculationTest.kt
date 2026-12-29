package com.example

import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class BabyAgeCalculationTest {

    private fun localDateMillis(year: Int, month1To12: Int, day: Int, hour: Int = 12): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1To12 - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun exampleFromSpec_oct15ToDec29_is2MonthsAnd14Days() {
        val birth = localDateMillis(2026, 10, 15)
        val today = localDateMillis(2026, 12, 29)

        val age = DateUtils.calculateBabyAge(birth, today)
        assertEquals(0, age.years)
        assertEquals(2, age.months)
        assertEquals(14, age.days)
        assertEquals(2, age.totalMonths)
        assertEquals("2 meses e 14 dias", DateUtils.calculateBabyAgeText(birth, today))
        assertEquals(2, DateUtils.calculateBabyAgeMonths(birth, today))
    }

    @Test
    fun exactMonthTransitions_respect31And30DayMonths() {
        val birth = localDateMillis(2026, 10, 15)

        // October has 31 days: Nov 14 is 30 days (NOT 1 month yet!)
        assertEquals("30 dias", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 11, 14)))
        assertEquals("1 mês", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 11, 15)))
        assertEquals("1 mês e 1 dia", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 11, 16)))

        // November has 30 days: Dec 14 is 1 mês e 29 dias
        assertEquals("1 mês e 29 dias", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 12, 14)))
        assertEquals("2 meses", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 12, 15)))
    }

    @Test
    fun oneYearAndAbove_displaysYearsMonthsAndDays() {
        val birth = localDateMillis(2025, 10, 15)

        assertEquals("1 ano", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 10, 15)))
        assertEquals("1 ano e 1 dia", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 10, 16)))
        assertEquals("1 ano e 2 meses", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 12, 15)))
        assertEquals("1 ano, 2 meses e 14 dias", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 12, 29)))
        assertEquals(14, DateUtils.calculateBabyAgeMonths(birth, localDateMillis(2026, 12, 29)))

        // 2+ years also displays years, months, and days
        assertEquals("2 anos, 2 meses e 14 dias", DateUtils.calculateBabyAgeText(birth, localDateMillis(2027, 12, 29)))
    }

    @Test
    fun leapYearAndMonthEndClamping_neverProduceNegativeDays() {
        // Leap year 2024: February has 29 days
        val birthLeapFeb15 = localDateMillis(2024, 2, 15)
        assertEquals("28 dias", DateUtils.calculateBabyAgeText(birthLeapFeb15, localDateMillis(2024, 3, 14)))
        assertEquals("1 mês", DateUtils.calculateBabyAgeText(birthLeapFeb15, localDateMillis(2024, 3, 15)))

        // Non-leap year 2025: February has 28 days
        val birthNonLeapFeb15 = localDateMillis(2025, 2, 15)
        assertEquals("27 dias", DateUtils.calculateBabyAgeText(birthNonLeapFeb15, localDateMillis(2025, 3, 14)))
        assertEquals("1 mês", DateUtils.calculateBabyAgeText(birthNonLeapFeb15, localDateMillis(2025, 3, 15)))

        // Born on Jan 31 in leap year 2024
        val birthJan31 = localDateMillis(2024, 1, 31)
        assertEquals("1 mês", DateUtils.calculateBabyAgeText(birthJan31, localDateMillis(2024, 2, 29)))
        assertEquals("1 mês e 1 dia", DateUtils.calculateBabyAgeText(birthJan31, localDateMillis(2024, 3, 1)))
        assertEquals("2 meses", DateUtils.calculateBabyAgeText(birthJan31, localDateMillis(2024, 3, 31)))

        // Born on Feb 29 (leap day)
        val birthLeapDay = localDateMillis(2024, 2, 29)
        assertEquals("1 ano", DateUtils.calculateBabyAgeText(birthLeapDay, localDateMillis(2025, 2, 28)))
        assertEquals("1 ano e 1 dia", DateUtils.calculateBabyAgeText(birthLeapDay, localDateMillis(2025, 3, 1)))
    }

    @Test
    fun sameDayAndFutureBirthDates_handledGracefully() {
        val birth = localDateMillis(2026, 10, 15)
        assertEquals("Recém-nascido", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 10, 15)))
        assertEquals("Chega amanhã", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 10, 14)))
        assertEquals("Faltam 5 dias", DateUtils.calculateBabyAgeText(birth, localDateMillis(2026, 10, 10)))
    }
}
