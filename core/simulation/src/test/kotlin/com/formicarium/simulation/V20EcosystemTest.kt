package com.formicarium.simulation

import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodOffering
import com.formicarium.domain.model.FoodSpoilage
import com.formicarium.domain.model.RivalryPhase
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.Weather
import com.formicarium.domain.rules.CalendarRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v2.0 — hava, diapause, nuptial flight, yaprak biti, veraset ve yem bozulması. */
class V20EcosystemTest {
    private val engine = SimulationEngine()
    private val day = 480L

    private fun fresh(seed: Long = 12345L) = WorldInitializer.create(seed)

    private fun forceNextDay(world: com.formicarium.domain.model.WorldState) {
        world.lastDayIndex = CalendarRules.at(world.tick + 1).dayIndex - 1
    }

    @Test
    fun `weather engine is deterministic from seed and preserves rain to clear transition`() {
        val a = fresh(991L); val b = fresh(991L)
        var changes = 0
        var sawRainToClear = false
        // Weather changes are tick-driven; run enough for multiple transitions.
        for (i in 0 until 20000) {
            val ca = WeatherEngine.advance(a.world.environment, a.world.tick + 1, a.world.seed, CalendarRules.at(a.world.tick + 1))
            val cb = WeatherEngine.advance(b.world.environment, b.world.tick + 1, b.world.seed, CalendarRules.at(b.world.tick + 1))
            assertEquals(cb, ca)
            if (ca != null) {
                changes++
                assertEquals(ca.from, a.world.environment.previousWeather)
                assertEquals(ca.to, a.world.environment.weather)
                if (ca.from == Weather.RAIN && ca.to == Weather.CLEAR) sawRainToClear = true
            }
            a.world.tick += 1; b.world.tick += 1
            assertEquals(a.world.environment, b.world.environment)
        }
        assertTrue("Birden çok hava değişimi beklenir", changes >= 2)
        assertTrue("Yağmur→açık geçişi görülmeli", sawRainToClear)
        assertEquals(1.0, WeatherEngine.seasonalWeights(com.formicarium.domain.model.Season.SUMMER).values.sum(), 1e-9)
        assertTrue(WeatherEngine.seasonalWeights(com.formicarium.domain.model.Season.SUMMER).containsKey(Weather.DROUGHT))
    }

    @Test
    fun `diapause enters after 240 cold ticks exits above hysteresis and war cools to truce`() {
        var s = engine.step(fresh())
        val w = s.world
        w.environment.weatherRemainingTicks = 100_000
        w.environment.weather = Weather.CLEAR
        val c = w.colonies.first()
        val other = w.colonies.first { it.id != c.id }
        val rc = c.rivalryWith(other.id)
        val ro = other.rivalryWith(c.id)
        rc.activeWar = true; ro.activeWar = true
        val threshold = c.profile.temperatureRangeC.min - 6.0
        repeat(SimulationEngine.DIAPAUSE_REQUIRED_TICKS) {
            w.environment.dailyMeanTemperatureC = threshold - 1.0
            s = engine.step(s)
        }
        assertTrue(c.isInDiapause)
        assertEquals(0.0, c.pendingEggs, 1e-9)
        assertFalse("Aktif savaş diapause ile ateşkese dönmeli", rc.activeWar)
        assertEquals(RivalryPhase.TRUCE, rc.phaseAt(w.tick))
        assertTrue(w.events.any { it.type == EventType.DIAPAUSE_ENTERED })

        w.environment.dailyMeanTemperatureC = threshold + 3.0
        s = engine.step(s)
        assertFalse(c.isInDiapause)
        assertEquals(0, c.diapauseCounter)
        assertTrue(w.events.any { it.type == EventType.DIAPAUSE_EXITED })
    }

    @Test
    fun `rain after clear window triggers nuptial flight and third flight is blocked`() {
        val s = fresh()
        val w = s.world
        val c = w.colonies.first { it.profile.id == SpeciesId.FORMICA_RUFA }
        w.environment.weatherRemainingTicks = 100_000
        w.environment.previousWeather = Weather.RAIN
        w.environment.weather = Weather.CLEAR
        w.environment.surfaceHumidity = 0.9
        w.environment.weatherTransitionTick = 0L
        c.counts.workers = (c.traits.maturePopulationTarget * 0.06).toInt().coerceAtLeast(200)
        c.alateCount = 5
        c.nuptialFlightsThisSeason = 0
        c.food.prey = 100.0
        forceNextDay(w)
        val stepped = engine.step(s)
        assertTrue(
            "Nuptial tetiklenmedi: prev=${w.environment.previousWeather} now=${w.environment.weather} " +
                "hum=${w.environment.surfaceHumidity} dt=${w.tick - w.environment.weatherTransitionTick} " +
                "alate=${c.alateCount} flights=${c.nuptialFlightsThisSeason} workers=${c.counts.workers} " +
                "mature=${c.traits.maturePopulationTarget} food=${c.food.prey} events=${w.events.map { it.type }} " +
                "month=${CalendarRules.at(w.tick).month} day=${CalendarRules.at(w.tick).dayOfMonth} " +
                "diap=${c.isInDiapause} queens=${c.counts.queens} alive=${c.alive} months=${c.profile.nuptialFlightMonths}",
            w.events.any { it.type == EventType.NUPTIAL_FLIGHT },
        )
        assertEquals(0, c.alateCount)
        assertEquals(1, c.nuptialFlightsThisSeason)

        // Aynı mevsimde üçüncü uçuş engellenir.
        w.events.clear()
        w.tick = 480L - 1
        w.lastDayIndex = -1L
        w.environment.weatherTransitionTick = w.tick - 1
        w.environment.previousWeather = Weather.RAIN
        w.environment.weather = Weather.CLEAR
        w.environment.surfaceHumidity = 0.9
        c.alateCount = 5
        c.nuptialFlightsThisSeason = 2
        c.food.prey = 100.0
        engine.step(stepped)
        assertFalse(w.events.any { it.type == EventType.NUPTIAL_FLIGHT })
        assertEquals(2, c.nuptialFlightsThisSeason)
    }

