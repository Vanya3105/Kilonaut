package com.example.gymtracker

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.view.drawToBitmap
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Badges on Profile and their page, drawn to app/build/screenshots/badges-*.png. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BadgesScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Five months of training, three a week, a heavy squat now and then. */
    private fun history(): List<CompletedWorkout> {
        val day = 24 * 3_600_000L
        val now = System.currentTimeMillis()
        return (0 until 64).map { i ->
            val at = now - (i * 2.3 * day).toLong()
            CompletedWorkout(
                id = at, splitTitle = "Legs", dateKey = "", displayDate = "", durationSeconds = 3600,
                bodyWeightKg = 80f, photoPath = null, skippedExercises = emptyList(),
                exercises = listOf(ExerciseEntry("Back Squat", "Quads", sets = List(4) { SetEntry(it + 1, "${80 + (64 - i) / 2}", "5", isCompleted = true) }))
            )
        }
    }

    private fun save(name: String) {
        val bitmap = compose.activity.window.decorView.drawToBitmap()
        File("build/screenshots/badges-$name.png").apply { parentFile?.mkdirs() }
            .outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun draw(name: String, palette: GymPalette) {
        RuntimeEnvironment.setQualifiers("w411dp-h1600dp-xxhdpi")
        val progress = computeAchievements(history(), weeklyGoal = 3)
        compose.setContent {
            GymTheme(palette) {
                Column(Modifier.fillMaxSize().background(palette.bgPrimary).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BadgesPageContent(progress) {}
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        save(name)
    }

    @Test
    fun finishCard() {
        RuntimeEnvironment.setQualifiers("w411dp-h500dp-xxhdpi")
        compose.setContent {
            GymTheme(LightPalette) {
                Column(Modifier.fillMaxSize().background(LightPalette.bgPrimary).padding(20.dp)) {
                    NewBadges(listOf(Badge(BadgeFamily.WORKOUTS, 0), Badge(BadgeFamily.PLATES, 1)), 1f)
                }
            }
        }
        compose.waitForIdle()
        save("2-finish")
    }

    /** Profile's hero with three pinned badges; the developer's with the foil. */
    private fun drawHero(name: String, palette: GymPalette, developer: Boolean) {
        RuntimeEnvironment.setQualifiers("w411dp-h640dp-xxhdpi")
        val progress = computeAchievements(history(), weeklyGoal = 3)
        listOf("PERFECT_WEEKS:2", "WORKOUTS:1", "PLATES:1").forEach { if (it !in Rewards.pinned) Rewards.togglePin(compose.activity, it) }
        compose.setContent {
            GymTheme(palette) {
                Column(Modifier.fillMaxSize().background(palette.bgPrimary).padding(20.dp)) {
                    ProfileHero(history(), 4, progress, onOpenAccount = {}, onOpenBadges = {}, onEditProfile = {}, developer = developer)
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        save(name)
    }

    @Test fun hero() = drawHero("3-hero", LightPalette, developer = false)
    @Test fun heroDark() = drawHero("3-hero-dark", DarkPalette, developer = false)
    @Test fun heroDeveloper() = drawHero("4-hero-dev", LightPalette, developer = true)
    @Test fun heroDeveloperDark() = drawHero("4-hero-dev-dark", DarkPalette, developer = true)

    /** Every tier large, locked and earned, and the developer's. */
    private fun drawMedals(name: String, palette: GymPalette) {
        RuntimeEnvironment.setQualifiers("w411dp-h420dp-xxhdpi")
        compose.setContent {
            GymTheme(palette) {
                Column(Modifier.fillMaxSize().background(palette.bgPrimary).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        (0..4).forEach { BadgeMedal(Badge(BadgeFamily.WORKOUTS, it), earned = true, size = 64.dp) }
                    }
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BadgeMedal(Badge(BadgeFamily.STREAK, 0), earned = false, size = 64.dp)
                        BadgeMedal(Badge(BadgeFamily.PLATES, 2), earned = true, size = 64.dp)
                        BadgeMedal(Badge(BadgeFamily.EARLY_BIRD, 1), earned = true, size = 64.dp)
                        BadgeMedal(Badge(BadgeFamily.BESTS, 3), earned = true, size = 64.dp)
                        DeveloperMedal(64.dp)
                    }
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        BadgeMedal(Badge(BadgeFamily.TONNES, 2), earned = true, size = 120.dp)
                        DeveloperMedal(120.dp)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        save(name)
    }

    @Test fun medals() = drawMedals("5-medals", LightPalette)
    @Test fun medalsDark() = drawMedals("5-medals-dark", DarkPalette)

    @Test fun light() = draw("1-light", LightPalette)
    @Test fun dark() = draw("1-dark", DarkPalette)
}
