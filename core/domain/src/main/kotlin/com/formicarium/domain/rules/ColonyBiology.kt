package com.formicarium.domain.rules

import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.BroodStage
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.ForagingStrategy
import com.formicarium.domain.model.Season
import com.formicarium.domain.model.SpeciesProfile
import kotlin.math.exp
import kotlin.math.pow

/**
 * Koloni fizyolojisi: enerji talebi, sıcaklığa bağlı gelişim, kraliçe yumurtlama hızı, işçi
 * görev payları. Tüm sabitler model parametresidir; biyolojik veri aralıkları [SpeciesProfile]
 * içinden gelir.
 */
object ColonyBiology {
    const val QUEEN_RATION = 8.0
    const val WORKER_RATION = 1.0
    const val NURSE_RATION = 1.05
    const val SCOUT_RATION = 1.15
    const val SOLDIER_RATION = 1.5
    const val EGG_RATION = 0.05
    const val LARVA_RATION = 0.45
    const val PUPA_RATION = 0.18
    const val LARVA_PROTEIN = 0.15
    const val PUPA_PROTEIN = 0.05
    const val QUEEN_PROTEIN = 0.35
    const val WORKER_FORAGER_FRACTION = 0.60
    const val NURSE_CARE_CAPACITY_PER_NURSE = 12.0

    fun adultEnergyDemandPerDay(colony: Colony): Double {
        val c = colony.counts
        return c.workers * WORKER_RATION + c.nurses * NURSE_RATION + c.scouts * SCOUT_RATION +
            c.soldiers * SOLDIER_RATION + c.queens * QUEEN_RATION
    }

    fun broodEnergyDemandPerDay(colony: Colony): Double =
        colony.broodCount(BroodStage.EGG) * EGG_RATION +
            colony.broodCount(BroodStage.LARVA) * LARVA_RATION +
            colony.broodCount(BroodStage.PUPA) * PUPA_RATION

    fun energyDemandPerDay(colony: Colony): Double = adultEnergyDemandPerDay(colony) + broodEnergyDemandPerDay(colony)

    /** Protein talebi ağırlıklı olarak larva büyümesi, pupa dokusu ve kraliçenin yumurta üretimidir. */
    fun proteinDemandPerDay(colony: Colony): Double =
        colony.broodCount(BroodStage.LARVA) * LARVA_PROTEIN +
            colony.broodCount(BroodStage.PUPA) * PUPA_PROTEIN +
            colony.counts.queens * QUEEN_PROTEIN

    /** Sıcaklık uygunluğu 0..1: türün tercih aralığının dışında üstel olarak düşer. */
    fun thermalSuitability(profile: SpeciesProfile, temperatureC: Double): Double {
        val range = profile.temperatureRangeC
        if (temperatureC in range.min..range.max) {
            val half = ((range.max - range.min) / 2.0).coerceAtLeast(2.0)
            return (1.0 - 0.25 * kotlin.math.abs(temperatureC - range.midpoint) / half).coerceIn(0.72, 1.0)
        }
        val distance = if (temperatureC < range.min) range.min - temperatureC else temperatureC - range.max
        val width = ((range.max - range.min) / 2.0).coerceAtLeast(4.0)
        return (exp(-((distance / width).pow(2)) ) * 0.65).coerceIn(0.03, 0.7)
    }

    /**
     * Kış diapause katsayısı. Diapause gerektiren türlerde kışın üreme neredeyse durur;
     * soğuk ama kışa girmemiş günlerde de metabolizma yavaşlar.
     */
    fun diapauseFactor(profile: SpeciesProfile, env: EnvironmentState, calendar: SimCalendar): Double {
        if (!profile.diapauseRequired) return 1.0
        return when {
            calendar.season == Season.WINTER -> 0.10
            // İlkbahar başı ve sonbahar sonu geçiş dönemidir; kış uykusundan çıkış kademelidir.
            calendar.season == Season.SPRING && calendar.dayOfYear < 75 -> 0.55
            calendar.season == Season.AUTUMN && calendar.dayOfYear > 315 -> 0.55
            env.airTemperatureC < 10.0 -> 0.55
            else -> 1.0
        }
    }

