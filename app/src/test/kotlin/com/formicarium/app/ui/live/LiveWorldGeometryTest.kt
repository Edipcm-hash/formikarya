package com.formicarium.app.ui.live

import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.NestArchitect
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.species.SpeciesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class LiveWorldGeometryTest {
    private fun nest(species: SpeciesId) = NestArchitect.create(SpeciesCatalog.require(species), 300.0, 120)

    @Test
    fun `every colony entrance lands exactly on its world site`() {
        for (index in LiveWorldGeometry.siteX.indices) {
            val grid = nest(SpeciesId.entries[index % SpeciesId.entries.size])
            val placement = LiveWorldGeometry.placement(index, grid)
            assertEquals(LiveWorldGeometry.siteX[index], placement.worldX(grid.width * 0.5f + 0.5f), 0.001f)
            assertEquals(LiveWorldGeometry.siteY[index], placement.worldY(8.5f), 0.001f)
            assertTrue(placement.originX < LiveWorldGeometry.siteX[index])
            assertTrue(placement.originY < LiveWorldGeometry.siteY[index])
        }
        assertEquals(24, LiveWorldGeometry.siteX.indices.map { LiveWorldGeometry.siteX[it] to LiveWorldGeometry.siteY[it] }.toSet().size)
    }

    @Test
    fun `role scaling makes queen largest and nurse smallest`() {
        val queen = LiveWorldGeometry.roleScale(AntRole.QUEEN)
        val soldier = LiveWorldGeometry.roleScale(AntRole.SOLDIER)
        val worker = LiveWorldGeometry.roleScale(AntRole.WORKER)
        val nurse = LiveWorldGeometry.roleScale(AntRole.NURSE)
        assertTrue(queen > soldier && soldier > worker && worker > nurse)
    }

    @Test
    fun `surface forager walks on an elliptical patrol around the entrance`() {
        val index = 0
        val placement = LiveWorldGeometry.placement(index, nest(SpeciesId.MESSOR_BARBARUS))
        val route = LiveAntRoute(
            id = 12, role = AntRole.WORKER, points = listOf(GridPoint(100, 8)),
            speedCellsPerSecond = 1.4f, phase = 0.27f, onSurface = true, carriesLoad = false,
        )
        val first = LiveAntAnimator.sample(route, 1f, placement, 0)!!
        val second = LiveAntAnimator.sample(route, 2f, placement, 0)!!
        assertNotEquals(first.worldX, second.worldX, 0.0001f)
        val dx = first.worldX - placement.siteX
        val dy = first.worldY - placement.siteY
        val distance = hypot(dx, dy)
        assertTrue("Yüzey toplayıcısı girişin yakınında kalmalı", distance in 3f..75f)
        assertTrue(first.headingRad.isFinite())
        assertTrue(first.bodyScale > 0f)
    }

    @Test
    fun `nest routes sample a moving point inside the real nest bounds`() {
        val index = 2
        val grid = nest(SpeciesId.FORMICA_RUFA)
        val placement = LiveWorldGeometry.placement(index, grid)
        val entrance = grid.representativeCell(ChamberType.ENTRANCE)!!
        val seeds = listOf(
            LiveAntSeedSource(1, AntRole.WORKER, AntTask.FORAGING, entrance, null),
            LiveAntSeedSource(2, AntRole.NURSE, AntTask.NURSING, entrance, null),
        )
        val routes = LiveRoutePlanner.routes(grid, LiveRoutePlanner.seedsOf(seeds))
        val route = routes.firstOrNull { it.points.size > 4 } ?: error("Uzun rota üretilemedi")
        val first = LiveAntAnimator.sample(route, 0.7f, placement, 0)!!
        val second = LiveAntAnimator.sample(route, 3.4f, placement, 0)!!
        assertNotEquals(first.worldX, second.worldX, 0.0001f)
        assertTrue(first.worldX in placement.originX..(placement.originX + grid.width * LiveWorldGeometry.CELL_WORLD))
        assertTrue(first.worldY in placement.originY..(placement.originY + grid.height * LiveWorldGeometry.CELL_WORLD))
    }
}
