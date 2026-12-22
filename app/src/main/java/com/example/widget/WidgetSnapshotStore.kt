package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.data.engine.DateHelper
import com.example.data.engine.ProgressionEngine
import com.example.data.model.AccentKey
import com.example.data.model.OccurrenceStatus
import com.example.data.model.TaskOccurrence
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import org.json.JSONObject

data class WidgetSnapshot(
    val signedIn: Boolean = false,
    val userId: String = "",
    val onboardingCompleted: Boolean = false,
    val deletionPending: Boolean = false,
    val todayKey: String = "",
    val settledForToday: Boolean = false,
    val level: Long = 1L,
    val totalXp: Long = 0L,
    val xpIntoLevel: Long = 0L,
    val xpRequiredForNext: Long = 100L,
    val xpRemaining: Long = 100L,
    val xpFraction: Float = 0f,
    val selectedTitle: String = "Initiate",
    val todayCompleted: Int = 0,
    val todayTotal: Int = 0,
    val todayRemaining: Int = 0,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val accentKey: String = AccentKey.QUEST_GOLD.name,
    val updatedAtMillis: Long = 0L
) {
    fun sameContentAs(other: WidgetSnapshot): Boolean =
        signedIn == other.signedIn &&
            userId == other.userId &&
            onboardingCompleted == other.onboardingCompleted &&
            deletionPending == other.deletionPending &&
            todayKey == other.todayKey &&
            settledForToday == other.settledForToday &&
            level == other.level &&
            totalXp == other.totalXp &&
            xpIntoLevel == other.xpIntoLevel &&
            xpRequiredForNext == other.xpRequiredForNext &&
            xpRemaining == other.xpRemaining &&
            selectedTitle == other.selectedTitle &&
            todayCompleted == other.todayCompleted &&
            todayTotal == other.todayTotal &&
            todayRemaining == other.todayRemaining &&
            themeMode == other.themeMode &&
            accentKey == other.accentKey
}

object WidgetSnapshotStore {
    private const val PREFS_NAME = "sidequest_widget_snapshot"
    private const val KEY_SNAPSHOT_JSON = "snapshot_json"
    private const val KEY_LAST_BG_SYNC_MILLIS = "last_bg_sync_millis"

    fun buildFromAppState(
        uid: String,
        profile: UserProfile,
        occurrences: List<TaskOccurrence>,
        todayKey: String = DateHelper.todayKey(),
        settledForToday: Boolean = true
    ): WidgetSnapshot {
        val levelProgress = ProgressionEngine.xpProgressWithinLevel(profile.globalXp)
        val xpRemaining = (levelProgress.xpRequiredForNext - levelProgress.xpIntoLevel).coerceAtLeast(0L)

        // Exact same daily task filtering rules as DashboardScreen
        val todayOccurrences = occurrences.filter { occ ->
            occ.scheduledDate == todayKey &&
                OccurrenceStatus.fromRaw(occ.status) != OccurrenceStatus.DELETED
        }
        val completedCount = todayOccurrences.count {
            OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.COMPLETED
        }
        val remainingCount = todayOccurrences.count {
            OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.PENDING
        }

        return WidgetSnapshot(
            signedIn = true,
            userId = uid,
            onboardingCompleted = profile.onboardingCompleted,
            deletionPending = profile.deletionRequestedAtMillis > 0L,
            todayKey = todayKey,
            settledForToday = settledForToday,
            level = levelProgress.level,
            totalXp = levelProgress.totalXp,
            xpIntoLevel = levelProgress.xpIntoLevel,
            xpRequiredForNext = levelProgress.xpRequiredForNext,
            xpRemaining = xpRemaining,
            xpFraction = levelProgress.fraction,
            selectedTitle = profile.selectedTitle.ifBlank { "Initiate" },
            todayCompleted = completedCount,
            todayTotal = todayOccurrences.size,
            todayRemaining = remainingCount,
            themeMode = ThemeMode.fromRaw(profile.themeMode).name,
            accentKey = AccentKey.fromRaw(profile.accentKey).name,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun read(context: Context): WidgetSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SNAPSHOT_JSON, null) ?: return WidgetSnapshot()
        return try {
            val obj = JSONObject(raw)
            WidgetSnapshot(
                signedIn = obj.optBoolean("signedIn", false),
                userId = obj.optString("userId", ""),
                onboardingCompleted = obj.optBoolean("onboardingCompleted", false),
                deletionPending = obj.optBoolean("deletionPending", false),
                todayKey = obj.optString("todayKey", ""),
                settledForToday = obj.optBoolean("settledForToday", false),
                level = obj.optLong("level", 1L),
                totalXp = obj.optLong("totalXp", 0L),
                xpIntoLevel = obj.optLong("xpIntoLevel", 0L),
                xpRequiredForNext = obj.optLong("xpRequiredForNext", 100L),
                xpRemaining = obj.optLong("xpRemaining", 100L),
                xpFraction = obj.optDouble("xpFraction", 0.0).toFloat(),
                selectedTitle = obj.optString("selectedTitle", "Initiate"),
                todayCompleted = obj.optInt("todayCompleted", 0),
                todayTotal = obj.optInt("todayTotal", 0),
                todayRemaining = obj.optInt("todayRemaining", 0),
                themeMode = obj.optString("themeMode", ThemeMode.SYSTEM.name),
                accentKey = obj.optString("accentKey", AccentKey.QUEST_GOLD.name),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
            )
        } catch (_: Exception) {
            WidgetSnapshot()
        }
    }

