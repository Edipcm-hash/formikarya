package com.formicarium.domain.model

import kotlin.math.floor
import kotlin.math.max

/**
 * Dış ortamdaki bir besin yaması. Miktarlar WDE'dir; [regenerationPerDay] yalnızca uygun mevsim
 * ve hava koşullarında günlük olarak eklenir.
 */
data class FoodPatch(
    val id: Long,
    val kind: FoodKind,
    val position: FieldPoint,
    var amountWde: Double,
    val capacityWde: Double,
    val regenerationPerDay: Double,
    /** v2.0: bozulma anı; eski kayıtlardan gelen yamalarda Long.MAX_VALUE. */
    var expiresAtTick: Long = Long.MAX_VALUE,
)

/**
 * v2.0 — dünya seviyesinde bir yaprak biti çiftliği. Sahiplik bir koloniye aittir; emek soyut
 * sayımla tutulur, tüm işçilerin kimlik listesi tutulmaz. Yalnız Lasius/Formica kurar.
 */
data class AphidPatch(
    val id: Long,
    var x: Float,
    var y: Float,
    var ownerColonyId: Long,
    var honeydewPerTick: Float,
    var guardWorkerCount: Int = 0,
    val foundedTick: Long = 0L,
)

/** v2.0 — yem tazeliği politikaları. Kuraklıkta bal özü daha çabuk bozulur. */
object FoodSpoilage {
    fun ttlTicks(kind: FoodKind, weather: Weather): Long = when (kind) {
        FoodKind.HONEYDEW -> if (weather == Weather.DROUGHT) 1008L else 1440L
        FoodKind.PREY -> 480L
        FoodKind.SEEDS -> 4800L
        FoodKind.FUNGUS -> 2400L
    }

    fun expiresAt(kind: FoodKind, weather: Weather, nowTick: Long): Long =
        if (nowTick > Long.MAX_VALUE - ttlTicks(kind, weather)) Long.MAX_VALUE
        else nowTick + ttlTicks(kind, weather)
}

/**
 * v1.4: gözlemcinin canlı dünyada bıraktığı küçük bir besin. Arayıcı iş parçacığından
 * güvenle kuyruğa girer; motor bir sonraki tick'te bunu gerçek [FoodPatch]'e dönüştürür.
 */
data class FoodOffering(
    val kind: FoodKind,
    val x: Int,
    val y: Int,
    val amountWde: Double,
)

/**
 * Altı koloninin ortak yem alanı. Besin yamaları paylaşılır; tükenirse diğer koloniler için de biter.
 * [influence] her koloninin bölgede bıraktığı kimyasal/patrol etkisini taşır; günlük olarak
 * çürür ve bölge payı bu haritadan hesaplanır.
 */
