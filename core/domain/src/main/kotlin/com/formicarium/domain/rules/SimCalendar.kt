package com.formicarium.domain.rules

import com.formicarium.domain.model.Season
import com.formicarium.domain.model.SimulationTiming
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Simülasyon takvimi. Yıl 1, 1 Mart'ta başlar; böylece ilk sezon ilkbahardır.
 * Ay adları 1..12'dir ve artık yıl yoktur (365 gün).
 */
data class SimCalendar(
    val tick: Long,
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val dayOfYear: Int,
    val hour: Int,
    val minute: Int,
    val season: Season,
    val dayIndex: Long,
    val daylightHours: Double,
) {
    val hourFraction: Double get() = hour + minute / 60.0
}

object CalendarRules {
    private val monthLengths = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    fun at(tick: Long): SimCalendar {
        require(tick >= 0) { "Tick negatif olamaz" }
        val daysElapsed = tick / SimulationTiming.TICKS_PER_DAY
        val ticksIntoDay = tick % SimulationTiming.TICKS_PER_DAY
        val absoluteZeroBasedDay = (SimulationTiming.START_DAY_OF_YEAR - 1) + daysElapsed
        val year = (absoluteZeroBasedDay / SimulationTiming.DAYS_PER_YEAR + 1).toInt()
        val dayOfYear = (absoluteZeroBasedDay % SimulationTiming.DAYS_PER_YEAR + 1).toInt()
        var remaining = dayOfYear
        var month = 1
        while (remaining > monthLengths[month - 1]) {
            remaining -= monthLengths[month - 1]
            month++
        }
        val minutesOfDay = (ticksIntoDay * 24 * 60 / SimulationTiming.TICKS_PER_DAY).toInt()
        val hour = minutesOfDay / 60
        val minute = minutesOfDay % 60
        return SimCalendar(
            tick = tick,
            year = year,
            month = month,
            dayOfMonth = remaining,
            dayOfYear = dayOfYear,
            hour = hour,
            minute = minute,
            season = seasonOf(dayOfYear),
            dayIndex = daysElapsed,
            daylightHours = daylightHours(dayOfYear),
        )
    }

    fun seasonOf(dayOfYear: Int): Season = when (dayOfYear) {
        in 60..151 -> Season.SPRING
        in 152..243 -> Season.SUMMER
        in 244..334 -> Season.AUTUMN
        else -> Season.WINTER
    }

    /**
     * 50° kuzey enlemi için yaklaşık gün ışığı süresi. Gerçek astronomik hesap değil,
     * mevsimsel aydınlık/karanlık oranını doğru yönde ve makul aralıkta tutan bir yaklaşımdır.
     */
    fun daylightHours(dayOfYear: Int): Double {
        val phase = 2.0 * PI * (dayOfYear - 80) / SimulationTiming.DAYS_PER_YEAR
        return (12.0 + 4.2 * sin(phase)).coerceIn(7.5, 16.5)
    }

    /**
     * Gün içi aktivite katsayısı: gündüz 1.0, gece 0.25, şafak/alacakaranlıkta yumuşak geçiş.
     */
    fun daylightActivity(calendar: SimCalendar): Double {
        val sunrise = 12.0 - calendar.daylightHours / 2.0
        val sunset = 12.0 + calendar.daylightHours / 2.0
        val h = calendar.hourFraction
        return when {
            h in (sunrise + 0.5)..(sunset - 0.5) -> 1.0
            h in (sunrise - 0.5)..sunrise || h in sunset..(sunset + 0.5) || h in (sunrise + 0.5)..sunset -> 0.6
            else -> 0.25
        }
    }

    /** Gün batımından sonraki gece süresi 1'e yaklaşır; ışık döngüsünde kullanılır. */
    fun nightFactor(calendar: SimCalendar): Double = 1.0 - daylightActivity(calendar).coerceIn(0.0, 1.0).let { (it - 0.25) / 0.75 }

    /** Kışın ortasına (gündönümü civarı) 1, yaza doğru 0'a düşen soğuk şiddeti. */
    fun winterSeverity(dayOfYear: Int): Double {
        val phase = 2.0 * PI * (dayOfYear - 15) / SimulationTiming.DAYS_PER_YEAR
        return ((1.0 + cos(phase)) / 2.0).coerceIn(0.0, 1.0)
    }
}
