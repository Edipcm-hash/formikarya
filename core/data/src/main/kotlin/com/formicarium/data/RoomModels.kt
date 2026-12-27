package com.formicarium.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Index
import android.content.Context

/**
 * Yerel kayıt defteri: dünya durumunun sıkıştırılmış checkpoint'i + olay ve tarihçe jurnali.
 * Motor tick'lerinde değil, kontrolcünün belirlediği checkpoint anlarında yazılır.
 */
@Entity(tableName = "simulation_snapshot")
data class SimulationSnapshotEntity(
    @PrimaryKey val id: Int = 1,
    val tick: Long,
    val seed: Long,
    val savedAtEpochMs: Long,
    val formatVersion: Int,
    val checksumCrc32: String,
    val payload: ByteArray,
)

@Entity(tableName = "event_journal", indices = [Index("tick")])
data class EventJournalEntity(
    @PrimaryKey val id: Long,
    val tick: Long,
    val type: String,
    val importance: String,
    val colonyId: Long?,
    val otherColonyId: Long?,
    @ColumnInfo(name = "data_json") val dataJson: String,
    val savedAtEpochMs: Long,
)

/**
 * Uzun soluklu grafikler için gün başına bir satır. Domain'deki halka tampon bunu sınırlar;
 * veritabanı geçmişi yıllar boyunca koruyabilir.
 */
@Entity(tableName = "history_journal", primaryKeys = ["colonyId", "dayIndex"])
data class HistoryJournalEntity(
    val colonyId: Long,
    val dayIndex: Long,
    val tick: Long,
    val adults: Int,
    val brood: Int,
    val population: Int,
    val foodTotalWde: Double,
    val morale: Double,
    val health: Double,
    val territoryShare: Double,
)

@Dao
interface SimulationDao {
    @Query("SELECT * FROM simulation_snapshot WHERE id = 1")
    suspend fun snapshot(): SimulationSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSnapshot(snapshot: SimulationSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvents(events: List<EventJournalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(rows: List<HistoryJournalEntity>)

    @Query("SELECT * FROM event_journal ORDER BY tick DESC, id DESC LIMIT :limit")
    suspend fun recentEvents(limit: Int): List<EventJournalEntity>

    @Query("SELECT * FROM history_journal WHERE colonyId = :colonyId ORDER BY dayIndex ASC")
    suspend fun history(colonyId: Long): List<HistoryJournalEntity>

    @Query("SELECT COUNT(*) FROM event_journal")
    suspend fun eventCount(): Int

    @Query("DELETE FROM simulation_snapshot")
    suspend fun clearSnapshot()

    @Query("DELETE FROM event_journal")
    suspend fun clearEvents()

    @Query("DELETE FROM history_journal")
    suspend fun clearHistory()
}

@Database(
    entities = [SimulationSnapshotEntity::class, EventJournalEntity::class, HistoryJournalEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class FormicariumDatabase : RoomDatabase() {
    abstract fun simulationDao(): SimulationDao

    companion object {
        const val NAME = "formikarya.db"

        fun open(context: Context): FormicariumDatabase =
            Room.databaseBuilder(context.applicationContext, FormicariumDatabase::class.java, NAME)
                // v2.0: kullanıcı dünyası asla yıkıcı göçle silinmez. Şema değişiklikleri
                // açık Migration nesneleriyle yazılır; bilinmeyen sürüm veriyi koruyarak hata verir.
                .build()
    }
}
