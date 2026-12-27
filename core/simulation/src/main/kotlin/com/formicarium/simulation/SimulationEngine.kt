package com.formicarium.simulation

import com.formicarium.domain.model.Ant
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.BroodCohort
import com.formicarium.domain.model.BroodStage
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.ColonyStatus
import com.formicarium.domain.model.DietType
import com.formicarium.domain.model.EventImportance
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodOffering
import com.formicarium.domain.model.FoodPatch
import com.formicarium.domain.model.FoodSpoilage
import com.formicarium.domain.model.AphidPatch
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.Rivalry
import com.formicarium.domain.model.Season
import com.formicarium.domain.model.SimulationTiming
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.Weather
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.BattleStats
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.rules.ColonyBiology
import com.formicarium.domain.rules.CombatRules
import com.formicarium.domain.rules.DiseaseRules
import com.formicarium.domain.rules.EnvironmentRules
import com.formicarium.domain.rules.ForagingRules
import com.formicarium.domain.species.SpeciesCatalog
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max

/**
 * Saf Kotlin simülasyon motoru. Android, Room veya UI sınıflarına bağımlı değildir.
 *
 * `step` bir kez çağrıldığında 3 sim dakikalık sabit bir tick ilerletir. `advance` ise istenen
 * sayıda tick'i gerçek bir döngüde işler; çevrimdışı yakalama (batch catch-up) aynı yolu kullanır.
 * Motorun tek rastgelelik kaynağı [SimulationState.rngState] ile taşınan SplitMix64'tür.
 */
class SimulationEngine {
    fun advance(state: SimulationState, ticks: Long): SimulationState {
        require(ticks >= 0) { "Tick sayısı negatif olamaz" }
        var current = state
        var remaining = ticks
        while (remaining > 0) {
            current = step(current)
            remaining--
        }
        return current
    }

    /**
     * Tek bir sabit tick ilerletir. `lastDayIndex` bir gün değiştiğinde günlük işlemler
     * (üreme, ölüm, hastalık, savaş, göç) yalnızca bir kez çalışır.
     */
    fun step(state: SimulationState): SimulationState {
        val world = state.world
        val rng = SplitMix64(state.rngState)
        applyOfferedFood(world)
        world.tick += 1
        val calendar = CalendarRules.at(world.tick)
        val newDay = calendar.dayIndex != world.lastDayIndex
        if (newDay) {
            EnvironmentRules.startDay(world.environment, calendar, rng)
            world.lastDayIndex = calendar.dayIndex
            world.lastSimYear = calendar.year
            for (colony in world.colonies) if (colony.alive) flushDailyEggs(world, colony)
        } else {
            EnvironmentRules.applyHour(world.environment, calendar)
        }
        WeatherEngine.advance(world.environment, world.tick, world.seed, calendar)?.let { change ->
            emit(
                world, EventType.WEATHER_CHANGED, EventImportance.INFO,
                data = mapOf("from" to change.from.name, "to" to change.to.name),
            )
        }

        for (colony in world.colonies) {
            if (colony.alive) tickColony(world, colony, calendar, rng)
        }
        // v2.0 — yaprak biti çiftliklerinden sürekli bal özü akışı (işçi nöbetçiyse).
        for (aphid in world.aphidPatches) {
            if (aphid.guardWorkerCount > 0 && aphid.honeydewPerTick > 0f) {
                val owner = world.colony(aphid.ownerColonyId) ?: continue
                if (owner.alive) owner.food.add(FoodKind.HONEYDEW, aphid.honeydewPerTick.toDouble())
            }
        }
        if (newDay) dailyWorld(world, calendar, rng)
        return SimulationState(world, rng.state, state.carrySimSeconds)
    }

    /**
     * v1.4 — gözlemcinin canlı dünyada dokunarak bıraktığı besinleri gerçek yamalara çevirir.
     * Teklife güvenle kuyruktan alınır; miktar sınırlıdır, yenilenmesi yoktur. Toplayıcılar
     * diğer yamalarda olduğu gibi bunu da gerçek `forageTick` seçimiyle bulur.
     */
    private fun applyOfferedFood(world: WorldState) {
        val ground = world.ground
        val day = CalendarRules.at(world.tick).dayIndex
        if (world.offeringsDayIndex != day) {
            world.offeringsDayIndex = day
            world.offeringsToday = 0
        }
        for (offering in ground.drainOfferedFood()) {
            if (world.offeringsToday >= MAX_OFFERINGS_PER_DAY) break
            world.offeringsToday += 1
            val amount = offering.amountWde.coerceIn(1.0, 5000.0)
            ground.addPatch(
                FoodPatch(
                    id = world.newId(),
                    kind = offering.kind,
                    position = FieldPoint(
                        offering.x.coerceIn(0, ground.width - 1),
                        offering.y.coerceIn(0, ground.height - 1),
                    ),
                    amountWde = amount,
                    capacityWde = amount,
                    regenerationPerDay = 0.0,
                    expiresAtTick = FoodSpoilage.expiresAt(offering.kind, world.environment.weather, world.tick),
                ),
            )
        }
    }

    // ---------------------------------------------------------------------
    // v2.0 — ekosistem mekanikleri (diapause, veraset, nuptial, aphid, bozulma)
    // ---------------------------------------------------------------------

    /**
     * Diapause: türün faaliyet tabanının 6 °C altındaki günlük ortalama sıcaklık 240 tick
     * sürerse girer; taban + 2 °C üstünde çıkar. Arada kalan bant histerezistir.
     */
    private fun updateDiapause(world: WorldState, colony: Colony, calendar: com.formicarium.domain.rules.SimCalendar) {
        if (!colony.alive) return
        val profile = colony.profile
        if (!profile.diapauseRequired) return
        val threshold = profile.temperatureRangeC.min - 6.0
        val mean = world.environment.dailyMeanTemperatureC
        when {
            mean < threshold -> {
                if (!colony.isInDiapause) {
                    colony.diapauseCounter += 1
                    if (colony.diapauseCounter >= DIAPAUSE_REQUIRED_TICKS) {
                        colony.isInDiapause = true
                        colony.diapauseEnteredTick = world.tick
                        colony.pendingEggs = 0.0
                        emit(world, EventType.DIAPAUSE_ENTERED, EventImportance.NOTABLE, colony.id)
                    }
                }
            }
            mean > threshold + 2.0 -> {
                if (colony.isInDiapause) {
                    colony.isInDiapause = false
                    colony.diapauseCounter = 0
                    colony.diapauseEnteredTick = -1L
                    releaseDiapauseTruce(world, colony)
                    emit(world, EventType.DIAPAUSE_EXITED, EventImportance.NOTABLE, colony.id)
                } else {
                    colony.diapauseCounter = 0
                }
            }
            // min..min+2 arasında: ne giriş ne çıkış; mevcut durum ve sayaç korunur.
        }
        if (colony.isInDiapause) enforceDiapauseTruce(world, colony)
    }

    private fun enforceDiapauseTruce(world: WorldState, colony: Colony) {
        val days = 180L
        for ((otherId, r) in colony.rivals) {
            val other = world.colony(otherId) ?: continue
            val ro = other.rivals[colony.id] ?: continue
            if (r.activeWar || ro.activeWar) {
                r.activeWar = false
                ro.activeWar = false
                val until = world.tick + days * SimulationTiming.TICKS_PER_DAY
                r.truceUntilTick = maxOf(r.truceUntilTick, until)
                ro.truceUntilTick = maxOf(ro.truceUntilTick, until)
                r.lastContactTick = world.tick
                ro.lastContactTick = world.tick
                emit(
                    world, EventType.WAR_ENDED, EventImportance.NOTABLE, colony.id,
                    otherColonyId = other.id, data = mapOf("reason" to "diapause"),
                )
                emit(
                    world, EventType.TRUCE_SIGNED, EventImportance.NOTABLE, colony.id,
                    otherColonyId = other.id, data = mapOf("days" to days.toString(), "reason" to "diapause"),
                )
            } else if (r.truceUntilTick - world.tick > days * SimulationTiming.TICKS_PER_DAY / 2) {
                // Diapause'ta başka bir yolla oluşan uzun ateşkesi sürdür.
                val until = world.tick + days * SimulationTiming.TICKS_PER_DAY
                r.truceUntilTick = maxOf(r.truceUntilTick, until)
                ro.truceUntilTick = maxOf(ro.truceUntilTick, until)
            }
        }
    }

