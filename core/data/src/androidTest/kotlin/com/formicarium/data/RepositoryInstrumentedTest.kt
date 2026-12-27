package com.formicarium.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.formicarium.simulation.SimulationEngine
import com.formicarium.simulation.SimulationFingerprint
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking

/**
 * Gerçek Android SQLite/Room üzerinde checkpoint + jurnal davranışını doğrular.
 * JVM kodek testleri bellek içi eşitliği ölçer; bu test kalıcılık katmanının cihazdaki
 * transaction, şema ve sorgularını kapsar.
 */
@RunWith(AndroidJUnit4::class)
class RepositoryInstrumentedTest {
    private lateinit var context: Context
    private lateinit var database: FormicariumDatabase
    private val engine = SimulationEngine()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, FormicariumDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun freshWorldIsSavedAndLoadsWithSameFingerprint() = runBlocking {
        var now = 1_800_000_000_000L
        val repository = SimulationRepository(context, database) { now }
        val fresh = repository.loadOrCreate()
        assertTrue(fresh.wasNew)
        assertFalse(fresh.saveRecoveredFromCorruption)
        assertEquals(24, fresh.state.world.colonies.size)
        assertEquals(24, fresh.state.world.events.count { it.type.name == "COLONY_FOUNDED" })

        val second = repository.loadOrCreate()
        assertFalse(second.wasNew)
        assertFalse(second.saveRecoveredFromCorruption)
        assertEquals(fresh.savedAtEpochMs, second.savedAtEpochMs)
        assertEquals(SimulationFingerprint.digest(fresh.state), SimulationFingerprint.digest(second.state))

        val snapshot = database.simulationDao().snapshot()!!
        assertEquals(fresh.state.tick, snapshot.tick)
        assertEquals(fresh.state.world.seed, snapshot.seed)
        assertEquals(SimulationStateCodec.VERSION, snapshot.formatVersion)
        assertTrue(snapshot.payload.isNotEmpty())
        assertTrue(snapshot.checksumCrc32.isNotBlank())

        assertTrue(repository.eventCount() >= 24)
        for (colony in fresh.state.world.colonies) {
            assertTrue(repository.history(colony.id).isNotEmpty())
        }
    }

    @Test
    fun checkpointJournalsNewEventsAndHistoryWithoutDuplicates() = runBlocking {
        var now = 1_810_000_000_000L
        val repository = SimulationRepository(context, database) { now }
        val loaded = repository.loadOrCreate()
        var state = engine.advance(loaded.state, 480L) // bir sim günü
        now += 60_000L
        repository.checkpoint(state, now)
        val eventsAfterDay = repository.eventCount()
        val historyAfterDay = repository.history(state.world.colonies.first().id).size
        assertTrue(eventsAfterDay >= 24)
        assertTrue(historyAfterDay >= 2)

        // Aynı durumun ikinci kez yazılması olayları çoğaltmamalı; tarihçe satırı REPLACE edilmeli.
        repository.checkpoint(state, now + 1_000L)
        assertEquals(eventsAfterDay, repository.eventCount())
        assertEquals(historyAfterDay, repository.history(state.world.colonies.first().id).size)

        // Yeni gün: hem durum hem tarihçe ilerler.
        state = engine.advance(state, 480L)
        now += 120_000L
        repository.checkpoint(state, now)
        assertTrue(repository.eventCount() >= eventsAfterDay)
        assertTrue(repository.history(state.world.colonies.first().id).size >= historyAfterDay)

        val reloaded = repository.loadOrCreate()
        assertFalse(reloaded.wasNew)
        assertEquals(now, reloaded.savedAtEpochMs)
        assertEquals(SimulationFingerprint.digest(state), SimulationFingerprint.digest(reloaded.state))
    }

    @Test
    fun corruptSnapshotIsRejectedAndReplacedByFreshWorld() = runBlocking {
        val repository = SimulationRepository(context, database) { 1_820_000_000_000L }
        repository.loadOrCreate()
        val original = database.simulationDao().snapshot()!!
        database.simulationDao().putSnapshot(original.copy(payload = byteArrayOf(1, 2, 3, 4, 5)))

        val recovered = repository.loadOrCreate()
        assertTrue(recovered.wasNew)
        assertTrue(recovered.saveRecoveredFromCorruption)
        assertEquals(0L, recovered.state.tick)
        assertEquals(24, recovered.state.world.colonies.size)
        val newSnapshot = database.simulationDao().snapshot()!!
        assertEquals(0L, newSnapshot.tick)
        assertTrue(newSnapshot.payload.size > 5)
    }

    @Test
    fun wipeForTestsClearsAllThreeTables() = runBlocking {
        val repository = SimulationRepository(context, database) { 1_830_000_000_000L }
        repository.loadOrCreate()
        assertTrue(database.simulationDao().snapshot() != null)
        repository.wipeForTests()
        assertEquals(null, database.simulationDao().snapshot())
        assertEquals(0, database.simulationDao().eventCount())
        assertTrue(database.simulationDao().recentEvents(10).isEmpty())
    }
}
