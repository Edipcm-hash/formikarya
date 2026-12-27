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

    @Test
    fun `real v1_4 codec v2 snapshot is read and upgraded to twenty four colonies`() {
        val bytes = javaClass.classLoader.getResourceAsStream("legacy-v14-snapshot.bin")
            ?.use { it.readBytes() } ?: error("legacy-v14-snapshot.bin test kaynağı yok")
        val first = SimulationStateCodec.decode(bytes)
        assertEquals(480L, first.tick)
        assertEquals(24, first.world.colonies.size)
        assertEquals(4, first.world.config.coloniesPerSpecies)
        assertTrue(first.world.colonies.groupingBy { it.profile.id }.eachCount().values.all { it == 4 })
        assertTrue(first.world.colonies.all { it.rivals.size == 23 })
        assertEquals(24, first.world.ground.influence.size)
        assertEquals(24, first.world.events.count { it.type.name == "COLONY_FOUNDED" })
        val second = SimulationStateCodec.decode(bytes)
        assertEquals(SimulationFingerprint.digest(first), SimulationFingerprint.digest(second))
        val advanced = engine.step(first)
        assertEquals(24, advanced.world.colonies.size)
        assertTrue(advanced.world.colonies.any { it.alive })
    }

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

    @Test
    fun `v3 kayit yeni ekosistem alanlarini korur`() {
        assertEquals(3, SimulationStateCodec.VERSION)
        val original = sampleState()
        val c = original.world.colonies.first()
        c.isInDiapause = true
        c.diapauseCounter = 17
        c.diapauseEnteredTick = 999L
        c.alateCount = 23
        c.nuptialFlightsThisSeason = 1
        c.orphanDays = 4
        c.orphanTargetDays = 6
        original.world.aphidPatches.add(
            com.formicarium.domain.model.AphidPatch(
                id = 987654L, x = 4.5f, y = 9.25f, ownerColonyId = c.id,
                honeydewPerTick = 0.02f, guardWorkerCount = 2, foundedTick = 321L,
            ),
        )
        original.world.ground.patches.first().expiresAtTick = 123456L
        val decoded = SimulationStateCodec.decode(SimulationStateCodec.encode(original))
        val dc = decoded.world.colonies.first()
        assertTrue(dc.isInDiapause)
        assertEquals(17, dc.diapauseCounter)
        assertEquals(999L, dc.diapauseEnteredTick)
        assertEquals(23, dc.alateCount)
        assertEquals(1, dc.nuptialFlightsThisSeason)
        assertEquals(4, dc.orphanDays)
        assertEquals(6, dc.orphanTargetDays)
        assertEquals(original.world.aphidPatches, decoded.world.aphidPatches)
        assertEquals(123456L, decoded.world.ground.patches.first().expiresAtTick)
        assertEquals(original.world.environment.previousWeather, decoded.world.environment.previousWeather)
        assertEquals(original.world.environment.surfaceHumidity, decoded.world.environment.surfaceHumidity, 0.0)
        assertEquals(original.world.environment.weatherRemainingTicks, decoded.world.environment.weatherRemainingTicks)
    }
}
