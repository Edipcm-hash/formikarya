package com.formicarium.domain

import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.Season
import com.formicarium.domain.model.SimulationTiming
import com.formicarium.domain.model.Weather
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.rules.EnvironmentRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CalendarAndEnvironmentTest {
    @Test
    fun `simulasyon 15 Nisan sabahi baslar`() {
        val c = CalendarRules.at(0)
        assertEquals(1, c.year)
        assertEquals(4, c.month)
        assertEquals(15, c.dayOfMonth)
        assertEquals(105, c.dayOfYear)
        assertEquals(Season.SPRING, c.season)
        assertEquals(0, c.hour)
        assertEquals(0, c.minute)
        assertEquals(0L, c.dayIndex)
    }

    @Test
    fun `gun ve yil sinirlari dogru hesaplanir`() {
        val tpd = SimulationTiming.TICKS_PER_DAY
        val beforeMidnight = CalendarRules.at(tpd - 1)
        val midnight = CalendarRules.at(tpd)
        assertEquals(23, beforeMidnight.hour)
        assertEquals(57, beforeMidnight.minute)
        assertEquals(16, midnight.dayOfMonth)
        assertEquals(0, midnight.hour)
        assertEquals(1L, midnight.dayIndex)
        val newYear = CalendarRules.at(365L * tpd)
        assertEquals(2, newYear.year)
        assertEquals(4, newYear.month)
        assertEquals(15, newYear.dayOfMonth)
        assertEquals(105, newYear.dayOfYear)
        assertEquals(365L, newYear.dayIndex)
    }

    @Test
    fun `ay uzunluklari ve mevsim sinirlari tutarlidir`() {
        val tpd = SimulationTiming.TICKS_PER_DAY
        assertEquals(30, CalendarRules.at(15L * tpd).dayOfMonth) // 30 Nisan
        assertEquals(4, CalendarRules.at(15L * tpd).month)
        assertEquals(5, CalendarRules.at(16L * tpd).month) // 1 Mayis
        assertEquals(1, CalendarRules.at(16L * tpd).dayOfMonth)
        assertEquals(Season.SUMMER, CalendarRules.seasonOf(152))
        assertEquals(Season.SUMMER, CalendarRules.seasonOf(243))
        assertEquals(Season.AUTUMN, CalendarRules.seasonOf(244))
        assertEquals(Season.WINTER, CalendarRules.seasonOf(335))
        assertEquals(Season.WINTER, CalendarRules.seasonOf(59))
        assertEquals(Season.SPRING, CalendarRules.seasonOf(60))
        assertEquals(Season.SPRING, CalendarRules.seasonOf(151))
    }

    @Test
    fun `gunduz yazda kisadan uzundur ve aktivite gece duser`() {
        val winter = CalendarRules.daylightHours(15)
        val summer = CalendarRules.daylightHours(200)
        assertTrue(summer > winter + 5.0)
        val noon = CalendarRules.at(SimulationTiming.TICKS_PER_DAY / 2)  // 12:00
        val night = CalendarRules.at(0)  // 00:00
        assertEquals(1.0, CalendarRules.daylightActivity(noon), 1e-9)
        assertEquals(0.25, CalendarRules.daylightActivity(night), 1e-9)
        assertTrue(CalendarRules.nightFactor(night) > CalendarRules.nightFactor(noon))
        assertTrue(CalendarRules.daylightHours(120) in 7.5..16.5)
        assertTrue(CalendarRules.daylightHours(365) in 7.5..16.5)
    }

    @Test
    fun `hava gecisleri tohumlu ve mevcut hava degerleri icinde`() {
        for (season in Season.entries) {
            val a = FixedRandom(0.01, 0.2, 0.4, 0.6, 0.8, 0.99)
            val b = FixedRandom(0.01, 0.2, 0.4, 0.6, 0.8, 0.99)
            repeat(6) { assertEquals(EnvironmentRules.transitionWeather(season, a), EnvironmentRules.transitionWeather(season, b)) }
        }
        for (season in Season.entries) {
            for (x in listOf(0.0, 0.25, 0.5, 0.75, 0.999)) {
                assertTrue(EnvironmentRules.transitionWeather(season, FixedRandom(x)) in Weather.entries)
            }
        }
    }

    @Test
    fun `gun baslangici ve saatlik salinim fiziksel olarak tutarlidir`() {
        val env = EnvironmentState()
        val winter = CalendarRules.at(0)
        val tpd = SimulationTiming.TICKS_PER_DAY
        val summerTick = tpd * 110 // yaklasik 3 Agustos
        val calendar = CalendarRules.at(summerTick)
        val rng = FixedRandom(0.01, 0.5, 0.5, 0.5)
        EnvironmentRules.startDay(env, calendar, rng)
        assertTrue(env.dailyMeanTemperatureC > 18.0)
        assertEquals(calendar.dayOfYear, env.dayOfYear)
        assertEquals(calendar.season, env.season)
        assertTrue(env.humidityPercent in 20.0..99.0)
        // 15:00 civari 03:00'dan sicak olmali
        EnvironmentRules.applyHour(env, CalendarRules.at(summerTick + tpd * 15 / 24)) // 15:00
        val afternoon = env.airTemperatureC
        EnvironmentRules.applyHour(env, CalendarRules.at(summerTick + tpd * 3 / 24)) // 03:00
        val night = env.airTemperatureC
        assertTrue(afternoon > night)
        assertTrue(env.deepSoilTemperatureC in 0.5..30.0)
        assertTrue(env.deepSoilTemperatureC < afternoon)
        assertTrue(winter.dayOfYear == 105)
    }

    @Test
    fun `yagmur ve sicak hava toplayiciligi ve besin yenilenmesini etkiler`() {
        assertTrue(EnvironmentRules.weatherForagingFactor(Weather.CLEAR) > EnvironmentRules.weatherForagingFactor(Weather.RAIN))
        assertTrue(EnvironmentRules.weatherForagingFactor(Weather.HEATWAVE) < 1.0)
        assertTrue(EnvironmentRules.weatherForagingFactor(Weather.SNOW) < 0.3)
        assertEquals(1.0, EnvironmentRules.weatherForagingFactor(Weather.CLEAR), 0.0)
        assertTrue(EnvironmentRules.rainRegenerationFactor(Weather.RAIN) > 1.0)
        assertTrue(EnvironmentRules.rainRegenerationFactor(Weather.HEATWAVE) < 1.0)
        assertTrue(SimulationTiming.TICKS_PER_DAY == 480L && SimulationTiming.TICK_SECONDS == 180L)
    }
}
