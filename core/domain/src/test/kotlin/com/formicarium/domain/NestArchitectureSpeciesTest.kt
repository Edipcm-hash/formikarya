package com.formicarium.domain

import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.Chamber
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.NestArchitect
import com.formicarium.domain.model.NestGrid
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.species.SpeciesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.2: her tür kendi yuva haritasını alır; odalar ana ağdan kopuk olamaz. */
class NestArchitectureSpeciesTest {
    private fun nest(species: SpeciesId) = NestArchitect.create(
        SpeciesCatalog.require(species),
        depthCm = (SpeciesCatalog.require(species).nestDepthCm.first + SpeciesCatalog.require(species).nestDepthCm.last) / 2.0,
        initialAdults = 120,
    )

    @Test
    fun `all chambers of all six species are reachable from the entrance`() {
        for (species in SpeciesId.entries) {
            val grid = nest(species)
            val w = grid.width
            val open = BooleanArray(w * grid.height)
            val queue = IntArray(w * grid.height)
            var head = 0
            var tail = 0
            val entrance = GridPoint(w / 2, 8)
            assertTrue("${species.name} girişi kazılmamış", grid.isPassable(entrance))
            val start = entrance.y * w + entrance.x
            open[start] = true
            queue[tail++] = start
            while (head < tail) {
                val cur = queue[head++]
                val x = cur % w
                val y = cur / w
                for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx !in 0 until w || ny !in 0 until grid.height) continue
                    val ni = ny * w + nx
                    if (open[ni] || !grid.isPassable(nx, ny)) continue
                    open[ni] = true
                    queue[tail++] = ni
                }
            }
            for (chamber in grid.chambers) {
                val center = chamber.center
                assertTrue(
                    "${species.name}: ${chamber.type} odası girişten ulaşılamıyor ($center)",
                    open[center.y * w + center.x],
                )
            }
            for (type in ChamberType.entries) {
                if (type == ChamberType.ROCK || type == ChamberType.TUNNEL) continue
                val cell = grid.representativeCell(type)
                if (cell != null) {
                    assertTrue("${species.name}: $type temsilcisi ulaşılamıyor", open[cell.y * w + cell.x])
                }
            }
        }
    }

    @Test
    fun `six species have six different nest silhouettes`() {
        // Yalnızca oda sayıları değil, hücre haritası da farklı olmalı: 2 hücre adımlı imza.
        val signatures = SpeciesId.entries.map { species ->
            val grid = nest(species)
            val sb = StringBuilder()
            for (y in 0 until grid.height step 2) {
                for (x in 0 until grid.width step 2) {
                    val type = grid[x, y]
                    sb.append(if (type == ChamberType.ROCK) '.' else type.ordinal.digitToChar())
                }
                sb.append('\n')
            }
            sb.toString()
        }
        assertEquals("Altı türün altı farklı yuva haritası olmalı", SpeciesId.entries.size, signatures.toSet().size)

        val chamberLayouts = SpeciesId.entries.map { species ->
            val grid = nest(species)
            grid.chambers.joinToString("|") { "${it.type}:${it.center.x / grid.width}:${it.center.y / grid.height}:${it.radiusX}:${it.radiusY}" }
        }
        assertEquals("Oda yerleşimleri de tür başına farklı olmalı", SpeciesId.entries.size, chamberLayouts.toSet().size)
    }

    @Test
    fun `legacy single-plan nest is upgraded once and then left alone`() {
        // v1.1 dünyasını taklit eden eski, tek tip yuva: aynı merkez şaft + birkaç elips oda.
        val legacy = NestGrid(200, 120, 300.0)
        for (y in 8..104) for (x in 99..101) legacy.carveInitial(x, y, ChamberType.TUNNEL)
        for (y in 8..12) for (x in 99..101) legacy.carveInitial(x, y, ChamberType.ENTRANCE)
        val oldLayout = listOf(
            Chamber(ChamberType.QUEEN_CHAMBER, GridPoint(100, 75), 17, 9),
            Chamber(ChamberType.EGG_CHAMBER, GridPoint(64, 44), 12, 7),
            Chamber(ChamberType.LARVA_CHAMBER, GridPoint(138, 46), 14, 7),
            Chamber(ChamberType.PUPA_CHAMBER, GridPoint(140, 66), 12, 7),
            Chamber(ChamberType.FOOD_STORE, GridPoint(62, 64), 14, 7),
            Chamber(ChamberType.MIDDEN, GridPoint(54, 90), 11, 6),
        )
        legacy.chambers.addAll(oldLayout)
        val species = SpeciesId.PHEIDOLE_PALLIDULA
        val profile = SpeciesCatalog.require(species)

        assertTrue("Eski yuva yeni mimariye yükseltilmeliydi", NestArchitect.upgradeLegacyGrid(profile, legacy))
        assertEquals("Yeni mimarinin oda listesi gelmeli", nest(species).chambers, legacy.chambers)
        assertTrue(legacy.isPassable(GridPoint(100, 8)))
        assertTrue(legacy.expansionRemaining > 0)
        assertFalse("İkinci çağrı güncel yuvaya dokunmamalı", NestArchitect.upgradeLegacyGrid(profile, legacy))
        assertEquals(nest(species).chambers, legacy.chambers)
    }
}
