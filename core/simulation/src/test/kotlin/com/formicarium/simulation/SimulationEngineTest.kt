package com.formicarium.simulation

import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.BroodCohort
import com.formicarium.domain.model.BroodStage
import com.formicarium.domain.model.ColonyStatus
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.InfectionState
import com.formicarium.domain.model.InfectionType
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.WorldConfig
import com.formicarium.domain.model.SimulationTiming
import com.formicarium.domain.rules.CalendarRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

class SimulationEngineTest {
    private val engine = SimulationEngine()
    private val ticksPerDay = SimulationTiming.TICKS_PER_DAY
    private val smallConfig = WorldConfig(
        nestWidth = 140, nestHeight = 90, fieldWidth = 30, fieldHeight = 20,
        focalAntsPerColony = 20, eventLogCapacity = 80, historyCapacity = 40,
    )

    private fun fresh(seed: Long = 12345L, config: WorldConfig = WorldConfig()): SimulationState =
        WorldInitializer.create(seed, config)

    private fun days(state: SimulationState, dayCount: Long, engine: SimulationEngine = this.engine): SimulationState =
        engine.advance(state, dayCount * ticksPerDay)

    private fun assertInvariants(state: SimulationState) {
        val w = state.world
        assertTrue(w.tick >= 0)
        assertTrue(w.lastDayIndex == CalendarRules.at(w.tick).dayIndex || w.tick == 0L)
        assertEquals(w.events.size, w.events.map { it.id }.toSet().size)
        assertTrue(w.events.size <= w.config.eventLogCapacity)
        assertTrue(w.environment.humidityPercent in 0.0..100.0)
        assertTrue(w.environment.airTemperatureC.isFinite())
        assertTrue(w.environment.deepSoilTemperatureC.isFinite())
        assertEquals(6, w.colonies.size)
        for (c in w.colonies) {
            assertTrue(c.counts.queens >= 0 && c.counts.workers >= 0 && c.counts.soldiers >= 0 && c.counts.scouts >= 0 && c.counts.nurses >= 0)
            assertEquals(c.counts.queens, c.ants.count { it.role == AntRole.QUEEN })
            assertTrue(c.brood.all { it.count >= 0 && it.effectiveDevelopmentDays >= 0.0 && it.health in 0.0..1.0 })
            assertTrue(c.food.total().isFinite() && c.food.total() >= 0.0)
            assertTrue(c.food.honeydew >= 0 && c.food.prey >= 0 && c.food.seeds >= 0 && c.food.fungus >= 0)
            assertTrue(c.health in 0.05..1.0 && c.morale in 0.05..1.0 && c.stress in 0.0..1.0)
            assertTrue(c.infection.load in 0.0..1.0)
            assertTrue(c.pendingEggs.isFinite() && c.pendingEggs >= 0.0)
            assertTrue(c.middenLoad.isFinite() && c.middenLoad >= 0.0)
            assertTrue(c.history.size <= w.config.historyCapacity)
            assertTrue(c.stats.births >= 0 && c.stats.deathsNatural >= 0)
            if (!c.alive) assertNotNull(c.collapsedTick)
            assertTrue(c.ants.all { it.position.x in 0 until c.nest.width && it.position.y in 0 until c.nest.height })
            assertTrue(c.ants.all { c.nest.isPassable(it.position) })
            assertTrue(c.ants.count { it.representative } <= w.config.focalAntsPerColony)
            assertTrue(c.ants.none { it.representative && it.role == AntRole.QUEEN })
        }
        for (p in w.ground.patches) {
            assertTrue(p.amountWde.isFinite() && p.amountWde >= 0.0 && p.amountWde <= p.capacityWde + 1e-6)
            assertTrue(w.ground.inBounds(p.position.x, p.position.y))
        }
    }

