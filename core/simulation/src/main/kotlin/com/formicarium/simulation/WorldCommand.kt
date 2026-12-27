package com.formicarium.simulation

import com.formicarium.domain.model.FoodKind

/**
 * Formikarya 2.0 — UI'dan motora giden tek yazıcılı komutlar. UI artık mutable WorldState'i
 * doğrudan değiştirmez; komut controller'ın mutex korumalı yazma turunda uygulanır.
 */
sealed interface WorldCommand {
    /** Gözlemcinin canlı dünyada bıraktığı küçük besin. Gerçek yamaya sonraki tick'te dönüşür. */
    data class OfferFood(
        val kind: FoodKind,
        val x: Int,
        val y: Int,
        val amountWde: Double,
    ) : WorldCommand
}
