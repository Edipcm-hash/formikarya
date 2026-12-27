package com.formicarium.app.ui.live

import com.formicarium.domain.model.EventImportance
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.SimEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CinematicDirectorTest {
    private fun event(id: Long, type: EventType, tick: Long = 1000L) =
        SimEvent(id = id, tick = tick, type = type, importance = EventImportance.NOTABLE, colonyId = 7L)

    @Test
    fun `director chooses the most important new event deterministically`() {
        val events = listOf(
            event(1, EventType.BORDER_SKIRMISH),
            event(2, EventType.NUPTIAL_FLIGHT),
            event(3, EventType.WAR_STARTED),
        )
        val a = CinematicDirector.next(events, afterEventId = 0, nowTick = 1100)
        val b = CinematicDirector.next(events, afterEventId = 0, nowTick = 1100)
        assertEquals(a, b)
        assertEquals(3L, a?.eventId)
        assertEquals(2.5f, a?.zoom)
        assertTrue(CinematicDirector.score(EventType.WAR_STARTED) > CinematicDirector.score(EventType.BORDER_SKIRMISH))
    }

    @Test
    fun `old and already shown events are not repeated`() {
        val events = listOf(event(1, EventType.WAR_STARTED, tick = 100), event(2, EventType.NUPTIAL_FLIGHT, tick = 1000))
        assertNull(CinematicDirector.next(events, afterEventId = 2, nowTick = 1100))
        assertNull(CinematicDirector.next(listOf(event(3, EventType.WEATHER_CHANGED, tick = 100)), afterEventId = 0, nowTick = 1100))
    }
}