    private fun releaseDiapauseTruce(world: WorldState, colony: Colony) {
        val maxReasonable = 4L * SimulationTiming.TICKS_PER_DAY
        for ((otherId, r) in colony.rivals) {
            if (r.truceUntilTick - world.tick > 30L * SimulationTiming.TICKS_PER_DAY) {
                val until = world.tick + maxReasonable
                r.truceUntilTick = until
                world.colony(otherId)?.rivals?.get(colony.id)?.truceUntilTick = until
            }
        }
    }

    /** v2.0 — kraliçe ölümünden sonra alate/kraliçe veraseti veya koloni çöküşü. */
    private fun advanceOrphanSuccession(world: WorldState, colony: Colony, rng: SplitMix64) {
        if (!colony.alive) return
        if (colony.counts.queens > 0) {
            colony.orphanedTick = null
            colony.orphanDays = 0
            colony.orphanTargetDays = 0
            colony.successionQueenReady = false
            return
        }
        val start = colony.orphanedTick ?: run {
            colony.orphanedTick = world.tick
            colony.orphanDays = 0
            0L
        }
        val elapsedDays = ((world.tick - start) / SimulationTiming.TICKS_PER_DAY).toInt()
        colony.orphanDays = elapsedDays
        if (colony.orphanTargetDays <= 0) colony.orphanTargetDays = rng.nextIntInRange(3..7)
        if (elapsedDays < colony.orphanTargetDays) return
        if (colony.alateCount > 0) {
            val queenCell = colony.nest.representativeCell(ChamberType.QUEEN_CHAMBER)
                ?: GridPoint(colony.nest.width / 2, colony.nest.height / 2)
            colony.ants.add(
                Ant(
                    id = world.newId(), colonyId = colony.id, role = AntRole.QUEEN,
                    ageDays = 0.0, energy = 0.9, task = AntTask.QUEEN, position = queenCell,
                    health = 0.9, carriedLoad = null, fieldPosition = null, representative = false,
                ),
            )
            colony.counts.add(AntRole.QUEEN, 1)
            colony.alateCount = (colony.alateCount - 1).coerceAtLeast(0)
            colony.orphanedTick = null
            colony.orphanDays = 0
            colony.orphanTargetDays = 0
            colony.successionQueenReady = false
            colony.morale = (colony.morale + 0.10).coerceAtMost(1.0)
            emit(
                world, EventType.SUCCESSION_QUEEN, EventImportance.NOTABLE, colony.id,
                data = mapOf("days" to elapsedDays.toString()),
            )
        } else {
            val threshold = maxOf(80, (colony.traits.maturePopulationTarget * 0.05).toInt())
            if (colony.counts.adults < threshold || elapsedDays >= ORPHAN_MAX_DAYS) {
                colony.alive = false
                colony.collapsedTick = world.tick
                colony.territoryShare = 0.0
                emit(world, EventType.COLONY_COLLAPSED, EventImportance.CRITICAL, colony.id)
            } else {
                emit(
                    world, EventType.ORPHAN_DECLINE, EventImportance.INFO, colony.id,
                    data = mapOf("days" to elapsedDays.toString(), "maxDays" to ORPHAN_MAX_DAYS.toString()),
                )
                // Yetimlik uzar; en fazla 14 güne kadar birkaç günlük yeni bir bekleme.
                colony.orphanTargetDays = minOf(ORPHAN_MAX_DAYS, elapsedDays + rng.nextIntInRange(2..4))
            }
        }
    }

    /**
     * Alate birikimi ve yağmur sonrası nuptial flight. Eski “ayın 1'i” kuralının yerine geçer;
     * aynı uçuş mevsiminde en fazla 2 uçuş yapılır.
     */
    private fun advanceAlatesAndNuptial(
        world: WorldState, colony: Colony, calendar: com.formicarium.domain.rules.SimCalendar, rng: SplitMix64,
    ) {
        val profile = colony.profile
        val flightMonths = profile.nuptialFlightMonths
        val flightMonth = calendar.month in flightMonths
        if (calendar.dayOfMonth == 1 && calendar.month == flightMonths.first) colony.nuptialFlightsThisSeason = 0
        if (!flightMonth || colony.isInDiapause || colony.counts.queens <= 0) return
        val matureEnough = colony.counts.nonQueenWorkforce >= (colony.traits.maturePopulationTarget * 0.05).toInt().coerceAtLeast(80)
        val targetAlates = (colony.counts.workers * 0.05).toInt()
        if (matureEnough && colony.nuptialFlightsThisSeason < 2 && colony.alateCount < targetAlates) {
            val add = ceil((targetAlates - colony.alateCount) / 7.0).toInt().coerceAtLeast(1)
            colony.alateCount = minOf(targetAlates, colony.alateCount + add)
        }
        val env = world.environment
        val afterRain = env.previousWeather == Weather.RAIN && env.weather == Weather.CLEAR &&
            env.surfaceHumidity > 0.75 && world.tick - env.weatherTransitionTick in 0 until 24
        val proteinReserve = colony.food.prey + colony.food.fungus
        if (afterRain && matureEnough && colony.nuptialFlightsThisSeason < 2 &&
            colony.alateCount > 0 && proteinReserve >= 40.0
        ) {
            val released = colony.alateCount
            colony.alateCount = 0
            colony.nuptialFlightsThisSeason += 1
            colony.lastNuptialFlightYear = calendar.year
            colony.stress = (colony.stress - 0.10).coerceAtLeast(0.0)
            emit(
                world, EventType.NUPTIAL_FLIGHT, EventImportance.NOTABLE, colony.id,
                data = mapOf("month" to calendar.month.toString(), "alates" to released.toString()),
            )
        }
    }

    private fun manageAphidFarms(world: WorldState, calendar: com.formicarium.domain.rules.SimCalendar, rng: SplitMix64) {
        val inSeason = calendar.month in 3..8
        val eligible = setOf(SpeciesId.LASIUS_NIGER, SpeciesId.FORMICA_RUFA)
        if (!inSeason) {
            world.aphidPatches.clear()
        } else {
            for (colony in world.colonies) {
                if (!colony.alive || colony.profile.id !in eligible || colony.isInDiapause) continue
                val owned = world.aphidPatches.count { it.ownerColonyId == colony.id }
                if (owned >= 2 || colony.counts.workers < 60) continue
                val angle = rng.nextDouble() * 2.0 * Math.PI
                val distance = rng.nextDoubleInRange(20.0, 40.0)
                val x = (colony.entrance.x + kotlin.math.cos(angle) * distance).toFloat().coerceIn(0f, (world.config.fieldWidth - 1).toFloat())
                val y = (colony.entrance.y + kotlin.math.sin(angle) * distance).toFloat().coerceIn(0f, (world.config.fieldHeight - 1).toFloat())
                val guarded = if (colony.counts.workers >= 80) 1 else 0
                world.aphidPatches.add(
                    AphidPatch(
                        id = world.newId(), x = x, y = y, ownerColonyId = colony.id,
                        honeydewPerTick = if (guarded > 0) APHID_HONEYDEW_PER_TICK else 0f,
                        guardWorkerCount = guarded, foundedTick = world.tick,
                    ),
                )
                emit(
                    world, EventType.APHID_FARM_ESTABLISHED, EventImportance.NOTABLE, colony.id,
                    data = mapOf("x" to x.toInt().toString(), "y" to y.toInt().toString()),
                )
            }
        }
        val iterator = world.aphidPatches.iterator()
        while (iterator.hasNext()) {
            val patch = iterator.next()
            val owner = world.colony(patch.ownerColonyId)
            if (owner == null || !owner.alive || owner.isInDiapause || !inSeason) {
                iterator.remove()
                continue
            }
            patch.guardWorkerCount = if (owner.counts.workers >= 50) 1 else 0
            patch.honeydewPerTick = if (patch.guardWorkerCount > 0) APHID_HONEYDEW_PER_TICK else 0f
        }
    }