    /**
     * Kuluçka odası sıcaklığına göre gelişim hızı. Alt eşiğin altında neredeyse durur; referans
     * sıcaklık aralığında 1.0; aşırı sıcakta sıcaklık stresiyle düşer.
     */
    fun broodThermalFactor(profile: SpeciesProfile, env: EnvironmentState): Double {
        val temp = env.deepSoilTemperatureC
        val base = profile.developmentBaseTempC
        val refMid = profile.developmentReferenceTempC.midpoint
        val refMax = profile.developmentReferenceTempC.max
        if (temp <= base) return 0.04
        val below = ((temp - base) / (refMid - base).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
        val heat = if (temp > refMax) (1.0 - ((temp - refMax) / 12.0).coerceIn(0.0, 0.6)) else 1.0
        return (below * heat).coerceIn(0.04, 1.1)
    }

    /**
     * Dışarı iş yapabilirliği: tür sıcaklık uygunluğu × gün ışığı × hava × diapause × sağlık/moral.
     * 1.0 tam aktivite, 0.0 hareketsizliktir.
     */
    fun activityFactor(colony: Colony, env: EnvironmentState, calendar: SimCalendar): Double {
        val profile = colony.profile
        val thermal = thermalSuitability(profile, env.airTemperatureC)
        val daylight = CalendarRules.daylightActivity(calendar)
        val weather = EnvironmentRules.weatherForagingFactor(env.weather)
        val diapause = diapauseFactor(profile, env, calendar).let { 0.25 + 0.75 * it }
        val health = (0.35 + 0.65 * colony.health).coerceIn(0.1, 1.0)
        val morale = (0.40 + 0.60 * colony.morale).coerceIn(0.1, 1.0)
        val stress = (1.0 - 0.35 * colony.stress.coerceIn(0.0, 1.0))
        return (thermal * daylight * weather * diapause * health * morale * stress).coerceIn(0.0, 1.0)
    }

    /** Bakıcı başına 12 kuluçka bireyi tam bakım kapasitesi kabul edilir. Yetersiz bakım gelişimi yavaşlatır. */
    fun broodCareFactor(colony: Colony): Double {
        val brood = colony.broodCount
        if (brood <= 0) return 1.0
        val coverage = colony.counts.nurses * NURSE_CARE_CAPACITY_PER_NURSE / brood
        return (0.35 + 0.65 * coverage.coerceIn(0.0, 1.3)).coerceIn(0.35, 1.2)
    }

    /**
     * Yaşlılıkta kraliçe doğurganlığı. Ömrünün son %25'inde kademeli düşer; ani ölüm ayrı hazard ile olur.
     */
    fun queenFecundityFactor(colony: Colony): Double {
        val queens = colony.ants.filter { it.role == AntRole.QUEEN }
        if (queens.isEmpty()) return 0.0
        val lifespan = colony.traits.queenLifespanDays.coerceAtLeast(1.0)
        val average = queens.map { (it.ageDays / lifespan).coerceIn(0.0, 1.5) }.average()
        return when {
            average < 0.75 -> 1.0
            average < 1.0 -> 1.0 - (average - 0.75) / 0.25 * 0.55
            else -> 0.25
        }
    }

    /**
     * Günlük yumurta üretim hedefi. Büyüme lojistik bir eğri izler: küçük koloni az, orta koloni
     * hedefe yaklaştıkça artan, hedefe yaklaşırken azalan yumurta üretir. Bu, sınırsız üstel
     * büyümeyi engeller.
     */
    fun eggProductionTargetPerDay(colony: Colony, env: EnvironmentState, calendar: SimCalendar): Double {
        if (!colony.alive || colony.counts.queens <= 0) return 0.0
        val target = colony.traits.maturePopulationTarget.toDouble().coerceAtLeast(50.0)
        val ratio = (colony.counts.nonQueenWorkforce / target).coerceAtLeast(0.0)
        val maturityCurve = ratio.pow(0.30) * (1.0 - ratio).coerceAtLeast(0.02)
        val thermal = thermalSuitability(colony.profile, env.airTemperatureC)
        val diapause = diapauseFactor(colony.profile, env, calendar)
        val condition = (0.35 + 0.65 * colony.health).coerceIn(0.1, 1.0) *
            (0.45 + 0.55 * colony.morale).coerceIn(0.1, 1.0) *
            (1.0 - 0.75 * colony.proteinStress.coerceIn(0.0, 1.0)) *
            (1.0 - 0.60 * colony.hungerDays.coerceIn(0.0, 1.0))
        // Bakıcı kapasitesi kuluçka yükünün altında kalırsa kraliçe yumurta üretimini kısar.
        // Bu, gerçek kolonilerdeki bakım-kaynaklı geri bildirimin model karşılığıdır.
        val brood = colony.broodCount
        val broodCapacity = colony.counts.nurses * NURSE_CARE_CAPACITY_PER_NURSE
        // Kalan bakım kapasitesi kadarlık yeni yumurta üretimine izin verilir. Böylece yumurta
        // sayısı bakıcıların taşıyamayacağı kadar birikmez; kapasite dolunca üreme durur.
        val broodFeedback = if (brood <= 2) 1.0 else ((broodCapacity * 0.92 - brood) / broodCapacity).coerceIn(0.0, 1.0)
        // Depo azaldıkça kraliçe yatırımı kısar; ani "üret-sonra-aç kal" salınımlarını yumuşatır.
        val demand = energyDemandPerDay(colony).coerceAtLeast(1.0)
        val reserveDays = colony.foodTotalWde() / demand
        val reserveFactor = ((reserveDays - 0.6) / 2.4).coerceIn(0.05, 1.0)
        val fecundity = queenFecundityFactor(colony)
        val winterRefractory = if (calendar.season == Season.WINTER) 0.15 else 1.0
        return colony.traits.eggRateCapacityPerDay * colony.counts.queens * maturityCurve *
            thermal * diapause * condition * fecundity * winterRefractory * broodFeedback * reserveFactor
    }

    /** Koloninin günlük toplam toplayıcılık kapasitesi (WDE/gün). */
    fun grossForagingCapacityPerDay(colony: Colony, env: EnvironmentState, calendar: SimCalendar): Double {
        val profile = colony.profile
        val foragers = colony.counts.workers * WORKER_FORAGER_FRACTION
        val scoutingBonus = 1.0 + (colony.counts.scouts * 0.012).coerceAtMost(0.15)
        val strategyYield = ForagingRules.grossYieldPerForagerDay(profile.foragingStrategy)
        return foragers * strategyYield * scoutingBonus * activityFactor(colony, env, calendar)
    }

    /**
     * Yeni yetişkinlerin rol dağılımı. Asker üretimi adaptiftir: son saldırı baskısı arttıkça
     * hedef asker oranı yükselir. Bakıcı ve kaşif oranları türün iş bölümüne göre model politikasıdır.
     */
    fun recruitAdults(colony: Colony, emerged: Int, proteinAvailable: Boolean = true) {
        if (emerged <= 0) return
        val profile = colony.profile
        val totalAfter = colony.counts.nonQueenWorkforce + emerged
        val nurseShare = 0.22
        val scoutShare = when (profile.foragingStrategy) {
            ForagingStrategy.SOLO -> 0.06
            ForagingStrategy.TRAIL -> 0.08
            ForagingStrategy.GROUP_RAID -> 0.10
        }
        val baseSoldierShare = if (profile.hasSoldiers) {
            0.05 + 0.06 * (profile.aggressionLevel / 10.0)
        } else 0.0
        val adaptiveSoldierShare = if (profile.hasSoldiers) {
            (baseSoldierShare + 0.12 * colony.recentAttackPressure.coerceIn(0.0, 1.0)).coerceAtMost(0.22)
        } else 0.0
        colony.soldierTargetFraction = adaptiveSoldierShare
        var left = emerged
        if (profile.hasSoldiers) {
            val wantSoldiers = (totalAfter * adaptiveSoldierShare).toInt().let { it - colony.counts.soldiers }
            val add = if (proteinAvailable) wantSoldiers.coerceIn(0, left) else (wantSoldiers * 0.35).toInt().coerceIn(0, left)
            colony.counts.add(AntRole.SOLDIER, add)
            left -= add
        }
        if (left > 0) {
            val wantNurses = (totalAfter * nurseShare).toInt() - colony.counts.nurses
            val add = wantNurses.coerceIn(0, left)
            colony.counts.add(AntRole.NURSE, add)
            left -= add
        }
        if (left > 0) {
            val wantScouts = (totalAfter * scoutShare).toInt() - colony.counts.scouts
            val add = wantScouts.coerceIn(0, left)
            colony.counts.add(AntRole.SCOUT, add)
            left -= add
        }
        if (left > 0) colony.counts.add(AntRole.WORKER, left)
        colony.stats.births += emerged
    }
}
