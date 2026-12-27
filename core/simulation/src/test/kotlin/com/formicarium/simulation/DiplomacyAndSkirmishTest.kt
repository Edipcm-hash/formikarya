package com.formicarium.simulation

import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.Rivalry
import com.formicarium.domain.model.RivalryPhase
import com.formicarium.domain.model.SimulationTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.3: koloniler arası barış zamanı etkileşimleri, sürtüşme, yağma ve ateşkes. */
class DiplomacyAndSkirmishTest {
    private val engine = SimulationEngine()
    private val ticksPerDay = SimulationTiming.TICKS_PER_DAY

    @Test
    fun `fresh world starts with varied neighbourhood tension instead of universal war`() {
        val state = WorldInitializer.create(12345L)
        val w = state.world
        assertEquals(6, w.colonies.size)
        val phases = mutableSetOf<RivalryPhase>()
        var maxHostility = 0.0
        var totalPairs = 0
        for (i in w.colonies.indices) {
            for (j in i + 1 until w.colonies.size) {
                val a = w.colonies[i]
                val b = w.colonies[j]
                val ra = a.rivals[b.id] ?: error("Komşuluk kaydı yok")
                val rb = b.rivals[a.id] ?: error("Karşılıklı komşuluk kaydı yok")
                assertEquals("Gerilim iki yönde aynı olmalı", ra.hostility, rb.hostility, 1e-9)
                assertEquals(0, ra.skirmishes)
                assertFalse(ra.activeWar)
                phases += ra.phaseAt(0)
                maxHostility = maxOf(maxHostility, ra.hostility)
                totalPairs++
            }
        }
        assertEquals(15, totalPairs)
        assertTrue("Başlangıçta en az iki farklı ilişki evresi olmalı: $phases", phases.size >= 2)
        assertTrue("Tek bir çift bile savaşta başlamamalı", RivalryPhase.WAR !in phases)
        assertTrue("Başlangıç gerilimi sınırlı olmalı", maxHostility in 0.15..0.24)
    }

    @Test
    fun `first contacts and border scuffles emerge within the first weeks and keep numbers valid`() {
        val initial = WorldInitializer.create(12345L)
        val state = engine.advance(initial, 30 * ticksPerDay)
        val w = state.world
        val types = w.events.groupingBy { it.type }.eachCount()
        assertTrue("İlk temas olayı üretilmeli", (types[EventType.FIRST_CONTACT] ?: 0) > 0)
        assertTrue("Sınır sürtüşmesi olayı üretilmeli", (types[EventType.BORDER_SKIRMISH] ?: 0) > 0)
        assertTrue("İlk 30 günde en az bir sürtüşen çift olmalı", w.colonies.any { a -> a.rivals.values.any { it.skirmishes > 0 } })
        for (c in w.colonies) {
            assertTrue(c.counts.workers >= 0 && c.counts.soldiers >= 0)
            assertTrue(c.food.total() >= 0.0 && c.food.total().isFinite())
            for (r in c.rivals.values) {
                assertTrue(r.hostility in 0.0..1.0)
                assertTrue(r.skirmishes >= 0)
                assertTrue(r.foodStolenWde >= 0.0)
            }
        }
        // Sürtüşmeler savaşa dönüşmek zorunda değil; hiçbiri kraliçeyi yok etmemeli.
        assertTrue(w.colonies.all { it.counts.queens >= 1 || it.orphanedTick != null || !it.alive })
    }

    @Test
    fun `war end creates a truce and a won battle transfers food to the winner`() {
        val state = engine.advance(WorldInitializer.create(12345L), 90 * ticksPerDay)
        val w = state.world
        val events = w.events
        assertTrue("90 gün içinde büyük bir savaş muharebesi olmalı", events.any { it.type == EventType.BATTLE })
        assertTrue("Savaş sonrası ateşkes ilan edilmeli", events.any { it.type == EventType.TRUCE_SIGNED })
        val truce = events.last { it.type == EventType.TRUCE_SIGNED }
        val days = truce.data["days"]?.toIntOrNull() ?: 0
        assertTrue(days in Rivalry.TRUCE_MIN_DAYS..Rivalry.TRUCE_MAX_DAYS)
        assertTrue("Kazanan bir miktar besin yağmalamış olmalı", w.colonies.any { c -> c.rivals.values.any { it.foodStolenWde > 0.0 } })
        // Ateşkesin tarafları bu süre boyunca "savaş" evresinde görünmemeli.
        val eventColonies = listOfNotNull(truce.colonyId, truce.otherColonyId)
        if (eventColonies.size == 2) {
            val a = w.colony(eventColonies[0])
            val b = w.colony(eventColonies[1])
            if (a != null && b != null) {
                val ra = a.rivals[b.id]
                if (ra != null) {
                    val until = ra.truceUntilTick
                    assertTrue("Ateşkes bitişi ileri bir tick olmalı", until >= truce.tick)
                    assertFalse(ra.activeWar)
                }
            }
        }
    }
}
