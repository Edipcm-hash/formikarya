package com.formicarium.simulation

import com.formicarium.domain.model.Ant
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.BroodCohort
import com.formicarium.domain.model.BroodStage
import com.formicarium.domain.model.CasteCounts
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.ColonyTraits
import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.EventImportance
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodPatch
import com.formicarium.domain.model.ForagingGround
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.NestArchitect
import com.formicarium.domain.model.PheromoneMap
import com.formicarium.domain.model.SimEvent
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.SpeciesProfile
import com.formicarium.domain.model.WorldConfig
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.rules.ColonyBiology
import com.formicarium.domain.rules.EnvironmentRules
import com.formicarium.domain.species.SpeciesCatalog
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Yeni bir dünyanın başlangıç koşullarını tohumlu RNG ile kurar.
 *
 * Altı koloni, türlerinin olgunluk hedeflerine göre küçük/orta ölçekli genç koloniler olarak
 * başlar. Başlangıç nüfusları sabit başlangıç koşuludur; ileriki günlerin nüfusu tamamen
 * simülasyon kurallarından türetilir.
 */
object WorldInitializer {
    private data class Starter(
        val queens: Int,
        val workers: Int,
        val soldiers: Int,
        val scouts: Int,
        val nurses: Int,
    ) {
        val nonQueenAdults: Int get() = workers + soldiers + scouts + nurses
    }

    // Kurucu koloni başlangıçları: altı türün farklı yaşam biçimlerini gözlenebilir kılmak için seçilmiş genç koloniler.
    private val starters: Map<SpeciesId, Starter> = mapOf(
        SpeciesId.MESSOR_BARBARUS to Starter(1, 150, 8, 7, 25),
        SpeciesId.CAMPONOTUS_LIGNIPERDA to Starter(1, 48, 3, 4, 10),
        SpeciesId.FORMICA_RUFA to Starter(2, 160, 0, 12, 32),
        SpeciesId.LASIUS_NIGER to Starter(1, 120, 0, 8, 26),
        SpeciesId.PHEIDOLE_PALLIDULA to Starter(1, 130, 14, 8, 24),
        SpeciesId.TETRAMORIUM_CAESPITUM to Starter(1, 110, 0, 7, 22),
    )

