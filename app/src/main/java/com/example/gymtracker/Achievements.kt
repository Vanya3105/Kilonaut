package com.example.gymtracker

import androidx.compose.runtime.Immutable
import java.util.Calendar

/*
 * Achievements: badges earned from the workouts you've logged, worked out from history every time
 * (so an update hands out what you'd already earned, and an import or a deleted workout counts as it
 * should). Each family has tiers, bronze to diamond; some tiers unlock an accent colour or an app
 * icon. Rewards are only looks, never features: training less mustn't make the app worse.
 */

enum class BadgeFamily(val tiers: List<Int>) {
    /** Longest run of weeks with a workout. Weeks, not days: rest days are part of training. */
    STREAK(listOf(4, 12, 26, 52)),
    WORKOUTS(listOf(10, 50, 100, 250, 500)),
    /** Workouts where an exercise beat its earlier best (one per exercise, as History's trophies count). */
    BESTS(listOf(1, 25, 100, 250)),
    /** Weeks with as many workouts as the plan has days. */
    PERFECT_WEEKS(listOf(1, 4, 12, 26)),
    /** Total weight lifted in work sets, in tonnes (1,000 kg, whatever unit is shown). */
    TONNES(listOf(10, 100, 500, 1000)),
    /** The most plates a side on a barbell lift: 60 / 100 / 140 / 180 kg (135 / 225 / 315 / 405 lb). */
    PLATES(listOf(1, 2, 3, 4)),
    /** Workouts started before 8:00. */
    EARLY_BIRD(listOf(5, 25, 100)),
    /** Workouts started at 21:00 or later. */
    NIGHT_OWL(listOf(5, 25, 100));
}

/** Bronze, silver, gold, platinum, diamond. */
internal const val TIER_COUNT_MAX = 5

/** One family: how far you've got and when each tier was earned (null: not yet). */
@Immutable
data class BadgeProgress(val family: BadgeFamily, val value: Int, val earnedAt: List<Long?>) {
    val tiersEarned: Int get() = earnedAt.count { it != null }
    /** The next tier's target, or null when every tier is earned. */
    val nextTarget: Int? get() = family.tiers.getOrNull(tiersEarned)
}

/** One earned tier, e.g. for the finish screen. */
@Immutable
data class Badge(val family: BadgeFamily, val tier: Int) {
    val target: Int get() = family.tiers[tier]
    val id: String get() = "${family.name}:$tier"
}

/** The plate counts a side, in kg and in lb, for [BadgeFamily.PLATES] (bar 20 kg / 45 lb). */
private val PLATE_KG = floatArrayOf(60f, 100f, 140f, 180f)
private val PLATE_LB = floatArrayOf(135f, 225f, 315f, 405f)
private const val KG_PER_LB = 0.45359237f

private fun platesOn(weightKg: Float, unit: WeightUnit): Int {
    // A hair under so 135 lb stored as 61.23 kg still counts.
    val marks = if (unit == WeightUnit.LB) PLATE_LB.map { it * KG_PER_LB - 0.05f } else PLATE_KG.map { it - 0.05f }
    return marks.count { weightKg >= it }
}

private fun isBarbell(name: String): Boolean = ExerciseDatabase.find(name)?.equipment.let { it == "Barbell" || it == "Trap bar" }
    // Custom exercises: the name says it.
    || (ExerciseDatabase.find(name) == null && name.contains("barbell", ignoreCase = true))

/** Each exercise's best so far, enough to tell a new best the way [isSetPersonalRecord] does. */
private class RunningBest {
    var maxWeight = 0f
    var best1Rm = 0f
    var maxReps = 0
    var maxSeconds = 0
    var maxDistance = 0f
    var minAssist: Float? = null
    var seen = false

    fun isBest(s: SetEntry, type: ExerciseType): Boolean {
        if (!seen || !s.isCompleted || !s.isValidWorkSet(type)) return false
        val w = s.weightKg
        return when (type) {
            ExerciseType.WEIGHT_REPS, ExerciseType.WEIGHTED_BODYWEIGHT ->
                w > 0f && best1Rm > 0f && (roundToHalf(calculateEstimated1Rm(w, s.repCount)) > best1Rm || w > maxWeight)
            ExerciseType.BODYWEIGHT -> maxReps > 0 && s.repCount > maxReps
            ExerciseType.ASSISTED -> minAssist?.let { w < it } ?: false
            ExerciseType.DURATION -> maxSeconds > 0 && s.secondCount > maxSeconds
            ExerciseType.DISTANCE_TIME -> maxDistance > 0f && s.distanceMeters > maxDistance
        }
    }

