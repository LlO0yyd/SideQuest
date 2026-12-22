package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.engine.DateHelper
import com.example.data.repository.SideQuestRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

object WidgetSyncCoordinator {
    private const val TAG = "SideQuestWidgetSync"
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun handleReceive(
        receiver: BroadcastReceiver,
        context: Context,
        intent: Intent,
        onSuperReceive: () -> Unit
    ) {
        onSuperReceive()
        val action = intent.action ?: return
        if (action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED
        ) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val progIds = mgr.getAppWidgetIds(ComponentName(context, PlayerProgressionWidgetProvider::class.java))
            val questIds = mgr.getAppWidgetIds(ComponentName(context, DailyQuestWidgetProvider::class.java))
            renderAndMaybeBackgroundSync(receiver, context, mgr, progIds, questIds)
        }
    }

    fun handleUpdate(
        receiver: BroadcastReceiver,
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        isProgressionWidget: Boolean
    ) {
        if (isProgressionWidget) {
            renderAndMaybeBackgroundSync(
                receiver = receiver,
                context = context,
                appWidgetManager = appWidgetManager,
                progressionIds = appWidgetIds,
                dailyQuestIds = intArrayOf()
            )
        } else {
            renderAndMaybeBackgroundSync(
                receiver = receiver,
                context = context,
                appWidgetManager = appWidgetManager,
                progressionIds = intArrayOf(),
                dailyQuestIds = appWidgetIds
            )
        }
    }

    private fun renderAndMaybeBackgroundSync(
        receiver: BroadcastReceiver,
        context: Context,
        appWidgetManager: AppWidgetManager,
        progressionIds: IntArray,
        dailyQuestIds: IntArray
    ) {
        val appContext = context.applicationContext
        val currentUser = Firebase.auth.currentUser
        var snapshot = WidgetSnapshotStore.read(appContext)

        if (currentUser == null && snapshot.signedIn) {
            snapshot = WidgetSnapshot(signedIn = false)
            WidgetSnapshotStore.save(appContext, snapshot)
        }

        // Immediate synchronous render from cached snapshot so launcher never shows stale layout
        if (progressionIds.isNotEmpty()) {
            val views = WidgetRenderer.buildProgressionRemoteViews(appContext, snapshot)
            appWidgetManager.updateAppWidget(progressionIds, views)
        }
        if (dailyQuestIds.isNotEmpty()) {
            val views = WidgetRenderer.buildDailyQuestRemoteViews(appContext, snapshot)
            appWidgetManager.updateAppWidget(dailyQuestIds, views)
        }

        // Quietly auto-sync today's quests & progression in background when day rolled over or account changed
        if (currentUser != null) {
            val todayKey = DateHelper.todayKey()
            val needsSync = !snapshot.signedIn ||
                snapshot.userId != currentUser.uid ||
                snapshot.todayKey != todayKey ||
                !snapshot.settledForToday
            if (needsSync && WidgetSnapshotStore.shouldAttemptBackgroundSync(appContext)) {
                WidgetSnapshotStore.markBackgroundSyncAttempt(appContext)
                val pendingResult = receiver.goAsync()
                bgScope.launch {
                    try {
                        withTimeoutOrNull(8_000L) {
                            val syncRes = SideQuestRepository(appContext).syncTodayForWidget(currentUser.uid)
                            syncRes.onSuccess { data ->
                                val fresh = WidgetSnapshotStore.buildFromAppState(
                                    uid = currentUser.uid,
                                    profile = data.profile,
                                    occurrences = data.todayOccurrences,
                                    todayKey = data.todayKey,
                                    settledForToday = data.settledForToday
                                )
                                WidgetSnapshotStore.save(appContext, fresh)
                                WidgetSnapshotStore.refreshAllWidgets(appContext)
                            }.onFailure { err ->
                                Log.d(TAG, "Background widget sync deferred: ${err.localizedMessage}")
                            }
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