    /**
     * v2.0 — yaprak biti bahçesine girişinden 20 birim içinde rakip bir yuva varsa mevcut sınır
     * sürtüşmesi mekanizması tetiklenir. Gerçek devriye bireyi konumu yerine saha girişi
     * yakınlığı kullanılan bilinçli bir model soyutlamasıdır.
     */
    private fun resolveAphidBorderConflicts(world: WorldState, rng: SplitMix64) {
        for (aphid in world.aphidPatches.toList()) {
            val owner = world.colony(aphid.ownerColonyId) ?: continue
            if (!owner.alive || owner.isInDiapause) continue
            val rival = world.colonies
                .filter { it.alive && it.id != owner.id && !it.isInDiapause }
                .map { it to hypot((it.entrance.x - aphid.x).toDouble(), (it.entrance.y - aphid.y).toDouble()) }
                .filter { it.second <= 20.0 }
                .minByOrNull { it.second }?.first ?: continue
            val ra = owner.rivalryWith(rival.id)
            val rb = rival.rivalryWith(owner.id)
            if (ra.activeWar || rb.activeWar) continue
            if (world.tick - ra.lastSkirmishTick < SKIRMISH_COOLDOWN_TICKS) continue
            if (ra.firstContactTick < 0) {
                ra.firstContactTick = world.tick
                rb.firstContactTick = world.tick
                ra.lastContactTick = world.tick
                rb.lastContactTick = world.tick
                emit(world, EventType.FIRST_CONTACT, EventImportance.INFO, owner.id, otherColonyId = rival.id)
            }
            ra.hostility = (ra.hostility + 0.030).coerceIn(0.0, 1.0)
            rb.hostility = (rb.hostility + 0.030).coerceIn(0.0, 1.0)
            resolveBorderSkirmish(world, owner, rival, rng)
        }
    }

    private fun spoilExpiredFood(world: WorldState) {
        val now = world.tick
        val expired = world.ground.patches.filter { it.expiresAtTick <= now }.toList()
        for (patch in expired) {
            if (patch.amountWde > 0.001) {
                patch.amountWde = 0.0
                emit(
                    world, EventType.FOOD_SPOILED, EventImportance.INFO,
                    data = mapOf("kind" to patch.kind.name, "patchId" to patch.id.toString()),
                )
            }
            if (patch.regenerationPerDay <= 0.0) world.ground.removePatch(patch.id)
        }
    }

    private fun refreshNaturalPatchExpiry(world: WorldState) {
        val now = world.tick
        for (patch in world.ground.patches) {
            if (patch.regenerationPerDay > 0.0 && patch.amountWde > 0.001 && patch.expiresAtTick <= now) {
                patch.expiresAtTick = FoodSpoilage.expiresAt(patch.kind, world.environment.weather, now)
            }
        }
    }

    // ---------------------------------------------------------------------
    // 3 dakikalık tick: sürekli süreçler
    // ---------------------------------------------------------------------

    private fun tickColony(world: WorldState, colony: Colony, calendar: com.formicarium.domain.rules.SimCalendar, rng: SplitMix64) {
        val dtDays = SimulationTiming.TICK_SECONDS / SimulationTiming.SECONDS_PER_DAY.toDouble()
        val calendarNow = calendar

        updateDiapause(world, colony, calendarNow)
        // Yumurtlama hedefi tick başına birikimli olarak toplanır; gün sonunda kohorta dönüşür.
        if (colony.isInDiapause) {
            colony.pendingEggs = 0.0
        } else {
            colony.pendingEggs += ColonyBiology.eggProductionTargetPerDay(colony, world.environment, calendarNow) * dtDays
            forageTick(world, colony, calendarNow, dtDays)
        }
        consumeTick(world, colony, calendarNow, dtDays)
        developBrood(world, colony, calendarNow, dtDays, rng)
        clampColonyFood(colony)
    }

    private fun clampColonyFood(colony: Colony) {
        colony.food.clampToCapacity(colony.foodCapacityWde())
    }

    private fun forageTick(
        world: WorldState,
        colony: Colony,
        calendar: com.formicarium.domain.rules.SimCalendar,
        dtDays: Double,
    ) {
        val env = world.environment
        val capacity = ColonyBiology.grossForagingCapacityPerDay(colony, env, calendar) * dtDays
        if (capacity <= 1e-7) return
        val shares = ForagingRules.dietShares(colony.profile.diet)
        val colonyIndex = world.colonies.indexOf(colony)
        for ((kind, share) in shares) {
            if (share <= 0.0) continue
            var effort = capacity * share
            var attempts = 0
            while (effort > 0.0005 && attempts < 3) {
                attempts++
                val candidate = bestPatch(world, colony, kind) ?: break
                val (patchIndex, patch) = candidate
                val before = patch.amountWde
                val harvested = minOf(effort, before)
                if (harvested <= 0.0) break
                patch.amountWde = (before - harvested).coerceAtLeast(0.0)
                colony.food.add(kind, harvested)
                colony.stats.foodCollectedWde += harvested
                colony.lastForagedPatchId = patch.id
                world.ground.registerHarvest(patchIndex, colony.id)
                val path = ForagingRules.lineCells(colony.entrance, patch.position)
                val influencePerCell = (0.15 + harvested / path.size * 0.14).toFloat()
                world.ground.depositInfluence(colonyIndex, path, influencePerCell)
                val trailPerCell = (0.25 + harvested / path.size * 0.55).toFloat()
                for (cell in path) colony.pheromones.depositTrail(cell.x, cell.y, trailPerCell)
                if (before > 0.0 && patch.amountWde <= 1e-7) {
                    emit(world, EventType.RESOURCE_DEPLETED, EventImportance.INFO, colony.id, data = mapOf("kind" to kind.name, "patchId" to patch.id.toString()))
                }
                effort -= harvested
            }
        }
    }

    private fun bestPatch(world: WorldState, colony: Colony, kind: FoodKind): Pair<Int, com.formicarium.domain.model.FoodPatch>? {
        var bestIndex = -1
        var bestPatch: com.formicarium.domain.model.FoodPatch? = null
        var bestScore = -1.0
        val entrance = colony.entrance
        for ((index, patch) in world.ground.patches.withIndex()) {
            if (patch.kind != kind || patch.amountWde <= 0.02) continue
            val distance = hypot((patch.position.x - entrance.x).toDouble(), (patch.position.y - entrance.y).toDouble())
            val trail = colony.pheromones.strongestTrailAround(patch.position.x, patch.position.y, 1).toDouble()
            // İz yoksa en yakın kaynak; güçlü iz biriktikçe aynı koloni uzaktaki kaynağı da yeğler.
            val score = (0.25 + 0.10 * trail) / (1.0 + 0.20 * distance)
            if (score > bestScore) { bestScore = score; bestIndex = index; bestPatch = patch }
        }
        return if (bestIndex >= 0 && bestPatch != null) bestIndex to bestPatch else null
    }

