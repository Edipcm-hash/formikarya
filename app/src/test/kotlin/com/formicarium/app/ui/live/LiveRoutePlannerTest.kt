package com.formicarium.app.ui.live

import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.NestArchitect
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.StageShares
import com.formicarium.domain.species.SpeciesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveRoutePlannerTest {
    private val nest = NestArchitect.create(SpeciesCatalog.require(SpeciesId.MESSOR_BARBARUS), 300.0, 150)
    private val entrance = nest.representativeCell(ChamberType.ENTRANCE)!!
    private val queenChamber = nest.representativeCell(ChamberType.QUEEN_CHAMBER)!!
    private val foodStore = nest.representativeCell(ChamberType.FOOD_STORE)!!
    private val larvaChamber = nest.representativeCell(ChamberType.LARVA_CHAMBER)!!

    private fun seed(
        id: Long,
        role: AntRole,
        task: AntTask,
        position: com.formicarium.domain.model.GridPoint,
        field: FieldPoint? = null,
    ) = LiveAntSeedSource(id, role, task, position, field)

    @Test
    fun `routes stay on excavated cells and start at each ant's real position`() {
        val seeds = listOf(
            seed(1, AntRole.QUEEN, AntTask.QUEEN, queenChamber),
            seed(2, AntRole.WORKER, AntTask.FORAGING, entrance, FieldPoint(10, 10)),
            seed(3, AntRole.WORKER, AntTask.STORING, foodStore),
            seed(4, AntRole.NURSE, AntTask.NURSING, larvaChamber),
            seed(5, AntRole.SCOUT, AntTask.SCOUTING, entrance, FieldPoint(10, 10)),
            seed(6, AntRole.SOLDIER, AntTask.PATROLLING, entrance),
        )
        val routes = LiveRoutePlanner.routes(nest, LiveRoutePlanner.seedsOf(seeds))
        assertEquals(seeds.size, routes.size)
        routes.forEachIndexed { index, route ->
            assertEquals(seeds[index].id, route.id)
            assertEquals(seeds[index].role, route.role)
            assertTrue("Rota boş olmamalı", route.points.isNotEmpty())
            assertEquals("Rota bireyin gerçek konumundan başlamalı", seeds[index].position, route.points.first())
            assertTrue("Rota yalnızca kazılmış hücrelerden geçmeli", route.points.all { nest.isPassable(it) })
            assertTrue(route.speedCellsPerSecond > 0f)
            assertTrue(route.phase in 0f..1f)
        }
        assertTrue("En az bir rota gerçekten yürünecek uzunlukta olmalı", routes.any { it.points.size > 4 })
    }

    @Test
    fun `field workers and scouts walk on surface while queens stay underground`() {
        val seeds = listOf(
            seed(11, AntRole.QUEEN, AntTask.QUEEN, queenChamber),
            seed(12, AntRole.WORKER, AntTask.FORAGING, entrance, FieldPoint(10, 10)),
            seed(13, AntRole.WORKER, AntTask.STORING, foodStore),
            seed(14, AntRole.SCOUT, AntTask.SCOUTING, entrance, FieldPoint(10, 10)),
            seed(15, AntRole.SOLDIER, AntTask.PATROLLING, entrance, FieldPoint(10, 10)),
            seed(16, AntRole.NURSE, AntTask.NURSING, larvaChamber),
        )
        val routes = LiveRoutePlanner.routes(nest, LiveRoutePlanner.seedsOf(seeds)).associateBy { it.id }
        assertFalse(routes.getValue(11).onSurface)
        assertTrue(routes.getValue(12).onSurface)
        assertFalse(routes.getValue(13).onSurface)
        assertTrue(routes.getValue(14).onSurface)
        assertTrue(routes.getValue(15).onSurface)
        assertFalse(routes.getValue(16).onSurface)
    }

    @Test
    fun `roles choose different chamber destinations when the nest offers them`() {
        // Aynı başlangıç noktasından farklı roller farklı odalara yönelmeli; en az bir rota birden fazla
        // segmentten oluşur ve rota sonu bir oda hücresidir.
        val seeds = listOf(
            seed(30, AntRole.WORKER, AntTask.STORING, entrance),
            seed(22, AntRole.NURSE, AntTask.NURSING, entrance),
            seed(40, AntRole.SOLDIER, AntTask.DEFENDING, entrance),
            seed(41, AntRole.SOLDIER, AntTask.DEFENDING, entrance),
        )
        val routes = LiveRoutePlanner.routes(nest, LiveRoutePlanner.seedsOf(seeds)).associateBy { it.id }
        val ends = routes.values.map { it.points.last() }.toSet()
        assertTrue("Farklı roller farklı yuva hedeflerine dağılmalı", ends.size >= 2)
        assertTrue(routes.values.any { it.points.last() == nest.representativeCell(ChamberType.FOOD_STORE) || nest[it.points.last()] == ChamberType.FOOD_STORE })
        assertTrue(routes.values.all { it.points.last() != entrance || it.points.size == 1 })
    }

    @Test
    fun `empty ant list produces no routes`() {
        assertTrue(LiveRoutePlanner.routes(nest, emptyList()).isEmpty())
    }
}
