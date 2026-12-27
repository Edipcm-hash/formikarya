package com.formicarium.simulation

import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodOffering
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
}
