package com.formicarium.domain.rules

import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.InfectionType
import com.formicarium.domain.model.Weather
import kotlin.math.pow

/** Günlük hastalık ilerleyişinin saf sonucu. Motor bu sonucu koloni durumuna uygular. */
data class DiseaseDailyUpdate(
    val outbreak: Boolean,
    val recovered: Boolean,
    val newType: InfectionType,
    val newLoad: Double,
    val newDaysActive: Int,
    /** Sağlık çubuğundan düşülecek oran (0..1). */
    val healthLoss: Double,
)

/**
 * Bulaşıcı hastalık ve akar istilası modeli. Risk; nem, kalabalıklık, çöp odası yükü ve stresle
 * artar. Yayılma temas varsayımıyla yoğunluk terimiyle temsil edilir. Türlerin nem toleransı
 * [SpeciesProfile] üzerinden hesaba katılır.
 */
object DiseaseRules {
    private const val BASE_OUTBREAK_HAZARD_PER_DAY = 0.00022

    fun outbreakRiskPerDay(colony: Colony, env: EnvironmentState): Double {
        if (!colony.alive || colony.infection.type != InfectionType.NONE) return 0.0
        val profile = colony.profile
        val workforce = colony.counts.nonQueenWorkforce.coerceAtLeast(1)
        val crowding = (workforce / 3000.0).coerceIn(0.0, 2.5)
        val humidityExcess = ((env.humidityPercent - profile.humidityRangePercent.last) / 28.0).coerceAtLeast(0.0)
        val middenPressure = (colony.middenLoad / (workforce + 25.0)).coerceIn(0.0, 1.5)
        val hygienePenalty = 1.0 + 2.2 * middenPressure
        val risk = BASE_OUTBREAK_HAZARD_PER_DAY *
            (1.0 + 1.8 * crowding) *
            (1.0 + 5.0 * humidityExcess) *
            hygienePenalty *
            (1.0 + 1.5 * colony.stress.coerceIn(0.0, 1.0))
        return risk.coerceIn(0.0, 0.08)
    }

    /**
     * Bir günlük hastalık adımı. RNG tüketimi deterministiktir: salgın kontrolü, ardından
     * (hastalık varsa) iyileşme kontrolü.
     */
    fun advanceDay(colony: Colony, env: EnvironmentState, rng: RandomSource): DiseaseDailyUpdate {
        var type = colony.infection.type
        var load = colony.infection.load
        var daysActive = colony.infection.daysActive
        var outbreak = false
        var recovered = false
        var healthLoss = 0.0

        if (type == InfectionType.NONE) {
            val risk = outbreakRiskPerDay(colony, env)
            if (risk > 0.0 && rng.nextDouble() < risk) {
                val wet = env.humidityPercent > colony.profile.humidityRangePercent.last || env.weather == Weather.RAIN
                type = if (wet) InfectionType.FUNGAL else InfectionType.MITE
                load = 0.18
                daysActive = 1
                outbreak = true
            }
            return DiseaseDailyUpdate(outbreak, false, type, load, daysActive, 0.0)
        }

        daysActive++
        val workforce = colony.counts.nonQueenWorkforce.coerceAtLeast(1)
        val crowding = (workforce / 2500.0).coerceIn(0.0, 2.5)
        val excessHumidity = ((env.humidityPercent - colony.profile.humidityRangePercent.last) / 25.0).coerceAtLeast(0.0)
        val middenPressure = (colony.middenLoad / (workforce + 25.0)).coerceIn(0.0, 1.5)
        when (type) {
            InfectionType.FUNGAL -> {
                // Yüksek nem, stres ve kirli yuva taşıma kapasitesini (K) yükseltir; yük K'ya doğru
                // lojistik olarak yaklaşır. Koşullar düzelince aynı hızda geriler ve iyileşebilir.
                val carrying = (0.10 + 0.60 * excessHumidity + 0.30 * colony.stress + 0.25 * middenPressure).coerceIn(0.08, 0.95)
                val rate = (0.035 + 0.04 * excessHumidity + 0.015 * crowding).coerceIn(0.03, 0.10)
                load = (load + (carrying - load) * rate).coerceIn(0.0, 1.0)
            }
            InfectionType.MITE -> {
                val carrying = (0.08 + 0.28 * crowding + 0.50 * middenPressure + 0.20 * colony.stress).coerceIn(0.07, 0.92)
                val rate = (0.025 + 0.015 * crowding).coerceIn(0.02, 0.07)
                load = (load + (carrying - load) * rate).coerceIn(0.0, 1.0)
            }
            InfectionType.NONE -> Unit
        }
        healthLoss = load * (if (type == InfectionType.FUNGAL) 0.009 else 0.012)
        if (load < 0.14 && colony.health > 0.55) {
            val recoveryChance = 0.10 + 0.15 * colony.health
            if (rng.nextDouble() < recoveryChance) {
                recovered = true
                type = InfectionType.NONE
                load = 0.0
                daysActive = 0
            }
        }
        return DiseaseDailyUpdate(outbreak, recovered, type, load, daysActive, healthLoss)
    }

    /** Aktif hastalığın günlük ek ölüm riski çarpanı. */
    fun mortalityMultiplier(load: Double): Double = 1.0 + load.coerceIn(0.0, 1.0).pow(1.4) * 3.2
}