    fun create(seed: Long, config: WorldConfig = WorldConfig()): SimulationState {
        val rng = SplitMix64(seed)
        var nextId = 1L
        fun newId(): Long = nextId++

        val environment = EnvironmentState()
        EnvironmentRules.startDay(environment, CalendarRules.at(0), rng)

        val entrances = allocateEntrances(config)
        val patches = createPatches(config, entrances, rng, ::newId)
        val colonies = mutableListOf<Colony>()

        val speciesIds = SpeciesCatalog.all.map { it.id }
        val perSpecies = config.coloniesPerSpecies.coerceIn(1, 8)
        val colonySlots = speciesIds.size * perSpecies
        for (index in 0 until colonySlots) {
            val speciesId = speciesIds[index % speciesIds.size]
            val profile = SpeciesCatalog.require(speciesId)
            val starter = starters.getValue(speciesId)
            val traits = sampleTraits(profile, rng)
            val depthCm = rng.nextDoubleInRange(profile.nestDepthCm.first.toDouble(), profile.nestDepthCm.last.toDouble())
            val nest = NestArchitect.create(profile, depthCm, starter.nonQueenAdults, config.nestWidth, config.nestHeight)
            val pheromones = PheromoneMap(config.fieldWidth, config.fieldHeight)
            val counts = CasteCounts(
                queens = starter.queens,
                workers = starter.workers,
                soldiers = starter.soldiers,
                scouts = starter.scouts,
                nurses = starter.nurses,
            )
            val colony = Colony(
                id = newId(),
                profile = profile,
                entrance = entrances[index],
                nest = nest,
                pheromones = pheromones,
                traits = traits,
                counts = counts,
                foundedTick = 0,
                morale = 0.82,
                health = 0.95,
                stress = 0.10,
            )
            val queenCell = nest.representativeCell(ChamberType.QUEEN_CHAMBER)
                ?: GridPoint(nest.width / 2, nest.height / 2)
            repeat(starter.queens) {
                val queenAge = traits.queenLifespanDays * (0.08 + rng.nextDouble() * 0.12)
                colony.ants.add(
                    Ant(
                        id = newId(),
                        colonyId = colony.id,
                        role = AntRole.QUEEN,
                        ageDays = queenAge,
                        energy = 1.0,
                        task = AntTask.QUEEN,
                        position = queenCell,
                        health = 0.97,
                        carriedLoad = null,
                        fieldPosition = null,
                        representative = false,
                    ),
                )
            }
            addInitialBrood(colony, starter.queens, rng, ::newId)
            nest.refreshMicroclimate(
                surfaceTemperatureC = environment.airTemperatureC,
                deepTemperatureC = environment.deepSoilTemperatureC,
                surfaceHumidityPercent = environment.humidityPercent,
                deepHumidityPercent = (environment.humidityPercent + 14.0).coerceAtMost(96.0),
            )
            seedInitialFood(colony)
            colonies.add(colony)
        }

        val ids = colonies.map { it.id }
        for (colony in colonies) colony.ensureRivalEntries(ids)
        val ground = ForagingGround(config.fieldWidth, config.fieldHeight, patches, colonies.size)
        val world = WorldState(
            seed = seed,
            config = config,
            environment = environment,
            colonies = colonies,
            ground = ground,
            events = mutableListOf(),
            tick = 0,
            nextEntityId = nextId,
            lastDayIndex = 0,
            lastSimYear = 1,
        )
        seedInitialTensions(world)
        for (colony in colonies) RepresentativeSampler.ensure(world, colony, rng, config.focalAntsPerColony)
        for (colony in colonies) {
            world.emit(
                SimEvent(
                    id = world.newId(),
                    tick = 0,
                    type = EventType.COLONY_FOUNDED,
                    importance = EventImportance.INFO,
                    colonyId = colony.id,
                    data = mapOf("species" to colony.profile.binomial),
                ),
            )
            colony.stats.maxPopulation = colony.totalPopulation()
            colony.history.add(SimulationSnapshots.sample(colony, world.tick, 0))
        }
        return SimulationState(world = world, rngState = rng.state, carrySimSeconds = 0.0)
    }