    fun saveIfChangedAndRefresh(context: Context, snapshot: WidgetSnapshot) {
        val appContext = context.applicationContext
        val previous = read(appContext)
        if (previous.sameContentAs(snapshot)) return
        save(appContext, snapshot)
        refreshAllWidgets(appContext)
    }

    fun saveFromAppState(
        context: Context,
        uid: String,
        profile: UserProfile,
        occurrences: List<TaskOccurrence>,
        todayKey: String = DateHelper.todayKey(),
        settledForToday: Boolean = true
    ) {
        val next = buildFromAppState(uid, profile, occurrences, todayKey, settledForToday)
        saveIfChangedAndRefresh(context, next)
    }

    fun clearSignedOut(context: Context) {
        saveIfChangedAndRefresh(context, WidgetSnapshot(signedIn = false, themeMode = ThemeMode.SYSTEM.name))
    }

    fun save(context: Context, snapshot: WidgetSnapshot) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val obj = JSONObject().apply {
            put("signedIn", snapshot.signedIn)
            put("userId", snapshot.userId)
            put("onboardingCompleted", snapshot.onboardingCompleted)
            put("deletionPending", snapshot.deletionPending)
            put("todayKey", snapshot.todayKey)
            put("settledForToday", snapshot.settledForToday)
            put("level", snapshot.level)
            put("totalXp", snapshot.totalXp)
            put("xpIntoLevel", snapshot.xpIntoLevel)
            put("xpRequiredForNext", snapshot.xpRequiredForNext)
            put("xpRemaining", snapshot.xpRemaining)
            put("xpFraction", snapshot.xpFraction.toDouble())
            put("selectedTitle", snapshot.selectedTitle)
            put("todayCompleted", snapshot.todayCompleted)
            put("todayTotal", snapshot.todayTotal)
            put("todayRemaining", snapshot.todayRemaining)
            put("themeMode", snapshot.themeMode)
            put("accentKey", snapshot.accentKey)
            put("updatedAtMillis", snapshot.updatedAtMillis)
        }
        prefs.edit().putString(KEY_SNAPSHOT_JSON, obj.toString()).apply()
    }

    fun shouldAttemptBackgroundSync(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_BG_SYNC_MILLIS, 0L)
        return (nowMillis - last) >= 45_000L
    }

    fun markBackgroundSyncAttempt(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_BG_SYNC_MILLIS, nowMillis).apply()
    }

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appContext) ?: return

        val progIds = mgr.getAppWidgetIds(
            ComponentName(appContext, PlayerProgressionWidgetProvider::class.java)
        )
        if (progIds.isNotEmpty()) {
            val intent = Intent(appContext, PlayerProgressionWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, progIds)
            }
            appContext.sendBroadcast(intent)
        }

        val questIds = mgr.getAppWidgetIds(
            ComponentName(appContext, DailyQuestWidgetProvider::class.java)
        )
        if (questIds.isNotEmpty()) {
            val intent = Intent(appContext, DailyQuestWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, questIds)
            }
            appContext.sendBroadcast(intent)
        }
    }
}
