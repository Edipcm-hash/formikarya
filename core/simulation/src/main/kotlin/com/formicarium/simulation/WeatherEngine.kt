package com.formicarium.simulation

import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.Season
import com.formicarium.domain.model.Weather
import com.formicarium.domain.rules.SimCalendar
import kotlin.math.cos
import kotlin.math.PI

/** Hava değişimi olduğunda motora bildirilen küçük sonuç. */
data class WeatherChange(val from: Weather, val to: Weather)

/**
 * v2.0 — deterministik hava rejimi. Ana simülasyon RNG'sine dokunmaz; tohum + tick + amaç
 * etiketinden türetilmiş ayrı SplitMix64 akışı kullanır. Tek hava modeli EnvironmentState'tir.
 */
object WeatherEngine {
    private const val GOLDEN = -7046029254386353131L
    private const val WEATHER_SALT = 0x57E47A4C0FFEE001L

    private val winterWeights = mapOf(
        Weather.CLEAR to 0.35, Weather.CLOUDY to 0.30, Weather.RAIN to 0.10,
        Weather.DROUGHT to 0.05, Weather.COLD_SNAP to 0.15, Weather.SNOW to 0.05,
    )
    private val springWeights = mapOf(
        Weather.CLEAR to 0.35, Weather.CLOUDY to 0.25, Weather.RAIN to 0.30, Weather.DROUGHT to 0.10,
    )
    private val summerWeights = mapOf(
        Weather.CLEAR to 0.50, Weather.CLOUDY to 0.10, Weather.RAIN to 0.05,
        Weather.DROUGHT to 0.25, Weather.HEATWAVE to 0.10,
    )
    private val autumnWeights = mapOf(
        Weather.CLEAR to 0.35, Weather.CLOUDY to 0.30, Weather.RAIN to 0.25, Weather.DROUGHT to 0.10,
    )

    fun seasonalWeights(season: Season): Map<Weather, Double> = when (season) {
        Season.WINTER -> winterWeights
        Season.SPRING -> springWeights
        Season.SUMMER -> summerWeights
        Season.AUTUMN -> autumnWeights
    }

    /**
     * Hava durumunu ilerletir. Değişim yoksa null döner; değişimde [EnvironmentState.previousWeather]
     * eski değeri korur. `remainingTicks` her tick bir azalır; sıfırken yeni rejim seçilir.
     */
    fun advance(env: EnvironmentState, tick: Long, seed: Long, calendar: SimCalendar): WeatherChange? {
        var change: WeatherChange? = null
        if (env.weatherRemainingTicks <= 0) {
            val rng = SplitMix64(mix(seed, tick, WEATHER_SALT))
            val old = env.weather
            val chosen = chooseWeighted(env.season, old, rng)
            env.previousWeather = old
            env.weather = chosen
            env.weatherTransitionTick = tick
            env.weatherRemainingTicks = rng.nextIntInRange(240..720)
            if (chosen != old) {
                adjustDailyTargets(env, calendar, old, chosen, rng)
                change = WeatherChange(old, chosen)
            }
        }
        env.weatherRemainingTicks -= 1
        when (env.weather) {
            Weather.RAIN -> env.surfaceHumidity = (env.surfaceHumidity + 0.15).coerceAtMost(1.0)
            Weather.DROUGHT -> env.surfaceHumidity = (env.surfaceHumidity - 0.05).coerceAtLeast(0.0)
            else -> env.surfaceHumidity += (0.5 - env.surfaceHumidity) * 0.01
        }
        return change
    }

    private fun chooseWeighted(season: Season, current: Weather, rng: SplitMix64): Weather {
        val base = seasonalWeights(season)
        // Aynı rejimin üst üste seçilip olay üretmemesini engelle; başka olasılık varsa mevcut ağırlığı sıfırla.
        val others = base.values.sum() - (base[current] ?: 0.0)
        val weights = base.mapValues { (w, p) -> if (w == current && others > 0.0) 0.0 else p }
        val total = weights.values.sum()
        val roll = rng.nextDouble() * total
        var acc = 0.0
        for (w in Weather.entries) {
            val p = weights[w] ?: 0.0
            if (p <= 0.0) continue
            acc += p
            if (roll < acc) return w
        }
        return Weather.CLEAR
    }

    private fun adjustDailyTargets(
        env: EnvironmentState, calendar: SimCalendar, old: Weather, new: Weather, rng: SplitMix64,
    ) {
        val seasonalMean = 14.0 + 9.0 * cos(2.0 * PI * (calendar.dayOfYear - 200) / 365.0)
        env.dailyMeanTemperatureC = seasonalMean + temperatureOffset(new) + rng.nextDoubleInRange(-2.5, 2.5)
        val seasonalHumidity = when (calendar.season) {
            Season.SPRING -> 64.0; Season.SUMMER -> 54.0; Season.AUTUMN -> 72.0; Season.WINTER -> 79.0
        }
        env.dailyMeanHumidityPercent = (seasonalHumidity + humidityOffset(new) + rng.nextDoubleInRange(-5.0, 5.0)).coerceIn(25.0, 98.0)
        env.rainfallMm = when (new) {
            Weather.RAIN -> 3.0 + rng.nextDoubleInRange(0.0, 18.0)
            Weather.SNOW -> 1.0 + rng.nextDoubleInRange(0.0, 5.0)
            else -> 0.0
        }
        // Eski durumun offseti sadece belgelenmiş olması için okunur; hedefler yeni duruma göre kurulur.
        @Suppress("UNUSED_VARIABLE") val previousOffset = temperatureOffset(old)
    }

    private fun temperatureOffset(weather: Weather): Double = when (weather) {
        Weather.CLEAR -> 0.0; Weather.CLOUDY -> -1.2; Weather.RAIN -> -2.5; Weather.HEATWAVE -> 6.0
        Weather.COLD_SNAP -> -8.0; Weather.SNOW -> -4.0; Weather.DROUGHT -> 4.5
    }

    private fun humidityOffset(weather: Weather): Double = when (weather) {
        Weather.CLEAR -> -5.0; Weather.CLOUDY -> 4.0; Weather.RAIN -> 16.0; Weather.HEATWAVE -> -15.0
        Weather.COLD_SNAP -> 2.0; Weather.SNOW -> 8.0; Weather.DROUGHT -> -18.0
    }

    private fun mix(seed: Long, tick: Long, salt: Long): Long {
        var z = seed xor (tick * GOLDEN) xor salt
        z = (z xor (z ushr 30)) * -4658895280553007687L
        z = (z xor (z ushr 27)) * -7723592293110705685L
        return z xor (z ushr 31)
    }
}