    private fun consumeTick(
        world: WorldState,
        colony: Colony,
        calendar: com.formicarium.domain.rules.SimCalendar,
        dtDays: Double,
    ) {
        // Kış diapause'ında metabolizma belirgin şekilde yavaşlar; depo tüketimi de aynı oranda düşer.
        val diapause = ColonyBiology.diapauseFactor(colony.profile, world.environment, calendar)
        val winterRest = if (colony.isInDiapause) 0.2 else 1.0
        val metabolicFactor = (0.08 + 0.92 * diapause) * winterRest
        val energyNeed = ColonyBiology.energyDemandPerDay(colony) * dtDays * metabolicFactor
        val proteinNeed = ColonyBiology.proteinDemandPerDay(colony) * dtDays * metabolicFactor
        var proteinTaken = 0.0
        if (proteinNeed > 0.0) {
            val proteinKind = if (colony.profile.diet == DietType.FUNGUS) FoodKind.FUNGUS else FoodKind.PREY
            proteinTaken = colony.food.take(proteinKind, proteinNeed)
            val shortRatio = ((proteinNeed - proteinTaken) / proteinNeed).coerceIn(0.0, 1.0)
            colony.proteinStress = (colony.proteinStress + shortRatio * dtDays * 0.65 - if (shortRatio < 0.05) dtDays * 0.06 else 0.0).coerceIn(0.0, 1.0)
        } else {
            colony.proteinStress = (colony.proteinStress - dtDays * 0.05).coerceIn(0.0, 1.0)
        }
        var remainingNeed = (energyNeed - proteinTaken).coerceAtLeast(0.0)
        val priority = foodPriority(colony.profile.diet)
        var energyTaken = 0.0
        for (kind in priority) {
            if (remainingNeed <= 0.0) break
            val taken = colony.food.take(kind, remainingNeed)
            energyTaken += taken
            remainingNeed -= taken
        }
        colony.stats.foodConsumedWde += proteinTaken + energyTaken
        if (energyNeed > 1e-9) {
            val shortRatio = (remainingNeed / energyNeed).coerceIn(0.0, 1.0)
            colony.hungerDays = (colony.hungerDays + shortRatio * dtDays * 0.90 - if (shortRatio < 0.03) dtDays * 0.05 else 0.0).coerceIn(0.0, 1.0)
            if (shortRatio > 0.15) colony.stress = (colony.stress + shortRatio * dtDays * 0.40).coerceIn(0.0, 1.0)
        }
    }

    private fun foodPriority(diet: DietType): List<FoodKind> = when (diet) {
        DietType.GRANIVORE -> listOf(FoodKind.SEEDS, FoodKind.HONEYDEW, FoodKind.PREY, FoodKind.FUNGUS)
        DietType.HONEYDEW -> listOf(FoodKind.HONEYDEW, FoodKind.SEEDS, FoodKind.PREY, FoodKind.FUNGUS)
        DietType.OMNIVORE -> listOf(FoodKind.HONEYDEW, FoodKind.SEEDS, FoodKind.PREY, FoodKind.FUNGUS)
        DietType.CARNIVORE -> listOf(FoodKind.PREY, FoodKind.HONEYDEW, FoodKind.SEEDS, FoodKind.FUNGUS)
        DietType.FUNGUS -> listOf(FoodKind.FUNGUS, FoodKind.HONEYDEW, FoodKind.SEEDS)
    }

    private fun developBrood(
        world: WorldState,
        colony: Colony,
        calendar: com.formicarium.domain.rules.SimCalendar,
        dtDays: Double,
        rng: SplitMix64,
    ) {
        if (colony.brood.isEmpty()) return
        val profile = colony.profile
        val thermal = ColonyBiology.broodThermalFactor(profile, world.environment)
        val care = ColonyBiology.broodCareFactor(colony)
        val diapause = ColonyBiology.diapauseFactor(profile, world.environment, calendar)
        val winterSlowdown = if (profile.diapauseRequired && diapause < 0.40) 0.10 else 1.0
        val developmentPerDay = thermal * care * winterSlowdown
        val total = colony.traits.developmentDays
        val eggThreshold = total * profile.stageShares.egg
        val larvaThreshold = total * (profile.stageShares.egg + profile.stageShares.larva)
        var emergedTotal = 0
        var emergedWorkers = 0
        var emergedSoldiers = 0
        var emergedScouts = 0
        var emergedNurses = 0
        val snapshot = colony.brood.toList()
        for (cohort in snapshot) {
            if (cohort.count <= 0) { colony.brood.remove(cohort); continue }
            val healthFactor = 0.5 + 0.5 * cohort.health.coerceIn(0.0, 1.0)
            cohort.effectiveDevelopmentDays += dtDays * developmentPerDay * healthFactor
            cohort.ageDays += dtDays
            cohort.ageSinceStageChangeDays += dtDays
            var remove = false
            while (true) {
                when (cohort.stage) {
                    BroodStage.EGG -> if (cohort.effectiveDevelopmentDays >= eggThreshold) {
                        cohort.stage = BroodStage.LARVA
                        cohort.ageSinceStageChangeDays = 0.0
                    } else break
                    BroodStage.LARVA -> if (cohort.effectiveDevelopmentDays >= larvaThreshold) {
                        cohort.stage = BroodStage.PUPA
                        cohort.ageSinceStageChangeDays = 0.0
                    } else break
                    BroodStage.PUPA -> if (cohort.effectiveDevelopmentDays >= total) {
                        remove = true
                        break
                    } else break
                }
            }
            if (remove) {
                colony.brood.remove(cohort)
                val survivors = if (cohort.health < 0.45) {
                    (cohort.count * (0.3 + 0.7 * cohort.health)).toInt().coerceAtLeast(0)
                } else cohort.count
                val lost = cohort.count - survivors
                if (lost > 0) {
                    addMidden(colony, lost)
                }
                if (survivors > 0) {
                    val before = colony.counts.copy()
                    ColonyBiology.recruitAdults(colony, survivors, proteinAvailable = colony.proteinStress < 0.60)
                    emergedTotal += survivors
                    emergedWorkers += colony.counts.workers - before.workers
                    emergedSoldiers += colony.counts.soldiers - before.soldiers
                    emergedScouts += colony.counts.scouts - before.scouts
                    emergedNurses += colony.counts.nurses - before.nurses
                }
            }
        }
        if (emergedTotal > 0) {
            emit(
                world, EventType.BROOD_EMERGED, EventImportance.INFO, colony.id,
                data = mapOf(
                    "count" to emergedTotal.toString(),
                    "workers" to emergedWorkers.toString(),
                    "soldiers" to emergedSoldiers.toString(),
                    "scouts" to emergedScouts.toString(),
                    "nurses" to emergedNurses.toString(),
                ),
            )
            colony.stats.maxPopulation = max(colony.stats.maxPopulation, colony.totalPopulation())
        }
    }

    private fun flushDailyEggs(world: WorldState, colony: Colony) {
        if (colony.counts.queens <= 0) {
            colony.pendingEggs = 0.0
            return
        }
        val n = floor(colony.pendingEggs).toInt()
        if (n <= 0) return
        colony.pendingEggs -= n
        colony.brood.add(
            BroodCohort(
                id = world.newId(),
                stage = BroodStage.EGG,
                ageDays = 0.0,
                effectiveDevelopmentDays = 0.0,
                count = n,
                health = (0.78 + 0.22 * colony.health).coerceIn(0.2, 1.0),
            ),
        )
        colony.stats.eggsLaid += n
    }

    // ---------------------------------------------------------------------
    // Günlük döngü: yaşlanma, ölüm, hastalık, savaş, yuva, göç
    // ---------------------------------------------------------------------

