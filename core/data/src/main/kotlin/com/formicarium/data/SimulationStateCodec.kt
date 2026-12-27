package com.formicarium.data

import com.formicarium.domain.model.Ant
import com.formicarium.domain.model.AphidPatch
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.BroodCohort
import com.formicarium.domain.model.BroodStage
import com.formicarium.domain.model.CasteCounts
import com.formicarium.domain.model.Chamber
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.ColonySample
import com.formicarium.domain.model.ColonyStats
import com.formicarium.domain.model.ColonyTraits
import com.formicarium.domain.model.DietType
import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.EventImportance
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.FoodInventory
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodLoad
import com.formicarium.domain.model.FoodPatch
import com.formicarium.domain.model.ForagingGround
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.InfectionState
import com.formicarium.domain.model.InfectionType
import com.formicarium.domain.model.NestGrid
import com.formicarium.domain.model.NestArchitect
import com.formicarium.domain.model.PheromoneMap
import com.formicarium.domain.model.Rivalry
import com.formicarium.domain.model.Season
import com.formicarium.domain.model.SimEvent
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.Weather
import com.formicarium.domain.model.WorldConfig
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.species.SpeciesCatalog
import com.formicarium.simulation.SimulationState
import com.formicarium.simulation.WorldInitializer
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Domain modelinin tamamını sürümlü, sıkıştırılmış ikili biçimde yazan/okuyan kodek.
 *
 * Format bilinçli olarak refleksiyon veya harici serileştirme kütüphanesi kullanmaz: aynı sürüm
 * kodu her zaman aynı baytları üretir; bilinmeyen sürüm/bozuk veri sessizce yutulmaz.
 */
object SimulationStateCodec {
    const val MAGIC = 0x464D4301
    /**
     * v3 (Formikarya 2.0): hava rejimi alanları, diapause, alate/nuptial, veraset sayaçları,
     * yem son kullanma tick'i ve dünya seviyesinde yaprak biti düğümleri. v1/v2 okunur.
     */
    const val VERSION = 3

    fun encode(state: SimulationState): ByteArray {
        val raw = ByteArrayOutputStream(64 * 1024)
        GZIPOutputStream(BufferedOutputStream(raw)).use { gzip ->
            DataOutputStream(gzip).use { out -> writeState(out, state) }
        }
        return raw.toByteArray()
    }

    fun decode(bytes: ByteArray): SimulationState {
        try {
            GZIPInputStream(BufferedInputStream(ByteArrayInputStream(bytes))).use { gzip ->
                DataInputStream(gzip).use { input ->
                    return readState(input)
                }
            }
        } catch (e: IOException) {
            throw IllegalArgumentException("Simülasyon kaydı okunamadı", e)
        } catch (e: RuntimeException) {
            throw IllegalArgumentException("Simülasyon kaydı bozuk veya farklı sürümden", e)
        }
    }

    // ------------------------------------------------------------------
    // Yazma
    // ------------------------------------------------------------------

    private fun writeState(out: DataOutputStream, state: SimulationState) {
        out.writeInt(MAGIC)
        out.writeInt(VERSION)
        out.writeLong(state.rngState)
        out.writeDouble(state.carrySimSeconds)
        val w = state.world
        out.writeLong(w.seed)
        out.writeLong(w.tick)
        out.writeLong(w.nextEntityId)
        out.writeLong(w.lastDayIndex)
        out.writeInt(w.lastSimYear)
        writeConfig(out, w.config)
        writeEnvironment(out, w.environment)
        writeGround(out, w.ground)
        out.writeInt(w.colonies.size)
        for (c in w.colonies) writeColony(out, c)
        out.writeInt(w.events.size)
        for (e in w.events) writeEvent(out, e)
        // v3: dünya seviyesindeki aphid düğümleri.
        out.writeInt(w.aphidPatches.size)
        for (a in w.aphidPatches) {
            out.writeLong(a.id); out.writeFloat(a.x); out.writeFloat(a.y)
            out.writeLong(a.ownerColonyId); out.writeFloat(a.honeydewPerTick)
            out.writeInt(a.guardWorkerCount); out.writeLong(a.foundedTick)
        }
        out.writeInt(w.offeringsToday)
        out.writeLong(w.offeringsDayIndex)
    }

