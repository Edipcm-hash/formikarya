package com.formicarium.domain.model

import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Koloninin 2B yuva kesiti. Varsayılan 200×120 hücredir; üst sıra yüzeye yakındır.
 *
 * Hücre türleri [ChamberType] ile tutulur. Kazılmamış hücreler ROCK'tır. Sıcaklık ve nem
 * dizileri yuva mikroiklimini taşır. Odaların bir kısmı başlangıçta kazılmıştır; kalan hücreler
 * [expansionQueue] içinde öncelik sırasıyla bekler ve işçiler kazdıkça [excavateNext] ile açılır.
 */
class NestGrid(
    val width: Int,
    val height: Int,
    val depthCm: Double,
) {
    private val cells = Array(width * height) { ChamberType.ROCK }
    val humidity = FloatArray(width * height)
    val temperatureC = FloatArray(width * height)
    val chambers: MutableList<Chamber> = mutableListOf()
    private val expansionQueue: ArrayDeque<PlannedCell> = ArrayDeque()
    var initiallyCarvedCells: Int = 0
        private set

    data class PlannedCell(val point: GridPoint, val type: ChamberType)

    private fun index(x: Int, y: Int): Int {
        require(x in 0 until width && y in 0 until height) { "Yuva hücresi sınır dışında: ($x,$y)" }
        return y * width + x
    }

    operator fun get(x: Int, y: Int): ChamberType = cells[index(x, y)]
    operator fun get(point: GridPoint): ChamberType = get(point.x, point.y)

    internal fun carveInitial(x: Int, y: Int, type: ChamberType) {
        if (x !in 0 until width || y !in 0 until height) return
        val idx = index(x, y)
        // Odalar tünelin üzerine yazabilir; tünel bir odanın üzerine yazmaz.
        if (type == ChamberType.TUNNEL && cells[idx] != ChamberType.ROCK) return
        if (cells[idx] == ChamberType.ROCK) initiallyCarvedCells++
        cells[idx] = type
    }

    /** Sıradaki planlı hücreyi kazar. Kazılacak hücre kalmadıysa null döndürür. */
    fun excavateNext(): PlannedCell? {
        while (expansionQueue.isNotEmpty()) {
            val next = expansionQueue.removeFirst()
            val idx = index(next.point.x, next.point.y)
            if (cells[idx] == ChamberType.ROCK) {
                cells[idx] = next.type
                return next
            }
        }
        return null
    }

    internal fun enqueueExpansion(point: GridPoint, type: ChamberType) {
        if (point.x in 0 until width && point.y in 0 until height && cells[index(point.x, point.y)] == ChamberType.ROCK) {
            expansionQueue.addLast(PlannedCell(point, type))
        }
    }

    val expansionRemaining: Int get() = expansionQueue.size

    fun isPassable(x: Int, y: Int): Boolean {
        if (x !in 0 until width || y !in 0 until height) return false
        return cells[index(x, y)] != ChamberType.ROCK
    }

    fun isPassable(point: GridPoint): Boolean = isPassable(point.x, point.y)

    fun count(type: ChamberType): Int = cells.count { it == type }

    fun countAll(): Int = cells.count { it != ChamberType.ROCK }

    // --- Kalıcılık kodekleri için ham durum erişimi (simülasyon mantığı bunları kullanmaz) ---

    /** Hücre türlerini satır-sıra düzeninde ordinal baytlar olarak döndürür. */
    fun snapshotCellTypes(): ByteArray = ByteArray(cells.size) { cells[it].ordinal.toByte() }

    /** Genişleme kuyruğunun öncelik sırasıyla kopyası. */
    fun snapshotExpansionQueue(): List<PlannedCell> = expansionQueue.toList()

    /**
     * Daha önce [snapshotCellTypes], [snapshotExpansionQueue] ve iklim dizileriyle alınmış bir
     * yuvanın ham durumunu geri yükler. Boyutlar mevcut ızgarayla birebir eşleşmelidir.
     */
    fun restoreSnapshot(
        cellTypes: ByteArray,
        chambers: List<Chamber>,
        expansionQueue: List<PlannedCell>,
        initialCarvedCells: Int,
        humidity: FloatArray,
        temperatureC: FloatArray,
    ) {
        require(cellTypes.size == cells.size) { "Yuva hücre sayısı uyuşmuyor" }
        require(humidity.size == this.humidity.size && temperatureC.size == this.temperatureC.size) { "İklim dizisi boyutu uyuşmuyor" }
        val types = ChamberType.entries
        for (i in cells.indices) {
            val ordinal = cellTypes[i].toInt() and 0xff
            require(ordinal < types.size) { "Bilinmeyen hücre türü ordinali: $ordinal" }
            cells[i] = types[ordinal]
        }
        this.chambers.clear()
        this.chambers.addAll(chambers)
        this.expansionQueue.clear()
        this.expansionQueue.addAll(expansionQueue)
        this.initiallyCarvedCells = initialCarvedCells
        humidity.copyInto(this.humidity)
        temperatureC.copyInto(this.temperatureC)
    }

    fun humidityAt(x: Int, y: Int): Float = humidity[index(x, y)]
    fun temperatureAt(x: Int, y: Int): Float = temperatureC[index(x, y)]

    /** Odanın merkezine yakın, gerçekten kazılmış bir hücre döndürür; yoksa null. */
    fun representativeCell(type: ChamberType): GridPoint? {
        val chamber = chambers.firstOrNull { it.type == type }
        if (chamber == null) {
            // Giriş ve tünel ağının kendi odası yoktur; ızgarada o türden ilk uygun hücreye düş.
            for (y in 0 until height) {
                for (x in 0 until width) {
                    if (cells[index(x, y)] == type) return GridPoint(x, y)
                }
            }
            return null
        }
        var best: GridPoint? = null
        var bestDist = Double.MAX_VALUE
        for (y in (chamber.center.y - chamber.radiusY).coerceAtLeast(0)..(chamber.center.y + chamber.radiusY).coerceAtMost(height - 1)) {
            for (x in (chamber.center.x - chamber.radiusX).coerceAtLeast(0)..(chamber.center.x + chamber.radiusX).coerceAtMost(width - 1)) {
                if (cells[index(x, y)] == type) {
                    val d = (x - chamber.center.x).toDouble().pow(2) + (y - chamber.center.y).toDouble().pow(2)
                    if (d < bestDist) { bestDist = d; best = GridPoint(x, y) }
                }
            }
        }
        return best ?: chamber.center.takeIf { cells[index(it.x, it.y)] == type }
    }

    /**
     * Yuva mikroiklimini yüzey ve derin toprak değerleri arasında doğrusal olarak günceller.
     * Gözenekli toprakta sıcaklık salınımı derinlikle azalır; gıda deposu daha kuru, kuluçka
     * odaları bakıcıların metabolik ısısı ve nemiyle biraz daha ılık/nemli tutulur.
     */
    fun refreshMicroclimate(
        surfaceTemperatureC: Double,
        deepTemperatureC: Double,
        surfaceHumidityPercent: Double,
        deepHumidityPercent: Double,
    ) {
        val invDepth = 1.0 / (height - 1).coerceAtLeast(1)
        for (y in 0 until height) {
            val d = (y * invDepth).coerceIn(0.0, 1.0)
            // Derinlikte sıcaklık dalgalanması azalır; yüzeyden derine doğru yumuşak geçiş.
            val tempBase = surfaceTemperatureC + (deepTemperatureC - surfaceTemperatureC) * sqrt(d)
            val humBase = surfaceHumidityPercent + (deepHumidityPercent - surfaceHumidityPercent) * (0.35 + 0.65 * d)
            for (x in 0 until width) {
                val idx = index(x, y)
                var t = tempBase
                var h = humBase
                when (cells[idx]) {
                    ChamberType.QUEEN_CHAMBER, ChamberType.EGG_CHAMBER, ChamberType.LARVA_CHAMBER, ChamberType.PUPA_CHAMBER -> {
                        t += 0.8
                        h += 5.0
                    }
                    ChamberType.FOOD_STORE -> h -= 8.0
                    ChamberType.MIDDEN -> h -= 3.0
                    else -> Unit
                }
                temperatureC[idx] = (t + ((x % 7) - 3) * 0.04).toFloat()
                humidity[idx] = h.coerceIn(5.0, 100.0).toFloat()
            }
        }
    }
}

