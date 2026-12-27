package com.formicarium.simulation

import com.formicarium.domain.model.ObservationRate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeterministicRngAndBatchTest {
    @Test
    fun `ayni tohum ayni diziyi farkli tohum farkli diziyi uretir`() {
        val a = SplitMix64(42L)
        val b = SplitMix64(42L)
        val c = SplitMix64(43L)
        repeat(64) { assertEquals(a.nextLong(), b.nextLong()) }
        assertNotEquals(SplitMix64(42L).nextLong(), c.nextLong())
    }

    @Test
    fun `uretec aralik sinirlarina uyar`() {
        val rng = SplitMix64(7L)
        var trueCount = 0
        repeat(2000) {
            val d = rng.nextDouble()
            assertTrue(d in 0.0..1.0 && d < 1.0)
            assertTrue(rng.nextInt(7) in 0..6)
            assertTrue(rng.nextIntInRange(3..5) in 3..5)
            assertTrue(rng.nextDoubleInRange(-2.0, 2.0) in -2.0..2.0)
            if (rng.nextBoolean()) trueCount++
        }
        assertTrue(trueCount in 1..1999)
    }

    @Test
    fun `durumdan kalan dizi devam ettirilebilir`() {
        val a = SplitMix64(123L)
        repeat(10) { a.nextLong() }
        val state = a.state
        val b = SplitMix64(state)
        repeat(20) { assertEquals(a.nextLong(), b.nextLong()) }
    }

    @Test
    fun `batch hizi ve artik hesabi dogrudur`() {
        // 3600x: 1 gerçek saniye = 3600 sim saniyesi = 20 tick (180 sn/tick); bu 20 Hz motor tick'idir
        assertEquals(20L, BatchCatchUp.plan(1000, ObservationRate.TIME_LAPSE).ticksToRun)
        assertEquals(0.0, BatchCatchUp.plan(1000, ObservationRate.TIME_LAPSE).carrySimSeconds, 1e-9)
        // 60x: 1 gerçek saniye = 60 sim saniyesi -> tick yok, artık taşınır
        val minutePlan = BatchCatchUp.plan(1000, ObservationRate.ACCELERATED)
        assertEquals(0L, minutePlan.ticksToRun)
        assertEquals(60.0, minutePlan.carrySimSeconds, 1e-9)
        // 1x: 15 dakikalık gerçek süre beş tick'tir
        assertEquals(5L, BatchCatchUp.plan(15 * 60 * 1000, ObservationRate.REAL_TIME).ticksToRun)
        // 8 saatlik çevrimdışı 3600x süre tam olarak 576.000 tick (1.200 sim günü)
        val offline = BatchCatchUp.plan(8L * 3600 * 1000, ObservationRate.TIME_LAPSE)
        assertEquals(576_000L, offline.ticksToRun)
        assertEquals(0.0, offline.carrySimSeconds, 1e-6)
    }

    @Test
    fun `ardisik parcali sureler tick kaybetmez`() {
        val p1 = BatchCatchUp.plan(90_000, ObservationRate.REAL_TIME, 0.0)
        assertEquals(0L, p1.ticksToRun)
        assertEquals(90.0, p1.carrySimSeconds, 1e-9)
        val p2 = BatchCatchUp.plan(90_000, ObservationRate.REAL_TIME, p1.carrySimSeconds)
        assertEquals(1L, p2.ticksToRun)
        assertEquals(0.0, p2.carrySimSeconds, 1e-9)
        val big = BatchCatchUp.plan(180_000, ObservationRate.REAL_TIME, 0.0)
        assertEquals(big.ticksToRun, p1.ticksToRun + p2.ticksToRun)
        val exact = BatchCatchUp.plan(246, ObservationRate.TIME_LAPSE, 14.4)
        assertEquals(5L, exact.ticksToRun)
        assertEquals(0.0, exact.carrySimSeconds, 1e-9)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negatif gecen sure reddedilir`() {
        BatchCatchUp.plan(-1, ObservationRate.REAL_TIME)
    }

    @Test
    fun `offline yakalama ayni tick sayisindaki acik ilerletmeyle ayni sonucu verir`() {
        val engine = SimulationEngine()
        var a = WorldInitializer.create(seed = 9876L)
        var b = WorldInitializer.create(seed = 9876L)
        // 1 gerçek saniye, 3600x = 20 tick
        a = OfflineCatchUp.apply(engine, a, 1000, ObservationRate.TIME_LAPSE)
        b = engine.advance(b, 20)
        assertEquals(20L, a.tick)
        assertEquals(b.tick, a.tick)
        assertEquals(SimulationFingerprint.digest(b), SimulationFingerprint.digest(a))
    }

    @Test
    fun `offline yakalama artigi ikinci cagrida kullanir`() {
        val engine = SimulationEngine()
        var a = WorldInitializer.create(seed = 9876L)
        // 60x'te 1,5 saniye = 90 sim saniyesi; iki çağrı = 180 = 1 tick
        a = OfflineCatchUp.apply(engine, a, 1500, ObservationRate.ACCELERATED)
        assertEquals(0L, a.tick)
        assertTrue(a.carrySimSeconds > 0.0)
        a = OfflineCatchUp.apply(engine, a, 1500, ObservationRate.ACCELERATED)
        assertEquals(1L, a.tick)
        assertTrue(a.carrySimSeconds < 1e-6)
        assertEquals(SimulationFingerprint.digest(engine.advance(WorldInitializer.create(seed = 9876L), 1)), SimulationFingerprint.digest(a))
    }
}