    private fun writeConfig(out: DataOutputStream, c: WorldConfig) {
        out.writeInt(c.nestWidth); out.writeInt(c.nestHeight)
        out.writeInt(c.fieldWidth); out.writeInt(c.fieldHeight)
        out.writeInt(c.focalAntsPerColony); out.writeInt(c.eventLogCapacity)
        out.writeInt(c.historyCapacity); out.writeInt(c.worldWidthCells); out.writeInt(c.worldHeightCells)
        out.writeInt(c.coloniesPerSpecies)
    }

    private fun writeEnvironment(out: DataOutputStream, e: EnvironmentState) {
        out.writeInt(e.dayOfYear); out.writeInt(e.year); out.writeInt(e.hourOfDay)
        out.writeEnum(e.season)
        out.writeDouble(e.airTemperatureC); out.writeDouble(e.deepSoilTemperatureC)
        out.writeDouble(e.humidityPercent); out.writeDouble(e.rainfallMm)
        out.writeEnum(e.weather)
        out.writeDouble(e.daylightHours); out.writeDouble(e.dailyMeanTemperatureC); out.writeDouble(e.dailyMeanHumidityPercent)
        // v3 hava rejimi
        out.writeEnum(e.previousWeather); out.writeInt(e.weatherRemainingTicks)
        out.writeLong(e.weatherTransitionTick); out.writeDouble(e.surfaceHumidity)
    }

    private fun writeGround(out: DataOutputStream, g: ForagingGround) {
        out.writeInt(g.width); out.writeInt(g.height)
        out.writeInt(g.patches.size)
        for (p in g.patches) {
            out.writeLong(p.id); out.writeEnum(p.kind)
            out.writeInt(p.position.x); out.writeInt(p.position.y)
            out.writeDouble(p.amountWde); out.writeDouble(p.capacityWde); out.writeDouble(p.regenerationPerDay)
            out.writeLong(p.expiresAtTick)
        }
        out.writeFloatMatrix(g.influence)
        val harvesters = g.snapshotHarvesters()
        out.writeInt(harvesters.size)
        for (set in harvesters) {
            val ids = set.sorted()
            out.writeInt(ids.size)
            for (id in ids) out.writeLong(id)
        }
    }