    @Test
    fun `kurucu dunya alti gercek turu eksiksiz kurar`() {
        val state = fresh(12345L)
        val w = state.world
        assertInvariants(state)
        assertEquals(6, w.colonies.size)
        assertEquals(6, w.colonies.map { it.profile.id }.toSet().size)
        assertEquals(SpeciesId.entries.toSet(), w.colonies.map { it.profile.id }.toSet())
        assertEquals(0L, w.tick)
        assertEquals(0L, w.lastDayIndex)
        assertEquals(9, w.ground.patches.size)
        assertEquals(3, w.ground.patches.count { it.kind == FoodKind.SEEDS })
        assertEquals(3, w.ground.patches.count { it.kind == FoodKind.HONEYDEW })
        assertEquals(3, w.ground.patches.count { it.kind == FoodKind.PREY })
        assertEquals(6, w.ground.influence.size)
        assertEquals(6, w.events.count { it.type == EventType.COLONY_FOUNDED })
        assertEquals(1, w.colonies.first().history.size)
        for (species in w.colonies) {
            assertTrue(species.counts.queens >= 1)
            assertTrue(species.ants.any { it.role == AntRole.QUEEN && !it.representative })
            assertTrue(species.ants.any { it.representative && it.role != AntRole.QUEEN })
            val grouped = species.ants.filter { it.representative }.groupBy { it.role }
            for (role in listOf(AntRole.WORKER, AntRole.SOLDIER, AntRole.SCOUT, AntRole.NURSE)) {
                if (species.counts.count(role) == 0) assertTrue(grouped[role].isNullOrEmpty())
                else assertTrue("${species.profile.binomial} için $role örneklemi yok", grouped[role]?.isNotEmpty() == true)
            }
            assertEquals(5, species.rivals.size)
            assertTrue(species.nest.countAll() > 200)
            assertTrue(species.pheromones.totalTrail() == 0.0)
            assertTrue(species.stats.maxPopulation >= species.totalPopulation())
        }
    }

    @Test
    fun `ayni tohum ayni baslangici farkli tohum farkli baslangici uretir`() {
        val a = fresh(777L, smallConfig)
        val b = fresh(777L, smallConfig)
        val c = fresh(778L, smallConfig)
        assertEquals(SimulationFingerprint.digest(a), SimulationFingerprint.digest(b))
        assertNotEquals(SimulationFingerprint.digest(a), SimulationFingerprint.digest(c))
        assertEquals(a.rngState, b.rngState)
        val a2 = days(a, 3)
        val b2 = days(b, 3)
        assertEquals(SimulationFingerprint.digest(a2), SimulationFingerprint.digest(b2))
        assertNotEquals(SimulationFingerprint.digest(a2), SimulationFingerprint.digest(days(c, 3)))
    }

    @Test
    fun `on iki saatlik tick yem toplar iz birakir ve sayilari bozmaz`() {
        val initial = fresh(12345L)
        val state = engine.advance(initial, ticksPerDay / 2)
        assertInvariants(state)
        assertEquals(ticksPerDay / 2, state.tick)
        assertEquals(0L, state.world.lastDayIndex)
        assertEquals(12, state.world.environment.hourOfDay)
        for (c in state.world.colonies) {
            assertTrue("${c.profile.binomial} bir şey toplamadı", c.stats.foodCollectedWde > 0.0)
            assertTrue("${c.profile.binomial} yiyecek tüketmedi", c.stats.foodConsumedWde > 0.0)
            assertTrue("${c.profile.binomial} iz bırakmadı", c.pheromones.totalTrail() > 0.0)
            assertNotNull("${c.profile.binomial} kaynak seçmedi", c.lastForagedPatchId)
            assertTrue(c.food.total() >= 0.0)
        }
        assertTrue(state.world.ground.patches.any { it.amountWde < it.capacityWde })
    }

    @Test
    fun `yumurtadan isci cikisi gerceklesir ve yeni yetiskinler rol kazanir`() {
        val initial = fresh(2468L)
        val target = initial.world.colonies.first { it.profile.id == SpeciesId.MESSOR_BARBARUS }
        target.brood.clear()
        val total = target.traits.developmentDays
        target.brood.add(
            BroodCohort(
                id = initial.world.newId(), stage = BroodStage.PUPA, ageDays = 30.0,
                effectiveDevelopmentDays = total - 0.001, count = 10, health = 1.0,
            ),
        )
        val beforeAdults = target.counts.adults
        val beforeBirths = target.stats.births
        val state = engine.advance(initial, 2)
        assertEquals(beforeAdults + 10, target.counts.adults)
        assertEquals(beforeBirths + 10, target.stats.births)
        assertTrue(state.world.events.any { it.colonyId == target.id && it.type == EventType.BROOD_EMERGED })
        assertInvariants(state)
        // Yeni çıkanların kraliçe dışındaki tümü bir role dağıtılır.
        assertTrue(target.counts.workers + target.counts.soldiers + target.counts.scouts + target.counts.nurses >= 10)
    }

