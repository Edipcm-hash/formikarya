package com.formicarium.domain

import com.formicarium.domain.model.CasteCounts
import com.formicarium.domain.model.DoubleRange
import com.formicarium.domain.model.FoodInventory
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.StageShares
import com.formicarium.domain.model.AntRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreModelTest {
    @Test
    fun `DoubleRange aralik dogrular ve ornekler`() {
        val r = DoubleRange(10.0, 20.0)
        assertEquals(15.0, r.midpoint, 0.0)
        assertEquals(10.0, r.at(0.0), 0.0)
        assertEquals(20.0, r.at(1.0), 0.0)
        assertEquals(15.0, r.at(0.5), 0.0)
        assertTrue(r.contains(10.0) && r.contains(20.0))
        assertFalse(r.contains(9.99))
        assertNotNull(r.intersect(DoubleRange(15.0, 30.0)))
        assertNull(r.intersect(DoubleRange(21.0, 30.0)))
        assertEquals(DoubleRange(15.0, 20.0), r.intersect(DoubleRange(15.0, 30.0)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `DoubleRange ters araligi reddeder`() {
        DoubleRange(5.0, 1.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `DoubleRange sonsuz degeri reddeder`() {
        DoubleRange(0.0, Double.POSITIVE_INFINITY)
    }

    @Test
    fun `StageShares toplami bir olmalidir`() {
        val shares = StageShares(0.25, 0.40, 0.35)
        assertEquals(1.0, shares.egg + shares.larva + shares.pupa, 1e-12)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `StageShares hatali toplami reddeder`() {
        StageShares(0.3, 0.3, 0.3)
    }

    @Test
    fun `FoodInventory ekleme cikarma ve kapasite siniri`() {
        val f = FoodInventory()
        assertEquals(20.0, f.add(FoodKind.SEEDS, 20.0), 0.0)
        assertEquals(5.0, f.add(FoodKind.PREY, 5.0), 0.0)
        assertEquals(25.0, f.total(), 0.0)
        assertEquals(20.0, f.take(FoodKind.SEEDS, 999.0), 0.0)
        assertEquals(0.0, f.amount(FoodKind.SEEDS), 0.0)
        f.add(FoodKind.SEEDS, 15.0)
        assertEquals(5.0, f.take(FoodKind.SEEDS, 5.0), 0.0)
        assertEquals(10.0, f.amount(FoodKind.SEEDS), 0.0)
        assertEquals(0.0, f.take(FoodKind.SEEDS, -2.0), 0.0)
        assertEquals(0.0, f.take(FoodKind.FUNGUS, 2.0), 0.0)
        f.add(FoodKind.HONEYDEW, 80.0)
        f.clampToCapacity(10.0)
        assertEquals(10.0, f.total(), 1e-9)
        assertTrue(f.seeds >= 0.0 && f.prey >= 0.0 && f.honeydew >= 0.0)
        f.clampToCapacity(100.0)
        assertEquals(10.0, f.total(), 1e-9)
    }

    @Test
    fun `CasteCounts ekleme cikarma ve kopya bagimsizligi`() {
        val c = CasteCounts(queens = 1, workers = 10, soldiers = 2, scouts = 3, nurses = 4)
        assertEquals(20, c.adults)
        assertEquals(19, c.nonQueenWorkforce)
        c.add(AntRole.WORKER, 5)
        assertEquals(15, c.count(AntRole.WORKER))
        assertEquals(2, c.removeUpTo(AntRole.SOLDIER, 99))
        assertEquals(0, c.soldiers)
        assertEquals(0, c.removeUpTo(AntRole.QUEEN, -1))
        val copy = c.copy()
        copy.add(AntRole.SCOUT, 10)
        assertEquals(3, c.scouts)
        assertEquals(13, copy.scouts)
        c.add(AntRole.QUEEN, 0)
        assertEquals(1, c.queens)
    }
}
