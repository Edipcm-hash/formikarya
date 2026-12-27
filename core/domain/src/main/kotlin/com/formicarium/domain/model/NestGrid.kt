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
 * Türün yuva derinliğine ve yaşam biçimine göre başlangıç odalarını, tünelleri ve genişleme
 * kuyruğunu kurar. Her türün kendi oda haritası, bağlantı ağı ve tünel kavisleri vardır:
 * hasatçıda derin kök şeklinde granaryalar, marangozda yatay galeriler, orman karıncasında
 * geniş bir merkez çevresinde kardeş odalar, Lasius'ta küçük yelpaze, Pheidole'de üç kollu
 * satellit ağ, Tetramorium'da çapraz bağlantılı bir labirent.
 */
object NestArchitect {
    const val DEFAULT_WIDTH = 200
    const val DEFAULT_HEIGHT = 120

    private data class ChamberPlan(
        val type: ChamberType,
        val fx: Double,
        val fy: Double,
        val rx: Double,
        val ry: Double,
        val bend: Double = 0.0,
    )

    private data class Connector(val a: Int, val b: Int, val bend: Double)

    private data class NestPlan(
        val shaftFraction: Double,
        val chambers: List<ChamberPlan>,
        val connectors: List<Connector> = emptyList(),
    )

    fun create(
        profile: SpeciesProfile,
        depthCm: Double,
        initialAdults: Int,
        width: Int = DEFAULT_WIDTH,
        height: Int = DEFAULT_HEIGHT,
    ): NestGrid {
        require(width >= 80 && height >= 60) { "Yuva ızgarası en az 80×60 olmalıdır" }
        val grid = NestGrid(width, height, depthCm)
        val plan = planFor(profile.id)
        val cx = width / 2
        val maxY = height - 16
        val topY = 8
        val entranceX = cx
        val shaftBottom = (topY + (maxY - topY) * plan.shaftFraction).toInt().coerceIn(topY, maxY)

        // Giriş ağzı ve türe özgü derinlikte ana şaft
        for (y in topY..(topY + 4)) {
            for (x in (entranceX - 1)..(entranceX + 1)) grid.carveInitial(x, y, ChamberType.ENTRANCE)
        }
        for (y in (topY + 5)..shaftBottom) grid.carveInitial(entranceX, y, ChamberType.TUNNEL)

        val chamberPlans = plan.chambers.map { bp ->
            val rx = (width * bp.rx).toInt().coerceAtLeast(4)
            val ry = (height * bp.ry).toInt().coerceAtLeast(3)
            val center = GridPoint(
                (width * bp.fx).toInt().coerceIn(rx + 3, width - rx - 3),
                (topY + (maxY - topY) * bp.fy).toInt().coerceIn(topY + ry + 1, height - ry - 3),
            )
            val chamber = Chamber(bp.type, center, rx, ry)
            grid.chambers.add(chamber)
            val cells = mutableListOf<Pair<GridPoint, Double>>()
            for (dy in -ry..ry) {
                for (dx in -rx..rx) {
                    val norm = (dx.toDouble() / rx).pow(2) + (dy.toDouble() / ry).pow(2)
                    if (norm <= 1.0) {
                        val x = center.x + dx
                        val y = center.y + dy
                        if (x in 2 until width - 2 && y in 2 until height - 2) {
                            cells.add(GridPoint(x, y) to norm)
                        }
                    }
                }
            }
            bp to (chamber to cells.sortedBy { it.second })
        }

        // Tüneller: ana şafttan her odaya türe özgü kavisli bir dal.
        for ((bp, chamberAndCells) in chamberPlans) {
            val (chamber, cells) = chamberAndCells
            val target = cells.firstOrNull()?.first ?: chamber.center
            val junction = GridPoint(entranceX, minOf(target.y, shaftBottom))
            carveCurvedTunnel(grid, junction, target, bp.bend)
        }
        // Türün kendi kardeş galerileri: odalar arasında ek bağlantılar (labirent / halka / dallar).
        for (connector in plan.connectors) {
            val a = grid.chambers.getOrNull(connector.a) ?: continue
            val b = grid.chambers.getOrNull(connector.b) ?: continue
            carveCurvedTunnel(grid, a.center, b.center, connector.bend)
        }

        // Her odanın başlangıçta açık kısmı: küçük koloni için dar, büyüdükçe genişleyen çekirdek.
        // Yeni mimaride tüneller zaten bol; oda çekirdeklerini küçük tutuyoruz ki küçük koloniler
        // hâlâ gerçekten kazsın (nüfus arttıkça kuyruk odaları genişletir).
        val fill = (0.12 + (initialAdults / 300.0) * 0.09).coerceIn(0.12, 0.21)
        val remainingByPriority = mutableListOf<MutableList<GridPoint>>()
        for ((_, chamberAndCells) in chamberPlans) {
            val (chamber, cells) = chamberAndCells
            val coreCount = ((cells.size * fill).toInt()).coerceAtLeast(4).coerceAtMost(cells.size)
            val core = cells.take(coreCount)
            for ((point, _) in core) grid.carveInitial(point.x, point.y, chamber.type)
            remainingByPriority.add(cells.drop(coreCount).map { it.first }.toMutableList())
        }
        // Genişleme sırası: her turda odaların sıradaki halkasından birer hücre.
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

    /**
     * Tünelleri yumuşak ikinci derece Bézier yaylarıyla tek hücre genişliğinde kazar. Yoğun
     * örnekleme + köşe köprüsü 4-komşu bağlantıyı garanti eder. Görsel katman bu hücreleri
     * kendi yarıçapıyla şişirerek organik galeriler oluşturur.
     */
    private fun carveCurvedTunnel(grid: NestGrid, from: GridPoint, to: GridPoint, bend: Double) {
        val dx = (to.x - from.x).toDouble()
        val dy = (to.y - from.y).toDouble()
        val length = kotlin.math.hypot(dx, dy)
        if (length < 1.0) return
        val bendPx = bend * grid.width
        val controlX = (from.x + to.x) * 0.5 - dy / length * bendPx
        val controlY = (from.y + to.y) * 0.5 + dx / length * bendPx
        val steps = kotlin.math.max(12, kotlin.math.ceil(length * 3.0).toInt())
        var previousX = -1
        var previousY = -1
        for (s in 0..steps) {
            val t = s.toDouble() / steps
            val u = 1.0 - t
            val x = (u * u * from.x + 2 * u * t * controlX + t * t * to.x).toInt()
            val y = (u * u * from.y + 2 * u * t * controlY + t * t * to.y).toInt()
            if (x in 0 until grid.width && y in 0 until grid.height) grid.carveInitial(x, y, ChamberType.TUNNEL)
            if (previousX >= 0 && x != previousX && y != previousY) {
                // Çapraz sıçramada eksik kalan dört-komşu halkasını kapat.
                val bridgeX = x
                val bridgeY = previousY
                if (bridgeX in 0 until grid.width && bridgeY in 0 until grid.height) {
                    grid.carveInitial(bridgeX, bridgeY, ChamberType.TUNNEL)
                }
            }
            previousX = x
            previousY = y
        }
    }

    /**
     * v1.1 ve öncesi kayıtlardaki koloniler aynı temel yuva planını paylaşıyordu. Bu yardımcı,
     * o eski ızgarayı istatistikleri ve bireyleri silmeden türün güncel mimarisine geçirir;
     * zaten güncel olan ızgaraya dokunmaz. dönüş: gerçekten değiştirildi mi?
     */
    fun upgradeLegacyGrid(profile: SpeciesProfile, grid: NestGrid): Boolean {
        val fresh = create(profile, grid.depthCm, 120, grid.width, grid.height)
        val same = grid.chambers.size == fresh.chambers.size &&
            grid.chambers.zip(fresh.chambers).all { (a, b) ->
                a.type == b.type && a.center == b.center && a.radiusX == b.radiusX && a.radiusY == b.radiusY
            }
        if (same) return false
        fresh.refreshMicroclimate(15.0, 13.0, 60.0, 90.0)
        grid.restoreSnapshot(
            cellTypes = fresh.snapshotCellTypes(),
            chambers = fresh.chambers.map { it.copy() },
            expansionQueue = fresh.snapshotExpansionQueue(),
            initialCarvedCells = fresh.initiallyCarvedCells,
            humidity = fresh.humidity.copyOf(),
            temperatureC = fresh.temperatureC.copyOf(),
        )
        return true
    }

    /** Bir dünyadaki tüm eski yuvaları güncel mimariye yükseltir; taşınan koloni sayısını döndürür. */
    fun upgradeLegacyGeometry(world: WorldState): Int {
        var migrated = 0
        for (colony in world.colonies) {
            if (!upgradeLegacyGrid(colony.profile, colony.nest)) continue
            val grid = colony.nest
            // Eski odalarda yaşayan gerçek bireyleri yeni topolojide geçerli konumlara taşı.
            for (ant in colony.ants) {
                if (grid.isPassable(ant.position)) continue
                val type = when (ant.role) {
                    AntRole.QUEEN -> ChamberType.QUEEN_CHAMBER
                    AntRole.NURSE -> ChamberType.LARVA_CHAMBER
                    AntRole.SCOUT, AntRole.SOLDIER -> ChamberType.ENTRANCE
                    AntRole.WORKER -> when (ant.task) {
                        AntTask.STORING -> ChamberType.FOOD_STORE
                        AntTask.MIDDEN -> ChamberType.MIDDEN
                        AntTask.NURSING -> ChamberType.LARVA_CHAMBER
                        else -> ChamberType.ENTRANCE
                    }
                }
                ant.position = grid.representativeCell(type)
                    ?: grid.representativeCell(ChamberType.ENTRANCE)
                    ?: GridPoint(grid.width / 2, 8)
            }
            migrated++
        }
        return migrated
    }

    /** Altı türün altı farklı yer altı mimarisi. Tümü aynı ChamberType sözlüğünü kullanır. */
    private fun planFor(species: SpeciesId): NestPlan = when (species) {
        // Messor barbarus — Hasat Yaylası: derin dikey kök, yanlarda iri tahıl ambarları.
        SpeciesId.MESSOR_BARBARUS -> NestPlan(
            shaftFraction = 0.94,
            chambers = listOf(
                ChamberPlan(ChamberType.QUEEN_CHAMBER, 0.50, 0.70, 0.082, 0.064, 0.0),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.37, 0.43, 0.060, 0.047, -0.07),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.65, 0.47, 0.066, 0.051, 0.10),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.40, 0.58, 0.058, 0.048, -0.06),
                ChamberPlan(ChamberType.FOOD_STORE, 0.25, 0.32, 0.074, 0.060, -0.13),
                ChamberPlan(ChamberType.FOOD_STORE, 0.76, 0.31, 0.070, 0.056, 0.13),
                ChamberPlan(ChamberType.MIDDEN, 0.24, 0.77, 0.055, 0.045, -0.10),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.75, 0.82, 0.055, 0.046, 0.08),
                ChamberPlan(ChamberType.FOOD_STORE, 0.52, 0.88, 0.058, 0.045, 0.02),
            ),
            connectors = listOf(
                Connector(1, 2, 0.03), Connector(2, 3, 0.03), Connector(0, 3, -0.04),
                Connector(4, 1, 0.05), Connector(5, 2, -0.05), Connector(6, 0, 0.05),
                Connector(7, 0, -0.05),
            ),
        )
        // Camponotus ligniperda — Marangoz Koyağı: sığ, iki yana uzanan uzun yatay galeriler.
        SpeciesId.CAMPONOTUS_LIGNIPERDA -> NestPlan(
            shaftFraction = 0.55,
            chambers = listOf(
                ChamberPlan(ChamberType.QUEEN_CHAMBER, 0.64, 0.58, 0.075, 0.084, 0.10),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.39, 0.46, 0.056, 0.045, -0.10),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.21, 0.55, 0.060, 0.050, -0.15),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.84, 0.45, 0.060, 0.049, 0.15),
                ChamberPlan(ChamberType.FOOD_STORE, 0.86, 0.72, 0.064, 0.050, 0.11),
                ChamberPlan(ChamberType.MIDDEN, 0.15, 0.76, 0.055, 0.045, -0.08),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.53, 0.82, 0.056, 0.045, 0.02),
                ChamberPlan(ChamberType.FOOD_STORE, 0.31, 0.84, 0.052, 0.044, -0.04),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.70, 0.36, 0.048, 0.040, 0.08),
            ),
            connectors = listOf(
                Connector(1, 2, 0.05), Connector(0, 3, 0.03), Connector(0, 4, 0.03),
                Connector(6, 5, 0.03), Connector(7, 1, 0.04), Connector(3, 8, -0.04),
                Connector(0, 6, -0.04),
            ),
        )
        // Formica rufa — Kızıl Tepe: geniş merkez, çevresinde simetrik kardeş kuluçka odaları.
        SpeciesId.FORMICA_RUFA -> NestPlan(
            shaftFraction = 0.76,
            chambers = listOf(
                ChamberPlan(ChamberType.QUEEN_CHAMBER, 0.50, 0.60, 0.094, 0.075, 0.0),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.30, 0.44, 0.066, 0.054, -0.10),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.70, 0.42, 0.062, 0.052, 0.10),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.32, 0.73, 0.069, 0.055, -0.10),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.68, 0.75, 0.064, 0.052, 0.10),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.83, 0.60, 0.058, 0.052, 0.10),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.17, 0.60, 0.055, 0.050, -0.10),
                ChamberPlan(ChamberType.FOOD_STORE, 0.25, 0.29, 0.065, 0.050, -0.13),
                ChamberPlan(ChamberType.FOOD_STORE, 0.75, 0.28, 0.060, 0.047, 0.13),
                ChamberPlan(ChamberType.MIDDEN, 0.51, 0.85, 0.055, 0.043, 0.05),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.50, 0.27, 0.058, 0.045, -0.02),
            ),
            connectors = listOf(
                Connector(1, 7, 0.04), Connector(2, 8, -0.04), Connector(1, 6, 0.05),
                Connector(2, 5, -0.05), Connector(3, 0, 0.06), Connector(4, 0, -0.06),
                Connector(5, 4, -0.04), Connector(6, 3, 0.04), Connector(9, 0, 0.02),
                Connector(1, 10, -0.04), Connector(2, 10, 0.04),
            ),
        )
        // Lasius niger — Gece Bahçesi: küçük, sığ, yelpaze biçimli kompakt ağ.
        SpeciesId.LASIUS_NIGER -> NestPlan(
            shaftFraction = 0.51,
            chambers = listOf(
                ChamberPlan(ChamberType.QUEEN_CHAMBER, 0.50, 0.55, 0.066, 0.060, 0.0),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.33, 0.42, 0.054, 0.044, -0.08),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.67, 0.42, 0.056, 0.045, 0.09),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.31, 0.66, 0.050, 0.044, -0.09),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.69, 0.66, 0.052, 0.045, 0.09),
                ChamberPlan(ChamberType.FOOD_STORE, 0.18, 0.55, 0.060, 0.048, -0.13),
                ChamberPlan(ChamberType.FOOD_STORE, 0.82, 0.55, 0.055, 0.045, 0.13),
                ChamberPlan(ChamberType.MIDDEN, 0.50, 0.77, 0.050, 0.040, 0.02),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.50, 0.34, 0.047, 0.040, 0.0),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.50, 0.86, 0.047, 0.039, -0.02),
            ),
            connectors = listOf(
                Connector(1, 8, 0.04), Connector(2, 8, -0.04), Connector(1, 5, 0.05),
                Connector(2, 6, -0.05), Connector(3, 5, 0.04), Connector(4, 6, -0.04),
                Connector(3, 0, 0.05), Connector(4, 0, -0.05), Connector(7, 0, 0.03),
                Connector(8, 0, -0.03), Connector(9, 7, 0.02),
            ),
        )
        // Pheidole pallidula — Asker Koyağı: üç kollu satellit ağ, büyük kraliçe odası çevresinde.
        SpeciesId.PHEIDOLE_PALLIDULA -> NestPlan(
            shaftFraction = 0.87,
            chambers = listOf(
                ChamberPlan(ChamberType.QUEEN_CHAMBER, 0.50, 0.74, 0.075, 0.062, 0.0),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.30, 0.48, 0.052, 0.044, -0.16),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.20, 0.69, 0.050, 0.045, -0.15),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.31, 0.85, 0.050, 0.042, -0.09),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.72, 0.36, 0.050, 0.043, 0.16),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.82, 0.49, 0.052, 0.045, 0.15),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.80, 0.66, 0.050, 0.044, 0.11),
                ChamberPlan(ChamberType.FOOD_STORE, 0.68, 0.84, 0.060, 0.048, 0.08),
                ChamberPlan(ChamberType.FOOD_STORE, 0.42, 0.39, 0.046, 0.039, -0.05),
                ChamberPlan(ChamberType.MIDDEN, 0.15, 0.83, 0.045, 0.038, -0.10),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.61, 0.93, 0.046, 0.038, 0.03),
            ),
            connectors = listOf(
                Connector(1, 2, 0.06), Connector(2, 3, 0.05), Connector(3, 0, 0.05),
                Connector(4, 5, -0.06), Connector(5, 6, -0.05), Connector(6, 7, -0.04),
                Connector(7, 0, -0.06), Connector(1, 8, 0.05), Connector(4, 8, -0.05),
                Connector(9, 2, 0.04), Connector(10, 7, -0.04),
            ),
        )
        // Tetramorium caespitum — Taş Labirenti: iki yanı çapraz bağlanan ızgara benzeri galeriler.
        SpeciesId.TETRAMORIUM_CAESPITUM -> NestPlan(
            shaftFraction = 0.76,
            chambers = listOf(
                ChamberPlan(ChamberType.QUEEN_CHAMBER, 0.50, 0.72, 0.070, 0.058, 0.0),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.27, 0.40, 0.052, 0.043, -0.10),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.73, 0.40, 0.052, 0.043, 0.10),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.27, 0.49, 0.055, 0.045, -0.11),
                ChamberPlan(ChamberType.LARVA_CHAMBER, 0.73, 0.49, 0.055, 0.045, 0.11),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.27, 0.64, 0.050, 0.043, -0.09),
                ChamberPlan(ChamberType.PUPA_CHAMBER, 0.73, 0.64, 0.050, 0.043, 0.09),
                ChamberPlan(ChamberType.FOOD_STORE, 0.22, 0.25, 0.058, 0.047, -0.12),
                ChamberPlan(ChamberType.FOOD_STORE, 0.78, 0.25, 0.058, 0.047, 0.12),
                ChamberPlan(ChamberType.MIDDEN, 0.25, 0.86, 0.050, 0.042, -0.09),
                ChamberPlan(ChamberType.EGG_CHAMBER, 0.75, 0.86, 0.047, 0.040, 0.09),
                ChamberPlan(ChamberType.FOOD_STORE, 0.50, 0.31, 0.055, 0.045, -0.02),
            ),
            connectors = listOf(
                Connector(1, 3, 0.04), Connector(3, 5, 0.04), Connector(5, 0, 0.04),
                Connector(2, 4, -0.04), Connector(4, 6, -0.04), Connector(6, 0, -0.04),
                Connector(1, 2, 0.05), Connector(3, 4, 0.04), Connector(5, 6, 0.04),
                Connector(7, 1, 0.03), Connector(8, 2, -0.03), Connector(9, 5, 0.03),
                Connector(10, 6, -0.03), Connector(11, 1, -0.04), Connector(11, 2, 0.04),
            ),
        )
    }
}
