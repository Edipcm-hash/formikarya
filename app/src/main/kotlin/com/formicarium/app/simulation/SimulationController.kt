package com.formicarium.app.simulation

import com.formicarium.app.data.PreferencesStore
import com.formicarium.data.SimulationRepository
import com.formicarium.domain.model.ObservationRate
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.SimulationTiming
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodOffering
import com.formicarium.snapshot.FrameProjector
import com.formicarium.snapshot.WorldFrame
import com.formicarium.simulation.BatchCatchUp
import com.formicarium.simulation.SimulationEngine
import com.formicarium.simulation.SimulationState
import com.formicarium.simulation.WorldCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.yield
import kotlin.math.max

/**
 * UI'nin gördüğü gözlem durumu. [revision] her yeni motor adımında artar; böylece aynı mutable
 * dünya nesnesi üzerinde yapılan değişiklikler StateFlow'a bildirilir. Ekranlar yalnızca okur.
 */
data class AppUiState(
    val simulation: SimulationState? = null,
    val revision: Long = 0,
    val loading: Boolean = true,
    val catchUpRemainingTicks: Long = 0,
    val catchUpTotalTicks: Long = 0,
    val recoveredFromCorruption: Boolean = false,
    val offlineSummary: OfflineSummary? = null,
    val error: String? = null,
)

data class OfflineColonyChange(
    val colonyId: Long,
    val adultDelta: Int,
    val broodDelta: Int,
    val alive: Boolean,
)

/** v2.0 — “Sen yokken” özeti. Tick penceresindeki gerçek olaylardan ve nüfus farkından üretilir. */
data class OfflineSummary(
    val fromTick: Long,
    val toTick: Long,
    val simDays: Long,
    val totalTicks: Long,
    val colonies: List<OfflineColonyChange>,
    val warStarts: Int,
    val truces: Int,
    val nuptialFlights: Int,
    val queenDeaths: Int,
    val diapauseEntries: Int,
    val diapauseExits: Int,
)

/**
 * Motoru 20 Hz'lik gerçek zamanlı bir döngüde sürer ve kalıcı checkpoint'leri yönetir.
 *
 * Döngü uygulama süreci yaşadığı sürece çalışır; foreground service'in görevi süreci ayakta
 * tutmaktır. Süreç ölürse açılıştaki [loadAndCatchUp] son checkpoint'ten bu yana geçen gerçek
 * süreyi aynı deterministik motorla yakalar.
 */