    private fun dailyWorld(world: WorldState, calendar: com.formicarium.domain.rules.SimCalendar, rng: SplitMix64) {
        val env = world.environment
        // 1) Aynı yiyecek yamasını paylaşan koloniler arasında rekabet gerilimi
        for ((a, b, patchId) in world.ground.dailySharedPatches()) {
            val ca = world.colony(a) ?: continue
            val cb = world.colony(b) ?: continue
            if (!ca.alive || !cb.alive || ca.isInDiapause || cb.isInDiapause) continue
            val pressure = (ca.profile.aggressionLevel + cb.profile.aggressionLevel) / 20.0
            val rA = ca.rivalryWith(cb.id)
            val rB = cb.rivalryWith(ca.id)
            val increment = 0.0025 + 0.003 * pressure
            rA.hostility = (rA.hostility + increment).coerceAtMost(1.0)
            rB.hostility = (rB.hostility + increment).coerceAtMost(1.0)
        }

        // 2) Koloni içi günlük fizyoloji
        for (colony in world.colonies) if (colony.alive) dailyColony(world, colony, calendar, rng)
        manageAphidFarms(world, calendar, rng)

        // 3) v1.3: barış zamanı komşuluk etkileşimleri — sınır sürtüşmeleri, ilk temas, ateşkes
        dailyNeighbourContacts(world, rng)

        // 4) Savaşlar
        resolveBattles(world, rng)
        resolveAphidBorderConflicts(world, rng)

        // 5) Gerginlik yavaşça yatışır; ateşkes sırasında daha hızlı
        val now = world.tick
        for (ca in world.colonies) {
            for (cb in world.colonies) {
                if (ca.id >= cb.id) continue
                val ra = ca.rivals[cb.id] ?: continue
                val rb = cb.rivals[ca.id] ?: continue
                if (ra.activeWar || rb.activeWar) continue
                val retention = if (now < ra.truceUntilTick) 0.965 else 0.992
                val next = (ra.hostility * retention).coerceIn(0.0, 1.0)
                ra.hostility = next
                rb.hostility = next
            }
        }

        // 5) Bölge etkisi, besin yenilenmesi, günlük sayaçlar
        world.ground.decayInfluence()
        val shares = world.ground.territoryShares()
        for ((index, colony) in world.colonies.withIndex()) {
            colony.territoryShare = if (colony.alive) shares.getOrElse(index) { 0.0 } else 0.0
        }
        val seasonFactor = when (env.season) {
            Season.SPRING -> 1.0
            Season.SUMMER -> 1.1
            Season.AUTUMN -> 0.7
            Season.WINTER -> 0.2
        }
        spoilExpiredFood(world)
        world.ground.regeneratePatches(seasonFactor, EnvironmentRules.rainRegenerationFactor(env.weather))
        refreshNaturalPatchExpiry(world)
        world.ground.clearDailyHarvesters()

        // 6) Çöküş kontrolü, gözlem örneklemi, tarihçe
        for (colony in world.colonies) {
            if (colony.alive && colony.counts.queens == 0 && colony.counts.nonQueenWorkforce == 0 && colony.brood.isEmpty()) {
                colony.alive = false
                colony.collapsedTick = world.tick
                colony.territoryShare = 0.0
                emit(world, EventType.COLONY_COLLAPSED, EventImportance.CRITICAL, colony.id)
            }
            if (colony.alive) {
                RepresentativeSampler.ensure(world, colony, rng, world.config.focalAntsPerColony)
                colony.history.add(SimulationSnapshots.sample(colony, world.tick, calendar.dayIndex))
                while (colony.history.size > world.config.historyCapacity) colony.history.removeAt(0)
                colony.stats.maxPopulation = max(colony.stats.maxPopulation, colony.totalPopulation())
            }
        }
    }

    private fun dailyColony(
        world: WorldState,
        colony: Colony,
        calendar: com.formicarium.domain.rules.SimCalendar,
        rng: SplitMix64,
    ) {
        val env = world.environment
        val profile = colony.profile

        // Kraliçeler gerçek bireylerdir: yaşlanır, hastalanır, ölebilir.
        ageAndCheckQueens(world, colony, rng)
        if (!colony.alive) return
        advanceOrphanSuccession(world, colony, rng)
        if (!colony.alive) return

        // Bulaşıcı hastalık / akar istilası
        val infectionUpdate = DiseaseRules.advanceDay(colony, env, rng)
        colony.infection.type = infectionUpdate.newType
        colony.infection.load = infectionUpdate.newLoad
        colony.infection.daysActive = infectionUpdate.newDaysActive
        colony.health = (colony.health - infectionUpdate.healthLoss).coerceIn(0.05, 1.0)
        if (infectionUpdate.outbreak) {
            emit(world, EventType.DISEASE_OUTBREAK, EventImportance.NOTABLE, colony.id, data = mapOf("type" to infectionUpdate.newType.name))
        }
        if (infectionUpdate.recovered) {
            emit(world, EventType.DISEASE_RECOVERED, EventImportance.NOTABLE, colony.id)
        }

        // Arka plan ölümleri: yaş, açlık, hastalık ve stresin birleşik hazard'ı
        val orphaned = colony.counts.queens == 0
        val crowding = (colony.counts.nonQueenWorkforce / 5000.0).coerceIn(0.0, 2.0)
        val winterExtra = if (env.weather == Weather.COLD_SNAP || env.weather == Weather.SNOW) 0.35 else 0.0
        val hazardMultiplier = (1.0 + 2.5 * colony.hungerDays + 2.0 * colony.stress + 1.5 * (1.0 - colony.health) + 0.25 * crowding + winterExtra + if (orphaned) 0.5 else 0.0) *
            DiseaseRules.mortalityMultiplier(colony.infection.load)
        var totalDeadToday = 0
        for (role in listOf(AntRole.WORKER, AntRole.NURSE, AntRole.SCOUT, AntRole.SOLDIER)) {
            val count = colony.counts.count(role)
            if (count <= 0) continue
            val lifespan = when (role) {
                AntRole.SOLDIER -> colony.traits.soldierLifespanDays ?: colony.traits.workerLifespanDays
                else -> colony.traits.workerLifespanDays
            }.coerceAtLeast(10.0)
            val expected = count * (1.0 / lifespan) * hazardMultiplier
            val carry = (colony.deathCarry[role] ?: 0.0) + expected
            val removed = floor(carry).toInt().coerceIn(0, count)
            colony.deathCarry[role] = (carry - removed).coerceAtLeast(0.0)
            if (removed > 0) {
                colony.counts.removeUpTo(role, removed)
                colony.stats.deathsNatural += removed
                totalDeadToday += removed
                if (colony.infection.load > 0.35) colony.stats.deathsDisease += removed
                else if (colony.hungerDays > 0.55) colony.stats.deathsStarvation += removed
                else colony.stats.deathsOldAge += removed
            }
        }
        if (totalDeadToday > 0) addMidden(colony, totalDeadToday)
        if (totalDeadToday > 0 && colony.hungerDays > 0.55) {
            emit(world, EventType.STARVATION, EventImportance.NOTABLE, colony.id, data = mapOf("deaths" to totalDeadToday.toString()))
        }

        // Örnek bireyler yaşlanır; sağlıkları koloni durumuna sürüklenir.
        for (ant in colony.ants) {
            if (ant.role == AntRole.QUEEN) continue
            ant.ageDays += 1.0
            ant.energy = (ant.energy - 0.025 + 0.03 * colony.morale).coerceIn(0.05, 1.0)
            ant.health = (ant.health + 0.02 * (colony.health - ant.health) - 0.02 * colony.infection.load - 0.015 * colony.hungerDays).coerceIn(0.0, 1.0)
        }

        // İyileşme, stres, moral ve çöp odası
        val orphanedPenalty = if (orphaned) 0.30 else 0.0
        val healthTarget = (1.0 - 0.55 * colony.infection.load - 0.40 * colony.hungerDays - 0.15 * colony.stress - orphanedPenalty).coerceIn(0.05, 1.0)
        colony.health = (colony.health * 0.97 + healthTarget * 0.03).coerceIn(0.05, 1.0)
        val stressTarget = (0.05 + 0.45 * colony.hungerDays + 0.40 * colony.infection.load + 0.25 * colony.recentAttackPressure + 0.15 * (1.0 - colony.morale)).coerceIn(0.0, 1.0)
        colony.stress = (colony.stress * 0.94 + stressTarget * 0.06).coerceIn(0.0, 1.0)
        val demand = ColonyBiology.energyDemandPerDay(colony).coerceAtLeast(1.0)
        val foodDays = colony.foodTotalWde() / demand
        val foodSecurity = (foodDays / 4.0).coerceIn(0.0, 1.0)
        val moraleTarget = (0.50 + 0.25 * colony.health + 0.20 * foodSecurity - 0.15 * colony.infection.load - 0.05 * colony.hungerDays - (if (orphaned) 0.35 else 0.0)).coerceIn(0.05, 1.0)
        colony.morale = (colony.morale * 0.92 + moraleTarget * 0.08).coerceIn(0.05, 1.0)
        val burying = colony.counts.workers * 0.12 + colony.counts.nurses * 0.025
        colony.middenLoad = (colony.middenLoad - burying).coerceAtLeast(0.0)
        colony.recentAttackPressure = (colony.recentAttackPressure * 0.975).coerceIn(0.0, 1.0)
        colony.health = colony.health.coerceIn(0.05, 1.0)

        // Yuva genişlemesi: nüfus arttıkça daha fazla hücre gerekir; işçiler kazı işçiliği üretir.
        // v1.2: türlere özgü yuvalar daha zengin bir başlangıç ağıyla gelir (9–12 oda, yan
        // galeriler). Nüfus başına gereken hücre eşiği bu yeni başlangıç boyutuna göre kalibre
        // edildi; küçük koloniler hâlâ nüfusları arttıkça gerçekten kazmaya devam eder.
        val requiredCells = (60.0 + colony.counts.nonQueenWorkforce * 9.0).toInt()
            .coerceAtMost((colony.nest.width * colony.nest.height * 0.60).toInt())
        if (colony.nest.countAll() < requiredCells && colony.nest.expansionRemaining > 0) {
            val activity = ColonyBiology.activityFactor(colony, env, calendar)
            colony.excavationUnits += colony.counts.workers * 0.35 * activity
            var dug = 0
            val costPerCell = 25.0
            while (colony.excavationUnits >= costPerCell && colony.nest.expansionRemaining > 0) {
                val cell = colony.nest.excavateNext() ?: break
                colony.excavationUnits -= costPerCell
                dug++
                colony.stats.excavationCells++
                if (dug == 1) {
                    emit(world, EventType.EXCAVATION, EventImportance.INFO, colony.id, data = mapOf("x" to cell.point.x.toString(), "y" to cell.point.y.toString(), "type" to cell.type.name))
                }
            }
        }

        // v2.0: alate birikimi ve yağmur sonrası nuptial flight (eski ayın 1'i kuralının yerine).
        advanceAlatesAndNuptial(world, colony, calendar, rng)
    }

