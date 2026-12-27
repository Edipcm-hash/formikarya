package com.formicarium.simulation

import java.security.MessageDigest
import java.util.Locale

/**
 * Determinizm testleri ve senkronizasyon doğrulaması için durumun kanonik SHA-256 özeti.
 * Üretim mantığına etkisi yoktur; yalnızca kalıcı durumun okunabilir bir özetini üretir.
 */
object SimulationFingerprint {
    fun digest(state: SimulationState): String {
        val sb = StringBuilder(8192)
        val w = state.world
        sb.append("v=1;tick=").append(w.tick).append(";rng=").append(state.rngState)
            .append(";carry=").append(String.format(Locale.ROOT, "%.6f", state.carrySimSeconds))
            .append(";seed=").append(w.seed).append(";nextId=").append(w.nextEntityId)
            .append(";env=").append(w.environment.dayOfYear).append(',')
            .append(w.environment.season).append(',').append(w.environment.weather).append(',')
            .append(fmt(w.environment.airTemperatureC)).append(',').append(fmt(w.environment.humidityPercent)).append(';')
        for (c in w.colonies) {
            sb.append("C").append(c.id).append(':').append(c.alive).append(',').append(c.status).append(',')
                .append(c.counts.queens).append(',').append(c.counts.workers).append(',').append(c.counts.soldiers).append(',')
                .append(c.counts.scouts).append(',').append(c.counts.nurses).append(',')
                .append(fmt(c.food.honeydew)).append(',').append(fmt(c.food.prey)).append(',')
                .append(fmt(c.food.seeds)).append(',').append(fmt(c.food.fungus)).append(',')
                .append(fmt(c.morale)).append(',').append(fmt(c.health)).append(',').append(fmt(c.stress)).append(',')
                .append(c.infection.type).append(',').append(fmt(c.infection.load)).append(',')
                .append(fmt(c.middenLoad)).append(',').append(fmt(c.pendingEggs)).append(',')
                .append(fmt(c.territoryShare)).append(',').append(c.nest.countAll()).append(',').append(c.brood.size).append(',')
                .append(c.history.size).append(',').append(c.stats.births).append(',').append(c.stats.deathsNatural).append(';')
            for (b in c.brood) sb.append("B").append(b.id).append(',').append(b.stage).append(',').append(fmt(b.ageDays)).append(',').append(fmt(b.effectiveDevelopmentDays)).append(',').append(b.count).append(',').append(fmt(b.health)).append(';')
            for (a in c.ants) sb.append("A").append(a.id).append(',').append(a.role).append(',').append(fmt(a.ageDays)).append(',').append(fmt(a.health)).append(',').append(fmt(a.energy)).append(',').append(a.task).append(',').append(a.position.x).append(',').append(a.position.y).append(',')
                .append(a.carriedLoad?.kind).append(',').append(fmt(a.carriedLoad?.amountWde ?: 0.0)).append(',').append(a.representative).append(';')
            for (p in c.pheromones.trail) sb.append(p.toRawBits().toUInt().toString(16)).append(',')
            sb.append(';')
        }
        for (p in w.ground.patches) sb.append("P").append(p.id).append(',').append(p.kind).append(',').append(fmt(p.amountWde)).append(';')
        sb.append("ev=").append(w.events.size).append(',').append(w.events.lastOrNull()?.id ?: 0).append(';')
        val bytes = MessageDigest.getInstance("SHA-256").digest(sb.toString().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    private fun fmt(v: Double): String = String.format(Locale.ROOT, "%.5f", v)
}
