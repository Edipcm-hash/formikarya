package com.formicarium.domain

import com.formicarium.domain.model.Rivalry
import com.formicarium.domain.model.RivalryPhase
import org.junit.Assert.assertEquals
import org.junit.Test

class DiplomacyRulesTest {
    @Test
    fun `rivalry phase follows hostility thresholds and truce overrides skirmish`() {
        val r = Rivalry()
        assertEquals(RivalryPhase.PEACE, r.phaseAt(0))
        r.hostility = Rivalry.TENSION_THRESHOLD
        assertEquals(RivalryPhase.TENSION, r.phaseAt(0))
        r.hostility = Rivalry.SKIRMISH_THRESHOLD
        assertEquals(RivalryPhase.SKIRMISH, r.phaseAt(0))
        r.truceUntilTick = 1_000
        assertEquals(RivalryPhase.TRUCE, r.phaseAt(500))
        assertEquals(RivalryPhase.SKIRMISH, r.phaseAt(1_000))
        r.activeWar = true
        assertEquals(RivalryPhase.WAR, r.phaseAt(500))
    }

    @Test
    fun `truce remaining days rounds up to the day boundary`() {
        val day = 480L
        val r = Rivalry(truceUntilTick = 10 * day + 1)
        assertEquals(10, r.truceDaysRemaining(1))
        assertEquals(1, r.truceDaysRemaining(9 * day + 2))
        assertEquals(0, r.truceDaysRemaining(10 * day + 1))
        assertEquals(0, r.truceDaysRemaining(20 * day))
    }
}