    private fun writeColony(out: DataOutputStream, c: Colony) {
        out.writeLong(c.id)
        out.writeEnum(c.profile.id)
        out.writeInt(c.entrance.x); out.writeInt(c.entrance.y)

        // PhenomoneMap
        out.writeInt(c.pheromones.width); out.writeInt(c.pheromones.height)
        out.writeFloatArray(c.pheromones.trail); out.writeFloatArray(c.pheromones.alarm)

        // NestGrid
        val n = c.nest
        out.writeInt(n.width); out.writeInt(n.height); out.writeDouble(n.depthCm)
        out.writeByteArrayRaw(n.snapshotCellTypes())
        out.writeFloatArray(n.humidity); out.writeFloatArray(n.temperatureC)
        out.writeInt(n.chambers.size)
        for (ch in n.chambers) {
            out.writeEnum(ch.type); out.writeInt(ch.center.x); out.writeInt(ch.center.y)
            out.writeInt(ch.radiusX); out.writeInt(ch.radiusY)
        }
        val queue = n.snapshotExpansionQueue()
        out.writeInt(queue.size)
        for (p in queue) {
            out.writeInt(p.point.x); out.writeInt(p.point.y); out.writeEnum(p.type)
        }
        out.writeInt(n.initiallyCarvedCells)

        // Traits
        val t = c.traits
        out.writeInt(t.maturePopulationTarget); out.writeDouble(t.workerLifespanDays)
        out.writeNullableDouble(t.soldierLifespanDays); out.writeDouble(t.queenLifespanDays)
        out.writeDouble(t.eggRateCapacityPerDay); out.writeDouble(t.developmentDays)

        // Counts
        val k = c.counts
        out.writeInt(k.queens); out.writeInt(k.workers); out.writeInt(k.soldiers); out.writeInt(k.scouts); out.writeInt(k.nurses)

        // Ants
        out.writeInt(c.ants.size)
        for (a in c.ants) {
            out.writeLong(a.id); out.writeLong(a.colonyId); out.writeEnum(a.role)
            out.writeDouble(a.ageDays); out.writeDouble(a.energy); out.writeEnum(a.task)
            out.writeInt(a.position.x); out.writeInt(a.position.y); out.writeDouble(a.health)
            out.writeBoolean(a.carriedLoad != null)
            a.carriedLoad?.let { load -> out.writeEnum(load.kind); out.writeDouble(load.amountWde) }
            out.writeBoolean(a.fieldPosition != null)
            a.fieldPosition?.let { fp -> out.writeInt(fp.x); out.writeInt(fp.y) }
            out.writeBoolean(a.representative)
        }

        // Brood
        out.writeInt(c.brood.size)
        for (b in c.brood) {
            out.writeLong(b.id); out.writeEnum(b.stage)
            out.writeDouble(b.ageDays); out.writeDouble(b.effectiveDevelopmentDays)
            out.writeInt(b.count); out.writeDouble(b.health); out.writeDouble(b.ageSinceStageChangeDays)
        }

        // Food
        out.writeDouble(c.food.honeydew); out.writeDouble(c.food.prey); out.writeDouble(c.food.seeds); out.writeDouble(c.food.fungus)

        // Rivalries
        out.writeInt(c.rivals.size)
        for (key in c.rivals.keys.sorted()) {
            val r = c.rivals.getValue(key)
            out.writeLong(key); out.writeDouble(r.hostility); out.writeInt(r.battles)
            out.writeLong(r.lastBattleTick); out.writeBoolean(r.activeWar)
            out.writeInt(r.skirmishes); out.writeLong(r.lastSkirmishTick)
            out.writeLong(r.truceUntilTick); out.writeLong(r.lastContactTick)
            out.writeLong(r.firstContactTick); out.writeDouble(r.foodStolenWde)
        }

        // History
        out.writeInt(c.history.size)
        for (s in c.history) {
            out.writeLong(s.tick); out.writeLong(s.dayIndex)
            out.writeInt(s.queens); out.writeInt(s.workers); out.writeInt(s.soldiers); out.writeInt(s.scouts); out.writeInt(s.nurses)
            out.writeInt(s.eggs); out.writeInt(s.larvae); out.writeInt(s.pupae)
            out.writeDouble(s.foodTotalWde); out.writeDouble(s.morale); out.writeDouble(s.health); out.writeDouble(s.territoryShare)
        }

        // Death carry
        out.writeInt(c.deathCarry.size)
        for (role in AntRole.entries) {
            val value = c.deathCarry[role] ?: continue
            out.writeEnum(role); out.writeDouble(value)
        }

        // Stats
        val st = c.stats
        out.writeLong(st.eggsLaid); out.writeLong(st.births); out.writeLong(st.deathsNatural)
        out.writeLong(st.deathsStarvation); out.writeLong(st.deathsDisease); out.writeLong(st.deathsBattle); out.writeLong(st.deathsOldAge)
        out.writeDouble(st.foodCollectedWde); out.writeDouble(st.foodConsumedWde)
        out.writeInt(st.battlesWon); out.writeInt(st.battlesLost); out.writeInt(st.enemiesKilled); out.writeInt(st.queensLost)
        out.writeInt(st.excavationCells); out.writeInt(st.maxPopulation)

        // Mutable scalar fields
        out.writeLong(c.foundedTick)
        out.writeDouble(c.morale); out.writeDouble(c.health); out.writeDouble(c.stress)
        out.writeDouble(c.hungerDays); out.writeDouble(c.proteinStress)
        out.writeEnum(c.infection.type); out.writeDouble(c.infection.load); out.writeInt(c.infection.daysActive)
        out.writeDouble(c.middenLoad); out.writeDouble(c.territoryShare); out.writeDouble(c.recentAttackPressure)
        out.writeDouble(c.soldierTargetFraction); out.writeDouble(c.pendingEggs); out.writeDouble(c.excavationUnits)
        out.writeNullableLong(c.lastForagedPatchId)
        out.writeInt(c.lastNuptialFlightYear)
        out.writeBoolean(c.alive); out.writeNullableLong(c.orphanedTick); out.writeNullableLong(c.collapsedTick)
        out.writeLong(c.lastDayProcessed)
        // v3: veraset, diapause ve nuptial flight alanları
        out.writeInt(c.orphanDays); out.writeInt(c.orphanTargetDays); out.writeBoolean(c.successionQueenReady)
        out.writeBoolean(c.isInDiapause); out.writeInt(c.diapauseCounter); out.writeLong(c.diapauseEnteredTick)
        out.writeInt(c.alateCount); out.writeInt(c.nuptialFlightsThisSeason)
    }

