package com.formicarium.domain

import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.BroodStage
import com.formicarium.domain.model.CasteCounts
import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.rules.ColonyBiology
import com.formicarium.domain.rules.EnvironmentRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColonyBiologyTest {
    private fun environmentAtDayOfYear(day: Long): Pair<EnvironmentState, com.formicarium.domain.rules.SimCalendar> {
        val calendar = CalendarRules.at(day * com.formicarium.domain.model.SimulationTiming.TICKS_PER_DAY)
        val env = EnvironmentState()
        // Sabit rastgelelik: CLEAR hava, sapmasiz ortalama ve nem.
        EnvironmentRules.startDay(env, calendar, FixedRandom(0.01, 0.5, 0.5, 0.5))
        return env to calendar
    }

    @Test
    fun `enerji ve protein talebi rol ve kuluçka sayisina gore olceklenir`() {
        val small = testColony(counts = CasteCounts(queens = 1, workers = 10, nurses = 4, scouts = 1, soldiers = 0))
        val large = testColony(counts = CasteCounts(queens = 1, workers = 100, nurses = 40, scouts = 1, soldiers = 0))
        assertTrue(ColonyBiology.adultEnergyDemandPerDay(large) > ColonyBiology.adultEnergyDemandPerDay(small))
        assertEquals(10 * 1.0 + 4 * 1.05 + 1 * 1.15 + 8.0, ColonyBiology.adultEnergyDemandPerDay(small), 1e-12)
        val withBrood = testColony(
            counts = CasteCounts(queens = 1, workers = 10),
            brood = listOf(
                brood(1, BroodStage.EGG, 100, effectiveDays = 0.0),
                brood(2, BroodStage.LARVA, 20, effectiveDays = 10.0),
                brood(3, BroodStage.PUPA, 10, effectiveDays = 30.0),
            ),
        )
        assertEquals(100 * 0.05 + 20 * 0.45 + 10 * 0.18, ColonyBiology.broodEnergyDemandPerDay(withBrood), 1e-12)
        assertEquals(20 * 0.15 + 10 * 0.05 + 1 * 0.35, ColonyBiology.proteinDemandPerDay(withBrood), 1e-12)
        assertEquals(
            ColonyBiology.adultEnergyDemandPerDay(withBrood) + ColonyBiology.broodEnergyDemandPerDay(withBrood),
            ColonyBiology.energyDemandPerDay(withBrood), 1e-12,
        )
    }

    @Test
    fun `sicaklik uygunlugu tur araligina baglidir`() {
        val messor = profile(SpeciesId.MESSOR_BARBARUS)
        assertTrue(ColonyBiology.thermalSuitability(messor, 26.0) > 0.9)
        assertTrue(ColonyBiology.thermalSuitability(messor, 5.0) < 0.3)
        assertTrue(ColonyBiology.thermalSuitability(messor, 45.0) < 0.3)
        val formica = profile(SpeciesId.FORMICA_RUFA)
        assertTrue(ColonyBiology.thermalSuitability(formica, 15.0) > ColonyBiology.thermalSuitability(messor, 15.0))
        assertTrue(ColonyBiology.thermalSuitability(messor, 26.0) <= 1.0)
    }

    @Test
    fun `kis diapauseu uremeyi ve metabolizmayi yavaslatir`() {
        val (summerEnv, summer) = environmentAtDayOfYear(110) // Agustos
        val (winterEnv, winter) = environmentAtDayOfYear(260) // Aralik
        val summerFactor = ColonyBiology.diapauseFactor(profile(), summerEnv, summer)
        val winterFactor = ColonyBiology.diapauseFactor(profile(), winterEnv, winter)
        assertTrue(winterFactor < 0.2)
        assertTrue(summerFactor > 0.9)
        assertTrue(ColonyBiology.eggProductionTargetPerDay(testColony(), winterEnv, winter) <
            ColonyBiology.eggProductionTargetPerDay(testColony(), summerEnv, summer) * 0.2)
        val noDiapause = profile().copy(diapauseRequired = false)
        assertEquals(1.0, ColonyBiology.diapauseFactor(noDiapause, winterEnv, winter), 1e-12)
    }

    @Test
    fun `kuluçka sicaklik faktoru alt esikte durur referansta tepe yapar`() {
        val p = profile(SpeciesId.MESSOR_BARBARUS)
        val env = EnvironmentState()
        env.deepSoilTemperatureC = p.developmentBaseTempC - 2.0
        assertEquals(0.04, ColonyBiology.broodThermalFactor(p, env), 1e-12)
        env.deepSoilTemperatureC = p.developmentReferenceTempC.midpoint
        assertEquals(1.0, ColonyBiology.broodThermalFactor(p, env), 1e-9)
        env.deepSoilTemperatureC = p.developmentReferenceTempC.max + 25.0
        assertTrue(ColonyBiology.broodThermalFactor(p, env) < 0.7)
        env.deepSoilTemperatureC = p.developmentReferenceTempC.midpoint
        assertTrue(ColonyBiology.broodThermalFactor(p, env) > ColonyBiology.broodThermalFactor(p, env.copy(deepSoilTemperatureC = p.developmentBaseTempC + 1.0)))
    }

    @Test
    fun `bakici yetersizligi kuluçka bakim carpanini dusurur`() {
        val noNurse = testColony(
            counts = CasteCounts(queens = 1, workers = 20, nurses = 0),
            brood = listOf(brood(1, BroodStage.LARVA, 100)),
        )
        assertEquals(0.35, ColonyBiology.broodCareFactor(noNurse), 1e-12)
        val enough = testColony(
            counts = CasteCounts(queens = 1, workers = 20, nurses = 20),
            brood = listOf(brood(1, BroodStage.LARVA, 100)),
        )
        assertTrue(ColonyBiology.broodCareFactor(enough) > 1.0)
        assertTrue(ColonyBiology.broodCareFactor(enough) <= 1.2)
        val noBrood = testColony(counts = CasteCounts(queens = 1, workers = 20, nurses = 0))
        assertEquals(1.0, ColonyBiology.broodCareFactor(noBrood), 0.0)
    }

    @Test
    fun `kralice yoksa yumurta hedefi sifirdir`() {
        val c = testColony(counts = CasteCounts(queens = 0, workers = 100, nurses = 20))
        val (env, cal) = environmentAtDayOfYear(110)
        c.ants.removeAll { it.role == AntRole.QUEEN }
        assertEquals(0.0, ColonyBiology.eggProductionTargetPerDay(c, env, cal), 0.0)
    }

    @Test
    fun `yumurta hedefi depo bakici kapasitesi ve mevsimle geri bildirim alir`() {
        val (env, cal) = environmentAtDayOfYear(110)
        val rich = testColony(food = 20_000.0)
        val poor = testColony(food = 20.0)
        val richTarget = ColonyBiology.eggProductionTargetPerDay(rich, env, cal)
        val poorTarget = ColonyBiology.eggProductionTargetPerDay(poor, env, cal)
        assertTrue(richTarget > poorTarget)
        assertTrue(richTarget > 0.0)
        val crowded = testColony(
            counts = CasteCounts(queens = 1, workers = 100, nurses = 20),
            brood = listOf(brood(1, BroodStage.EGG, 260)),
            food = 20_000.0,
        )
        assertEquals(0.0, ColonyBiology.eggProductionTargetPerDay(crowded, env, cal), 1e-12)
        val oldQueen = testColony(food = 20_000.0, queenLifespanYears = 1)
        oldQueen.ants.filter { it.role == AntRole.QUEEN }.forEach { it.ageDays = 360.0 }
        val youngQueen = testColony(food = 20_000.0, queenLifespanYears = 1)
        assertTrue(ColonyBiology.eggProductionTargetPerDay(oldQueen, env, cal) <
            ColonyBiology.eggProductionTargetPerDay(youngQueen, env, cal))
    }

    @Test
    fun `gunduz toplayicilik kapasitesi geceden yuksektir`() {
        val tpd = com.formicarium.domain.model.SimulationTiming.TICKS_PER_DAY
        val noonCal = CalendarRules.at(110L * tpd + tpd / 2) // 12:00
        val midnightCal = CalendarRules.at(110L * tpd)
        val env = EnvironmentState().also { EnvironmentRules.startDay(it, noonCal, FixedRandom(0.01, 0.5, 0.5, 0.5)) }
        assertTrue(ColonyBiology.activityFactor(testColony(), env, noonCal) > ColonyBiology.activityFactor(testColony(), env, midnightCal))
        val withWorkers = testColony(counts = CasteCounts(queens = 1, workers = 100, nurses = 20, scouts = 5))
        assertTrue(ColonyBiology.grossForagingCapacityPerDay(withWorkers, env, noonCal) >
            ColonyBiology.grossForagingCapacityPerDay(withWorkers, env, midnightCal))
        val noWorkers = testColony(counts = CasteCounts(queens = 1, workers = 0, nurses = 20), food = 100.0)
        assertEquals(0.0, ColonyBiology.grossForagingCapacityPerDay(noWorkers, env, noonCal), 0.0)
    }

    @Test
    fun `yeni yetiskinler rol acigina gore dagitilir ve asker uretimi adaptiftir`() {
        val calm = testColony(species = SpeciesId.PHEIDOLE_PALLIDULA, counts = CasteCounts(queens = 1, workers = 100, soldiers = 6, scouts = 4, nurses = 20))
        val attacked = testColony(species = SpeciesId.PHEIDOLE_PALLIDULA, counts = CasteCounts(queens = 1, workers = 100, soldiers = 6, scouts = 4, nurses = 20))
        attacked.recentAttackPressure = 1.0
        val calmBefore = calm.counts.adults
        val attackedBefore = attacked.counts.adults
        ColonyBiology.recruitAdults(calm, 20)
        ColonyBiology.recruitAdults(attacked, 20)
        assertEquals(calmBefore + 20, calm.counts.adults)
        assertEquals(attackedBefore + 20, attacked.counts.adults)
        assertTrue(attacked.counts.soldiers > calm.counts.soldiers)
        assertTrue(attacked.soldierTargetFraction > calm.soldierTargetFraction)
        // Askeri olmayan türde asla asker üretilmez.
        val lasius = testColony(species = SpeciesId.LASIUS_NIGER, counts = CasteCounts(queens = 1, workers = 50, soldiers = 0, scouts = 4, nurses = 10))
        LasiusTestHelper.attack(lasius)
        ColonyBiology.recruitAdults(lasius, 30)
        assertEquals(0, lasius.counts.soldiers)
        assertEquals(0.0, lasius.soldierTargetFraction, 0.0)
    }

    private object LasiusTestHelper {
        fun attack(colony: com.formicarium.domain.model.Colony) { colony.recentAttackPressure = 1.0 }
    }
}