    /**
     * v2.0 göçü: v1.4’ten gelen altı kolonili dünyayı silmeden 24 koloniye tamamlar. Eski
     * kolonilerin nüfusu, yuvaları, besinleri ve komşulukları korunur; yalnızca eksik 18 koloni
     * kendi yuva/örnek/tarihçe kayıtlarıyla eklenir. Yeni koloniler için ayrı ve deterministik
     * bir türetilmiş RNG kullanılır; motorun devam eden rastgelelik durumu değişmez.
     */
    fun upgradeToFullColonies(world: WorldState) {
        val speciesIds = SpeciesCatalog.all.map { it.id }
        val target = speciesIds.size * 4
        val oldCount = world.colonies.size
        if (oldCount >= target) return
        val rng = SplitMix64(world.seed xor 0x4C4F445F56323021L)
        val entrances = allocateEntrances(world.config.copy(coloniesPerSpecies = 4))
        val added = ArrayList<Colony>(target - oldCount)
        for (slot in oldCount until target) {
            val speciesId = speciesIds[slot % speciesIds.size]
            val profile = SpeciesCatalog.require(speciesId)
            val starter = starters.getValue(speciesId)
            val traits = sampleTraits(profile, rng)
            val depthCm = rng.nextDoubleInRange(profile.nestDepthCm.first.toDouble(), profile.nestDepthCm.last.toDouble())
            val nest = NestArchitect.create(profile, depthCm, starter.nonQueenAdults, world.config.nestWidth, world.config.nestHeight)
            val counts = CasteCounts(
                queens = starter.queens, workers = starter.workers, soldiers = starter.soldiers,
                scouts = starter.scouts, nurses = starter.nurses,
            )
            val colony = Colony(
                id = world.newId(), profile = profile, entrance = entrances[slot], nest = nest,
                pheromones = PheromoneMap(world.config.fieldWidth, world.config.fieldHeight),
                traits = traits, counts = counts, foundedTick = world.tick,
                morale = 0.82, health = 0.95, stress = 0.10,
            )
            val queenCell = nest.representativeCell(ChamberType.QUEEN_CHAMBER)
                ?: GridPoint(nest.width / 2, nest.height / 2)
            repeat(starter.queens) {
                colony.ants.add(
                    Ant(
                        id = world.newId(), colonyId = colony.id, role = AntRole.QUEEN,
                        ageDays = traits.queenLifespanDays * (0.08 + rng.nextDouble() * 0.12),
                        energy = 1.0, task = AntTask.QUEEN, position = queenCell, health = 0.97,
                        carriedLoad = null, fieldPosition = null, representative = false,
                    ),
                )
            }
            addInitialBrood(colony, starter.queens, rng) { world.newId() }
            nest.refreshMicroclimate(
                surfaceTemperatureC = world.environment.airTemperatureC,
                deepTemperatureC = world.environment.deepSoilTemperatureC,
                surfaceHumidityPercent = world.environment.humidityPercent,
                deepHumidityPercent = (world.environment.humidityPercent + 14.0).coerceAtMost(96.0),
            )
            seedInitialFood(colony)
            world.colonies.add(colony)
            added.add(colony)
        }
        val ids = world.colonies.map { it.id }
        for (colony in world.colonies) colony.ensureRivalEntries(ids)
        val maxDistance = hypot(
            (world.config.fieldWidth - 1).toDouble(),
            (world.config.fieldHeight - 1).toDouble(),
        ).coerceAtLeast(1.0)
        for (i in world.colonies.indices) {
            for (j in i + 1 until world.colonies.size) {
                if (i < oldCount && j < oldCount) continue
                val a = world.colonies[i]
                val b = world.colonies[j]
                val distance = hypot(
                    (a.entrance.x - b.entrance.x).toDouble(),
                    (a.entrance.y - b.entrance.y).toDouble(),
                )
                val proximity = (1.0 - distance / maxDistance).coerceIn(0.0, 1.0)
                val aggression = (a.profile.aggressionLevel + b.profile.aggressionLevel) / 20.0
                val initial = (0.03 + 0.28 * proximity.pow(1.3) * (0.35 + 0.85 * aggression)).coerceIn(0.025, 0.235)
                a.rivalryWith(b.id).hostility = initial
                b.rivalryWith(a.id).hostility = initial
            }
        }
        world.ground.ensureColonyCapacity(target)
        for (colony in added) {
            RepresentativeSampler.ensure(world, colony, rng, world.config.focalAntsPerColony)
            world.emit(
                SimEvent(
                    id = world.newId(), tick = world.tick, type = EventType.COLONY_FOUNDED,
                    importance = EventImportance.INFO, colonyId = colony.id,
                    data = mapOf("species" to colony.profile.binomial),
                ),
            )
            colony.stats.maxPopulation = colony.totalPopulation()
            colony.history.add(SimulationSnapshots.sample(colony, world.tick, 0))
        }
    }