    private fun writeEvent(out: DataOutputStream, e: SimEvent) {
        out.writeLong(e.id); out.writeLong(e.tick); out.writeEnum(e.type); out.writeEnum(e.importance)
        out.writeNullableLong(e.colonyId); out.writeNullableLong(e.otherColonyId)
        out.writeInt(e.data.size)
        for (key in e.data.keys.sorted()) {
            out.writeUTF(key); out.writeUTF(e.data.getValue(key))
        }
    }

    // ------------------------------------------------------------------
    // Okuma
    // ------------------------------------------------------------------

    private fun readState(input: DataInputStream): SimulationState {
        val magic = input.readInt()
        if (magic != MAGIC) throw IOException("Geçersiz Formikarya kayıt imzası")
        val version = input.readInt()
        if (version !in 1..VERSION) throw IOException("Desteklenmeyen kayıt sürümü: $version")
        val rngState = input.readLong()
        val carry = input.readDouble()
        val seed = input.readLong()
        val tick = input.readLong()
        val nextId = input.readLong()
        val lastDay = input.readLong()
        val lastYear = input.readInt()
        val rawConfig = readConfig(input, version)
        // v2.0 göçü: v1.4 kayıtları altı koloniyi korur ama eksik 18 koloni eklenerek tamamlanır.
        val config = if (version < 3) rawConfig.copy(coloniesPerSpecies = 4) else rawConfig
        val env = readEnvironment(input, version)
        val ground = readGround(input, version)
        val colonyCount = input.readInt()
        val colonies = ArrayList<Colony>(colonyCount)
        repeat(colonyCount) { colonies.add(readColony(input, version)) }
        val eventCount = input.readInt()
        val events = ArrayList<SimEvent>(eventCount)
        repeat(eventCount) { events.add(readEvent(input)) }
        val aphidPatches = if (version >= 3) {
            val count = input.readInt()
            val list = ArrayList<AphidPatch>(count)
            repeat(count) {
                list.add(
                    AphidPatch(
                        id = input.readLong(), x = input.readFloat(), y = input.readFloat(),
                        ownerColonyId = input.readLong(), honeydewPerTick = input.readFloat(),
                        guardWorkerCount = input.readInt(), foundedTick = input.readLong(),
                    ),
                )
            }
            list
        } else emptyList()
        val offeringsToday = if (version >= 3) input.readInt() else 0
        val offeringsDay = if (version >= 3) input.readLong() else -1L
        val world = WorldState(
            seed = seed, config = config, environment = env, colonies = colonies, ground = ground,
            events = events, tick = tick, nextEntityId = nextId, lastDayIndex = lastDay, lastSimYear = lastYear,
            aphidPatches = aphidPatches.toMutableList(),
            offeringsToday = offeringsToday,
            offeringsDayIndex = offeringsDay,
        )
        // v1.2: eski kayıtlarda altı türün yuvaları aynı temel plandaydı. İstatistikleri
        // silmeden türlere özgü mimariye yükselt (güncel yuvalar için no-op).
        NestArchitect.upgradeLegacyGeometry(world)
        if (version < 3) WorldInitializer.upgradeToFullColonies(world)
        return SimulationState(world, rngState, carry)
    }

    private fun readConfig(i: DataInputStream, version: Int) = WorldConfig(
        nestWidth = i.readInt(), nestHeight = i.readInt(),
        fieldWidth = i.readInt(), fieldHeight = i.readInt(),
        focalAntsPerColony = i.readInt(), eventLogCapacity = i.readInt(),
        historyCapacity = i.readInt(), worldWidthCells = i.readInt(), worldHeightCells = i.readInt(),
        coloniesPerSpecies = if (version >= 3) i.readInt().coerceAtLeast(1) else 1,
    )

