package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.SideQuestApp
import com.example.ui.SideQuestDestination
import com.example.util.NotificationHelper
import com.example.widget.WidgetRenderer

class MainActivity : ComponentActivity() {
    private var requestedDestination by mutableStateOf<Pair<SideQuestDestination, Long>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        requestedDestination = parseWidgetDestination(intent)
        setContent {
            SideQuestApp(requestedDestination = requestedDestination)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseWidgetDestination(intent)?.let { parsed ->
            requestedDestination = parsed
        }
    }

    private fun parseWidgetDestination(intent: Intent?): Pair<SideQuestDestination, Long>? {
        val raw = intent?.getStringExtra(WidgetRenderer.EXTRA_WIDGET_DESTINATION) ?: return null
        val dest = when (raw) {
            WidgetRenderer.DEST_TASKS -> SideQuestDestination.TASKS
            WidgetRenderer.DEST_DASHBOARD -> SideQuestDestination.DASHBOARD
            else -> return null
        }
        return dest to System.nanoTime()
    }
}
