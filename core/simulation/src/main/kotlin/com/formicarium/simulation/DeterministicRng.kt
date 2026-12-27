package com.formicarium.simulation

import com.formicarium.domain.rules.RandomSource

/**
 * SplitMix64: küçük durumlu, hızlı ve platformdan bağımsız deterministik üreteç.
 * Durum tek bir Long olduğu için Room'da tek sütunda saklanabilir.
 */
class SplitMix64(seed: Long) : RandomSource {
    var state: Long = seed
        private set

    fun nextLong(): Long {
        state += GOLDEN_GAMMA
        var z = state
        z = (z xor (z ushr 30)) * MIX_1
        z = (z xor (z ushr 27)) * MIX_2
        return z xor (z ushr 31)
    }

    override fun nextDouble(): Double = (nextLong() ushr 11) * DOUBLE_UNIT

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound pozitif olmalıdır" }
        return (nextDouble() * bound).toInt().coerceIn(0, bound - 1)
    }

    fun nextIntInRange(range: IntRange): Int = range.first + nextInt(range.last - range.first + 1)

    fun nextDoubleInRange(min: Double, max: Double): Double = min + (max - min) * nextDouble()

    fun nextBoolean(): Boolean = (nextLong() and 1L) != 0L

    companion object {
        private const val GOLDEN_GAMMA: Long = -7046029254386353131L // 0x9E3779B97F4A7C15
        private const val MIX_1: Long = -4658895280553007687L       // 0xBF58476D1CE4E5B9
        private const val MIX_2: Long = -7723592293110705685L       // 0x94D049BB133111EB
        private const val DOUBLE_UNIT: Double = 1.0 / (1L shl 53)
    }
}