class ForagingGround(
    val width: Int,
    val height: Int,
    val patches: MutableList<FoodPatch>,
    colonyCount: Int,
) {
    var influence: Array<FloatArray> = Array(colonyCount) { FloatArray(width * height) }
        private set
    private val dailyHarvesters: MutableList<MutableSet<Long>> = MutableList(patches.size) { mutableSetOf() }
    private val offeredFood: ArrayDeque<FoodOffering> = ArrayDeque()

    private fun index(x: Int, y: Int): Int = y * width + x
    fun inBounds(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height

    /** v2.0 göçü: eski altı kolonili kayda yeni koloniler eklenirken etki haritalarını büyütür. */
    fun ensureColonyCapacity(count: Int) {
        if (count <= influence.size) return
        val old = influence
        influence = Array(count) { index -> if (index < old.size) old[index] else FloatArray(width * height) }
    }

    fun patchById(id: Long): FoodPatch? = patches.firstOrNull { it.id == id }

    /** Arayüzden gelen besin teklifini kuyruğa alır; motor tick'inde tüketilir. */
    @Synchronized
    fun offerFood(offering: FoodOffering) {
        if (offering.amountWde > 0.0) offeredFood.addLast(offering)
    }

    /** v1.4: motorun her tick başında aldığı bekleyen teklifler. */
    @Synchronized
    fun drainOfferedFood(): List<FoodOffering> {
        if (offeredFood.isEmpty()) return emptyList()
        val drained = offeredFood.toList()
        offeredFood.clear()
        return drained
    }

    /** Yeni bir yamayı (örn. gözlemcinin bıraktığı besin) güvenli biçimde ekler. */
    @Synchronized
    fun addPatch(patch: FoodPatch) {
        patches.add(patch)
        dailyHarvesters.add(mutableSetOf())
    }

    /** v2.0: bozulup tükenen bir yamayı hasatçı defteriyle birlikte güvenle kaldırır. */
    @Synchronized
    fun removePatch(patchId: Long): Boolean {
        val index = patches.indexOfFirst { it.id == patchId }
        if (index < 0) return false
        patches.removeAt(index)
        if (index in dailyHarvesters.indices) dailyHarvesters.removeAt(index)
        return true
    }

    fun depositInfluence(colonyIndex: Int, path: List<FieldPoint>, strength: Float) {
        val grid = influence[colonyIndex]
        for (p in path) {
            if (!inBounds(p.x, p.y)) continue
            val i = index(p.x, p.y)
            grid[i] = (grid[i] + strength).coerceAtMost(100f)
        }
    }

    fun registerHarvest(patchIndex: Int, colonyId: Long) {
        if (patchIndex in dailyHarvesters.indices) dailyHarvesters[patchIndex].add(colonyId)
    }

    /** Aynı yamadan aynı gün beslenen koloni çiftlerini döndürür. */
    fun dailySharedPatches(): List<Triple<Long, Long, Long>> {
        val result = mutableListOf<Triple<Long, Long, Long>>()
        for (i in dailyHarvesters.indices) {
            val ids = dailyHarvesters[i].sorted()
            for (a in ids.indices) {
                for (b in a + 1 until ids.size) result.add(Triple(ids[a], ids[b], patches[i].id))
            }
        }
        return result
    }

    fun clearDailyHarvesters() {
        for (set in dailyHarvesters) set.clear()
    }

    /** Günlük hasat kayıtlarının kalıcılık için salt okunur kopyaları. */
    fun snapshotHarvesters(): List<Set<Long>> = dailyHarvesters.map { it.toSet() }

    /** Kaydedilmiş günlük hasatçı kümelerini ve etki haritalarını geri yükler (kodek yardımcısı). */
    fun restoreJournalState(harvesters: List<Collection<Long>>, influenceSnapshots: List<FloatArray>) {
        require(harvesters.size == dailyHarvesters.size) { "Hasatçı küme sayısı yama sayısına eşit değil" }
        require(influenceSnapshots.size == influence.size) { "Etki haritası sayısı koloni sayısına eşit değil" }
        for (i in dailyHarvesters.indices) {
            dailyHarvesters[i].clear()
            dailyHarvesters[i].addAll(harvesters[i])
        }
        for (i in influence.indices) {
            require(influenceSnapshots[i].size == influence[i].size) { "Etki haritası boyutu uyuşmuyor" }
            influenceSnapshots[i].copyInto(influence[i])
        }
    }

    fun regeneratePatches(seasonFactor: Double, rainFactor: Double) {
        val growth = (0.25 + 0.75 * seasonFactor) * rainFactor
        for (patch in patches) {
            val regen = patch.regenerationPerDay * growth
            patch.amountWde = (patch.amountWde + regen).coerceAtMost(patch.capacityWde)
        }
    }

    /** Günlük buharlaşma. Etki haritası 0.99 ile çürür; sıfıra çok yakın değerler temizlenir. */
    fun decayInfluence(retention: Float = 0.992f) {
        for (grid in influence) {
            for (i in grid.indices) {
                val v = grid[i] * retention
                grid[i] = if (v < 0.002f) 0f else v
            }
        }
    }

    /**
     * Her koloninin etki haritasındaki en yüksek değeri kendi indeksine yazdığı hücrelerin,
     * etkisi eşiğin üzerindeki hücrelere oranı. Sonuçlar sırasıyla koloni indekslerine karşılık gelir.
     */
    fun territoryShares(threshold: Float = 0.05f): DoubleArray {
        val owners = IntArray(width * height) { -1 }
        for (c in influence.indices) {
            val grid = influence[c]
            for (i in grid.indices) {
                if (grid[i] < threshold) continue
                val current = owners[i]
                if (current == -1 || grid[i] > influence[current][i]) owners[i] = c
            }
        }
        val total = owners.count { it != -1 }
        val result = DoubleArray(influence.size)
        if (total == 0) return result
        for (owner in owners) if (owner >= 0) result[owner] += 1.0 / total
        return result
    }
}

/** İki koloni arasındaki ilişkinin gözlemlenebilir evresi. */
enum class RivalryPhase { PEACE, TENSION, SKIRMISH, WAR, TRUCE }

/**
 * Bir koloninin komşusuna karşı tutumu. [hostility] 0..1 arasındadır. v1.3'te eklenen
 * alanlar sınır sürtüşmeleri, ateşkes ve ilk temas gibi barış zamanı etkileşimlerini taşır.
 */
data class Rivalry(
    var hostility: Double = 0.0,
    var battles: Int = 0,
    var lastBattleTick: Long = -100_000,
    var activeWar: Boolean = false,
    /** Aktif savaş dışındaki küçük devriye çatışmaları. */
    var skirmishes: Int = 0,
    var lastSkirmishTick: Long = -100_000,
    /** Bu tick'e kadar iki taraf da birbirine saldırmaz; gerilim daha hızlı yatışır. */
    var truceUntilTick: Long = -100_000,
    var lastContactTick: Long = -100_000,
    /** İlk temasın tick'i; -1 = henüz karşılaşmadılar. */
    var firstContactTick: Long = -1,
    /** Bu koloninin karşı taraftan yağmaladığı toplam besin (WDE). */
    var foodStolenWde: Double = 0.0,
) {
    fun phaseAt(tick: Long): RivalryPhase = when {
        activeWar -> RivalryPhase.WAR
        tick < truceUntilTick -> RivalryPhase.TRUCE
        hostility >= SKIRMISH_THRESHOLD -> RivalryPhase.SKIRMISH
        hostility >= TENSION_THRESHOLD -> RivalryPhase.TENSION
        else -> RivalryPhase.PEACE
    }

    fun truceDaysRemaining(tick: Long): Int {
        if (tick >= truceUntilTick) return 0
        return ((truceUntilTick - tick + SimulationTiming.TICKS_PER_DAY - 1) / SimulationTiming.TICKS_PER_DAY).toInt()
    }

    companion object {
        const val TENSION_THRESHOLD = 0.08
        const val SKIRMISH_THRESHOLD = 0.24
        const val TRUCE_MIN_DAYS = 4
        const val TRUCE_MAX_DAYS = 9
    }
}
