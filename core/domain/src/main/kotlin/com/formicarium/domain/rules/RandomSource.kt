package com.formicarium.domain.rules

/**
 * Saf domain kurallarının deterministik rastgelelik için kullandığı dar arayüz.
 * Üretimde SplitMix64, testlerde sabit bir sahte kaynak kullanılabilir.
 */
fun interface RandomSource {
    /** [0.0, 1.0) aralığında değer üretir. */
    fun nextDouble(): Double
}
