package com.formicarium.domain.model

/** Altı gerçek karınca türü. Kimlikler kararlıdır ve kalıcı veride kullanılır. */
enum class SpeciesId {
    MESSOR_BARBARUS,
    CAMPONOTUS_LIGNIPERDA,
    FORMICA_RUFA,
    LASIUS_NIGER,
    PHEIDOLE_PALLIDULA,
    TETRAMORIUM_CAESPITUM,
}

/** Baskın beslenme sınıfı. Karışık beslenen türlerde ayrıntı [SpeciesProfile.diet] ile birlikte okunmalıdır. */
enum class DietType { GRANIVORE, CARNIVORE, OMNIVORE, HONEYDEW, FUNGUS }

enum class ForagingStrategy { SOLO, TRAIL, GROUP_RAID }

enum class Season { SPRING, SUMMER, AUTUMN, WINTER }

/** İşçi sınıfları. "Worker" burada forager, depocu ve kazıcı görevlerini kapsayan genel işçidir. */
enum class AntRole { QUEEN, WORKER, SOLDIER, SCOUT, NURSE }

enum class AntTask {
    QUEEN,
    NURSING,
    FORAGING,
    SCAVENGING,
    EXCAVATING,
    STORING,
    PATROLLING,
    DEFENDING,
    MIDDEN,
    SCOUTING,
    IDLE,
}

enum class BroodStage { EGG, LARVA, PUPA }

/** Yuva kesitindeki hücre türleri. ROCK kazılmamış topraktır. */
enum class ChamberType {
    ROCK,
    TUNNEL,
    ENTRANCE,
    QUEEN_CHAMBER,
    EGG_CHAMBER,
    LARVA_CHAMBER,
    PUPA_CHAMBER,
    FOOD_STORE,
    MIDDEN,
    FUNGUS_GARDEN,
}

/** Besin stokları "işçi-günü eşdeğeri" (WDE) birimindedir: 1.0 WDE, bir işçinin bir günlük enerji ihtiyacıdır. */
enum class FoodKind { HONEYDEW, PREY, SEEDS, FUNGUS }

enum class Weather { CLEAR, CLOUDY, RAIN, HEATWAVE, COLD_SNAP, SNOW, DROUGHT }

enum class InfectionType { NONE, FUNGAL, MITE }

enum class EventType {
    COLONY_FOUNDED,
    QUEEN_DIED,
    COLONY_COLLAPSED,
    ORPHAN_DECLINE,
    BATTLE,
    WAR_STARTED,
    WAR_ENDED,
    QUEEN_DUEL,
    DISEASE_OUTBREAK,
    DISEASE_RECOVERED,
    NUPTIAL_FLIGHT,
    EXCAVATION,
    STARVATION,
    BROOD_EMERGED,
    RESOURCE_DEPLETED,
    DAY_MILESTONE,
    /** v1.3: iki koloninin sınır devriyeleri ilk kez karşılaştı. */
    FIRST_CONTACT,
    /** v1.3: savaşa dönüşmeyen küçük devriye sürtüşmesi. */
    BORDER_SKIRMISH,
    /** v1.3: savaşın ardından ilan edilen geçici ateşkes. */
    TRUCE_SIGNED,
    /** v2.0: hava rejimi değişti (ayrı hava RNG akışından). */
    WEATHER_CHANGED,
    DIAPAUSE_ENTERED,
    DIAPAUSE_EXITED,
    /** v2.0: Lasius/Formica yaprak biti çiftliği kurdu. */
    APHID_FARM_ESTABLISHED,
    /** v2.0: bir alate kraliçe oldu. */
    SUCCESSION_QUEEN,
    /** v2.0: bir yem yaması bozuldu. */
    FOOD_SPOILED,
}

/** v2.0 — zaman çizelgesi filtreleri için olay kategorileri. SimEvent'ten türetilir, ayrıca saklanmaz. */
enum class EventCategory {
    WEATHER, DIAPAUSE, NUPTIAL_FLIGHT, APHID, SUCCESSION,
    BORDER, WAR, TRUCE, QUEEN, COLONY, FOOD, DISEASE, OTHER,
}

