package com.formicarium.app.ui.live

import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.SimEvent
import com.formicarium.domain.model.SimulationTiming

/** Yönetmenin seçtiği çekim: olay, odaklanacak koloni, öncelik ve hedef zoom. */
data class CinematicShot(
    val eventId: Long,
    val colonyId: Long,
    val score: Int,
    val zoom: Float,
)

/**
 * v2.0 — sinematik yönetmenin saf karar katmanı. Dünyayı değiştirmez, yalnızca son bir sim
 * günü içinde gelen yeni olaylardan en anlamlısını seçer. Aynı olay listesi → aynı sonuç;
 * eşitlikte önce daha yeni tick, sonra daha büyük olay kimliği kazanır.
 */
object CinematicDirector {
    const val WINDOW_TICKS = SimulationTiming.TICKS_PER_DAY

    fun next(events: List<SimEvent>, afterEventId: Long, nowTick: Long): CinematicShot? {
        val windowStart = nowTick - WINDOW_TICKS
        val candidate = events.asSequence()
            .filter { it.id > afterEventId && it.tick >= windowStart }
            .mapNotNull { event ->
                val colonyId = event.colonyId ?: event.otherColonyId ?: return@mapNotNull null
                CinematicShot(event.id, colonyId, score(event.type), zoom(event.type))
            }
            .maxWithOrNull(compareBy<CinematicShot> { it.score }.thenBy { it.eventId })
        return candidate
    }

    fun score(type: EventType): Int = when (type) {
        EventType.WAR_STARTED, EventType.BATTLE -> 100
        EventType.QUEEN_DIED, EventType.SUCCESSION_QUEEN -> 90
        EventType.NUPTIAL_FLIGHT -> 80
        EventType.BORDER_SKIRMISH, EventType.FIRST_CONTACT -> 50
        EventType.DIAPAUSE_ENTERED, EventType.DIAPAUSE_EXITED -> 40
        EventType.TRUCE_SIGNED, EventType.WAR_ENDED -> 35
        EventType.APHID_FARM_ESTABLISHED, EventType.RESOURCE_DEPLETED -> 20
        else -> 5
    }

    fun zoom(type: EventType): Float = when (type) {
        EventType.WAR_STARTED, EventType.BATTLE -> 2.5f
        EventType.NUPTIAL_FLIGHT -> 2.0f
        EventType.DIAPAUSE_ENTERED, EventType.DIAPAUSE_EXITED -> 1.5f
        EventType.QUEEN_DIED, EventType.SUCCESSION_QUEEN, EventType.BORDER_SKIRMISH -> 2.2f
        else -> 1.6f
    }
}
