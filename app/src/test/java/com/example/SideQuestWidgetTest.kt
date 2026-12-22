package com.example

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.engine.DateHelper
import com.example.data.engine.ProgressionEngine
import com.example.data.model.AccentKey
import com.example.data.model.OccurrenceStatus
import com.example.data.model.TaskOccurrence
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.widget.WidgetRenderer
import com.example.widget.WidgetSnapshot
import com.example.widget.WidgetSnapshotStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SideQuestWidgetTest {

    @Test
    fun `snapshot builds exact ProgressionEngine metrics and daily task counts`() {
        val today = DateHelper.todayKey()
        val yesterday = DateHelper.addDays(today, -1)
        val profile = UserProfile(
            userId = "u1",
            selectedTitle = "Vanguard",
            globalXp = 250L,
            globalLevel = 2L,
            onboardingCompleted = true,
            themeMode = ThemeMode.DARK.name,
            accentKey = AccentKey.ELECTRIC_BLUE.name
        )
        val occurrences = listOf(
            TaskOccurrence(id = "1", scheduledDate = today, status = OccurrenceStatus.COMPLETED.name),
            TaskOccurrence(id = "2", scheduledDate = today, status = OccurrenceStatus.COMPLETED.name),
            TaskOccurrence(id = "3", scheduledDate = today, status = OccurrenceStatus.PENDING.name),
            TaskOccurrence(id = "4", scheduledDate = today, status = OccurrenceStatus.DELETED.name),
            TaskOccurrence(id = "5", scheduledDate = yesterday, status = OccurrenceStatus.MISSED.name)
        )

        val snap = WidgetSnapshotStore.buildFromAppState("u1", profile, occurrences, today)
        val expectedProgress = ProgressionEngine.xpProgressWithinLevel(250L)

        assertTrue(snap.signedIn)
        assertEquals(expectedProgress.level, snap.level)
        assertEquals(expectedProgress.xpIntoLevel, snap.xpIntoLevel)
        assertEquals(expectedProgress.xpRequiredForNext, snap.xpRequiredForNext)
        assertEquals(expectedProgress.xpRequiredForNext - expectedProgress.xpIntoLevel, snap.xpRemaining)
        assertEquals(2, snap.todayCompleted)
        assertEquals(3, snap.todayTotal)
        assertEquals(1, snap.todayRemaining)
        assertEquals(AccentKey.ELECTRIC_BLUE.name, snap.accentKey)
    }

    @Test
    fun `snapshot store persists and clears on sign out`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val today = DateHelper.todayKey()
        val snap = WidgetSnapshot(
            signedIn = true,
            userId = "user_42",
            onboardingCompleted = true,
            todayKey = today,
            settledForToday = true,
            level = 5L,
            totalXp = 1720L,
            xpIntoLevel = 120L,
            xpRequiredForNext = 900L,
            xpRemaining = 780L,
            xpFraction = 120f / 900f,
            selectedTitle = "Archon",
            todayCompleted = 3,
            todayTotal = 4,
            todayRemaining = 1,
            themeMode = ThemeMode.LIGHT.name,
            accentKey = AccentKey.EMERALD_SAGE.name
        )

        WidgetSnapshotStore.save(context, snap)
        val restored = WidgetSnapshotStore.read(context)
        assertTrue(restored.sameContentAs(snap))

        WidgetSnapshotStore.clearSignedOut(context)
        val cleared = WidgetSnapshotStore.read(context)
        assertFalse(cleared.signedIn)
    }

    @Test
    fun `progression and daily quest RemoteViews inflate across ready empty and signed-out states`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val today = DateHelper.todayKey()

        val readySnap = WidgetSnapshot(
            signedIn = true,
            userId = "u1",
            onboardingCompleted = true,
            todayKey = today,
            settledForToday = true,
            level = 7L,
            totalXp = 4280L,
            xpIntoLevel = 680L,
            xpRequiredForNext = 1300L,
            xpRemaining = 620L,
            xpFraction = 680f / 1300f,
            selectedTitle = "Initiate",
            todayCompleted = 3,
            todayTotal = 5,
            todayRemaining = 2,
            themeMode = ThemeMode.DARK.name,
            accentKey = AccentKey.QUEST_GOLD.name
        )

        val progParent = FrameLayout(context)
        val progView = WidgetRenderer.buildProgressionRemoteViews(context, readySnap)
            .apply(context, progParent)
        assertEquals("LEVEL 7", progView.findViewById<TextView>(R.id.widget_prog_level).text.toString())
        assertEquals(View.VISIBLE, progView.findViewById<View>(R.id.widget_prog_bar).visibility)
        assertEquals(View.GONE, progView.findViewById<View>(R.id.widget_prog_status_msg).visibility)

        val questParent = FrameLayout(context)
        val questView = WidgetRenderer.buildDailyQuestRemoteViews(context, readySnap)
            .apply(context, questParent)
        assertEquals("3 / 5", questView.findViewById<TextView>(R.id.widget_quest_ratio).text.toString())
        assertEquals("60% · 2 left", questView.findViewById<TextView>(R.id.widget_quest_pct_remaining).text.toString())

        // Empty day state across all accents in Light mode
        AccentKey.entries.forEach { accent ->
            val emptyDaySnap = readySnap.copy(
                todayCompleted = 0,
                todayTotal = 0,
                todayRemaining = 0,
                themeMode = ThemeMode.LIGHT.name,
                accentKey = accent.name
            )
            val emptyQuestView = WidgetRenderer.buildDailyQuestRemoteViews(context, emptyDaySnap)
                .apply(context, FrameLayout(context))
            assertEquals("0 / 0", emptyQuestView.findViewById<TextView>(R.id.widget_quest_ratio).text.toString())
            assertEquals(context.getString(R.string.widget_add_quest_cta), emptyQuestView.findViewById<TextView>(R.id.widget_quest_cta_label).text.toString())
        }

        // Signed-out state
        val signedOutView = WidgetRenderer.buildProgressionRemoteViews(context, WidgetSnapshot(signedIn = false))
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, signedOutView.findViewById<View>(R.id.widget_prog_status_msg).visibility)
        assertEquals(View.GONE, signedOutView.findViewById<View>(R.id.widget_prog_bar).visibility)
    }
}
