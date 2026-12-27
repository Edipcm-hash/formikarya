package com.formicarium.snapshot

import com.formicarium.simulation.WorldInitializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldFrameTest {
    @Test
    fun `frame stays immutable when the mutable world advances`() {
        val state = WorldInitializer.create(12345L)
        val world = state.world
        val before = FrameProjector.capture(world)
        assertEquals(6, before.colonies.size)
        assertEquals(15, before.relations.size)
        val oldTick = before.tick
        val oldFood = before.foods.first().amountWde
        val oldAdults = before.colonies.first().adults
        val oldEventCount = before.events.size

        world.tick += 480
        world.colonies.first().counts.workers += 37
        world.ground.patches.first().amountWde = (oldFood - 1.0).coerceAtLeast(0.0)
        world.emit(com.formicarium.domain.model.SimEvent(
            id = world.newId(), tick = world.tick,
            type = com.formicarium.domain.model.EventType.BATTLE,
            importance = com.formicarium.domain.model.EventImportance.NOTABLE,
        ))

        val after = FrameProjector.capture(world)
        assertEquals(oldTick, before.tick)
        assertEquals(oldFood, before.foods.first().amountWde, 1e-9)
        assertEquals(oldAdults, before.colonies.first().adults)
        assertEquals(oldEventCount, before.events.size)
        assertNotEquals(before.tick, after.tick)
        assertTrue(before.colonies.first() !== after.colonies.first())
    }

    @Test
    fun `same state produces equal deterministic frame`() {
        val a = FrameProjector.capture(WorldInitializer.create(777L).world)
        val b = FrameProjector.capture(WorldInitializer.create(777L).world)
        assertEquals(a, b)
    }
}
