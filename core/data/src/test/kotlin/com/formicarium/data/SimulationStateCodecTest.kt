package com.formicarium.data

import com.formicarium.domain.model.WorldConfig
import com.formicarium.simulation.SimulationEngine
import com.formicarium.simulation.SimulationFingerprint
import com.formicarium.simulation.SimulationState
import com.formicarium.simulation.WorldInitializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulationStateCodecTest {
    private val engine = SimulationEngine()

    private fun sampleState(): SimulationState {
        val config = WorldConfig(
            nestWidth = 140, nestHeight = 90, fieldWidth = 30, fieldHeight = 20,
            focalAntsPerColony = 24, eventLogCapacity = 120, historyCapacity = 50,
        )
        // Birden fazla gün ve kısmi gün: olaylar, kohortlar, feromon, etki haritası, tarihçe dolu.
        return engine.advance(WorldInitializer.create(seed = 12345L, config = config), 480L * 4 + 137)
    }

    @Test
    fun `tam durum kaybi olmadan geri yuklenir`() {
        val original = sampleState()
        val decoded = SimulationStateCodec.decode(SimulationStateCodec.encode(original))
        assertEquals(original.tick, decoded.tick)
        assertEquals(original.rngState, decoded.rngState)
        assertEquals(original.carrySimSeconds, decoded.carrySimSeconds, 0.0)
        assertEquals(SimulationFingerprint.digest(original), SimulationFingerprint.digest(decoded))
        assertEquals(original.world.colonies.size, decoded.world.colonies.size)
        for ((a, b) in original.world.colonies.zip(decoded.world.colonies)) {
            assertEquals(a.id, b.id)
            assertEquals(a.profile.id, b.profile.id)
            assertEquals(a.counts, b.counts)
            assertEquals(a.brood, b.brood)
            assertEquals(a.ants, b.ants)
            assertEquals(a.rivals, b.rivals)
            assertEquals(a.history, b.history)
            assertEquals(a.deathCarry, b.deathCarry)
            assertEquals(a.stats, b.stats)
            assertEquals(a.nest.countAll(), b.nest.countAll())
            assertEquals(a.nest.expansionRemaining, b.nest.expansionRemaining)
            assertEquals(a.pheromones.trail.toList(), b.pheromones.trail.toList())
            assertEquals(a.nest.humidity.toList(), b.nest.humidity.toList())
            assertEquals(a.nest.temperatureC.toList(), b.nest.temperatureC.toList())
        }
        assertEquals(original.world.ground.patches, decoded.world.ground.patches)
        assertEquals(original.world.ground.influence.map { it.toList() }, decoded.world.ground.influence.map { it.toList() })
        assertEquals(original.world.events, decoded.world.events)
        assertEquals(original.world.environment, decoded.world.environment)
    }

    @Test
    fun `geri yuklenen durum ayni gelecegi uretir`() {
        val original = sampleState()
        val decoded = SimulationStateCodec.decode(SimulationStateCodec.encode(original))
        val afterA = engine.advance(original, 480L)
        val afterB = engine.advance(decoded, 480L)
        assertEquals(afterA.tick, afterB.tick)
        assertEquals(SimulationFingerprint.digest(afterA), SimulationFingerprint.digest(afterB))
    }

    @Test
    fun `bozuk veya kesik kayit sessizce kabul edilmez`() {
        val bytes = SimulationStateCodec.encode(sampleState())
        assertTrue(bytes.isNotEmpty())
        val truncated = bytes.copyOf(bytes.size / 2)
        var failed = false
        try {
            SimulationStateCodec.decode(truncated)
        } catch (_: IllegalArgumentException) {
            failed = true
        }
        assertTrue("Kesik kayıt reddedilmeliydi", failed)
        failed = false
        try {
            SimulationStateCodec.decode(byteArrayOf(1, 2, 3, 4))
        } catch (_: IllegalArgumentException) {
            failed = true
        }
        assertTrue(failed)
    }
}
