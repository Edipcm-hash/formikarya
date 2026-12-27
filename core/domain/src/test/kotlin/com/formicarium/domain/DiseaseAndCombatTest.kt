package com.formicarium.domain

import com.formicarium.domain.model.CasteCounts
import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.InfectionType
import com.formicarium.domain.model.InfectionState
import com.formicarium.domain.model.Weather
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.rules.BattleStats
import com.formicarium.domain.rules.CombatRules
import com.formicarium.domain.rules.DiseaseRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiseaseAndCombatTest {
    private fun wetEnv(humidity: Double = 95.0, rain: Boolean = true) = EnvironmentState(
        airTemperatureC = 22.0,
        deepSoilTemperatureC = 20.0,
        humidityPercent = humidity,
        weather = if (rain) Weather.RAIN else Weather.CLEAR,
    )

    @Test
    fun `saglikli kolonide salgin riski dusuktur ve risk nemle artar`() {
        val dry = testColony(food = 5000.0)
        val wet = testColony(food = 5000.0)
        val dryRisk = DiseaseRules.outbreakRiskPerDay(dry, wetEnv(humidity = 42.0, rain = false))
        val wetRisk = DiseaseRules.outbreakRiskPerDay(wet, wetEnv(humidity = 97.0, rain = true))
        assertTrue(dryRisk > 0.0 && dryRisk < 0.001)
        assertTrue(wetRisk > dryRisk * 3.0)
        wet.middenLoad = 200.0
        val dirtyRisk = DiseaseRules.outbreakRiskPerDay(wet, wetEnv(humidity = 97.0))
        assertTrue(dirtyRisk > wetRisk)
        wet.infection = InfectionState(InfectionType.FUNGAL, 0.5, 3)
        assertEquals(0.0, DiseaseRules.outbreakRiskPerDay(wet, wetEnv()), 0.0)
        wet.alive = false
        assertEquals(0.0, DiseaseRules.outbreakRiskPerDay(wet, wetEnv()), 0.0)
    }

    @Test
    fun `kötü kosullarda salgin baslar ve uygun tur secilir`() {
        val c = testColony(food = 1_000.0)
        c.middenLoad = 300.0
        c.stress = 0.9
        val env = wetEnv(humidity = 99.0, rain = true)
        val result = DiseaseRules.advanceDay(c, env, FixedRandom(0.0))
        assertTrue(result.outbreak)
        assertEquals(InfectionType.FUNGAL, result.newType)
        assertTrue(result.newLoad > 0.0)
        assertEquals(1, result.newDaysActive)
        assertFalse(result.recovered)
        // Kuru havada aynı eşik aşılırsa akar istilası seçilir.
        val dryResult = DiseaseRules.advanceDay(testColony().also { it.middenLoad = 300.0; it.stress = 0.9 }, wetEnv(humidity = 30.0, rain = false), FixedRandom(0.0))
        if (dryResult.outbreak) assertEquals(InfectionType.MITE, dryResult.newType)
    }

    @Test
    fun `aktif enfeksiyon saglik kaybeder ve uygun sartlarda iyilesebilir`() {
        val c = testColony(food = 2_000.0)
        c.infection = InfectionState(InfectionType.FUNGAL, 0.2, 2)
        c.middenLoad = 300.0
        c.stress = 0.8
        val bad = DiseaseRules.advanceDay(c, wetEnv(humidity = 98.0), FixedRandom(0.9))
        assertFalse(bad.outbreak)
        assertTrue(bad.newLoad > 0.2)
        assertTrue(bad.healthLoss > 0.0)
        assertEquals(3, bad.newDaysActive)
        // Düşük yükte, sağlıklı kolonide iyileşme zarı (rng=0) çalışır.
        c.infection = InfectionState(InfectionType.FUNGAL, 0.10, 4)
        c.health = 0.95
        val good = DiseaseRules.advanceDay(c, wetEnv(humidity = 45.0, rain = false), FixedRandom(0.0))
        assertTrue(good.recovered)
        assertEquals(InfectionType.NONE, good.newType)
        assertEquals(0.0, good.newLoad, 0.0)
    }

    @Test
    fun `hastalik olum carpani yukle artar`() {
        assertEquals(1.0, DiseaseRules.mortalityMultiplier(0.0), 0.0)
        assertTrue(DiseaseRules.mortalityMultiplier(0.5) > 1.0)
        assertTrue(DiseaseRules.mortalityMultiplier(1.0) > DiseaseRules.mortalityMultiplier(0.5))
        assertEquals(DiseaseRules.mortalityMultiplier(1.0), DiseaseRules.mortalityMultiplier(1.9), 0.0)
    }

    private fun stats(
        id: Long, soldiers: Int, workers: Int, aggression: Double = 0.7, morale: Double = 0.85,
        health: Double = 0.95, home: Double = 0.0,
    ) = BattleStats(id, soldiers, workers, aggression, morale, health, home, 0.2)

    @Test
    fun `savas gucu bilesenleriyle monoton artar`() {
        val base = stats(1, 10, 20)
        assertTrue(stats(1, 20, 20).power > base.power)
        assertTrue(stats(1, 10, 40).power > base.power)
        assertTrue(stats(1, 10, 20, aggression = 1.0).power > base.power)
        assertTrue(stats(1, 10, 20, morale = 1.0).power > base.power)
        assertTrue(stats(1, 10, 20, health = 0.5).power < base.power)
        assertTrue(stats(1, 10, 20, home = 0.25).power > base.power)
        assertEquals(30, base.committed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `bos taraf savasamaz`() {
        CombatRules.resolve(stats(1, 0, 0), stats(2, 1, 1), FixedRandom(0.5))
    }

    @Test
    fun `savas sonucu deterministiktir ve kayiplar gonderilen kuvveti asmaz`() {
        val a = stats(1, 20, 40)
        val b = stats(2, 25, 35, home = 0.25)
        val r1 = CombatRules.resolve(a, b, FixedRandom(0.3, 0.6, 0.4, 0.5, 0.6, 0.9))
        val r2 = CombatRules.resolve(a, b, FixedRandom(0.3, 0.6, 0.4, 0.5, 0.6, 0.9))
        assertEquals(r1, r2)
        assertTrue(r1.aSoldierLosses in 0..a.soldiersCommitted && r1.aWorkerLosses in 0..a.workersCommitted)
        assertTrue(r1.bSoldierLosses in 0..b.soldiersCommitted && r1.bWorkerLosses in 0..b.workersCommitted)
        assertTrue(r1.winnerId == a.colonyId || r1.winnerId == b.colonyId)
        assertTrue(r1.winnerId != r1.loserId)
        assertTrue(r1.winnerId == a.colonyId == r1.aWon)
    }

    @Test
    fun `acik ara guclu taraf kazanir ve kralice duellosu tetiklenebilir`() {
        val strong = stats(1, 120, 200, aggression = 1.0, morale = 1.0, health = 1.0)
        val weak = stats(2, 1, 2, aggression = 0.2, morale = 0.2, health = 0.2)
        val result = CombatRules.resolve(strong, weak, FixedRandom(0.5, 0.5, 0.0, 0.0, 0.0))
        assertTrue(result.aWon)
        assertEquals(1L, result.winnerId)
        assertTrue(result.queenDuel)
        assertTrue(result.bSoldierLosses >= 0)
        // Aynı güçte jitter sonucu belirler; home avantajı olan taraf daha sık kazanır.
        val equalA = stats(1, 10, 20)
        val equalB = stats(2, 10, 20, home = 0.25)
        val equalResult = CombatRules.resolve(equalA, equalB, FixedRandom(0.5, 0.5, 0.5, 0.5, 0.9))
        assertTrue(!equalResult.aWon)
    }
}