class SimulationController(
    private val repository: SimulationRepository,
    private val preferences: PreferencesStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private val engine = SimulationEngine()
    private val mutex = Mutex()
    private var state: SimulationState? = null
    private var currentRate: ObservationRate = ObservationRate.TIME_LAPSE
    private var lastLoopNanos: Long = 0L
    private var lastCheckpointTick: Long = 0L
    private var lastCheckpointNanos: Long = 0L
    private var loopJob: Job? = null
    private var initialized = false
    private var appVisible = true

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()
    private val _frames = MutableStateFlow<WorldFrame?>(null)
    /** 2.0: UI/render için değişmez dünya kareleri. Eski ekranlar geçiş boyunca uiState kullanır. */
    val frames: StateFlow<WorldFrame?> = _frames.asStateFlow()

    fun initialize() {
        if (initialized) return
        initialized = true
        scope.launch { loadAndCatchUp() }
        scope.launch {
            _uiState.collect { ui ->
                ui.simulation?.let { _frames.value = FrameProjector.capture(it.world) }
            }
        }
        scope.launch {
            preferences.data.collect { if (it.rate != currentRate) currentRate = it.rate }
        }
        startLoop()
    }

    private fun startLoop() {
        loopJob?.cancel()
        lastLoopNanos = System.nanoTime()
        loopJob = scope.launch {
            while (isActive) {
                delay(50L)
                advanceRealtime()
            }
        }
    }

    /**
     * v2.0 pil/yaşam döngüsü: uygulama arka plana geçince tick döngüsü durur ve anlık checkpoint
     * alınır. Öne döndüğünde kayıttan catch-up çalışır; “sen yokken” dünyası aynen ilerler.
     */
    fun setAppVisible(visible: Boolean) {
        if (appVisible == visible) return
        appVisible = visible
        if (!visible) {
            loopJob?.cancel()
            loopJob = null
            requestCheckpoint()
        } else {
            scope.launch {
                loadAndCatchUp()
                startLoop()
            }
        }
    }

    private suspend fun loadAndCatchUp() {
        mutex.withLock {
            _uiState.update { it.copy(loading = true, error = null, catchUpRemainingTicks = 0, catchUpTotalTicks = 0, offlineSummary = null) }
            try {
                currentRate = preferences.data.first().rate
                val loaded = repository.loadOrCreate()
                var s = loaded.state
                val elapsedWall = max(0L, clock() - loaded.savedAtEpochMs)
                val plan = BatchCatchUp.plan(elapsedWall, currentRate, s.carrySimSeconds)
                val total = plan.ticksToRun
                val fromTick = s.tick
                val startAdults = s.world.colonies.associate { it.id to it.counts.adults }
                val startBrood = s.world.colonies.associate { it.id to it.broodCount }
                var lastEventId = s.world.events.maxOfOrNull { it.id } ?: 0L
                var warStarts = 0; var truces = 0; var nuptialFlights = 0
                var queenDeaths = 0; var diapauseEntries = 0; var diapauseExits = 0
                if (total > 0) {
                    // Büyük çevrimdışı aralıklar UI ipliğini ve diğer işleri boğmasın diye parçalı işlenir.
                    var remaining = total
                    _uiState.update {
                        it.copy(simulation = s, loading = false, catchUpTotalTicks = total, catchUpRemainingTicks = remaining)
                    }
                    while (remaining > 0) {
                        val step = minOf(remaining, CATCH_UP_CHUNK_TICKS)
                        s = engine.advance(s, step)
                        for (event in s.world.events) {
                            if (event.id <= lastEventId) continue
                            when (event.type) {
                                EventType.WAR_STARTED -> warStarts++
                                EventType.TRUCE_SIGNED -> truces++
                                EventType.NUPTIAL_FLIGHT -> nuptialFlights++
                                EventType.QUEEN_DIED -> queenDeaths++
                                EventType.DIAPAUSE_ENTERED -> diapauseEntries++
                                EventType.DIAPAUSE_EXITED -> diapauseExits++
                                else -> Unit
                            }
                        }
                        lastEventId = maxOf(lastEventId, s.world.events.maxOfOrNull { it.id } ?: lastEventId)
                        remaining -= step
                        _uiState.update {
                            it.copy(simulation = s, revision = it.revision + 1, catchUpRemainingTicks = remaining)
                        }
                        yield()
                    }
                    s = s.copy(carrySimSeconds = plan.carrySimSeconds)
                } else {
                    s = s.copy(carrySimSeconds = plan.carrySimSeconds)
                }
                val summary = if (total >= SimulationTiming.TICKS_PER_DAY) {
                    val changes = s.world.colonies.map { colony ->
                        OfflineColonyChange(
                            colonyId = colony.id,
                            adultDelta = colony.counts.adults - (startAdults[colony.id] ?: colony.counts.adults),
                            broodDelta = colony.broodCount - (startBrood[colony.id] ?: colony.broodCount),
                            alive = colony.alive,
                        )
                    }
                    OfflineSummary(
                        fromTick = fromTick, toTick = s.tick,
                        simDays = (s.tick - fromTick) / SimulationTiming.TICKS_PER_DAY,
                        totalTicks = total, colonies = changes,
                        warStarts = warStarts, truces = truces, nuptialFlights = nuptialFlights,
                        queenDeaths = queenDeaths, diapauseEntries = diapauseEntries, diapauseExits = diapauseExits,
                    )
                } else null
                state = s
                val nowNanos = System.nanoTime()
                lastLoopNanos = nowNanos
                lastCheckpointTick = s.tick
                lastCheckpointNanos = nowNanos
                repository.checkpoint(s, clock())
                _uiState.update {
                    it.copy(
                        simulation = s, revision = it.revision + 1, loading = false, error = null,
                        catchUpRemainingTicks = 0, catchUpTotalTicks = 0,
                        recoveredFromCorruption = loaded.saveRecoveredFromCorruption,
                        offlineSummary = summary,
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(loading = false, catchUpRemainingTicks = 0, catchUpTotalTicks = 0,
                        error = t.message ?: t::class.java.simpleName)
                }
            }
        }
    }

    /** Kullanıcı yalnızca gözlem hızını değiştirebilir; koloniye dokunulamaz. */
    fun setRate(rate: ObservationRate) {
        currentRate = rate
        scope.launch { preferences.setRate(rate) }
    }

    /**
     * Tek yazıcılı komut yolu. UI (ör. canlı dünyada besin bırakma) buradan istek gönderir;
     * uygulama motorun mutex'i içinde yapılır ve değişmez frame'e yansır.
     */
    fun submit(command: WorldCommand) {
        scope.launch {
            mutex.withLock {
                val current = state ?: return@withLock
                when (command) {
                    is WorldCommand.OfferFood -> current.world.ground.offerFood(
                        FoodOffering(command.kind, command.x, command.y, command.amountWde),
                    )
                }
                _uiState.update { it.copy(revision = it.revision + 1) }
                _frames.value = FrameProjector.capture(current.world)
            }
        }
    }

    fun offerFood(kind: FoodKind, x: Int, y: Int, amountWde: Double) =
        submit(WorldCommand.OfferFood(kind, x, y, amountWde))

    private suspend fun advanceRealtime() {
        mutex.withLock {
            val current = state ?: return
            val nowNanos = System.nanoTime()
            val elapsedMillis = (nowNanos - lastLoopNanos) / 1_000_000L
            lastLoopNanos = nowNanos
            if (elapsedMillis <= 0L) return
            val plan = BatchCatchUp.plan(elapsedMillis, currentRate, current.carrySimSeconds)
            var next = current.copy(carrySimSeconds = plan.carrySimSeconds)
            if (plan.ticksToRun > 0) {
                next = engine.advance(next, plan.ticksToRun)
            }
            state = next
            _uiState.update { it.copy(simulation = next, revision = it.revision + 1) }
            if (plan.ticksToRun > 0 && shouldCheckpoint(next, nowNanos)) {
                repository.checkpoint(next, clock())
                lastCheckpointTick = next.tick
                lastCheckpointNanos = nowNanos
            }
        }
    }

    private fun shouldCheckpoint(current: SimulationState, nowNanos: Long): Boolean =
        current.tick - lastCheckpointTick >= CHECKPOINT_TICK_INTERVAL ||
            nowNanos - lastCheckpointNanos >= CHECKPOINT_WALL_INTERVAL_NANOS

    /** WorkManager, servis kapanışı veya elle test için: sıradaki güvenli noktada checkpoint al. */
    suspend fun checkpointNow() {
        mutex.withLock {
            val current = state ?: return
            repository.checkpoint(current, clock())
            lastCheckpointTick = current.tick
            lastCheckpointNanos = System.nanoTime()
        }
    }

    fun requestCheckpoint() {
        scope.launch { runCatching { checkpointNow() } }
    }

    fun retry() {
        if (state != null) return
        scope.launch { loadAndCatchUp() }
    }

    fun dismissOfflineSummary() {
        _uiState.update { it.copy(offlineSummary = null) }
    }

    companion object {
        const val CATCH_UP_CHUNK_TICKS = 500L
        const val CHECKPOINT_TICK_INTERVAL = 480L
        const val CHECKPOINT_WALL_INTERVAL_NANOS = 20_000_000_000L
    }
}
