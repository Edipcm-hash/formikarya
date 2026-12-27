package com.formicarium.domain.model

/**
 * Koloninin besin stokları. Tüm miktarlar işçi-günü eşdeğeri (WDE) cinsindendir.
 *
 * Bu ortak enerji birimi, farklı türlerin farklı besinleri (bal özü, tohum, av) nasıl kullandığını
 * aynı denklemlerle karşılaştırmayı sağlar. Biyolojik olarak doğrudan kalori değil, göreli metabolik yüktür.
 */
data class FoodInventory(
    var honeydew: Double = 0.0,
    var prey: Double = 0.0,
    var seeds: Double = 0.0,
    var fungus: Double = 0.0,
) {
    fun amount(kind: FoodKind): Double = when (kind) {
        FoodKind.HONEYDEW -> honeydew
        FoodKind.PREY -> prey
        FoodKind.SEEDS -> seeds
        FoodKind.FUNGUS -> fungus
    }

    fun add(kind: FoodKind, units: Double): Double {
        if (units <= 0.0) return 0.0
        return when (kind) {
            FoodKind.HONEYDEW -> { honeydew += units; units }
            FoodKind.PREY -> { prey += units; units }
            FoodKind.SEEDS -> { seeds += units; units }
            FoodKind.FUNGUS -> { fungus += units; units }
        }
    }

    /** Stoktan en fazla [units] kadar alır ve gerçekten alınan miktarı döndürür. */
    fun take(kind: FoodKind, units: Double): Double {
        if (units <= 0.0) return 0.0
        val taken = minOf(units, amount(kind).coerceAtLeast(0.0))
        when (kind) {
            FoodKind.HONEYDEW -> honeydew -= taken
            FoodKind.PREY -> prey -= taken
            FoodKind.SEEDS -> seeds -= taken
            FoodKind.FUNGUS -> fungus -= taken
        }
        return taken
    }

    fun total(): Double = honeydew + prey + seeds + fungus

    fun copyInventory(): FoodInventory = FoodInventory(honeydew, prey, seeds, fungus)

    /** Toplam stok [capacity] değerini aşarsa bütün kalemleri orantılı kısar (depo taşması). */
    fun clampToCapacity(capacity: Double) {
        val total = total()
        if (total > capacity && total > 0.0) {
            val factor = (capacity / total).coerceAtLeast(0.0)
            honeydew *= factor
            prey *= factor
            seeds *= factor
            fungus *= factor
        }
    }
}

/** Kolonideki gerçek birey sayıları. Üreme sınıfı dışındaki roller birbirinden ayrıktır. */
data class CasteCounts(
    var queens: Int = 0,
    var workers: Int = 0,
    var soldiers: Int = 0,
    var scouts: Int = 0,
    var nurses: Int = 0,
) {
    val adults: Int get() = queens + workers + soldiers + scouts + nurses
    val nonQueenWorkforce: Int get() = workers + soldiers + scouts + nurses

    fun count(role: AntRole): Int = when (role) {
        AntRole.QUEEN -> queens
        AntRole.WORKER -> workers
        AntRole.SOLDIER -> soldiers
        AntRole.SCOUT -> scouts
        AntRole.NURSE -> nurses
    }

    /** [role] için en fazla [requested] kadar birey çıkarır; çıkarılan sayıyı döndürür. */
    fun removeUpTo(role: AntRole, requested: Int): Int {
        if (requested <= 0) return 0
        val available = count(role)
        val removed = minOf(available, requested)
        when (role) {
            AntRole.QUEEN -> queens -= removed
            AntRole.WORKER -> workers -= removed
            AntRole.SOLDIER -> soldiers -= removed
            AntRole.SCOUT -> scouts -= removed
            AntRole.NURSE -> nurses -= removed
        }
        return removed
    }

    fun add(role: AntRole, amount: Int) {
        if (amount <= 0) return
        when (role) {
            AntRole.QUEEN -> queens += amount
            AntRole.WORKER -> workers += amount
            AntRole.SOLDIER -> soldiers += amount
            AntRole.SCOUT -> scouts += amount
            AntRole.NURSE -> nurses += amount
        }
    }
}