    /**
     * v1.3: Komşuluk gerilimi sıfırdan başlamaz. Saha girişleri birbirine yakın ve saldırgan
     * türler ilk günden “gergin” komşular olarak doğar; sınır temasları bu eşikten büyür.
     * Bilinçli olarak RNG tüketmez, böylece dünya kurulumunun diğer determinstik akışı değişmez.
     */
    private fun seedInitialTensions(world: WorldState) {
        val maxDistance = hypot(
            (world.config.fieldWidth - 1).toDouble(),
            (world.config.fieldHeight - 1).toDouble(),
        ).coerceAtLeast(1.0)
        val colonies = world.colonies
        for (i in colonies.indices) {
            for (j in i + 1 until colonies.size) {
                val a = colonies[i]
                val b = colonies[j]
                val distance = hypot(
                    (a.entrance.x - b.entrance.x).toDouble(),
                    (a.entrance.y - b.entrance.y).toDouble(),
                )
                val proximity = (1.0 - distance / maxDistance).coerceIn(0.0, 1.0)
                val aggression = (a.profile.aggressionLevel + b.profile.aggressionLevel) / 20.0
                val initial = (0.03 + 0.28 * proximity.pow(1.3) * (0.35 + 0.85 * aggression)).coerceIn(0.025, 0.235)
                a.rivalryWith(b.id).hostility = initial
                b.rivalryWith(a.id).hostility = initial
            }
        }
    }

    private fun sampleTraits(profile: SpeciesProfile, rng: SplitMix64): ColonyTraits = ColonyTraits(
        maturePopulationTarget = rng.nextIntInRange(profile.colonySizeMature),
        workerLifespanDays = rng.nextIntInRange(profile.workerLifespanDays).toDouble(),
        soldierLifespanDays = profile.soldierLifespanDays?.let { rng.nextIntInRange(it).toDouble() },
        queenLifespanDays = rng.nextIntInRange(profile.queenLifespanYears).toDouble() * 365.0,
        eggRateCapacityPerDay = rng.nextIntInRange(profile.queenEggsPerDay).toDouble(),
        developmentDays = rng.nextIntInRange(profile.eggToWorkerDays).toDouble(),
    )

    private fun allocateEntrances(config: WorldConfig): List<FieldPoint> {
        val w = config.fieldWidth
        val h = config.fieldHeight
        val total = SpeciesCatalog.all.size * config.coloniesPerSpecies.coerceIn(1, 8)
        val fractions = if (total == 6) {
            listOf(
                0.10 to 0.20, 0.90 to 0.20, 0.10 to 0.80,
                0.90 to 0.80, 0.50 to 0.08, 0.50 to 0.92,
            )
        } else {
            // v2.0: 24 kolonili saha — 4 sütun × 6 satır, birbirine yakın “mahalle” kümeleri.
            val cols = 4
            val rows = (total + cols - 1) / cols
            (0 until total).map { slot ->
                val col = slot % cols
                val row = slot / cols
                val fx = 0.13 + col * 0.247
                val fy = 0.14 + row * (0.72 / (rows - 1).coerceAtLeast(1))
                fx to fy
            }
        }
        return fractions.map { (fx, fy) ->
            FieldPoint(
                (fx * (w - 1)).roundToInt().coerceIn(2, w - 3),
                (fy * (h - 1)).roundToInt().coerceIn(2, h - 3),
            )
        }
    }

