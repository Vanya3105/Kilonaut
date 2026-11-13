package com.example.gymtracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Progress's "+X kg in 3 months" / "since you started". */
class LiftHighlightsTest {
    private val day = 86_400_000L
    private val now = 1_800_000_000_000L
    private fun session(daysAgo: Int, oneRm: Float) =
        ExerciseSession(now - daysAgo * day, "Push", "", emptyList(), oneRm, oneRm, 0f, false)

    @Test
    fun againstThreeMonthsAgo_whenThereIsAnEarlierSession() {
        val gain = liftGain(listOf(session(2, 110f), session(40, 105f), session(120, 100f), session(200, 90f)), now)!!
        assertEquals(10f, gain.kg, 0.01f) // best 110 vs the best before 91 days (100)
        assertTrue(!gain.sinceStart)
    }

    @Test
    fun sinceTheFirstSession_whenAllAreRecent() {
        val gain = liftGain(listOf(session(2, 110f), session(30, 97.5f)), now)!!
        assertEquals(12.5f, gain.kg, 0.01f)
        assertTrue(gain.sinceStart)
    }

    @Test
    fun noGain_forOneSessionOrNoWeight() {
        assertNull(liftGain(listOf(session(2, 110f)), now))
        assertNull(liftGain(listOf(session(2, 0f), session(9, 0f)), now))
    }
}
