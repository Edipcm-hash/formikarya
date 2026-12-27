package com.formicarium.simulation

import com.formicarium.domain.model.WorldState

/**
 * Motorun kalıcı durumu. [world] gözlemlenebilir dünyayı, [rngState] deterministik rastgelelik
 * durumunu, [carrySimSeconds] ise henüz tick'e dönüşmemiş sim saniyesi artığını taşır.
 */
data class SimulationState(
    val world: WorldState,
    val rngState: Long,
    val carrySimSeconds: Double = 0.0,
) {
    val tick: Long get() = world.tick
}