    private fun readEnvironment(i: DataInputStream, version: Int): EnvironmentState {
        val env = EnvironmentState(
            dayOfYear = i.readInt(), year = i.readInt(), hourOfDay = i.readInt(),
            season = i.readEnum<Season>(), airTemperatureC = i.readDouble(), deepSoilTemperatureC = i.readDouble(),
            humidityPercent = i.readDouble(), rainfallMm = i.readDouble(), weather = i.readEnum<Weather>(),
            daylightHours = i.readDouble(), dailyMeanTemperatureC = i.readDouble(), dailyMeanHumidityPercent = i.readDouble(),
        )
        if (version >= 3) {
            env.previousWeather = i.readEnum<Weather>()
            env.weatherRemainingTicks = i.readInt()
            env.weatherTransitionTick = i.readLong()
            env.surfaceHumidity = i.readDouble()
        } else {
            // v1/v2: eski hava durumu korunur; ayrı rejim ilk tick'te güvenle başlar.
            env.previousWeather = env.weather
            env.weatherRemainingTicks = 0
            env.weatherTransitionTick = -1L
            env.surfaceHumidity = (env.humidityPercent / 100.0).coerceIn(0.0, 1.0)
        }
        return env
    }

    private fun readGround(i: DataInputStream, version: Int): ForagingGround {
        val width = i.readInt(); val height = i.readInt()
        val patchCount = i.readInt()
        val patches = ArrayList<FoodPatch>(patchCount)
        repeat(patchCount) {
            val patch = FoodPatch(
                id = i.readLong(), kind = i.readEnum<FoodKind>(), position = FieldPoint(i.readInt(), i.readInt()),
                amountWde = i.readDouble(), capacityWde = i.readDouble(), regenerationPerDay = i.readDouble(),
            )
            if (version >= 3) patch.expiresAtTick = i.readLong()
            patches.add(patch)
        }
        val influence = i.readFloatMatrix()
        val ground = ForagingGround(width, height, patches, influence.size)
        val harvesterCount = i.readInt()
        val harvesters = ArrayList<Set<Long>>(harvesterCount)
        repeat(harvesterCount) {
            val n = i.readInt()
            val set = LinkedHashSet<Long>(n)
            repeat(n) { set.add(i.readLong()) }
            harvesters.add(set)
        }
        ground.restoreJournalState(harvesters, influence)
        return ground
    }

