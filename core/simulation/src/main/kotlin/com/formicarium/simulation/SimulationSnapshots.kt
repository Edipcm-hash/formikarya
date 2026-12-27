package com.formicarium.simulation

import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.ColonySample
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.WorldConfig

object SimulationSnapshots {
    fun sample(colony: Colony, tick: Long, dayIndex: Long): ColonySample = ColonySample(
        tick = tick,
        dayIndex = dayIndex,
        queens = colony.counts.queens,
        workers = colony.counts.workers,
        soldiers = colony.counts.soldiers,
        scouts = colony.counts.scouts,
        nurses = colony.counts.nurses,
        eggs = colony.broodCount(com.formicarium.domain.model.BroodStage.EGG),
        larvae = colony.broodCount(com.formicarium.domain.model.BroodStage.LARVA),
        pupae = colony.broodCount(com.formicarium.domain.model.BroodStage.PUPA),
        foodTotalWde = colony.foodTotalWde(),
        morale = colony.morale,
        health = colony.health,
        territoryShare = colony.territoryShare,
    )
}

/** Testlerde ve ilerleme göstergelerinde kullanılan okunabilir durum özeti. */
fun SimulationState.summary(): String = buildString {
    append("tick=${world.tick}")
    append(" yıl=${world.environment.year}")
    append(" gün=${world.environment.dayOfYear}")
    for (c in world.colonies) {
        append(" | ${c.profile.binomial}: aktif=${c.counts.adults}+${c.broodCount}")
        append(" yumurta=${c.broodCount(com.formicarium.domain.model.BroodStage.EGG)}")
        append(" larva=${c.broodCount(com.formicarium.domain.model.BroodStage.LARVA)}")
        append(" pupa=${c.broodCount(com.formicarium.domain.model.BroodStage.PUPA)}")
        append(" besin=${"%.1f".format(java.util.Locale.ROOT, c.foodTotalWde())}")
    }
}
