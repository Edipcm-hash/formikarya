package com.formicarium.domain.model

import kotlin.math.max

/**
 * Bir koloninin dış ortam iz haritası. İki kanal tutar:
 *  - trail: başarılı toplayıcıların yiyecek yoluna bıraktığı iz (yeni işçileri kaynağa çeker)
 *  - alarm: tehlike/çatışma sırasında salınan uyarı izi (asker ve kaşifleri yönlendirir)
 *
 * Harita dış ortam koordinatlarındadır (yuva ızgarasından ayrıdır). Buharlaşma ve yayılma
 * günde bir kez toplu olarak uygulanır; her 3 dakikalık tick'te bütün ızgarayı taramak
 * gereksiz pil tüketimi olurdu.
 */
class PheromoneMap(val width: Int, val height: Int) {
    val trail: FloatArray = FloatArray(width * height)
    val alarm: FloatArray = FloatArray(width * height)

    private fun index(x: Int, y: Int): Int = y * width + x
    private fun inBounds(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height

    fun trailAt(x: Int, y: Int): Float = if (inBounds(x, y)) trail[index(x, y)] else 0f
    fun alarmAt(x: Int, y: Int): Float = if (inBounds(x, y)) alarm[index(x, y)] else 0f

    fun depositTrail(x: Int, y: Int, amount: Float) {
        if (amount <= 0f || !inBounds(x, y)) return
        val i = index(x, y)
        trail[i] = (trail[i] + amount).coerceAtMost(MAX_CONCENTRATION)
    }

    fun depositAlarm(x: Int, y: Int, amount: Float) {
        if (amount <= 0f || !inBounds(x, y)) return
        val i = index(x, y)
        alarm[i] = (alarm[i] + amount).coerceAtMost(MAX_CONCENTRATION)
    }

    fun strongestTrailAround(x: Int, y: Int, radius: Int = 1): Float {
        var best = 0f
        for (yy in (y - radius).coerceAtLeast(0)..(y + radius).coerceAtMost(height - 1)) {
            for (xx in (x - radius).coerceAtLeast(0)..(x + radius).coerceAtMost(width - 1)) {
                best = max(best, trail[index(xx, yy)])
            }
        }
        return best
    }

    fun totalTrail(): Double = trail.sumOf { it.toDouble() }
    fun totalAlarm(): Double = alarm.sumOf { it.toDouble() }

    /**
     * Günlük buharlaşma + difüzyon. Yeni değer = eski * tutunma oranı; komşu ortalamasıyla
     * [diffusion] oranında karıştırılır. İz ancak kaynak bulundukça yeniden salgılanır.
     */
    fun decayAndDiffuse(trailRetention: Float, alarmRetention: Float, diffusion: Float) {
        require(diffusion in 0f..0.25f) { "Difüzyon 0..0.25 arasında olmalıdır" }
        val newTrail = FloatArray(trail.size)
        val newAlarm = FloatArray(alarm.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val i = index(x, y)
                var neighborTrail = 0f
                var neighborAlarm = 0f
                if (x > 0) { neighborTrail += trail[i - 1]; neighborAlarm += alarm[i - 1] }
                if (x < width - 1) { neighborTrail += trail[i + 1]; neighborAlarm += alarm[i + 1] }
                if (y > 0) { neighborTrail += trail[i - width]; neighborAlarm += alarm[i - width] }
                if (y < height - 1) { neighborTrail += trail[i + width]; neighborAlarm += alarm[i + width] }
                val avgTrail = neighborTrail * 0.25f
                val avgAlarm = neighborAlarm * 0.25f
                newTrail[i] = ((trail[i] * (1f - diffusion) + avgTrail * diffusion) * trailRetention).coerceAtLeast(0f)
                newAlarm[i] = ((alarm[i] * (1f - diffusion) + avgAlarm * diffusion) * alarmRetention).coerceAtLeast(0f)
            }
        }
        newTrail.copyInto(trail)
        newAlarm.copyInto(alarm)
    }

    companion object {
        const val MAX_CONCENTRATION = 100f
        const val DEFAULT_TRAIL_RETENTION = 0.55f
        const val DEFAULT_ALARM_RETENTION = 0.35f
        const val DEFAULT_DIFFUSION = 0.12f
    }
}
