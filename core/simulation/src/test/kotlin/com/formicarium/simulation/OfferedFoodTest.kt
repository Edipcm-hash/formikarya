package com.formicarium.simulation

import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodOffering
import com.formicarium.domain.model.SimulationTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.4: gözlemcinin dokunarak bıraktığı besin gerçek ve yenilenmeyen bir yamaya dönüşür. */
class OfferedFoodTest {
    private val engine = SimulationEngine()

    @Test
    fun `offered food becomes a real finite patch exactly once`() {
        val state = WorldInitializer.create(778899L)
        val world = state.world
        val before = world.ground.patches.size
        val fx = 1
        val fy = 1
        world.ground.offerFood(FoodOffering(FoodKind.SEEDS, fx, fy, 220.0))
        val stepped = engine.step(state)
        val afterOne = stepped.world.ground
        assertEquals(before + 1, afterOne.patches.size)
        val patch = afterOne.patches.last()
        assertEquals(FoodKind.SEEDS, patch.kind)
        assertEquals(FieldPoint(fx, fy), patch.position)
        assertEquals(0.0, patch.regenerationPerDay, 0.0001)
        assertTrue("Teklif miktarı aşılmamalı", patch.amountWde in 0.0..220.0)

        val afterTwo = engine.step(stepped).world.ground
        assertEquals("Kuyruk bir kez boşaltılmalı", before + 1, afterTwo.patches.size)
    }

    @Test
    fun `daily quota accepts three offerings and resets on the next simulation day`() {
        val state = WorldInitializer.create(778899L)
        val world = state.world
        val before = world.ground.patches.size
        repeat(4) { i ->
            world.ground.offerFood(FoodOffering(FoodKind.SEEDS, 2 + i, 2, 220.0))
        }
        val first = engine.step(state)
        val afterFirst = first.world
        assertEquals(before + 3, afterFirst.ground.patches.size)
        assertEquals(3, afterFirst.offeringsToday)
        assertEquals(3, SimulationEngine.MAX_OFFERINGS_PER_DAY)

        val nextDay = engine.advance(first, SimulationTiming.TICKS_PER_DAY)
        val patchesBefore = nextDay.world.ground.patches.size
        nextDay.world.ground.offerFood(FoodOffering(FoodKind.PREY, 7, 7, 150.0))
        val afterReset = engine.step(nextDay)
        assertEquals(patchesBefore + 1, afterReset.world.ground.patches.size)
        assertEquals(1, afterReset.world.offeringsToday)
    }
}