    private fun readColony(i: DataInputStream, version: Int): Colony {
        val id = i.readLong()
        val species = i.readEnum<SpeciesId>()
        val profile = SpeciesCatalog.require(species)
        val entrance = FieldPoint(i.readInt(), i.readInt())

        val pw = i.readInt(); val ph = i.readInt()
        val pheromones = PheromoneMap(pw, ph)
        i.readFloatArrayInto(pheromones.trail); i.readFloatArrayInto(pheromones.alarm)

        val nw = i.readInt(); val nh = i.readInt(); val depth = i.readDouble()
        val nest = NestGrid(nw, nh, depth)
        val cellBytes = i.readByteArrayRaw()
        val humidity = FloatArray(nw * nh); i.readFloatArrayInto(humidity)
        val temperature = FloatArray(nw * nh); i.readFloatArrayInto(temperature)
        val chamberCount = i.readInt()
        val chambers = ArrayList<Chamber>(chamberCount)
        repeat(chamberCount) {
            chambers.add(Chamber(i.readEnum<ChamberType>(), GridPoint(i.readInt(), i.readInt()), i.readInt(), i.readInt()))
        }
        val queueCount = i.readInt()
        val queue = ArrayList<NestGrid.PlannedCell>(queueCount)
        repeat(queueCount) {
            queue.add(NestGrid.PlannedCell(GridPoint(i.readInt(), i.readInt()), i.readEnum<ChamberType>()))
        }
        val initialCarved = i.readInt()
        nest.restoreSnapshot(cellBytes, chambers, queue, initialCarved, humidity, temperature)

        val traits = ColonyTraits(
            maturePopulationTarget = i.readInt(), workerLifespanDays = i.readDouble(),
            soldierLifespanDays = i.readNullableDouble(), queenLifespanDays = i.readDouble(),
            eggRateCapacityPerDay = i.readDouble(), developmentDays = i.readDouble(),
        )
        val counts = CasteCounts(i.readInt(), i.readInt(), i.readInt(), i.readInt(), i.readInt())

        val antCount = i.readInt()
        val ants = ArrayList<Ant>(antCount)
        repeat(antCount) {
            val antId = i.readLong(); val colonyId = i.readLong()
            val role = i.readEnum<AntRole>()
            val age = i.readDouble(); val energy = i.readDouble(); val task = i.readEnum<AntTask>()
            val pos = GridPoint(i.readInt(), i.readInt()); val health = i.readDouble()
            val carried = if (i.readBoolean()) FoodLoad(i.readEnum<FoodKind>(), i.readDouble()) else null
            val field = if (i.readBoolean()) FieldPoint(i.readInt(), i.readInt()) else null
            val representative = i.readBoolean()
            ants.add(Ant(antId, colonyId, role, age, energy, task, pos, health, carried, field, representative))
        }
        val broodCount = i.readInt()
        val brood = ArrayList<BroodCohort>(broodCount)
        repeat(broodCount) {
            brood.add(BroodCohort(i.readLong(), i.readEnum<BroodStage>(), i.readDouble(), i.readDouble(), i.readInt(), i.readDouble(), i.readDouble()))
        }
        val food = FoodInventory(i.readDouble(), i.readDouble(), i.readDouble(), i.readDouble())

        val rivals = LinkedHashMap<Long, Rivalry>()
        val rivalCount = i.readInt()
        repeat(rivalCount) {
            val key = i.readLong()
            val hostility = i.readDouble()
            val battles = i.readInt()
            val lastBattleTick = i.readLong()
            val activeWar = i.readBoolean()
            rivals[key] = if (version >= 2) {
                Rivalry(
                    hostility = hostility, battles = battles, lastBattleTick = lastBattleTick, activeWar = activeWar,
                    skirmishes = i.readInt(), lastSkirmishTick = i.readLong(),
                    truceUntilTick = i.readLong(), lastContactTick = i.readLong(),
                    firstContactTick = i.readLong(), foodStolenWde = i.readDouble(),
                )
            } else {
                // v1/v1.2 kayıtları bu alanları taşımaz: ilişki sıfırdan güvenle başlar.
                Rivalry(hostility = hostility, battles = battles, lastBattleTick = lastBattleTick, activeWar = activeWar)
            }
        }
        val historyCount = i.readInt()
        val history = ArrayList<ColonySample>(historyCount)
        repeat(historyCount) {
            history.add(
                ColonySample(
                    i.readLong(), i.readLong(), i.readInt(), i.readInt(), i.readInt(), i.readInt(), i.readInt(),
                    i.readInt(), i.readInt(), i.readInt(), i.readDouble(), i.readDouble(), i.readDouble(), i.readDouble(),
                ),
            )
        }
        val deathCarry = LinkedHashMap<AntRole, Double>()
        val carryCount = i.readInt()
        repeat(carryCount) { deathCarry[i.readEnum<AntRole>()] = i.readDouble() }

        val stats = ColonyStats(
            eggsLaid = i.readLong(), births = i.readLong(), deathsNatural = i.readLong(),
            deathsStarvation = i.readLong(), deathsDisease = i.readLong(), deathsBattle = i.readLong(), deathsOldAge = i.readLong(),
            foodCollectedWde = i.readDouble(), foodConsumedWde = i.readDouble(),
            battlesWon = i.readInt(), battlesLost = i.readInt(), enemiesKilled = i.readInt(), queensLost = i.readInt(),
            excavationCells = i.readInt(), maxPopulation = i.readInt(),
        )
        val colony = Colony(
            id = id, profile = profile, entrance = entrance, nest = nest, pheromones = pheromones, traits = traits,
            counts = counts, ants = ants, brood = brood, food = food, rivals = rivals, history = history,
            deathCarry = deathCarry, stats = stats,
        )
        colony.foundedTick = i.readLong()
        colony.morale = i.readDouble(); colony.health = i.readDouble(); colony.stress = i.readDouble()
        colony.hungerDays = i.readDouble(); colony.proteinStress = i.readDouble()
        colony.infection = InfectionState(i.readEnum<InfectionType>(), i.readDouble(), i.readInt())
        colony.middenLoad = i.readDouble(); colony.territoryShare = i.readDouble(); colony.recentAttackPressure = i.readDouble()
        colony.soldierTargetFraction = i.readDouble(); colony.pendingEggs = i.readDouble(); colony.excavationUnits = i.readDouble()
        colony.lastForagedPatchId = i.readNullableLong()
        colony.lastNuptialFlightYear = i.readInt()
        colony.alive = i.readBoolean()
        colony.orphanedTick = i.readNullableLong()
        colony.collapsedTick = i.readNullableLong()
        colony.lastDayProcessed = i.readLong()
        if (version >= 3) {
            colony.orphanDays = i.readInt()
            colony.orphanTargetDays = i.readInt()
            colony.successionQueenReady = i.readBoolean()
            colony.isInDiapause = i.readBoolean()
            colony.diapauseCounter = i.readInt()
            colony.diapauseEnteredTick = i.readLong()
            colony.alateCount = i.readInt()
            colony.nuptialFlightsThisSeason = i.readInt()
        } else {
            // v1/v2 kayıtları yeni ekosistem alanları olmadan güvenle devam eder.
            colony.orphanDays = 0
            colony.orphanTargetDays = 0
            colony.successionQueenReady = false
            colony.isInDiapause = false
            colony.diapauseCounter = 0
            colony.diapauseEnteredTick = -1L
            colony.alateCount = 0
            colony.nuptialFlightsThisSeason = 0
        }
        return colony
    }

