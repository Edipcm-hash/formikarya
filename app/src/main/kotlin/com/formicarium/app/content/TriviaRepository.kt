package com.formicarium.app.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class TriviaFact(
    val id: Int,
    val textTr: String,
    val textEn: String,
    val source: String,
)

/**
 * Çevrimdışı karınca bilgileri. Veri kümesi uygulama paketinin içindedir; hiçbir ağ çağrısı yoktur.
 * Kayıtlar üretilirken yalnızca gerçek taksonomik adlar ve yayın bilgileri kullanılır; kaynak alanı
 * her kaydın nereden geldiğini taşır.
 */
class TriviaRepository(context: Context) {
    private val appContext = context.applicationContext
    private val mutex = Mutex()
    @Volatile private var cached: List<TriviaFact>? = null
    @Volatile private var cachedInteresting: List<TriviaFact>? = null

    suspend fun all(): List<TriviaFact> {
        cached?.let { return it }
        return mutex.withLock {
            cached ?: loadFromAsset().also { cached = it }
        }
    }

    /**
     * v1.4 — "Minik bilgiler" yalnızca insan için yazılmış ilginç notları gösterir; GBIF
     * taksonomi/yazar satırları bu akışın dışında tutulur. Tüm çevrimdışı arşiv [all] ile korunur.
     */
    suspend fun interesting(): List<TriviaFact> {
        cachedInteresting?.let { return it }
        val curated = all().filter { !it.source.startsWith("GBIF", ignoreCase = true) }
        cachedInteresting = curated
        return curated
    }

    private suspend fun loadFromAsset(): List<TriviaFact> = withContext(Dispatchers.IO) {
        val facts = ArrayList<TriviaFact>()
        for (assetName in listOf("trivia.tsv", "field_notes_v2.tsv")) {
            appContext.assets.open(assetName).bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    if (line.isBlank() || line.startsWith("#")) continue
                    val parts = line.split('\t', limit = 4)
                    if (parts.size < 4) continue
                    val id = parts[0].toIntOrNull() ?: continue
                    if (parts[1].isBlank() || parts[2].isBlank()) continue
                    facts.add(TriviaFact(id, parts[1], parts[2], parts[3]))
                }
            }
        }
        facts
    }
}
