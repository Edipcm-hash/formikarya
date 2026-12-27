package com.formicarium.snapshot

import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.EventImportance
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.InfectionType
import com.formicarium.domain.model.RivalryPhase
import com.formicarium.domain.model.Season
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.Weather
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.ColonyBiology

/**
 * Formikarya 2.0 — UI ve render katmanının gördüğü değişmez dünya fotoğrafı.
 *
 * Motor tarafındaki `WorldState` bilinçli olarak mutable kalır; UI asla onu doğrudan okumaz.
 * Her alan ilkel/küçük değişmez veri sınıflarıdır; frame oluşturulduktan sonra motor devam etse
 * bile bu nesne değişmez. Yeni alanlar eklendikçe bu sınıf büyür; eski ekranlar geçiş döneminde
 * buradan beslenir.
 */
data class WorldFrame(
    val tick: Long,
    val seed: Long,
    val environment: EnvironmentFrame,
    val colonies: List<ColonyFrame>,
    val foods: List<FoodFrame>,
    val relations: List<RelationFrame>,
    val events: List<EventFrame>,
    val fieldWidth: Int = 60,
    val fieldHeight: Int = 40,
) {
    companion object {
        val EMPTY = WorldFrame(
            tick = 0L,
            seed = 0L,
            environment = EnvironmentFrame(
                dayOfYear = 0, year = 1, hourOfDay = 0, season = Season.SPRING,
                weather = Weather.CLEAR, airTemperatureC = 0.0, deepSoilTemperatureC = 0.0,
                humidityPercent = 0.0, rainfallMm = 0.0, daylightHours = 0.0,
            ),
            colonies = emptyList(), foods = emptyList(), relations = emptyList(), events = emptyList(),
            fieldWidth = 60, fieldHeight = 40,
        )
    }
}

/** Gökyüzü, toprak ve gün saatine dair UI'ın ihtiyaç duyduğu değişmez kare. */
data class EnvironmentFrame(
    val dayOfYear: Int,
    val year: Int,
    val hourOfDay: Int,
    val season: Season,
    val weather: Weather,
    val airTemperatureC: Double,
    val deepSoilTemperatureC: Double,
    val humidityPercent: Double,
    val rainfallMm: Double,
    val daylightHours: Double,
)

data class ColonyFrame(
    val id: Long,
    val species: SpeciesId,
    val entranceX: Int,
    val entranceY: Int,
    val adults: Int,
    val brood: Int,
    val foodTotalWde: Double,
    val morale: Double,
    val health: Double,
    val stress: Double,
    val territoryShare: Double,
    val alive: Boolean,
    val foundedTick: Long,
    /** v2.0: Saha ana ekranının kart ve okuma-yüzü için önceden hesaplanmış değişmez alanlar. */
    val queens: Int = 0,
    val maturePopulationTarget: Int = 1,
    val energyDemandPerDay: Double = 0.0,
    val hasInfection: Boolean = false,
)

data class FoodFrame(
    val id: Long,
    val kind: FoodKind,
    val x: Int,
    val y: Int,
    val amountWde: Double,
    val capacityWde: Double,
    val regenerationPerDay: Double,
)

/**
 * İlişki, her iki yöndeki Rivalry'nin ortak özeti ve yön başına farklı olabilecek sayaçlarla
 * değişmez biçimde taşınır. A ve B kimlikleri artan sıradadır.
 */
data class RelationFrame(
    val aId: Long,
    val bId: Long,
    val phase: RivalryPhase,
    val hostility: Double,
    val skirmishesA: Int,
    val skirmishesB: Int,
    val battlesA: Int,
    val battlesB: Int,
    val activeWar: Boolean,
    val truceDaysRemaining: Int,
    val lastContactTick: Long,
    val firstContactTick: Long,
    val foodStolenByA: Double,
    val foodStolenByB: Double,
)

data class EventFrame(
    val id: Long,
    val tick: Long,
    val type: EventType,
    val importance: EventImportance,
    val colonyId: Long?,
    val otherColonyId: Long?,
    val data: Map<String, String>,
)

/** Mutable motordan değişmez UI frame'ine tek yönlü projeksiyon. Deterministik, yan etkisiz. */
object FrameProjector {
    fun capture(world: WorldState): WorldFrame {
        val env = world.environment
        val relations = buildList {
            for (i in world.colonies.indices) {
                for (j in i + 1 until world.colonies.size) {
                    val a = world.colonies[i]
                    val b = world.colonies[j]
                    val ra = a.rivals[b.id] ?: continue
                    val rb = b.rivals[a.id] ?: continue
                    add(
                        RelationFrame(
                            aId = a.id, bId = b.id,
                            phase = ra.phaseAt(world.tick),
                            hostility = maxOf(ra.hostility, rb.hostility),
                            skirmishesA = ra.skirmishes, skirmishesB = rb.skirmishes,
                            battlesA = ra.battles, battlesB = rb.battles,
                            activeWar = ra.activeWar || rb.activeWar,
                            truceDaysRemaining = maxOf(ra.truceDaysRemaining(world.tick), rb.truceDaysRemaining(world.tick)),
                            lastContactTick = maxOf(ra.lastContactTick, rb.lastContactTick),
                            firstContactTick = maxOf(ra.firstContactTick, rb.firstContactTick),
                            foodStolenByA = ra.foodStolenWde, foodStolenByB = rb.foodStolenWde,
                        ),
                    )
                }
            }
        }
        return WorldFrame(
            tick = world.tick,
            seed = world.seed,
            environment = EnvironmentFrame(
                dayOfYear = env.dayOfYear, year = env.year, hourOfDay = env.hourOfDay,
                season = env.season, weather = env.weather,
                airTemperatureC = env.airTemperatureC, deepSoilTemperatureC = env.deepSoilTemperatureC,
                humidityPercent = env.humidityPercent, rainfallMm = env.rainfallMm,
                daylightHours = env.daylightHours,
            ),
            colonies = world.colonies.map { it.toFrame() },
            foods = world.ground.patches.map {
                FoodFrame(it.id, it.kind, it.position.x, it.position.y, it.amountWde, it.capacityWde, it.regenerationPerDay)
            },
            relations = relations,
            events = world.events.takeLast(EVENT_FRAME_LIMIT).map {
                EventFrame(it.id, it.tick, it.type, it.importance, it.colonyId, it.otherColonyId, it.data.toMap())
            },
            fieldWidth = world.config.fieldWidth,
            fieldHeight = world.config.fieldHeight,
        )
    }

    private fun Colony.toFrame(): ColonyFrame {
        return ColonyFrame(
            id = id, species = profile.id,
            entranceX = entrance.x, entranceY = entrance.y,
            adults = counts.adults, brood = broodCount,
            foodTotalWde = food.total(),
            morale = morale, health = health, stress = stress,
            territoryShare = territoryShare, alive = alive, foundedTick = foundedTick,
            queens = counts.queens,
            maturePopulationTarget = traits.maturePopulationTarget,
            energyDemandPerDay = ColonyBiology.energyDemandPerDay(this),
            hasInfection = infection.type != InfectionType.NONE,
        )
    }

    private const val EVENT_FRAME_LIMIT = 120
}
