package com.formicarium.domain.model

import kotlin.math.max

/**
 * Simülasyon başlangıcında türün aralıklarından tohumlu RNG ile seçilen koloniye özgü yaşam ömrü ve
 * kapasite değerleri. Bu değerler türün literatür aralığının dışına çıkmaz.
 */
data class ColonyTraits(
    val maturePopulationTarget: Int,
    val workerLifespanDays: Double,
    val soldierLifespanDays: Double?,
    val queenLifespanDays: Double,
    val eggRateCapacityPerDay: Double,
    val developmentDays: Double,
)

data class InfectionState(
    var type: InfectionType = InfectionType.NONE,
    /** 0..1 arasında patojen yükü. */
    var load: Double = 0.0,
    var daysActive: Int = 0,
)

data class ColonyStats(
    var eggsLaid: Long = 0,
    var births: Long = 0,
    var deathsNatural: Long = 0,
    var deathsStarvation: Long = 0,
    var deathsDisease: Long = 0,
    var deathsBattle: Long = 0,
    var deathsOldAge: Long = 0,
    var foodCollectedWde: Double = 0.0,
    var foodConsumedWde: Double = 0.0,
    var battlesWon: Int = 0,
    var battlesLost: Int = 0,
    var enemiesKilled: Int = 0,
    var queensLost: Int = 0,
    var excavationCells: Int = 0,
    var maxPopulation: Int = 0,
)

/**
 * Bir karınca kolonisinin tüm kalıcı durumu.
 *
 * Gerçek nüfus [counts] içinde rol bazında kesindir. [ants] listesi kraliçelerin tamamını ve
 * işçi sınıflarından sınırlı sayıda gözlem örneklemini taşır; bu nedenle [counts] ile [ants]
 * arasındaki fark kasıtlıdır ve [Ant.representative] ile işaretlenir.
 */
class Colony(
    val id: Long,
    val profile: SpeciesProfile,
    val entrance: FieldPoint,
    val nest: NestGrid,
    val pheromones: PheromoneMap,
    val traits: ColonyTraits,
    val counts: CasteCounts = CasteCounts(),
    val ants: MutableList<Ant> = mutableListOf(),
    val brood: MutableList<BroodCohort> = mutableListOf(),
    val food: FoodInventory = FoodInventory(),
    val rivals: MutableMap<Long, Rivalry> = mutableMapOf(),
    val history: MutableList<ColonySample> = mutableListOf(),
    val deathCarry: MutableMap<AntRole, Double> = mutableMapOf(),
    val stats: ColonyStats = ColonyStats(),
    var foundedTick: Long = 0,
    var morale: Double = 0.8,
    var health: Double = 1.0,
    var stress: Double = 0.1,
    /** 0..1: açlık birikimi; 1'e yaklaşınca ölüm hızı ve kuluçka kaybı artar. */
    var hungerDays: Double = 0.0,
    /** 0..1: protein yetersizliği; larva gelişimini ve asker üretimini baskılar. */
    var proteinStress: Double = 0.0,
    var infection: InfectionState = InfectionState(),
    var middenLoad: Double = 0.0,
    var territoryShare: Double = 0.0,
    var recentAttackPressure: Double = 0.0,
    var soldierTargetFraction: Double = 0.0,
    var pendingEggs: Double = 0.0,
    var excavationUnits: Double = 0.0,
    var lastForagedPatchId: Long? = null,
    var lastNuptialFlightYear: Int = -1,
    var alive: Boolean = true,
    var orphanedTick: Long? = null,
    /** v2.0: veraset sayaçları; orphanedTick ile birlikte tutulur. */
    var orphanDays: Int = 0,
    var orphanTargetDays: Int = 0,
    var successionQueenReady: Boolean = false,
    /** v2.0: diapause (kış uykusu) durumu. */
    var isInDiapause: Boolean = false,
    var diapauseCounter: Int = 0,
    var diapauseEnteredTick: Long = -1L,
    /** v2.0: nuptial flight için tutulan kanatlı dişi sayısı (ayrı muhasebe). */
    var alateCount: Int = 0,
    var nuptialFlightsThisSeason: Int = 0,
    var collapsedTick: Long? = null,
    var lastDayProcessed: Long = -1,
) {
    val status: ColonyStatus
        get() = when {
            !alive -> ColonyStatus.COLLAPSED
            counts.queens == 0 -> ColonyStatus.ORPHANED
            else -> ColonyStatus.ACTIVE
        }

    val broodCount: Int get() = brood.sumOf { it.count }

    fun broodCount(stage: BroodStage): Int = brood.filter { it.stage == stage }.sumOf { it.count }

    fun totalPopulation(): Int = counts.adults + broodCount

    fun foodTotalWde(): Double = food.total()

    /**
     * Depo kapasitesi koloninin günlük enerji talebine ve türün depolama gün sayısına bağlıdır.
     * Bu, sabit bir "sihirli" üst sınır yerine büyüyen koloninin daha büyük ambar kurabilmesini sağlar.
     */
    fun foodCapacityWde(): Double {
        val adultDemand = antsDemandPerDay()
        val broodDemand = broodCount(BroodStage.EGG) * 0.05 + broodCount(BroodStage.LARVA) * 0.45 +
            broodCount(BroodStage.PUPA) * 0.18
        return max(25.0, (adultDemand + broodDemand) * profile.storageDays)
    }

    private fun antsDemandPerDay(): Double {
        // Rol başına günlük bakım enerjisi (işçi-günü eşdeğeri). Yumurta/larva/pupa ayrıca hesaplanır.
        return counts.workers * 1.0 + counts.nurses * 1.05 + counts.scouts * 1.15 +
            counts.soldiers * 1.5 + counts.queens * 8.0
    }

    fun rivalryWith(otherColonyId: Long): Rivalry = rivals.getOrPut(otherColonyId) { Rivalry() }

    fun ensureRivalEntries(otherColonyIds: Collection<Long>) {
        for (other in otherColonyIds) if (other != id) rivalryWith(other)
    }
}