    private fun readEvent(i: DataInputStream): SimEvent {
        val id = i.readLong(); val tick = i.readLong()
        val type = i.readEnum<EventType>(); val importance = i.readEnum<EventImportance>()
        val colonyId = i.readNullableLong(); val other = i.readNullableLong()
        val count = i.readInt()
        val data = LinkedHashMap<String, String>(count)
        repeat(count) { data[i.readUTF()] = i.readUTF() }
        return SimEvent(id, tick, type, importance, colonyId, other, data)
    }

    // ------------------------------------------------------------------
    // İlkel yardımcılar
    // ------------------------------------------------------------------

    private inline fun <reified T : Enum<T>> DataOutputStream.writeEnum(value: T) = writeUTF(value.name)
    private inline fun <reified T : Enum<T>> DataInputStream.readEnum(): T = enumValueOf(readUTF())

    private fun DataOutputStream.writeNullableLong(value: Long?) {
        writeBoolean(value != null)
        if (value != null) writeLong(value)
    }

    private fun DataInputStream.readNullableLong(): Long? = if (readBoolean()) readLong() else null

    private fun DataOutputStream.writeNullableDouble(value: Double?) {
        writeBoolean(value != null)
        if (value != null) writeDouble(value)
    }

    private fun DataInputStream.readNullableDouble(): Double? = if (readBoolean()) readDouble() else null

    private fun DataOutputStream.writeFloatArray(array: FloatArray) {
        writeInt(array.size)
        for (v in array) writeFloat(v)
    }

    private fun DataInputStream.readFloatArrayInto(target: FloatArray) {
        val n = readInt()
        if (n != target.size) throw IOException("Float dizisi boyutu uyuşmuyor: $n != ${target.size}")
        for (k in target.indices) target[k] = readFloat()
    }

    private fun DataOutputStream.writeByteArrayRaw(array: ByteArray) {
        writeInt(array.size)
        write(array)
    }

    private fun DataInputStream.readByteArrayRaw(): ByteArray {
        val n = readInt()
        if (n < 0 || n > 20_000_000) throw IOException("Geçersiz bayt dizisi uzunluğu: $n")
        val bytes = ByteArray(n)
        readFully(bytes)
        return bytes
    }

    private fun DataOutputStream.writeFloatMatrix(matrix: Array<FloatArray>) {
        writeInt(matrix.size)
        for (row in matrix) writeFloatArray(row)
    }

    private fun DataInputStream.readFloatMatrix(): List<FloatArray> {
        val rows = readInt()
        if (rows < 0 || rows > 64) throw IOException("Geçersiz etki haritası sayısı: $rows")
        val result = ArrayList<FloatArray>(rows)
        repeat(rows) {
            val n = readInt()
            if (n < 0 || n > 20_000_000) throw IOException("Geçersiz etki haritası uzunluğu: $n")
            val row = FloatArray(n)
            for (k in row.indices) row[k] = readFloat()
            result.add(row)
        }
        return result
    }
}
