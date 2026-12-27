package com.formicarium.app.ui.live

import android.content.Context
import android.media.MediaPlayer
import com.formicarium.app.R
import com.formicarium.domain.model.Weather
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * v2.0 — katmanlı çevre sesi. Beş kısa sentetik döngü (çırcır, rüzgâr, yağmur, kuş, yuva toprağı)
 * aynı MediaPlayer havuzunda düşük sesle çalar; hava, gün saati ve yakınlaştırmaya göre 2 saniyelik
 * doğrusal geçişle karışır. Yaşam döngüsü ve ses düğmesi ekran/AmbientSoundscape tarafından yönetilir.
 */
class AmbientSoundscape(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val layers: Map<String, MediaPlayer?> = linkedMapOf(
        "cricket" to create(context, R.raw.cricket_ambience),
        "wind" to create(context, R.raw.amb_wind_soft),
        "rain" to create(context, R.raw.amb_rain_soft),
        "birds" to create(context, R.raw.amb_dawn_birds),
        "nest" to create(context, R.raw.amb_nest_soil),
    )
    private val current = FloatArray(layers.size)
    private var rampJob: Job? = null
    private var volume = 1f
    private var released = false

    init {
        layers.values.forEach { player ->
            player?.let {
                it.isLooping = true
                it.setVolume(0f, 0f)
                runCatching { it.start() }
            }
        }
    }

    fun update(enabled: Boolean, weather: Weather, hour: Float, zoom: Float, nightFactor: Float) {
        if (released) return
        val night = nightFactor > 0.42f
        val rain = weather == Weather.RAIN || weather == Weather.SNOW
        val lull = hour < 1.0f || hour in 3.8f..5.4f
        val target = floatArrayOf(
            // cricket
            if (enabled && night) (if (lull) 0.10f else 0.52f) else 0f,
            // wind
            if (!enabled) 0f else if (lull) 0.07f else if (rain) 0.12f else 0.32f,
            // rain
            if (enabled && rain) (if (lull) 0.08f else 0.52f) else 0f,
            // birds: only waking hours, quiet and distant
            if (enabled && !night && !rain && hour in 4.2f..19.5f) (if (hour < 8.5f) 0.42f else 0.18f) else 0f,
            // nest: only when zoomed deep into the cutaway
            if (enabled && zoom >= 2.5f) 0.46f else 0f,
        )
        rampTo(target)
    }

    private fun rampTo(target: FloatArray) {
        rampJob?.cancel()
        val start = current.copyOf()
        rampJob = scope.launch {
            for (step in 1..10) {
                delay(200)
                if (released) return@launch
                for (i in current.indices) current[i] = start[i] + (target[i] - start[i]) * step / 10f
                applyVolumes()
            }
        }
    }

    private fun applyVolumes() {
        var i = 0
        for (player in layers.values) {
            val v = (current[i] * volume).coerceIn(0f, 1f)
            player?.let { runCatching { it.setVolume(v, v) } }
            i++
        }
    }

    /** Uygulama arka plana geçince çalar durur; öne gelince aynı konumdan sürer. */
    fun pause() {
        layers.values.forEach { it?.let { player -> runCatching { player.pause() } } }
    }

    fun resume() {
        if (released) return
        layers.values.forEach { it?.let { player -> runCatching { if (!player.isPlaying) player.start() } } }
    }

    fun release() {
        released = true
        rampJob?.cancel()
        scope.cancel()
        layers.values.forEach { player ->
            player?.let { runCatching { it.stop() }; it.release() }
        }
    }

    private fun create(context: Context, resId: Int): MediaPlayer? =
        runCatching { MediaPlayer.create(context.applicationContext, resId) }.getOrNull()
}