    private fun ageAndCheckQueens(world: WorldState, colony: Colony, rng: SplitMix64) {
        val queens = colony.ants.filter { it.role == AntRole.QUEEN }
        if (queens.isEmpty()) {
            colony.counts.queens = 0
            return
        }
        val lifespan = colony.traits.queenLifespanDays.coerceAtLeast(30.0)
        for (queen in queens) {
            queen.ageDays += 1.0
            queen.health = (queen.health - 0.0004 - 0.003 * colony.infection.load - 0.002 * colony.hungerDays + 0.001 * (colony.health - 0.5)).coerceIn(0.05, 1.0)
            val fraction = queen.ageDays / lifespan
            val senescence = when {
                fraction < 0.78 -> 0.00003
                fraction < 0.92 -> 0.0008 + (fraction - 0.78) / 0.14 * 0.0025
                fraction < 1.0 -> 0.008 + (fraction - 0.92) / 0.08 * 0.016
                else -> 0.12
            }
            val hazard = senescence * (1.0 + 1.5 * colony.stress + 2.0 * colony.infection.load + 2.5 * colony.hungerDays) +
                0.00006 * (1.0 - queen.health)
            if (rng.nextDouble() < hazard) {
                colony.ants.remove(queen)
                colony.counts.removeUpTo(AntRole.QUEEN, 1)
                colony.stats.queensLost += 1
                val cause = when {
                    colony.infection.load > 0.35 -> "disease"
                    colony.hungerDays > 0.55 -> "starvation"
                    fraction >= 0.78 -> "age"
                    else -> "stress"
                }
                emit(world, EventType.QUEEN_DIED, EventImportance.CRITICAL, colony.id, data = mapOf("ageDays" to queen.ageDays.toInt().toString(), "cause" to cause))
                if (colony.counts.queens == 0) {
                    colony.orphanedTick = world.tick
                    colony.morale = (colony.morale - 0.25).coerceAtLeast(0.05)
                    break
                }
            }
        }
    }

    /**
     * v1.3 — barış zamanı komşuluk etkileşimleri.
     *
     * Her gün, komşu girişlerin yakınlığı ve türlerin saldırganlığıyla ölçülen küçük bir
     * “devriye sürtünmesi” gerilim üretir. Gerilim ilk teması, ardından sınır sürtüşmelerini
     * doğurur. Bunlar savaş değildir: birkaç işçi/askerle, küçük kayıplarla oynanır ve
     * gerilimi tırmandırabilir. Savaş eşiği ayrı kalır; ateşkes sırasında hiçbiri olmaz.
     */
    private fun dailyNeighbourContacts(world: WorldState, rng: SplitMix64) {
        val alive = world.colonies.filter { it.alive }
        val now = world.tick
        val maxDistance = hypot(
            (world.config.fieldWidth - 1).toDouble(),
            (world.config.fieldHeight - 1).toDouble(),
        ).coerceAtLeast(1.0)
        val seasonActivity = when (world.environment.season) {
            Season.SPRING -> 1.0
            Season.SUMMER -> 1.15
            Season.AUTUMN -> 0.85
            Season.WINTER -> 0.35
        }
        for (i in alive.indices) {
            for (j in i + 1 until alive.size) {
                val a = alive[i]
                val b = alive[j]
                if (a.isInDiapause || b.isInDiapause) continue
                val ra = a.rivalryWith(b.id)
                val rb = b.rivalryWith(a.id)
                if (ra.activeWar || rb.activeWar) continue
                if (now < ra.truceUntilTick) continue

                val distance = hypot(
                    (a.entrance.x - b.entrance.x).toDouble(),
                    (a.entrance.y - b.entrance.y).toDouble(),
                )
                val proximity = (1.0 - distance / maxDistance).coerceIn(0.0, 1.0)
                val aggression = (a.profile.aggressionLevel + b.profile.aggressionLevel) / 20.0
                var hostility = max(ra.hostility, rb.hostility).coerceIn(0.0, 1.0)
                // Uzak komşular birbirini seyrek görür; sürtünme giriş yakınlığının karesiyle büyür.
                val friction = (0.0004 + 0.0130 * proximity * proximity * (0.35 + 0.85 * aggression)) * seasonActivity
                hostility = (hostility + friction).coerceIn(0.0, 1.0)
                ra.hostility = hostility
                rb.hostility = hostility

                if (ra.firstContactTick < 0 && hostility >= Rivalry.TENSION_THRESHOLD) {
                    val chance = ((0.35 + 0.30 * proximity) * seasonActivity).coerceIn(0.0, 0.8)
                    if (rng.nextDouble() < chance) {
                        ra.firstContactTick = now
                        rb.firstContactTick = now
                        ra.lastContactTick = now
                        rb.lastContactTick = now
                        emit(world, EventType.FIRST_CONTACT, EventImportance.INFO, a.id, otherColonyId = b.id)
                    }
                }

                if (hostility >= Rivalry.SKIRMISH_THRESHOLD && now - ra.lastSkirmishTick >= SKIRMISH_COOLDOWN_TICKS) {
                    val chance = ((0.06 + 0.12 * proximity) * (0.55 + 0.45 * aggression) * seasonActivity).coerceIn(0.0, 0.28)
                    if (rng.nextDouble() < chance) {
                        resolveBorderSkirmish(world, a, b, rng)
                    }
                }
            }
        }
    }