    fun add(sets: List<SetEntry>, type: ExerciseType) {
        if (sets.isEmpty()) return
        seen = true
        for (s in sets) {
            maxWeight = maxOf(maxWeight, s.weightKg)
            best1Rm = maxOf(best1Rm, roundToHalf(calculateEstimated1Rm(s.weightKg, s.repCount)))
            maxReps = maxOf(maxReps, s.repCount)
            maxSeconds = maxOf(maxSeconds, s.secondCount)
            maxDistance = maxOf(maxDistance, s.distanceMeters)
            if (type == ExerciseType.ASSISTED) minAssist = minOf(minAssist ?: s.weightKg, s.weightKg)
        }
    }
}

/**
 * Every family's progress from [history] (any order), walking it oldest first so each tier gets
 * the date of the workout that earned it. [weeklyGoal] is the plan's days a week.
 */
fun computeAchievements(history: List<CompletedWorkout>, weeklyGoal: Int, unit: WeightUnit = WeightUnit.KG): List<BadgeProgress> {
    val ordered = history.sortedBy { it.id }
    val value = IntArray(BadgeFamily.entries.size)
    val earned = BadgeFamily.entries.map { arrayOfNulls<Long>(it.tiers.size) }
    fun bump(f: BadgeFamily, v: Int, at: Long) {
        if (v <= value[f.ordinal]) return
        value[f.ordinal] = v
        f.tiers.forEachIndexed { i, t -> if (v >= t && earned[f.ordinal][i] == null) earned[f.ordinal][i] = at }
    }

    val cal = Calendar.getInstance()
    fun weekStart(millis: Long): Long = cal.run {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        if (timeInMillis > millis) add(Calendar.WEEK_OF_YEAR, -1)
        timeInMillis
    }
    fun previousWeek(start: Long): Long = cal.run { timeInMillis = start; add(Calendar.WEEK_OF_YEAR, -1); timeInMillis }

    val perWeek = HashMap<Long, Int>()
    var runWeek = Long.MIN_VALUE
    var run = 0
    var bests = 0
    var perfect = 0
    var kg = 0.0
    var early = 0
    var night = 0
    val running = HashMap<String, RunningBest>()

    ordered.forEachIndexed { index, w ->
        val at = w.id
        bump(BadgeFamily.WORKOUTS, index + 1, at)

        val week = weekStart(at)
        val inWeek = (perWeek[week] ?: 0) + 1
        perWeek[week] = inWeek
        if (week != runWeek) {
            run = if (runWeek != Long.MIN_VALUE && previousWeek(week) == runWeek) run + 1 else 1
            runWeek = week
        }
        bump(BadgeFamily.STREAK, run, at)
        if (weeklyGoal > 0 && inWeek == weeklyGoal) bump(BadgeFamily.PERFECT_WEEKS, ++perfect, at)

        var plates = 0
        for (ex in w.exercises) {
            if (ex.isSkipped) continue
            val work = ex.workSets
            val key = ignoreCaseKey(ex.name)
            val best = running.getOrPut(key) { RunningBest() }
            if (work.any { best.isBest(it, ex.type) }) bests++
            best.add(work, ex.type)
            if (isBarbell(ex.name) && ex.type == ExerciseType.WEIGHT_REPS) {
                work.filter { it.repCount > 0 }.maxOfOrNull { it.weightKg }?.let { plates = maxOf(plates, platesOn(it, unit)) }
            }
        }
        bump(BadgeFamily.BESTS, bests, at)
        bump(BadgeFamily.PLATES, plates, at)

        kg += computeWorkoutStats(w.exercises, emptyList()).volumeKg
        bump(BadgeFamily.TONNES, (kg / 1000.0).toInt(), at)

        val hour = cal.run { timeInMillis = at - w.durationSeconds * 1000L; get(Calendar.HOUR_OF_DAY) }
        if (hour < 8) bump(BadgeFamily.EARLY_BIRD, ++early, at)
        if (hour >= 21) bump(BadgeFamily.NIGHT_OWL, ++night, at)
    }
    return BadgeFamily.entries.map { BadgeProgress(it, value[it.ordinal], earned[it.ordinal].toList()) }
}

/** Tiers earned by the newest workout in [history]: what the finish screen celebrates. */
fun badgesEarnedBy(latest: CompletedWorkout, history: List<CompletedWorkout>, weeklyGoal: Int, unit: WeightUnit = WeightUnit.KG): List<Badge> {
    val all = computeAchievements(history, weeklyGoal, unit)
    return all.flatMap { p -> p.earnedAt.mapIndexedNotNull { i, at -> if (at == latest.id) Badge(p.family, i) else null } }
}

/** Every earned tier, newest first. */
fun earnedBadges(progress: List<BadgeProgress>): List<Pair<Badge, Long>> =
    progress.flatMap { p -> p.earnedAt.mapIndexedNotNull { i, at -> at?.let { Badge(p.family, i) to it } } }
        .sortedByDescending { it.second }