    private fun createPatches(
        config: WorldConfig,
        entrances: List<FieldPoint>,
        rng: SplitMix64,
        newId: () -> Long,
    ): MutableList<FoodPatch> {
        val patches = mutableListOf<FoodPatch>()
        val specs = listOf(
            PatchSpec(FoodKind.SEEDS, 12_000.0, 18_000.0, 4_500.0, 6_750.0),
            PatchSpec(FoodKind.HONEYDEW, 10_000.0, 15_000.0, 3_800.0, 5_600.0),
            PatchSpec(FoodKind.PREY, 7_500.0, 11_500.0, 2_400.0, 3_800.0),
        )
        for (spec in specs) {
            repeat(3) {
                var position = FieldPoint(config.fieldWidth / 2, config.fieldHeight / 2)
                var tries = 0
                while (tries++ < 80) {
                    val candidate = FieldPoint(
                        2 + rng.nextInt((config.fieldWidth - 4).coerceAtLeast(1)),
                        2 + rng.nextInt((config.fieldHeight - 4).coerceAtLeast(1)),
                    )
                    val farFromEntrances = entrances.all { e -> hypot((e.x - candidate.x).toDouble(), (e.y - candidate.y).toDouble()) >= 3.0 }
                    val farFromPatches = patches.all { p -> hypot((p.position.x - candidate.x).toDouble(), (p.position.y - candidate.y).toDouble()) >= 2.0 }
                    if (farFromEntrances && farFromPatches) { position = candidate; break }
                }
                val capacity = rng.nextDoubleInRange(spec.capacityMin, spec.capacityMax)
                patches.add(
                    FoodPatch(
                        id = newId(),
                        kind = spec.kind,
                        position = position,
                        amountWde = capacity * 0.86,
                        capacityWde = capacity,
                        regenerationPerDay = rng.nextDoubleInRange(spec.regenMin, spec.regenMax),
                        expiresAtTick = com.formicarium.domain.model.FoodSpoilage.expiresAt(
                            spec.kind, com.formicarium.domain.model.Weather.CLEAR, 0L,
                        ),
                    ),
                )
            }
        }
        return patches
    }

    private data class PatchSpec(val kind: FoodKind, val capacityMin: Double, val capacityMax: Double, val regenMin: Double, val regenMax: Double)

    private fun addInitialBrood(colony: Colony, queenCount: Int, rng: SplitMix64, newId: () -> Long) {
        val profile = colony.profile
        val base = colony.traits.eggRateCapacityPerDay * queenCount
        val dev = colony.traits.developmentDays
        val eggShare = profile.stageShares.egg
        val larvaShare = profile.stageShares.larva
        val pupaShare = profile.stageShares.pupa

        fun add(stage: BroodStage, count: Int, effective: Double) {
            if (count <= 0) return
            colony.brood.add(
                BroodCohort(
                    id = newId(),
                    stage = stage,
                    ageDays = effective,
                    effectiveDevelopmentDays = effective,
                    count = count,
                    health = 0.95,
                ),
            )
        }

        val eggs = (base * 0.20).roundToInt().coerceIn(4, 150)
        val larvae = (base * 0.15).roundToInt().coerceIn(3, 100)
        val pupae = (base * 0.08).roundToInt().coerceIn(2, 60)
        add(BroodStage.EGG, eggs, (0.15 + 0.45 * rng.nextDouble()) * dev * eggShare)
        add(
            BroodStage.LARVA, larvae,
            dev * eggShare + (0.35 + 0.45 * rng.nextDouble()) * dev * larvaShare,
        )
        add(
            BroodStage.PUPA, pupae,
            dev * (eggShare + larvaShare) + (0.50 + 0.40 * rng.nextDouble()) * dev * pupaShare,
        )
    }

    private fun seedInitialFood(colony: Colony) {
        val daily = ColonyBiology.energyDemandPerDay(colony).coerceAtLeast(20.0)
        when (colony.profile.diet) {
            com.formicarium.domain.model.DietType.GRANIVORE -> {
                colony.food.seeds = daily * 18.0
                colony.food.prey = daily * 2.2
                colony.food.honeydew = daily * 0.2
            }
            com.formicarium.domain.model.DietType.HONEYDEW -> {
                colony.food.honeydew = daily * 7.5
                colony.food.prey = daily * 2.2
                colony.food.seeds = daily * 0.3
            }
            com.formicarium.domain.model.DietType.OMNIVORE -> {
                colony.food.honeydew = daily * 3.0
                colony.food.prey = daily * 3.0
                colony.food.seeds = daily * 2.5
            }
            com.formicarium.domain.model.DietType.CARNIVORE -> {
                colony.food.prey = daily * 10.0
                colony.food.honeydew = daily * 0.5
            }
            com.formicarium.domain.model.DietType.FUNGUS -> {
                colony.food.fungus = daily * 8.0
                colony.food.prey = daily * 0.5
            }
        }
        colony.food.clampToCapacity(colony.foodCapacityWde())
    }
}