    @Test
    fun `aphid farms appear only for Lasius and Formica in spring`() {
        var s = fresh()
        s = engine.advance(s, 2 * day)
        val patches = s.world.aphidPatches
        assertTrue(patches.size >= 2)
        for (p in patches) {
            val species = s.world.colony(p.ownerColonyId)?.profile?.id
            assertTrue("Yalnız Lasius/Formica: $species", species == SpeciesId.LASIUS_NIGER || species == SpeciesId.FORMICA_RUFA)
        }
        assertTrue(patches.none { it.ownerColonyId == s.world.colonies.first { it.profile.id == SpeciesId.MESSOR_BARBARUS }.id })
        assertTrue(patches.all { it.honeydewPerTick >= 0f && it.guardWorkerCount >= 0 })
    }

    @Test
    fun `orphaned colony with an alate gains a queen otherwise collapses at day fourteen`() {
        var s = engine.step(fresh())
        val w = s.world
        val c = w.colonies.first { it.profile.id == SpeciesId.MESSOR_BARBARUS }
        c.ants.removeAll { it.role == com.formicarium.domain.model.AntRole.QUEEN }
        c.counts.queens = 0
        c.orphanedTick = w.tick - 4 * day
        c.orphanTargetDays = 3
        c.orphanDays = 0
        c.alateCount = 1
        forceNextDay(w)
        s = engine.step(s)
        assertEquals(1, c.counts.queens)
        assertEquals(0, c.alateCount)
        assertTrue(w.events.any { it.type == EventType.SUCCESSION_QUEEN })

        var t = engine.step(fresh(424242L))
        val w2 = t.world
        val c2 = w2.colonies.first { it.profile.id == SpeciesId.MESSOR_BARBARUS }
        c2.ants.removeAll { it.role == com.formicarium.domain.model.AntRole.QUEEN }
        c2.counts.queens = 0
        c2.alateCount = 0
        c2.orphanedTick = w2.tick - 14 * day
        c2.orphanTargetDays = 3
        forceNextDay(w2)
        engine.step(t)
        assertFalse(c2.alive)
        assertTrue(w2.events.any { it.type == EventType.COLONY_COLLAPSED })
    }

    @Test
    fun `food expires with kind specific ttl and drought shortens honeydew`() {
        assertEquals(1440L, FoodSpoilage.ttlTicks(FoodKind.HONEYDEW, Weather.CLEAR))
        assertEquals(1008L, FoodSpoilage.ttlTicks(FoodKind.HONEYDEW, Weather.DROUGHT))
        assertEquals(480L, FoodSpoilage.ttlTicks(FoodKind.PREY, Weather.CLEAR))
        var s = engine.step(fresh())
        val w = s.world
        w.ground.offerFood(FoodOffering(FoodKind.PREY, 1, 1, 100.0))
        s = engine.step(s)
        val patch = w.ground.patches.last { it.regenerationPerDay == 0.0 }
        val patchId = patch.id
        patch.amountWde = 4000.0
        patch.expiresAtTick = w.tick
        w.events.clear()
        forceNextDay(w)
        engine.step(s)
        assertTrue(w.ground.patches.none { it.id == patchId })
        assertTrue(w.events.any { it.type == EventType.FOOD_SPOILED })
    }

    @Test
    fun `ten thousand ticks remain deterministic with v2 ecosystem`() {
        val a = engine.advance(fresh(2027L), 10_000)
        val b = engine.advance(fresh(2027L), 10_000)
        assertEquals(SimulationFingerprint.digest(a), SimulationFingerprint.digest(b))
    }

    @Test
    fun `four colonies per species yields twenty four connected colonies and advances`() {
        val config = com.formicarium.domain.model.WorldConfig(coloniesPerSpecies = 4)
        val state = WorldInitializer.create(31337L, config)
        assertEquals(24, state.world.colonies.size)
        assertEquals(4, state.world.colonies.count { it.profile.id == SpeciesId.FORMICA_RUFA })
        assertTrue(state.world.colonies.all { it.rivals.size == 23 })
        val advanced = engine.advance(state, day)
        assertEquals(24, advanced.world.colonies.size)
        assertTrue(advanced.world.colonies.any { it.alive })
        val second = engine.advance(WorldInitializer.create(31337L, config), day)
        assertEquals(SimulationFingerprint.digest(advanced), SimulationFingerprint.digest(second))
    }

    @Test
    fun `legacy six colony world gains eighteen colonies without losing its old colonies`() {
        val state = WorldInitializer.create(31337L)
        val world = state.world
        assertEquals(6, world.colonies.size)
        val originalIds = world.colonies.map { it.id }.toSet()
        val originalWorkers = world.colonies.associate { it.id to it.counts.workers }
        WorldInitializer.upgradeToFullColonies(world)
        assertEquals(24, world.colonies.size)
        assertTrue(world.colonies.map { it.id }.containsAll(originalIds))
        for (id in originalIds) assertEquals(originalWorkers[id], world.colony(id)!!.counts.workers)
        assertTrue(world.colonies.all { it.rivals.size == 23 })
        assertEquals(24, world.colonies.map { it.entrance }.toSet().size)
        assertEquals(24, world.ground.influence.size)
        val advanced = engine.advance(state, 1L)
        assertEquals(24, advanced.world.colonies.size)
    }
}
