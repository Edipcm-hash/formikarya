package com.formicarium.simulation

import com.formicarium.domain.model.Ant
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.BroodStage
import com.formicarium.domain.model.CasteCounts
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodLoad
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.WorldState
import kotlin.math.floor

/**
 * Gözlem örneklemini gerçek nüfus sayımlarına senkronize eder.
 *
 * Kraliçeler gerçek bireylerdir ve bu sınıf tarafından üretilmez. İşçi/asker/kaşif/bakıcı
 * örneklemleri rol sayılarına orantılı seçilir; her rolden en az bir birey gösterilir.
 * Bir örnek birey yaşlanıp öldüğünde yerine aynı rolden yeni bir gözlem bireyi atanır.
 */
object RepresentativeSampler {
    private val workerRoles = listOf(AntRole.WORKER, AntRole.SOLDIER, AntRole.SCOUT, AntRole.NURSE)

    fun ensure(world: WorldState, colony: Colony, rng: SplitMix64, focalLimit: Int) {
        val limit = focalLimit.coerceAtLeast(1)
        val desired = desiredCounts(colony.counts, limit)
        for (role in workerRoles) {
            val want = desired[role] ?: 0
            val existing = colony.ants.filter { it.representative && it.role == role }.sortedBy { it.id }
            val aliveEnough = existing.filter {
                it.health > 0.0 && it.ageDays < sampleLifespanDays(colony, role) * 1.05
            }
            val keep = if (want == 0) emptyList() else aliveEnough.take(want)
            if (keep.size != existing.size) {
                val remove = existing.filterNot { kept -> keep.any { it === kept } }
                colony.ants.removeAll(remove.toSet())
            }
            var have = keep.size
            while (have < want) {
                colony.ants.add(newRepresentative(world, colony, role, rng))
                have++
            }
        }
    }

    /**
     * Rol sayılarına orantılı, deterministik örnek sayıları. Toplam [limit]'i aşmaz.
     * Nüfus limitten küçükse her birey örnekleme girer.
     */
    fun desiredCounts(counts: CasteCounts, limit: Int): Map<AntRole, Int> {
        val roles = workerRoles.filter { counts.count(it) > 0 }
        if (roles.isEmpty()) return emptyMap()
        val total = roles.sumOf { counts.count(it) }
        val effectiveLimit = limit.coerceAtLeast(roles.size)
        if (total <= effectiveLimit) return roles.associateWith { counts.count(it) }
        val alloc = roles.associateWith { 1 }.toMutableMap()
        val remaining = effectiveLimit - roles.size
        val weightTotal = roles.sumOf { counts.count(it) - 1 }
        if (remaining > 0 && weightTotal > 0) {
            var assigned = 0
            val remainders = mutableListOf<Pair<AntRole, Double>>()
            for (role in roles) {
                val weight = counts.count(role) - 1
                val exact = weight.toDouble() * remaining / weightTotal
                val extra = floor(exact).toInt()
                alloc[role] = alloc.getValue(role) + extra
                assigned += extra
                remainders.add(role to (exact - extra))
            }
            var leftover = remaining - assigned
            remainders.sortedWith(compareByDescending<Pair<AntRole, Double>> { it.second }.thenBy { it.first.ordinal })
                .forEach { (role, _) -> if (leftover > 0) { alloc[role] = alloc.getValue(role) + 1; leftover-- } }
        }
        return alloc
    }

    fun sampleLifespanDays(colony: Colony, role: AntRole): Double = when (role) {
        AntRole.QUEEN -> colony.traits.queenLifespanDays
        AntRole.SOLDIER -> colony.traits.soldierLifespanDays ?: colony.traits.workerLifespanDays
        AntRole.WORKER, AntRole.SCOUT, AntRole.NURSE -> colony.traits.workerLifespanDays
    }

    private fun entranceCell(colony: Colony): GridPoint =
        colony.nest.representativeCell(ChamberType.ENTRANCE)
            ?: GridPoint(colony.nest.width / 2, 8)

    private fun newRepresentative(world: WorldState, colony: Colony, role: AntRole, rng: SplitMix64): Ant {
        val lifespan = sampleLifespanDays(colony, role).coerceAtLeast(2.0)
        val age = rng.nextDouble() * lifespan * 0.78
        val health = (0.72 + 0.28 * colony.health).coerceIn(0.05, 1.0)
        val energy = (0.55 + 0.45 * colony.morale).coerceIn(0.05, 1.0)
        val entrance = entranceCell(colony)
        var task: AntTask
        var position = entrance
        var fieldPosition: com.formicarium.domain.model.FieldPoint? = null
        var carried: FoodLoad? = null
        when (role) {
            AntRole.QUEEN -> {
                task = AntTask.QUEEN
                position = colony.nest.representativeCell(ChamberType.QUEEN_CHAMBER) ?: entrance
            }
            AntRole.WORKER -> {
                val roll = rng.nextDouble()
                when {
                    roll < 0.55 -> {
                        task = AntTask.FORAGING
                        fieldPosition = colony.entrance
                        if (rng.nextDouble() < 0.25) {
                            val kind = when (colony.profile.diet.name) {
                                "GRANIVORE" -> FoodKind.SEEDS
                                "CARNIVORE" -> FoodKind.PREY
                                "FUNGUS" -> FoodKind.FUNGUS
                                else -> if (rng.nextDouble() < 0.55) FoodKind.HONEYDEW else FoodKind.PREY
                            }
                            carried = FoodLoad(kind, 0.4 + rng.nextDouble() * 1.1)
                        }
                    }
                    roll < 0.76 -> { task = AntTask.EXCAVATING; position = entrance }
                    roll < 0.91 -> {
                        task = AntTask.STORING
                        position = colony.nest.representativeCell(ChamberType.FOOD_STORE) ?: entrance
                    }
                    else -> {
                        task = AntTask.MIDDEN
                        position = colony.nest.representativeCell(ChamberType.MIDDEN) ?: entrance
                    }
                }
            }
            AntRole.NURSE -> {
                task = AntTask.NURSING
                val stageChamber = when {
                    colony.broodCount(BroodStage.LARVA) >= colony.broodCount(BroodStage.EGG) &&
                        colony.broodCount(BroodStage.LARVA) >= colony.broodCount(BroodStage.PUPA) -> ChamberType.LARVA_CHAMBER
                    colony.broodCount(BroodStage.PUPA) > colony.broodCount(BroodStage.EGG) -> ChamberType.PUPA_CHAMBER
                    else -> ChamberType.EGG_CHAMBER
                }
                position = colony.nest.representativeCell(stageChamber) ?: entrance
            }
            AntRole.SCOUT -> {
                task = AntTask.SCOUTING
                fieldPosition = colony.entrance
                position = entrance
            }
            AntRole.SOLDIER -> {
                task = if (rng.nextDouble() < 0.45) AntTask.DEFENDING else AntTask.PATROLLING
                fieldPosition = colony.entrance
                position = entrance
            }
        }
        return Ant(
            id = world.newId(),
            colonyId = colony.id,
            role = role,
            ageDays = age,
            energy = energy,
            task = task,
            position = position,
            health = health,
            carriedLoad = carried,
            fieldPosition = fieldPosition,
            representative = true,
        )
    }
}