/**
 * Türün yuva derinliğine göre başlangıç odalarını, tünelleri ve genişleme kuyruğunu kurar.
 * Geometri her tür için aynı temel planı kullanır; yuva derinliği türün profilinden gelir.
 */
object NestArchitect {
    const val DEFAULT_WIDTH = 200
    const val DEFAULT_HEIGHT = 120

    fun create(
        profile: SpeciesProfile,
        depthCm: Double,
        initialAdults: Int,
        width: Int = DEFAULT_WIDTH,
        height: Int = DEFAULT_HEIGHT,
    ): NestGrid {
        require(width >= 80 && height >= 60) { "Yuva ızgarası en az 80×60 olmalıdır" }
        val grid = NestGrid(width, height, depthCm)
        val cx = width / 2
        val maxY = height - 16
        val topY = 8
        val entranceX = cx

        // Giriş ağzı ve ana şaft
        for (y in topY..(topY + 4)) {
            for (x in (entranceX - 1)..(entranceX + 1)) grid.carveInitial(x, y, ChamberType.ENTRANCE)
        }
        for (y in topY + 5..maxY) grid.carveInitial(entranceX, y, ChamberType.TUNNEL)

        data class Blueprint(val type: ChamberType, val fx: Double, val fy: Double, val rx: Int, val ry: Int, val priority: Int)

        val blueprints = buildList {
            add(Blueprint(ChamberType.QUEEN_CHAMBER, 0.50, 0.62, (width * 0.085).toInt(), (height * 0.075).toInt(), 0))
            add(Blueprint(ChamberType.EGG_CHAMBER, 0.32, 0.34, (width * 0.06).toInt(), (height * 0.055).toInt(), 1))
            add(Blueprint(ChamberType.LARVA_CHAMBER, 0.69, 0.38, (width * 0.07).toInt(), (height * 0.06).toInt(), 2))
            add(Blueprint(ChamberType.PUPA_CHAMBER, 0.70, 0.53, (width * 0.06).toInt(), (height * 0.055).toInt(), 3))
            add(Blueprint(ChamberType.FOOD_STORE, 0.31, 0.53, (width * 0.07).toInt(), (height * 0.06).toInt(), 4))
            add(Blueprint(ChamberType.MIDDEN, 0.27, 0.75, (width * 0.055).toInt(), (height * 0.05).toInt(), 5))
            if (profile.diet == DietType.FUNGUS) {
                add(Blueprint(ChamberType.FUNGUS_GARDEN, 0.72, 0.72, (width * 0.065).toInt(), (height * 0.055).toInt(), 6))
            }
        }

        val chamberPlans = blueprints.map { bp ->
            val center = GridPoint(
                (width * bp.fx).toInt().coerceIn(bp.rx + 4, width - bp.rx - 4),
                (10 + (maxY - 10) * bp.fy).toInt().coerceIn(bp.ry + 10, height - bp.ry - 4),
            )
            val chamber = Chamber(bp.type, center, bp.rx, bp.ry)
            grid.chambers.add(chamber)
            val cells = mutableListOf<Pair<GridPoint, Double>>()
            for (dy in -bp.ry..bp.ry) {
                for (dx in -bp.rx..bp.rx) {
                    val norm = (dx.toDouble() / bp.rx).pow(2) + (dy.toDouble() / bp.ry).pow(2)
                    if (norm <= 1.0) {
                        val x = center.x + dx
                        val y = center.y + dy
                        if (x in 2 until width - 2 && y in 2 until height - 2) {
                            cells.add(GridPoint(x, y) to norm)
                        }
                    }
                }
            }
            chamber to cells.sortedBy { it.second }
        }

        // Önce tüneller: ana şafttan her odaya bir dal.
        for ((chamber, cells) in chamberPlans) {
            val target = cells.firstOrNull()?.first ?: chamber.center
            val junction = GridPoint(entranceX, minOf(target.y, maxY))
            carveLine(grid, junction, target, ChamberType.TUNNEL)
        }

        // Her odanın başlangıçta açık kısmı: küçük koloni için dar, büyüdükçe genişleyen çekirdek.
        val fill = (0.30 + (initialAdults / 300.0) * 0.20).coerceIn(0.30, 0.55)
        val remainingByPriority = mutableListOf<MutableList<GridPoint>>()
        for ((chamber, cells) in chamberPlans) {
            val coreCount = ((cells.size * fill).toInt()).coerceAtLeast(4).coerceAtMost(cells.size)
            val core = cells.take(coreCount)
            for ((point, _) in core) grid.carveInitial(point.x, point.y, chamber.type)
            remainingByPriority.add(cells.drop(coreCount).map { it.first }.toMutableList())
        }
        // Genişleme sırası: her turda odaların sıradaki halkasından birer hücre (öncelik sırasıyla).
        var more = true
        var ring = 0
        while (more) {
            more = false
            for (cells in remainingByPriority) {
                if (ring < cells.size) {
                    grid.enqueueExpansion(cells[ring], grid.chambers[remainingByPriority.indexOf(cells)].type)
                    more = true
                }
            }
            ring++
        }
        return grid
    }

    private fun carveLine(grid: NestGrid, from: GridPoint, to: GridPoint, type: ChamberType) {
        var x0 = from.x
        var y0 = from.y
        val x1 = to.x
        val y1 = to.y
        val dx = kotlin.math.abs(x1 - x0)
        val sx = if (x0 < x1) 1 else -1
        val dy = -kotlin.math.abs(y1 - y0)
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            grid.carveInitial(x0, y0, type)
            if (x0 == x1 && y0 == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; x0 += sx }
            if (e2 <= dx) { err += dx; y0 += sy }
        }
    }
}
