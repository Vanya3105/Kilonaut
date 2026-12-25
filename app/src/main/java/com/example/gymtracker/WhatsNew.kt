package com.example.gymtracker

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Once after an update, what it brought: GitHub installs otherwise only learn it from the release
 * page. Never on a fresh install (everything is new then), and only for versions with notes.
 */
object WhatsNew {
    private const val PREFS = "gym_tracker_whats_new"
    private const val KEY_SEEN = "seen_version"
    private const val KEY_SEEN_UPDATE = "seen_update_time"

    class Item(val icon: ImageVector, val title: String, val text: String)

    /** The highlights of [version], or none. Words through [tr] when shown, so they follow the language. */
    /** Versions with notes, newest first. */
    private val VERSIONS = listOf("1.0.0-beta.5", "1.0.0-beta.4", "1.0.0-beta.3", "1.0.0-beta.2", "1.0.0-beta.1")

    /**
     * [current]'s notes first, then those of versions newer than [since] that weren't seen (an update
     * can skip some); [since] null: every version up to [current].
     */
    internal fun sections(current: String, since: String?): List<Pair<String, List<Item>>> {
        val older = VERSIONS.filter { v -> v != current && !AppUpdate.isNewer(v, current) && (since == null || AppUpdate.isNewer(v, since)) }
        return (listOf(current) + older).map { it to notesFor(it) }.filter { it.second.isNotEmpty() }
    }

    internal fun notesFor(version: String): List<Item> = when (version) {
        "1.0.0-beta.5" -> listOf(
            Item(Icons.AutoMirrored.Rounded.ReceiptLong, tr("A notebook, not an app"), tr("Kilonaut is now a lifter's notebook: ruled paper, workout names on tape, records stamped in red, numbers typed and notes in handwriting. Dark mode is a black notebook in gel pen.")),
            Item(Icons.Rounded.Event, tr("Pages with a margin"), tr("Your log is written on pages with a margin: set numbers, dates and ranks sit in it, and what to do next is a sticky note.")),
            Item(Icons.Rounded.Checklist, tr("Divider tabs"), tr("The tabs are the notebook's coloured dividers, and the next page slides over the last when you switch.")),
            Item(Icons.Rounded.EmojiEvents, tr("Written by hand"), tr("Headings write themselves on, tape and notes are pressed onto the page, a new best is stamped, and a deleted set is crossed out before it goes."))
        )
        "1.0.0-beta.4" -> listOf(
            Item(Icons.Rounded.EmojiEvents, tr("Badges and colours"), tr("Earn badges for weeks in a row, workouts, new bests, plates and more. Some unlock a new colour for the app; pin up to three to your page.")),
            Item(Icons.Rounded.Timer, tr("A workout screen that keeps count"), tr("Time, volume and sets count up under the title as you train. Set rows are tighter, and a done set turns green.")),
            Item(Icons.Rounded.Group, tr("Friends up front"), tr("Feed is now the second tab, with your friends one tap away at the top. Today shows who trained lately: tap a face for their page.")),
            Item(Icons.Rounded.Checklist, tr("Know the day before you start"), tr("Up next lists every exercise with its sets and today's top weight. Your week and recovery share one card, and a coach tip folds to a line after its first day.")),
            Item(Icons.Rounded.Event, tr("History at a glance"), tr("Each workout shows its time, volume and sets, every exercise with its picture and best set, and the muscles you trained.")),
            Item(Icons.Rounded.BarChart, tr("Your training on Profile"), tr("A chart of your time, volume or workouts, by week or by month. Tap a bar to see its number.")),
            Item(Icons.AutoMirrored.Rounded.ReceiptLong, tr("A page for every workout"), tr("Open a logged workout to see its sets, new bests, muscles worked and how it compares with last time. The pencil edits it.")),
            Item(Icons.AutoMirrored.Rounded.ShowChart, tr("Your lifts on Progress"), tr("Your strongest lift up top with how far it has come, the next ones as tiles, each with a line of its best so far.")),
            Item(Icons.Rounded.Settings, tr("Settings from every tab"), tr("The gear sits at the top of every tab. Your answers and your split are in Settings, under Training.")),
            Item(Icons.Rounded.Build, tr("Fixes"), tr("Importing from Strong or Hevy tells the dumbbell and barbell versions of an exercise apart."))
        )
        "1.0.0-beta.3" -> listOf(
            Item(Icons.Rounded.Group, tr("Friends"), tr("Pick a username, find friends by it and follow each other. Only friends see what you share.")),
            Item(Icons.Rounded.DynamicFeed, tr("A feed to swipe through"), tr("Share a workout you logged, with a few words if you like, and swipe up through your friends' posts. Double-tap to like.")),
            Item(Icons.Rounded.Forum, tr("Comments that talk back"), tr("Reply to a comment, like it, mention someone with @, or answer with one tap of an emoji.")),
            Item(Icons.Rounded.FitnessCenter, tr("Do a friend's workout"), tr("Open the workout on a friend's post and start it yourself, with weights from your own training.")),
            Item(Icons.Rounded.NotificationsActive, tr("Activity"), tr("Likes, comments and friend requests in one place, grouped, with a dot on Feed when something's new. Choose which ones notify you.")),
            Item(Icons.Rounded.AccountCircle, tr("Profiles"), tr("Your page and your friends': a photo, a short bio, weeks in a row, posts and best lifts. Share yours with a tap.")),
            Item(Icons.Rounded.Shield, tr("Safe by design"), tr("Report or block anyone, community rules to agree to, and delete your account with everything in it from Profile → Account."))
        )
        "1.0.0-beta.2" -> listOf(
            Item(Icons.Rounded.EmojiEvents, tr("A better finish"), tr("You celebrate with a small jump, and the screen shows your week and what's next. Timed workouts show the time you held.")),
            Item(Icons.Rounded.Timer, tr("Today follows your workout"), tr("While a workout runs, Today shows its clock, the rest left and the exercise you're on.")),
            Item(Icons.Rounded.CloudSync, tr("Sign in on another phone, safely"), tr("If your account and the phone have different plans, you choose which to keep. A phone with someone else's training asks before adding it to your account.")),
            Item(Icons.Rounded.Schedule, tr("Short on time, clearer"), tr("Every exercise of the day is listed, with what changes for the time you pick.")),
            Item(Icons.Rounded.Face, tr("Setup that looks like you"), tr("The figure in setup changes with the age you enter.")),
            Item(Icons.Rounded.Build, tr("Fixes"), tr("Long exercise names no longer split the plan line, and custom exercises keep their type when your account syncs."))
        )
        "1.0.0-beta.1" -> listOf(
            Item(Icons.Rounded.CloudSync, tr("Your training in your account"), tr("Sign in with Google or email and your workouts, programs and settings are kept in step on every phone you use.")),
            Item(Icons.Rounded.AccountCircle, tr("A new Profile"), tr("You and your totals at the top, your plan below, and every setting on its own page.")),
            Item(Icons.Rounded.Badge, tr("GymTracker is now Kilonaut"), tr("Same app, same data, a name of its own.")),
            Item(Icons.Rounded.NotificationsActive, tr("Reminders"), tr("A nudge on your training days and a morning weigh-in, set on a new day dial. Profile → Reminders.")),
            Item(Icons.Rounded.TouchApp, tr("Shortcuts on the app icon"), tr("Long-press Kilonaut to start your next workout or log your weight.")),
            Item(Icons.AutoMirrored.Rounded.ShowChart, tr("A better body-weight chart"), tr("Ranges, a smoothed trend, and drag to see any day.")),
            Item(Icons.Rounded.SwapHoriz, tr("Machine taken? Short on time?"), tr("Swap an exercise for one that trains the same muscle, or fit the day into 20–75 minutes.")),
            Item(Icons.Rounded.SelfImprovement, tr("A coach across weeks"), tr("Lighter weeks when you need them, a set more or less where it helps, and swaps for exercises you keep skipping. With effort per set on, it checks how well you judge reps left.")),
            Item(Icons.Rounded.EditNote, tr("More in a workout"), tr("Notes, warm-up sets in one tap, effort per set if you want it, percentages on every lift, and Do it again from History.")),
            Item(Icons.Rounded.Widgets, tr("Widgets for any wallpaper"), tr("They follow light and dark mode or your wallpaper's colours. New: a body-weight widget.")),
            Item(Icons.Rounded.Watch, tr("On the watch"), tr("Your heart rate while you rest, and one more set from your wrist."))
        )
        else -> emptyList()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The version to show notes for now, if any; a fresh install is marked seen instead. */
    fun pending(context: Context): String? {
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull() ?: return null
        val current = info.versionName ?: return null
        if (prefs(context).getLong(KEY_SEEN_UPDATE, 0L) == info.lastUpdateTime) return null
        if (info.firstInstallTime == info.lastUpdateTime) {
            markSeen(context, current)
            return null
        }
        return current.takeIf { notesFor(it).isNotEmpty() }
    }

    /** The last version whose notes were seen, so an update shows what came since. */
    fun lastSeen(context: Context): String? = prefs(context).getString(KEY_SEEN, null)

    /** The installed version, for Profile → What's new. */
    fun currentVersion(context: Context): String? =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()

    fun markSeen(context: Context, version: String) {
        val updated = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime }.getOrDefault(0L)
        prefs(context).edit().putString(KEY_SEEN, version).putLong(KEY_SEEN_UPDATE, updated).apply()
    }
}