    /** Savaşa dönüşmeyen küçük devriye çatışması; kayıplar ve gerilim gerçek sayılara işler. */
    private fun resolveBorderSkirmish(world: WorldState, a: Colony, b: Colony, rng: SplitMix64) {
        val ra = a.rivalryWith(b.id)
        val rb = b.rivalryWith(a.id)
        val aInitiates = a.profile.aggressionLevel + rng.nextDouble() * 1.5 >= b.profile.aggressionLevel + rng.nextDouble() * 1.5
        val initiator = if (aInitiates) a else b
        val responder = if (aInitiates) b else a
        val initiatorSoldiers = initiator.counts.soldiers.coerceAtMost(2)
        val initiatorWorkers = initiator.counts.workers.coerceAtMost(2)
        val responderSoldiers = responder.counts.soldiers.coerceAtMost(2)
        val responderWorkers = responder.counts.workers.coerceAtMost(2)
        if (initiatorSoldiers + initiatorWorkers <= 0 || responderSoldiers + responderWorkers <= 0) return
        val statsInitiator = BattleStats(
            colonyId = initiator.id,
            soldiersCommitted = initiatorSoldiers,
            workersCommitted = initiatorWorkers,
            aggression = initiator.profile.aggressionLevel / 10.0,
            morale = initiator.morale,
            health = initiator.health,
            homeBonus = 0.0,
            recentAttackPressure = initiator.recentAttackPressure,
        )
        val statsResponder = BattleStats(
            colonyId = responder.id,
            soldiersCommitted = responderSoldiers,
            workersCommitted = responderWorkers,
            aggression = responder.profile.aggressionLevel / 10.0,
            morale = responder.morale,
            health = responder.health,
            homeBonus = 0.12,
            recentAttackPressure = responder.recentAttackPressure,
        )
        val result = CombatRules.resolve(statsInitiator, statsResponder, rng)
        val initiatorWon = result.winnerId == initiator.id
        val winner = if (initiatorWon) initiator else responder
        val loser = if (initiatorWon) responder else initiator
        val initiatorSoldierLosses = if (initiatorWon) result.aSoldierLosses else result.bSoldierLosses
        val initiatorWorkerLosses = if (initiatorWon) result.aWorkerLosses else result.bWorkerLosses
        val responderSoldierLosses = if (initiatorWon) result.bSoldierLosses else result.aSoldierLosses
        val responderWorkerLosses = if (initiatorWon) result.bWorkerLosses else result.aWorkerLosses
        applyBattleLosses(initiator, initiatorSoldierLosses, initiatorWorkerLosses)
        applyBattleLosses(responder, responderSoldierLosses, responderWorkerLosses)
        addMidden(initiator, initiatorSoldierLosses + initiatorWorkerLosses)
        addMidden(responder, responderSoldierLosses + responderWorkerLosses)
        val initiatorLosses = initiatorSoldierLosses + initiatorWorkerLosses
        val responderLosses = responderSoldierLosses + responderWorkerLosses
        winner.morale = (winner.morale + 0.015).coerceIn(0.05, 1.0)
        loser.morale = (loser.morale - 0.03).coerceIn(0.05, 1.0)
        initiator.recentAttackPressure = (initiator.recentAttackPressure + 0.05).coerceIn(0.0, 1.0)
        responder.recentAttackPressure = (responder.recentAttackPressure + 0.07).coerceIn(0.0, 1.0)
        initiator.stress = (initiator.stress + 0.02).coerceIn(0.0, 1.0)
        responder.stress = (responder.stress + 0.04).coerceIn(0.0, 1.0)
        transferInfluence(world, winner, loser, 0.025f)
        val now = world.tick
        val escalated = (max(ra.hostility, rb.hostility) + 0.030).coerceIn(0.0, 1.0)
        ra.hostility = escalated
        rb.hostility = escalated
        ra.skirmishes += 1
        rb.skirmishes += 1
        ra.lastSkirmishTick = now
        rb.lastSkirmishTick = now
        ra.lastContactTick = now
        rb.lastContactTick = now
        if (ra.firstContactTick < 0) {
            ra.firstContactTick = now
            rb.firstContactTick = now
        }
        emit(
            world, EventType.BORDER_SKIRMISH, EventImportance.NOTABLE, initiator.id, otherColonyId = responder.id,
            data = mapOf(
                "winnerId" to winner.id.toString(), "loserId" to loser.id.toString(),
                "initiatorId" to initiator.id.toString(), "responderId" to responder.id.toString(),
                "initiatorLosses" to initiatorLosses.toString(), "responderLosses" to responderLosses.toString(),
                "winnerLosses" to (if (initiatorWon) initiatorLosses else responderLosses).toString(),
                "loserLosses" to (if (initiatorWon) responderLosses else initiatorLosses).toString(),
            ),
        )
        // Hayatta kalan örnek birey sayısı yeni kayıplarla tutarlı kalsın.
        RepresentativeSampler.ensure(world, initiator, rng, world.config.focalAntsPerColony)
        RepresentativeSampler.ensure(world, responder, rng, world.config.focalAntsPerColony)
    }

