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
                    Column(Modifier.padding(horizontal = 20.dp)) { BadgesCard(progress) {} }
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

    @Test fun light() = draw("1-light", LightPalette)
    @Test fun dark() = draw("1-dark", DarkPalette)
}
