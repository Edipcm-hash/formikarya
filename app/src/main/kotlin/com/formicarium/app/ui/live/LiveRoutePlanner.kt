package com.formicarium.app.ui.live

import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.NestGrid
import kotlin.math.abs

/** Live görünüm için değişmez birey fotoğrafı; rotalar arka planda bu kopyadan hesaplanır. */
data class LiveAntSeed(
    val id: Long,
    val role: AntRole,
    val task: AntTask,
    val position: GridPoint,
    val field: FieldPoint?,
)

/**
 * Bir bireyin görsel yürüyüş rotası. [points] yuva ızgarasındaki gerçekten kazılmış hücrelerden
 * BFS ile bulunmuş bir yoldur. Görünüm bu rotayı iki yönlü kat eder (ping-pong).
 */
data class LiveAntRoute(
    val id: Long,
    val role: AntRole,
    val points: List<GridPoint>,
    val speedCellsPerSecond: Float,
    val phase: Float,
    val onSurface: Boolean,
    val carriesLoad: Boolean,
)

/**
 * Saf görsel rota planlayıcı. Simülasyon durumunu DEĞİŞTİRMEZ; yalnızca gerçek yuva
 * topolojisi (kazılmış hücreler), roller, görevler ve bireylerin yuva konumlarını kullanır.
 */
object LiveRoutePlanner {
    fun seedsOf(ants: List<LiveAntSeedSource>): List<LiveAntSeed> = ants.map {
        LiveAntSeed(it.id, it.role, it.task, it.position, it.field)
    }

    fun routes(nest: NestGrid, seeds: List<LiveAntSeed>): List<LiveAntRoute> {
        if (seeds.isEmpty()) return emptyList()
        val cellsByType = Array(ChamberType.entries.size) { ArrayList<GridPoint>() }
        for (y in 0 until nest.height) {
            for (x in 0 until nest.width) {
                val type = nest[x, y]
                if (type != ChamberType.ROCK) cellsByType[type.ordinal].add(GridPoint(x, y))
            }
        }
        val fallback = cellsByType[ChamberType.ENTRANCE.ordinal].firstOrNull() ?: return emptyList()
        return seeds.map { seed ->
            val preferred = targetType(seed)
            val target = pickTarget(cellsByType, preferred, seed.id, seed.position)
                ?: pickTarget(cellsByType, ChamberType.ENTRANCE, seed.id, seed.position)
                ?: fallback
            var path = bfsPath(nest, seed.position, target)
            if (path.size <= 1) {
                // Başlangıç hedefle aynıysa aynı odanın başka bir gerçek hücresine kısa bir yürüyüş.
                val alt = pickDifferent(cellsByType, preferred, seed.id, seed.position)
                if (alt != null) path = bfsPath(nest, seed.position, alt)
            }
            val surface = seed.field != null && seed.role != AntRole.QUEEN
            LiveAntRoute(
                id = seed.id,
                role = seed.role,
                points = path,
                speedCellsPerSecond = speedFor(seed.role) * (0.86f + (abs(seed.id) % 5L) * 0.065f),
                phase = ((abs(seed.id) * 37L) % 1000L) / 1000f,
                onSurface = surface,
                carriesLoad = seed.task == AntTask.FORAGING && abs(seed.id) % 4L == 0L,
            )
        }
    }

    private fun targetType(seed: LiveAntSeed): ChamberType = when (seed.role) {
        AntRole.QUEEN -> ChamberType.QUEEN_CHAMBER
        AntRole.NURSE -> when (abs(seed.id) % 3L) {
            0L -> ChamberType.EGG_CHAMBER
            1L -> ChamberType.LARVA_CHAMBER
            else -> ChamberType.PUPA_CHAMBER
        }
        AntRole.SOLDIER -> if (abs(seed.id) % 2L == 0L) ChamberType.ENTRANCE else ChamberType.QUEEN_CHAMBER
        AntRole.SCOUT -> ChamberType.ENTRANCE
        AntRole.WORKER -> when ((abs(seed.id) * 7L + seed.task.ordinal) % 100L) {
            in 0L..29L -> ChamberType.FOOD_STORE
            in 30L..44L -> ChamberType.MIDDEN
            in 45L..64L -> ChamberType.ENTRANCE
            in 65L..84L -> ChamberType.LARVA_CHAMBER
            else -> ChamberType.QUEEN_CHAMBER
        }
    }

    private fun pickTarget(
        cellsByType: Array<ArrayList<GridPoint>>,
        type: ChamberType,
        seed: Long,
        start: GridPoint,
    ): GridPoint? {
        val cells = cellsByType[type.ordinal]
        if (cells.isEmpty()) return null
        val base = (abs(seed) % cells.size).toInt()
        if (cells[base] != start) return cells[base]
        if (cells.size == 1) return cells[0]
        return cells[(base + 1) % cells.size]
    }

    private fun pickDifferent(
        cellsByType: Array<ArrayList<GridPoint>>,
        type: ChamberType,
        seed: Long,
        start: GridPoint,
    ): GridPoint? {
        val cells = cellsByType[type.ordinal]
        if (cells.size < 2) return null
        val base = (abs(seed) % cells.size).toInt()
        for (offset in 1 until cells.size) {
            val candidate = cells[(base + offset) % cells.size]
            if (candidate != start) return candidate
        }
        return null
    }

    private fun speedFor(role: AntRole): Float = when (role) {
        AntRole.QUEEN -> 0.36f
        AntRole.SOLDIER -> 0.92f
        AntRole.WORKER -> 1.42f
        AntRole.NURSE -> 1.18f
        AntRole.SCOUT -> 2.05f
    }

    private fun bfsPath(nest: NestGrid, start: GridPoint, target: GridPoint): List<GridPoint> {
        if (start == target) return listOf(start)
        val w = nest.width
        val h = nest.height
        val n = w * h
        if (start.x !in 0 until w || start.y !in 0 until h || target.x !in 0 until w || target.y !in 0 until h) return listOf(start)
        val parent = IntArray(n) { -1 }
        val queue = IntArray(n)
        var head = 0
        var tail = 0
        val startIdx = start.y * w + start.x
        val targetIdx = target.y * w + target.x
        parent[startIdx] = startIdx
        queue[tail++] = startIdx
        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)
        while (head < tail) {
            val cur = queue[head++]
            if (cur == targetIdx) break
            val cx = cur % w
            val cy = cur / w
            for (d in 0..3) {
                val nx = cx + dx[d]
                val ny = cy + dy[d]
                if (nx !in 0 until w || ny !in 0 until h) continue
                val ni = ny * w + nx
                if (parent[ni] != -1) continue
                if (!nest.isPassable(nx, ny)) continue
                parent[ni] = cur
                queue[tail++] = ni
            }
        }
        if (parent[targetIdx] == -1) return listOf(start)
        val reversed = ArrayList<GridPoint>()
        var cur = targetIdx
        while (cur != startIdx) {
            reversed.add(GridPoint(cur % w, cur / w))
            cur = parent[cur]
        }
        reversed.add(start)
        reversed.reverse()
        return reversed
    }
}

/** UI modelinden planner'a kopyalanacak alanlar (Ant sınıfına görsel katmanın bağımlılığını azaltır). */
data class LiveAntSeedSource(
    val id: Long,
    val role: AntRole,
    val task: AntTask,
    val position: GridPoint,
    val field: FieldPoint?,
)
