package com.example.gymtracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

/** Badges from history: streaks, counts, new bests, plates, times of day, and when each was earned. */
class AchievementsTest {

    private fun set(w: String, r: String) = SetEntry(setNumber = 1, weight = w, reps = r, intensityType = "NORMAL", isCompleted = true)

    /** A workout ending at [hour]:00 on day [day] of a fixed month, lasting an hour. */
    private fun at(day: Int, hour: Int = 18) = Calendar.getInstance().apply {
        set(2026, Calendar.MARCH, 1, hour, 0, 0); set(Calendar.MILLISECOND, 0); add(Calendar.DAY_OF_YEAR, day)
    }.timeInMillis

    private fun workout(id: Long, vararg exercises: ExerciseEntry) = CompletedWorkout(
        id = id, splitTitle = "Day", dateKey = "", displayDate = "", durationSeconds = 3600,
        bodyWeightKg = 80f, photoPath = null, skippedExercises = emptyList(), exercises = exercises.toList()
    )

    private fun squat(w: String, r: String = "5") = ExerciseEntry("Back Squat", "Quads", sets = listOf(set(w, r)))

    private fun of(list: List<BadgeProgress>, f: BadgeFamily) = list.first { it.family == f }

    @Test
    fun workoutsAndStreak_countWeeksNotDays() {
        Locale.setDefault(Locale.US)
        // Ten workouts over five weeks in a row (two a week), then a week off, then one more.
        val days = listOf(0, 2, 7, 9, 14, 16, 21, 23, 28, 30, 42)
        val history = days.map { workout(at(it), squat("50")) }
        val p = computeAchievements(history.shuffled(), weeklyGoal = 2)
        assertEquals(11, of(p, BadgeFamily.WORKOUTS).value)
        assertEquals(history[9].id, of(p, BadgeFamily.WORKOUTS).earnedAt[0]) // the 10th workout
        assertEquals(5, of(p, BadgeFamily.STREAK).value) // the longest run, not the current one
        assertNotNull(of(p, BadgeFamily.STREAK).earnedAt[0])
        assertEquals(5, of(p, BadgeFamily.PERFECT_WEEKS).value)
    }

    @Test
    fun newBests_oneAWorkout_neverTheFirstTime() {
        val history = listOf(
            workout(at(0), squat("100")),               // first time: nothing to beat
            workout(at(2), squat("100")),               // same: no
            workout(at(4), squat("105")),               // best
            workout(at(6), squat("110"), ExerciseEntry("Pull-up", "Back", sets = listOf(set("", "8")), type = ExerciseType.BODYWEIGHT))
        )
        val p = computeAchievements(history, weeklyGoal = 3)
        assertEquals(2, of(p, BadgeFamily.BESTS).value)
        assertEquals(history[2].id, of(p, BadgeFamily.BESTS).earnedAt[0])
    }

    @Test
    fun plates_followTheUnit() {
        val history = listOf(workout(at(0), squat("102.1")))
        assertEquals(2, of(computeAchievements(history, 3, WeightUnit.KG), BadgeFamily.PLATES).value)
        // 225 lb is 102.06 kg: two plates a side in pounds too.
        assertEquals(2, of(computeAchievements(history, 3, WeightUnit.LB), BadgeFamily.PLATES).value)
        // Dumbbells don't count.
        val db = listOf(workout(at(0), ExerciseEntry("Dumbbell Bench Press", "Chest", sets = listOf(set("60", "5")))))
        assertEquals(0, of(computeAchievements(db, 3), BadgeFamily.PLATES).value)
    }

    @Test
    fun timeOfDay_usesTheStart() {
        // Ends 8:30 after an hour: started 7:30, an early bird. Ends 22:00: started 21:00, a night owl.
        val early = workout(at(0, 8) + 30 * 60_000L, squat("50"))
        val night = workout(at(1, 22), squat("50"))
        val p = computeAchievements(listOf(early, night), 3)
        assertEquals(1, of(p, BadgeFamily.EARLY_BIRD).value)
        assertEquals(1, of(p, BadgeFamily.NIGHT_OWL).value)
    }

    @Test
    fun theNewestWorkout_earnsWhatItCrossed() {
        val history = (0 until 10).map { workout(at(it * 2), squat("50")) }
        val badges = badgesEarnedBy(history.last(), history, 3)
        assertTrue(Badge(BadgeFamily.WORKOUTS, 0) in badges)
        assertTrue(badgesEarnedBy(history[8], history.dropLast(1), 3).none { it.family == BadgeFamily.WORKOUTS })
    }

    @Test
    fun ids_roundTrip_andUnknownOnesAreDropped() {
        val b = Badge(BadgeFamily.PLATES, 2)
        assertEquals(b, badgeOf(b.id))
        assertNull(badgeOf("FUTURE:0"))
        assertNull(badgeOf("PLATES:9"))
    }

    @Test
    fun accents_unlockWithTheirBadge() {
        val none = computeAchievements(emptyList(), 3)
        assertTrue(AccentColor.ORANGE.isUnlocked(none))
        assertTrue(AccentColor.entries.drop(1).none { it.isUnlocked(none) })
        val ten = computeAchievements((0 until 10).map { workout(at(it * 2), squat("50")) }, 3)
        assertTrue(AccentColor.BLUE.isUnlocked(ten))
        // The developer has every colour, badges or not.
        assertTrue(AccentColor.entries.all { it.isUnlocked(none, developer = true) })
    }
}
