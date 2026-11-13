package com.example.gymtracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Today's coach card: in full the first day, folded to a line after. */
class CoachSeenTest {
    private val hour = 60 * 60 * 1000L

    @Test
    fun fullOnTheFirstDay_foldedAfter() {
        val now = 1_800_000_000_000L
        assertFalse(CoachSeen.folded(null, now))
        assertFalse(CoachSeen.folded(now - 3 * hour, now))
        assertTrue(CoachSeen.folded(now - 21 * hour, now))
    }

    @Test
    fun aLighterWeekDueKeepsItsKeyAsTheWeeksGoUp() {
        assertEquals(CoachSeen.keyOf(CoachTip.DeloadDue(11)), CoachSeen.keyOf(CoachTip.DeloadDue(12)))
    }
}
