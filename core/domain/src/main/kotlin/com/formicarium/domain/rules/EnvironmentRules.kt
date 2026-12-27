package com.formicarium.domain.rules

import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.Season
import com.formicarium.domain.model.Weather
import kotlin.math.PI
import kotlin.math.sin

/**
 * Makroiklim kuralları. Amaç bir hava tahmin motoru değil, mevsimsel sıcaklık/nem/yağış
 * rejimini kararlı ve türlerin fizyolojisini anlamlı etkileyecek biçimde üretmektir.
 */
object EnvironmentRules {
    fun transitionWeather(season: Season, rng: RandomSource): Weather {
        val roll = rng.nextDouble()
        val cumulative = when (season) {
            Season.SPRING -> doubleArrayOf(0.38, 0.65, 0.92, 0.95, 1.0, 1.0, 1.0)      // + v2 DROUGHT
            Season.SUMMER -> doubleArrayOf(0.50, 0.68, 0.80, 0.98, 1.0, 1.0, 1.0)
            Season.AUTUMN -> doubleArrayOf(0.30, 0.60, 0.90, 0.92, 0.99, 1.0, 1.0)
            Season.WINTER -> doubleArrayOf(0.20, 0.50, 0.66, 0.66, 0.86, 1.0, 1.0)
        }
        val order = Weather.entries
        for (i in order.indices) if (roll < cumulative[i]) return order[i]
        return Weather.CLEAR
    }

    /**
     * Yeni bir günün ortam hedeflerini belirler. Gün değiştiğinde motor tarafından çağrılır.
     */
    fun startDay(env: EnvironmentState, calendar: SimCalendar, rng: RandomSource) {
        env.dayOfYear = calendar.dayOfYear
        env.year = calendar.year
        env.season = calendar.season
        env.daylightHours = calendar.daylightHours
        // v2.0: hava artık WeatherEngine tarafından ayrı RNG akışıyla yönetiliyor.
        // Günlük hedef değerler burada o anki hava durumuna göre üretilir.
        // Yıllık ortalama 14 °C, genlik 9 °C; en sıcak günler yaklaşık 19 Temmuz'a denk gelir.
        // Mevsim geçişleri ayrık sıçramalar değil, sürekli bir sıcaklık eğrisi izler.
        val seasonalMean = 14.0 + 9.0 * kotlin.math.cos(2.0 * PI * (calendar.dayOfYear - 200) / 365.0)
        val weatherOffset = when (env.weather) {
            Weather.CLEAR -> 0.0
            Weather.CLOUDY -> -1.2
            Weather.RAIN -> -2.5
            Weather.HEATWAVE -> 6.0
            Weather.COLD_SNAP -> -8.0
            Weather.SNOW -> -4.0
            Weather.DROUGHT -> 4.5
        }
        env.dailyMeanTemperatureC = seasonalMean + weatherOffset + (rng.nextDouble() - 0.5) * 5.0
        val seasonalHumidity = when (calendar.season) {
            Season.SPRING -> 64.0
            Season.SUMMER -> 54.0
            Season.AUTUMN -> 72.0
            Season.WINTER -> 79.0
        }
        val weatherHumidity = when (env.weather) {
            Weather.CLEAR -> -5.0
            Weather.CLOUDY -> 4.0
            Weather.RAIN -> 16.0
            Weather.HEATWAVE -> -15.0
            Weather.COLD_SNAP -> 2.0
            Weather.SNOW -> 8.0
            Weather.DROUGHT -> -18.0
        }
        env.dailyMeanHumidityPercent = (seasonalHumidity + weatherHumidity + (rng.nextDouble() - 0.5) * 10.0).coerceIn(25.0, 98.0)
        env.rainfallMm = when (env.weather) {
            Weather.RAIN -> 3.0 + rng.nextDouble() * 18.0
            Weather.SNOW -> 1.0 + rng.nextDouble() * 5.0
            Weather.DROUGHT -> 0.0
            else -> 0.0
        }
        applyHour(env, calendar)
    }

    /**
     * Saatlik sıcaklık/nem salınımını günün ortalamasından üretir. Sıcaklık en yüksek
     * değerine yaklaşık 15:00'te, en düşük değerine 03:00 civarında ulaşır.
     */
    fun applyHour(env: EnvironmentState, calendar: SimCalendar) {
        val amplitude = when (env.season) {
            Season.SPRING -> 6.5
            Season.SUMMER -> 8.0
            Season.AUTUMN -> 5.5
            Season.WINTER -> 3.0
        }
        val phase = 2.0 * PI * (calendar.hourFraction - 9.0) / 24.0
        val diurnal = sin(phase)
        env.hourOfDay = calendar.hour
        env.airTemperatureC = env.dailyMeanTemperatureC + amplitude * diurnal
        env.humidityPercent = (env.dailyMeanHumidityPercent - 5.0 * diurnal).coerceIn(20.0, 99.0)
        // Toprak sıcaklığı havadan gecikmeli ve düşük genlikli salınır; en sıcak dönem
        // yaklaşık temmuz ortasıdır. 15 °C yıllık ortalama + 6 °C genlik kullanılan modeldir.
        val deepSeasonal = 15.0 + 6.0 * kotlin.math.cos(2.0 * PI * (calendar.dayOfYear - 200) / 365.0)
        val weatherDeepShift = when (env.weather) {
            Weather.HEATWAVE -> 1.5
            Weather.COLD_SNAP -> -1.5
            Weather.SNOW -> -0.8
            Weather.RAIN -> 0.2
            Weather.DROUGHT -> 0.9
            else -> 0.0
        }
        env.deepSoilTemperatureC = (deepSeasonal + weatherDeepShift).coerceIn(0.5, 30.0)
    }

    /** Yağışın toplayıcılık üzerindeki günlük etkisi: 1 = engel yok, 0 = durma. */
    fun weatherForagingFactor(weather: Weather): Double = when (weather) {
        Weather.CLEAR -> 1.0
        Weather.CLOUDY -> 0.95
        Weather.RAIN -> 0.35
        Weather.HEATWAVE -> 0.55
        Weather.COLD_SNAP -> 0.35
        Weather.SNOW -> 0.15
        Weather.DROUGHT -> 0.8
    }

    /** Toprak yüzeyi nemi için yağış katkısı; günlük besin yenilenmesini etkiler. */
    fun rainRegenerationFactor(weather: Weather): Double = when (weather) {
        Weather.CLEAR -> 1.0
        Weather.CLOUDY -> 0.95
        Weather.RAIN -> 1.25
        Weather.HEATWAVE -> 0.55
        Weather.COLD_SNAP -> 0.6
        Weather.SNOW -> 0.45
        Weather.DROUGHT -> 0.5
    }
}