    private fun resolveBattles(world: WorldState, rng: SplitMix64) {
        val alive = world.colonies.filter { it.alive }
        for (i in alive.indices) {
            for (j in i + 1 until alive.size) {
                val a = alive[i]
                val b = alive[j]
                if (a.isInDiapause || b.isInDiapause) continue
                val ra = a.rivals[b.id] ?: continue
                val rb = b.rivals[a.id] ?: continue
                if (ra.hostility < WAR_THRESHOLD) continue
                if (world.tick - ra.lastBattleTick < WAR_COOLDOWN_TICKS) continue
                val probability = ((a.profile.aggressionLevel + b.profile.aggressionLevel) / 20.0) * ra.hostility * 0.06
                if (rng.nextDouble() >= probability) continue

                val aAttacks = a.profile.aggressionLevel + a.recentAttackPressure * 10 >= b.profile.aggressionLevel + b.recentAttackPressure * 10
                val attacker = if (aAttacks) a else b
                val defender = if (aAttacks) b else a
                val atkSoldiers = ceil(attacker.counts.soldiers * 0.35).toInt().coerceAtMost(attacker.counts.soldiers)
                val atkWorkers = ceil(attacker.counts.workers * 0.08).toInt().coerceAtMost(attacker.counts.workers)
                val defSoldiers = ceil(defender.counts.soldiers * 0.50).toInt().coerceAtMost(defender.counts.soldiers)
                val defWorkers = ceil(defender.counts.workers * 0.10).toInt().coerceAtMost(defender.counts.workers)
                if (atkSoldiers + atkWorkers <= 0 || defSoldiers + defWorkers <= 0) continue
                val statsAtk = BattleStats(
                    colonyId = attacker.id,
                    soldiersCommitted = atkSoldiers,
                    workersCommitted = atkWorkers,
                    aggression = attacker.profile.aggressionLevel / 10.0,
                    morale = attacker.morale,
                    health = attacker.health,
                    homeBonus = 0.0,
                    recentAttackPressure = attacker.recentAttackPressure,
                )
                val statsDef = BattleStats(
                    colonyId = defender.id,
                    soldiersCommitted = defSoldiers,
                    workersCommitted = defWorkers,
                    aggression = defender.profile.aggressionLevel / 10.0,
                    morale = defender.morale,
                    health = defender.health,
                    homeBonus = 0.25,
                    recentAttackPressure = defender.recentAttackPressure,
                )
                val result = CombatRules.resolve(statsAtk, statsDef, rng)
                val (winner, loser, winnerIsAttacker) = if (result.winnerId == attacker.id) Triple(attacker, defender, true) else Triple(defender, attacker, false)
                val atkSoldierLosses = if (winnerIsAttacker) result.aSoldierLosses else result.bSoldierLosses
                val atkWorkerLosses = if (winnerIsAttacker) result.aWorkerLosses else result.bWorkerLosses
                val defSoldierLosses = if (winnerIsAttacker) result.bSoldierLosses else result.aSoldierLosses
                val defWorkerLosses = if (winnerIsAttacker) result.bWorkerLosses else result.aWorkerLosses
                applyBattleLosses(attacker, atkSoldierLosses, atkWorkerLosses)
                applyBattleLosses(defender, defSoldierLosses, defWorkerLosses)
                val attackerWon = winner.id == attacker.id
                if (attackerWon) {
                    attacker.stats.battlesWon++; defender.stats.battlesLost++
                } else {
                    defender.stats.battlesWon++; attacker.stats.battlesLost++
                }
                attacker.stats.enemiesKilled += defSoldierLosses + defWorkerLosses
                defender.stats.enemiesKilled += atkSoldierLosses + atkWorkerLosses
                val totalLosses = atkSoldierLosses + atkWorkerLosses + defSoldierLosses + defWorkerLosses
                addMidden(attacker, atkSoldierLosses + atkWorkerLosses)
                addMidden(defender, defSoldierLosses + defWorkerLosses)
                winner.morale = (winner.morale + 0.05).coerceIn(0.05, 1.0)
                loser.morale = (loser.morale - 0.10).coerceIn(0.05, 1.0)
                attacker.recentAttackPressure = (attacker.recentAttackPressure + 0.22).coerceIn(0.0, 1.0)
                defender.recentAttackPressure = (defender.recentAttackPressure + 0.32).coerceIn(0.0, 1.0)
                attacker.stress = (attacker.stress + 0.12).coerceIn(0.0, 1.0)
                defender.stress = (defender.stress + 0.16).coerceIn(0.0, 1.0)
                // Yenilen tarafın kimyasal izi geriler, kazananın etkisi güçlenir.
                transferInfluence(world, winner, loser, 0.20f)
                // v1.3: galip, yenilenin deposundan bir miktar besin yağmalar (gerçek stok transferi).
                var foodTaken = 0.0
                for (kind in FoodKind.entries) {
                    val available = loser.food.amount(kind)
                    if (available <= 0.0) continue
                    val taken = loser.food.take(kind, available * 0.06)
                    if (taken > 0.0) {
                        winner.food.add(kind, taken)
                        foodTaken += taken
                    }
                }
                winner.rivalryWith(loser.id).foodStolenWde += foodTaken

                emit(
                    world, EventType.BATTLE, EventImportance.NOTABLE, attacker.id, otherColonyId = defender.id,
                    data = mapOf(
                        "winnerId" to winner.id.toString(), "loserId" to loser.id.toString(),
                        "attackerId" to attacker.id.toString(), "defenderId" to defender.id.toString(),
                        "attackerWon" to attackerWon.toString(),
                        "attackerLosses" to (atkSoldierLosses + atkWorkerLosses).toString(),
                        "defenderLosses" to (defSoldierLosses + defWorkerLosses).toString(),
                        "foodTaken" to foodTaken.toString(),
                    ),
                )
                if (!ra.activeWar) {
                    ra.activeWar = true; rb.activeWar = true
                    emit(world, EventType.WAR_STARTED, EventImportance.NOTABLE, attacker.id, otherColonyId = defender.id)
                }
                if (result.queenDuel) {
                    val loserQueen = loser.ants.firstOrNull { it.role == AntRole.QUEEN }
                    if (loserQueen != null) {
                        loser.ants.remove(loserQueen)
                        loser.counts.removeUpTo(AntRole.QUEEN, 1)
                        loser.stats.queensLost += 1
                        val winnerQueen = winner.ants.firstOrNull { it.role == AntRole.QUEEN }
                        if (winnerQueen != null) winnerQueen.health = (winnerQueen.health - 0.18).coerceAtLeast(0.08)
                        emit(world, EventType.QUEEN_DUEL, EventImportance.CRITICAL, attacker.id, otherColonyId = defender.id,
                            data = mapOf("winnerId" to winner.id.toString(), "loserId" to loser.id.toString(), "loserQueenId" to loserQueen.id.toString()))
                        if (loser.counts.queens == 0) {
                            loser.orphanedTick = world.tick
                            loser.morale = (loser.morale - 0.25).coerceAtLeast(0.05)
                        }
                    }
                }
                ra.hostility = (ra.hostility * 0.55).coerceIn(0.0, 1.0)
                rb.hostility = (rb.hostility * 0.55).coerceIn(0.0, 1.0)
                ra.battles += 1; rb.battles += 1
                ra.lastBattleTick = world.tick; rb.lastBattleTick = world.tick
                ra.lastContactTick = world.tick; rb.lastContactTick = world.tick
                if (ra.firstContactTick < 0) { ra.firstContactTick = world.tick; rb.firstContactTick = world.tick }
                val loserSmall = loser.counts.nonQueenWorkforce < winner.counts.nonQueenWorkforce * 0.35
                if (rng.nextDouble() < 0.30 || loserSmall) {
                    if (ra.activeWar) emit(world, EventType.WAR_ENDED, EventImportance.INFO, attacker.id, otherColonyId = defender.id)
                    ra.activeWar = false; rb.activeWar = false
                    // v1.3: Savaş yorgunluğu iki tarafı geçici ateşkese zorlar. Bu sürede sınır
                    // sürtüşmeleri ve savaş olmaz, gerilim daha hızlı yatışır.
                    val truceDays = Rivalry.TRUCE_MIN_DAYS + rng.nextInt(Rivalry.TRUCE_MAX_DAYS - Rivalry.TRUCE_MIN_DAYS + 1)
                    val until = world.tick + truceDays * SimulationTiming.TICKS_PER_DAY
                    ra.truceUntilTick = until
                    rb.truceUntilTick = until
                    emit(
                        world, EventType.TRUCE_SIGNED, EventImportance.INFO, attacker.id, otherColonyId = defender.id,
                        data = mapOf("days" to truceDays.toString()),
                    )
                }
                // Savaş sonrası tarafların gözlem örneklemi anında tutarlı kalsın.
                RepresentativeSampler.ensure(world, attacker, rng, world.config.focalAntsPerColony)
                RepresentativeSampler.ensure(world, defender, rng, world.config.focalAntsPerColony)
            }
        }
    }

    private fun applyBattleLosses(colony: Colony, soldierLosses: Int, workerLosses: Int) {
        val soldiersGone = colony.counts.removeUpTo(AntRole.SOLDIER, soldierLosses)
        val workersGone = colony.counts.removeUpTo(AntRole.WORKER, workerLosses)
        colony.stats.deathsBattle += soldiersGone + workersGone
    }

    private fun transferInfluence(world: WorldState, winner: Colony, loser: Colony, fraction: Float) {
        val wi = world.colonies.indexOf(winner)
        val li = world.colonies.indexOf(loser)
        if (wi < 0 || li < 0) return
        val wGrid = world.ground.influence[wi]
        val lGrid = world.ground.influence[li]
        for (i in lGrid.indices) {
            if (lGrid[i] > 0.05f) {
                val moved = lGrid[i] * fraction
                lGrid[i] -= moved
                wGrid[i] = (wGrid[i] + moved).coerceAtMost(100f)
            }
        }
    }

    private fun addMidden(colony: Colony, removedCount: Int) {
        if (removedCount <= 0) return
        colony.middenLoad += removedCount * 1.0
    }

    private fun emit(
        world: WorldState,
        type: EventType,
        importance: EventImportance,
        colonyId: Long? = null,
        otherColonyId: Long? = null,
        data: Map<String, String> = emptyMap(),
    ) {
        world.emit(
            com.formicarium.domain.model.SimEvent(
                id = world.newId(),
                tick = world.tick,
                type = type,
                importance = importance,
                colonyId = colonyId,
                otherColonyId = otherColonyId,
                data = data,
            ),
        )
    }

    companion object {
        /** v2.0: dışarıdan bırakılan besin için sim günü başına kota. */
        const val MAX_OFFERINGS_PER_DAY = 3
        const val WAR_THRESHOLD = 0.80
        const val WAR_COOLDOWN_TICKS = 18L * SimulationTiming.TICKS_PER_DAY
        const val SKIRMISH_COOLDOWN_TICKS = 7L * SimulationTiming.TICKS_PER_DAY
        const val DIAPAUSE_REQUIRED_TICKS = 240
        const val ORPHAN_MAX_DAYS = 14
        const val APHID_HONEYDEW_PER_TICK = 0.02f
    }
}
