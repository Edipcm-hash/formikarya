package com.formicarium.data

import android.content.Context
import androidx.room.withTransaction
import com.formicarium.domain.model.ColonySample
import com.formicarium.domain.model.SimEvent
import com.formicarium.simulation.SimulationState
import com.formicarium.simulation.WorldInitializer
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.zip.CRC32

/**
 * Room üzerindeki tek veri erişim noktası. Dünya durumu tamamen çözülebilir tek bir
 * sıkıştırılmış checkpoint olarak saklanır; olay ve tarihçe satırları ayrıca jurnale eklenir.
 * Motor tick başına değil, kontrolcünün checkpoint çağrılarında veritabanına dokunur.
 */
class SimulationRepository(
    private val context: Context,
    val database: FormicariumDatabase,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private val dao = database.simulationDao()

    data class Loaded(
        val state: SimulationState,
        val savedAtEpochMs: Long,
        val wasNew: Boolean,
        val saveRecoveredFromCorruption: Boolean,
    )

    /**
     * Kayıt varsa çözer. Kayıt yoksa veya bozuksa yeni, tohumlu bir dünya kurar ve hemen kaydeder.
     */
    suspend fun loadOrCreate(): Loaded {
        val snapshot = dao.snapshot()
        if (snapshot != null) {
            try {
                val state = SimulationStateCodec.decode(snapshot.payload)
                return Loaded(state, snapshot.savedAtEpochMs, wasNew = false, saveRecoveredFromCorruption = false)
            } catch (_: IllegalArgumentException) {
                // Bozuk kayıt sessizce yarım uygulanmaz; yeni dünyaya dönülür ve durum açıkça işaretlenir.
            }
        }
                val state = WorldInitializer.create(
                    seed = clock() xor 0x464F524D49434152L,
                    config = com.formicarium.domain.model.WorldConfig(coloniesPerSpecies = 4),
                )
        checkpoint(state, savedAtEpochMs = clock())
        return Loaded(state, clock(), wasNew = true, saveRecoveredFromCorruption = snapshot != null)
    }

    /**
     * Durumu tek transaction içinde kaydeder: checkpoint, yeni olaylar (IGNORE) ve günlük
     * tarihçe satırları (REPLACE). Aynı olayların ikinci kez yazılması zarar vermez.
     */
    suspend fun checkpoint(state: SimulationState, savedAtEpochMs: Long = clock()) {
        val payload = SimulationStateCodec.encode(state)
        val crc = CRC32().also { it.update(payload) }.value.toString(16)
        val w = state.world
        val snapshot = SimulationSnapshotEntity(
            id = 1, tick = w.tick, seed = w.seed, savedAtEpochMs = savedAtEpochMs,
            formatVersion = SimulationStateCodec.VERSION, checksumCrc32 = crc, payload = payload,
        )
        val newEvents = w.events.takeLast(250).map { it.toJournal(savedAtEpochMs) }
        val historyRows = buildList {
            for (colony in w.colonies) {
                for (sample in colony.history.takeLast(30)) add(sample.toJournal(colony.id))
            }
        }
        database.withTransaction {
            dao.putSnapshot(snapshot)
            if (newEvents.isNotEmpty()) dao.insertEvents(newEvents)
            if (historyRows.isNotEmpty()) dao.insertHistory(historyRows)
        }
    }

    suspend fun recentEvents(limit: Int = 100): List<EventJournalEntity> = dao.recentEvents(limit)

    suspend fun history(colonyId: Long): List<HistoryJournalEntity> = dao.history(colonyId)

    suspend fun eventCount(): Int = dao.eventCount()

    /** Yalnızca test/onarım için: bütün kalıcı veriyi temizler. */
    suspend fun wipeForTests() {
        database.withTransaction {
            dao.clearSnapshot(); dao.clearEvents(); dao.clearHistory()
        }
    }

    private fun SimEvent.toJournal(savedAt: Long) = EventJournalEntity(
        id = id, tick = tick, type = type.name, importance = importance.name,
        colonyId = colonyId, otherColonyId = otherColonyId, dataJson = JSONObject(data as Map<*, *>).toString(),
        savedAtEpochMs = savedAt,
    )

    private fun ColonySample.toJournal(colonyId: Long) = HistoryJournalEntity(
        colonyId = colonyId, dayIndex = dayIndex, tick = tick, adults = adults, brood = brood,
        population = population, foodTotalWde = foodTotalWde, morale = morale, health = health,
        territoryShare = territoryShare,
    )
}
