package com.formicarium.domain

import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.DietType
import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodPatch
import com.formicarium.domain.model.ForagingGround
import com.formicarium.domain.model.ForagingStrategy
import com.formicarium.domain.model.NestArchitect
import com.formicarium.domain.model.PheromoneMap
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.rules.ForagingRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ForagingAndNestTest {
    @Test
    fun `diyet paylari toplami birdir ve toplayici verimi stratejiye gore artar`() {
        for (diet in DietType.entries) {
            val shares = ForagingRules.dietShares(diet)
            assertTrue(shares.isNotEmpty())
            assertEquals(1.0, shares.values.sum(), 1e-12)
            assertTrue(shares.values.all { it > 0.0 })
        }
        assertEquals(setOf(FoodKind.SEEDS, FoodKind.PREY), ForagingRules.dietShares(DietType.GRANIVORE).keys)
        assertEquals(FoodKind.FUNGUS, ForagingRules.dietShares(DietType.FUNGUS).keys.single())
        assertTrue(ForagingRules.grossYieldPerForagerDay(ForagingStrategy.SOLO) <
            ForagingRules.grossYieldPerForagerDay(ForagingStrategy.GROUP_RAID))
        assertTrue(ForagingRules.grossYieldPerForagerDay(ForagingStrategy.TRAIL) <
            ForagingRules.grossYieldPerForagerDay(ForagingStrategy.GROUP_RAID))
        assertEquals(0.0, ForagingRules.kindPreference(profile(), FoodKind.FUNGUS), 0.0)
        assertTrue(ForagingRules.kindPreference(profile(SpeciesId.MESSOR_BARBARUS), FoodKind.SEEDS) > 0.5)
    }

    @Test
    fun `yol hatti uc noktalari icerir ve kesintisizdir`() {
        val line = ForagingRules.lineCells(FieldPoint(2, 3), FieldPoint(11, 8))
        assertEquals(FieldPoint(2, 3), line.first())
        assertEquals(FieldPoint(11, 8), line.last())
        for (i in 1 until line.size) {
            val a = line[i - 1]; val b = line[i]
            assertTrue(abs(a.x - b.x) <= 1 && abs(a.y - b.y) <= 1)
            assertFalse(a == b)
        }
        assertEquals(listOf(FieldPoint(5, 5)), ForagingRules.lineCells(FieldPoint(5, 5), FieldPoint(5, 5)))
    }

    @Test
    fun `feromon birikir sinirlanir ve gunluk olarak yayilip buharlasir`() {
        val map = PheromoneMap(9, 7)
        map.depositTrail(4, 3, 30f)
        assertEquals(30f, map.trailAt(4, 3), 0.001f)
        map.depositTrail(4, 3, 500f)
        assertEquals(PheromoneMap.MAX_CONCENTRATION, map.trailAt(4, 3), 0.001f)
        assertTrue(map.trailAt(-1, 0) == 0f && map.trailAt(0, 99) == 0f)
        map.depositTrail(0, 0, 24f)
        val before = map.totalTrail()
        map.decayAndDiffuse(0.55f, 0.35f, 0.12f)
        assertTrue(map.totalTrail() < before)
        assertTrue(map.trailAt(5, 3) > 0f || map.trailAt(3, 3) > 0f)
        assertTrue(map.trailAt(4, 3) > map.trailAt(4, 4))
        val plain = PheromoneMap(3, 3)
        plain.depositTrail(1, 1, 48f)
        assertEquals(0f, plain.trailAt(0, 0), 0f)
        plain.decayAndDiffuse(0.9f, 1f, 0.12f)
        val totalAfter = plain.totalTrail()
        assertTrue(totalAfter > 0f && totalAfter < 48f)
        assertTrue(plain.trailAt(0, 1) > 0f)
        assertTrue(map.strongestTrailAround(4, 3, 1) >= map.trailAt(4, 3))
        map.depositAlarm(2, 2, 8f)
        assertTrue(map.totalAlarm() > 0.0)
        assertTrue(map.alarmAt(2, 2) > 0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `asiri difuzyon reddedilir`() {
        PheromoneMap(2, 2).decayAndDiffuse(1f, 1f, 0.5f)
    }

    @Test
    fun `besin yamalari tukenir yenilenir ve paylasim kaydedilir`() {
        val patches = mutableListOf(
            FoodPatch(1, FoodKind.SEEDS, FieldPoint(1, 1), 50.0, 100.0, 10.0),
            FoodPatch(2, FoodKind.PREY, FieldPoint(2, 2), 20.0, 40.0, 5.0),
        )
        val ground = ForagingGround(10, 10, patches, 3)
        assertEquals(patches[0], ground.patchById(1))
        assertNull(ground.patchById(99))
        ground.registerHarvest(0, 11)
        ground.registerHarvest(0, 12)
        ground.registerHarvest(0, 11)
        assertEquals(listOf(Triple(11L, 12L, 1L)), ground.dailySharedPatches())
        ground.clearDailyHarvesters()
        assertTrue(ground.dailySharedPatches().isEmpty())
        ground.regeneratePatches(seasonFactor = 1.0, rainFactor = 1.0)
        assertEquals(60.0, patches[0].amountWde, 1e-9)
        ground.regeneratePatches(seasonFactor = 1.0, rainFactor = 2.0)
        assertEquals(80.0, patches[0].amountWde, 1e-9)
        assertEquals(35.0, patches[1].amountWde, 1e-9)
        ground.regeneratePatches(seasonFactor = 1.0, rainFactor = 1.0)
        assertEquals(90.0, patches[0].amountWde, 1e-9)
        assertEquals(40.0, patches[1].amountWde, 1e-9)
        ground.regeneratePatches(seasonFactor = 1.0, rainFactor = 1.0)
        assertEquals(100.0, patches[0].amountWde, 1e-9) // kapasiteyi aşmaz
        assertEquals(40.0, patches[1].amountWde, 1e-9)
        ground.decayInfluence(0f)
        ground.depositInfluence(0, listOf(FieldPoint(1, 1), FieldPoint(2, 1)), 10f)
        ground.depositInfluence(1, listOf(FieldPoint(3, 1), FieldPoint(3, 2)), 5f)
        ground.depositInfluence(2, listOf(FieldPoint(4, 1)), 5f)
        assertTrue(ground.influence[0][1 * 10 + 1] > 0f)
        val shares = ground.territoryShares()
        assertEquals(3, shares.size)
        assertEquals(1.0, shares.sum(), 1e-12)
        assertEquals(0.4, shares[0], 1e-12)
        assertEquals(0.4, shares[1], 1e-12)
        assertEquals(0.2, shares[2], 1e-12)
        ground.depositInfluence(2, listOf(FieldPoint(5, 3)), 999f)
        assertEquals(100f, ground.influence[2][3 * 10 + 5], 1e-4f)
        ground.decayInfluence(0f)
        assertTrue(ground.influence.all { row -> row.all { it == 0f } })
        assertEquals(0.0, ground.territoryShares().sum(), 0.0)
    }

    @Test
    fun `yuva mimarisi alti odayi ve tum girisleri olusturur`() {
        for (species in SpeciesId.entries) {
            val p = profile(species)
            val depth = (p.nestDepthCm.first + p.nestDepthCm.last) / 2.0
            val grid = NestArchitect.create(p, depth, 120)
            assertEquals(200, grid.width)
            assertEquals(120, grid.height)
            assertEquals(depth, grid.depthCm, 0.0)
            assertTrue(grid.countAll() > 300)
            assertTrue(grid.expansionRemaining > 0)
            for (type in listOf(
                ChamberType.ENTRANCE, ChamberType.QUEEN_CHAMBER, ChamberType.EGG_CHAMBER,
                ChamberType.LARVA_CHAMBER, ChamberType.PUPA_CHAMBER, ChamberType.FOOD_STORE, ChamberType.MIDDEN,
            )) {
                assertTrue("${p.binomial} eksik oda: $type", grid.count(type) > 0)
                val cell = grid.representativeCell(type)
                assertNotNull(cell)
                assertEquals(type, grid[cell!!])
                assertTrue(grid.isPassable(cell))
            }
            assertTrue(grid.isPassable(grid.width / 2, 8))
            assertFalse(grid.isPassable(0, grid.height - 1))
        }
    }

    @Test
    fun `yuva kazisi kuyruktan hucre acar ve sinirlari korur`() {
        val p = profile(SpeciesId.MESSOR_BARBARUS)
        val grid = NestArchitect.create(p, 500.0, 50)
        val before = grid.countAll()
        val queuedBefore = grid.expansionRemaining
        val first = grid.excavateNext()
        assertNotNull(first)
        assertEquals(before + 1, grid.countAll())
        assertEquals(queuedBefore - 1, grid.expansionRemaining)
        assertTrue(grid.isPassable(first!!.point))
        assertTrue(first.type != ChamberType.ROCK)
        // Kuyruk tamamen boşaltılabilir (sınırlı ama gerçek döngü)
        var guard = 0
        while (grid.expansionRemaining > 0 && guard++ < 20_000) grid.excavateNext()
        assertNull(grid.excavateNext())
        assertTrue(grid.countAll() > before)
        assertTrue(grid.expansionRemaining == 0)
    }

    @Test
    fun `yuva mikroiklimi derinlikle degisir ve odalar farklidir`() {
        val p = profile(SpeciesId.FORMICA_RUFA)
        val grid = NestArchitect.create(p, 100.0, 100)
        grid.refreshMicroclimate(30.0, 16.0, 40.0, 90.0)
        val entrance = grid.representativeCell(ChamberType.ENTRANCE)!!
        val queen = grid.representativeCell(ChamberType.QUEEN_CHAMBER)!!
        val food = grid.representativeCell(ChamberType.FOOD_STORE)!!
        val midden = grid.representativeCell(ChamberType.MIDDEN)!!
        assertTrue(grid.temperatureAt(queen.x, queen.y) < grid.temperatureAt(entrance.x, entrance.y))
        assertTrue(grid.humidityAt(queen.x, queen.y) > grid.humidityAt(entrance.x, entrance.y))
        assertTrue(grid.humidityAt(food.x, food.y) < grid.humidityAt(queen.x, queen.y))
        assertTrue(grid.humidityAt(midden.x, midden.y) <= grid.humidityAt(queen.x, queen.y))
        assertTrue(grid.humidity.all { it in 5f..100f })
        assertTrue(grid.temperatureC.all { it.isFinite() })
        grid.refreshMicroclimate(42.0, 22.0, 30.0, 95.0)
        assertTrue(grid.humidityAt(queen.x, queen.y) > grid.humidityAt(entrance.x, entrance.y))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `yuva siniri disindaki hucreye erisim reddedilir`() {
        val grid = NestArchitect.create(profile(), 50.0, 10)
        grid.get(grid.width, 0)
    }
}