val EventType.category: EventCategory
    get() = when (this) {
        EventType.WEATHER_CHANGED -> EventCategory.WEATHER
        EventType.DIAPAUSE_ENTERED, EventType.DIAPAUSE_EXITED -> EventCategory.DIAPAUSE
        EventType.NUPTIAL_FLIGHT -> EventCategory.NUPTIAL_FLIGHT
        EventType.APHID_FARM_ESTABLISHED -> EventCategory.APHID
        EventType.SUCCESSION_QUEEN -> EventCategory.SUCCESSION
        EventType.FIRST_CONTACT, EventType.BORDER_SKIRMISH -> EventCategory.BORDER
        EventType.BATTLE, EventType.WAR_STARTED, EventType.WAR_ENDED, EventType.QUEEN_DUEL -> EventCategory.WAR
        EventType.TRUCE_SIGNED -> EventCategory.TRUCE
        EventType.QUEEN_DIED -> EventCategory.QUEEN
        EventType.COLONY_FOUNDED, EventType.COLONY_COLLAPSED, EventType.ORPHAN_DECLINE,
        EventType.EXCAVATION, EventType.BROOD_EMERGED, EventType.DAY_MILESTONE -> EventCategory.COLONY
        EventType.STARVATION, EventType.RESOURCE_DEPLETED, EventType.FOOD_SPOILED -> EventCategory.FOOD
        EventType.DISEASE_OUTBREAK, EventType.DISEASE_RECOVERED -> EventCategory.DISEASE
        else -> EventCategory.OTHER
    }

enum class EventImportance { INFO, NOTABLE, CRITICAL }

enum class ColonyStatus { ACTIVE, ORPHANED, COLLAPSED }

/** Simülasyona dışarıdan uygulanabilen gözlem hızı çarpanları. 60x = 1 sn'de 1 sim dakikası, 3600x = 1 sn'de 1 sim saati. */
enum class ObservationRate(val multiplier: Long, val label: String) {
    REAL_TIME(1, "1x"),
    ACCELERATED(60, "60x"),
    TIME_LAPSE(3600, "3600x"),
}

/**
 * Kapalı aralık. Tür verisindeki "şu kadar ile şu kadar arası" ifadelerini taşır;
 * tek bir sihirli sayıya indirgemek yerine simülasyon başlangıcında tohumlu RNG ile örneklenir.
 */
data class DoubleRange(val min: Double, val max: Double) {
    init {
        require(min.isFinite() && max.isFinite()) { "Aralık sonlu olmalıdır" }
        require(min <= max) { "Aralığın alt sınırı üst sınırdan büyük olamaz: $min > $max" }
    }

    val midpoint: Double get() = (min + max) / 2.0
    fun at(fraction: Double): Double = min + (max - min) * fraction.coerceIn(0.0, 1.0)
    fun contains(value: Double): Boolean = value in min..max
    fun intersect(other: DoubleRange): DoubleRange? {
        val lo = maxOf(min, other.min)
        val hi = minOf(max, other.max)
        return if (lo <= hi) DoubleRange(lo, hi) else null
    }
}

data class GridPoint(val x: Int, val y: Int)

data class FieldPoint(val x: Int, val y: Int)

/** Odanın 2B yuvadaki elips geometrisi ve türü. */
data class Chamber(
    val type: ChamberType,
    val center: GridPoint,
    val radiusX: Int,
    val radiusY: Int,
)

/** Bir karıncanın taşıdığı yük. Miktar, işçi-günü eşdeğeri (WDE) cinsindendir. */
data class FoodLoad(val kind: FoodKind, val amountWde: Double)

/** Yumurta, larva ve pupa evrelerinin toplam gelişim süresi içindeki oranları. Toplam 1.0 olmalıdır. */
data class StageShares(val egg: Double, val larva: Double, val pupa: Double) {
    init {
        require(egg > 0 && larva > 0 && pupa > 0) { "Evre payları pozitif olmalıdır" }
        require(kotlin.math.abs(egg + larva + pupa - 1.0) < 1e-9) { "Evre payları toplamı 1.0 olmalıdır" }
    }
}