/**
 * What's new: the newest version's notes as the main list, and any versions skipped since [since]
 * (null: every version, for Profile → What's new) as shorter lists below. "Got it" stays in view.
 */
@Composable
fun WhatsNewSheet(version: String, since: String? = null, onDone: () -> Unit) {
    val P = LocalPalette.current
    val sections = WhatsNew.sections(version, since)
    AppBottomSheet(onDismiss = onDone) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 20.dp)) {
            // A changelog, not a feature grid: ruled entries, titles in the condensed face, no icon tiles.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text("Kilonaut ${AppUpdate.shownVersion(version)}", style = AppType.display, color = P.textPrimary)
                Text(tr("What's new"), style = AppType.body, color = P.textSecondary)
                Spacer(Modifier.height(16.dp))
                sections.firstOrNull()?.second?.forEachIndexed { i, item ->
                    Column(Modifier.enterAnimation(i + 1)) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(P.borderSubtle))
                        Text(item.title, style = AppType.headline, color = P.textPrimary, modifier = Modifier.padding(top = 12.dp))
                        Text(item.text, style = AppType.body, color = P.textSecondary, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
                    }
                }
                // Versions skipped on the way here (or, from Profile, the ones before): their titles only.
                sections.drop(1).forEach { (v, items) ->
                    Box(Modifier.fillMaxWidth().height(2.dp).background(P.borderStrong))
                    Text(tr("Also in {0}", AppUpdate.shownVersion(v)), style = AppType.headline, color = P.textSecondary, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                    items.forEach { item ->
                        Text(item.title, style = AppType.body, color = P.textPrimary, modifier = Modifier.padding(vertical = 3.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(tr("Got it"), onDone, Modifier.align(Alignment.End).widthIn(min = 160.dp))
        }
    }
}