    @Test
    fun `otuz gun sonra nufus artar kuluçka ve yuva yenilenir`() {
        val initial = fresh(12345L)
        val populationsBefore = initial.world.colonies.map { it.counts.adults }
        val state = days(initial, 30)
        assertInvariants(state)
        assertEquals(30L * ticksPerDay, state.tick)
        assertEquals(135, state.world.environment.dayOfYear) // 15 Nisan + 30 gün = 15 Mayıs civarı
        assertTrue(state.world.events.any { it.type == EventType.BROOD_EMERGED })
        assertTrue(state.world.colonies.any { c -> c.counts.adults > populationsBefore[state.world.colonies.indexOf(c)] })
        assertTrue(state.world.colonies.sumOf { it.stats.births } > 30)
        assertTrue(state.world.colonies.sumOf { it.stats.excavationCells } > 0)
        for (c in state.world.colonies) {
            assertTrue("${c.profile.binomial} kuluçkası yok", c.broodCount > 0)
            assertTrue(c.health > 0.0)
            assertTrue(c.stats.foodCollectedWde > c.stats.foodConsumedWde * 0.1)
        }
    }

    @Test
    fun `ilkbahar ucus mevsimi olay gunlugune yazilir`() {
        val state = days(fresh(12345L), 20)
        val flightEvents = state.world.events.filter { it.type == EventType.NUPTIAL_FLIGHT }
        assertTrue("ilkbaharda uçuş mevsimi olayı üretilmedi", flightEvents.isNotEmpty())
        assertNotNull(flightEvents.first().colonyId)
        assertTrue(state.world.events.any { it.type == EventType.BROOD_EMERGED })
        assertTrue(state.world.colonies.any { it.lastNuptialFlightYear == 1 })
    }

    @Test
    fun `yuz seksen gunluk uzun kosu sinirlari ve determinizmi korur`() {
        val initial = fresh(12345L)
        val state = days(initial, 180)
        assertInvariants(state)
        assertEquals(180L * ticksPerDay, state.tick)
        assertEquals(CalendarRules.at(state.tick).dayOfYear, state.world.environment.dayOfYear)
        val types = state.world.events.map { it.type }.toSet()
        assertTrue(EventType.BROOD_EMERGED in types)
        assertTrue(EventType.EXCAVATION in types)
        assertTrue(EventType.RESOURCE_DEPLETED in types)
        assertTrue(state.world.colonies.sumOf { it.stats.births } > 200)
        assertTrue(state.world.colonies.any { it.history.size > 20 })
        assertTrue(state.world.ground.influence.any { grid -> grid.any { it > 0f } })
        assertTrue(state.world.colonies.sumOf { it.territoryShare } <= 1.000001)
        // Aynı başlangıçtan bağımsız ikinci koşu aynı özeti verir.
        val second = days(fresh(12345L), 180)
        assertEquals(SimulationFingerprint.digest(state), SimulationFingerprint.digest(second))
    }

    @Test
    fun `kralice olumu koloniyi yetim birakir ve isci yoksa cokus olur`() {
        var state = fresh(12345L, smallConfig)
        val colony = state.world.colonies.first { it.profile.id == SpeciesId.CAMPONOTUS_LIGNIPERDA }
        colony.ants.filter { it.role == AntRole.QUEEN }.forEach { it.ageDays = colony.traits.queenLifespanDays * 1.5 }
        var guard = 0
        while (colony.counts.queens > 0 && guard++ < 60) state = days(state, 1)
        assertTrue("yaşlı kraliçe 60 gün içinde ölmedi", colony.counts.queens == 0)
        assertTrue(state.world.events.any { it.colonyId == colony.id && it.type == EventType.QUEEN_DIED })
        assertEquals(ColonyStatus.ORPHANED, colony.status)
        assertNotNull(colony.orphanedTick)
        assertTrue(colony.ants.none { it.role == AntRole.QUEEN })
        // Yeni yumurta üretimi durur; mevcut işçi ve kuluçka tükenince koloni çöker.
        colony.pendingEggs = 0.0
        colony.brood.clear()
        colony.counts.workers = 0; colony.counts.soldiers = 0; colony.counts.scouts = 0; colony.counts.nurses = 0
        state = engine.advance(state, ticksPerDay)
        assertFalse(colony.alive)
        assertEquals(ColonyStatus.COLLAPSED, colony.status)
        assertNotNull(colony.collapsedTick)
        assertTrue(state.world.events.any { it.colonyId == colony.id && it.type == EventType.COLONY_COLLAPSED })
        assertEquals(0, colony.counts.adults)
    }

