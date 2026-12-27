package com.formicarium.domain

import com.formicarium.domain.model.Ant
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.BroodCohort
import com.formicarium.domain.model.BroodStage
import com.formicarium.domain.model.CasteCounts
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.ColonyTraits
import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.NestArchitect
import com.formicarium.domain.model.PheromoneMap
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.SpeciesProfile
import com.formicarium.domain.rules.RandomSource
import com.formicarium.domain.species.SpeciesCatalog

/** Testlerde kullanılan sabit rastgelelik kaynağı: sırayla verilen değerleri döndürür. */
class FixedRandom(vararg values: Double) : RandomSource {
    private val queue = ArrayDeque(values.toList())
    private var last = values.lastOrNull() ?: 0.0
    var calls: Int = 0
        private set

    override fun nextDouble(): Double {
        calls++
        if (queue.isNotEmpty()) last = queue.removeFirst()
        return last
    }
}

fun profile(id: SpeciesId = SpeciesId.MESSOR_BARBARUS): SpeciesProfile = SpeciesCatalog.require(id)

/**
 * Domain kural testleri için hafif, gerçekçi bir koloni örneği. Motor başlatılmaz; yalnızca
 * kuralların ihtiyaç duyduğu alanlar doldurulur.
 */
fun testColony(
    id: Long = 1L,
    species: SpeciesId = SpeciesId.MESSOR_BARBARUS,
    counts: CasteCounts = CasteCounts(queens = 1, workers = 100, soldiers = 6, scouts = 6, nurses = 20),
    brood: List<BroodCohort> = emptyList(),
    food: Double = 2_000.0,
    workerLifespanDays: Double = 300.0,
    developmentDays: Double = 50.0,
    queenLifespanYears: Int? = null,
    eggRateCapacityPerDay: Double = 400.0,
): Colony {
    val p = profile(species)
    val nest = NestArchitect.create(
        p,
        (p.nestDepthCm.first + p.nestDepthCm.last) / 2.0,
        counts.nonQueenWorkforce.coerceAtLeast(20), 200, 120,
    )
    val colony = Colony(
        id = id,
        profile = p,
        entrance = FieldPoint(10, 10),
        nest = nest,
        pheromones = PheromoneMap(30, 20),
        traits = ColonyTraits(
            maturePopulationTarget = p.colonySizeMature.first.coerceAtLeast(1_000),
            workerLifespanDays = workerLifespanDays,
            soldierLifespanDays = if (p.soldierLifespanDays != null) workerLifespanDays * 0.7 else null,
            queenLifespanDays = (queenLifespanYears ?: p.queenLifespanYears.first) * 365.0,
            eggRateCapacityPerDay = eggRateCapacityPerDay,
            developmentDays = developmentDays,
        ),
        counts = counts.copy(),
        food = com.formicarium.domain.model.FoodInventory(seeds = food, prey = food * 0.2, honeydew = food * 0.2),
        morale = 0.85,
        health = 0.95,
        stress = 0.1,
    )
    repeat(counts.queens) { index ->
        colony.ants.add(
            Ant(
                id = 10_000L + index,
                colonyId = id,
                role = AntRole.QUEEN,
                ageDays = 30.0,
                energy = 1.0,
                task = AntTask.QUEEN,
                position = GridPoint(100, 60),
                health = 0.95,
                representative = false,
            ),
        )
    }
    colony.brood.addAll(brood)
    return colony
}

fun brood(
    id: Long,
    stage: BroodStage,
    count: Int,
    ageDays: Double = 0.0,
    effectiveDays: Double = ageDays,
    health: Double = 0.95,
): BroodCohort = BroodCohort(
    id = id, stage = stage, ageDays = ageDays, effectiveDevelopmentDays = effectiveDays, count = count, health = health,
)