    @Test
    fun `zorlanan savas kayiplari ve savas olaylarini uretir`() {
        val state = fresh(12345L, smallConfig)
        val world = state.world
        for (a in world.colonies) for (b in world.colonies) if (a.id < b.id) {
            a.rivalryWith(b.id).hostility = 1.0
            b.rivalryWith(a.id).hostility = 1.0
        }
        val before = world.colonies.sumOf { it.counts.nonQueenWorkforce }
        val advanced = engine.advance(state, 30L * ticksPerDay)
        assertTrue(world.events.any { it.type == EventType.BATTLE })
        assertTrue(world.events.any { it.type == EventType.WAR_STARTED })
        assertTrue(world.colonies.sumOf { it.stats.battlesWon + it.stats.battlesLost } > 0)
        assertTrue(world.colonies.sumOf { it.stats.deathsBattle } > 0)
        assertTrue(world.colonies.sumOf { it.counts.nonQueenWorkforce } < before)
        assertTrue(world.colonies.any { it.recentAttackPressure > 0.0 })
        assertInvariants(advanced)
    }

    @Test
    fun `kötü kosullarda aclik stresi ve olum artar`() {
        val state = fresh(9876L, smallConfig)
        val c = state.world.colonies.first { it.profile.id == SpeciesId.CAMPONOTUS_LIGNIPERDA }
        c.counts.workers = 0; c.counts.scouts = 0; c.counts.soldiers = 0
        c.food.honeydew = 0.0; c.food.prey = 0.0; c.food.seeds = 0.0; c.food.fungus = 0.0
        val healthBefore = c.health
        val aliveBefore = c.counts.nonQueenWorkforce
        val advanced = engine.advance(state, 30L * ticksPerDay)
        assertTrue(c.hungerDays > 0.3)
        assertTrue(c.proteinStress > 0.1 || c.hungerDays > 0.5)
        assertTrue(c.health < healthBefore)
        assertTrue(c.stress > 0.05)
        assertTrue(c.counts.nonQueenWorkforce < aliveBefore || c.stats.deathsNatural > 0)
        assertTrue(c.middenLoad > 0.0 || c.stats.deathsNatural > 0L)
        assertInvariants(advanced)
    }

    @Test
    fun `enfeksiyon yuku yuksekken saglik ve moral duser`() {
        val state = fresh(4321L, smallConfig)
        val c = state.world.colonies.first { it.profile.id == SpeciesId.TETRAMORIUM_CAESPITUM }
        c.infection = InfectionState(InfectionType.FUNGAL, 0.8, 4)
        c.middenLoad = 100.0
        val healthBefore = c.health
        val moraleBefore = c.morale
        val advanced = engine.advance(state, 20L * ticksPerDay)
        assertTrue(c.health < healthBefore)
        assertTrue(c.morale < moraleBefore || c.stress > 0.2)
        assertTrue(c.infection.type == InfectionType.FUNGAL || c.infection.type == InfectionType.NONE)
        assertTrue(c.infection.load >= 0.0 && c.infection.load <= 1.0)
        assertInvariants(advanced)
    }

    @Test
    fun `kucuk izgara konfigurasyonu da tum kurallari calistirir`() {
        var state = fresh(12345L, smallConfig)
        state = engine.advance(state, 5 * ticksPerDay)
        assertInvariants(state)
        assertEquals(20, state.world.config.focalAntsPerColony)
        assertEquals(30, state.world.ground.width)
        assertTrue(state.world.colonies.sumOf { it.stats.foodCollectedWde } > 0.0)
    }
}
